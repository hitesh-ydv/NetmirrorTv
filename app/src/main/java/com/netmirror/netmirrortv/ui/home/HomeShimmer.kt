package com.netmirror.netmirrortv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.netmirror.netmirrortv.ui.components.ShimmerBox
import com.netmirror.netmirrortv.ui.components.ShimmerSweepState
import com.netmirror.netmirrortv.ui.components.rememberShimmerSweepState
import com.netmirror.netmirrortv.utils.TvFocusManager
import kotlinx.coroutines.delay

private const val HeroHeightFraction = 0.85f

/**
 * Displays a skeleton shimmer layout matching the HomeScreen hero banner and media rows
 * while home content is loading. Holds content-area focus without stealing it from the drawer
 * when open, keeping the drawer closed initially on launch.
 */
@Composable
internal fun HomeLoadingShimmer(
    isDialogOpen: Boolean = false,
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp
    val shimmerState = rememberShimmerSweepState(screenWidth = screenWidth, screenHeight = screenHeight)
    val shimmerFocusRequester = remember { FocusRequester() }

    DisposableEffect(shimmerFocusRequester) {
        TvFocusManager.currentScreenContentRequester = shimmerFocusRequester
        onDispose {
            if (TvFocusManager.currentScreenContentRequester === shimmerFocusRequester) {
                TvFocusManager.currentScreenContentRequester = null
            }
        }
    }

    LaunchedEffect(isDialogOpen, shimmerFocusRequester) {
        if (isDialogOpen || TvFocusManager.isDrawerFocused) return@LaunchedEffect
        repeat(12) { attempt ->
            if (isDialogOpen || TvFocusManager.isDrawerFocused) return@LaunchedEffect
            withFrameNanos { }
            if (TvFocusManager.requestFocus(shimmerFocusRequester)) return@LaunchedEffect
            delay(30L * (attempt + 1))
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(shimmerFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            TvFocusManager.moveFocusToDrawer()
                            true
                        }
                        Key.DirectionUp,
                        Key.DirectionDown,
                        Key.DirectionRight,
                        Key.DirectionCenter,
                        Key.Enter,
                        Key.NumPadEnter -> true
                        else -> false
                    }
                } else {
                    false
                }
            }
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
    ShimmerBox(
        shimmerState = shimmerState,
        shape = RectangleShape,
        modifier = modifier,
    )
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
