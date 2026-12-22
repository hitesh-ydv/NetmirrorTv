package com.netmirror.netmirrortv.ui.home

import android.util.Log

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import android.os.SystemClock
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardBorder
import androidx.tv.material3.CardColors
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.CardScale
import androidx.tv.material3.CardShape
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.netmirror.netmirrortv.utils.Constants
import com.netmirror.netmirrortv.utils.TvFocusManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import com.netmirror.netmirrortv.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.ui.geometry.Rect
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import com.netmirror.netmirrortv.ui.theme.NetflixSansFontFamily
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.util.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.zIndex
import androidx.navigation.NavHostController
import com.netmirror.netmirrortv.navigation.Routes
import com.netmirror.netmirrortv.utils.PlaybackProgressStore
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val RestoreWindowMs = 2500L
// Windowed row (Netflix-TV style, no nested LazyRow): only this many cards of a row are
// composed at a time -- the 5 visible + peek + buffer ahead for the next D-pad presses.
// Cards outside the window are not composed, so their posters are not loaded either;
// Coil only ever sees the window's images. The window shifts by one card as focus moves.
private const val RowWindowSize = 8
// Focused card may sit this far into the window before it shifts right (keeps 2 cards
// composed ahead of focus, so rapid Right presses always have a card to land on).
private const val RowWindowFocusSlot = 5
private const val RestoreStepMs = 100L

/**
 * Shared "we left Home for a details screen and are coming back" state (carousel + rows + drawer).
 * Lives outside composition because Home's own state is disposed while details is on top.
 *
 *  - [markNavigatingAway] is called right before navigating to details.
 *  - [consumePending] is called once by HomeScreen when it is composed / resumed again.
 *  - [active] stays true until HomeScreen's restore window is over ([finish]); the drawer uses it
 *    to refuse the system's *default* focus in the meantime.
 */
internal object HomeReturnFocus {
    @Volatile var active = false
        private set
    @Volatile private var pending = false

    fun markNavigatingAway() { pending = true; active = true }
    fun consumePending(): Boolean = pending.also { pending = false }
    fun finish() { pending = false; active = false }
}

internal val RowCardShape = RoundedCornerShape(5)
private val PosterPlaceholder = Regex("-{3,}")
// Slightly bigger lift than before; neighbours are kept from covering it by the zIndex bump in HomeMediaCard.
internal const val CardFocusedScale = 1.06f
// Clean white focus ring (Netflix-TV style). Swap for Color(0xFFE50914) to get the old red ring back.
internal val CardBorderColor = Color.White
internal val CardBorderWidth = 2.dp
private val DeleteAccentColor = Color(0xFFE50914)
// Continue Watching: show the delete chip only while its card (or the chip itself) is focused.
private const val HideDeleteUntilFocused = true
// Crossfade for posters on first load (memory-cache hits are not animated by Coil, so scrolling stays cheap).
internal const val PosterFadeMs = 180
internal val CardFocusedContainerColor = Color(0xFF303030)
internal val CardContainerColor = Color(0xFF202020)

internal const val LandscapeFullCardsCount = 5
internal const val PortraitFullCardsCount = 5
internal const val CardPeekFraction = 0.05f // 25% of the next card is "little visible" (peeking)
internal val RowStartPadding = 7.dp
internal val RowEndPadding = 24.dp
internal val CardSpacing = 12.dp

/**
 * Calculates the width of a card such that:
 * - For landscape: 5 full cards + 6th card little visible (peeking)
 * - For portrait: 6 full cards + 7th card little visible (peeking)
 * dynamically based on device measurements.
 */
internal fun calculateCardWidth(availableWidth: Dp, isPortrait: Boolean = true): Dp {
    val fullCardsCount = if (isPortrait) PortraitFullCardsCount else LandscapeFullCardsCount
    val effectiveCount = fullCardsCount + CardPeekFraction
    val totalSpacing = (CardSpacing * fullCardsCount) + RowStartPadding
    val computedWidth = (availableWidth - totalSpacing) / effectiveCount
    return computedWidth.coerceAtLeast(80.dp)
}

internal fun calculateCardWidthForScreen(screenWidth: Dp, isPortrait: Boolean = true): Dp {
    val availableWidth = screenWidth - 100.dp // 100.dp start padding for the navigation drawer
    return calculateCardWidth(availableWidth, isPortrait)
}

internal val PortraitCardWidth = 200.dp
internal val LandscapeCardWidth = 200.dp
internal const val PortraitAspectRatio = 2f / 3f
internal const val LandscapeAspectRatio = 16f / 9f

