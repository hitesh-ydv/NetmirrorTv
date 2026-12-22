package com.netmirror.netmirrortv.ui.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netmirror.netmirrortv.ui.theme.NetflixSansFontFamily
import com.netmirror.netmirrortv.ui.home.CardBorderColor
import com.netmirror.netmirrortv.ui.home.CardBorderWidth
import com.netmirror.netmirrortv.ui.home.CardContainerColor
import com.netmirror.netmirrortv.ui.home.CardFocusedContainerColor
import com.netmirror.netmirrortv.ui.home.CardFocusedScale
import com.netmirror.netmirrortv.ui.home.CardSpacing
import com.netmirror.netmirrortv.ui.home.PosterFadeMs
import com.netmirror.netmirrortv.ui.home.RowCardShape
import com.netmirror.netmirrortv.ui.home.LandscapeAspectRatio
import com.netmirror.netmirrortv.ui.home.PortraitAspectRatio
import com.netmirror.netmirrortv.ui.home.RowEndPadding
import com.netmirror.netmirrortv.ui.home.RowStartPadding
import com.netmirror.netmirrortv.ui.home.calculateCardWidth
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.netmirror.netmirrortv.utils.Constants
import com.netmirror.netmirrortv.navigation.Routes
import com.netmirror.netmirrortv.utils.PlaybackProgressStore
import com.netmirror.netmirrortv.utils.ProgressInfo
import com.netmirror.netmirrortv.utils.TvFocusManager
import com.netmirror.netmirrortv.utils.WatchlistStore
import com.yourapp.data.model.TitleDetailsResponse
import com.yourapp.data.model.Episode
import com.yourapp.data.model.Season
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val AccentGreen = Color(0xFF46D369)
private val FocusGlow = Color(0x66FFFFFF) // semi‑transparent white glow

// ---- Shared motion / focus tokens (UI only) ----------------------------------------------
private const val FocusAnimMs = 140
private val FocusRingColor = Color.White
private val HeroButtonShape = RoundedCornerShape(10.dp)
private val EpisodeFocusedColor = Color(0xFF242424)
private val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0f, 0f, 1f)
// Page-level scrolls (hero <-> tabs): one consistent, decelerating curve.
private val PageScrollSpec: AnimationSpec<Float> = tween(380, easing = EmphasizedDecelerate)
// Focus-driven scrolls: critically damped, ~0.2s, keeps velocity when the D-pad is held.
private val FocusScrollSpec: AnimationSpec<Float> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 320f)

/** Draws a focus ring INSIDE the current bounds, faded by [progress] (0f..1f). */
private fun DrawScope.drawFocusRing(
    progress: Float,
    cornerRadius: Dp,
    width: Dp = 2.dp,
    color: Color = FocusRingColor,
) {
    if (progress <= 0f) return
    val w = width.toPx()
    drawRoundRect(
        color = color.copy(alpha = color.alpha * progress),
        topLeft = Offset(w / 2f, w / 2f),
        size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius((cornerRadius.toPx() - w / 2f).coerceAtLeast(0f)),
        style = Stroke(width = w),
    )
}

// Disables Compose's built-in "scroll focused item into view" behavior so that
// ONLY our manual scrollState.animateScrollTo(...) calls control page scrolling.
@OptIn(ExperimentalFoundationApi::class)
private object NoOpBringIntoViewSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

// Centers the focused item in its viewport (horizontally in LazyRow or vertically in page scroll)
@OptIn(ExperimentalFoundationApi::class)
private object CenterBringIntoViewSpec : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = FocusScrollSpec

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val itemCenter = offset + size / 2f
        val containerCenter = containerSize / 2f
        return itemCenter - containerCenter
    }
}

@Composable
fun DetailsScreen(
    navController: NavHostController,
    id: String,
    viewModel: DetailsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(id) { viewModel.load(id) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (val s = state) {
            is DetailsUiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color(0xFFE50914)
                )
            }
            is DetailsUiState.Error -> {
                DetailsErrorView(
                    message = s.message,
                    onRetry = { viewModel.load(id, force = true) }
                )
            }
            is DetailsUiState.Success -> {
                val episodesState by viewModel.episodesState.collectAsState()

                LaunchedEffect(s.data.main_id) {
                    viewModel.seedEpisodesFromDetails(s.data)
                }

                DetailsContent(
                    data = s.data,
                    episodesState = episodesState,
                    onSeasonSelected = viewModel::selectSeason,
                    onLoadMoreEpisodes = viewModel::loadMoreEpisodes,
                    onPlayClick = { playId ->
                        navController.navigate(
                            Routes.player(
                                id = playId,
                                mainId = s.data.main_id,
                                type = s.data.type ?: "m"
                            )
                        )
                    },
                    onAddClick = { titleData, isCurrentlyInWatchlist ->
                        viewModel.toggleWatchlist(titleData, isCurrentlyInWatchlist)
                    },
                    onEpisodeClick = { episode ->
                        navController.navigate(
                            Routes.player(
                                id = episode.id,
                                mainId = s.data.main_id,
                                type = s.data.type ?: "t"
                            )
                        )
                    },
                    onSuggestionClick = { suggestionId -> navController.navigate(Routes.details(suggestionId)) }
                )
            }
        }

    }
}

