package com.netmirror.netmirrortv.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Carousel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.rememberCarouselState
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import coil.size.Size
import com.netmirror.netmirrortv.ui.components.LocalShimmerBox
import com.netmirror.netmirrortv.utils.Constants
import com.netmirror.netmirrortv.utils.TvFocusManager
import com.netmirror.netmirrortv.ui.theme.NetflixSansFontFamily

import androidx.navigation.NavHostController
import com.netmirror.netmirrortv.navigation.Routes
import kotlinx.coroutines.delay

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeCarousel(
    slider: List<SliderItem>,
    imgReferer: String? = null,
    modifier: Modifier = Modifier,
    onPlay: (SliderItem) -> Unit = {},
    firstCardRequester: FocusRequester? = null,
    onDownPress: (() -> Unit)? = null,
    appNavController: NavHostController,
) {
    if (slider.isEmpty()) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current

    // Compute target size for background images (use screen dimensions as limit)
    val screenWidthPx = remember(density, configuration.screenWidthDp) {
        with(density) { configuration.screenWidthDp.dp.toPx() }.toInt()
    }
    val screenHeightPx = remember(density, configuration.screenHeightDp) {
        with(density) { configuration.screenHeightDp.dp.toPx() }.toInt()
    }

    var isCarouselFocused by remember { mutableStateOf(false) }
    var wrapTransitionKey by remember { mutableIntStateOf(0) }
    // Survives the trip to DetailsScreen so the carousel reopens on the same slide.
    var savedActiveIndex by rememberSaveable { mutableIntStateOf(0) }
    // Bumped on every ON_RESUME (e.g. coming back from details/player) to re-run the focus restore.
    var restoreTick by remember { mutableIntStateOf(0) }
    // Set when the user presses a key themselves -> stop forcing focus back to the carousel.
    var userMoved by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME, LocalLifecycleOwner.current) { restoreTick++ }

    val carouselAlpha = remember(slider) { Animatable(0f) }
    LaunchedEffect(slider) {
        carouselAlpha.snapTo(0f)
        carouselAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        )
    }

    AnimatedContent(
        targetState = wrapTransitionKey,
        transitionSpec = {
            (fadeIn(tween(520, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(520, easing = FastOutSlowInEasing)) { it / 14 })
                .togetherWith(
                    fadeOut(tween(320)) +
                            slideOutHorizontally(tween(320)) { -it / 14 }
                )
        },
        label = "carouselWrapTransition",
    ) { transitionKey ->
        val carouselState = rememberCarouselState(
            initialActiveItemIndex = if (transitionKey > 0) 0 else savedActiveIndex.coerceIn(0, slider.lastIndex)
        )

        LaunchedEffect(carouselState) {
            snapshotFlow { carouselState.activeItemIndex }.collect { savedActiveIndex = it }
        }

        // Sticky focus restore. When returning from another screen or wrapping slides,
        // re-request focus only while the carousel isn't already focused and neither the
        // drawer nor a dialog has taken focus.
        LaunchedEffect(transitionKey, restoreTick) {
            if (transitionKey == 0 && (restoreTick == 0 || !TvFocusManager.isCarouselLastFocused)) {
                return@LaunchedEffect
            }
            if (TvFocusManager.isDrawerFocused || TvFocusManager.isUpdateDialogOpen) {
                return@LaunchedEffect
            }
            userMoved = false
            var elapsed = 0L
            while (elapsed < RestoreWindowMs &&
                !userMoved &&
                !TvFocusManager.isDrawerFocused &&
                !TvFocusManager.isUpdateDialogOpen &&
                (transitionKey > 0 || TvFocusManager.isCarouselLastFocused)
            ) {
                withFrameNanos { }
                if (!isCarouselFocused) {
                    TvFocusManager.requestFocus(TvFocusManager.carousel)
                }
                delay(RestoreStepMs)
                elapsed += RestoreStepMs
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = Color.Black)
                .graphicsLayer { alpha = carouselAlpha.value }
        ) {
            Carousel(
                itemCount = slider.size,
                carouselState = carouselState,
                contentTransformStartToEnd = HeroBackdropTransition,
                contentTransformEndToStart = HeroBackdropTransition,
                carouselIndicator = {
                    HeroPageIndicator(
                        itemCount = slider.size,
                        activeIndex = carouselState.activeItemIndex,
                        isFocused = isCarouselFocused,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = HeroSidePadding, bottom = HeroBottomPadding + 22.dp),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .then(modifier)
                    // During the wrap transition two carousels are composed;
                    // only the current one may own the shared requester, or
                    // requestFocus can land on the exiting copy that is about
                    // to be disposed and focus is lost to the drawer.
                    .then(
                        if (transitionKey == wrapTransitionKey) {
                            Modifier.focusRequester(TvFocusManager.carousel)
                        } else {
                            Modifier
                        }
                    )
                    .onFocusChanged {
                        isCarouselFocused = it.isFocused || it.hasFocus
                        if (it.isFocused || it.hasFocus) {
                            markCarouselFocused()
                        }
                    }
                    .onPreviewKeyEvent { event ->
                        val isWrapRight = event.key == Key.DirectionRight &&
                                carouselState.activeItemIndex == slider.lastIndex
                        if (event.type == KeyEventType.KeyDown && !isWrapRight) userMoved = true
                        when {
                            event.type == KeyEventType.KeyDown &&
                                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) -> {
                                val activeItem = slider.getOrNull(carouselState.activeItemIndex)
                                if (activeItem != null) {
                                    markCarouselFocused()
                                    appNavController.navigate(Routes.details(activeItem.id))
                                }
                                true
                            }
                            event.type == KeyEventType.KeyDown &&
                                    event.key == Key.DirectionLeft -> {
                                TvFocusManager.requestDrawerFocus()
                                true
                            }
                            event.type == KeyEventType.KeyDown &&
                                    event.key == Key.DirectionUp -> {
                                // Top edge: consume so focus search cannot
                                // jump into the drawer.
                                true
                            }
                            event.type == KeyEventType.KeyDown &&
                                    event.key == Key.DirectionRight &&
                                    carouselState.activeItemIndex == slider.lastIndex -> {
                                wrapTransitionKey++
                                true
                            }
                            event.type == KeyEventType.KeyDown &&
                                    event.key == Key.DirectionDown -> {
                                val rowZeroRequester = TvFocusManager.rowFocusRequesters[0]
                                val focused = (TvFocusManager.focusFirstRow?.invoke() == true) ||
                                        (TvFocusManager.rowFocusCallbacks[0]?.invoke() == true) ||
                                        TvFocusManager.requestFocus(rowZeroRequester) ||
                                        TvFocusManager.requestFocus(firstCardRequester) ||
                                        TvFocusManager.requestFocus(TvFocusManager.firstCardRequester)
                                if (focused) {
                                    TvFocusManager.isCarouselLastFocused = false
                                    true
                                } else if (onDownPress != null) {
                                    TvFocusManager.isCarouselLastFocused = false
                                    onDownPress()
                                    true
                                } else {
                                    false
                                }
                            }
                            else -> false
                        }
                    }
            ) { index ->
                // Backdrop layer only. Text/info lives in HeroInfo below so the image can
                // cross-fade cleanly while the copy swaps with its own staggered reveal.
                val item = slider[index]
                var isBackdropLoaded by remember(item.img) { mutableStateOf(false) }
                val scrimAlpha by animateFloatAsState(
                    targetValue = if (isBackdropLoaded) 1f else 0f,
                    animationSpec = tween(300),
                    label = "carouselScrimAlpha",
                )

                // Slow Ken Burns push-in on the active backdrop.
                val zoom = remember(item.img) { Animatable(1f) }
                LaunchedEffect(item.img) {
                    if (EnableKenBurns) {
                        zoom.animateTo(
                            targetValue = 1.07f,
                            animationSpec = tween(KenBurnsDurationMs, easing = LinearEasing),
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                    AnimatedVisibility(
                        visible = !isBackdropLoaded,
                        enter = fadeIn(tween(240)),
                        exit = fadeOut(tween(300)),
                    ) {
                        LocalShimmerBox(
                            durationMillis = 1500,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Optimized background image
                    AsyncImage(
                        model = remember(item.img, screenWidthPx, screenHeightPx, imgReferer) {
                            ImageRequest.Builder(context)
                                .data(item.img)
                                .size(Size(screenWidthPx, screenHeightPx))
                                .apply {
                                    if (!imgReferer.isNullOrBlank()) {
                                        setHeader("Referer", imgReferer)
                                    }
                                    setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                                }
                                .crossfade(true)
                                .build()
                        },
                        contentDescription = null,
                        onState = { state ->
                            isBackdropLoaded = state is AsyncImagePainter.State.Success
                        },
                        modifier = Modifier
                            .fillMaxSize(),
//                            .graphicsLayer {
//                                scaleX = zoom.value
//                                scaleY = zoom.value
//                                transformOrigin = TransformOrigin(0.75f, 0.4f)
//                            },
                        contentScale = ContentScale.Crop,
                    )

                    HeroBackdropScrim(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = scrimAlpha },
                    )
                }
            }

            // Info panel (logo, description, play button) layered over the carousel.
            HeroInfo(
                slider = slider,
                activeIndex = carouselState.activeItemIndex.coerceIn(0, slider.lastIndex),
                isFocused = isCarouselFocused,
                imgReferer = imgReferer,
            )
        }
    }
}

private const val RestoreWindowMs = 2500L
private const val RestoreStepMs = 100L

// --- Visual tuning knobs -----------------------------------------------------------------
// Zoom graphicsLayer below is commented out, so the Animatable was ticking every
// frame for 14s with its value never read. Keep false until the layer is re-enabled.
private const val EnableKenBurns = false
private const val KenBurnsDurationMs = 14_000
private val HeroSidePadding = 8.dp
private val HeroBottomPadding = 20.dp
private const val LogoWidthPx = 800
private const val LogoHeightPx = 400

// New backdrop fades in over the old one (no dip to black), then the old one is dropped.
private val HeroBackdropTransition: ContentTransform =
    (fadeIn(tween(700, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(tween(250, delayMillis = 700)))
        .apply { targetContentZIndex = 1f }

private fun markCarouselFocused() {
    TvFocusManager.lastFocusedContentRequester = TvFocusManager.carousel
    TvFocusManager.isCarouselLastFocused = true
    TvFocusManager.lastFocusedHomeCardId = null
    TvFocusManager.lastFocusedHomeRowPosition = null
    TvFocusManager.lastFocusedSearchCardId = null
}

@Composable
private fun BoxScope.HeroInfo(
    slider: List<SliderItem>,
    activeIndex: Int,
    isFocused: Boolean,
    imgReferer: String?,
) {
    val context = LocalContext.current
    // Copy relaxes slightly when focus drops to the rows below, and comes back when focused.
    val infoAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.8f,
        animationSpec = tween(300),
        label = "heroInfoAlpha",
    )

    AnimatedContent(
        targetState = activeIndex,
        transitionSpec = {
            (fadeIn(tween(320, delayMillis = 140)) togetherWith fadeOut(tween(160)))
                .using(SizeTransform(clip = false) { _, _ -> snap() })
        },
        contentAlignment = Alignment.BottomStart,
        label = "heroInfo",
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(start = HeroSidePadding, end = 120.dp, bottom = HeroBottomPadding)
            .graphicsLayer { alpha = infoAlpha },
    ) { index ->
        val item = slider[index.coerceIn(0, slider.lastIndex)]

        Column(
            modifier = Modifier.widthIn(max = 700.dp)
        ) {
            StaggeredReveal(delayMillis = 60) {
                AsyncImage(
                    model = remember(item.namelogo, imgReferer) {
                        ImageRequest.Builder(context)
                            .data(item.namelogo)
                            .size(Size(LogoWidthPx, LogoHeightPx))
                            .apply {
                                if (!imgReferer.isNullOrBlank()) {
                                    setHeader("Referer", imgReferer)
                                }
                                setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                            }
                            .crossfade(true)
                            .build()
                    },
                    contentDescription = null,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier.heightIn(max = 135.dp).wrapContentWidth(),
                )
            }
            Spacer(Modifier.height(20.dp))
            StaggeredReveal(delayMillis = 160) {
                Text(
                    text = item.desc,
                    modifier = Modifier.widthIn(max = 520.dp),
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = NetflixSansFontFamily,
                    lineHeight = 23.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f,
                        )
                    ),
                )
            }
            Spacer(Modifier.height(28.dp))
            StaggeredReveal(delayMillis = 260) {
                PlayHintChip(isFocused = isFocused)
            }
        }
    }
}

/** Fades + lifts its content into place after [delayMillis]; replays whenever it re-enters composition. */
@Composable
private fun StaggeredReveal(
    delayMillis: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 520, delayMillis = delayMillis, easing = FastOutSlowInEasing),
        label = "heroReveal",
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 24.dp.toPx()
        }
    ) {
        content()
    }
}