/**
 * Resolves a poster URL for a single id from a CDN template. Shared between the row
 * renderer and HomeScreen's prefetcher so both build the exact same URL (and therefore
 * hit the same Coil cache key).
 */
internal fun resolveCardImageUrl(template: String?, id: String): String =
    template?.replace(PosterPlaceholder, id).orEmpty()

// Centers the focused card in the viewport (horizontally in LazyRow and vertically in LazyColumn)
@OptIn(ExperimentalFoundationApi::class)
internal object CenterBringIntoViewSpec : BringIntoViewSpec {
    // Compose's default scroll spring is very stiff, which reads as a snap when the focus jumps a card.
    // A critically-damped, softer spring settles in ~0.2s with no overshoot, and it keeps its velocity
    // when the target changes, so holding the D-pad glides instead of stuttering.
    override val scrollAnimationSpec: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 320f,
    )

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val itemCenter = offset + size / 2f
        val containerCenter = containerSize / 2f
        return itemCenter - containerCenter
    }
}

// Vertical (LazyColumn) variant: row-to-row focus moves scroll a whole row height,
// so the softer horizontal spring (320) settles too slowly and rapid D-pad presses
// feel like the focus is trailing behind the scroll. A stiffer critically-damped
// spring settles in ~0.17s instead of ~0.3s, still with no overshoot.
@OptIn(ExperimentalFoundationApi::class)
internal object VerticalCenterBringIntoViewSpec : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 650f,
    )

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val itemCenter = offset + size / 2f
        val containerCenter = containerSize / 2f
        return itemCenter - containerCenter
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun HomeMediaRow(
    row: HomePost,
    horizontalImageTemplate: String?,
    verticalImageTemplate: String?,
    rowPosition: Int?, // 0‑based index of this row in the LazyColumn
    isLastRow: Boolean = false,
    hasCarousel: Boolean = false,
    imgReferer: String? = null,
    appNavController: NavHostController,
    firstCardFocusRequester: FocusRequester? = null,
    onFirstCardRequester: ((FocusRequester) -> Unit)? = null, // callback for the first card's requester
    onUpToCarousel: (() -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null,
    onDeleteLastCard: ((rowPosition: Int) -> Unit)? = null,
    // After a delete moves focus to a neighbour in this same row, HomeScreen must centre
    // the row vertically itself: the focused card is already fully visible, so Compose's
    // bring-into-view returns early ("max visible") and the centre spec never runs.
    // [cardCenterOffsetPx] is the card centre measured from the top of this row item.
    onCenterRow: ((rowPosition: Int, cardCenterOffsetPx: Int) -> Unit)? = null,
    // True only for a short window after coming back from details: lets the restore below take
    // focus back from the drawer, which may have received the system's default focus first.
    forceRestore: Boolean = false,
) {
    val ids = remember(row.ids) {
        row.ids.split(',').map(String::trim).filter(String::isNotEmpty)
    }
    if (ids.isEmpty()) return

    val isPortraitRow = row.row.equals("v", ignoreCase = true)
    val imageTemplate = if (isPortraitRow) verticalImageTemplate else horizontalImageTemplate

    val cardFocusRequesters = remember(ids, firstCardFocusRequester) {
        ids.mapIndexed { index, _ ->
            if (index == 0 && firstCardFocusRequester != null) {
                firstCardFocusRequester
            } else {
                FocusRequester()
            }
        }
    }
    // Plain ref, NOT snapshot state: it is written on every card focus and only
    // read inside callbacks/effects. As state it was read in the row body, so
    // every focus move recomposed the whole row.
    val lastFocusedIndexRef = remember(ids) { intArrayOf(0) }

    val isTop10Row = row.cate.contains("top 10", ignoreCase = true)
    val isContinueWatchingRow = row.cate.startsWith("Continue Watching", ignoreCase = true) || row.cate.contains("Continue Watching", ignoreCase = true)

    // If this row has the first card focus requester, report it
    LaunchedEffect(cardFocusRequesters, onFirstCardRequester) {
        if (firstCardFocusRequester != null && cardFocusRequesters.isNotEmpty()) {
            onFirstCardRequester?.invoke(cardFocusRequesters.first())
        }
    }

    val coroutineScope = rememberCoroutineScope()
    // State object (not `by` delegate): the row body must not read it, or every
    // row enter/leave recomposes the whole row. Only RowTitle reads it.
    val rowHasFocusState = remember { mutableStateOf(false) }

    // Card metrics from screen width directly: HomeScreen's LazyColumn has a fixed
    // 100.dp start padding, so the row width is always screenWidth - 100.dp.
    // (No BoxWithConstraints: its subcomposition ran for every row entering the
    // viewport while scrolling.)
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val fallbackAvailableWidth = screenWidth - 100.dp
    val cardWidth = remember(fallbackAvailableWidth, isPortraitRow) {
        calculateCardWidth(fallbackAvailableWidth, isPortraitRow)
    }
    val aspectRatioValue = if (isPortraitRow) PortraitAspectRatio else LandscapeAspectRatio
    val cardHeight = remember(cardWidth, aspectRatioValue) { cardWidth / aspectRatioValue }
    val widthPx = remember(cardWidth, density) { with(density) { cardWidth.toPx() }.toInt() }
    val heightPx = remember(widthPx, aspectRatioValue) { (widthPx / aspectRatioValue).toInt() }

    // ---- Windowed row state (replaces the nested LazyRow) ----
    // Only [windowStart, windowStart + RowWindowSize) cards are composed; the rest of
    // the row does not exist in composition, so their posters are never requested.
    // Not keyed by ids: deleting a card must keep the window where the user is.
    val windowStartState = remember { mutableIntStateOf(0) }
    val maxWindowStart = (ids.size - RowWindowSize).coerceAtLeast(0)
    val windowStart = windowStartState.value.coerceIn(0, maxWindowStart)
    // Horizontal translation of the whole strip, animated when focus moves so the
    // focused card centres -- the same motion CenterBringIntoViewSpec gave LazyRow,
    // but read in the layout phase (Modifier.offset lambda), so animating it
    // recomposes nothing.
    val rowOffsetPx = remember { Animatable(0f) }
    // Strip's top inside this row item (below title + spacer), measured at layout.
    // Plain ref, not state: written on layout, read only in the delete-focus effect.
    val stripTopPxRef = remember { intArrayOf(0) }

    val targetOffsetFor: (Int) -> Float = remember(ids.size, widthPx, fallbackAvailableWidth, density) {
        { index ->
            val viewportPx = with(density) { fallbackAvailableWidth.toPx() }
            val stepPx = widthPx + with(density) { CardSpacing.toPx() }
            val startPadPx = with(density) { RowStartPadding.toPx() }
            val endPadPx = with(density) { RowEndPadding.toPx() }
            val totalPx = startPadPx + ids.size * widthPx +
                    (ids.size - 1).coerceAtLeast(0) * with(density) { CardSpacing.toPx() } + endPadPx
            val minOffset = -(totalPx - viewportPx).coerceAtLeast(0f)
            val cardCenterPx = startPadPx + index * stepPx + widthPx / 2f
            (viewportPx / 2f - cardCenterPx).coerceIn(minOffset, 0f)
        }
    }

    // Shift the window the minimum amount so [index] is composed with buffer around it.
    val ensureWindowFor: (Int) -> Unit = remember(ids.size) {
        { index ->
            val start = windowStartState.value.coerceIn(0, (ids.size - RowWindowSize).coerceAtLeast(0))
            val desired = when {
                index > start + RowWindowFocusSlot -> index - RowWindowFocusSlot
                index < start + 2 -> index - 2
                else -> start
            }
            windowStartState.value =
                desired.coerceIn(0, (ids.size - RowWindowSize).coerceAtLeast(0))
        }
    }

    val animateRowToIndex: (Int) -> Unit = remember(targetOffsetFor, coroutineScope) {
        { index ->
            coroutineScope.launch {
                // Same spring the LazyRow centre spec used; animateTo keeps velocity
                // when interrupted, so holding Right glides instead of stuttering.
                rowOffsetPx.animateTo(
                    targetOffsetFor(index),
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 320f),
                )
            }
        }
    }

    val focusRow: () -> Boolean = remember(cardFocusRequesters, ensureWindowFor, targetOffsetFor, coroutineScope) {
        {
            val lastIndex = lastFocusedIndexRef[0].coerceIn(0, (cardFocusRequesters.size - 1).coerceAtLeast(0))
            val lastReq = cardFocusRequesters.getOrNull(lastIndex)
            if (lastReq != null && TvFocusManager.requestFocus(lastReq)) {
                true
            } else if (cardFocusRequesters.isNotEmpty()) {
                // Target card is outside the composed window: shift the window to it,
                // snap the strip so it is centred, then request focus next frame.
                ensureWindowFor(lastIndex)
                coroutineScope.launch {
                    rowOffsetPx.snapTo(targetOffsetFor(lastIndex))
                    withFrameNanos { }
                    repeat(6) {
                        if (TvFocusManager.requestFocus(cardFocusRequesters.getOrNull(lastIndex))) return@launch
                        delay(30L)
                    }
                }
                true
            } else {
                false
            }
        }
    }

    DisposableEffect(rowPosition, cardFocusRequesters, focusRow) {
        if (rowPosition != null && cardFocusRequesters.isNotEmpty()) {
            val targetReq = cardFocusRequesters.getOrNull(lastFocusedIndexRef[0]) ?: cardFocusRequesters.first()
            TvFocusManager.rowFocusRequesters[rowPosition] = targetReq
            TvFocusManager.rowFocusCallbacks[rowPosition] = focusRow
            if (rowPosition == 0) {
                TvFocusManager.focusFirstRow = focusRow
            }
        }
        onDispose {
            if (rowPosition != null) {
                TvFocusManager.rowFocusRequesters.remove(rowPosition)
                TvFocusManager.rowFocusCallbacks.remove(rowPosition)
                if (rowPosition == 0 && TvFocusManager.focusFirstRow === focusRow) {
                    TvFocusManager.focusFirstRow = null
                }
            }
        }
    }

    var pendingFocusTargetId by remember { mutableStateOf<String?>(null) }
    // Row size before the delete. The neighbour must only be focused once the deletion
    // has actually landed in [ids]: focusing it before that focuses the old composition,
    // which is then recreated (index/key/requester all change) and the focus gain -- and
    // with it any vertical centring -- is lost.
    var pendingDeleteFromSize by remember { mutableIntStateOf(-1) }

    LaunchedEffect(ids, pendingFocusTargetId) {
        val targetId = pendingFocusTargetId ?: return@LaunchedEffect
        if (pendingDeleteFromSize != -1 && ids.size >= pendingDeleteFromSize) {
            return@LaunchedEffect // delete not applied yet; re-runs when ids shrink
        }
        val targetIndex = ids.indexOf(targetId)
        if (targetIndex == -1) {
            pendingFocusTargetId = null
            pendingDeleteFromSize = -1
            return@LaunchedEffect
        }
        // The neighbour must be inside the composed window to take focus.
        ensureWindowFor(targetIndex)
        rowOffsetPx.snapTo(targetOffsetFor(targetIndex))
        withFrameNanos { }
        repeat(10) { attempt ->
            val requester = cardFocusRequesters.getOrNull(targetIndex)
            if (requester != null && TvFocusManager.requestFocus(requester)) {
                pendingFocusTargetId = null
                pendingDeleteFromSize = -1
                // Centre this row vertically, like focusing a card in the row above does.
                // Bring-into-view will not do it here: the neighbour card is already fully
                // visible, so Compose skips the scroll and the centre spec never runs.
                if (rowPosition != null) {
                    onCenterRow?.invoke(rowPosition, stripTopPxRef[0] + heightPx / 2)
                }
                return@LaunchedEffect
            }
            delay(25L * (attempt + 1))
        }
    }

    // ---- Focus restore after coming back from DetailsScreen (one effect per ROW, not per card) ----
    // Bumped on every ON_RESUME so the restore also runs when returning to an already-composed Home.
    var restoreTick by remember { mutableIntStateOf(0) }
    // Set when the user presses a key themselves -> stop forcing focus back.
    var userMoved by remember { mutableStateOf(false) }
    val onUserKey = remember { { userMoved = true } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME, LocalLifecycleOwner.current) { restoreTick++ }

    val forceRestoreNow by rememberUpdatedState(forceRestore)

    LaunchedEffect(ids, cardFocusRequesters, rowPosition, restoreTick) {
        if (TvFocusManager.isUpdateDialogOpen) return@LaunchedEffect
        if (TvFocusManager.isDrawerFocused && !forceRestoreNow) return@LaunchedEffect
        val targetId = TvFocusManager.lastFocusedHomeCardId ?: return@LaunchedEffect
        val lastRow = TvFocusManager.lastFocusedHomeRowPosition
        if (lastRow != null && lastRow != rowPosition) return@LaunchedEffect
        val targetIndex = ids.indexOf(targetId)
        val requester = cardFocusRequesters.getOrNull(targetIndex) ?: return@LaunchedEffect

        userMoved = false
        TvFocusManager.lastFocusedContentRequester = requester
        // The target card must be composed to take focus: shift the window to it and
        // snap the strip to its centred position, so Home resumes exactly as left.
        ensureWindowFor(targetIndex)
        rowOffsetPx.snapTo(targetOffsetFor(targetIndex))
        withFrameNanos { }
        // Sticky: the player/window may clear focus AFTER our first successful request, so keep
        // re-requesting only while the row isn't focused and drawer/dialogs aren't active.
        var elapsed = 0L
        while (elapsed < RestoreWindowMs &&
            !userMoved &&
            (forceRestoreNow || !TvFocusManager.isDrawerFocused) &&
            !TvFocusManager.isUpdateDialogOpen &&
            TvFocusManager.lastFocusedHomeCardId == targetId
        ) {
            if (!rowHasFocusState.value) {
                TvFocusManager.requestFocus(requester)
            }
            delay(RestoreStepMs)
            elapsed += RestoreStepMs
            withFrameNanos { }
        }
    }

    // CardDefaults.border/colors are @Composable (they cache internally), so they must not be
    // called inside remember { }.
    val cardBorder = CardDefaults.border(
        focusedBorder = Border(
            border = BorderStroke(width = CardBorderWidth, color = CardBorderColor),
            shape = RowCardShape
        )
    )

    val cardColors = CardDefaults.colors(
        containerColor = CardContainerColor,
        focusedContainerColor = CardFocusedContainerColor
    )
    val cardScale = remember { CardDefaults.scale(focusedScale = CardFocusedScale) }
    val cardShape = remember { CardDefaults.shape(shape = RowCardShape) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 12.dp)
    ) {
        RowTitle(text = row.cate, rowHasFocusState = rowHasFocusState)
        Spacer(Modifier.height(16.dp))

        // Windowed strip instead of a nested LazyRow: only the cards in
        // [windowStart, windowStart + RowWindowSize) are composed, so only their
        // posters load. Focus moves translate the strip (layout-phase offset, no
        // recomposition) and shift the window by one card at a time. There is no
        // lazy subcomposition/measure pass when this row enters the LazyColumn
        // viewport, which is what made vertical scrolling hitch.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                // Clip horizontally only: cards sliding left must disappear at the
                // drawer edge (LazyRow used to clip them), but the focused card's
                // scale/ring overflow above and below must stay visible.
                .drawWithContent {
                    clipRect(left = 0f, top = -100_000f, right = size.width, bottom = size.height + 100_000f) {
                        this@drawWithContent.drawContent()
                    }
                }
                .onFocusChanged { rowHasFocusState.value = it.hasFocus }
                .onGloballyPositioned {
                    stripTopPxRef[0] = it.positionInParent().y.roundToInt()
                }
        ) {
            Row(
                modifier = Modifier
                    .offset { IntOffset(rowOffsetPx.value.roundToInt(), 0) }
                    .wrapContentWidth(unbounded = true, align = Alignment.Start)
            ) {
                // Keeps every card at its true x (start padding + index * step) even
                // though earlier cards are not composed, so D-pad focus geometry and
                // the strip translation stay correct when the window shifts.
                Spacer(Modifier.width(RowStartPadding + (cardWidth + CardSpacing) * windowStart))
                val windowEnd = (windowStart + RowWindowSize).coerceAtMost(ids.size)
                for (index in windowStart until windowEnd) {
                    val id = ids[index]
                    key("${id}_$index") {
                        val onFocused: () -> Unit = remember(index, cardFocusRequesters, id, rowPosition, ensureWindowFor, animateRowToIndex) {
                            {
                                lastFocusedIndexRef[0] = index
                                ensureWindowFor(index)
                                animateRowToIndex(index)
                                TvFocusManager.lastFocusedContentRequester = cardFocusRequesters[index]
                                TvFocusManager.lastFocusedHomeCardId = id
                                TvFocusManager.lastFocusedHomeRowPosition = rowPosition
                                TvFocusManager.isCarouselLastFocused = false
                                TvFocusManager.lastFocusedSearchCardId = null
                                if (rowPosition != null) {
                                    TvFocusManager.rowFocusRequesters[rowPosition] = cardFocusRequesters[index]
                                }
                            }
                        }
                        val handleDeleteCard: () -> Unit = remember(index, ids, cardFocusRequesters, rowPosition, hasCarousel, onDelete, onDeleteLastCard, id) {
                            {
                                if (index + 1 < ids.size) {
                                    // 1. Right side has card -> focus it
                                    val targetId = ids[index + 1]
                                    pendingDeleteFromSize = ids.size
                                    pendingFocusTargetId = targetId
                                    onDelete?.invoke(id)
                                } else if (index > 0) {
                                    // 2. Else in left side -> focus it
                                    val targetId = ids[index - 1]
                                    pendingDeleteFromSize = ids.size
                                    pendingFocusTargetId = targetId
                                    onDelete?.invoke(id)
                                } else {
                                    // 3. Those card are last -> focus on above row card
                                    if (onDeleteLastCard != null) {
                                        onDeleteLastCard.invoke(rowPosition ?: 0)
                                    } else {
                                        if (rowPosition != null && rowPosition > 0) {
                                            val aboveRequester = TvFocusManager.rowFocusRequesters[rowPosition - 1]
                                            if (!TvFocusManager.requestFocus(aboveRequester)) {
                                                if (hasCarousel) {
                                                    TvFocusManager.requestFocus(TvFocusManager.carousel)
                                                }
                                            }
                                        } else if (hasCarousel) {
                                            TvFocusManager.requestFocus(TvFocusManager.carousel)
                                        }
                                    }
                                    onDelete?.invoke(id)
                                }
                            }
                        }
                        HomeMediaCard(
                            id = id,
                            imageUrl = remember(imageTemplate, id) { resolveCardImageUrl(imageTemplate, id) },
                            imgReferer = imgReferer,
                            isPortrait = isPortraitRow,
                            isTop10 = isTop10Row,
                            isContinueWatching = isContinueWatchingRow,
                            rank = index + 1,
                            isFirstInRow = index == 0,
                            isLastInRow = index == ids.lastIndex,
                            isFirstRow = (rowPosition == 0),
                            isLastRow = isLastRow,
                            rowPosition = rowPosition,
                            hasCarousel = hasCarousel,
                            cardWidth = cardWidth,
                            aspectRatio = aspectRatioValue,
                            widthPx = widthPx,
                            heightPx = heightPx,
                            border = cardBorder,
                            colors = cardColors,
                            scale = cardScale,
                            shape = cardShape,
                            focusRequester = cardFocusRequesters[index],
                            nextCardFocusRequester = if (index + 1 < cardFocusRequesters.size) cardFocusRequesters[index + 1] else null,
                            onFocused = onFocused,
                            onUserKey = onUserKey,
                            onUpToCarousel = onUpToCarousel,
                            onDelete = handleDeleteCard,
                            appNavController = appNavController
                        )
                        Spacer(Modifier.width(CardSpacing))
                    }
                }
            }
        }
    }
}

