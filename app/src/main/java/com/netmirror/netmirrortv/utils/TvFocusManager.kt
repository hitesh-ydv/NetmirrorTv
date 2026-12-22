package com.netmirror.netmirrortv.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester

object TvFocusManager {
    enum class ScreenTab { HOME, SEARCH, OTT }

    var activeScreen: ScreenTab by mutableStateOf(ScreenTab.HOME)
    var isUpdateDialogOpen: Boolean = false
    var isDrawerFocused: Boolean by mutableStateOf(false)

    // True while any element of the visible screen's content (carousel, card,
    // search field, OTT card, loading placeholder) really holds focus.
    // MainScreen feeds this from the NavHost wrapper's onFocusChanged.
    // FocusRequester.requestFocus() not throwing does NOT prove focus moved
    // (a cancelled focus change is silent), so every drawer<->content transfer
    // is verified against this flag / isDrawerFocused before it counts as done.
    var isContentFocused: Boolean by mutableStateOf(false)

    // Verified-transfer requests. Bumping a token asks the drawer composable
    // (the one place with a coroutine scope that is always composed) to run
    // the transfer loop: try the candidate chain, verify focus really landed,
    // retry until it does, the user cancels by navigating the drawer, or the
    // window runs out. This is what makes drawer -> content survive slow
    // loading screens and stale/disposed requesters instead of sticking.
    var contentFocusRequest: Int by mutableStateOf(0)
        private set
    var contentFocusCancelRequest: Int by mutableStateOf(0)
        private set
    var drawerFocusRequest: Int by mutableStateOf(0)
        private set

    fun requestContentFocus() { contentFocusRequest++ }
    fun cancelContentFocus() { contentFocusCancelRequest++ }
    fun requestDrawerFocus() { drawerFocusRequest++ }

    var carousel: FocusRequester = FocusRequester()
    var selectedDrawerRequester: FocusRequester? = null
    var drawerRequesters: List<FocusRequester> = emptyList()
    var lastFocusedContentRequester: FocusRequester? = null
    var firstCardRequester: FocusRequester? = null
    var accountDrawerRequester: FocusRequester? = null

    // Track focused card/field in SearchScreen
    var lastFocusedSearchCardId: String? = null
    var searchFieldRequester: FocusRequester? = null
    var searchLastCardRequester: FocusRequester? = null

    // Track focused card in OttScreen
    var lastFocusedOttValue: String? = null
    var ottFirstCardRequester: FocusRequester? = null
    var ottLastCardRequester: FocusRequester? = null

    // Track focused card or carousel in HomeScreen across navigation
    var lastFocusedHomeCardId: String? = null
    var lastFocusedHomeRowPosition: Int? = null
    var isCarouselLastFocused: Boolean = false

    // Default focus target of the currently visible screen (e.g., loading shimmer/placeholder)
    var currentScreenContentRequester: FocusRequester? = null

    // Track active focus requesters and row focus callbacks per row position
    val rowFocusRequesters: MutableMap<Int, FocusRequester> = mutableMapOf()
    val rowFocusCallbacks: MutableMap<Int, () -> Boolean> = mutableMapOf()

    // Callback to focus the first media row in HomeScreen (restoring last-focused or visible card)
    var focusFirstRow: (() -> Boolean)? = null

    // Callback to focus the currently visible content/row in the active screen (HomeScreen, etc.)
    var focusVisibleContent: (() -> Boolean)? = null

    // Callback registered by OttScreen: scrolls the last-focused OTT card back
    // into the grid (it may be disposed while scrolled off-screen, so a bare
    // requestFocus on its requester would throw) and then focuses it.
    var focusOttContent: (() -> Boolean)? = null

    fun hasSavedHomeContentFocus(): Boolean {
        return isUpdateDialogOpen ||
                isCarouselLastFocused ||
                lastFocusedHomeCardId != null ||
                rowFocusCallbacks.isNotEmpty() ||
                rowFocusRequesters.isNotEmpty() ||
                focusVisibleContent != null
    }

