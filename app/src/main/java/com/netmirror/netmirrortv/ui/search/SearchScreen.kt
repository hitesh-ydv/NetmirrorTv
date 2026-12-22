package com.netmirror.netmirrortv.ui.search

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import android.os.SystemClock
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.zIndex
import androidx.tv.material3.CardBorder
import androidx.tv.material3.CardColors
import androidx.tv.material3.CardScale
import androidx.tv.material3.CardShape
import com.netmirror.netmirrortv.ui.home.CenterBringIntoViewSpec
import com.netmirror.netmirrortv.ui.home.RowCardShape
import com.netmirror.netmirrortv.ui.home.resolveCardImageUrl
import com.netmirror.netmirrortv.ui.theme.NetflixSansFontFamily
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.netmirror.netmirrortv.ui.main.LocalMainScreenActive
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.netmirror.netmirrortv.model.SearchItem
import com.netmirror.netmirrortv.utils.Constants
import com.netmirror.netmirrortv.utils.TvFocusManager
import com.netmirror.netmirrortv.datastore.AppPreferences
import com.netmirror.netmirrortv.ui.home.CardSpacing
import com.netmirror.netmirrortv.ui.home.LandscapeAspectRatio
import com.netmirror.netmirrortv.ui.home.PortraitAspectRatio
import com.netmirror.netmirrortv.ui.home.RowEndPadding
import com.netmirror.netmirrortv.ui.home.RowStartPadding
import com.netmirror.netmirrortv.ui.home.calculateCardWidth

import androidx.navigation.NavHostController
import com.netmirror.netmirrortv.navigation.Routes
import com.netmirror.netmirrortv.ui.components.AppToast
import kotlinx.coroutines.delay

// Search bar accent (glow, cursor, debounce line)
private val SearchAccentColor = Color(0xFFE50914)

// Card style is identical to HomeMediaRows (shape, spring scroll and URL resolver are imported from ui.home)
private const val CardFocusedScale = 1.06f
private val CardRingColor = Color.White
private val CardRingWidth = 2.dp
private val CardContainerColor = Color(0xFF202020)
private val CardFocusedContainerColor = Color(0xFF303030)
private const val PosterFadeMs = 180
private const val FocusClickGuardMs = 400L

