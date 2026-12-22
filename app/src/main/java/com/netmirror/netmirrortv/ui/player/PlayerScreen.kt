package com.netmirror.netmirrortv.ui.player

import android.app.Activity
import android.content.Context
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.util.TypedValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.Format
import android.util.Log
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.graphicsLayer
import java.io.File
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ForwardingRenderer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.text.TextRenderer
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.netmirror.netmirrortv.model.ServerItem
import com.netmirror.netmirrortv.ui.components.AppToast
import com.netmirror.netmirrortv.ui.theme.NetflixSansFontFamily
import com.netmirror.netmirrortv.util.TokenStore
import com.netmirror.netmirrortv.utils.Constants
import com.netmirror.netmirrortv.utils.PlaybackProgressStore
import com.netmirror.netmirrortv.utils.PlayerPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.graphics.RenderEffect
import android.graphics.Shader
import androidx.compose.ui.zIndex
import java.util.Locale
import androidx.compose.animation.*
import androidx.compose.animation.core.*


@OptIn(UnstableApi::class)
private object PlayerCacheManager {
    private const val MAX_CACHE_SIZE: Long = 512 * 1024 * 1024 // 512MB LRU disk cache
    @Volatile
    private var simpleCache: SimpleCache? = null

    fun getCache(context: Context): SimpleCache {
        val appContext = context.applicationContext
        return simpleCache ?: synchronized(this) {
            simpleCache ?: run {
                val cacheDir = File(appContext.cacheDir, "media3_hls_cache")
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_SIZE)
                val databaseProvider = StandaloneDatabaseProvider(appContext)
                SimpleCache(cacheDir, evictor, databaseProvider).also {
                    simpleCache = it
                }
            }
        }
    }
}

/**
 * Subtitle timing shift karne wala renderer.
 * delayMs > 0 -> subtitle utni der LATE dikhega (subtitle audio se pehle aa raha tha)
 * delayMs < 0 -> subtitle utni der PEHLE dikhega (subtitle audio ke baad aa raha tha)
 * Render thread par sirf ek Long subtraction hota hai, koi allocation/seek/rebuffer nahi.
 */
@OptIn(UnstableApi::class)
private class SubtitleOffsetRenderer(renderer: Renderer) : ForwardingRenderer(renderer) {

    @Volatile
    private var delayUs: Long = 0L

    var delayMs: Long = 0L
        set(value) {
            field = value
            delayUs = value * 1_000L
        }

    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        super.render(positionUs - delayUs, elapsedRealtimeUs)
    }

    override fun getDurationToProgressUs(positionUs: Long, elapsedRealtimeUs: Long): Long {
        return super.getDurationToProgressUs(positionUs - delayUs, elapsedRealtimeUs)
    }
}

/**
 * Current subtitle delay aur active renderer ka reference rakhta hai.
 * Server change par naya player/renderer banta hai, to delay wahi se carry ho jata hai.
 */
@OptIn(UnstableApi::class)
private class SubtitleTimingHolder {
    @Volatile
    var delayMs: Long = 0L
        private set

    @Volatile
    var renderer: SubtitleOffsetRenderer? = null

    fun setDelayMs(value: Long) {
        delayMs = value
        renderer?.delayMs = value
    }
}

@OptIn(UnstableApi::class)
private class SubtitleOffsetRenderersFactory(
    context: Context,
    private val subtitleTimingHolder: SubtitleTimingHolder
) : DefaultRenderersFactory(context) {

    override fun buildTextRenderers(
        context: Context,
        output: TextOutput,
        outputLooper: Looper,
        extensionRendererMode: Int,
        out: ArrayList<Renderer>
    ) {
        val renderer = SubtitleOffsetRenderer(TextRenderer(output, outputLooper)).apply {
            delayMs = subtitleTimingHolder.delayMs
        }
        subtitleTimingHolder.renderer = renderer
        out.add(renderer)
    }
}

@OptIn(ExperimentalFoundationApi::class)
private object CenterBringIntoViewSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val itemCenter = offset + size / 2f
        val containerCenter = containerSize / 2f
        return itemCenter - containerCenter
    }
}

enum class MenuTab {
    AUDIO, SUBTITLE, RESOLUTION,SERVER, SPEED, SUBTITLE_SETTINGS
}

enum class PlayerFocusArea {
    PLAY_PAUSE, MENU_TABS, MENU_CONTENT
}

data class TrackOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val onSelect: () -> Unit
)

val AccentGreen = Color(0xFF46D369)