/** Full-screen, Netflix TV style error page with a single, pre-focused retry button. */
@Composable
private fun DetailsErrorView(
    message: String,
    onRetry: () -> Unit
) {
    val retryFocusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = tween(FocusAnimMs),
        label = "retryScale"
    )

    // Without this the remote has nothing selected on the error page.
    LaunchedEffect(Unit) {
        delay(150)
        requestFocusSafely(retryFocusRequester)
    }

    ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = NetflixSansFontFamily)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Very soft red light from the top, fading into black.
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF2A0608),
                        0.55f to Color.Black
                    )
                )
                .padding(horizontal = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFE50914),
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Something went wrong",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "We couldn't load this title. Check your internet connection and try again.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 16.sp,
                lineHeight = 24.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 460.dp)
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onRetry,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (focused) Color.White else Color.White.copy(alpha = 0.16f),
                    contentColor = if (focused) Color.Black else Color.White
                ),
                contentPadding = PaddingValues(horizontal = 36.dp, vertical = 12.dp),
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .focusRequester(retryFocusRequester)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text("Try Again", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(32.dp))
                // The original error text, kept small for troubleshooting.
                Text(
                    text = message,
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun DetailsContent(
    data: TitleDetailsResponse,
    episodesState: EpisodesUiState,
    onSeasonSelected: (String) -> Unit,
    onLoadMoreEpisodes: () -> Unit,
    onPlayClick: (String) -> Unit,
    onAddClick: (TitleDetailsResponse, Boolean) -> Unit,
    onEpisodeClick: (Episode) -> Unit = {},
    onSuggestionClick: (String) -> Unit = {}
) {
    val context = LocalContext.current

    // Re-read local progress every time Details comes back to the front (e.g. returning
    // from Player), so Play -> Resume, the S1 E3 label, progress bar and remaining time
    // update immediately instead of showing the state from first composition.
    var playStateRefreshTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME, LocalLifecycleOwner.current) {
        playStateRefreshTick++
    }

    val playState = remember(
        data,
        episodesState.episodes,
        episodesState.seasonId,
        playStateRefreshTick
    ) {
        resolvePlayButtonState(context, data, episodesState)
    }

    val playFocusRequester = remember { FocusRequester() }
    val addFocusRequester = remember { FocusRequester() }

    // The declarations of pendingEpisodeRestoreIndex/episodeRestoreTarget are further below,
    // so the registration is done after them (see `contentRequester`).

    val ott = com.netmirror.netmirrortv.utils.AppSession.currentOtt().ifBlank { data.ott.orEmpty() }
    val videoId = if (data.type == "t") "SE_${data.main_id}" else data.main_id
    var isInWatchlist by remember(data.main_id, ott) {
        mutableStateOf(WatchlistStore.isInWatchlist(context, ott, videoId))
    }
    // A new instance on every click, so the toast timer restarts on rapid presses.
    var watchlistToast by remember(data.main_id) { mutableStateOf<WatchlistToastData?>(null) }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    // Default behavior — restored inside horizontal chip/card rows below (they're
    // separate scrollable containers, so it's safe there), and also swapped in
    // dynamically for the OUTER page scroll itself while focus sits inside the
    // episode rows list (see `pageBringIntoViewSpec` below), so a focused
    // EpisodeRow centers by scrolling the whole page instead of a nested container.
    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    // Ambient used by the outer page Column's verticalScroll. Defaults to NoOp so
    // that hero/tab focus changes don't fight our manual scrollState.animateScrollTo(...)
    // jumps (down-key -> episodes, back-to-top, etc). Episode rows flip this to
    // `episodesBringIntoViewSpec` while focus is among them, then flip it back on exit.
    var pageBringIntoViewSpec by remember { mutableStateOf<BringIntoViewSpec>(NoOpBringIntoViewSpec) }
    // Prevents the initial focus request from triggering a scroll animation — only real user focus navigation should scroll.
    var hasInitializedFocus by remember { mutableStateOf(false) }
    // Index of the episode the user opened the player from. rememberSaveable survives the
    // trip to the player screen (the details composition is disposed meanwhile), so on
    // return we can focus that episode instead of the Play button. -1 = nothing to restore.
    var pendingEpisodeRestoreIndex by rememberSaveable(data.main_id) { mutableIntStateOf(-1) }
    // Requester of the episode row to restore; used by the outer focusRestorer / TvFocusManager
    // so that no one else (Play button) grabs focus while a restore is pending.
    var episodeRestoreTarget by remember { mutableStateOf<FocusRequester?>(null) }

    val contentRequester =
        if (pendingEpisodeRestoreIndex >= 0) episodeRestoreTarget ?: playFocusRequester else playFocusRequester
    TvFocusManager.currentScreenContentRequester = contentRequester

    DisposableEffect(Unit) {
        onDispose {
            if (TvFocusManager.currentScreenContentRequester == contentRequester ||
                TvFocusManager.currentScreenContentRequester == playFocusRequester
            ) {
                TvFocusManager.currentScreenContentRequester = null
            }
        }
    }

    ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = NetflixSansFontFamily)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenHeight = maxHeight
            val density = LocalDensity.current
            val screenHeightPx = with(density) { screenHeight.roundToPx() }

            val episodesBringIntoViewSpec = remember(screenHeightPx, scrollState) {
                object : BringIntoViewSpec {
                    override val scrollAnimationSpec: AnimationSpec<Float> = FocusScrollSpec

                    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                        val itemCenter = offset + size / 2f
                        val containerCenter = containerSize / 2f
                        val desiredDelta = itemCenter - containerCenter
                        // Prevent scrolling above screenHeightPx so content above tabs never peeks through
                        val minAllowedDelta = (screenHeightPx - scrollState.value).toFloat()
                        return desiredDelta.coerceAtLeast(minAllowedDelta)
                    }
                }
            }

            CompositionLocalProvider(LocalBringIntoViewSpec provides pageBringIntoViewSpec) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusGroup()
                        .focusRestorer {
                            if (pendingEpisodeRestoreIndex >= 0) episodeRestoreTarget ?: playFocusRequester
                            else playFocusRequester
                        }
                        .verticalScroll(scrollState)
                ) {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(screenHeight)
                    ) {

                        // ===========================
                        // Background Poster
                        // ===========================
                        AsyncImage(
                            model = remember(data.posterUrl, data.img_referer) {
                                ImageRequest.Builder(context)
                                    .data(data.posterUrl)
                                    .apply {
                                        val referer = data.img_referer
                                        if (!referer.isNullOrBlank()) {
                                            setHeader("Referer", referer)
                                        }
                                        setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                                    }
                                    .crossfade(true)
                                    .build()
                            },
                            contentDescription = data.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                        )

                        // Netflix-style scrims: dark on the left for the text, fading into the artwork on the right.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.00f to Color.Black.copy(alpha = 0.96f),
                                        0.38f to Color.Black.copy(alpha = 0.82f),
                                        0.65f to Color.Black.copy(alpha = 0.30f),
                                        1.00f to Color.Transparent
                                    )
                                )
                        )

                        // Soft top vignette
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.22f)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                                    )
                                )
                        )

                        // Soft fade into the tabs section so the hero never ends on a hard edge.
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(0.40f)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f), Color.Black)
                                    )
                                )
                        )

