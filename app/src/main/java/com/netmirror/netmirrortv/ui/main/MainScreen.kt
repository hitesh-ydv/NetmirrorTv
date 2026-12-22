package com.netmirror.netmirrortv.ui.main

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.netmirror.netmirrortv.navigation.Routes
import com.netmirror.netmirrortv.ui.components.AppModalNavigationDrawer
import com.netmirror.netmirrortv.ui.home.HomeScreen
import com.netmirror.netmirrortv.ui.home.HomeViewModel
import com.netmirror.netmirrortv.ui.ott.OttScreen
import com.netmirror.netmirrortv.ui.search.SearchScreen
import com.netmirror.netmirrortv.utils.TvFocusManager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.netmirror.netmirrortv.datastore.AppPreferences
import com.netmirror.netmirrortv.model.UpdateMessageResponse
import com.netmirror.netmirrortv.network.ApiClient
import com.netmirror.netmirrortv.network.BaseUrlProvider
import com.netmirror.netmirrortv.ui.components.AccountDialog
import com.netmirror.netmirrortv.ui.components.AppToast
import com.netmirror.netmirrortv.ui.components.NavbarViewModel
import com.netmirror.netmirrortv.ui.components.UpdateDialog
import com.netmirror.netmirrortv.util.TokenStore
import com.netmirror.netmirrortv.utils.AppSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * True while MainScreen is the visible screen. False while Details / Player (or any
 * other full-screen destination) is drawn on top of the kept-alive MainScreen.
 * Use it to pause auto-scroll, trailers, banners, etc.
 */
val LocalMainScreenActive = compositionLocalOf { true }

/**
 * A LifecycleOwner that mirrors the real one but is capped at CREATED while MainScreen
 * is covered. Dropping to CREATED fires ON_STOP, which detaches MainScreen's inner NavHost
 * PredictiveBackHandler and drawer BackHandler from OnBackPressedDispatcher while Details /
 * Player is on top (so Back goes straight to the outer NavHost), while keeping MainScreen
 * alive in composition. When MainScreen becomes active again it returns to RESUMED, firing
 * ON_RESUME so Home / Search / OTT focus restore runs again.
 */
private class GatedLifecycleOwner : LifecycleOwner {
    val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
}