@Composable
fun PlayerScreen(
    id: String,
    mainId: String = "",
    type: String = "",
    viewModel: PlayerViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val onBackPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    var errorToast by remember { mutableStateOf<Pair<String, String>?>(null) }
    var exoPlayerError by remember { mutableStateOf<String?>(null) }
    var showExoRetry by remember { mutableStateOf(false) }
    val exoRetryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(id) {
        viewModel.loadStream(id, server = "S1")
    }

    LaunchedEffect(showExoRetry) {
        if (showExoRetry) {
            delay(100)
            runCatching { exoRetryFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(exoPlayerError) {
        if (exoPlayerError != null) {
            delay(5_000L)
//            errorToast = null
            showExoRetry = true
        }
    }

    LaunchedEffect(uiState) {
        when (val s = uiState) {
            is PlayerUiState.Loading -> {
                showExoRetry = false
                exoPlayerError = null
            }
            is PlayerUiState.Error -> {
                errorToast = "API Error" to "Player Page Error : ${s.message}"
            }
            is PlayerUiState.Success -> {
                if (s.response.playUrl.isNullOrBlank()) {
                    val msg = s.response.error?.takeIf { it.isNotBlank() } ?: "No stream available."
                    errorToast = "API Error" to msg
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (val s = uiState) {
            is PlayerUiState.Loading -> {
                NetflixLoader(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is PlayerUiState.Error -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Player Page Error : ${s.message}",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            errorToast = null
                            viewModel.loadStream(id, force = true)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }
            is PlayerUiState.Success -> {
                val streamUrl = s.response.playUrl.orEmpty()
                val title = s.response.displayTitle.orEmpty()
                val mainTitle = s.response.title?.takeIf { it.isNotBlank() } ?: s.response.titleName.orEmpty()
                val rawEp = s.response.ep.orEmpty()
                val rawEpTitle = s.response.epTitle.orEmpty()
                val referer = s.response.dynamicReferer ?: ""

                if (streamUrl.isNotBlank()) {
                    PlayerContent(
                        streamUrl = streamUrl,
                        title = title,
                        mainTitle = mainTitle,
                        ep = rawEp,
                        epTitle = rawEpTitle,
                        referer = referer,
                        id = id,
                        mainId = mainId,
                        type = type,
                        activeServerCode = s.server,
                        serverList = s.servers,
                        onServerSelected = { serverItem ->
                            errorToast = null
                            exoPlayerError = null
                            showExoRetry = false
                            viewModel.loadStream(id = id, server = serverItem.headerCode, force = true)
                        },
                        onThirtySecondsPlayed = {
                            viewModel.logRecentPlay(id = id, mainId = mainId, type = type)
                        },
                        onError = { errorTitle, errorMessage ->
                            exoPlayerError = errorMessage
                            showExoRetry = false
                            errorToast = errorTitle to errorMessage
                        }
                    )
                } else {
                    Text(
                        text = "No stream available.",
                        color = Color.White,
                        fontSize = 18.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        if (showExoRetry) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .zIndex(20f)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                            if (onBackPressedDispatcher != null) {
                                onBackPressedDispatcher.onBackPressed()
                            } else {
                                (context as? ComponentActivity)?.onBackPressedDispatcher?.onBackPressed()
                            }
                            true
                        } else {
                            false
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Playback Error",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!exoPlayerError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = exoPlayerError.orEmpty(),
                            color = Color(0xFFA0A5B5),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 500.dp)
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = {
                            showExoRetry = false
                            exoPlayerError = null
                            errorToast = null
                            viewModel.loadStream(id, force = true)
                        },
                        modifier = Modifier.focusRequester(exoRetryFocusRequester),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        errorToast?.let { (toastTitle, toastMessage) ->
            AppToast(
                title = toastTitle,
                message = toastMessage,
                durationMs = 60_000L,
                visible = true,
                onDismiss = {
                    errorToast = null
                    if (exoPlayerError != null) {
                        showExoRetry = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp)
                    .zIndex(10f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, UnstableApi::class)
@Composable
private fun PlayerContent(
    streamUrl: String,
    title: String,
    mainTitle: String = "",
    ep: String = "",
    epTitle: String = "",
    referer: String = "",
    id: String = "",
    mainId: String = "",
    type: String = "",
    activeServerCode: String = "S1",
    serverList: List<ServerItem> = emptyList(),
    onServerSelected: (ServerItem) -> Unit = {},
    onThirtySecondsPlayed: () -> Unit = {},
    onError: (title: String, message: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val onBackPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    val isMovie = epTitle.equals("MOVIE", ignoreCase = true) || type.equals("m", ignoreCase = true)
    val displayEp = if (!isMovie && ep.isNotBlank()) ep.trim() else ""
    val displayEpTitle = if (!isMovie && epTitle.isNotBlank()) epTitle.trim() else ""
    val displayMainTitle = if (mainTitle.isNotBlank()) {
        mainTitle.trim()
    } else if (title.isNotBlank() && displayEpTitle.isBlank()) {
        title.trim()
    } else {
        ""
    }
    val hasHeaderContent = displayMainTitle.isNotBlank() || displayEp.isNotBlank() || displayEpTitle.isNotBlank()

    val trackSelector = remember {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setTunnelingEnabled(false)
            )
        }
    }

    val minBufferMs = remember { PlayerPreferences.getMinBufferMs(context) }
    val bufferConfig = remember(minBufferMs) { PlayerPreferences.getBufferConfig(minBufferMs) }

    // Subtitle timing state holder (nayi movie/episode par reset, server change par carry)
    val subtitleTimingHolder = remember {
        SubtitleTimingHolder().apply {
            setDelayMs(PlayerPreferences.getPreferredSubtitleDelay(context))
        }
    }

    val exoPlayer = remember(streamUrl, referer) {
        val userToken = TokenStore.getUserToken(context).orEmpty()

        val httpDataSourceFactory = DefaultHttpDataSource.Factory().apply {
            setConnectTimeoutMs(15_000)
            setReadTimeoutMs(20_000)
            setAllowCrossProtocolRedirects(true)
            setKeepPostFor302Redirects(true)
            setUserAgent(Constants.DEFAULT_USER_AGENT)
            setDefaultRequestProperties(
                buildMap {
                    put("Referer", referer)
                    put("User-Agent", Constants.DEFAULT_USER_AGENT)
                    put("X-Requested-With", Constants.X_REQUESTED_WITH)
                }
            )
        }

        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(PlayerCacheManager.getCache(context))
            .setUpstreamDataSourceFactory(httpDataSourceFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bufferConfig.minMs,
                bufferConfig.maxMs,
                if (bufferConfig.minMs <= 30_000) 1_000 else 1_500,
                if (bufferConfig.minMs <= 30_000) 1_500 else 2_500
            )
            .setBackBuffer(
                bufferConfig.backMs,
                true // Retain back buffer from keyframes
            )
            .setPrioritizeTimeOverSizeThresholds(minBufferMs > 30_000L)
            .build()

        val renderersFactory = SubtitleOffsetRenderersFactory(context, subtitleTimingHolder).apply {
            setEnableDecoderFallback(true)
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            setAllowedVideoJoiningTimeMs(5000)
            setMediaCodecSelector(MediaCodecSelector.DEFAULT)
        }

        val hlsMediaSourceFactory = HlsMediaSource.Factory(cacheDataSourceFactory)
            .setAllowChunklessPreparation(true)
            .setMetadataType(HlsMediaSource.METADATA_TYPE_ID3)

        val mediaItem = MediaItem.Builder()
            .setUri(streamUrl)
            .setMimeType(MimeTypes.APPLICATION_M3U8)
            .build()

        val hlsMediaSource = hlsMediaSourceFactory.createMediaSource(mediaItem)

        ExoPlayer.Builder(context)
            .setRenderersFactory(renderersFactory)
            .setLoadControl(loadControl)
            .setTrackSelector(trackSelector)
            .setSeekParameters(SeekParameters.EXACT)
            .build()
            .apply {
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                addAnalyticsListener(object : AnalyticsListener {
                    override fun onDroppedVideoFrames(
                        eventTime: AnalyticsListener.EventTime,
                        droppedFrames: Int,
                        elapsedMs: Long
                    ) {
                        Log.d(
                            "PLAYERVIEW",
                            "Dropped=$droppedFrames elapsed=$elapsedMs"
                        )
                    }

                    override fun onVideoDecoderInitialized(
                        eventTime: AnalyticsListener.EventTime,
                        decoderName: String,
                        initializedTimestampMs: Long,
                        initializationDurationMs: Long
                    ) {
                        Log.d("PLAYERVIEW", "Decoder=$decoderName")
                    }
                })
                setMediaSource(hlsMediaSource)
                prepare()
                playWhenReady = true
            }
    }

    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var playerPlaybackState by remember { mutableStateOf(exoPlayer.playbackState) }
    var playerPlayWhenReady by remember { mutableStateOf(exoPlayer.playWhenReady) }
    var isBuffering by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var bufferedPosition by remember { mutableLongStateOf(0L) }

    var controlsVisible by remember { mutableStateOf(true) }
    var isMenuVisible by remember { mutableStateOf(false) }

    var selectedQualityLabel by remember { mutableStateOf("1080p") }
    var selectedSubtitleLabel by remember { mutableStateOf("Off") }
    var selectedAudioLabel by remember { mutableStateOf("Hindi") }
    var selectedSpeedLabel by remember { mutableStateOf("1.0x") }
    var initialPreferencesSet by remember { mutableStateOf(false) }

    // Subtitle Custom Style State (Font Size, Text Color, Background Color, Opacity, Bottom Spacing)
    val initialSubSize = remember { PlayerPreferences.getPreferredSubtitleSize(context) }
    val initialSubColorName = remember { PlayerPreferences.getPreferredSubtitleColor(context) ?: "White" }
    val initialSubBgColorName = remember { PlayerPreferences.getPreferredSubtitleBgColor(context) }
    val initialSubBgOpacity = remember { PlayerPreferences.getPreferredSubtitleBgOpacity(context) }
    val initialSubSpacing = remember { PlayerPreferences.getPreferredSubtitleSpacing(context) }

    var selectedSubtitleFontSize by remember { mutableStateOf(initialSubSize) }
    var selectedSubtitleColorName by remember { mutableStateOf(initialSubColorName) }
    var selectedSubtitleBgColorName by remember { mutableStateOf(initialSubBgColorName) }
    var selectedSubtitleBgOpacity by remember { mutableStateOf(initialSubBgOpacity) }
    var selectedSubtitleBottomSpacing by remember { mutableStateOf(initialSubSpacing) }
    var selectedSubtitleDelayMs by remember { mutableLongStateOf(subtitleTimingHolder.delayMs) }

    // Exit Toast Dialog State
    var showExitToast by remember { mutableStateOf(false) }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    // Focus & Navigation State
    var activeFocusArea by remember { mutableStateOf(PlayerFocusArea.PLAY_PAUSE) }
    var activeMenuTab by remember { mutableStateOf(MenuTab.AUDIO) }

    // Focus Requesters
    val playPauseFocusRequester = remember { FocusRequester() }
    val tabAudioFocusRequester = remember { FocusRequester() }
    val tabSubtitleFocusRequester = remember { FocusRequester() }
    val tabResolutionFocusRequester = remember { FocusRequester() }
    val tabSpeedFocusRequester = remember { FocusRequester() }
    val tabSubtitleSettingsFocusRequester = remember { FocusRequester() }
    val tabServerFocusRequester = remember { FocusRequester() }
    val contentFirstOptionFocusRequester = remember { FocusRequester() }
    val rootFocusRequester = remember { FocusRequester() }


    // Fast seeking state
    var isFastSeeking by remember { mutableStateOf(false) }
    var showSeekOverlay by remember { mutableStateOf(false) }
    var fastSeekTargetPos by remember { mutableLongStateOf(0L) }
    var fastSeekAccumulator by remember { mutableLongStateOf(0L) }
    var seekHoldStartTime by remember { mutableLongStateOf(0L) }
    var lastSeekDirection by remember { mutableStateOf(0) } // -1 for Left, 1 for Right
    var seekEventTrigger by remember { mutableLongStateOf(0L) }
    // True only while a seek key is physically held down (used by the animation).
    var isSeekKeyHeld by remember { mutableStateOf(false) }
    // Changes only when a fresh seek session starts (not on every repeated key press).
    var seekAnimationSessionId by remember { mutableIntStateOf(0) }
    var lastSeekWasPreloaded by remember { mutableStateOf(false) }

    // Genuinely waiting for media spinner state:
    // When seeking within preloaded buffer or backbuffer, decoding frames takes 200-500ms without needing network chunks.
    // We suppress the spinner completely for preloaded seeks (using a 1500ms safety window) so it never flashes.
    // When seeking into unbuffered network territory, the spinner appears after 450ms.
    val isWaitingForMedia = playerPlaybackState == Player.STATE_BUFFERING && playerPlayWhenReady
    val isInitialPreparing = (duration <= 0L || duration == C.TIME_UNSET) && playerPlaybackState != Player.STATE_ENDED

    LaunchedEffect(isWaitingForMedia, isInitialPreparing, isFastSeeking) {
        if (isFastSeeking) {
            isBuffering = false
            return@LaunchedEffect
        }
        if (isInitialPreparing) {
            delay(200L)
            isBuffering = true
        } else if (isWaitingForMedia) {
            val graceDelay = if (lastSeekWasPreloaded) 1500L else 450L
            delay(graceDelay)
            if (isWaitingForMedia && !isFastSeeking) {
                isBuffering = true
            }
        } else {
            isBuffering = false
            lastSeekWasPreloaded = false
        }
    }

    // Auto-dismiss seek pop-up card 1.5 seconds after key release
    LaunchedEffect(isFastSeeking, seekEventTrigger) {
        if (isFastSeeking) {
            showSeekOverlay = true
        } else if (showSeekOverlay) {
            delay(1500L)
            showSeekOverlay = false
            fastSeekAccumulator = 0L
            lastSeekDirection = 0
        }
    }

    // Debounce commit for rapid repeated seeks & IR remotes without KeyUp
    LaunchedEffect(fastSeekTargetPos, isFastSeeking) {
        if (isFastSeeking) {
            delay(120L)
            if (isFastSeeking) {
                val isInsidePreload = (fastSeekTargetPos >= currentPosition && fastSeekTargetPos <= bufferedPosition) ||
                        (fastSeekTargetPos < currentPosition && (currentPosition - fastSeekTargetPos) <= bufferConfig.backMs.toLong())
                lastSeekWasPreloaded = isInsidePreload
                exoPlayer.seekTo(fastSeekTargetPos)
                currentPosition = fastSeekTargetPos
                isFastSeeking = false
                seekHoldStartTime = 0L
                try {
                    playPauseFocusRequester.requestFocus()
                } catch (_: Exception) {
                }
            }
        }
    }

    // Realtime Subtitle Style Update Effect
    LaunchedEffect(
        playerViewRef,
        selectedSubtitleFontSize,
        selectedSubtitleColorName,
        selectedSubtitleBgColorName,
        selectedSubtitleBgOpacity,
        selectedSubtitleBottomSpacing
    ) {
        val colorInt = getSubtitleTextColor(selectedSubtitleColorName)
        val bgColorInt = getSubtitleBgColor(selectedSubtitleBgColorName, selectedSubtitleBgOpacity)
        val density = context.resources.displayMetrics.density
        val bottomMarginPx = (density * selectedSubtitleBottomSpacing).toInt()

        playerViewRef?.subtitleView?.apply {
            setStyle(
                CaptionStyleCompat(
                    colorInt,
                    bgColorInt,
                    android.graphics.Color.TRANSPARENT,
                    CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                    android.graphics.Color.BLACK,
                    null
                )
            )
            setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, selectedSubtitleFontSize)
            setPadding(0, 0, 0, bottomMarginPx)
            setBottomPaddingFraction(selectedSubtitleBottomSpacing / 600f)
        }
    }

    var currentActiveServer by remember(activeServerCode) { mutableStateOf(activeServerCode) }
    val displayServers = remember(serverList, currentActiveServer) {
        serverList.map { s ->
            s.copy(active = s.headerCode.equals(currentActiveServer, ignoreCase = true))
        }
    }


    // Default Focus on Center Play/Pause button on launch
    LaunchedEffect(Unit) {
        delay(200)
        runCatching {
            playPauseFocusRequester.requestFocus()
            activeFocusArea = PlayerFocusArea.PLAY_PAUSE
        }
    }

    // Always focus Play/Pause button immediately when controls become visible OR when buffering finishes!
    LaunchedEffect(controlsVisible, isMenuVisible, isBuffering) {
        if (controlsVisible && !isMenuVisible && !isBuffering) {
            delay(50)
            runCatching {
                playPauseFocusRequester.requestFocus()
                activeFocusArea = PlayerFocusArea.PLAY_PAUSE
            }
        }
    }

    // When menu opens, set active tab to AUDIO and focus directly on the Audio button
    LaunchedEffect(isMenuVisible) {
        if (isMenuVisible) {
            activeMenuTab = MenuTab.AUDIO
            activeFocusArea = PlayerFocusArea.MENU_TABS
            delay(50)
            runCatching {
                tabAudioFocusRequester.requestFocus()
            }
        }
    }

    // Auto-dismiss Exit Toast after 2 seconds
    LaunchedEffect(showExitToast, lastBackPressTime) {
        if (showExitToast) {
            delay(2000L)
            showExitToast = false
        }
    }

    // Restore saved user preferences & apply initial track selection logic
    LaunchedEffect(exoPlayer) {
        if (!initialPreferencesSet && exoPlayer.currentTracks.groups.isNotEmpty()) {
            applyInitialPreferences(
                context = context,
                exoPlayer = exoPlayer,
                trackSelector = trackSelector,
                onQualityUpdated = { selectedQualityLabel = it },
                onAudioUpdated = { selectedAudioLabel = it },
                onSubtitleUpdated = { selectedSubtitleLabel = it }
            )
            initialPreferencesSet = true
        }
    }

    // 30-second playback trigger state (resets when stream or id changes)
    var thirtySecondTriggered by remember(streamUrl, id) { mutableStateOf(false) }

    // Read saved progress & parse resume position
    val savedProgress = remember(id) { PlaybackProgressStore.getProgress(context, id) }
    val resumeAtMs = remember(savedProgress) { PlaybackProgressStore.parseResumePositionMs(savedProgress) }
    var hasResumed by remember(streamUrl, id) { mutableStateOf(false) }
    var metaLoaded by remember { mutableStateOf(false) }

    /* ③ seek + resume once BOTH flags are true ---------------------------- */
    LaunchedEffect(metaLoaded, resumeAtMs) {
        if (!metaLoaded || resumeAtMs <= 0L || hasResumed) return@LaunchedEffect

        // Ensure resume position is not at the very end of video (> duration - 5s)
        val exactDuration = if (exoPlayer.duration > 0L && exoPlayer.duration != C.TIME_UNSET) exoPlayer.duration else duration
        if (resumeAtMs < (exactDuration - 5000L).coerceAtLeast(0L)) {
            Log.d("PlayerScreen", "Resuming playback from stored position: ${resumeAtMs}ms (${formatTime(resumeAtMs)}) for ID: $id")
            exoPlayer.seekTo(resumeAtMs)
            exoPlayer.play()
        }
        hasResumed = true
    }

    // Trigger API & log Video ID after 30 seconds of playback
    LaunchedEffect(thirtySecondTriggered) {
        if (thirtySecondTriggered) {
            val calculatedVideoId = if (type.equals("t", ignoreCase = true)) "SE_${mainId.ifBlank { id }}" else mainId.ifBlank { id }
            Log.d("PlayerScreen", "30 seconds playback reached! Calculated Videoid: '$calculatedVideoId' (playId='$id', mainId='$mainId', type='$type'). Running recentPlay API...")
            onThirtySecondsPlayed()
        }
    }

    // Save progress every 3 seconds once 30 seconds have been played
    LaunchedEffect(thirtySecondTriggered, id) {
        if (!thirtySecondTriggered) return@LaunchedEffect

        while (true) {
            delay(3000L)
            if (exoPlayer.currentPosition > 0L && exoPlayer.duration > 0L) {
                val curSec = exoPlayer.currentPosition / 1000L
                val durSec = exoPlayer.duration / 1000L
                PlaybackProgressStore.saveProgress(context, id, curSec, durSec)
                Log.d("PlayerProgress", "hellloooooooooooooooo -> progress_$id = $curSec:$durSec")
            }
        }
    }

    // Store episode ID and title for series if type is 't'
    LaunchedEffect(thirtySecondTriggered, type, mainId, id, title) {
        if (!thirtySecondTriggered) return@LaunchedEffect

        if (type.equals("t", ignoreCase = true)) {
            val sid = mainId.ifBlank { id }
            PlaybackProgressStore.saveSeriesLastEpisode(context, sid, id)
            if (title.isNotBlank()) {
                PlaybackProgressStore.saveSeriesResumeTitle(context, sid, title)
            }
            Log.d("PlayerProgress", "Stored episode ID and resume title for series: progress_$sid = $id, title = $title")
        }
    }

    // Auto focus rootFocusRequester when controls auto-hide so remote key events are intercepted
    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) {
            delay(100)
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    // Periodically update current video position and buffer status
    LaunchedEffect(isPlaying) {
        while (true) {
            if (!isFastSeeking) {
                currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            val exactDuration = exoPlayer.duration
            if (exactDuration > 0L && exactDuration != C.TIME_UNSET) {
                duration = exactDuration
                if (!metaLoaded) {
                    metaLoaded = true
                }
            }
            bufferedPosition = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            isPlaying = exoPlayer.isPlaying
            playerPlaybackState = exoPlayer.playbackState
            playerPlayWhenReady = exoPlayer.playWhenReady

            // Fire 30-second trigger once current playback position hits 30 seconds (30,000ms)
            if (!thirtySecondTriggered && currentPosition >= 30_000L) {
                thirtySecondTriggered = true
            }

            delay(250L)
        }
    }

    // Auto-hide controls after 8 seconds of inactivity if menu is NOT open
    LaunchedEffect(controlsVisible, isMenuVisible, activeFocusArea, isFastSeeking, showSeekOverlay) {
        if (controlsVisible && !isMenuVisible && activeFocusArea == PlayerFocusArea.PLAY_PAUSE && !isFastSeeking && !showSeekOverlay) {
            delay(8000L)
            controlsVisible = false
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                playerViewRef?.post {
                    playerViewRef?.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    playerViewRef?.videoSurfaceView?.requestLayout()
                    playerViewRef?.requestLayout()
                    playerViewRef?.invalidate()
                }
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                val exactDuration = exoPlayer.duration
                if (exactDuration > 0L && exactDuration != C.TIME_UNSET) {
                    duration = exactDuration
                    metaLoaded = true
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                playerPlaybackState = playbackState
                val exactDuration = exoPlayer.duration
                if (exactDuration > 0L && exactDuration != C.TIME_UNSET) {
                    duration = exactDuration
                    metaLoaded = true
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                playerPlayWhenReady = playWhenReady
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (!initialPreferencesSet) {
                    applyInitialPreferences(
                        context = context,
                        exoPlayer = exoPlayer,
                        trackSelector = trackSelector,
                        onQualityUpdated = { selectedQualityLabel = it },
                        onAudioUpdated = { selectedAudioLabel = it },
                        onSubtitleUpdated = { selectedSubtitleLabel = it }
                    )
                    initialPreferencesSet = true
                }
                val exactDuration = exoPlayer.duration
                if (exactDuration > 0L && exactDuration != C.TIME_UNSET) {
                    duration = exactDuration
                    metaLoaded = true
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                var httpCode: Int? = null
                var cause: Throwable? = error
                while (cause != null) {
                    if (cause is HttpDataSource.InvalidResponseCodeException) {
                        httpCode = cause.responseCode
                        break
                    }
                    cause = cause.cause
                }

                val errorMsg = error.message?.takeIf { it.isNotBlank() }
                    ?: error.cause?.message?.takeIf { it.isNotBlank() }

                val formattedMessage = buildString {
                    append("Code: ${error.errorCode}")
                    if (httpCode != null) {
                        append(" (HTTP $httpCode)")
                    }
                    append(" - ${error.errorCodeName}")
                    if (!errorMsg.isNullOrBlank() && errorMsg != error.errorCodeName) {
                        append(": $errorMsg")
                    }
                }

                Log.e("PlayerScreen", "ExoPlayer Error: $formattedMessage", error)
                onError("Playback Error", formattedMessage)
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            // Save progress once when component unmounts
            if (thirtySecondTriggered && exoPlayer.currentPosition > 0L && exoPlayer.duration > 0L) {
                val curSec = exoPlayer.currentPosition / 1000L
                val durSec = exoPlayer.duration / 1000L
                PlaybackProgressStore.saveProgress(context, id, curSec, durSec)
                Log.d("PlayerProgress", "current time on unmount: ${curSec}s (progress_$id = $curSec:$durSec)")
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Pause player when app gets into background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
                if (thirtySecondTriggered && exoPlayer.currentPosition > 0L && exoPlayer.duration > 0L) {
                    val curSec = exoPlayer.currentPosition / 1000L
                    val durSec = exoPlayer.duration / 1000L
                    PlaybackProgressStore.saveProgress(context, id, curSec, durSec)
                    Log.d("PlayerProgress", "Saved progress on background pause: ${curSec}s (progress_$id = $curSec:$durSec)")
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.Back -> {
                            if (isMenuVisible) {
                                isMenuVisible = false
                                activeFocusArea = PlayerFocusArea.PLAY_PAUSE
                                runCatching { playPauseFocusRequester.requestFocus() }
                                return@onPreviewKeyEvent true
                            } else {
                                val now = System.currentTimeMillis()
                                if (showExitToast && (now - lastBackPressTime < 2000L)) {
                                    // User pressed back again within 2 seconds -> Navigate back one step
                                    if (onBackPressedDispatcher != null) {
                                        onBackPressedDispatcher.onBackPressed()
                                    } else {
                                        (context as? ComponentActivity)?.onBackPressedDispatcher?.onBackPressed()
                                    }
                                    return@onPreviewKeyEvent true
                                } else {
                                    // Show toast in top right corner
                                    showExitToast = true
                                    lastBackPressTime = now
                                    return@onPreviewKeyEvent true
                                }
                            }
                        }
                        Key.DirectionDown -> {
                            if (!controlsVisible) {
                                controlsVisible = true
                                isMenuVisible = false
                                activeFocusArea = PlayerFocusArea.PLAY_PAUSE
                                runCatching { playPauseFocusRequester.requestFocus() }
                                return@onPreviewKeyEvent true
                            } else if (!isMenuVisible) {
                                isMenuVisible = true
                                activeMenuTab = MenuTab.AUDIO
                                activeFocusArea = PlayerFocusArea.MENU_TABS
                                runCatching { tabAudioFocusRequester.requestFocus() }
                                return@onPreviewKeyEvent true
                            } else if (isMenuVisible && activeFocusArea == PlayerFocusArea.MENU_TABS) {
                                activeFocusArea = PlayerFocusArea.MENU_CONTENT
                                runCatching { contentFirstOptionFocusRequester.requestFocus() }
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.DirectionUp -> {
                            if (controlsVisible && isMenuVisible) {
                                if (activeFocusArea == PlayerFocusArea.MENU_CONTENT) {
                                    activeFocusArea = PlayerFocusArea.MENU_TABS
                                    val req = when (activeMenuTab) {
                                        MenuTab.AUDIO -> tabAudioFocusRequester
                                        MenuTab.SUBTITLE -> tabSubtitleFocusRequester
                                        MenuTab.RESOLUTION -> tabResolutionFocusRequester
                                        MenuTab.SPEED -> tabSpeedFocusRequester
                                        MenuTab.SUBTITLE_SETTINGS -> tabSubtitleSettingsFocusRequester
                                        MenuTab.SERVER -> tabServerFocusRequester
                                    }
                                    runCatching { req.requestFocus() }
                                    return@onPreviewKeyEvent true
                                } else if (activeFocusArea == PlayerFocusArea.MENU_TABS) {
                                    isMenuVisible = false
                                    activeFocusArea = PlayerFocusArea.PLAY_PAUSE
                                    runCatching { playPauseFocusRequester.requestFocus() }
                                    return@onPreviewKeyEvent true
                                }
                            }
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            if (isFastSeeking) {
                                val isInsidePreload = (fastSeekTargetPos >= currentPosition && fastSeekTargetPos <= bufferedPosition) ||
                                        (fastSeekTargetPos < currentPosition && (currentPosition - fastSeekTargetPos) <= 120_000L)
                                lastSeekWasPreloaded = isInsidePreload
                                exoPlayer.seekTo(fastSeekTargetPos)
                                currentPosition = fastSeekTargetPos
                                isFastSeeking = false
                                seekHoldStartTime = 0L
                                seekEventTrigger = System.currentTimeMillis()
                                try {
                                    playPauseFocusRequester.requestFocus()
                                } catch (_: Exception) {
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.DirectionLeft, Key.MediaRewind, Key.MediaStepBackward -> {
                            if (!controlsVisible || !isMenuVisible || activeFocusArea == PlayerFocusArea.PLAY_PAUSE) {
                                controlsVisible = true
                                activeFocusArea = PlayerFocusArea.PLAY_PAUSE
                                try {
                                    playPauseFocusRequester.requestFocus()
                                } catch (_: Exception) {
                                }
                                val playerDuration = exoPlayer.duration
                                val maxDur = if (playerDuration > 0L) playerDuration else Long.MAX_VALUE
                                val now = System.currentTimeMillis()

                                // Chain position from previous tap if overlay is still active in same direction:
                                val isChainingPosition = (isFastSeeking || showSeekOverlay) && lastSeekDirection == -1
                                if (!isChainingPosition) {
                                    seekAnimationSessionId++
                                }
                                val startPos = if (isChainingPosition) fastSeekTargetPos else exoPlayer.currentPosition

                                // Only continue hold acceleration timer if physically holding (isFastSeeking == true)
                                if (!isFastSeeking || lastSeekDirection != -1) {
                                    seekHoldStartTime = now
                                    lastSeekDirection = -1
                                }
                                if (!isChainingPosition) {
                                    fastSeekAccumulator = 0L
                                }

                                val holdDuration = now - seekHoldStartTime
                                val step = calculateSeekStep(holdDuration, if (playerDuration > 0L) playerDuration else 0L)

                                val newTarget = (startPos - step).coerceAtLeast(0L)
                                isFastSeeking = true
                                showSeekOverlay = true
                                seekEventTrigger = now
                                isSeekKeyHeld = event.nativeKeyEvent.repeatCount > 0
                                fastSeekTargetPos = newTarget
                                fastSeekAccumulator -= step
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.DirectionRight, Key.MediaFastForward, Key.MediaStepForward -> {
                            if (!controlsVisible || !isMenuVisible || activeFocusArea == PlayerFocusArea.PLAY_PAUSE) {
                                controlsVisible = true
                                activeFocusArea = PlayerFocusArea.PLAY_PAUSE
                                try {
                                    playPauseFocusRequester.requestFocus()
                                } catch (_: Exception) {
                                }
                                val playerDuration = exoPlayer.duration
                                val maxDur = if (playerDuration > 0L) playerDuration else Long.MAX_VALUE
                                val now = System.currentTimeMillis()

                                // Chain position from previous tap if overlay is still active in same direction:
                                val isChainingPosition = (isFastSeeking || showSeekOverlay) && lastSeekDirection == 1
                                if (!isChainingPosition) {
                                    seekAnimationSessionId++
                                }
                                val startPos = if (isChainingPosition) fastSeekTargetPos else exoPlayer.currentPosition

                                // Only continue hold acceleration timer if physically holding (isFastSeeking == true)
                                if (!isFastSeeking || lastSeekDirection != 1) {
                                    seekHoldStartTime = now
                                    lastSeekDirection = 1
                                }
                                if (!isChainingPosition) {
                                    fastSeekAccumulator = 0L
                                }

                                val holdDuration = now - seekHoldStartTime
                                val step = calculateSeekStep(holdDuration, if (playerDuration > 0L) playerDuration else 0L)

                                val newTarget = (startPos + step).coerceAtMost(maxDur)
                                isFastSeeking = true
                                showSeekOverlay = true
                                seekEventTrigger = now
                                isSeekKeyHeld = event.nativeKeyEvent.repeatCount > 0
                                fastSeekTargetPos = newTarget
                                fastSeekAccumulator += step
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                } else if (event.type == KeyEventType.KeyUp) {
                    isSeekKeyHeld = false
                    if ((event.key == Key.DirectionLeft || event.key == Key.DirectionRight ||
                                event.key == Key.MediaRewind || event.key == Key.MediaFastForward ||
                                event.key == Key.MediaStepBackward || event.key == Key.MediaStepForward) && isFastSeeking) {
                        val now = System.currentTimeMillis()
                        val holdDuration = now - seekHoldStartTime
                        if (holdDuration >= 400L) {
                            // Sustained hold released: commit seek immediately
                            val isInsidePreload = (fastSeekTargetPos >= currentPosition && fastSeekTargetPos <= bufferedPosition) ||
                                    (fastSeekTargetPos < currentPosition && (currentPosition - fastSeekTargetPos) <= 120_000L)
                            lastSeekWasPreloaded = isInsidePreload
                            exoPlayer.seekTo(fastSeekTargetPos)
                            currentPosition = fastSeekTargetPos
                            isFastSeeking = false
                            seekHoldStartTime = 0L
                            seekEventTrigger = now
                            try {
                                playPauseFocusRequester.requestFocus()
                            } catch (_: Exception) {
                            }
                            return@onPreviewKeyEvent true
                        } else {
                            // Quick tap: let LaunchedEffect(fastSeekTargetPos, isFastSeeking) commit after 120ms
                            seekEventTrigger = now
                            return@onPreviewKeyEvent true
                        }
                    }
                }

                // Single-press OK/Enter key when controls are hidden toggles play/pause AND focuses Play/Pause button immediately
                if (!controlsVisible && event.type == KeyEventType.KeyDown) {
                    if (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                        } else {
                            exoPlayer.play()
                        }
                    }
                    controlsVisible = true
                    isMenuVisible = false
                    activeFocusArea = PlayerFocusArea.PLAY_PAUSE
                    runCatching { playPauseFocusRequester.requestFocus() }
                    return@onPreviewKeyEvent true
                }

                false
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    subtitleView?.apply {
                        val colorInt = getSubtitleTextColor(selectedSubtitleColorName)
                        val bgColorInt = getSubtitleBgColor(selectedSubtitleBgColorName, selectedSubtitleBgOpacity)
                        val density = ctx.resources.displayMetrics.density
                        val bottomMarginPx = (density * selectedSubtitleBottomSpacing).toInt()

                        setStyle(
                            CaptionStyleCompat(
                                colorInt,
                                bgColorInt,
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                android.graphics.Color.BLACK,
                                null
                            )
                        )
                        setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, selectedSubtitleFontSize)
                        setPadding(0, 0, 0, bottomMarginPx)
                        setBottomPaddingFraction(selectedSubtitleBottomSpacing / 600f)
                    }
                    playerViewRef = this
                }
            },
            update = { view ->
                view.player = exoPlayer
            }
        )

        // Premium Top Right Corner Exit Toast Dialog
        AnimatedVisibility(
            visible = showExitToast,
            enter = fadeIn(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(300)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 28.dp, end = 28.dp)
                .zIndex(5f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1E1E1E).copy(alpha = 0.95f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    tint = Color(0xFFE50914),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Please press back again to exit",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Top Title Header with smooth gradient scrim
        AnimatedVisibility(
            visible = controlsVisible && hasHeaderContent,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(250)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.9f),
                                Color.Black.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(top = 16.dp, bottom = 44.dp, start = 40.dp, end = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Line 1: centered label
                    Text(
                        text = "You're Watching",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 15.sp,
                        fontFamily = NetflixSansFontFamily,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 0.5.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    // Line 2: Main title | EP badge | Episode title
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (displayMainTitle.isNotBlank()) {
                            Text(
                                text = displayMainTitle,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontFamily = NetflixSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.5.sp
                            )
                        }

                        if (displayMainTitle.isNotBlank() && displayEp.isNotBlank()) {
                            Text(
                                text = "|",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }

                        if (displayEp.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White)
                                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayEp,
                                    color = Color.Black,
                                    fontSize = 12.sp,
                                    fontFamily = NetflixSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.3.sp
                                )
                            }
                        }

//                        if (displayEpTitle.isNotBlank() && (displayMainTitle.isNotBlank() || displayEp.isNotBlank())) {
//                            Text(
//                                text = "|",
//                                color = Color.White.copy(alpha = 0.6f),
//                                fontSize = 18.sp,
//                                fontWeight = FontWeight.Light,
//                                modifier = Modifier.padding(horizontal = 12.dp)
//                            )
//                        }
//
//                        if (displayEpTitle.isNotBlank()) {
//                            Text(
//                                text = displayEpTitle,
//                                color = AccentGreen,
//                                fontSize = 16.sp,
//                                fontWeight = FontWeight.Bold,
//                                letterSpacing = 0.5.sp
//                            )
//                        }
                    }
                }
            }
        }

        // Buffering Indicator (Clean Circular Spinner without text)
        if (isBuffering && !isFastSeeking) {
            NetflixLoader(
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Stable Netflix-style seek feedback: mirrored cards, fixed dimensions,
        // and text-only pop animation once per seek session.
        val isBackwardVisible = showSeekOverlay && lastSeekDirection == -1
        val isForwardVisible = showSeekOverlay && lastSeekDirection == 1

        SeekFeedbackCard(
            visible = isBackwardVisible,
            seekDelta = fastSeekAccumulator,
            sessionId = seekAnimationSessionId,
            isKeyHeld = isSeekKeyHeld,
            isForward = false,
            modifier = Modifier.align(Alignment.CenterStart)
        )

        SeekFeedbackCard(
            visible = isForwardVisible,
            seekDelta = fastSeekAccumulator,
            sessionId = seekAnimationSessionId,
            isKeyHeld = isSeekKeyHeld,
            isForward = true,
            modifier = Modifier.align(Alignment.CenterEnd)
        )

        // Progress Line Bar with Gradient Scrim (when Bottom Menu is NOT open)
        AnimatedVisibility(
            visible = controlsVisible && !isMenuVisible,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(250)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.5f),
                                Color.Black.copy(alpha = 0.95f)
                            )
                        )
                    )
                    .padding(horizontal = 40.dp, vertical =17.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayPosition = if (isFastSeeking) fastSeekTargetPos else currentPosition
                    val progress = if (duration > 0) (displayPosition.toFloat() / duration.toFloat()) else 0f
                    val bufferProgress = if (duration > 0) (bufferedPosition.toFloat() / duration.toFloat()) else 0f

                    // Compact Play/Pause Button (Left of Left Duration)
                    PlayPauseButton(
                        isPlaying = isPlaying,
                        focusRequester = playPauseFocusRequester,
                        onFocusGained = { activeFocusArea = PlayerFocusArea.PLAY_PAUSE },
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                        }
                    )

                    Spacer(Modifier.width(20.dp))

                    // Left Side: Current / Seek Position Time
                    Box(
                        modifier = Modifier
                            .widthIn(min = if (duration >= 3600_000L) 84.dp else 68.dp)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatTime(displayPosition),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Middle: Netflix-style thin seekbar with red thumb
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                            .height(20.dp)
                    ) {
                        val barHeight = 3.dp.toPx()
                        val cornerRadius = CornerRadius(barHeight / 2, barHeight / 2)
                        val centerY = size.height / 2
                        val barTop = centerY - (barHeight / 2)
                        val netflixRed = Color(0xFFE50914)

                        // 1. Background Total Track
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.30f),
                            topLeft = Offset(0f, barTop),
                            size = Size(size.width, barHeight),
                            cornerRadius = cornerRadius
                        )

                        // 2. Buffered range (subtle)
                        val bufferEndX = (size.width * bufferProgress.coerceIn(0f, 1f)).coerceAtLeast(0f)
                        val playedWidth = (size.width * progress.coerceIn(0f, 1f)).coerceAtLeast(0f)
                        if (bufferEndX > playedWidth) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.45f),
                                topLeft = Offset(playedWidth, barTop),
                                size = Size(bufferEndX - playedWidth, barHeight),
                                cornerRadius = cornerRadius
                            )
                        }

                        // 3. Played Progress Track (solid red)
                        if (playedWidth > 0f) {
                            drawRoundRect(
                                color = netflixRed,
                                topLeft = Offset(0f, barTop),
                                size = Size(playedWidth, barHeight),
                                cornerRadius = cornerRadius
                            )
                        }

                        // 4. Solid red thumb (slightly larger while seeking)
                        val thumbRadius = if (isFastSeeking || showSeekOverlay) 7.dp.toPx() else 5.5.dp.toPx()
                        val thumbX = playedWidth.coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
                        drawCircle(
                            color = netflixRed,
                            radius = thumbRadius,
                            center = Offset(thumbX, centerY)
                        )
                    }

                    // Right Side: Total Duration Time
                    Box(
                        modifier = Modifier
                            .widthIn(min = if (duration >= 3600_000L) 84.dp else 68.dp)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatTime(duration),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bottom Overlay Menu Panel (Solid Black Background, Seekbar REMOVED)
        AnimatedVisibility(
            visible = controlsVisible && isMenuVisible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(
                        start = 36.dp,
                        end = 36.dp,
                        top = 24.dp,
                        bottom = 24.dp
                    )
            ) {
                // Row 1: Separate Menu Tabs (Audio, Subtitle, Resolution, Playback Speed, Subtitle Style, Server)
                CompositionLocalProvider(LocalBringIntoViewSpec provides CenterBringIntoViewSpec) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp)
                    ) {
                        item {
                            MenuTabPill(
                                title = "Audio",
                                icon = Icons.Default.Audiotrack,
                                badge = selectedAudioLabel,
                                isSelected = activeMenuTab == MenuTab.AUDIO,
                                focusRequester = tabAudioFocusRequester,
                                isFirst = true,
                                onFocusGained = {
                                    activeFocusArea = PlayerFocusArea.MENU_TABS
                                    activeMenuTab = MenuTab.AUDIO
                                },
                                onClick = {
                                    activeMenuTab = MenuTab.AUDIO
                                }
                            )
                        }

                        item {
                            MenuTabPill(
                                title = "Subtitle",
                                icon = Icons.Default.Subtitles,
                                badge = selectedSubtitleLabel,
                                isSelected = activeMenuTab == MenuTab.SUBTITLE,
                                focusRequester = tabSubtitleFocusRequester,
                                onFocusGained = {
                                    activeFocusArea = PlayerFocusArea.MENU_TABS
                                    activeMenuTab = MenuTab.SUBTITLE
                                },
                                onClick = {
                                    activeMenuTab = MenuTab.SUBTITLE
                                }
                            )
                        }

                        item {
                            MenuTabPill(
                                title = "Quality",
                                icon = Icons.Default.HighQuality,
                                badge = selectedQualityLabel,
                                isSelected = activeMenuTab == MenuTab.RESOLUTION,
                                focusRequester = tabResolutionFocusRequester,
                                onFocusGained = {
                                    activeFocusArea = PlayerFocusArea.MENU_TABS
                                    activeMenuTab = MenuTab.RESOLUTION
                                },
                                onClick = {
                                    activeMenuTab = MenuTab.RESOLUTION
                                }
                            )
                        }

                        if (displayServers.size > 1) {
                            item {
                                MenuTabPill(
                                    title = "Server",
                                    icon = Icons.Default.Dns,
                                    badge = displayServers.firstOrNull { it.active }?.name
                                        ?: displayServers.firstOrNull { it.headerCode.equals(currentActiveServer, ignoreCase = true) }?.name
                                        ?: "",
                                    isSelected = activeMenuTab == MenuTab.SERVER,
                                    focusRequester = tabServerFocusRequester,
                                    onFocusGained = {
                                        activeFocusArea = PlayerFocusArea.MENU_TABS
                                        activeMenuTab = MenuTab.SERVER
                                    },
                                    onClick = {
                                        activeMenuTab = MenuTab.SERVER
                                    }
                                )
                            }
                        }

                        item {
                            MenuTabPill(
                                title = "Speed",
                                icon = Icons.Default.Speed,
                                badge = selectedSpeedLabel,
                                isSelected = activeMenuTab == MenuTab.SPEED,
                                focusRequester = tabSpeedFocusRequester,
                                onFocusGained = {
                                    activeFocusArea = PlayerFocusArea.MENU_TABS
                                    activeMenuTab = MenuTab.SPEED
                                },
                                onClick = {
                                    activeMenuTab = MenuTab.SPEED
                                }
                            )
                        }

                        item {
                            MenuTabPill(
                                title = "Sub Style",
                                icon = Icons.Default.Palette,
                                badge = selectedSubtitleColorName,
                                isSelected = activeMenuTab == MenuTab.SUBTITLE_SETTINGS,
                                focusRequester = tabSubtitleSettingsFocusRequester,
                                isLast = true,
                                onFocusGained = {
                                    activeFocusArea = PlayerFocusArea.MENU_TABS
                                    activeMenuTab = MenuTab.SUBTITLE_SETTINGS
                                },
                                onClick = {
                                    activeMenuTab = MenuTab.SUBTITLE_SETTINGS
                                }
                            )
                        }
                    }
                }

                // LazyRow in Menu Content for all tabs
                CompositionLocalProvider(LocalBringIntoViewSpec provides CenterBringIntoViewSpec) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp),              // sabhi tabs ke liye same height
                        contentAlignment = Alignment.TopStart
                    ) {
                        when (activeMenuTab) {
                            MenuTab.AUDIO -> {
                                val audioOptions = remember(exoPlayer.currentTracks, selectedAudioLabel) {
                                    getAudioOptions(context, exoPlayer, trackSelector) {
                                        selectedAudioLabel = it
                                    }
                                }

                                Column {
                                    Text(
                                        text = "Audio",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontFamily = NetflixSansFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(
                                            horizontal = 0.dp,
                                            vertical = 6.dp
                                        ),
                                    ) {
                                        itemsIndexed(audioOptions) { index, option ->
                                            OptionContentPill(
                                                label = option.label,
                                                isSelected = option.isSelected,
                                                focusRequester = if (index == 0) contentFirstOptionFocusRequester else null,
                                                isFirst = index == 0,
                                                isLast = index == audioOptions.size - 1,
                                                onFocusGained = { activeFocusArea = PlayerFocusArea.MENU_CONTENT },
                                                onClick = { option.onSelect() }
                                            )
                                        }
                                    }
                                }
                            }

                            MenuTab.SUBTITLE -> {
                                val subtitleOptions = remember(exoPlayer.currentTracks, selectedSubtitleLabel) {
                                    getSubtitleOptions(context, exoPlayer, trackSelector) {
                                        selectedSubtitleLabel = it
                                    }
                                }

                                Column {
                                    Text(
                                        text = "Subtitle",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontFamily = NetflixSansFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(
                                            horizontal = 0.dp,
                                            vertical = 6.dp
                                        ),
                                    ) {
                                        itemsIndexed(subtitleOptions) { index, option ->
                                            OptionContentPill(
                                                label = option.label,
                                                isSelected = option.isSelected,
                                                focusRequester = if (index == 0) contentFirstOptionFocusRequester else null,
                                                isFirst = index == 0,
                                                isLast = index == subtitleOptions.size - 1,
                                                onFocusGained = { activeFocusArea = PlayerFocusArea.MENU_CONTENT },
                                                onClick = { option.onSelect() }
                                            )
                                        }
                                    }
                                }
                            }

                            MenuTab.RESOLUTION -> {
                                val qualityOptions = remember(exoPlayer.currentTracks, selectedQualityLabel) {
                                    getQualityOptions(context, exoPlayer, trackSelector) {
                                        selectedQualityLabel = it
                                    }
                                }

                                Column {
                                    Text(
                                        text = "Resolution",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontFamily = NetflixSansFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(
                                            horizontal = 0.dp,
                                            vertical = 6.dp
                                        ),
                                    ) {
                                        itemsIndexed(qualityOptions) { index, option ->
                                            OptionContentPill(
                                                label = option.label,
                                                isSelected = option.isSelected,
                                                focusRequester = if (index == 0) contentFirstOptionFocusRequester else null,
                                                isFirst = index == 0,
                                                isLast = index == qualityOptions.size - 1,
                                                onFocusGained = { activeFocusArea = PlayerFocusArea.MENU_CONTENT },
                                                onClick = { option.onSelect() }
                                            )
                                        }
                                    }
                                }
                            }

                            MenuTab.SERVER -> {
                                if (displayServers.size > 1) {
                                    Column {
                                        Text(
                                            text = "Server",
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontFamily = NetflixSansFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            modifier = Modifier.padding(bottom = 10.dp)
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            contentPadding = PaddingValues(
                                                horizontal = 0.dp,
                                                vertical = 6.dp
                                            ),
                                        ) {
                                            itemsIndexed(displayServers) { index, serverItem ->
                                                OptionContentPill(
                                                    label = serverItem.name,
                                                    isSelected = serverItem.active,
                                                    focusRequester = if (index == 0) contentFirstOptionFocusRequester else null,
                                                    isFirst = index == 0,
                                                    isLast = index == displayServers.size - 1,
                                                    onFocusGained = { activeFocusArea = PlayerFocusArea.MENU_CONTENT },
                                                    onClick = {
                                                        if (currentActiveServer != serverItem.headerCode) {
                                                            if (exoPlayer.currentPosition > 0L && exoPlayer.duration > 0L) {
                                                                PlaybackProgressStore.saveProgress(
                                                                    context,
                                                                    id,
                                                                    exoPlayer.currentPosition / 1000L,
                                                                    exoPlayer.duration / 1000L
                                                                )
                                                            }
                                                            currentActiveServer = serverItem.headerCode
                                                            onServerSelected(serverItem)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            MenuTab.SPEED -> {
                                val speedOptions = remember(selectedSpeedLabel) {
                                    getSpeedOptions(exoPlayer, selectedSpeedLabel) {
                                        selectedSpeedLabel = it
                                    }
                                }

                                Column {
                                    Text(
                                        text = "Playback Speed",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontFamily = NetflixSansFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(
                                            horizontal = 0.dp,
                                            vertical = 6.dp
                                        ),
                                    ) {
                                        itemsIndexed(speedOptions) { index, option ->
                                            OptionContentPill(
                                                label = option.label,
                                                isSelected = option.isSelected,
                                                focusRequester = if (index == 0) contentFirstOptionFocusRequester else null,
                                                isFirst = index == 0,
                                                isLast = index == speedOptions.size - 1,
                                                onFocusGained = { activeFocusArea = PlayerFocusArea.MENU_CONTENT },
                                                onClick = { option.onSelect() }
                                            )
                                        }
                                    }
                                }
                            }

                            MenuTab.SUBTITLE_SETTINGS -> {
                                SubtitleSettingsContent(
                                    selectedColorName = selectedSubtitleColorName,
                                    selectedBgColorName = selectedSubtitleBgColorName,
                                    selectedBgOpacity = selectedSubtitleBgOpacity,
                                    selectedSizeSp = selectedSubtitleFontSize,
                                    selectedSpacing = selectedSubtitleBottomSpacing,
                                    selectedDelayMs = selectedSubtitleDelayMs,
                                    firstOptionFocusRequester = contentFirstOptionFocusRequester,
                                    onFocusGained = { activeFocusArea = PlayerFocusArea.MENU_CONTENT },
                                    onColorChanged = { name ->
                                        selectedSubtitleColorName = name
                                        PlayerPreferences.savePreferredSubtitleColor(context, name)
                                    },
                                    onBgColorChanged = { name ->
                                        selectedSubtitleBgColorName = name
                                        PlayerPreferences.savePreferredSubtitleBgColor(context, name)
                                    },
                                    onBgOpacityChanged = { opacity ->
                                        selectedSubtitleBgOpacity = opacity
                                        PlayerPreferences.savePreferredSubtitleBgOpacity(context, opacity)
                                    },
                                    onSizeChanged = { size ->
                                        selectedSubtitleFontSize = size
                                        PlayerPreferences.savePreferredSubtitleSize(context, size)
                                    },
                                    onSpacingChanged = { spacing ->
                                        selectedSubtitleBottomSpacing = spacing
                                        PlayerPreferences.savePreferredSubtitleSpacing(context, spacing)
                                    },
                                    onDelayChanged = { delayMs ->
                                        selectedSubtitleDelayMs = delayMs
                                        subtitleTimingHolder.setDelayMs(delayMs)
                                        PlayerPreferences.savePreferredSubtitleDelay(context, delayMs)
                                    }
                                )
                            }

                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    focusRequester: FocusRequester,
    onFocusGained: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.15f else 1.0f,
        animationSpec = tween(150),
        label = "play_btn_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .focusRequester(focusRequester)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocusGained()
            }
            .scale(scale)
            .size(36.dp)
            .clip(CircleShape)
            .background(
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.15f),
                shape = CircleShape
            )
//            .border(
//                width = if (isFocused) 2.dp else 1.dp,
//                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.25f),
//                shape = CircleShape
//            )
            .onPreviewKeyEvent { event ->
                if (
                    event.type == KeyEventType.KeyDown &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable { onClick() }
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = if (isFocused) Color.Black else Color.White,
            modifier = Modifier
                .size(20.dp)
                .then(
                    if (!isPlaying) Modifier.padding(start = 2.dp) else Modifier
                )
        )
    }
}

// Menu tab: icon + title, badge in the same row, bottom-aligned (10sp). Smooth color hover on focus.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MenuTabPill(
    title: String,
    badge: String?,
    icon: ImageVector,
    isSelected: Boolean,
    focusRequester: FocusRequester,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onFocusGained: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    val colorSpec = tween<Color>(durationMillis = 150, easing = FastOutSlowInEasing)

    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.Transparent,
        animationSpec = colorSpec,
        label = "tab_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isFocused) Color.Black else Color.White,
        animationSpec = colorSpec,
        label = "tab_text"
    )
    val badgeColor by animateColorAsState(
        targetValue = if (isFocused) Color.DarkGray else Color.White.copy(alpha = 0.8f),
        animationSpec = colorSpec,
        label = "tab_badge"
    )

    val tabShape = RoundedCornerShape(5.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusRequester(focusRequester)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocusGained()
            }
            .clip(tabShape)
            .background(bgColor)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    if (isFirst && event.key == Key.DirectionLeft) {
                        return@onPreviewKeyEvent true
                    }
                    if (isLast && event.key == Key.DirectionRight) {
                        return@onPreviewKeyEvent true
                    }
                    if (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        onClick()
                        return@onPreviewKeyEvent true
                    }
                }
                false
            }
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            color = textColor,
            fontSize = 15.sp,
            fontFamily = NetflixSansFontFamily,
            fontWeight = FontWeight.Medium,
        )
        if (!badge.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = badge,
                color = badgeColor,
                fontSize = 10.sp,
                fontFamily = NetflixSansFontFamily,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                modifier = Modifier.align(Alignment.Bottom)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OptionContentPill(
    label: String,
    isSelected: Boolean,
    focusRequester: FocusRequester? = null,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onFocusGained: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val requester = focusRequester ?: remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    val colorSpec = tween<Color>(durationMillis = 150, easing = FastOutSlowInEasing)
    val pillShape = RoundedCornerShape(5.dp)

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color(0xFFE50914).copy(alpha = 0.3f)
            else -> Color.White.copy(alpha = 0.1f)
        },
        animationSpec = colorSpec,
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color(0xFFE50914)
            else -> Color.White.copy(alpha = 0.2f)
        },
        animationSpec = colorSpec,
        label = "pill_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (isFocused) Color.Black else if (isSelected) Color.White else Color.White.copy(alpha = 0.9f),
        animationSpec = colorSpec,
        label = "pill_text"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .focusRequester(requester)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocusGained()
            }
            .clip(pillShape)
            .background(bgColor)
            .border(
                width = if (isFocused) 2.dp else if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = pillShape
            )
            .clickable { onClick() }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    if (isFirst && event.key == Key.DirectionLeft) {
                        return@onPreviewKeyEvent true
                    }
                    if (isLast && event.key == Key.DirectionRight) {
                        return@onPreviewKeyEvent true
                    }
                    if (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        onClick()
                        return@onPreviewKeyEvent true
                    }
                }
                false
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontFamily = NetflixSansFontFamily,
            fontWeight = FontWeight.Normal,
//            fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium
        )
    }
}

private fun getLanguageDisplayName(language: String?): String? {
    if (language.isNullOrBlank() || language.equals("und", ignoreCase = true)) return null
    return try {
        val locale = Locale.forLanguageTag(language)
        val display = locale.getDisplayLanguage(Locale.ENGLISH)
        if (display.isNotBlank()) {
            display.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString() }
        } else null
    } catch (_: Exception) {
        null
    }
}

// Removes trailing/leading index numbers like "Hindi 1", "Hindi - 2", "Audio #3", "(1) Hindi", "1. Hindi"
// (decimals such as "5.1" are left untouched).
private fun stripIndexNumber(label: String): String {
    val cleaned = label
        .replace(Regex("""^\s*[(\[]?\d+[)\].\-:]\s+"""), "")
        .replace(Regex("""\s*[-_#:(\[]*\s*(?<![\d.])\d+\s*[)\]]?\s*$"""), "")
        .trim()
    return cleaned.ifBlank { label.trim() }
}

private fun getTrackDisplayLabel(format: Format, defaultPrefix: String, index: Int, showIndex: Boolean = true): String {
    val raw = when {
        !format.label.isNullOrBlank() -> format.label!!
        getLanguageDisplayName(format.language) != null -> getLanguageDisplayName(format.language)!!
        !format.language.isNullOrBlank() && !format.language.equals("und", ignoreCase = true) -> format.language!!.uppercase()
        else -> return if (showIndex) "$defaultPrefix ${index + 1}" else defaultPrefix
    }
    return if (showIndex) raw else stripIndexNumber(raw)
}

@OptIn(UnstableApi::class)
private fun applyInitialPreferences(
    context: Context,
    exoPlayer: ExoPlayer,
    trackSelector: DefaultTrackSelector,
    onQualityUpdated: (String) -> Unit,
    onAudioUpdated: (String) -> Unit,
    onSubtitleUpdated: (String) -> Unit
) {
    val tracks = exoPlayer.currentTracks
    if (tracks.groups.isEmpty()) return

    // 1. Initial Quality Selection Logic (Saved Pref -> 1080p -> 720p -> 480p -> Highest)
    val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
    val savedQuality = PlayerPreferences.getPreferredQuality(context)

    data class QualityCandidate(val bitrate: Int, val label: String, val group: Tracks.Group, val index: Int)
    val qualityCandidates = mutableListOf<QualityCandidate>()

    for (group in videoGroups) {
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            val label = getVideoTrackLabel(format)
            if (label != "Video") {
                val bitrate = if (format.bitrate > 0) format.bitrate else if (format.peakBitrate > 0) format.peakBitrate else 0
                qualityCandidates.add(QualityCandidate(bitrate, label, group, i))
            }
        }
    }

    if (qualityCandidates.isNotEmpty()) {
        val targetQuality = qualityCandidates.firstOrNull { it.label.equals(savedQuality, ignoreCase = true) }
            ?: qualityCandidates.firstOrNull { it.label.equals("1080p", ignoreCase = true) || it.bitrate == 1000000 }
            ?: qualityCandidates.firstOrNull { it.label.equals("720p", ignoreCase = true) || it.bitrate == 600000 }
            ?: qualityCandidates.firstOrNull { it.label.equals("480p", ignoreCase = true) || it.bitrate == 400000 }
            ?: qualityCandidates.maxByOrNull { it.bitrate }
            ?: qualityCandidates.firstOrNull()

        targetQuality?.let { candidate ->
            val newParams = exoPlayer.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                .addOverride(TrackSelectionOverride(candidate.group.mediaTrackGroup, candidate.index))
                .build()
            exoPlayer.trackSelectionParameters = newParams
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setOverrideForType(TrackSelectionOverride(candidate.group.mediaTrackGroup, candidate.index))
                .build()
            onQualityUpdated(candidate.label)
        }
    }

    // 2. Initial Audio Selection Logic (Saved Pref -> Hindi -> English -> Top/First)
    val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val savedAudio = PlayerPreferences.getPreferredAudio(context)

    data class AudioCandidate(val label: String, val langCode: String?, val displayLang: String?, val group: Tracks.Group, val index: Int)
    val audioCandidates = mutableListOf<AudioCandidate>()

    for (group in audioGroups) {
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            val label = getTrackDisplayLabel(format, "Audio", i, showIndex = false)
            val langCode = format.language
            val displayLang = getLanguageDisplayName(format.language)
            audioCandidates.add(AudioCandidate(label, langCode, displayLang, group, i))
        }
    }

    if (audioCandidates.isNotEmpty()) {
        val targetAudio = audioCandidates.firstOrNull { candidate ->
            savedAudio != null && (
                    candidate.label.equals(savedAudio, ignoreCase = true) ||
                            candidate.langCode.equals(savedAudio, ignoreCase = true) ||
                            candidate.displayLang.equals(savedAudio, ignoreCase = true)
                    )
        }
            ?: audioCandidates.firstOrNull { candidate ->
                candidate.label.contains("Hindi", ignoreCase = true) ||
                        candidate.langCode.equals("hi", ignoreCase = true) ||
                        candidate.langCode.equals("hin", ignoreCase = true) ||
                        candidate.displayLang.equals("Hindi", ignoreCase = true)
            }
            ?: audioCandidates.firstOrNull { candidate ->
                candidate.label.contains("English", ignoreCase = true) ||
                        candidate.langCode.equals("en", ignoreCase = true) ||
                        candidate.langCode.equals("eng", ignoreCase = true) ||
                        candidate.displayLang.equals("English", ignoreCase = true)
            }
            ?: audioCandidates.firstOrNull()

        targetAudio?.let { candidate ->
            val newParams = exoPlayer.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                .addOverride(TrackSelectionOverride(candidate.group.mediaTrackGroup, candidate.index))
                .build()
            exoPlayer.trackSelectionParameters = newParams
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setOverrideForType(TrackSelectionOverride(candidate.group.mediaTrackGroup, candidate.index))
                .build()
            onAudioUpdated(candidate.label)
        }
    }

    // 3. Initial Subtitle Selection Logic (Saved Pref -> Default to "Off")
    val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val savedSubtitle = PlayerPreferences.getPreferredSubtitle(context)

    if (savedSubtitle != null && !savedSubtitle.equals("Off", ignoreCase = true) && textGroups.isNotEmpty()) {
        data class TextCandidate(val label: String, val langCode: String?, val displayLang: String?, val group: Tracks.Group, val index: Int)
        val textCandidates = mutableListOf<TextCandidate>()
        for (group in textGroups) {
            for (i in 0 until group.length) {
                val format = group.getTrackFormat(i)
                val label = getTrackDisplayLabel(format, "Subtitle", i)
                val langCode = format.language
                val displayLang = getLanguageDisplayName(format.language)
                textCandidates.add(TextCandidate(label, langCode, displayLang, group, i))
            }
        }
        val targetSub = textCandidates.firstOrNull { candidate ->
            candidate.label.equals(savedSubtitle, ignoreCase = true) ||
                    candidate.langCode.equals(savedSubtitle, ignoreCase = true) ||
                    candidate.displayLang.equals(savedSubtitle, ignoreCase = true)
        }
        if (targetSub != null) {
            val newParams = exoPlayer.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .addOverride(TrackSelectionOverride(targetSub.group.mediaTrackGroup, targetSub.index))
                .build()
            exoPlayer.trackSelectionParameters = newParams
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(TrackSelectionOverride(targetSub.group.mediaTrackGroup, targetSub.index))
                .build()
            onSubtitleUpdated(targetSub.label)
        } else {
            val newParams = exoPlayer.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .build()
            exoPlayer.trackSelectionParameters = newParams
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .build()
            onSubtitleUpdated("Off")
        }
    } else {
        val newParams = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        exoPlayer.trackSelectionParameters = newParams
        trackSelector.parameters = trackSelector.buildUponParameters()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        onSubtitleUpdated("Off")
    }
}

private fun getVideoTrackLabel(format: Format): String {
    return if (format.width > 0 || format.height > 0) {
        val bitrate = if (format.bitrate != Format.NO_VALUE && format.bitrate > 0) {
            format.bitrate
        } else if (format.peakBitrate != Format.NO_VALUE && format.peakBitrate > 0) {
            format.peakBitrate
        } else {
            0
        }

        when (bitrate) {
            1000000 -> "1080p"
            600000 -> "720p"
            400000 -> "480p"
            else -> {
                if (bitrate > 0) {
                    "${bitrate}p"
                } else if (format.height > 0) {
                    "${format.height}p"
                } else {
                    "Video"
                }
            }
        }
    } else {
        "Video"
    }
}

@OptIn(UnstableApi::class)
private fun getQualityOptions(
    context: Context,
    exoPlayer: ExoPlayer,
    trackSelector: DefaultTrackSelector,
    onLabelUpdated: (String) -> Unit
): List<TrackOption> {
    val options = mutableListOf<TrackOption>()
    val tracks = exoPlayer.currentTracks
    val videoGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }

    data class VideoTrackItem(
        val label: String,
        val bitrate: Int,
        val group: Tracks.Group,
        val index: Int,
        val isSelected: Boolean
    )

    val items = mutableListOf<VideoTrackItem>()
    for (group in videoGroups) {
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            val label = getVideoTrackLabel(format)
            if (label != "Video") {
                val bitrate = if (format.bitrate > 0) format.bitrate else if (format.peakBitrate > 0) format.peakBitrate else 0
                val isSelected = group.isTrackSelected(i)
                items.add(VideoTrackItem(label, bitrate, group, i, isSelected))
            }
        }
    }

    val sortedItems = items.sortedByDescending { it.bitrate }.distinctBy { it.label }

    for (item in sortedItems) {
        options.add(
            TrackOption(
                id = "${item.bitrate}_${item.label}",
                label = item.label,
                isSelected = item.isSelected,
                onSelect = {
                    val newParams = exoPlayer.trackSelectionParameters.buildUpon()
                        .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                        .addOverride(TrackSelectionOverride(item.group.mediaTrackGroup, item.index))
                        .build()
                    exoPlayer.trackSelectionParameters = newParams
                    trackSelector.parameters = trackSelector.buildUponParameters()
                        .setOverrideForType(TrackSelectionOverride(item.group.mediaTrackGroup, item.index))
                        .build()
                    onLabelUpdated(item.label)
                    PlayerPreferences.savePreferredQuality(context, item.label)
                }
            )
        )
    }

    if (options.isEmpty()) {
        listOf("1080p", "720p", "480p").forEach { res ->
            options.add(
                TrackOption(
                    id = res,
                    label = res,
                    isSelected = res == "1080p",
                    onSelect = {
                        onLabelUpdated(res)
                        PlayerPreferences.savePreferredQuality(context, res)
                    }
                )
            )
        }
    }

    return options
}

@OptIn(UnstableApi::class)
private fun getSubtitleOptions(
    context: Context,
    exoPlayer: ExoPlayer,
    trackSelector: DefaultTrackSelector,
    onLabelUpdated: (String) -> Unit
): List<TrackOption> {
    val options = mutableListOf<TrackOption>()
    val tracks = exoPlayer.currentTracks
    val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val isDisabled = exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)

    options.add(
        TrackOption(
            id = "off",
            label = "Off",
            isSelected = isDisabled,
            onSelect = {
                val newParams = exoPlayer.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .build()
                exoPlayer.trackSelectionParameters = newParams
                trackSelector.parameters = trackSelector.buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .build()
                onLabelUpdated("Off")
                PlayerPreferences.savePreferredSubtitle(context, "Off")
            }
        )
    )

    for ((groupIndex, group) in textGroups.withIndex()) {
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            val label = getTrackDisplayLabel(format, "Subtitle", i)
            val isSelected = !isDisabled && group.isTrackSelected(i)
            val trackGroup = group.mediaTrackGroup
            options.add(
                TrackOption(
                    id = "sub_${groupIndex}_$i",
                    label = label,
                    isSelected = isSelected,
                    onSelect = {
                        val newParams = exoPlayer.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .addOverride(TrackSelectionOverride(trackGroup, i))
                            .build()
                        exoPlayer.trackSelectionParameters = newParams
                        trackSelector.parameters = trackSelector.buildUponParameters()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(trackGroup, i))
                            .build()
                        onLabelUpdated(label)
                        PlayerPreferences.savePreferredSubtitle(context, label)
                    }
                )
            )
        }
    }

    return options
}

@OptIn(UnstableApi::class)
private fun getAudioOptions(
    context: Context,
    exoPlayer: ExoPlayer,
    trackSelector: DefaultTrackSelector,
    onLabelUpdated: (String) -> Unit
): List<TrackOption> {
    val options = mutableListOf<TrackOption>()
    val tracks = exoPlayer.currentTracks
    val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }

    for ((groupIndex, group) in audioGroups.withIndex()) {
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            val label = getTrackDisplayLabel(format, "Audio", i, showIndex = false)
            val isSelected = group.isTrackSelected(i)
            val trackGroup = group.mediaTrackGroup
            options.add(
                TrackOption(
                    id = "audio_${groupIndex}_$i",
                    label = label,
                    isSelected = isSelected,
                    onSelect = {
                        val newParams = exoPlayer.trackSelectionParameters.buildUpon()
                            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                            .addOverride(TrackSelectionOverride(trackGroup, i))
                            .build()
                        exoPlayer.trackSelectionParameters = newParams
                        trackSelector.parameters = trackSelector.buildUponParameters()
                            .setOverrideForType(TrackSelectionOverride(trackGroup, i))
                            .build()
                        onLabelUpdated(label)
                        PlayerPreferences.savePreferredAudio(context, label)
                    }
                )
            )
        }
    }

    return options
}

private fun getSpeedOptions(
    exoPlayer: ExoPlayer,
    currentSpeed: String,
    onSpeedSelected: (String) -> Unit
): List<TrackOption> {
    val speeds = listOf(
        0.5f to "0.5x",
        0.75f to "0.75x",
        1.0f to "1.0x",
        1.25f to "1.25x",
        1.5f to "1.5x",
        2.0f to "2.0x"
    )
    return speeds.map { (speedValue, label) ->
        TrackOption(
            id = "speed_$speedValue",
            label = label,
            isSelected = (currentSpeed == label || (currentSpeed == "1.0x" && speedValue == 1.0f)),
            onSelect = {
                exoPlayer.setPlaybackSpeed(speedValue)
                onSpeedSelected(label)
            }
        )
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis.coerceAtLeast(0L) / 1000
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

private fun calculateSeekStep(holdDurationMs: Long, totalDurationMs: Long): Long {
    return when {
        // 1. Taps / Short Hold (< 0.8s): Stays at 10s (fine-grained navigation for dialogues and small skips)
        holdDurationMs < 800L -> 10_000L

        // 2. Short Hold (0.8s – 2.0s): Ramps up to 30s per tick (quickly skips intros & recaps)
        holdDurationMs < 2000L -> 30_000L

        // 3. Medium Hold (2.0s – 4.0s): Jumps 1 minute (or scaled proportionally to content length)
        holdDurationMs < 4000L -> {
            val baseStep = 60_000L // 1 minute
            if (totalDurationMs > 3_600_000L) {
                maxOf(baseStep, totalDurationMs / 120) // ~1.5 min per tick for a 3-hour movie
            } else {
                baseStep
            }
        }

        // 4. Sustained Hold (4.0s+): Dynamically scales to ~5%–8% of total duration per second
        // (~3–7 minutes per tick for a 3-hour movie, crossing 3-hour movie in ~5–6s)
        else -> {
            if (totalDurationMs > 0L) {
                val stepRatio = if (holdDurationMs < 5500L) 0.05f else 0.08f
                // Scale ~3 to ~7 min per tick for 3hr movie (180min * 0.05 / 2.5 ~ 3.6min, 180min * 0.08 / 2.0 ~ 7.2min)
                val dynamicStep = if (holdDurationMs < 5500L) {
                    maxOf(180_000L, (totalDurationMs * stepRatio / 2.5f).toLong()) // ~3–4 min
                } else {
                    maxOf(300_000L, (totalDurationMs * stepRatio / 2.0f).toLong()) // ~6–7 min
                }
                dynamicStep.coerceAtMost(600_000L) // Capped at 10 min max per tick
            } else {
                if (holdDurationMs < 5500L) 180_000L else 360_000L
            }
        }
    }
}

@Composable
private fun SeekFeedbackCard(
    visible: Boolean,
    seekDelta: Long,
    sessionId: Int,
    isKeyHeld: Boolean,
    isForward: Boolean,
    modifier: Modifier = Modifier
) {

    val textScale = remember { Animatable(1f) }

    LaunchedEffect(sessionId) {
        if (sessionId > 0) {
            textScale.snapTo(0.96f)
            textScale.animateTo(
                targetValue = 1.04f,
                animationSpec = spring(
                    dampingRatio = 0.70f,
                    stiffness = 700f
                )
            )
            textScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 100)
            )
        }
    }

    // Stream animation only while the key is held. Taps, however quick,
    // keep the single chevron.
    var fastSeeking by remember { mutableStateOf(false) }

    LaunchedEffect(seekDelta, visible, isKeyHeld) {
        fastSeeking = visible && isKeyHeld
        if (fastSeeking) {
            // Safety for a missed KeyUp: stops once repeat ticks stop.
            delay(600)
            fastSeeking = false
        }
    }

    // Every tap sends a fresh chevron sliding in over the center one.
    // Replaying the same incoming layer each tap keeps it identical and
    // reliable no matter how many taps pile up.
    val incoming = remember { Animatable(1f) }
    LaunchedEffect(seekDelta, visible) {
        if (visible) {
            // A new tap restarts from behind. During fast seek, just finish
            // the running slide so it never freezes half way.
            if (!fastSeeking) incoming.snapTo(0f)
            incoming.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
        }
    }

    // Crossfade between stack mode and stream mode, never a hard switch.
    val fastBlend by animateFloatAsState(
        targetValue = if (fastSeeking) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (fastSeeking) 160 else 220,
            easing = FastOutSlowInEasing
        ),
        label = "seekFastBlend"
    )

    // Fast stream clock: runs while fast seeking and until the crossfade
    // has fully faded out, then does zero frame work.
    val flow = remember { Animatable(0f) }
    val streaming by remember { derivedStateOf { fastSeeking || fastBlend > 0f } }
    LaunchedEffect(streaming) {
        if (streaming) {
            // Always loop the full 0..1 range, not from where it last stopped.
            flow.snapTo(0f)
            flow.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 560, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        }
    }

    // Keep the last value on screen while the card animates out.
    val lastShownDelta = remember { LongArray(1) }
    if (visible) lastShownDelta[0] = seekDelta

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.94f,
                    animationSpec = tween(170, easing = FastOutSlowInEasing)
                ) +
                slideInHorizontally(
                    initialOffsetX = { if (isForward) 24 else -24 },
                    animationSpec = tween(170, easing = FastOutSlowInEasing)
                ),
        exit = fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                scaleOut(
                    targetScale = 0.96f,
                    animationSpec = tween(130, easing = FastOutSlowInEasing)
                ) +
                slideOutHorizontally(
                    targetOffsetX = { if (isForward) 24 else -24 },
                    animationSpec = tween(130, easing = FastOutSlowInEasing)
                ),
        modifier = modifier
    ) {
        // Inset from the screen edge so the badge floats over the video
        // instead of sticking to the bezel.
        Box(
            modifier = Modifier.padding(
                start = if (isForward) 0.dp else 56.dp,
                end = if (isForward) 56.dp else 0.dp
            )
        ) {
            // Fixed-size invisible box: nothing shifts while delta climbs.
            Box(
                modifier = Modifier
                    .width(144.dp)
                    .height(80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Chevron stack/stream in a fixed slot. All animation
                    // is alpha/translation/scale inside graphicsLayer
                    // (draw phase), so it never recomposes or moves
                    // layout -- smooth and reliable on any TV.
                    Box(
                        modifier = Modifier
                            .width(76.dp)
                            .height(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SeekChevrons(
                            isForward = isForward,
                            incoming = { incoming.value },
                            flowPhase = { flow.value },
                            fastBlend = { fastBlend }
                        )
                    }

                    Text(
                        text = formatSeekDelta(lastShownDelta[0]),
                        // Tabular figures keep digits still; the soft shadow
                        // keeps white text readable over bright scenes.
                        style = TextStyle(
                            fontFeatureSettings = "tnum",
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.85f),
                                offset = Offset(0f, 2f),
                                blurRadius = 8f
                            )
                        ),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontFamily = NetflixSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.graphicsLayer {
                            scaleX = textScale.value
                            scaleY = textScale.value
                        }
                    )
                }
            }
        }
    }
}