    fun hasSavedContentFocus(): Boolean {
        return isUpdateDialogOpen ||
                hasSavedHomeContentFocus() ||
                lastFocusedSearchCardId != null ||
                lastFocusedOttValue != null
    }

    /**
     * Safely attempts to request focus on the given FocusRequester.
     * Returns true if successful, false otherwise.
     */
    fun requestFocus(requester: FocusRequester?): Boolean {
        if (isUpdateDialogOpen) return false
        if (requester == null) return false
        return runCatching { requester.requestFocus() }.isSuccess
    }

    /**
     * Attempts to move focus from Navigation Drawer into the currently active screen's content.
     */
    fun moveFocusToContent(): Boolean {
        if (isUpdateDialogOpen) return false
        return when (activeScreen) {
            ScreenTab.HOME -> moveFocusToHomeContent()
            ScreenTab.SEARCH -> moveFocusToSearchContent()
            ScreenTab.OTT -> moveFocusToOttContent()
        }
    }

    private fun moveFocusToHomeContent(): Boolean {
        if (isCarouselLastFocused && requestFocus(carousel)) return true
        if (lastFocusedHomeCardId != null && requestFocus(lastFocusedContentRequester)) return true
        if (focusVisibleContent?.invoke() == true) return true
        if (focusFirstRow?.invoke() == true) return true
        for (pos in rowFocusCallbacks.keys.sorted()) {
            if (rowFocusCallbacks[pos]?.invoke() == true) return true
        }
        for (pos in rowFocusRequesters.keys.sorted()) {
            val req = rowFocusRequesters[pos]
            if (req != null && requestFocus(req)) return true
        }
        if (requestFocus(currentScreenContentRequester)) return true
        if (requestFocus(firstCardRequester)) return true
        if (requestFocus(carousel)) return true
        return false
    }

    private fun moveFocusToSearchContent(): Boolean {
        if (lastFocusedSearchCardId != null && requestFocus(searchLastCardRequester)) return true
        if (requestFocus(searchFieldRequester)) return true
        if (requestFocus(currentScreenContentRequester)) return true
        return false
    }

    private fun moveFocusToOttContent(): Boolean {
        if (focusOttContent?.invoke() == true) return true
        if (lastFocusedOttValue != null && requestFocus(ottLastCardRequester)) return true
        if (requestFocus(ottFirstCardRequester)) return true
        if (requestFocus(currentScreenContentRequester)) return true
        return false
    }

    /**
     * Attempts to move focus from Content area into Navigation Drawer.
     */
    fun moveFocusToDrawer(): Boolean {
        if (isUpdateDialogOpen) return false
        if (requestFocus(selectedDrawerRequester)) return true
        drawerRequesters.forEach { req ->
            if (requestFocus(req)) return true
        }
        return false
    }

    /**
     * Attempts to move focus specifically to the Account button in the Navigation Drawer.
     */
    fun restoreAccountFocus(): Boolean {
        if (isUpdateDialogOpen) return false
        return requestFocus(accountDrawerRequester)
    }

    /**
     * Clears Home-specific focus state before reloading a Home/TV/Movies page so
     * focus moves cleanly to the loading shimmer and then to the new carousel.
     */
    fun clearHomeFocusState() {
        lastFocusedContentRequester = null
        lastFocusedHomeCardId = null
        lastFocusedHomeRowPosition = null
        isCarouselLastFocused = false
        lastFocusedSearchCardId = null
        focusVisibleContent = null
        focusFirstRow = null
        firstCardRequester = null
        rowFocusRequesters.clear()
        rowFocusCallbacks.clear()
        currentScreenContentRequester = null
    }

    /**
     * Directly focuses on the Home Carousel and marks it as the active focused item.
     */
    fun focusCarouselDirectly(): Boolean {
        if (isUpdateDialogOpen) return false
        val focused = requestFocus(carousel)
        if (focused) {
            isCarouselLastFocused = true
            lastFocusedContentRequester = carousel
            lastFocusedHomeCardId = null
            lastFocusedHomeRowPosition = null
            lastFocusedSearchCardId = null
        }
        return focused
    }
}