//                    // Vertical Gradient
//                    Box(
//                        modifier = Modifier
//                            .fillMaxSize()
//                            .background(
//                                Brush.verticalGradient(
//                                    colors = listOf(
//                                        Color.Transparent,
//                                        Color.Black.copy(alpha = 0.85f)
//                                    )
//                                )
//                            )
//                    )

                        // ===========================
                        // Bottom Left Content
                        // ===========================
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.65f)
                                .padding(
                                    start = 48.dp,
                                    end = 24.dp,
                                    bottom = 20.dp
                                )
                                .focusGroup()
                                .focusRestorer()
                                .onFocusChanged { state ->
                                    if (state.hasFocus && hasInitializedFocus) {
                                        coroutineScope.launch { scrollState.animateScrollTo(0, animationSpec = PageScrollSpec) }
                                    }
                                },
                            horizontalAlignment = Alignment.Start
                        ) {

                            // OTT Logo
                            data.ott_logo?.logo?.let { logoUrl ->
                                StaggeredReveal(delayMillis = 0) {
                                    AsyncImage(
                                        model = remember(logoUrl, data.img_referer) {
                                            ImageRequest.Builder(context)
                                                .data(logoUrl)
                                                .apply {
                                                    val referer = data.img_referer
                                                    if (!referer.isNullOrBlank()) {
                                                        setHeader("Referer", referer)
                                                    }
                                                    setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                                                }
                                                .crossfade(true)
                                                .build()
                                        },
                                        contentDescription = data.ott,
                                        modifier = Modifier
                                            .widthIn(max = 120.dp)
                                            .heightIn(max = 180.dp)
                                            .padding(bottom = 19.dp)
                                        ,
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }

                            // Title
                            StaggeredReveal(delayMillis = 60) {
                                Text(
                                    text = data.title,
                                    color = Color.White,
                                    fontSize = 46.sp,
                                    lineHeight = 50.sp,
                                    letterSpacing = (-0.5).sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NetflixSansFontFamily,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        shadow = Shadow(
                                            color = Color.Black.copy(alpha = 0.8f),
                                            offset = Offset(0f, 4f),
                                            blurRadius = 16f
                                        )
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Meta
                            StaggeredReveal(delayMillis = 120) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    data.year?.let { MetaText(it) }
                                    data.ua?.let { MetaBadge(it) }
                                    data.runtime?.let { MetaText(it) }
                                    data.hdsd?.let { MetaBadge(it) }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Languages
                            data.lang?.takeIf { it.isNotEmpty() }?.let { langs ->
                                StaggeredReveal(delayMillis = 180) {
                                    LanguagesRow(langs.map { it.l }, defaultBringIntoViewSpec)
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                            }

                            // Description
                            data.desc?.let {
                                StaggeredReveal(delayMillis = 240) {
                                    Text(
                                        text = it,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 16.sp,
                                        fontFamily = NetflixSansFontFamily,
                                        modifier = Modifier.widthIn(max = 560.dp),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 26.sp,
                                        style = TextStyle(
                                            shadow = Shadow(
                                                color = Color.Black.copy(alpha = 0.4f),
                                                offset = Offset(0f, 2f),
                                                blurRadius = 8f
                                            )
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(32.dp))

                            // Buttons
                            StaggeredReveal(delayMillis = 300) {
                                Row(
                                    modifier = Modifier
                                        .focusGroup()
                                        .focusRestorer(),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    PlayButton(
                                        onClick = { onPlayClick(playState.targetPlayId) },
                                        state = playState,
                                        focusRequester = playFocusRequester
                                    )

                                    AddButton(
                                        onClick = {
                                            val wasInWatchlist = isInWatchlist
                                            isInWatchlist = !wasInWatchlist
                                            onAddClick(data, wasInWatchlist)
                                            watchlistToast = WatchlistToastData(added = !wasInWatchlist)
                                        },
                                        isInWatchlist = isInWatchlist,
                                        focusRequester = addFocusRequester
                                    )
                                }
                            }
                        }
                    } // end hero Box

                    // ===========================
                    // Tabs Section (Episodes / More Like This / More About)
                    // ===========================
                    DetailsTabsSection(
                        data = data,
                        episodesState = episodesState,
                        onSeasonSelected = onSeasonSelected,
                        onLoadMoreEpisodes = onLoadMoreEpisodes,
                        defaultBringIntoViewSpec = defaultBringIntoViewSpec,
                        minHeight = screenHeight,
                        onEpisodeClick = { index, episode ->
                            pendingEpisodeRestoreIndex = index
                            onEpisodeClick(episode)
                        },
                        pendingEpisodeRestoreIndex = pendingEpisodeRestoreIndex,
                        onEpisodeRestored = { success ->
                            if (pendingEpisodeRestoreIndex >= 0) {
                                pendingEpisodeRestoreIndex = -1
                                if (!success) requestFocusSafely(playFocusRequester)
                            }
                        },
                        onRestoreTarget = { episodeRestoreTarget = it },
                        onSuggestionClick = onSuggestionClick,
                        onTabsFocused = {
                            if (hasInitializedFocus) {
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(
                                        screenHeightPx,
                                        animationSpec = PageScrollSpec
                                    )
                                }
                            }
                        },
                        onEpisodesFocusChanged = { hasFocus ->
                            // While focus is among episode rows, let the outer page
                            // scroll with episodesBringIntoViewSpec to center focused episode rows vertically
                            // without scrolling above screenHeightPx (preventing hero content above tabs from showing);
                            // otherwise keep it NoOp'd so it doesn't fight the manual jumps above.
                            pageBringIntoViewSpec =
                                if (hasFocus) episodesBringIntoViewSpec else NoOpBringIntoViewSpec
                        },
                        onMoreAboutFocusChanged = { hasFocus ->
                            // While focus is among more about items, center them vertically
                            // without scrolling above screenHeightPx
                            pageBringIntoViewSpec =
                                if (hasFocus) episodesBringIntoViewSpec else NoOpBringIntoViewSpec
                        }
                    )

                    Spacer(modifier = Modifier.height(48.dp))
                }
            } // end CompositionLocalProvider (NoOpBringIntoViewSpec)

            // Overlay: drawn above the page, never takes D-pad focus.
            WatchlistToast(
                toast = watchlistToast,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .zIndex(10f)
            )
        } // end BoxWithConstraints
    } // end ProvideTextStyle

    LaunchedEffect(Unit) {
        if (pendingEpisodeRestoreIndex >= 0) {
            // Returning from the player: EpisodesTabContent focuses the episode and resets
            // the index to -1. If that never happens (e.g. episodes failed to load), fall back to Play.
            val restored = withTimeoutOrNull(5000) {
                snapshotFlow { pendingEpisodeRestoreIndex }.first { it < 0 }
            } != null
            if (!restored) {
                pendingEpisodeRestoreIndex = -1
                requestFocusSafely(playFocusRequester)
            }
        } else {
            delay(150)
            TvFocusManager.requestFocus(playFocusRequester)
        }
        hasInitializedFocus = true
    }
}

/**
 * Fades + lifts its content in after [delayMillis]. Only read in graphicsLayer (draw phase), so it never
 * recomposes the content, and it does not touch focus: it is a plain wrapper Box.
 */
@Composable
private fun StaggeredReveal(
    delayMillis: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val progress = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = delayMillis, easing = EmphasizedDecelerate),
        label = "detailsReveal",
    )
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = (1f - p) * 20.dp.toPx()
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    ) {
        content()
    }
}

@Composable
private fun MetaText(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.80f),
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium
    )
}

// Small outlined box, like the maturity-rating / HD tags on Netflix.
@Composable
private fun MetaBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LanguagesRow(languages: List<String>, defaultBringIntoViewSpec: BringIntoViewSpec) {
    val scrollState = rememberScrollState()
    val languageFocusRequesters = remember(languages) { languages.map { FocusRequester() } }

    CompositionLocalProvider(LocalBringIntoViewSpec provides CenterBringIntoViewSpec) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .focusGroup()
                .focusRestorer(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            languages.forEachIndexed { index, lang ->
                LanguageChip(
                    text = lang,
                    focusRequester = languageFocusRequesters.getOrElse(index) { remember { FocusRequester() } }
                )
            }
        }
    }
}