// Seek badge chevrons: one STATIC chevron at the center that never
// animates, plus incoming chevrons that slide in from behind (left for
// forward, right for backward) and land exactly on top of it.
//  - Tap mode: layer A is the fresh chevron each tap sends in.
//  - Stream mode (fast hold seek): layers A and B take turns arriving,
//    so chevrons keep merging into the center one continuously.
// fastBlend crossfades layer A between the modes and fades layer B in,
// so switching never jumps. An incoming chevron is identical to the
// center one, so the moment it lands (or resets behind, invisible) there
// is no visual pop. All animation is read inside graphicsLayer (draw
// phase): no recomposition, no layout work -- efficient on any TV.
@Composable
private fun SeekChevrons(
    isForward: Boolean,
    incoming: () -> Float,
    flowPhase: () -> Float,
    fastBlend: () -> Float
) {
    val direction = if (isForward) 1f else -1f
    val icon = if (isForward) {
        Icons.Default.KeyboardArrowRight
    } else {
        Icons.Default.KeyboardArrowLeft
    }

    // Static center chevron: shadow + main, no animation at all.
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.Black.copy(alpha = 0.55f),
        modifier = Modifier
            .offset(y = 2.dp)
            .size(38.dp)
    )
    Icon(
        imageVector = icon,
        contentDescription = if (isForward) "Fast Forward" else "Rewind",
        tint = Color.White,
        modifier = Modifier.size(38.dp)
    )

    // Incoming chevrons sliding over the center one.
    for (layer in 0..1) {
        // Drop shadow copy just below the incoming chevron.
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier
                .offset(y = 2.dp)
                .size(38.dp)
                .graphicsLayer {
                    // Single icon: apply alpha directly, no offscreen buffer.
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    val blend = fastBlend()
                    // Stream: arrive from behind, ease out into the center.
                    val phase = ((flowPhase() + layer * 0.5f) % 1f + 1f) % 1f
                    val eased = 1f - (1f - phase) * (1f - phase)
                    val streamX = -direction * (1f - eased) * 38f
                    val streamAlpha = (phase / 0.35f).coerceAtMost(1f)
                    // Tap: layer A slides in per tap; layer B stays hidden.
                    val tap = incoming()
                    val tapX = -direction * (1f - tap) * 34f
                    val tapAlpha = if (layer == 0) {
                        (tap * 1.6f).coerceAtMost(1f)
                    } else {
                        0f
                    }
                    translationX = (tapX * (1f - blend) + streamX * blend).dp.toPx()
                    alpha = tapAlpha * (1f - blend) + streamAlpha * blend
                    val s = (0.90f + 0.10f * tap) * (1f - blend) + blend
                    scaleX = s
                    scaleY = s
                }
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(38.dp)
                .graphicsLayer {
                    // Single icon: apply alpha directly, no offscreen buffer.
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    val blend = fastBlend()
                    val phase = ((flowPhase() + layer * 0.5f) % 1f + 1f) % 1f
                    val eased = 1f - (1f - phase) * (1f - phase)
                    val streamX = -direction * (1f - eased) * 38f
                    val streamAlpha = (phase / 0.35f).coerceAtMost(1f)
                    val tap = incoming()
                    val tapX = -direction * (1f - tap) * 34f
                    val tapAlpha = if (layer == 0) {
                        (tap * 1.6f).coerceAtMost(1f)
                    } else {
                        0f
                    }
                    translationX = (tapX * (1f - blend) + streamX * blend).dp.toPx()
                    alpha = tapAlpha * (1f - blend) + streamAlpha * blend
                    val s = (0.90f + 0.10f * tap) * (1f - blend) + blend
                    scaleX = s
                    scaleY = s
                }
        )
    }
}