/** Isolated so the row-focus alpha animation only recomposes the title, not the whole row. */
@Composable
private fun RowTitle(text: String, rowHasFocusState: State<Boolean>) {
    // Drawn-phase read only (graphicsLayer) so the fade never recomposes the row.
    val titleAlpha = animateFloatAsState(
        targetValue = if (rowHasFocusState.value) 1f else 0.7f,
        animationSpec = tween(220),
        label = "rowTitleAlpha",
    )
    Text(
        text = text,
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = NetflixSansFontFamily,
        // Lines the title up with the first card (the row has RowStartPadding).
        modifier = Modifier
            .padding(start = RowStartPadding)
            .graphicsLayer { alpha = titleAlpha.value },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeMediaCard(
    id: String,
    imageUrl: String,
    imgReferer: String? = null,
    isPortrait: Boolean,
    isTop10: Boolean,
    isContinueWatching: Boolean = false,
    rank: Int,
    isFirstInRow: Boolean,
    isLastInRow: Boolean = false,
    isFirstRow: Boolean = false,
    isLastRow: Boolean = false,
    rowPosition: Int? = null,
    hasCarousel: Boolean = false,
    cardWidth: androidx.compose.ui.unit.Dp,
    aspectRatio: Float,
    widthPx: Int,
    heightPx: Int,
    border: CardBorder,
    colors: CardColors,
    scale: CardScale,
    shape: CardShape,
    focusRequester: FocusRequester,
    nextCardFocusRequester: FocusRequester? = null,
    onFocused: () -> Unit,
    onUserKey: () -> Unit = {},
    onUpToCarousel: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    appNavController: NavHostController,
) {
    val context = LocalContext.current

    val deleteFocusRequester = remember { FocusRequester() }
    var isDeleteFocused by remember { mutableStateOf(false) }

    val progressRatio = remember(id, isContinueWatching) {
        if (isContinueWatching) {
            PlaybackProgressStore.getProgressRatio(context, id)
        } else {
            null
        }
    }

    val rankDrawable = when (rank) {
        1 -> R.drawable.top_1
        2 -> R.drawable.top_2
        3 -> R.drawable.top_3
        4 -> R.drawable.top_4
        5 -> R.drawable.top_5
        6 -> R.drawable.top_6
        7 -> R.drawable.top_7
        8 -> R.drawable.top_8
        9 -> R.drawable.top_9
        10 -> R.drawable.top_10
        else -> R.drawable.top_10
    }

    var lastFocusGainTime by remember { mutableLongStateOf(0L) }
    // UI-only: tracks whether the Card itself holds focus (used for z-order and the delete chip).
    var isCardFocused by remember { mutableStateOf(false) }

    // Continue Watching: the tiny delete chip must not drive the vertical scroll (it used to centre the
    // chip, i.e. the card's top-right corner, in the viewport). Any bring-into-view request coming from
    // inside this card is widened to the whole card, so focusing the chip scrolls exactly like focusing the card.
    //
    // The size comes from widthPx/heightPx (the card is exactly width(cardWidth).aspectRatio(..)), NOT
    // from onSizeChanged: after deleting a card its neighbour is re-created (item keys contain the
    // index), and a fresh card has size 0x0 until its first layout. The focus request that follows the
    // delete arrives before that, so the parent got a 0x0 rect at the card's top-left corner and
    // scrolled the list so the card's *top edge* sat at the screen centre, i.e. the row ended up too low.
    val cardBringIntoViewResponder = remember(widthPx, heightPx) {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect =
                Rect(0f, 0f, widthPx.toFloat(), heightPx.toFloat())

            override suspend fun bringChildIntoView(localRect: () -> Rect?) = Unit
        }
    }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .aspectRatio(aspectRatio)
            .then(
                if (isContinueWatching) {
                    Modifier
                        .bringIntoViewResponder(cardBringIntoViewResponder)
                } else {
                    Modifier
                }
            )
            // The focused card is drawn above its neighbours so its scaled edge + ring are never clipped.
            .zIndex(if (isCardFocused || isDeleteFocused) 1f else 0f)
    ) {

        Card(
            onClick = {
                // Ignore accidental clicks if this card gained focus within the last 400ms (e.g. from deleting adjacent card)
                if (SystemClock.uptimeMillis() - lastFocusGainTime < 400L) {
                    return@Card
                }
                Log.d("HomeMediaRows", "Clicked card ID: $id")
                onFocused()
                HomeReturnFocus.markNavigatingAway()
                appNavController.navigate(Routes.details(id))
            },
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    isCardFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        lastFocusGainTime = SystemClock.uptimeMillis()
                        onFocused()
                    }
                }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) onUserKey()
                    // Consume stray KeyUp events for Center / Enter if card gained focus very recently
                    if (event.type == KeyEventType.KeyUp &&
                        (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                        SystemClock.uptimeMillis() - lastFocusGainTime < 400L
                    ) {
                        return@onPreviewKeyEvent true
                    }
                    if (event.type == KeyEventType.KeyDown) {
                        when {
                            isContinueWatching && event.key == Key.DirectionRight -> {
                                TvFocusManager.requestFocus(deleteFocusRequester)
                                true
                            }
                            isLastInRow && event.key == Key.DirectionRight -> {
                                // Last card: consume Right so Compose's default focus
                                // search does not jump to a card in the row above.
                                true
                            }
                            isContinueWatching && (event.key == Key.Delete || event.key == Key.Menu) -> {
                                onDelete?.invoke()
                                true
                            }
                            isFirstInRow && event.key == Key.DirectionLeft -> {
                                TvFocusManager.requestDrawerFocus()
                                true
                            }
                            isLastRow && event.key == Key.DirectionDown -> {
                                // Bottom edge: consume so focus search cannot
                                // jump to the drawer account logo.
                                true
                            }
                            isFirstRow && hasCarousel && event.key == Key.DirectionUp -> {
                                if (onUpToCarousel != null) {
                                    onUpToCarousel()
                                } else {
                                    TvFocusManager.focusCarouselDirectly()
                                }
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
                            .precision(Precision.INEXACT) // lets Coil reuse similarly-sized cached bitmaps instead of always decoding exact-fit
                            .allowRgb565(true) // ~half the memory + decode time of ARGB_8888; posters don't need alpha/full color depth
                            .apply {
                                if (!imgReferer.isNullOrBlank()) {
                                    setHeader("Referer", imgReferer)
                                }
                                setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                            }
                            .crossfade(false) // no fade while scrolling; container colour is the placeholder
                            .build()
                    },
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )

                // Bottom Gradient for Top 10 rows
                if (isTop10 && rank <= 10){
                    val bottomGradient = remember {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.95f)
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(70.dp)
                            .align(Alignment.BottomCenter)
                            .background(bottomGradient)
                    )
                }

                // Netflix-Style Continue Watching Bottom Scrim Gradient & Progress Bar
                if (isContinueWatching) {
                    val ratio = (progressRatio ?: 0.35f).coerceIn(0f, 1f)

                    val continueWatchingGradient = remember {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.80f),
                                Color.Black.copy(alpha = 0.95f)
                            )
                        )
                    }

                    // Bottom scrim gradient
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .align(Alignment.BottomCenter)
                            .background(continueWatchingGradient)
                    )

                    // Netflix red progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 10.dp,
                                end = 10.dp,
                                bottom = 10.dp
                            )
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.30f))
                            .zIndex(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFE50914))
                        )
                    }
                }
            }
        }

        // TV-Focusable Delete button for Continue Watching cards (Top-Right)
        if (isContinueWatching) {
            // State handles (not `by`): read only in graphicsLayer/drawBehind so the card never recomposes per frame.
            val deleteFocusProgress = animateFloatAsState(
                targetValue = if (isDeleteFocused) 1f else 0f,
                animationSpec = tween(120),
                label = "deleteFocusProgress",
            )
            val deleteVisibility = animateFloatAsState(
                targetValue = if (!HideDeleteUntilFocused || isCardFocused || isDeleteFocused) 1f else 0f,
                animationSpec = tween(160),
                label = "deleteVisibility",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .focusRequester(deleteFocusRequester)
                    .onFocusChanged { isDeleteFocused = it.isFocused }
                    .focusable()
                    .graphicsLayer {
                        val visibility = deleteVisibility.value
                        val chipScale = lerp(0.85f, 1f, visibility) * lerp(1f, 1.1f, deleteFocusProgress.value)
                        scaleX = chipScale
                        scaleY = chipScale
                        alpha = visibility
                    }
                    .size(32.dp)
                    .clip(CircleShape)
                    .drawBehind {
                        val f = deleteFocusProgress.value
                        drawCircle(color = lerpColor(Color(0xFF0B0B0B).copy(alpha = 0.78f), Color.White, f))
                        val strokeWidth = lerp(1.dp.toPx(), 2.5.dp.toPx(), f)
                        drawCircle(
                            color = lerpColor(Color.White.copy(alpha = 0.55f), DeleteAccentColor, f),
                            radius = (size.minDimension - strokeWidth) / 2f,
                            style = Stroke(width = strokeWidth),
                        )
                    }
                    .onPreviewKeyEvent { event ->
                        when {
                            event.type == KeyEventType.KeyDown &&
                                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) -> {
                                true
                            }
                            event.type == KeyEventType.KeyUp &&
                                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) -> {
                                onDelete?.invoke()
                                true
                            }
                            event.type == KeyEventType.KeyDown &&
                                    (event.key == Key.DirectionLeft || event.key == Key.Back) -> {
                                TvFocusManager.requestFocus(focusRequester)
                                true
                            }
                            event.type == KeyEventType.KeyDown &&
                                    event.key == Key.DirectionRight -> {
                                // No next card (last CW card): consume Right so focus
                                // does not jump to the row above.
                                if (nextCardFocusRequester == null) {
                                    true
                                } else if (TvFocusManager.requestFocus(nextCardFocusRequester)) {
                                    true
                                } else {
                                    false
                                }
                            }
                            event.type == KeyEventType.KeyDown &&
                                    event.key == Key.DirectionUp &&
                                    isFirstRow &&
                                    hasCarousel -> {
                                if (onUpToCarousel != null) {
                                    onUpToCarousel()
                                } else {
                                    TvFocusManager.focusCarouselDirectly()
                                }
                                true
                            }
                            event.type == KeyEventType.KeyDown &&
                                    event.key == Key.DirectionDown -> {
                                TvFocusManager.requestFocus(focusRequester)
                                true
                            }
                            else -> false
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDelete?.invoke() }
                    .zIndex(4f),
                contentAlignment = Alignment.Center
            ) {
                DeleteGlyph(focusProgress = deleteFocusProgress)
            }
        }

        // Netflix Top Number
        if (isTop10 && rank <= 10) {
            Image(
                painter = painterResource(rankDrawable),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (14).dp, y = (-14).dp)
                    .height(44.dp)
                    .zIndex(2f)
            )
        }
    }
}

/** Isolated so the tint animation only recomposes this icon, not the whole card. */
@Composable
private fun DeleteGlyph(focusProgress: State<Float>) {
    Icon(
        imageVector = Icons.Default.Delete,
        contentDescription = "Remove from Continue Watching",
        tint = lerpColor(Color.White, DeleteAccentColor, focusProgress.value),
        modifier = Modifier.size(18.dp)
    )
}