package com.netmirror.netmirrortv.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val ShimmerSlope = 0.35f
private const val ShimmerDurationMs = 1500
private const val HeroHeightFraction = 0.85f

private val HeroShimmerColors = arrayOf(
    0.0f to Color(0xFF0E0E0E),
    0.30f to Color(0xFF141414),
    0.50f to Color(0xFF1B1B1B),
    0.70f to Color(0xFF141414),
    1.0f to Color(0xFF0E0E0E),
)

private val ElementShimmerColors = arrayOf(
    0.0f to Color(0xFF1C1C1C),
    0.30f to Color(0xFF242424),
    0.50f to Color(0xFF2F2F2F),
    0.70f to Color(0xFF242424),
    1.0f to Color(0xFF1C1C1C),
)

private enum class ShimmerTone(val colorStops: Array<Pair<Float, Color>>) {
    HeroBackdrop(HeroShimmerColors),
    Element(ElementShimmerColors),
}

@Immutable
private class ShimmerSweepState(
    val beamWidthPx: Float,
    private val startXPx: Float,
    private val endXPx: Float,
    private val progressState: State<Float>,
) {
    fun currentX(): Float = startXPx + (endXPx - startXPx) * progressState.value
}

@Composable
private fun rememberShimmerSweepState(
    screenWidth: Dp,
    screenHeight: Dp,
): ShimmerSweepState {
    val density = LocalDensity.current
    val screenWidthPx = remember(density, screenWidth) {
        with(density) { screenWidth.toPx() }.coerceAtLeast(1f)
    }
    val screenHeightPx = remember(density, screenHeight) {
        with(density) { screenHeight.toPx() }.coerceAtLeast(1f)
    }
    val beamWidthPx = remember(screenWidthPx) {
        (screenWidthPx * 0.45f).coerceAtLeast(100f)
    }
    val projectionWidthPx = beamWidthPx * (1f + ShimmerSlope * ShimmerSlope)
    val startXPx = -projectionWidthPx - beamWidthPx * 0.1f
    val endXPx = screenWidthPx + screenHeightPx * ShimmerSlope + beamWidthPx * 0.15f

    val transition = rememberInfiniteTransition(label = "homeShimmer")
    val progressState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = ShimmerDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "homeShimmerProgress",
    )

    return remember(beamWidthPx, startXPx, endXPx, progressState) {
        ShimmerSweepState(
            beamWidthPx = beamWidthPx,
            startXPx = startXPx,
            endXPx = endXPx,
            progressState = progressState,
        )
    }
}

/**
 * Displays a skeleton shimmer layout matching the HomeScreen hero banner and media rows
 * while home content is loading. Non-focusable so D-pad focus stays safely in the drawer.
 */
@Composable
internal fun HomeLoadingShimmer() {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp
    val shimmerState = rememberShimmerSweepState(screenWidth = screenWidth, screenHeight = screenHeight)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(start = 100.dp)
            .clipToBounds(),
    ) {
        ShimmerHeroBanner(
            shimmerState = shimmerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(screenHeight * HeroHeightFraction),
        )

        ShimmerMediaRow(
            shimmerState = shimmerState,
            screenWidth = screenWidth,
            isPortrait = false,
            titleWidth = 180.dp,
        )

        ShimmerMediaRow(
            shimmerState = shimmerState,
            screenWidth = screenWidth,
            isPortrait = true,
            titleWidth = 220.dp,
        )
    }
}