private fun formatSeekDelta(millis: Long): String {
    val sign = if (millis >= 0) "+" else "-"
    val absSeconds = kotlin.math.abs(millis) / 1000
    val hours = absSeconds / 3600
    val minutes = (absSeconds % 3600) / 60
    val seconds = absSeconds % 60
    // Sub-units are zero-padded so the text length never changes while
    // seeking ("+2m 00s" -> "+2m 10s", not "+2m 0s" -> "+2m 10s").
    // Fixed-length text + tabular figures = digits update in place,
    // the way professional OTT seek badges behave.
    return when {
        hours > 0 -> "$sign${hours}h ${minutes.toString().padStart(2, '0')}m ${seconds.toString().padStart(2, '0')}s"
        minutes > 0 -> "$sign${minutes}m ${seconds.toString().padStart(2, '0')}s"
        else -> "$sign${seconds}s"
    }
}

private fun getSubtitleTextColor(colorName: String): Int {
    return when (colorName.lowercase()) {
        "yellow" -> android.graphics.Color.YELLOW
        "green" -> android.graphics.Color.parseColor("#00E676")
        "purple" -> android.graphics.Color.parseColor("#BA68C8")
        "cyan" -> android.graphics.Color.CYAN
        else -> android.graphics.Color.WHITE
    }
}

