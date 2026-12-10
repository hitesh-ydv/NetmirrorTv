package com.netmirror.netmirrortv.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

private const val ShimmerSlope = 0.35f
private const val DefaultShimmerDurationMs = 1500
private const val LocalShimmerDurationMs = 1200

private val ElementShimmerColors = arrayOf(
    0.0f to Color(0xFF1C1C1C),
    0.30f to Color(0xFF242424),
    0.50f to Color(0xFF2F2F2F),
    0.70f to Color(0xFF242424),
    1.0f to Color(0xFF1C1C1C),
)

internal enum class ShimmerTone(val colorStops: Array<Pair<Float, Color>>) {
    Element(ElementShimmerColors),
}

@Immutable
internal class ShimmerSweepState(
    val beamWidthPx: Float,
    private val startXPx: Float,
    private val endXPx: Float,
    private val progressState: State<Float>,
) {
    fun currentX(): Float = startXPx + (endXPx - startXPx) * progressState.value
}

@Composable
internal fun rememberShimmerProgress(
    durationMillis: Int = DefaultShimmerDurationMs,
    label: String = "shimmer",
): State<Float> {
    val transition = rememberInfiniteTransition(label = label)
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "${label}Progress",
    )
}

@Composable
internal fun rememberShimmerSweepState(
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
    val progressState = rememberShimmerProgress(
        durationMillis = DefaultShimmerDurationMs,
        label = "homeShimmer",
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
 * Shimmer box synchronized to a global [ShimmerSweepState] in root coordinates so all
 * elements across a screen share a single cohesive light wave without per-frame recomposition.
 */
@Composable
internal fun ShimmerBox(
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

/**
 * Self-contained shimmer box scaled to its own bounds, suited for compact standalone
 * slots such as drawer brand and account logos.
 */
@Composable
internal fun LocalShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    tone: ShimmerTone = ShimmerTone.Element,
    durationMillis: Int = LocalShimmerDurationMs,
    progressState: State<Float>? = null,
) {
    val resolvedProgress = progressState ?: rememberShimmerProgress(
        durationMillis = durationMillis,
        label = "localShimmer",
    )

    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val width = size.width.coerceAtLeast(1f)
                val height = size.height.coerceAtLeast(1f)
                val beamWidth = if (width > 300f) {
                    width * 0.45f
                } else {
                    (maxOf(width, height) * 1.15f).coerceAtLeast(24f)
                }
                val projectionWidth = beamWidth * (1f + ShimmerSlope * ShimmerSlope)
                val startX = -projectionWidth
                val endX = width + height * ShimmerSlope
                val brush = Brush.linearGradient(
                    colorStops = tone.colorStops,
                    start = Offset.Zero,
                    end = Offset(beamWidth, beamWidth * ShimmerSlope),
                )
                onDrawBehind {
                    val currentX = startX + (endX - startX) * resolvedProgress.value
                    translate(left = currentX, top = 0f) {
                        drawRect(
                            brush = brush,
                            topLeft = Offset(-currentX, 0f),
                            size = size,
                        )
                    }
                }
            },
    )
}