@Composable
private fun HeroPageIndicator(
    itemCount: Int,
    activeIndex: Int,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
) {
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.55f,
        animationSpec = tween(300),
        label = "heroIndicatorAlpha",
    )
    Row(
        modifier = modifier.graphicsLayer { alpha = indicatorAlpha },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(itemCount) { i ->
            val active = i == activeIndex
            val pillWidth by animateDpAsState(
                targetValue = if (active) 28.dp else 8.dp,
                animationSpec = tween(350, easing = FastOutSlowInEasing),
                label = "heroPillWidth",
            )
            val pillColor by animateColorAsState(
                targetValue = if (active) Color.White else Color.White.copy(alpha = 0.35f),
                animationSpec = tween(350),
                label = "heroPillColor",
            )
            Box(
                modifier = Modifier
                    .width(pillWidth)
                    .height(4.dp)
                    .background(pillColor, RoundedCornerShape(50))
            )
        }
    }
}

@Composable
private fun HeroBackdropScrim(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawWithCache {
            val verticalGradient = Brush.verticalGradient(
                0.00f to Color.Black.copy(alpha = 0.35f),
                0.30f to Color.Transparent,
                0.55f to Color.Transparent,
                0.80f to Color.Black.copy(alpha = 0.70f),
                1.00f to Color.Black,
            )
            val horizontalGradient = Brush.horizontalGradient(
                0.00f to Color.Black.copy(alpha = 0.96f),
                0.25f to Color.Black.copy(alpha = 0.86f),
                0.45f to Color.Black.copy(alpha = 0.55f),
                0.65f to Color.Black.copy(alpha = 0.18f),
                0.85f to Color.Transparent,
            )
            onDrawBehind {
                drawRect(horizontalGradient)
                drawRect(verticalGradient)
            }
        },
    )
}

/**
 * Visual-only "Play" button. The carousel itself owns focus, so this mirrors that state:
 * solid white and slightly enlarged when the carousel is focused, a soft glass pill otherwise.
 */
@Composable
private fun PlayHintChip(isFocused: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "playChipScale",
    )
    val container by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.20f),
        animationSpec = tween(220),
        label = "playChipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isFocused) Color.Black else Color.White,
        animationSpec = tween(220),
        label = "playChipContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.35f),
        animationSpec = tween(220),
        label = "playChipBorder",
    )
    val shape = RoundedCornerShape(8.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
//            .graphicsLayer {
//                scaleX = scale
//                scaleY = scale
//                transformOrigin = TransformOrigin(0f, 0.5f)
//            }
            .background(color = container, shape = shape)
            .border(width = 1.5.dp, color = borderColor, shape = shape)
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = contentColor)
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Play Now",
            color = contentColor,
            fontWeight = FontWeight.Medium,
            fontFamily = NetflixSansFontFamily,
            fontSize = 14.sp
        )
    }
}