private fun getSubtitleBgColor(colorName: String, opacity: Float): Int {
    val alpha = (opacity.coerceIn(0f, 1f) * 255).toInt()
    if (alpha <= 0) return android.graphics.Color.TRANSPARENT
    val baseColor = when (colorName.lowercase()) {
        "white" -> android.graphics.Color.WHITE
        "dark gray" -> android.graphics.Color.parseColor("#2B2B2B")
        "navy blue", "navy", "dark blue" -> android.graphics.Color.parseColor("#0D1B2A")
        else -> android.graphics.Color.BLACK
    }
    return android.graphics.Color.argb(
        alpha,
        android.graphics.Color.red(baseColor),
        android.graphics.Color.green(baseColor),
        android.graphics.Color.blue(baseColor)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SubtitleSettingsContent(
    selectedColorName: String,
    selectedBgColorName: String,
    selectedBgOpacity: Float,
    selectedSizeSp: Float,
    selectedSpacing: Float,
    selectedDelayMs: Long,
    firstOptionFocusRequester: FocusRequester,
    onFocusGained: () -> Unit,
    onColorChanged: (String) -> Unit,
    onBgColorChanged: (String) -> Unit,
    onBgOpacityChanged: (Float) -> Unit,
    onSizeChanged: (Float) -> Unit,
    onSpacingChanged: (Float) -> Unit,
    onDelayChanged: (Long) -> Unit
) {
    data class SubtitleColorItem(val name: String, val color: Color)
    val colorItems = remember {
        listOf(
            SubtitleColorItem("White", Color(0xFFFFFFFF)),
            SubtitleColorItem("Yellow", Color(0xFFFFEB3B)),
            SubtitleColorItem("Green", Color(0xFF00E676)),
            SubtitleColorItem("Purple", Color(0xFFBA68C8)),
            SubtitleColorItem("Cyan", Color(0xFF00E5FF))
        )
    }

    val bgColorItems = remember {
        listOf(
            SubtitleColorItem("Black", Color(0xFF000000)),
            SubtitleColorItem("White", Color(0xFFFFFFFF)),
            SubtitleColorItem("Dark Gray", Color(0xFF2B2B2B)),
            SubtitleColorItem("Navy Blue", Color(0xFF0D1B2A))
        )
    }

    data class SubtitleOpacityItem(val label: String, val opacity: Float)
    val opacityItems = remember {
        listOf(
            SubtitleOpacityItem("0", 0.0f),
            SubtitleOpacityItem("0.25", 0.25f),
            SubtitleOpacityItem("0.5", 0.5f),
            SubtitleOpacityItem("0.75", 0.75f),
            SubtitleOpacityItem("1", 1.0f)
        )
    }

    data class SubtitleSizeItem(val label: String, val size: Float)
    val sizeItems = remember {
        listOf(
            SubtitleSizeItem("18px", 18f),
            SubtitleSizeItem("22px", 22f),
            SubtitleSizeItem("26px", 26f),
            SubtitleSizeItem("30px", 30f),
            SubtitleSizeItem("34px", 34f)
        )
    }

    data class SubtitleSpacingItem(val label: String, val spacing: Float)
    val spacingItems = remember {
        listOf(
            SubtitleSpacingItem("0", 0f),
            SubtitleSpacingItem("20", 20f),
            SubtitleSpacingItem("40", 40f),
            SubtitleSpacingItem("60", 60f),
            SubtitleSpacingItem("80", 80f),
            SubtitleSpacingItem("100", 100f)
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Subtitle Style & Timing",
            color = Color.White,
            fontSize = 16.sp,
            fontFamily = NetflixSansFontFamily,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        CompositionLocalProvider(LocalBringIntoViewSpec provides CenterBringIntoViewSpec) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
//                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Section 6: Subtitle Timing
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Timing:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        SubtitleSmallOptionPill(
                            label = "-0.5s",
                            isSelected = false,
                            onFocusGained = onFocusGained,
                            focusRequester = firstOptionFocusRequester,
                            isFirst = true,
                            onClick = {
                                onDelayChanged((selectedDelayMs - 500L).coerceAtLeast(-10_000L))
                            }
                        )
                        Text(
                            text = when {
                                selectedDelayMs == 0L -> "0.0s"
                                selectedDelayMs > 0L -> String.format(
                                    Locale.US, "+%.1fs", selectedDelayMs / 1000f
                                )
                                else -> String.format(
                                    Locale.US, "%.1fs", selectedDelayMs / 1000f
                                )
                            },
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 44.dp)
                        )
                        SubtitleSmallOptionPill(
                            label = "+0.5s",
                            isSelected = false,
                            onFocusGained = onFocusGained,
                            onClick = {
                                onDelayChanged((selectedDelayMs + 500L).coerceAtMost(10_000L))
                            }
                        )
                        SubtitleSmallOptionPill(
                            label = "Reset",
                            isSelected = selectedDelayMs == 0L,
                            isLast = false,
                            onFocusGained = onFocusGained,
                            onClick = { onDelayChanged(0L) }
                        )
                    }
                }

                // Section 1: Color (Text Color)
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Color:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        colorItems.forEachIndexed { index, item ->
                            ColorOptionPill(
                                name = item.name,
                                color = item.color,
                                isSelected = selectedColorName.equals(item.name, ignoreCase = true),
                                onFocusGained = onFocusGained,
                                onSelect = { onColorChanged(item.name) }
                            )
                        }
                    }
                }

                // Section 2: Background Color
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Bg Color:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        bgColorItems.forEach { item ->
                            ColorOptionPill(
                                name = item.name,
                                color = item.color,
                                isSelected = selectedBgColorName.equals(item.name, ignoreCase = true),
                                onFocusGained = onFocusGained,
                                onSelect = { onBgColorChanged(item.name) }
                            )
                        }
                    }
                }

                // Section 3: Background Opacity
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Opacity:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        opacityItems.forEach { item ->
                            SubtitleSmallOptionPill(
                                label = item.label,
                                isSelected = kotlin.math.abs(selectedBgOpacity - item.opacity) < 0.05f,
                                onFocusGained = onFocusGained,
                                onClick = { onBgOpacityChanged(item.opacity) }
                            )
                        }
                    }
                }

                // Section 4: Font Size
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Size:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        sizeItems.forEach { item ->
                            SubtitleSmallOptionPill(
                                label = item.label,
                                isSelected = kotlin.math.abs(selectedSizeSp - item.size) < 0.5f,
                                onFocusGained = onFocusGained,
                                onClick = { onSizeChanged(item.size) }
                            )
                        }
                    }
                }

                // Section 5: Bottom Margin
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Bottom Margin:",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        spacingItems.forEachIndexed { index, item ->
                            SubtitleSmallOptionPill(
                                label = item.label,
                                isSelected = kotlin.math.abs(selectedSpacing - item.spacing) < 0.5f,
                                onFocusGained = onFocusGained,
                                isLast = index == spacingItems.lastIndex,
                                onClick = { onSpacingChanged(item.spacing) }
                            )
                        }
                    }
                }

            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ColorOptionPill(
    name: String,
    color: Color,
    isSelected: Boolean,
    focusRequester: FocusRequester? = null,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onFocusGained: () -> Unit,
    onSelect: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocusGained()
            }
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isFocused -> Color.White
                    isSelected -> Color(0xFFE50914).copy(alpha = 0.3f)
                    else -> Color.White.copy(alpha = 0.1f)
                }
            )
            .border(
                width = if (isFocused) 2.dp else if (isSelected) 1.5.dp else 1.dp,
                color = when {
                    isFocused -> Color.White
                    isSelected -> Color(0xFFE50914)
                    else -> Color.White.copy(alpha = 0.2f)
                },
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onSelect() }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    if (isFirst && event.key == Key.DirectionLeft) {
                        return@onPreviewKeyEvent true
                    }
                    if (isLast && event.key == Key.DirectionRight) {
                        return@onPreviewKeyEvent true
                    }
                    if (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        onSelect()
                        return@onPreviewKeyEvent true
                    }
                }
                false
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(13.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, if (isFocused) Color.Black.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.6f), CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = name,
            color = if (isFocused) Color.Black else if (isSelected) Color.White else Color.White.copy(alpha = 0.9f),
            fontSize = 12.sp,
            fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
 * Sweep-gradient ring spinner with a solid rounded leading edge and fading tail.
 */