@Composable
private fun rememberGatedLifecycleOwner(isActive: Boolean): LifecycleOwner {
    val parent = LocalLifecycleOwner.current
    val owner = remember { GatedLifecycleOwner() }
    var parentState by remember { mutableStateOf(parent.lifecycle.currentState) }

    DisposableEffect(parent) {
        val observer = LifecycleEventObserver { _, _ ->
            parentState = parent.lifecycle.currentState
        }
        parent.lifecycle.addObserver(observer)
        onDispose { parent.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(owner) {
        onDispose { owner.registry.currentState = Lifecycle.State.DESTROYED }
    }

    val target =
        if (!isActive && parentState.isAtLeast(Lifecycle.State.STARTED)) Lifecycle.State.CREATED
        else parentState

    SideEffect {
        if (owner.registry.currentState != Lifecycle.State.DESTROYED) {
            owner.registry.currentState = target
        }
    }
    return owner
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MainScreen(
    appNavController: NavHostController,
    isActive: Boolean = true
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isActiveState by rememberUpdatedState(isActive)
    var isRedirectingToOtp by remember { mutableStateOf(false) }

    fun checkTokenAndNavigate() {
        if (isRedirectingToOtp) return
        val hasToken = !TokenStore.getUserToken(context).isNullOrBlank()
        if (!hasToken) {
            isRedirectingToOtp = true
            val baseUrl = BaseUrlProvider.getBaseUrl()
            appNavController.navigate(Routes.otp(baseUrl)) {
                popUpTo(Routes.MAIN) { inclusive = true }
            }
        }
    }

    LaunchedEffect(Unit) {
        checkTokenAndNavigate()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                checkTokenAndNavigate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (isRedirectingToOtp) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        )
        return
    }

    val gatedLifecycleOwner = rememberGatedLifecycleOwner(isActive)

    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()

    val homeViewModel: HomeViewModel = viewModel()
    val homeError by homeViewModel.error.collectAsState()

    val navbarViewModel: NavbarViewModel = viewModel()
    val navbar by navbarViewModel.navbar.collectAsState()

    var showAccountDialog by remember { mutableStateOf(false) }
    var wasAccountDialogOpened by remember { mutableStateOf(false) }

    var updateDialogData by remember { mutableStateOf<UpdateMessageResponse?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(showUpdateDialog) {
        TvFocusManager.isUpdateDialogOpen = showUpdateDialog
    }

    suspend fun checkUpdate() {
        if (!isActiveState || AppSession.hasShownUpdateDialog) return

        val prefs = AppPreferences(context)
        val apiVer = AppSession.currentApiVersion().ifBlank { prefs.getApiVersion() }.trim()
        val appVer = AppSession.currentAppVersion().ifBlank { prefs.getAppVersion() }.trim()

        if (apiVer.isNotBlank() && appVer.isNotBlank() && apiVer != appVer) {
            try {
                val baseUrl = BaseUrlProvider.getBaseUrl().ifBlank { prefs.getBaseUrl() }
                if (baseUrl.isNotBlank()) {
                    val response = ApiClient.create(baseUrl).getUpdateMessage()
                    if (response.isSuccessful && response.body() != null) {
                        AppSession.cachedUpdateData = response.body()
                        updateDialogData = response.body()
                        showUpdateDialog = true
                    } else if (AppSession.cachedUpdateData != null) {
                        updateDialogData = AppSession.cachedUpdateData
                        showUpdateDialog = true
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (AppSession.cachedUpdateData != null) {
                    updateDialogData = AppSession.cachedUpdateData
                    showUpdateDialog = true
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        checkUpdate()
    }

    LaunchedEffect(Unit) {
        AppSession.updateCheckTrigger.collect {
            checkUpdate()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val currentRouteState by rememberUpdatedState(currentRoute)

    var selectedIndex by rememberSaveable {
        mutableIntStateOf(0)
    }

    LaunchedEffect(currentRoute) {
        TvFocusManager.activeScreen = when (currentRoute) {
            Routes.SEARCH -> TvFocusManager.ScreenTab.SEARCH
            Routes.OTT -> TvFocusManager.ScreenTab.OTT
            else -> TvFocusManager.ScreenTab.HOME
        }
        if (currentRoute == Routes.HOME && selectedIndex !in listOf(0, 2, 3)) {
            selectedIndex = when (homeViewModel.page.value) {
                "show" -> 2
                "movie" -> 3
                else -> 0
            }
        }
    }

    val onSelectTab: (Int) -> Unit = remember(navController, homeViewModel) {
        { index ->
            val routeNow = currentRouteState
            selectedIndex = index

            fun selectHomePage(targetPage: String) {
                TvFocusManager.activeScreen = TvFocusManager.ScreenTab.HOME
                if (homeViewModel.page.value != targetPage) {
                    TvFocusManager.clearHomeFocusState()
                    homeViewModel.loadHome(targetPage)
                } else if (routeNow != Routes.HOME) {
                    TvFocusManager.currentScreenContentRequester = null
                    TvFocusManager.lastFocusedSearchCardId = null
                    if (TvFocusManager.lastFocusedHomeCardId == null && !TvFocusManager.isCarouselLastFocused) {
                        TvFocusManager.lastFocusedContentRequester = null
                    }
                }

                if (routeNow != Routes.HOME) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            when (index) {
                // Home
                0 -> selectHomePage("all")

                // TV Shows
                2 -> selectHomePage("show")

                // Movies
                3 -> selectHomePage("movie")

                // Search
                1 -> {
                    TvFocusManager.activeScreen = TvFocusManager.ScreenTab.SEARCH
                    TvFocusManager.lastFocusedSearchCardId = null
                    TvFocusManager.searchLastCardRequester = null
                    if (routeNow != Routes.SEARCH) {
                        TvFocusManager.currentScreenContentRequester = null
                        navController.navigate(Routes.SEARCH) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }

                // OTT
                4 -> {
                    TvFocusManager.activeScreen = TvFocusManager.ScreenTab.OTT
                    if (routeNow != Routes.OTT) {
                        TvFocusManager.currentScreenContentRequester = null
                        navController.navigate(Routes.OTT) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            }
            // Selecting a section always lands focus in its content (Netflix
            // style), verified and retried until the screen is ready -- this
            // covers drawer clicks and the OTT card -> Home jump alike.
            TvFocusManager.requestContentFocus()
        }
    }

    val onAccountClick: () -> Unit = remember { { showAccountDialog = true } }
    val blockMainFocus by rememberUpdatedState(showUpdateDialog || !isActive)
    val focusManager = LocalFocusManager.current
    var mainBoxHasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(blockMainFocus, mainBoxHasFocus) {
        if (blockMainFocus && mainBoxHasFocus) {
            focusManager.clearFocus()
        }
    }

    CompositionLocalProvider(
        LocalLifecycleOwner provides gatedLifecycleOwner,
        LocalMainScreenActive provides isActive
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // While the update dialog is open, or Details/Player is on top, NOTHING here can take focus.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onFocusChanged { mainBoxHasFocus = it.hasFocus }
                    .focusProperties {
                        if (blockMainFocus) {
                            canFocus = false
                            onEnter = { cancelFocusChange() }
                        }
                    }
                    .focusGroup()
            ) {
                AppModalNavigationDrawer(
                    selectedIndex = selectedIndex,
                    onItemSelected = onSelectTab,
                    onAccountClick = onAccountClick,
                    isAccountDialogOpen = showAccountDialog
                ) {
                    // Probe: tells the verified transfer engine when content
                    // really holds focus (hasFocus propagates up from the
                    // focused carousel/card/field inside the NavHost).
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onFocusChanged { TvFocusManager.isContentFocused = it.hasFocus }
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    viewModel = homeViewModel,
                                    appNavController = appNavController,
                                )
                            }

                            composable(Routes.SEARCH) {
                                SearchScreen(appNavController = appNavController)
                            }

                            composable(Routes.OTT) {
                                OttScreen(
                                    onNavigateToHome = {
                                        TvFocusManager.clearHomeFocusState()
                                        onSelectTab(0)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // This toast sits outside the NavHost, so it has to follow the current tab itself.
            var homeToastDismissed by remember(homeError) { mutableStateOf(false) }

            // Leaving Home closes it for good, so it does not come back on return.
            LaunchedEffect(currentRoute) {
                if (currentRoute != Routes.HOME && homeError != null) {
                    homeToastDismissed = true
                }
            }

            if (homeError != null && currentRoute == Routes.HOME && !homeToastDismissed) {
                AppToast(
                    title = "Network Error",
                    message = "Main Page Loading Fail, Retry after some times.",
                    durationMs = 30000L,
                    onDismiss = { homeToastDismissed = true },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                )
            }

            LaunchedEffect(showAccountDialog) {
                if (showAccountDialog) {
                    wasAccountDialogOpened = true
                } else if (wasAccountDialogOpened) {
                    repeat(12) { attempt ->
                        if (TvFocusManager.isDrawerFocused) return@LaunchedEffect
                        TvFocusManager.restoreAccountFocus()
                        delay(35L * (attempt + 1))
                    }
                }
            }

            AnimatedVisibility(
                visible = showAccountDialog,
                enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.92f, animationSpec = tween(240, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                        scaleOut(targetScale = 0.92f, animationSpec = tween(180, easing = FastOutSlowInEasing))
            ) {
                AccountDialog(
                    accLogoUrl = navbar?.acc_logo,
                    onDismiss = {
                        showAccountDialog = false
                        TvFocusManager.restoreAccountFocus()
                    }
                )
            }

            val currentUpdateData = updateDialogData
            AnimatedVisibility(
                visible = showUpdateDialog && currentUpdateData != null,
                enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.92f, animationSpec = tween(240, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                        scaleOut(targetScale = 0.92f, animationSpec = tween(180, easing = FastOutSlowInEasing))
            ) {
                if (currentUpdateData != null) {
                    UpdateDialog(
                        updateData = currentUpdateData,
                        onDismiss = {
                            AppSession.hasShownUpdateDialog = true
                            showUpdateDialog = false
                            TvFocusManager.isUpdateDialogOpen = false
                            coroutineScope.launch {
                                repeat(16) { attempt ->
                                    if (TvFocusManager.isContentFocused) return@launch
                                    TvFocusManager.focusCarouselDirectly() ||
                                            TvFocusManager.moveFocusToContent()
                                    delay(35L * (attempt + 1))
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}