// ---------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    appNavController: NavHostController? = null,
    onItemClick: (SearchItem) -> Unit = { item ->
        appNavController?.navigate(Routes.details(item.id))
    },
    viewModel: SearchViewModel = viewModel()
) {
    val loading by viewModel.loading.collectAsState()
    val searchResult by viewModel.searchResult.collectAsState()
    val error by viewModel.error.collectAsState()

    val selectedOtt by com.netmirror.netmirrortv.utils.AppSession.selectedOtt.collectAsState()
    var lastOtt by rememberSaveable { mutableStateOf(selectedOtt) }

    var query by rememberSaveable { mutableStateOf("") }
    var lastSearchedQuery by rememberSaveable { mutableStateOf<String?>(null) }
    val searchFieldFocusRequester = remember { FocusRequester() }
    val rowState = rememberLazyListState()
    var isSearchFieldFocused by remember { mutableStateOf(false) }

    val results = searchResult?.searchResult.orEmpty()
    val resultError = searchResult?.error.orEmpty()
    val cardFocusRequesters = remember(results) { results.map { FocusRequester() } }
    var lastFocusedIndex by remember(results) { mutableIntStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    val debounceProgress = remember { Animatable(0f) }
    var rowHasFocus by remember { mutableStateOf(false) }

    // CardDefaults.border/colors are @Composable (they cache internally) -> build once, share across cards.
    val cardBorder = CardDefaults.border(
        focusedBorder = Border(
            border = BorderStroke(width = CardRingWidth, color = CardRingColor),
            shape = RowCardShape
        )
    )
    val cardColors = CardDefaults.colors(
        containerColor = CardContainerColor,
        focusedContainerColor = CardFocusedContainerColor
    )
    val cardScale = remember { CardDefaults.scale(focusedScale = CardFocusedScale) }
    val cardShape = remember { CardDefaults.shape(shape = RowCardShape) }
    // Read only in graphicsLayer -> the heading fade never recomposes the screen.
    val titleAlpha = animateFloatAsState(
        targetValue = if (rowHasFocus) 1f else 0.7f,
        animationSpec = tween(220),
        label = "rowTitleAlpha"
    )

    // True when ANY element of this screen (field, clear button, card) really holds focus.
    var screenHasFocus by remember { mutableStateOf(false) }
    val screenHasFocusState by rememberUpdatedState(screenHasFocus)
    val mainActive = LocalMainScreenActive.current
    val isMainActiveState by rememberUpdatedState(mainActive)

    var restoreTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME, LocalLifecycleOwner.current) {
        if (!isMainActiveState) return@LifecycleEventEffect
        TvFocusManager.activeScreen = TvFocusManager.ScreenTab.SEARCH
        TvFocusManager.searchFieldRequester = searchFieldFocusRequester
        TvFocusManager.currentScreenContentRequester =
            TvFocusManager.searchLastCardRequester ?: searchFieldFocusRequester
        restoreTick++
    }

    // MainScreen is kept alive under Details/Player. When it becomes active again, wait for the
    // Details exit transition to finish, then re-run the focus restore if focus isn't already here.
    var wasMainActive by remember { mutableStateOf(mainActive) }
    LaunchedEffect(mainActive) {
        if (!mainActive) {
            wasMainActive = false
        } else if (!wasMainActive) {
            wasMainActive = true
            delay(300L)
            TvFocusManager.activeScreen = TvFocusManager.ScreenTab.SEARCH
            TvFocusManager.searchFieldRequester = searchFieldFocusRequester
            TvFocusManager.currentScreenContentRequester =
                TvFocusManager.searchLastCardRequester ?: searchFieldFocusRequester
            if (!screenHasFocusState) {
                restoreTick++
            }
        }
    }

    DisposableEffect(searchFieldFocusRequester) {
        TvFocusManager.activeScreen = TvFocusManager.ScreenTab.SEARCH
        TvFocusManager.searchFieldRequester = searchFieldFocusRequester
        TvFocusManager.currentScreenContentRequester = searchFieldFocusRequester
        onDispose {
            if (TvFocusManager.searchFieldRequester === searchFieldFocusRequester) {
                TvFocusManager.searchFieldRequester = null
            }
            if (TvFocusManager.currentScreenContentRequester === searchFieldFocusRequester) {
                TvFocusManager.currentScreenContentRequester = null
            }
            // Do not leave the shared content requester pointing at this
            // screen's disposed field/card for the next screen's chain.
            if (TvFocusManager.lastFocusedContentRequester === searchFieldFocusRequester ||
                TvFocusManager.lastFocusedContentRequester === TvFocusManager.searchLastCardRequester
            ) {
                TvFocusManager.lastFocusedContentRequester = null
            }
            TvFocusManager.searchLastCardRequester = null
        }
    }

    // Coordinated focus placement: restore last clicked search card when returning from DetailsScreen,
    // otherwise focus the SearchField unless user has opened the drawer or a dialog.
    LaunchedEffect(results, restoreTick, mainActive) {
        // requestFocus() can report success and still lose focus (e.g. Details is still
        // leaving), so only treat it as done once this screen really has focus.
        suspend fun focusAndVerify(req: FocusRequester?): Boolean {
            if (!isMainActiveState || !TvFocusManager.requestFocus(req)) return false
            withFrameNanos { }
            delay(60L)
            return isMainActiveState && screenHasFocus
        }
        if (!mainActive ||
            TvFocusManager.activeScreen != TvFocusManager.ScreenTab.SEARCH ||
            TvFocusManager.isDrawerFocused ||
            TvFocusManager.isUpdateDialogOpen
        ) {
            return@LaunchedEffect
        }
        val targetId = TvFocusManager.lastFocusedSearchCardId
        if (targetId != null) {
            val targetIndex = results.indexOfFirst { it.id == targetId }
            if (targetIndex != -1) {
                val targetReq = cardFocusRequesters.getOrNull(targetIndex)
                if (targetReq != null) {
                    TvFocusManager.searchLastCardRequester = targetReq
                    withFrameNanos { }
                    if (rowState.layoutInfo.totalItemsCount > 0 &&
                        rowState.layoutInfo.visibleItemsInfo.none { it.index == targetIndex }
                    ) {
                        rowState.scrollToItem(targetIndex)
                    }
                    repeat(12) { attempt ->
                        if (!isMainActiveState || TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen) {
                            return@LaunchedEffect
                        }
                        if (focusAndVerify(targetReq)) return@LaunchedEffect
                        delay(35L * (attempt + 1))
                    }
                    return@LaunchedEffect
                }
            }
        }
        if (!isSearchFieldFocused) {
            withFrameNanos { }
            repeat(12) { attempt ->
                if (!isMainActiveState || TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen || isSearchFieldFocused) {
                    return@LaunchedEffect
                }
                if (focusAndVerify(searchFieldFocusRequester)) return@LaunchedEffect
                delay(35L * (attempt + 1))
            }
        }
    }

    // When OTT changes (like Navbar and Home), reload search results for the current query
    LaunchedEffect(selectedOtt) {
        if (selectedOtt != lastOtt) {
            lastOtt = selectedOtt
            lastSearchedQuery = query
            TvFocusManager.lastFocusedSearchCardId = null
            runCatching { rowState.scrollToItem(0) }
            viewModel.search(query)
        }
    }

    // Debouncing on text input: wait 3.5s after typing stops before triggering search with loader.
    // The progress line in the search bar fills during this window.
    LaunchedEffect(query) {
        if (query != lastSearchedQuery || searchResult == null) {
            if (query.isBlank()) {
                debounceProgress.snapTo(0f)
                lastSearchedQuery = ""
                viewModel.search("")
            } else {
                debounceProgress.snapTo(0f)
                debounceProgress.animateTo(1f, tween(durationMillis = 3500, easing = LinearEasing))
                if (query != lastSearchedQuery || searchResult == null) {
                    lastSearchedQuery = query
                    viewModel.search(query)
                }
                debounceProgress.snapTo(0f)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onFocusChanged { screenHasFocus = it.hasFocus }
                .background(Color.Black)
                .padding(start = 100.dp, top = 30.dp, bottom = 30.dp)
        ) {
            SearchField(
                query = query,
                onQueryChange = {
                    query = it
                    TvFocusManager.lastFocusedSearchCardId = null
                    TvFocusManager.searchLastCardRequester = null
                },
                focusRequester = searchFieldFocusRequester,
                onSearch = {
                    if (query.isNotBlank() && query != lastSearchedQuery) {
                        lastSearchedQuery = query
                        viewModel.search(query)
                    }
                    coroutineScope.launch { debounceProgress.snapTo(0f) }
                },
                progress = { debounceProgress.value },
                onFocusChanged = { focused ->
                    isSearchFieldFocused = focused
                },
                onDownPressed = {
                    val lastReq = cardFocusRequesters.getOrNull(lastFocusedIndex)
                    if (TvFocusManager.requestFocus(lastReq)) {
                        true
                    } else {
                        val visibleIndex = rowState.firstVisibleItemIndex
                        val visibleReq = cardFocusRequesters.getOrNull(visibleIndex)
                        if (TvFocusManager.requestFocus(visibleReq)) {
                            true
                        } else if (TvFocusManager.requestFocus(cardFocusRequesters.firstOrNull())) {
                            true
                        } else if (cardFocusRequesters.isNotEmpty()) {
                            coroutineScope.launch {
                                rowState.scrollToItem(0)
                                repeat(6) {
                                    if (TvFocusManager.requestFocus(cardFocusRequesters.firstOrNull())) return@launch
                                    delay(30L)
                                }
                            }
                            true
                        } else {
                            false
                        }
                    }
                }
            )

            Spacer(Modifier.height(28.dp))

            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }

                error != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Text(
                            text = error ?: "Search Page Loading Fail, Retry after some times.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = NetflixSansFontFamily,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                results.isEmpty() -> {
                    val displayedQuery = lastSearchedQuery ?: query
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Text(
                            text = if (displayedQuery.isBlank()) resultError else "No results found for \"$displayedQuery\"",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = NetflixSansFontFamily,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                else -> {
                    val heading = searchResult?.head
                        ?: if ((lastSearchedQuery ?: query).isBlank()) "Top Searches" else "Results"

                    Text(
                        text = heading,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NetflixSansFontFamily,
                        modifier = Modifier
                            .padding(start = RowStartPadding)
                            .graphicsLayer { alpha = titleAlpha.value }
                    )

                    Spacer(Modifier.height(16.dp))

                    val imgTemplate = searchResult?.imgcdn.orEmpty()
                    val imgReferer = searchResult?.imgReferer
                    val isPortraitRow = searchResult?.row.equals("v", ignoreCase = true)

                    val density = LocalDensity.current
                    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
                    val fallbackAvailableWidth = screenWidth - 100.dp

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val availableWidth = if (maxWidth > 0.dp && maxWidth != Dp.Infinity) {
                            maxWidth
                        } else {
                            fallbackAvailableWidth
                        }
                        val cardWidth = remember(availableWidth, isPortraitRow) { calculateCardWidth(availableWidth, isPortraitRow) }
                        val aspectRatioValue = if (isPortraitRow) PortraitAspectRatio else LandscapeAspectRatio
                        val widthPx = remember(cardWidth, density) { with(density) { cardWidth.toPx() }.toInt() }
                        val heightPx = remember(widthPx, aspectRatioValue) { (widthPx / aspectRatioValue).toInt() }

                        CompositionLocalProvider(LocalBringIntoViewSpec provides CenterBringIntoViewSpec) {
                            LazyRow(
                                state = rowState,
                                horizontalArrangement = Arrangement.spacedBy(CardSpacing),
                                contentPadding = PaddingValues(start = RowStartPadding, end = RowEndPadding),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { rowHasFocus = it.hasFocus }
                            ) {
                                itemsIndexed(
                                    items = results,
                                    key = { _, item -> item.id },
                                    contentType = { _, _ -> if (isPortraitRow) "portrait" else "landscape" }
                                ) { index, item ->
                                    val cardRequester = cardFocusRequesters.getOrNull(index)
                                    val onFocused: () -> Unit = remember(index) { { lastFocusedIndex = index } }
                                    val onUp: () -> Unit = remember(searchFieldFocusRequester) {
                                        { TvFocusManager.requestFocus(searchFieldFocusRequester) }
                                    }
                                    SearchResultCard(
                                        item = item,
                                        imageUrl = remember(imgTemplate, item.id) { resolveCardImageUrl(imgTemplate, item.id) },
                                        imgReferer = imgReferer,
                                        isFirstInRow = index == 0,
                                        cardWidth = cardWidth,
                                        aspectRatio = aspectRatioValue,
                                        widthPx = widthPx,
                                        heightPx = heightPx,
                                        border = cardBorder,
                                        colors = cardColors,
                                        scale = cardScale,
                                        shape = cardShape,
                                        focusRequester = cardRequester,
                                        onFocused = onFocused,
                                        onUpPressed = onUp,
                                        onClick = {
                                            TvFocusManager.lastFocusedContentRequester = cardRequester
                                            TvFocusManager.searchLastCardRequester = cardRequester
                                            TvFocusManager.lastFocusedSearchCardId = item.id
                                            TvFocusManager.lastFocusedHomeCardId = null
                                            TvFocusManager.lastFocusedHomeRowPosition = null
                                            TvFocusManager.isCarouselLastFocused = false
                                            onItemClick(item)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (error != null) {
            AppToast(
                title = "Network Error",
                message = "Search Page Loading Fail, Retry after some times.",
                durationMs = 30000L,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            )
        }
    }
}

private val SearchBarRadius = 8.dp
private val SearchBarHeight = 50.dp
private val BarIdleTop = Color(0xFF242424)
private val BarIdleBottom = Color(0xFF181818)
private val BarFocusTop = Color(0xFF333333)
private val BarFocusBottom = Color(0xFF1E1E1E)

/**
 * Premium Netflix-TV style search bar.
 *
 * - Vertical gradient glass surface, hairline border when idle.
 * - On focus: soft scale-up, red glow halo, bright accent border, brighter surface.
 * - Thin accent progress line along the bottom fills during the debounce window, so the
 *   user can see a search is about to fire.
 *
 * Everything animated is read only in draw / graphicsLayer lambdas (no recomposition
 * while animating).
 */
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit = {},
    onDownPressed: () -> Boolean = { false },
    onSearch: () -> Unit = {},
    progress: () -> Float = { 0f }
) {
    var fieldFocused by remember { mutableStateOf(false) }
    var clearFocused by remember { mutableStateOf(false) }
    val active = fieldFocused || clearFocused
    val keyboard = LocalSoftwareKeyboardController.current

    // ---- Keyboard show/hide, Android TV + Fire TV ----
    // Android TV's IME consumes Back itself and hides, and reports IME
    // insets. Fire TV's keyboard often passes Back through to the app
    // instead and may not report insets, so visibility is tracked two ways:
    // real insets when the device reports them, otherwise assumed from
    // field focus plus our own hide calls.
    val density = LocalDensity.current
    // WindowInsets.ime is a @Composable getter: capture the instance here,
    // then read its (snapshot-backed) values inside derivedStateOf.
    val imeInsets = WindowInsets.ime
    val imeVisible by remember {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    var imeInsetsSeen by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible) {
        if (imeVisible) imeInsetsSeen = true
    }
    var keyboardAssumedShown by remember { mutableStateOf(false) }
    val keyboardOpen = if (imeInsetsSeen) imeVisible else keyboardAssumedShown

    fun hideKeyboard() {
        keyboard?.hide()
        keyboardAssumedShown = false
    }

    // Back while the keyboard is open hides it. On Android TV the IME
    // usually consumes Back before this ever runs; on Fire TV this is what
    // makes Back close the keyboard. Disabled while closed, so Back then
    // navigates back normally.
    BackHandler(enabled = keyboardOpen) { hideKeyboard() }

    // Moving focus out of the search bar (Down to results, Left to drawer)
    // or leaving the screen must not leave the keyboard floating.
    LaunchedEffect(active) {
        if (!active) hideKeyboard()
    }
    DisposableEffect(Unit) {
        onDispose { keyboard?.hide() }
    }

    val focusFraction = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "searchFocus"
    )

    Box(modifier = Modifier.padding(end = 24.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(SearchBarHeight)
                .graphicsLayer {
                    val s = 1f + 0.015f * focusFraction.value
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .drawBehind {
                    val f = focusFraction.value
                    val radius = CornerRadius(SearchBarRadius.toPx())

                    // Glow halo (3 soft rings)
                    if (f > 0.01f) {
                        for (i in 1..3) {
                            val grow = i * 5.dp.toPx() * f
                            drawRoundRect(
                                color = SearchAccentColor.copy(alpha = 0.14f * f / i),
                                topLeft = Offset(-grow, -grow),
                                size = androidx.compose.ui.geometry.Size(
                                    size.width + grow * 2f,
                                    size.height + grow * 2f
                                ),
                                cornerRadius = CornerRadius(radius.x + grow),
                                style = Stroke(width = 5.dp.toPx())
                            )
                        }
                    }

                    // Glass surface
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                lerp(BarIdleTop, BarFocusTop, f),
                                lerp(BarIdleBottom, BarFocusBottom, f)
                            )
                        ),
                        cornerRadius = radius
                    )

                    // Border: hairline -> accent
                    val w = (0.75f + 1.25f * f).dp.toPx()
                    drawRoundRect(
                        color = lerp(Color.White.copy(alpha = 0.10f), SearchAccentColor, f),
                        topLeft = Offset(w / 2f, w / 2f),
                        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                        cornerRadius = radius,
                        style = Stroke(width = w)
                    )

                    // Debounce progress line
                    val p = progress().coerceIn(0f, 1f)
                    if (p > 0.001f) {
                        val inset = 20.dp.toPx()
                        val lineH = 2.dp.toPx()
                        drawRoundRect(
                            color = SearchAccentColor.copy(alpha = 0.9f),
                            topLeft = Offset(inset, size.height - lineH - 4.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(
                                (size.width - inset * 2f) * p,
                                lineH
                            ),
                            cornerRadius = CornerRadius(lineH / 2f)
                        )
                    }
                }
                .padding(horizontal = 18.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { alpha = 0.55f + 0.45f * focusFraction.value }
            )

            Spacer(Modifier.width(14.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search for shows, movies, genres...",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 18.sp,
                        fontFamily = NetflixSansFontFamily,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NetflixSansFontFamily
                    ),
                    cursorBrush = SolidColor(SearchAccentColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        hideKeyboard()
                        onSearch()
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            fieldFocused = focusState.isFocused
                            if (focusState.isFocused) keyboardAssumedShown = true
                            onFocusChanged(focusState.isFocused || clearFocused)
                            if (focusState.isFocused) {
                                TvFocusManager.searchFieldRequester = focusRequester
                                TvFocusManager.lastFocusedSearchCardId = null
                                TvFocusManager.searchLastCardRequester = null
                                TvFocusManager.lastFocusedContentRequester = focusRequester
                            }
                        }
                        .onPreviewKeyEvent { event ->
                            when {
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown ->
                                    onDownPressed()
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft -> {
                                    TvFocusManager.requestDrawerFocus()
                                    true
                                }
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> {
                                    // Top edge: consume so focus search cannot
                                    // jump into the drawer.
                                    true
                                }
                                event.type == KeyEventType.KeyDown &&
                                        event.key == Key.Back && keyboardOpen -> {
                                    // Fire TV delivers Back to the app while
                                    // its keyboard is open: hide it here.
                                    hideKeyboard()
                                    true
                                }
                                event.type == KeyEventType.KeyDown &&
                                        (event.key == Key.DirectionCenter ||
                                                event.key == Key.Enter ||
                                                event.key == Key.NumPadEnter) &&
                                        !keyboardOpen -> {
                                    // Reopen after Back hid it (field kept focus).
                                    keyboard?.show()
                                    keyboardAssumedShown = true
                                    true
                                }
                                else -> false
                            }
                        }
                )
            }

            if (query.isNotEmpty()) {
                Spacer(Modifier.width(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (clearFocused) Color.White else Color.White.copy(alpha = 0.12f))
                        .onFocusChanged {
                            clearFocused = it.isFocused
                            onFocusChanged(fieldFocused || it.isFocused)
                        }
                        .onPreviewKeyEvent { event ->
                            when {
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown ->
                                    onDownPressed()
                                event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> true
                                event.type == KeyEventType.KeyDown &&
                                        event.key == Key.Back && keyboardOpen -> {
                                    hideKeyboard()
                                    true
                                }
                                else -> false
                            }
                        }
                        .clickable {
                            onQueryChange("")
                            TvFocusManager.requestFocus(focusRequester)
                        }
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = if (clearFocused) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    item: SearchItem,
    imageUrl: String,
    imgReferer: String? = null,
    isFirstInRow: Boolean,
    cardWidth: Dp,
    aspectRatio: Float,
    widthPx: Int,
    heightPx: Int,
    border: CardBorder,
    colors: CardColors,
    scale: CardScale,
    shape: CardShape,
    focusRequester: FocusRequester? = null,
    onFocused: () -> Unit = {},
    onUpPressed: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val cardFocusRequester = focusRequester ?: remember { FocusRequester() }
    val context = LocalContext.current

    // Same guards as HomeMediaCard: ignore a click that lands right after the card gained focus.
    var lastFocusGainTime by remember { mutableLongStateOf(0L) }
    // Focused card is drawn above its neighbours so its scaled edge + ring are never clipped.
    var isCardFocused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .aspectRatio(aspectRatio)
            .zIndex(if (isCardFocused) 1f else 0f)
    ) {
        Card(
            onClick = {
                if (SystemClock.uptimeMillis() - lastFocusGainTime < FocusClickGuardMs) {
                    return@Card
                }
                onClick()
            },
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(cardFocusRequester)
                .onFocusChanged { focusState ->
                    isCardFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        lastFocusGainTime = SystemClock.uptimeMillis()
                        TvFocusManager.lastFocusedContentRequester = cardFocusRequester
                        TvFocusManager.searchLastCardRequester = cardFocusRequester
                        TvFocusManager.lastFocusedSearchCardId = item.id
                        TvFocusManager.lastFocusedHomeCardId = null
                        TvFocusManager.lastFocusedHomeRowPosition = null
                        TvFocusManager.isCarouselLastFocused = false
                        onFocused()
                    }
                }
                .onPreviewKeyEvent { event ->
                    // Swallow a stray Center/Enter KeyUp right after focus arrives (e.g. from the keyboard).
                    if (event.type == KeyEventType.KeyUp &&
                        (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                        SystemClock.uptimeMillis() - lastFocusGainTime < FocusClickGuardMs
                    ) {
                        return@onPreviewKeyEvent true
                    }
                    if (event.type == KeyEventType.KeyDown) {
                        when {
                            isFirstInRow && event.key == Key.DirectionLeft -> {
                                TvFocusManager.requestDrawerFocus()
                                true
                            }
                            event.key == Key.DirectionUp -> {
                                onUpPressed?.invoke()
                                true
                            }
                            event.key == Key.DirectionDown -> {
                                // Only row: consume so focus search cannot
                                // jump to the drawer account logo.
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
            shape = shape,
            border = border,
            colors = colors,
            scale = scale,
        ) {
            Box {
                AsyncImage(
                    model = remember(imageUrl, widthPx, heightPx, imgReferer) {
                        ImageRequest.Builder(context)
                            .data(imageUrl)
                            .size(Size(widthPx, heightPx))
                            .precision(Precision.INEXACT)
                            .allowRgb565(true)
                            .apply {
                                if (!imgReferer.isNullOrBlank()) {
                                    setHeader("Referer", imgReferer)
                                }
                                setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                            }
                            .crossfade(PosterFadeMs)
                            .build()
                    },
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}