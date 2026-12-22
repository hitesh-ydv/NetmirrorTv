package com.netmirror.netmirrortv.ui.home

import android.app.Activity
import androidx.activity.compose.BackHandler
import com.netmirror.netmirrortv.ui.main.LocalMainScreenActive
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.netmirror.netmirrortv.utils.Constants
import com.netmirror.netmirrortv.utils.TvFocusManager
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    appNavController: NavHostController,
) {
    val context = LocalContext.current
    var showExitDialog by remember { mutableStateOf(false) }
    val mainActive = LocalMainScreenActive.current
    val isMainActiveState by rememberUpdatedState(mainActive)

    DisposableEffect(Unit) {
        TvFocusManager.activeScreen = TvFocusManager.ScreenTab.HOME
        onDispose { }
    }

    BackHandler(enabled = mainActive) {
        showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = {
                showExitDialog = false
                TvFocusManager.requestContentFocus()
            },
            title = { Text("Exit App") },
            text = { Text("Are you sure you want to exit the app?") },
            confirmButton = {
                TextButton(onClick = { (context as? Activity)?.finish() }) {
                    Text("Yes")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    TvFocusManager.requestContentFocus()
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    val loading by viewModel.loading.collectAsState()
    val home by viewModel.home.collectAsState()
    var wasDrawerFocusedDuringLoading by remember { mutableStateOf(false) }

    if (loading || home == null) {
        wasDrawerFocusedDuringLoading = TvFocusManager.isDrawerFocused
        HomeLoadingShimmer(
            isDialogOpen = showExitDialog || TvFocusManager.isUpdateDialogOpen || !mainActive
        )
        return
    }
    val homeResponse = home ?: return

    // Holds the FocusRequester of the first card of the first row
    val firstCardFocusRequester = remember(homeResponse) { FocusRequester() }
    val validPosts = remember(homeResponse.post) {
        homeResponse.post.filter { row ->
            row.ids.split(',').any { it.trim().isNotEmpty() }
        }
    }

    val listState = rememberLazyListState()
    val configuration = LocalConfiguration.current
    val hasCarousel = homeResponse.slider.isNotEmpty()

    // Netflix-style poster prefetch for the next 2 rows below the viewport, so their
    // images are already in Coil's cache when focus lands there. Only each row's
    // first window of cards (8, matching RowWindowSize in HomeMediaRows) is
    // prefetched -- every other poster still loads lazily when its card composes.
    // Requests are built exactly like HomeMediaCard's (same URL, size, precision,
    // headers) so they hit the same cache key instead of decoding twice.
    val density = LocalDensity.current
    val prefetchedRows = remember(homeResponse) { mutableSetOf<String>() }
    LaunchedEffect(listState, validPosts, hasCarousel, homeResponse) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.map { it.index } }
            .distinctUntilChanged()
            .collect { visibleIndices ->
                val lastVisibleRow = (visibleIndices.maxOrNull() ?: 0) - if (hasCarousel) 1 else 0
                for (rowPos in (lastVisibleRow + 1)..(lastVisibleRow + 2)) {
                    val row = validPosts.getOrNull(rowPos) ?: continue
                    if (!prefetchedRows.add("$rowPos|${row.cate}")) continue
                    val isPortraitRow = row.row.equals("v", ignoreCase = true)
                    val template = if (isPortraitRow) {
                        homeResponse.imageCdnVertical ?: homeResponse.imageCdn
                    } else {
                        homeResponse.imageCdnHorizontal ?: homeResponse.imageCdn
                    }
                    val cardWidth = calculateCardWidth(configuration.screenWidthDp.dp - 100.dp, isPortraitRow)
                    val widthPx = with(density) { cardWidth.toPx() }.toInt()
                    val aspect = if (isPortraitRow) PortraitAspectRatio else LandscapeAspectRatio
                    val heightPx = (widthPx / aspect).toInt()
                    row.ids.split(',').map(String::trim).filter(String::isNotEmpty)
                        .take(8)
                        .forEach { id ->
                            val url = resolveCardImageUrl(template, id)
                            if (url.isNotEmpty()) {
                                context.imageLoader.enqueue(
                                    ImageRequest.Builder(context)
                                        .data(url)
                                        .size(Size(widthPx, heightPx))
                                        .precision(Precision.INEXACT)
                                        .allowRgb565(true)
                                        .apply {
                                            val referer = homeResponse.imgReferer
                                            if (!referer.isNullOrBlank()) {
                                                setHeader("Referer", referer)
                                            }
                                            setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                                        }
                                        .build()
                                )
                            }
                        }
                }
            }
    }

    val selectedPage by viewModel.page.collectAsState()
    val selectedOtt by com.netmirror.netmirrortv.utils.AppSession.selectedOtt.collectAsState()

    var lastPage by rememberSaveable { mutableStateOf(selectedPage) }
    var lastOtt by rememberSaveable { mutableStateOf(selectedOtt) }
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(listState, hasCarousel, firstCardFocusRequester) {
        TvFocusManager.firstCardRequester = firstCardFocusRequester
        if (hasCarousel) {
            TvFocusManager.currentScreenContentRequester = TvFocusManager.carousel
        } else {
            TvFocusManager.currentScreenContentRequester = firstCardFocusRequester
        }
        fun doFocusVisible(): Boolean {
            val visibleItems = listState.layoutInfo.visibleItemsInfo
            for (item in visibleItems) {
                if (hasCarousel && item.index == 0) {
                    if (TvFocusManager.focusCarouselDirectly()) return true
                } else {
                    val rowPos = if (hasCarousel) item.index - 1 else item.index
                    if (TvFocusManager.rowFocusCallbacks[rowPos]?.invoke() == true) return true
                    val req = TvFocusManager.rowFocusRequesters[rowPos]
                    if (req != null && TvFocusManager.requestFocus(req)) return true
                }
            }
            if (TvFocusManager.lastFocusedHomeCardId != null &&
                TvFocusManager.requestFocus(TvFocusManager.lastFocusedContentRequester)
            ) {
                return true
            }
            for (pos in TvFocusManager.rowFocusCallbacks.keys.sorted()) {
                if (TvFocusManager.rowFocusCallbacks[pos]?.invoke() == true) return true
            }
            for (pos in TvFocusManager.rowFocusRequesters.keys.sorted()) {
                val req = TvFocusManager.rowFocusRequesters[pos]
                if (req != null && TvFocusManager.requestFocus(req)) return true
            }
            if (TvFocusManager.requestFocus(firstCardFocusRequester)) return true
            if (hasCarousel && TvFocusManager.focusCarouselDirectly()) return true
            return false
        }

        val visibleFocusCallback: () -> Boolean = ::doFocusVisible
        TvFocusManager.focusVisibleContent = visibleFocusCallback

        onDispose {
            if (TvFocusManager.focusVisibleContent === visibleFocusCallback) {
                TvFocusManager.focusVisibleContent = null
            }
            if (TvFocusManager.firstCardRequester == firstCardFocusRequester) {
                TvFocusManager.firstCardRequester = null
            }
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME, lifecycleOwner) {
        TvFocusManager.firstCardRequester = firstCardFocusRequester
        if (hasCarousel) {
            TvFocusManager.currentScreenContentRequester = TvFocusManager.carousel
        } else {
            TvFocusManager.currentScreenContentRequester = firstCardFocusRequester
        }

        if (!isMainActiveState ||
            TvFocusManager.activeScreen != TvFocusManager.ScreenTab.HOME ||
            TvFocusManager.isDrawerFocused ||
            TvFocusManager.isUpdateDialogOpen ||
            showExitDialog
        ) {
            return@LifecycleEventEffect
        }

        if (TvFocusManager.isCarouselLastFocused) {
            coroutineScope.launch {
                repeat(10) { attempt ->
                    if (!isMainActiveState || TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen) return@launch
                    if (TvFocusManager.requestFocus(TvFocusManager.carousel)) return@launch
                    kotlinx.coroutines.delay(30L * (attempt + 1))
                }
            }
        } else if (TvFocusManager.lastFocusedHomeCardId != null) {
            coroutineScope.launch {
                repeat(10) { attempt ->
                    if (!isMainActiveState || TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen) return@launch
                    if (TvFocusManager.requestFocus(TvFocusManager.lastFocusedContentRequester)) return@launch
                    kotlinx.coroutines.delay(30L * (attempt + 1))
                }
            }
        }
    }

    // When switching page or OTT provider: scroll to top index and reset focus.
    // Also ensure initial content focus lands on the carousel/first card with drawer closed.
    LaunchedEffect(selectedPage, selectedOtt, mainActive) {
        if (selectedPage != lastPage || selectedOtt != lastOtt) {
            lastPage = selectedPage
            lastOtt = selectedOtt
            listState.scrollToItem(0)
            TvFocusManager.lastFocusedContentRequester = null
            TvFocusManager.lastFocusedHomeCardId = null
            TvFocusManager.lastFocusedHomeRowPosition = null
            TvFocusManager.isCarouselLastFocused = false
            TvFocusManager.firstCardRequester = firstCardFocusRequester
            if (hasCarousel) {
                TvFocusManager.currentScreenContentRequester = TvFocusManager.carousel
            } else {
                TvFocusManager.currentScreenContentRequester = firstCardFocusRequester
            }
        }
        if (mainActive &&
            !showExitDialog &&
            !TvFocusManager.isUpdateDialogOpen &&
            !wasDrawerFocusedDuringLoading &&
            !TvFocusManager.isCarouselLastFocused &&
            TvFocusManager.lastFocusedHomeCardId == null
        ) {
            withFrameNanos { }
            repeat(12) { attempt ->
                if (!isMainActiveState || showExitDialog || TvFocusManager.isUpdateDialogOpen) {
                    return@LaunchedEffect
                }
                val focused = if (hasCarousel) {
                    TvFocusManager.focusCarouselDirectly()
                } else {
                    TvFocusManager.requestFocus(firstCardFocusRequester)
                }
                if (focused) return@LaunchedEffect
                delay(30L * (attempt + 1))
            }
        }
        wasDrawerFocusedDuringLoading = false
    }

    val screenHeight = configuration.screenHeightDp.dp

    CompositionLocalProvider(LocalBringIntoViewSpec provides VerticalCenterBringIntoViewSpec) {
        LazyColumn(
            state = listState,
            // NOTE: no beyondBoundsItemCount here -- it needs foundation 1.7+, which
            // this project does not have yet. The next rows' posters are prefetched
            // into Coil's cache instead (see the prefetch effect above), and each row
            // is now a cheap windowed strip, so composing it on entry is light.
            verticalArrangement = Arrangement.spacedBy(8.dp),
            // No extra bottom padding: the list stops scrolling when the last row reaches the bottom edge,
            // instead of leaving a half-screen gap so the last row could be centred.
            contentPadding = PaddingValues(bottom = 0.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(start = 100.dp)
        ) {
            if (hasCarousel) {
                item(key = "home-carousel", contentType = "carousel") {
                    HomeCarousel(
                        slider = homeResponse.slider,
                        imgReferer = homeResponse.imgReferer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(screenHeight * 0.85f),
                        onPlay = {},
                        firstCardRequester = firstCardFocusRequester,
                        onDownPress = {
                            coroutineScope.launch {
                                listState.animateScrollToItem(1)
                                repeat(8) { attempt ->
                                    val rowZeroRequester = TvFocusManager.rowFocusRequesters[0]
                                    val focused = (TvFocusManager.focusFirstRow?.invoke() == true) ||
                                            TvFocusManager.requestFocus(rowZeroRequester) ||
                                            TvFocusManager.requestFocus(firstCardFocusRequester) ||
                                            TvFocusManager.requestFocus(TvFocusManager.firstCardRequester)
                                    if (focused) return@launch
                                    delay(30L * (attempt + 1))
                                }
                            }
                        },
                        appNavController = appNavController
                    )
                }
            }

            validPosts.forEachIndexed { index, row ->
                item(
                    key = row.cate.ifEmpty { "${row.row}_$index" },
                    contentType = row.row
                ) {
                    HomeMediaRow(
                        row = row,
                        rowPosition = index,
                        isLastRow = index == validPosts.lastIndex,
                        hasCarousel = hasCarousel,
                        imgReferer = homeResponse.imgReferer,
                        horizontalImageTemplate = homeResponse.imageCdnHorizontal ?: homeResponse.imageCdn,
                        verticalImageTemplate = homeResponse.imageCdnVertical ?: homeResponse.imageCdn,
                        appNavController = appNavController,
                        firstCardFocusRequester = if (index == 0) firstCardFocusRequester else null,
                        onFirstCardRequester = if (index == 0) { requester ->
                            TvFocusManager.firstCardRequester = requester
                            if (!hasCarousel) {
                                TvFocusManager.currentScreenContentRequester = requester
                            }
                        } else null,
                        onUpToCarousel = if (index == 0 && hasCarousel) {
                            {
                                if (!TvFocusManager.focusCarouselDirectly()) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(0)
                                        repeat(10) { attempt ->
                                            if (TvFocusManager.focusCarouselDirectly()) return@launch
                                            delay(30L * (attempt + 1))
                                        }
                                    }
                                }
                            }
                        } else null,
                        onDelete = { deleteId ->
                            val isWatchlist = row.cate.startsWith("Watchlist", ignoreCase = true) ||
                                    row.cate.contains("Watchlist", ignoreCase = true) ||
                                    row.cate.startsWith("My List", ignoreCase = true) ||
                                    row.cate.contains("My List", ignoreCase = true)
                            if (isWatchlist) {
                                viewModel.deleteWatchlistItem(deleteId)
                            } else {
                                viewModel.deleteContinueWatchingItem(deleteId)
                            }
                        },
                        onDeleteLastCard = { rowPos ->
                            coroutineScope.launch {
                                if (rowPos > 0) {
                                    val targetListIndex = if (hasCarousel) rowPos else (rowPos - 1)
                                    listState.animateScrollToItem(targetListIndex.coerceAtLeast(0))
                                    repeat(10) { attempt ->
                                        val focused = (TvFocusManager.rowFocusCallbacks[rowPos - 1]?.invoke() == true) ||
                                                TvFocusManager.requestFocus(TvFocusManager.rowFocusRequesters[rowPos - 1])
                                        if (focused) return@launch
                                        delay(30L * (attempt + 1))
                                    }
                                } else if (hasCarousel) {
                                    listState.animateScrollToItem(0)
                                    repeat(10) { attempt ->
                                        if (TvFocusManager.focusCarouselDirectly()) return@launch
                                        delay(30L * (attempt + 1))
                                    }
                                } else {
                                    repeat(10) { attempt ->
                                        if (TvFocusManager.requestFocus(TvFocusManager.firstCardRequester)) return@launch
                                        delay(30L * (attempt + 1))
                                    }
                                }
                            }
                        },
                        onCenterRow = { rowPos, cardCenterOffsetPx ->
                            // Delete moved focus to a neighbour in the same row. That card is
                            // already fully visible, so bring-into-view skips scrolling and
                            // the row never centres -- scroll it to centre explicitly, with
                            // the same spring the vertical centre spec uses. (Last-card
                            // delete centres because onDeleteLastCard scrolls + focuses a
                            // card that was not fully visible.)
                            coroutineScope.launch {
                                withFrameNanos { }
                                val listIndex = if (hasCarousel) rowPos + 1 else rowPos
                                val item = listState.layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.index == listIndex } ?: return@launch
                                val viewportCenter = (listState.layoutInfo.viewportStartOffset +
                                        listState.layoutInfo.viewportEndOffset) / 2f
                                val cardCenter = item.offset + cardCenterOffsetPx
                                val delta = cardCenter - viewportCenter
                                if (kotlin.math.abs(delta) > 1f) {
                                    listState.animateScrollBy(
                                        delta,
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = 650f,
                                        ),
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}