@Composable
private fun LanguageChip(
    text: String,
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) bringIntoViewRequester.bringIntoView()
    }

    // Glow effect on focus – we use a semi‑transparent border
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) Color.White.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.2f),
        animationSpec = tween(FocusAnimMs),
        label = "langBorder"
    )
    val backgroundColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(FocusAnimMs),
        label = "langBackground"
    )
    val textColor by animateColorAsState(
        targetValue = if (isFocused) Color.Black else Color.White.copy(alpha = 0.85f),
        animationSpec = tween(FocusAnimMs),
        label = "langText"
    )

    Box(
        modifier = Modifier
            .focusRequester(focusRequester)
            .bringIntoViewRequester(bringIntoViewRequester)
            .clip(RoundedCornerShape(24.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// Direct requestFocus first (no dependency on TvFocusManager internals), then the manager as fallback.
private fun requestFocusSafely(requester: FocusRequester): Boolean =
    runCatching { requester.requestFocus() }.getOrDefault(false) ||
            runCatching { TvFocusManager.requestFocus(requester) }.getOrDefault(false)

private fun parseDurationToSeconds(durationStr: String?): Long {
    if (durationStr.isNullOrBlank()) return 0L
    var totalSec = 0L
    val hoursMatch = Regex("(\\d+)\\s*h", RegexOption.IGNORE_CASE).find(durationStr)
    if (hoursMatch != null) {
        totalSec += (hoursMatch.groupValues[1].toLongOrNull() ?: 0L) * 3600L
    }
    val minsMatch = Regex("(\\d+)\\s*m", RegexOption.IGNORE_CASE).find(durationStr)
    if (minsMatch != null) {
        totalSec += (minsMatch.groupValues[1].toLongOrNull() ?: 0L) * 60L
    }
    if (totalSec == 0L) {
        val digitsOnly = durationStr.filter { it.isDigit() }.toLongOrNull()
        if (digitsOnly != null && digitsOnly < 500) {
            totalSec = digitsOnly * 60L
        }
    }
    return totalSec
}

/**
 * Single source of truth for the hero Play/Resume button, for both movies and series.
 * The button label, S1 E3 episode label, progress bar, remaining time and the id that
 * actually plays all come from this one state, so they can never disagree.
 */
private data class PlayButtonState(
    val targetPlayId: String,
    val isResume: Boolean,
    val episodeLabel: String? = null,
    val ratio: Float? = null,
    val remainingText: String = ""
)

private fun resolvePlayButtonState(
    context: android.content.Context,
    data: TitleDetailsResponse,
    episodesState: EpisodesUiState
): PlayButtonState {
    val isSeries = data.isSeries

    // Series: local last episode wins, then the server's last_ep, then the first
    // episode (fresh start), then main_id as a last resort.
    val localLastEpisodeId = if (isSeries) {
        PlaybackProgressStore.getSeriesLastEpisode(context, data.main_id)
            ?.takeIf { it.isNotBlank() && !it.contains(':') }
    } else {
        null
    }
    val firstEpisodeId = data.episodes?.filterNotNull()?.firstOrNull()?.id
        ?.takeIf { it.isNotBlank() }
        ?: episodesState.episodes.firstOrNull()?.id?.takeIf { it.isNotBlank() }
    val targetPlayId = if (isSeries) {
        localLastEpisodeId
            ?: data.last_ep?.takeIf { it.isNotBlank() }
            ?: firstEpisodeId
            ?: data.main_id
    } else {
        data.main_id
    }

    // Real progress only -- no fake fallback ratio. Local first, then the server's
    // episode completion percentage.
    val localProgress = PlaybackProgressStore.getProgressInfo(
        context = context,
        mainId = data.main_id,
        type = data.type,
        lastEp = data.last_ep
    )
    var ratio = localProgress?.ratio
    var remainingText = localProgress?.remainingText.orEmpty()
    if (ratio == null && isSeries) {
        val targetEpisode = (data.episodes?.filterNotNull().orEmpty() + episodesState.episodes)
            .firstOrNull { it.id == targetPlayId }
        val serverRatio = targetEpisode?.complate?.toFloatOrNull()?.div(100f)?.coerceIn(0f, 1f)
        if (serverRatio != null && serverRatio > 0.01f && serverRatio < 0.99f) {
            ratio = serverRatio
            val durationStr = targetEpisode?.info
                ?.firstOrNull { it.contains("m") || it.contains("h") || it.contains("min") }
                ?: data.runtime
            val durationSec = parseDurationToSeconds(durationStr)
            val remainingSec = if (durationSec > 0) ((1f - serverRatio) * durationSec).toLong() else 0L
            remainingText = if (remainingSec > 0) {
                PlaybackProgressStore.formatRemainingTime(remainingSec)
            } else {
                ""
            }
        }
    }
    if (ratio != null && (ratio <= 0.01f || ratio >= 0.99f)) {
        // Barely started or effectively finished: treat as fresh Play, no bar.
        ratio = null
        remainingText = ""
    }

    // Resume title: local (matches the local last episode) before server.
    val resumeTitle = if (isSeries) {
        if (localLastEpisodeId != null) {
            PlaybackProgressStore.getSeriesResumeTitle(context, data.main_id)
                ?.takeIf { it.isNotBlank() }
                ?: data.resume_title?.takeIf { it.isNotBlank() }
        } else {
            data.resume_title?.takeIf { it.isNotBlank() }
                ?: PlaybackProgressStore.getSeriesResumeTitle(context, data.main_id)
                    ?.takeIf { it.isNotBlank() }
        }
    } else {
        null
    }

    val hasStartedEpisode = isSeries &&
            (localLastEpisodeId != null || !data.last_ep.isNullOrBlank())
    val isResume = ratio != null || (hasStartedEpisode && resumeTitle != null)

    // "S1 E3" label: from the resume title first, then from the loaded episode list.
    val episodeLabel = if (isSeries && isResume) {
        val fromTitle = resumeTitle?.let { title ->
            Regex("""S\s*(\d+)\s*[:\-]?\s*E\s*(\d+)""", RegexOption.IGNORE_CASE)
                .find(title)
                ?.let { "S${it.groupValues[1]} E${it.groupValues[2]}" }
        }
        fromTitle ?: run {
            val targetEpisode = (data.episodes?.filterNotNull().orEmpty() + episodesState.episodes)
                .firstOrNull { it.id == targetPlayId }
            val episodeNumber = targetEpisode?.ep?.filter { it.isDigit() }
                ?.takeIf { it.isNotBlank() }
            val season = data.season.orEmpty()
                .firstOrNull { it.id == episodesState.seasonId }
                ?: data.season.orEmpty().firstOrNull { it.selected == true }
                ?: data.season.orEmpty().firstOrNull()
            val seasonNumber = season?.s
                ?.let { Regex("""\d+""").find(it)?.value }
                ?: data.season.orEmpty().indexOf(season)
                    .takeIf { it >= 0 }?.plus(1)?.toString()

            when {
                episodeNumber != null && seasonNumber != null -> "S$seasonNumber E$episodeNumber"
                episodeNumber != null -> "E$episodeNumber"
                else -> resumeTitle?.substringBefore(" -")?.trim()
                    ?.takeIf { it.isNotBlank() }?.take(18)
            }
        }
    } else {
        null
    }

    return PlayButtonState(
        targetPlayId = targetPlayId,
        isResume = isResume,
        episodeLabel = episodeLabel,
        ratio = ratio,
        remainingText = remainingText
    )
}

@Composable
private fun PlayButton(
    onClick: () -> Unit,
    state: PlayButtonState,
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    // One progress value drives scale + shadow in the draw phase (no recomposition per frame).
    val focusProgress = animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(FocusAnimMs),
        label = "playFocus"
    )

    val background by animateColorAsState(
        targetValue = if (focused) Color.White else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(FocusAnimMs),
        label = "playBackground"
    )

    val contentColor by animateColorAsState(
        targetValue = if (focused) Color.Black else Color.White,
        animationSpec = tween(FocusAnimMs),
        label = "playContent"
    )

    val isResume = state.isResume
    // Width animates smoothly when Play becomes Resume / the S1 E3 label appears
    // (e.g. after returning from Player), instead of jumping.
    val buttonWidth by animateDpAsState(
        targetValue = when {
            state.episodeLabel != null -> 250.dp
            isResume -> 200.dp
            else -> 180.dp
        },
        animationSpec = tween(FocusAnimMs),
        label = "playButtonWidth"
    )
    // Progress bar fill also animates to the latest ratio on return.
    val animatedRatio by animateFloatAsState(
        targetValue = (state.ratio ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(320),
        label = "playProgressRatio"
    )

    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier
                .height(52.dp)
                .width(buttonWidth)
                .graphicsLayer {
                    val p = focusProgress.value
                    val s = lerp(1f, 1.08f, p)
                    scaleX = s
                    scaleY = s
                    // Shadow follows the rounded button shape instead of a rectangle.
                    shadowElevation = lerp(0f, 24f, p)
                    shape = HeroButtonShape
                    clip = false
                }
                .focusRequester(focusRequester),
            shape = HeroButtonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = background,
                contentColor = contentColor
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp
            )
        ) {

            Icon(
                Icons.Default.PlayArrow,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )

            Spacer(Modifier.width(10.dp))

            Text(
                text = if (isResume) "Resume" else "Play",
                color = contentColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = NetflixSansFontFamily
            )

            // Only for series resume: episode label, e.g. "S1 E3"
            if (state.episodeLabel != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = state.episodeLabel,
                    color = contentColor.copy(alpha = 0.75f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NetflixSansFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Progress bar & Left Time text below Resume button (real progress only)
        if (state.ratio != null && state.ratio > 0f) {
            Column(
                modifier = Modifier
                    .width(buttonWidth)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Netflix Red progress bar track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedRatio.coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFE50914))
                    )
                }

                if (state.remainingText.isNotBlank()) {
                    Text(
                        text = state.remainingText,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun AddButton(
    onClick: () -> Unit,
    isInWatchlist: Boolean,
    focusRequester: FocusRequester = remember { FocusRequester() }
) {

    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    // One progress value drives scale + shadow in the draw phase (no recomposition per frame).
    val focusProgress = animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(FocusAnimMs),
        label = "addFocus"
    )

    val background by animateColorAsState(
        targetValue = if (focused) Color.White else Color.White.copy(alpha = 0.16f),
        animationSpec = tween(FocusAnimMs),
        label = "addBackground"
    )

    val contentColor by animateColorAsState(
        targetValue = if (focused) Color.Black else Color.White,
        animationSpec = tween(FocusAnimMs),
        label = "addContent"
    )

    OutlinedButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(52.dp)
            .graphicsLayer {
                val p = focusProgress.value
                val s = lerp(1f, 1.08f, p)
                scaleX = s
                scaleY = s
                // Shadow follows the rounded button shape instead of a rectangle.
                shadowElevation = lerp(0f, 24f, p)
                shape = CircleShape
                clip = false
            }
            .focusRequester(focusRequester),
        shape = CircleShape,
        border = BorderStroke(
            1.5.dp,
            Color.White.copy(alpha = 0.35f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = background,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(0.dp)
    ) {

        Icon(
            imageVector =
                if (isInWatchlist)
                    Icons.Default.Check
                else
                    Icons.Default.Add,
            contentDescription = if (isInWatchlist) "In My List" else "Add to My List",
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
    }
}

// ===========================================================
// Watchlist toast (top of screen)
// ===========================================================

private class WatchlistToastData(val added: Boolean)

private const val ToastDurationMs = 2500L

@Composable
private fun WatchlistToast(
    toast: WatchlistToastData?,
    modifier: Modifier = Modifier
) {
    // "toast" stays set after hiding, so the content survives the exit animation.
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(toast) {
        if (toast != null) {
            visible = true
            delay(ToastDurationMs)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(tween(320, easing = EmphasizedDecelerate)) { -it } +
                fadeIn(tween(220)),
        exit = slideOutVertically(tween(260)) { -it } + fadeOut(tween(200))
    ) {
        if (toast == null) return@AnimatedVisibility

        val shape = RoundedCornerShape(10.dp)

        Row(
            modifier = Modifier
                // Room for the shadow, so the enter/exit animation does not clip it.
                .padding(24.dp)
                .shadow(12.dp, shape)
                .background(Color(0xFF232323), shape)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (toast.added) Icons.Default.Check else Icons.Default.Close,
                contentDescription = null,
                tint = if (toast.added) AccentGreen else Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (toast.added) "Added to My Watchlist" else "Removed from My Watchlist",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

// ===========================================================
// Tabs Section: Episodes (series only) / More Like This / More About
// ===========================================================

private enum class DetailsTab(val label: String) {
    EPISODES("Episodes"),
    MORE_LIKE_THIS("More Like This"),
    MORE_ABOUT("More Details")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailsTabsSection(
    data: TitleDetailsResponse,
    episodesState: EpisodesUiState,
    onSeasonSelected: (String) -> Unit,
    onLoadMoreEpisodes: () -> Unit,
    defaultBringIntoViewSpec: BringIntoViewSpec,
    minHeight: androidx.compose.ui.unit.Dp = 0.dp,
    onEpisodeClick: (Int, Episode) -> Unit = { _, _ -> },
    pendingEpisodeRestoreIndex: Int = -1,
    onEpisodeRestored: (Boolean) -> Unit = {},
    onRestoreTarget: (FocusRequester) -> Unit = {},
    onSuggestionClick: (String) -> Unit = {},
    onTabsFocused: () -> Unit = {},
    onEpisodesFocusChanged: (Boolean) -> Unit = {},
    onMoreAboutFocusChanged: (Boolean) -> Unit = {}
) {
    val isSeries = data.type == "t"

    val tabs = remember(isSeries) {
        if (isSeries) {
            listOf(DetailsTab.EPISODES, DetailsTab.MORE_LIKE_THIS, DetailsTab.MORE_ABOUT)
        } else {
            listOf(DetailsTab.MORE_LIKE_THIS, DetailsTab.MORE_ABOUT)
        }
    }

    val tabFocusRequesters = remember(tabs) { tabs.map { FocusRequester() } }
    var selectedTab by rememberSaveable(isSeries) { mutableStateOf(tabs.first()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .background(Color.Black)
            .padding(start = 48.dp, end = 48.dp, top = 32.dp, bottom = 16.dp)
            .focusGroup()
            .onFocusChanged { state ->
                if (state.hasFocus) onTabsFocused()
            }
    ) {

        // ---- Tab Row ----
        Row(
            modifier = Modifier
                .focusGroup()
                .focusRestorer(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                DetailsTabButton(
                    text = tab.label,
                    selected = selectedTab == tab,
                    focusRequester = tabFocusRequesters.getOrElse(index) { remember { FocusRequester() } },
                    onFocused = {
                        selectedTab = tab
                        onTabsFocused()
                    },
                    onClick = {
                        selectedTab = tab
                        onTabsFocused()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        val moreAboutTabIndex = tabs.indexOf(DetailsTab.MORE_ABOUT).coerceAtLeast(0)
        val moreAboutTabRequester = tabFocusRequesters.getOrElse(moreAboutTabIndex) { remember { FocusRequester() } }

        // ---- Tab Content ----
        key(selectedTab) {
            StaggeredReveal(delayMillis = 0) {
                when (selectedTab) {
                    DetailsTab.EPISODES -> EpisodesTabContent(
                        data = data,
                        episodesState = episodesState,
                        tabFocusRequester = tabFocusRequesters.firstOrNull() ?: remember { FocusRequester() },
                        onSeasonSelected = onSeasonSelected,
                        onLoadMore = onLoadMoreEpisodes,
                        defaultBringIntoViewSpec = defaultBringIntoViewSpec,
                        onEpisodeClick = onEpisodeClick,
                        pendingEpisodeRestoreIndex = pendingEpisodeRestoreIndex,
                        onEpisodeRestored = onEpisodeRestored,
                        onRestoreTarget = onRestoreTarget,
                        onEpisodesFocusChanged = onEpisodesFocusChanged
                    )
                    DetailsTab.MORE_LIKE_THIS -> MoreLikeThisTabContent(
                        data = data,
                        defaultBringIntoViewSpec = defaultBringIntoViewSpec,
                        onCardClick = onSuggestionClick
                    )
                    DetailsTab.MORE_ABOUT -> MoreAboutTabContent(
                        data = data,
                        tabFocusRequester = moreAboutTabRequester,
                        onFocusChanged = onMoreAboutFocusChanged
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsTabButton(
    text: String,
    selected: Boolean,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onClick: () -> Unit,
    onFocused: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val backgroundColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.Transparent,
        animationSpec = tween(FocusAnimMs),
        label = "tabBackground"
    )

    val textColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.Black
            selected -> Color.White
            else -> Color.White.copy(alpha = 0.6f)
        },
        animationSpec = tween(FocusAnimMs),
        label = "tabText"
    )

    // Red underline marks the selected tab (hidden while the tab itself has focus).
    val underline = animateFloatAsState(
        targetValue = if (selected && !isFocused) 1f else 0f,
        animationSpec = tween(200),
        label = "tabUnderline"
    )

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = tween(180),
        label = "tabScale"
    )

    Box(
        modifier = Modifier
            .focusRequester(focusRequester)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged {
                if (it.isFocused) {
                    onFocused()
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .drawBehind {
                val p = underline.value
                if (p > 0.01f) {
                    val h = 3.dp.toPx()
                    val w = (size.width - 32.dp.toPx()) * p
                    drawRoundRect(
                        color = Color(0xFFE50914),
                        topLeft = Offset((size.width - w) / 2f, size.height - h),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(h / 2f)
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 18.sp,
            fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// Same dash-placeholder convention used by TitleDetailsResponse.posterUrl —
// ep_poster arrives as a template like ".../poster/h/------.jpg" and the
// run of dashes gets swapped for the episode id.
private val EPISODE_POSTER_PLACEHOLDER = Regex("-{4,}")

private fun episodePosterUrl(template: String?, episodeId: String): String? =
    template?.let { it.replace(EPISODE_POSTER_PLACEHOLDER, episodeId) }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EpisodesTabContent(
    data: TitleDetailsResponse,
    episodesState: EpisodesUiState,
    tabFocusRequester: FocusRequester,
    onSeasonSelected: (String) -> Unit,
    onLoadMore: () -> Unit,
    defaultBringIntoViewSpec: BringIntoViewSpec,
    onEpisodeClick: (Int, Episode) -> Unit = { _, _ -> },
    pendingEpisodeRestoreIndex: Int = -1,
    onEpisodeRestored: (Boolean) -> Unit = {},
    onRestoreTarget: (FocusRequester) -> Unit = {},
    onEpisodesFocusChanged: (Boolean) -> Unit = {}
) {
    val seasons = data.season.orEmpty()

    if (seasons.isEmpty() && episodesState.episodes.isEmpty() && !episodesState.isLoadingSeason) {
        Text(
            text = "No episodes available.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 24.dp)
        )
        return
    }

    val episodeFocusRequesters = remember(episodesState.episodes) {
        episodesState.episodes.map { FocusRequester() }
    }
    val loadMoreFocusRequester = remember { FocusRequester() }
    val seasonFocusRequesters = remember(seasons) { seasons.map { FocusRequester() } }

    val selectedSeasonIndex = remember(seasons, episodesState.seasonId) {
        val idx = seasons.indexOfFirst { it.id == episodesState.seasonId }
        if (idx >= 0) idx else 0
    }
    var lastFocusedSeasonIndex by remember(seasons) { mutableIntStateOf(selectedSeasonIndex) }
    var lastFocusedEpisodeIndex by remember(episodesState.seasonId) { mutableIntStateOf(0) }
    var shouldFocusFirstEpisodeOnLoad by remember { mutableStateOf(false) }
    var targetFocusEpisodeIndex by remember { mutableStateOf<Int?>(null) }
    // Keeps LoadMoreRow mounted until focus has been handed off to the target/last episode
    // card; otherwise removing the focused LoadMoreRow causes DetailsContent's focusRestorer
    // to jump focus up to the hero Play button (scrolling up and then back down).
    var keepLoadMoreWhileFocusing by remember(episodesState.seasonId) { mutableStateOf(false) }

    val currentSeasonFocusRequester = remember(seasonFocusRequesters, lastFocusedSeasonIndex, selectedSeasonIndex) {
        seasonFocusRequesters.getOrNull(lastFocusedSeasonIndex)
            ?: seasonFocusRequesters.getOrNull(selectedSeasonIndex)
            ?: seasonFocusRequesters.firstOrNull()
            ?: FocusRequester.Default
    }

    val currentEpisodeFocusRequester = remember(episodeFocusRequesters, lastFocusedEpisodeIndex) {
        val targetIndex = lastFocusedEpisodeIndex.coerceIn(0, (episodeFocusRequesters.size - 1).coerceAtLeast(0))
        episodeFocusRequesters.getOrNull(targetIndex)
            ?: episodeFocusRequesters.firstOrNull()
            ?: FocusRequester.Default
    }

    // Restore focus to the episode the user came back from (player -> details).
    // The restore is "sticky" for ~2.5s: the player screen / window can clear focus AFTER our
    // first successful request (while it is being disposed), so we keep re-requesting until
    // the window ends or the user moves focus somewhere else themselves.
    var restoreConfirmed by remember { mutableStateOf(false) }
    LaunchedEffect(pendingEpisodeRestoreIndex, episodesState.episodes, episodesState.isLoadingSeason) {
        if (pendingEpisodeRestoreIndex < 0) return@LaunchedEffect
        if (episodesState.isLoadingSeason || episodesState.episodes.isEmpty()) return@LaunchedEffect
        val index = pendingEpisodeRestoreIndex.coerceIn(0, episodesState.episodes.lastIndex)
        val req = episodeFocusRequesters.getOrNull(index) ?: return@LaunchedEffect
        lastFocusedEpisodeIndex = index
        onRestoreTarget(req)
        repeat(25) {
            withFrameNanos { }
            requestFocusSafely(req)   // no-op if already focused
            delay(100)
        }
        onEpisodeRestored(restoreConfirmed)
    }

    LaunchedEffect(
        episodesState.episodes,
        episodesState.isLoadingSeason,
        episodesState.isLoadingMore,
        episodesState.hasMore,
        targetFocusEpisodeIndex
    ) {
        if (shouldFocusFirstEpisodeOnLoad && !episodesState.isLoadingSeason && episodesState.episodes.isNotEmpty()) {
            shouldFocusFirstEpisodeOnLoad = false
            episodeFocusRequesters.firstOrNull()?.let { req ->
                if (!TvFocusManager.requestFocus(req)) {
                    delay(50)
                    TvFocusManager.requestFocus(req)
                }
            }
        }
        val targetIndex = targetFocusEpisodeIndex
        if (targetIndex != null && !episodesState.isLoadingMore) {
            val resolvedIndex = if (targetIndex in episodeFocusRequesters.indices) {
                targetIndex
            } else {
                episodeFocusRequesters.lastIndex
            }
            val targetReq = episodeFocusRequesters.getOrNull(resolvedIndex)
            if (targetReq != null) {
                lastFocusedEpisodeIndex = resolvedIndex
                // Move focus directly to the last/new episode while LoadMoreRow is still mounted
                // so focus never escapes to the hero Play button when LoadMoreRow is removed.
                if (!requestFocusSafely(targetReq)) {
                    for (attempt in 0 until 5) {
                        withFrameNanos { }
                        if (requestFocusSafely(targetReq)) break
                        delay(30L * (attempt + 1))
                    }
                }
                // Let the focus change settle for one frame before unmounting LoadMoreRow.
                withFrameNanos { }
            }
            keepLoadMoreWhileFocusing = false
            targetFocusEpisodeIndex = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        if (seasons.isNotEmpty()) {
            SeasonSelectorRow(
                seasons = seasons,
                selectedSeasonId = episodesState.seasonId,
                seasonFocusRequesters = seasonFocusRequesters,
                tabFocusRequester = tabFocusRequester,
                targetEpisodeFocusRequester = currentEpisodeFocusRequester,
                onSeasonFocused = { index ->
                    lastFocusedSeasonIndex = index
                },
                onSeasonSelected = { season ->
                    shouldFocusFirstEpisodeOnLoad = true
                    targetFocusEpisodeIndex = null
                    lastFocusedEpisodeIndex = 0
                    onSeasonSelected(season.id)
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        episodesState.error?.let {
            Text(
                text = it,
                color = Color(0xFFFF6B6B),
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        when {
            episodesState.isLoadingSeason -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
            episodesState.episodes.isEmpty() -> {
                Text(
                    text = "No episodes available for this season.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onEpisodesFocusChanged(it.hasFocus) },
//                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    episodesState.episodes.forEachIndexed { index, episode ->
                        val isFirst = index == 0
                        val isLast = index == episodesState.episodes.lastIndex
                        EpisodeRow(
                            episode = episode,
                            posterTemplate = data.ep_poster,
                            imgReferer = data.img_referer,
                            episodeIndex = index + 1,
                            focusRequester = episodeFocusRequesters.getOrElse(index) { remember { FocusRequester() } },
                            isFirstEpisode = isFirst,
                            isLastEpisode = isLast,
                            upFocusRequester = if (seasons.isNotEmpty()) currentSeasonFocusRequester else tabFocusRequester,
                            downFocusRequester = if (episodesState.hasMore) loadMoreFocusRequester else FocusRequester.Cancel,
                            onFocused = {
                                lastFocusedEpisodeIndex = index
                                if (pendingEpisodeRestoreIndex >= 0) {
                                    if (index == pendingEpisodeRestoreIndex.coerceIn(0, episodesState.episodes.lastIndex)) {
                                        restoreConfirmed = true
                                    } else {
                                        // user navigated elsewhere on their own -> stop forcing focus
                                        onEpisodeRestored(true)
                                    }
                                }
                            },
                            onClick = { onEpisodeClick(index, episode) }
                        )
                    }

                    if (episodesState.hasMore || keepLoadMoreWhileFocusing) {
                        LoadMoreRow(
                            isLoading = episodesState.isLoadingMore,
                            focusRequester = loadMoreFocusRequester,
                            upFocusRequester = episodeFocusRequesters.lastOrNull() ?: FocusRequester.Default,
                            downFocusRequester = FocusRequester.Cancel,
                            onClick = {
                                targetFocusEpisodeIndex = episodesState.episodes.size
                                keepLoadMoreWhileFocusing = true
                                onLoadMore()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadMoreRow(
    isLoading: Boolean,
    focusRequester: FocusRequester = remember { FocusRequester() },
    upFocusRequester: FocusRequester = FocusRequester.Default,
    downFocusRequester: FocusRequester = FocusRequester.Cancel,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) bringIntoViewRequester.bringIntoView()
    }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.02f else 1f,
        animationSpec = tween(180),
        label = "loadMoreScale"
    )

    val backgroundColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(FocusAnimMs),
        label = "loadMoreBackground"
    )
    val textColor by animateColorAsState(
        targetValue = if (isFocused) Color.Black else Color.White.copy(alpha = 0.85f),
        animationSpec = tween(FocusAnimMs),
        label = "loadMoreText"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) Color.White.copy(alpha = 0.8f) else Color.White.copy(alpha = 0f),
        animationSpec = tween(FocusAnimMs),
        label = "loadMoreBorder"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.8f)
            .padding(top = 8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusProperties {
                up = upFocusRequester
                down = downFocusRequester
            }
            .focusRequester(focusRequester)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (!isLoading) {
                        onClick()
                    }
                }
            )
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .border(2.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = textColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = "Load More Episodes",
                color = textColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SeasonSelectorRow(
    seasons: List<Season>,
    selectedSeasonId: String?,
    seasonFocusRequesters: List<FocusRequester>,
    tabFocusRequester: FocusRequester = FocusRequester.Default,
    targetEpisodeFocusRequester: FocusRequester = FocusRequester.Default,
    onSeasonFocused: (Int) -> Unit = {},
    onSeasonSelected: (Season) -> Unit
) {
    val scrollState = rememberScrollState()

    CompositionLocalProvider(LocalBringIntoViewSpec provides CenterBringIntoViewSpec) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            seasons.forEachIndexed { index, season ->
                SeasonChip(
                    text = season.s.takeIf { !it.isNullOrBlank() } ?: "Season ${index + 1}",
                    selected = season.id == selectedSeasonId,
                    focusRequester = seasonFocusRequesters.getOrElse(index) { remember { FocusRequester() } },
                    tabFocusRequester = tabFocusRequester,
                    targetEpisodeFocusRequester = targetEpisodeFocusRequester,
                    onFocused = { onSeasonFocused(index) },
                    onClick = { onSeasonSelected(season) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SeasonChip(
    text: String,
    selected: Boolean,
    focusRequester: FocusRequester = remember { FocusRequester() },
    tabFocusRequester: FocusRequester = FocusRequester.Default,
    targetEpisodeFocusRequester: FocusRequester = FocusRequester.Default,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) bringIntoViewRequester.bringIntoView()
    }

    val backgroundColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            selected -> Color.White.copy(alpha = 0.22f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(FocusAnimMs),
        label = "seasonBackground"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.Black
            selected -> Color.White
            else -> Color.White.copy(alpha = 0.75f)
        },
        animationSpec = tween(FocusAnimMs),
        label = "seasonText"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White.copy(alpha = 0.8f)
            selected -> Color.White.copy(alpha = 0.6f)
            else -> Color.White.copy(alpha = 0.2f)
        },
        animationSpec = tween(FocusAnimMs),
        label = "seasonBorder"
    )

    Box(
        modifier = Modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusProperties {
                up = tabFocusRequester
                down = targetEpisodeFocusRequester
            }
            .focusRequester(focusRequester)
            .onFocusChanged {
                if (it.isFocused) {
                    onFocused()
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .clip(RoundedCornerShape(24.dp))
            .background(backgroundColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    posterTemplate: String?,
    imgReferer: String? = null,
    episodeIndex: Int,
    focusRequester: FocusRequester = remember { FocusRequester() },
    isFirstEpisode: Boolean = false,
    isLastEpisode: Boolean = false,
    upFocusRequester: FocusRequester = FocusRequester.Default,
    downFocusRequester: FocusRequester = FocusRequester.Default,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) bringIntoViewRequester.bringIntoView()
    }

    // State handle (not `by`): read only in graphicsLayer/drawBehind, so the row never recomposes per frame.
    val focusProgress = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(FocusAnimMs),
        label = "episodeFocus"
    )

    val context = LocalContext.current
    val posterUrl = remember(episode.id, posterTemplate) {
        episodePosterUrl(posterTemplate, episode.id)
    }

    val storedRatio = remember(episode.id) {
        PlaybackProgressStore.getProgressRatio(context, episode.id)
    }
    val fallbackRatio = episode.complate?.toFloatOrNull()?.div(100f)?.coerceIn(0f, 1f) ?: 0f
    val progress = storedRatio ?: (if (fallbackRatio > 0f) fallbackRatio else null)

    val epNumText = episode.ep?.takeIf { it.isNotBlank() } ?: episodeIndex.toString()
    val durationText = episode.info?.firstOrNull { it.contains("m") || it.contains("h") || it.contains("min") }
        ?: episode.info?.firstOrNull()

    Row(
        modifier = Modifier
            .fillMaxWidth(0.8f)
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusProperties {
                if (isFirstEpisode) {
                    up = upFocusRequester
                }
                if (isLastEpisode) {
                    down = downFocusRequester
                }
            }
            .focusRequester(focusRequester)
            .onFocusChanged {
                if (it.isFocused) {
                    onFocused()
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .graphicsLayer {
                val s = lerp(1f, 1.02f, focusProgress.value)
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(10.dp))
            .drawBehind {
                val p = focusProgress.value
                drawRect(EpisodeFocusedColor.copy(alpha = p))
                drawFocusRing(p, 10.dp, 2.dp, Color.White.copy(alpha = 0.22f))
                // Hairline divider between episodes (fades out while the row is focused).
                val inset = 20.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.08f * (1f - p)),
                    start = Offset(inset, size.height - 0.5f),
                    end = Offset(size.width - inset, size.height - 0.5f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(12.dp))
        // Episode Number (large, left-aligned)
        Text(
            text = epNumText,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.75f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(36.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Thumbnail with watched progress bar
        Box(
            modifier = Modifier
                .size(width = 180.dp, height = 100.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            AsyncImage(
                model = remember(posterUrl, imgReferer) {
                    ImageRequest.Builder(context)
                        .data(posterUrl)
                        .apply {
                            if (!imgReferer.isNullOrBlank()) {
                                setHeader("Referer", imgReferer)
                            }
                            setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                        }
                        .crossfade(true)
                        .build()
                },
                contentDescription = episode.t,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            if (progress != null && progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = progress.coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .background(Color(0xFFE50914))
                    )
                }
            }

            // Play affordance on focus (alpha/scale read in the draw phase only).
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .graphicsLayer {
                        val p = focusProgress.value
                        alpha = p
                        val sc = lerp(0.8f, 1f, p)
                        scaleX = sc
                        scaleY = sc
                    }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(20.dp))

        // Episode Title, Info, and Description
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = episode.t.orEmpty(),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            val infoList = remember(episode.info) {
                episode.info.orEmpty().filter { !it.isNullOrBlank() }
            }
            if (infoList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    infoList.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            Box(
                                modifier = Modifier
                                    .size(3.dp)
                                    .background(Color.White.copy(alpha = 0.45f), shape = CircleShape)
                            )
                        }
                        Text(
                            text = item,
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            episode.ep_desc?.takeIf { it.isNotBlank() }?.let { desc ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = desc,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val POSTER_PLACEHOLDER = Regex("-{3,}")

private fun resolveCardImageUrl(template: String?, id: String): String =
    template?.replace(POSTER_PLACEHOLDER, id).orEmpty()

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MoreLikeThisTabContent(
    data: TitleDetailsResponse,
    defaultBringIntoViewSpec: BringIntoViewSpec,
    onCardClick: (String) -> Unit = {}
) {
    val suggestions = data.suggest.orEmpty()

    if (suggestions.isEmpty()) {
        Text(
            text = "No suggestions available.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 24.dp)
        )
        return
    }

    // Check 'v' (vertical / portrait) vs 'h' (horizontal / landscape) matching HomeMediaRows
    val isPortrait = data.row.equals("v", ignoreCase = true)

    // Prefer morelike_poster, fallback to main_poster (vertical) or ep_poster (horizontal)
    val imageTemplate = when {
        !data.morelike_poster.isNullOrBlank() -> data.morelike_poster
        isPortrait -> data.main_poster.orEmpty()
        else -> data.ep_poster ?: data.main_poster.orEmpty()
    }

    val cardFocusRequesters = remember(suggestions) { suggestions.map { FocusRequester() } }
    val rowState = rememberLazyListState()

    // Save the clicked card index across navigation to another title's DetailsScreen,
    // matching EpisodesTabContent's rememberSaveable focus-restore pattern.
    var pendingSuggestionRestoreIndex by rememberSaveable(data.main_id) { mutableIntStateOf(-1) }
    LaunchedEffect(pendingSuggestionRestoreIndex, suggestions) {
        if (pendingSuggestionRestoreIndex < 0 || suggestions.isEmpty()) return@LaunchedEffect
        val index = pendingSuggestionRestoreIndex.coerceIn(0, suggestions.lastIndex)
        val req = cardFocusRequesters.getOrNull(index) ?: return@LaunchedEffect
        withFrameNanos { }
        if (rowState.layoutInfo.totalItemsCount > 0 &&
            rowState.layoutInfo.visibleItemsInfo.none { it.index == index }
        ) {
            rowState.scrollToItem(index)
        }
        repeat(25) {
            withFrameNanos { }
            requestFocusSafely(req)   // no-op if already focused
            delay(100)
        }
        pendingSuggestionRestoreIndex = -1
    }
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val fallbackAvailableWidth = screenWidth - 96.dp

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val availableWidth = if (maxWidth > 0.dp && maxWidth != Dp.Infinity) {
            maxWidth
        } else {
            fallbackAvailableWidth
        }
        val cardWidth = remember(availableWidth, isPortrait) { calculateCardWidth(availableWidth, isPortrait) }
        val aspectRatioValue = if (isPortrait) PortraitAspectRatio else LandscapeAspectRatio
        val widthPx = remember(cardWidth, density) { with(density) { cardWidth.toPx() }.toInt() }
        val heightPx = remember(widthPx, aspectRatioValue) { (widthPx / aspectRatioValue).toInt() }

        CompositionLocalProvider(LocalBringIntoViewSpec provides CenterBringIntoViewSpec) {
            LazyRow(
                state = rowState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .focusGroup()
                    .focusRestorer(),
                horizontalArrangement = Arrangement.spacedBy(CardSpacing),
                contentPadding = PaddingValues(start = RowStartPadding, end = RowEndPadding),
            ) {
                itemsIndexed(
                    items = suggestions,
                    key = { index, item -> "${item.id}_$index" }
                ) { index, item ->
                    MoreLikeThisCard(
                        id = item.id,
                        imageTemplate = imageTemplate,
                        imgReferer = data.img_referer,
                        cardWidth = cardWidth,
                        aspectRatio = aspectRatioValue,
                        widthPx = widthPx,
                        heightPx = heightPx,
                        focusRequester = cardFocusRequesters.getOrElse(index) { remember { FocusRequester() } },
                        onFocused = {
                            if (pendingSuggestionRestoreIndex >= 0 &&
                                index != pendingSuggestionRestoreIndex.coerceIn(0, suggestions.lastIndex)
                            ) {
                                // user navigated elsewhere on their own -> stop forcing focus
                                pendingSuggestionRestoreIndex = -1
                            }
                        },
                        onClick = {
                            pendingSuggestionRestoreIndex = index
                            onCardClick(item.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreLikeThisCard(
    id: String,
    imageTemplate: String,
    imgReferer: String? = null,
    cardWidth: Dp,
    aspectRatio: Float,
    widthPx: Int = 0,
    heightPx: Int = 0,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocused: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    val posterUrl = remember(id, imageTemplate) {
        resolveCardImageUrl(imageTemplate, id)
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .aspectRatio(aspectRatio)
            // Focused card is drawn above its neighbours so the scaled edge + ring are never covered.
            .zIndex(if (isFocused) 1f else 0f)
            .bringIntoViewRequester(bringIntoViewRequester)
    ) {
        // Same Card styling as HomeMediaCard.
        androidx.tv.material3.Card(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .onFocusChanged {
                    if (it.isFocused) {
                        onFocused()
                    }
                },
            shape = androidx.tv.material3.CardDefaults.shape(shape = RowCardShape),
            colors = androidx.tv.material3.CardDefaults.colors(
                containerColor = CardContainerColor,
                focusedContainerColor = CardFocusedContainerColor
            ),
            scale = androidx.tv.material3.CardDefaults.scale(focusedScale = CardFocusedScale),
            border = androidx.tv.material3.CardDefaults.border(
                focusedBorder = androidx.tv.material3.Border(
                    border = BorderStroke(width = CardBorderWidth, color = CardBorderColor),
                    shape = RowCardShape
                )
            ),
            interactionSource = interactionSource,
        ) {
            AsyncImage(
                model = remember(posterUrl, widthPx, heightPx, imgReferer) {
                    ImageRequest.Builder(context)
                        .data(posterUrl)
                        .apply {
                            if (widthPx > 0 && heightPx > 0) {
                                size(coil.size.Size(widthPx, heightPx))
                                precision(coil.size.Precision.INEXACT)
                                allowRgb565(true)
                            }
                            if (!imgReferer.isNullOrBlank()) {
                                setHeader("Referer", imgReferer)
                            }
                            setHeader("X-Requested-With", Constants.X_REQUESTED_WITH)
                        }
                        .crossfade(PosterFadeMs)
                        .build()
                },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun MoreAboutTabContent(
    data: TitleDetailsResponse,
    tabFocusRequester: FocusRequester = FocusRequester.Default,
    onFocusChanged: (Boolean) -> Unit = {}
) {
    val details = data.moredetails.orEmpty()

    if (details.isEmpty()) {
        Text(
            text = "No additional details available.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 16.sp,
            modifier = Modifier.padding(vertical = 24.dp)
        )
        return
    }

    val itemFocusRequesters = remember(details) { details.map { FocusRequester() } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .onFocusChanged { onFocusChanged(it.hasFocus) },
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        details.forEachIndexed { index, detail ->
            val isFirst = index == 0
            val isLast = index == details.lastIndex
            val focusRequester = itemFocusRequesters.getOrElse(index) { remember { FocusRequester() } }

            DetailItemBlock(
                label = detail.k,
                value = detail.v,
                focusRequester = focusRequester,
                isFirst = isFirst,
                isLast = isLast,
                tabFocusRequester = tabFocusRequester
            )
        }
    }
}

@Composable
private fun DetailItemBlock(
    label: String,
    value: String,
    focusRequester: FocusRequester,
    isFirst: Boolean,
    isLast: Boolean,
    tabFocusRequester: FocusRequester
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) bringIntoViewRequester.bringIntoView()
    }

    val focusProgress = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(FocusAnimMs),
        label = "detailFocus"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusProperties {
                if (isFirst) {
                    up = tabFocusRequester
                }
                if (isLast) {
                    down = FocusRequester.Cancel
                }
            }
            .focusRequester(focusRequester)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            )
            .clip(RoundedCornerShape(10.dp))
            .drawBehind {
                val p = focusProgress.value
                drawRect(Color.White.copy(alpha = 0.08f * p))
                drawFocusRing(p, 10.dp, 2.dp, Color.White.copy(alpha = 0.5f))
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = if (isFocused) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.5f),
            fontSize = 13.sp,
            letterSpacing = 1.4.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.95f),
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 28.sp
        )
    }
}