package com.netmirror.netmirrortv.ui.ott

import android.os.SystemClock
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.netmirror.netmirrortv.ui.theme.NetflixSansFontFamily
import com.netmirror.netmirrortv.utils.TvFocusManager
import kotlinx.coroutines.delay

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

    DisposableEffect(firstCardFocusRequester) {
        TvFocusManager.activeScreen = TvFocusManager.ScreenTab.OTT
        TvFocusManager.ottFirstCardRequester = firstCardFocusRequester
        onDispose {
            if (TvFocusManager.ottFirstCardRequester === firstCardFocusRequester) {
                TvFocusManager.ottFirstCardRequester = null
            }
            TvFocusManager.ottLastCardRequester = null
        }
    }

    LaunchedEffect(loading, otts, cardFocusRequesters) {
        if (TvFocusManager.activeScreen != TvFocusManager.ScreenTab.OTT ||
            TvFocusManager.isDrawerFocused ||
            TvFocusManager.isUpdateDialogOpen
        ) {
            return@LaunchedEffect
        }
        withFrameNanos { }
        if (loading || otts.isEmpty()) {
            repeat(8) { attempt ->
                if (TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen) return@LaunchedEffect
                if (TvFocusManager.requestFocus(loadingFocusRequester)) return@LaunchedEffect
                delay(30L * (attempt + 1))
            }
        } else {
            val targetIdx = TvFocusManager.lastFocusedOttValue
                ?.let { saved -> otts.indexOfFirst { it.value == saved } }
                ?.takeIf { it >= 0 }
                ?: 0
            val targetReq = cardFocusRequesters.getOrNull(targetIdx) ?: firstCardFocusRequester
            TvFocusManager.currentScreenContentRequester = targetReq
            repeat(10) { attempt ->
                if (TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen) return@LaunchedEffect
                // With many OTTs the saved card can be off-screen (not composed yet): scroll it in first.
                if (gridState.layoutInfo.totalItemsCount > 0 &&
                    gridState.layoutInfo.visibleItemsInfo.none { it.index == targetIdx }
                ) {
                    gridState.scrollToItem(targetIdx)
                }
                if (TvFocusManager.requestFocus(targetReq)) return@LaunchedEffect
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
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                            TvFocusManager.moveFocusToDrawer()
                            true
                        } else {
                            false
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
                            modifier = Modifier.fillMaxSize()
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

                    // Soft fade where cards scroll under the header.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(20.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                                )
                            )
                    )
                }
            }
        }

        if (error != null) {
            AppToast(
                title = "Network Error",
                message = "OTT Page Loading Fail, Retry after some times.",
                durationMs = 60000L,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 40.dp)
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
 * One animated focus fraction drives scale, glow, dimming, sheen and border. It is only read
 * inside graphicsLayer / draw lambdas, so focus animation never recomposes the card.
 */
@Composable
private fun OttCard(
    image: String,
    isFirstInRow: Boolean = false,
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
            // Focused card is drawn above its neighbours so its scale/glow are never covered.
            .zIndex(if (focused) 1f else 0f)
            .graphicsLayer {
                val s = 1f + (CardFocusedScale - 1f) * focus.value
                scaleX = s
                scaleY = s
            }
            // Soft glow halo behind the card (outside its bounds).
            .drawBehind {
                val f = focus.value
                if (f > 0.01f) {
                    val base = CardCorner.toPx()
                    for (i in 1..3) {
                        val grow = i * 5.dp.toPx() * f
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.09f * f / i),
                            topLeft = Offset(-grow, -grow),
                            size = Size(size.width + grow * 2f, size.height + grow * 2f),
                            cornerRadius = CornerRadius(base + grow),
                            style = Stroke(width = 5.dp.toPx())
                        )
                    }
                }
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
                        TvFocusManager.moveFocusToDrawer()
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { guardedClick() }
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