@Composable
private fun NetflixLoader(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFE50914),
    indicatorSize: Dp = 52.dp,
    strokeWidth: Dp = 4.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "netflix_loader")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "netflix_loader_rotation"
    )
    val sweepBrush = remember(color) {
        val transparentColor = color.copy(alpha = 0f)
        Brush.sweepGradient(
            0.000f to transparentColor,
            0.125f to transparentColor,
            0.220f to color.copy(alpha = 0.10f),
            0.350f to color.copy(alpha = 0.28f),
            0.500f to color.copy(alpha = 0.52f),
            0.680f to color.copy(alpha = 0.80f),
            0.800f to color.copy(alpha = 0.96f),
            0.875f to color,
            0.940f to color,
            0.970f to transparentColor,
            1.000f to transparentColor
        )
    }

    Canvas(modifier = modifier.size(indicatorSize)) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        rotate(degrees = rotation, pivot = center) {
            drawArc(
                brush = sweepBrush,
                startAngle = 45f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokePx, size.height - strokePx),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun SubtitleSmallOptionPill(
    label: String,
    isSelected: Boolean,
    focusRequester: FocusRequester? = null,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onFocusGained: () -> Unit,
    onClick: () -> Unit
) {
    OptionContentPill(
        label = label,
        isSelected = isSelected,
        focusRequester = focusRequester,
        isFirst = isFirst,
        isLast = isLast,
        onFocusGained = onFocusGained,
        onClick = onClick
    )
}