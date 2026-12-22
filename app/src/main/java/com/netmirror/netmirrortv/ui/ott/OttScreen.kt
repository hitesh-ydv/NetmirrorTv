package com.netmirror.netmirrortv.ui.ott

import android.os.SystemClock
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.netmirror.netmirrortv.ui.components.AppToast
import com.netmirror.netmirrortv.ui.home.CenterBringIntoViewSpec
import com.netmirror.netmirrortv.ui.main.LocalMainScreenActive
import com.netmirror.netmirrortv.ui.theme.NetflixSansFontFamily
import com.netmirror.netmirrortv.utils.TvFocusManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---- Layout: the grid adapts to the number of OTTs (scrolls) and to the screen width (columns) ----
private val GridHorizontalPadding = 40.dp
private val GridVerticalPadding = 28.dp
private val GridGap = 24.dp
private val MinCardWidth = 220.dp
private const val MinColumns = 2
private const val MaxColumns = 6
private const val CardAspect = 16f / 9f

// ---- Card style ----
private val CardCorner = 14.dp
private const val CardFocusedScale = 1.08f
private val CardSurface = Color(0xFF1C1C1C)
private const val FocusClickGuardMs = 400L
private val AccentRed = Color(0xFFE50914)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OttScreen(
    viewModel: OttViewModel = viewModel(),
    onNavigateToHome: () -> Unit = {}
) {

    val loading by viewModel.loading.collectAsState()
    val otts by viewModel.otts.collectAsState()
    val error by viewModel.error.collectAsState()

    val loadingFocusRequester = remember { FocusRequester() }
    val cardFocusRequesters = remember(otts) { otts.map { FocusRequester() } }
    val fallbackFirstRequester = remember { FocusRequester() }
    val firstCardFocusRequester = cardFocusRequesters.firstOrNull() ?: fallbackFirstRequester
    val gridState = rememberLazyGridState()
    var gridHasFocus by remember { mutableStateOf(false) }

    val targetIdx = if (otts.isEmpty()) {
        0
    } else {
        TvFocusManager.lastFocusedOttValue
            ?.let { saved -> otts.indexOfFirst { it.value == saved } }
            ?.takeIf { it >= 0 }
            ?: 0
    }
    val targetCardFocusRequester = cardFocusRequesters.getOrNull(targetIdx) ?: firstCardFocusRequester

    DisposableEffect(firstCardFocusRequester, targetCardFocusRequester, otts.isNotEmpty()) {
        TvFocusManager.activeScreen = TvFocusManager.ScreenTab.OTT
        TvFocusManager.ottFirstCardRequester = firstCardFocusRequester
        if (otts.isNotEmpty()) {
            if (TvFocusManager.lastFocusedOttValue != null) {
                TvFocusManager.ottLastCardRequester = targetCardFocusRequester
            }
            TvFocusManager.currentScreenContentRequester = targetCardFocusRequester
        }
        onDispose {
            if (TvFocusManager.ottFirstCardRequester === firstCardFocusRequester) {
                TvFocusManager.ottFirstCardRequester = null
            }
            if (TvFocusManager.currentScreenContentRequester === targetCardFocusRequester) {
                TvFocusManager.currentScreenContentRequester = null
            }
            if (TvFocusManager.lastFocusedContentRequester === targetCardFocusRequester ||
                TvFocusManager.lastFocusedContentRequester === TvFocusManager.ottLastCardRequester
            ) {
                TvFocusManager.lastFocusedContentRequester = null
            }
            TvFocusManager.ottLastCardRequester = null
        }
    }

    // Drawer -> OTT transfer: the last-focused card may be scrolled off-screen
    // and disposed, so scroll it back into the grid first, then focus it.
    // (A bare requestFocus on its requester would just throw and the drawer
    // would keep focus.) The transfer engine verifies the landing.
    val ottCoroutineScope = rememberCoroutineScope()
    val ottsState by rememberUpdatedState(otts)
    val cardRequestersState by rememberUpdatedState(cardFocusRequesters)
    val loadingState by rememberUpdatedState(loading)
    val gridHasFocusState by rememberUpdatedState(gridHasFocus)
    DisposableEffect(Unit) {
        val callback: () -> Boolean = {
            val currentOtts = ottsState
            when {
                loadingState || currentOtts.isEmpty() -> false
                gridHasFocusState -> true
                else -> {
                    val idx = TvFocusManager.lastFocusedOttValue
                        ?.let { saved -> currentOtts.indexOfFirst { it.value == saved } }
                        ?.takeIf { it >= 0 } ?: 0
                    ottCoroutineScope.launch {
                        if (gridState.layoutInfo.totalItemsCount > 0 &&
                            gridState.layoutInfo.visibleItemsInfo.none { it.index == idx }
                        ) {
                            gridState.scrollToItem(idx)
                        }
                        repeat(8) {
                            if (TvFocusManager.requestFocus(cardRequestersState.getOrNull(idx))) {
                                return@launch
                            }
                            delay(40L)
                        }
                    }
                    true
                }
            }
        }
        TvFocusManager.focusOttContent = callback
        onDispose {
            if (TvFocusManager.focusOttContent === callback) {
                TvFocusManager.focusOttContent = null
            }
        }
    }

    val mainActive = LocalMainScreenActive.current
    val isMainActiveState by rememberUpdatedState(mainActive)

    LaunchedEffect(loading, otts, cardFocusRequesters, mainActive) {
        suspend fun focusAndVerifyCard(req: FocusRequester): Boolean {
            if (!isMainActiveState || !TvFocusManager.requestFocus(req)) return false
            withFrameNanos { }
            delay(50L)
            return isMainActiveState && gridHasFocus
        }

        if (!mainActive ||
            TvFocusManager.activeScreen != TvFocusManager.ScreenTab.OTT ||
            TvFocusManager.isDrawerFocused ||
            TvFocusManager.isUpdateDialogOpen
        ) {
            return@LaunchedEffect
        }
        withFrameNanos { }
        if (loading || otts.isEmpty()) {
            repeat(8) { attempt ->
                if (!isMainActiveState || TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen) return@LaunchedEffect
                if (TvFocusManager.requestFocus(loadingFocusRequester)) return@LaunchedEffect
                delay(30L * (attempt + 1))
            }
        } else {
            val resolvedIdx = TvFocusManager.lastFocusedOttValue
                ?.let { saved -> otts.indexOfFirst { it.value == saved } }
                ?.takeIf { it >= 0 }
                ?: 0
            val targetReq = cardFocusRequesters.getOrNull(resolvedIdx) ?: firstCardFocusRequester
            TvFocusManager.currentScreenContentRequester = targetReq
            if (TvFocusManager.lastFocusedOttValue != null) {
                TvFocusManager.ottLastCardRequester = targetReq
            }
            repeat(12) { attempt ->
                if (!isMainActiveState || TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen) return@LaunchedEffect
                // With many OTTs the saved card can be off-screen (not composed yet): scroll it in first.
                if (gridState.layoutInfo.totalItemsCount > 0 &&
                    gridState.layoutInfo.visibleItemsInfo.none { it.index == resolvedIdx }
                ) {
                    gridState.scrollToItem(resolvedIdx)
                }
                if (focusAndVerifyCard(targetReq)) return@LaunchedEffect
                delay(30L * (attempt + 1))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            // Static ambient glow + depth, drawn once.
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(listOf(Color(0xFF111111), Color.Black))
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(AccentRed.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.25f, 0f),
                        radius = size.width * 0.65f
                    )
                )
            }
            .padding(start = 100.dp)
    ) {

        if (loading || otts.isEmpty()) {
            DisposableEffect(loadingFocusRequester) {
                TvFocusManager.currentScreenContentRequester = loadingFocusRequester
                onDispose {
                    if (TvFocusManager.currentScreenContentRequester === loadingFocusRequester) {
                        TvFocusManager.currentScreenContentRequester = null
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(loadingFocusRequester)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        when {
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft -> {
                                TvFocusManager.requestDrawerFocus()
                                true
                            }
                            // Placeholder: consume other D-pad keys so focus
                            // search cannot jump into the drawer.
                            event.type == KeyEventType.KeyDown &&
                                    (event.key == Key.DirectionUp ||
                                            event.key == Key.DirectionDown ||
                                            event.key == Key.DirectionRight) -> true
                            else -> false
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (loading) {
                    CircularProgressIndicator(color = AccentRed)
                } else if (error == null) {
                    Text(
                        text = "No platforms available",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NetflixSansFontFamily
                    )
                }
            }
        } else {

            Column(modifier = Modifier.fillMaxSize()) {

                OttHeader(count = otts.size)

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    // More OTTs -> the grid just scrolls. Wider screen -> more columns.
                    val columns = remember(maxWidth) {
                        val usable = maxWidth - GridHorizontalPadding * 2
                        ((usable + GridGap) / (MinCardWidth + GridGap))
                            .toInt()
                            .coerceIn(MinColumns, MaxColumns)
                    }

                    // Same spring-centred scrolling as the Home rows.
                    CompositionLocalProvider(LocalBringIntoViewSpec provides CenterBringIntoViewSpec) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            state = gridState,
                            contentPadding = PaddingValues(
                                horizontal = GridHorizontalPadding,
                                vertical = GridVerticalPadding
                            ),
                            horizontalArrangement = Arrangement.spacedBy(GridGap),
                            verticalArrangement = Arrangement.spacedBy(GridGap),
                            modifier = Modifier
                                .fillMaxSize()
                                .onFocusChanged { gridHasFocus = it.hasFocus }
                        ) {
                            itemsIndexed(
                                items = otts,
                                key = { index, item -> "${item.value}_$index" },
                                contentType = { _, _ -> "ott" }
                            ) { index, item ->
                                val cardRequester = cardFocusRequesters.getOrNull(index)

                                OttCard(
                                    image = item.img,
                                    isFirstInRow = index % columns == 0,
                                    isFirstRow = index < columns,
                                    isLastRow = index + columns >= otts.size,
                                    focusRequester = cardRequester,
                                    onFocused = {
                                        TvFocusManager.lastFocusedOttValue = item.value
                                        TvFocusManager.ottLastCardRequester = cardRequester
                                        TvFocusManager.currentScreenContentRequester = cardRequester
                                    },
                                    onClick = {
                                        Log.d("OTT", "Clicked: ${item.value}")
                                        TvFocusManager.lastFocusedOttValue = item.value
                                        TvFocusManager.ottLastCardRequester = cardRequester
                                        TvFocusManager.clearHomeFocusState()
                                        viewModel.saveSelectedOtt(item.value)
                                        onNavigateToHome()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (error != null) {
            AppToast(
                title = "Network Error",
                message = "OTT Page Loading Fail, Retry after some times.",
                durationMs = 30000L,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun OttHeader(count: Int) {
    Column(
        modifier = Modifier.padding(
            start = GridHorizontalPadding,
            top = 36.dp,
            bottom = 4.dp
        )
    ) {
        Text(
            text = "Choose your OTT",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NetflixSansFontFamily
        )
        Text(
            text = "$count OTTs",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 14.sp,
            fontFamily = NetflixSansFontFamily,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/**
 * Premium OTT card.
 * One animated focus fraction drives scale, dimming, sheen and border. It is only read
 * inside graphicsLayer / draw lambdas, so focus animation never recomposes the card.
 */
@Composable
private fun OttCard(
    image: String,
    isFirstInRow: Boolean = false,
    isFirstRow: Boolean = false,
    isLastRow: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    val cardFocusRequester = focusRequester ?: remember { FocusRequester() }
    val context = LocalContext.current

    var focused by remember { mutableStateOf(false) }
    // Ignore a click that lands right after focus arrives (e.g. coming from the drawer).
    var lastFocusGainTime by remember { mutableLongStateOf(0L) }

    val focus = animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "ottFocus"
    )

    val guardedClick: () -> Unit = {
        if (SystemClock.uptimeMillis() - lastFocusGainTime >= FocusClickGuardMs) {
            onClick()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(CardAspect)
            .focusRequester(cardFocusRequester)
            // Focused card is drawn above its neighbours so its scale is never covered.
            .zIndex(if (focused) 1f else 0f)
            .graphicsLayer {
                val s = 1f + (CardFocusedScale - 1f) * focus.value
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(CardCorner))
            .background(CardSurface)
            .drawWithContent {
                drawContent()
                val f = focus.value
                val radius = CardCorner.toPx()

                // Unfocused cards are slightly dimmed so the focused one pops.
                if (f < 0.99f) {
                    drawRect(Color.Black.copy(alpha = 0.30f * (1f - f)))
                }
                // Diagonal sheen on focus.
                if (f > 0.01f) {
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f * f), Color.Transparent),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                }
                // Border: hairline -> bright ring.
                val w = lerp(1f, 2.5f, f).dp.toPx()
                drawRoundRect(
                    color = lerpColor(Color.White.copy(alpha = 0.10f), Color.White, f),
                    topLeft = Offset(w / 2f, w / 2f),
                    size = Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(radius - w / 2f),
                    style = Stroke(width = w)
                )
            }
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) {
                    lastFocusGainTime = SystemClock.uptimeMillis()
                    TvFocusManager.lastFocusedContentRequester = cardFocusRequester
                    onFocused()
                }
            }
            .onPreviewKeyEvent { event ->
                when {
                    isFirstInRow &&
                            event.type == KeyEventType.KeyDown &&
                            event.key == Key.DirectionLeft -> {
                        TvFocusManager.requestDrawerFocus()
                        true
                    }
                    isFirstRow &&
                            event.type == KeyEventType.KeyDown &&
                            event.key == Key.DirectionUp -> {
                        // Top edge: consume so focus search cannot jump
                        // into the drawer.
                        true
                    }
                    isLastRow &&
                            event.type == KeyEventType.KeyDown &&
                            event.key == Key.DirectionDown -> {
                        // Bottom edge: consume so focus search cannot jump
                        // to the drawer account logo.
                        true
                    }
                    event.type == KeyEventType.KeyUp &&
                            (event.key == Key.DirectionCenter ||
                                    event.key == Key.Enter ||
                                    event.key == Key.NumPadEnter) -> {
                        guardedClick()
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(guardedClick) {
                detectTapGestures(onTap = { guardedClick() })
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick {
                    guardedClick()
                    true
                }
            }
            .focusable()
    ) {
        AsyncImage(
            model = remember(image) {
                ImageRequest.Builder(context)
                    .data(image)
                    .crossfade(180)
                    .build()
            },
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}