@Composable
private fun ShimmerHeroBanner(
    shimmerState: ShimmerSweepState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.background(Color.Black)) {
        ShimmerBox(
            shimmerState = shimmerState,
            tone = ShimmerTone.HeroBackdrop,
            shape = RectangleShape,
            modifier = Modifier.fillMaxSize(),
        )

        // Match HomeCarousel edge scrims so the hero blends cleanly into the black background.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val verticalGradient = Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.30f),
                        0.35f to Color.Transparent,
                        0.65f to Color.Transparent,
                        0.85f to Color.Black.copy(alpha = 0.78f),
                        1.0f to Color.Black,
                    )
                    val horizontalGradient = Brush.horizontalGradient(
                        0.0f to Color.Black,
                        0.20f to Color.Black.copy(alpha = 0.95f),
                        0.40f to Color.Black.copy(alpha = 0.75f),
                        0.65f to Color.Black.copy(alpha = 0.35f),
                        1.0f to Color.Transparent,
                    )
                    onDrawBehind {
                        drawRect(verticalGradient)
                        drawRect(horizontalGradient)
                    }
                },
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(end = 120.dp, top = 24.dp, bottom = 40.dp)
                .widthIn(max = 700.dp),
        ) {
            ShimmerBox(
                shimmerState = shimmerState,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .width(240.dp)
                    .height(62.dp),
            )
            Spacer(Modifier.height(20.dp))
            ShimmerBox(
                shimmerState = shimmerState,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .width(440.dp)
                    .height(14.dp),
            )
            Spacer(Modifier.height(8.dp))
            ShimmerBox(
                shimmerState = shimmerState,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .width(360.dp)
                    .height(14.dp),
            )
            Spacer(Modifier.height(8.dp))
            ShimmerBox(
                shimmerState = shimmerState,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .width(220.dp)
                    .height(14.dp),
            )
            Spacer(Modifier.height(28.dp))
            ShimmerBox(
                shimmerState = shimmerState,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .width(144.dp)
                    .height(44.dp),
            )
        }
    }
}

@Composable
private fun ShimmerMediaRow(
    shimmerState: ShimmerSweepState,
    screenWidth: Dp,
    isPortrait: Boolean,
    titleWidth: Dp,
) {
    val fallbackAvailableWidth = (screenWidth - 100.dp).coerceAtLeast(80.dp)
    val aspectRatioValue = if (isPortrait) PortraitAspectRatio else LandscapeAspectRatio
    val cardCount = (if (isPortrait) PortraitFullCardsCount else LandscapeFullCardsCount) + 1

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 12.dp),
    ) {
        val availableWidth = if (maxWidth > 0.dp && maxWidth != Dp.Infinity) {
            maxWidth
        } else {
            fallbackAvailableWidth
        }
        val cardWidth = remember(availableWidth, isPortrait) {
            calculateCardWidth(availableWidth, isPortrait)
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            ShimmerBox(
                shimmerState = shimmerState,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .width(titleWidth)
                    .height(22.dp),
            )
            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CardSpacing),
                    modifier = Modifier
                        .wrapContentWidth(align = Alignment.Start, unbounded = true)
                        .padding(start = RowStartPadding, end = RowEndPadding),
                ) {
                    repeat(cardCount) {
                        ShimmerBox(
                            shimmerState = shimmerState,
                            shape = RowCardShape,
                            modifier = Modifier
                                .width(cardWidth)
                                .aspectRatio(aspectRatioValue),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShimmerBox(
    shimmerState: ShimmerSweepState,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    tone: ShimmerTone = ShimmerTone.Element,
) {
    var offsetInRoot by remember { mutableStateOf(Offset.Zero) }
    val brush = remember(shimmerState.beamWidthPx, tone) {
        Brush.linearGradient(
            colorStops = tone.colorStops,
            start = Offset.Zero,
            end = Offset(shimmerState.beamWidthPx, shimmerState.beamWidthPx * ShimmerSlope),
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                if (offsetInRoot != position) {
                    offsetInRoot = position
                }
            }
            .drawBehind {
                val dx = shimmerState.currentX() - offsetInRoot.x
                val dy = -offsetInRoot.y
                translate(left = dx, top = dy) {
                    drawRect(
                        brush = brush,
                        topLeft = Offset(-dx, -dy),
                        size = size,
                    )
                }
            },
    )
}
