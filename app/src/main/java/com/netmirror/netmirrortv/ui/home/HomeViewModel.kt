package com.netmirror.netmirrortv.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netmirror.netmirrortv.datastore.AppPreferences
import com.netmirror.netmirrortv.network.ApiClient
import com.netmirror.netmirrortv.utils.AppSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class HomeViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = HomeRepository(application)
    private val _page = MutableStateFlow("all")
    val page: StateFlow<String> = _page.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading

    private val _home = MutableStateFlow<HomeResponse?>(null)
    val home: StateFlow<HomeResponse?> = _home

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {

        viewModelScope.launch {

            AppSession.selectedOtt.collectLatest {

                loadHome()

            }

        }

    }

    fun loadHome(page: String = _page.value) {

        _page.value = page

        viewModelScope.launch {
            try {
                _loading.value = true
                _error.value = null
//                kotlinx.coroutines.delay(5000L) // temporary for testing
                val result = repository.getHome(page)
                _home.value = result
                if (result == null) {
                    _error.value = "Main Page Loading Fail, Retry after some times."
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _error.value = "Main Page Loading Fail, Retry after some times."
            } finally {
                _loading.value = false
            }
        }
    }

    fun deleteContinueWatchingItem(id: String) {
        // 1. Update UI state immediately
        _home.value = _home.value?.let { currentHome ->
            val updatedPosts = currentHome.post.mapNotNull { post ->
                val isContinueWatching = post.cate.startsWith("Continue Watching", ignoreCase = true) || post.cate.contains("Continue Watching", ignoreCase = true)
                if (isContinueWatching) {
                    val remainingIds = post.ids.split(',')
                        .map(String::trim)
                        .filter { it.isNotEmpty() && it != id && it != "SE_$id" && it.removePrefix("SE_") != id }
                    if (remainingIds.isEmpty()) {
                        null
                    } else {
                        post.copy(ids = remainingIds.joinToString(","))
                    }
                } else {
                    post
                }
            }
            currentHome.copy(post = updatedPosts)
        }

        // Capture the last episode before the local pointer is deleted below:
        // deleteAllEpisodeProgress passes it to getDetails exactly like
        // DetailsViewModel.load does.
        val lastEpisodeId = com.netmirror.netmirrortv.utils.PlaybackProgressStore
            .getSeriesLastEpisode(getApplication(), id)
            ?.takeIf { it.isNotBlank() && !it.contains(':') } ?: ""

        // 2. Remove local playback progress: series pointer, resume title, and every
        // episode's "currentSec:durationSec" progress (movie progress too).
        com.netmirror.netmirrortv.utils.PlaybackProgressStore
            .removeContinueWatchingProgress(getApplication(), id)

        // 3. Send API request & save updated progress
        viewModelScope.launch {
            repository.deleteRecentPlay(id)
        }

        // 4. Episodes played before the series_episodes index existed are not recorded
        // locally, so their progress_<episodeId> cannot be found from storage alone.
        // Fetch the series' episode list and delete every episode's progress.
        viewModelScope.launch {
            deleteAllEpisodeProgress(id, lastEpisodeId)
        }
    }

    /**
     * Deletes progress_<episodeId> for every episode of the series [id], including
     * episodes played before the local series_episodes index existed. Uses the same
     * details/episodes API as DetailsViewModel; movies (type != "t") are skipped.
     * Runs in background: the card is already removed from UI and local storage.
     */
    private suspend fun deleteAllEpisodeProgress(id: String, lastEpisodeId: String) {
        val prefs = AppPreferences(getApplication())
        val baseUrl = AppSession.currentBaseUrl().ifBlank { prefs.getBaseUrl() }
        val ott = AppSession.currentOtt().ifBlank { prefs.getOtt() }
        if (baseUrl.isBlank()) return

        val api = ApiClient.create(baseUrl)
        val userToken = com.netmirror.netmirrortv.util.TokenStore.getUserToken(getApplication()) ?: ""
        val recentPlay = com.netmirror.netmirrortv.utils.RecentPlayStore.getRecentPlay(getApplication(), ott)

        runCatching {
            // Pass the card id exactly as Details does (Routes.details(id) ->
            // DetailsViewModel.load(id)): for series it is the "SE_<seriesId>"
            // form, and stripping the prefix can make the API reject the call,
            // which would silently leave every old episode's progress behind.
            val details = api.getDetails(
                id = id,
                ott = ott,
                recentPlay = recentPlay,
                lastEp = lastEpisodeId,
                userToken = userToken
            )
            android.util.Log.d(
                "CWDelete",
                "deleteAllEpisodeProgress id='$id' status='${details.status}' type='${details.type}'"
            )
            if (details.status != "ok" || !details.type.equals("t", ignoreCase = true)) {
                return@runCatching
            }

            val episodeIds = mutableSetOf<String>()
            details.episodes.orEmpty().filterNotNull()
                .mapNotNull { it.id?.takeIf(String::isNotBlank) }
                .let { episodeIds.addAll(it) }

            // Every season, every page.
            val seasonIds = details.season.orEmpty()
                .mapNotNull { it.id?.takeIf(String::isNotBlank) }
                .distinct()
            for (seasonId in seasonIds) {
                var pageId: String? = seasonId
                var page: Int? = null
                val seenPages = mutableSetOf<String>()
                var guard = 0
                while (pageId != null && guard < 50) {
                    guard++
                    val currentPageId = pageId
                    if (!seenPages.add("$currentPageId:$page")) break
                    val res = if (page == null) {
                        api.getEpisodes(id = currentPageId, ott = ott)
                    } else {
                        api.getEpisodes(id = currentPageId, page = page, ott = ott)
                    }
                    res.episodes.orEmpty().filterNotNull()
                        .mapNotNull { it.id?.takeIf(String::isNotBlank) }
                        .let { episodeIds.addAll(it) }
                    if (res.nextPageShow == 1 && res.nextPage != null &&
                        !res.nextPageSeason.isNullOrBlank()
                    ) {
                        pageId = res.nextPageSeason
                        page = res.nextPage
                    } else {
                        pageId = null
                    }
                }
            }

            episodeIds.forEach { episodeId ->
                com.netmirror.netmirrortv.utils.PlaybackProgressStore
                    .removeProgress(getApplication(), episodeId)
            }
            android.util.Log.d(
                "CWDelete",
                "Deleted progress for ${episodeIds.size} episodes of id='$id'"
            )
        }.onFailure { e ->
            android.util.Log.e("CWDelete", "Episode progress cleanup failed for id='$id'", e)
        }
    }

    fun deleteWatchlistItem(id: String) {
        // 1. Update UI state immediately
        _home.value = _home.value?.let { currentHome ->
            val updatedPosts = currentHome.post.mapNotNull { post ->
                val isWatchlist = post.cate.startsWith("Watchlist", ignoreCase = true) ||
                        post.cate.contains("Watchlist", ignoreCase = true) ||
                        post.cate.startsWith("My List", ignoreCase = true) ||
                        post.cate.contains("My List", ignoreCase = true)
                if (isWatchlist) {
                    val remainingIds = post.ids.split(',')
                        .map(String::trim)
                        .filter { it.isNotEmpty() && it != id && it != "SE_$id" && it.removePrefix("SE_") != id }
                    if (remainingIds.isEmpty()) {
                        null
                    } else {
                        post.copy(ids = remainingIds.joinToString(","))
                    }
                } else {
                    post
                }
            }
            currentHome.copy(post = updatedPosts)
        }

        // 2. Send API request & save updated watchlist
        viewModelScope.launch {
            repository.deleteWatchlist(id)
        }
    }

}
