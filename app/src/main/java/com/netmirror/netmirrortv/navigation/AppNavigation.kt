package com.netmirror.netmirrortv.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.netmirror.netmirrortv.ui.details.DetailsScreen
import com.netmirror.netmirrortv.ui.main.MainScreen
import com.netmirror.netmirrortv.ui.otp.OtpScreen
import com.netmirror.netmirrortv.ui.player.PlayerScreen
import com.netmirror.netmirrortv.ui.splash.SplashScreen

object Routes {
    const val SPLASH = "splash"
    const val MAIN = "main"

    const val HOME = "home"
    const val TV_SHOWS = "tv_shows"
    const val MOVIES = "movies"
    const val SEARCH = "search"
    const val OTT = "ott"

    const val DETAILS = "details/{id}"
    const val PLAYER = "player/{id}?mainId={mainId}&type={type}"

    // apiUrl is the working mirror base URL resolved by the splash server
    // check — URL-encoded going in via otp(), decoded back out in
    // AppNavigation's composable() block.
    const val OTP = "otp/{apiUrl}"

    fun details(id: String) = "details/$id"
    fun player(id: String, mainId: String = "", type: String = ""): String {
        val queryParams = mutableListOf<String>()
        if (mainId.isNotBlank()) queryParams.add("mainId=${Uri.encode(mainId)}")
        if (type.isNotBlank()) queryParams.add("type=${Uri.encode(type)}")
        return if (queryParams.isNotEmpty()) {
            "player/$id?${queryParams.joinToString("&")}"
        } else {
            "player/$id"
        }
    }
    fun otp(apiUrl: String) = "otp/${Uri.encode(apiUrl)}"
}

@Composable
fun AppNavigation(
    navController: NavHostController
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route

    // MainScreen (drawer + Home/Search/OTT) lives OUTSIDE the NavHost, so it is not
    // disposed when Details / Player are opened. It is only removed when we leave
    // for Splash / OTP (e.g. logout), where a fresh MainScreen is wanted.
    val keepMainAlive = route == Routes.MAIN || route == Routes.DETAILS || route == Routes.PLAYER
    val isMainActive = route == Routes.MAIN

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (keepMainAlive) {
            MainScreen(
                appNavController = navController,
                isActive = isMainActive
            )
        }

        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            enterTransition = { fadeIn(tween(200)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(200)) },
            popExitTransition = { fadeOut(tween(200)) }
        ) {

            composable(Routes.SPLASH) {
                SplashScreen(navController)
            }

            // Transparent placeholder: the real MainScreen is drawn underneath.
            composable(Routes.MAIN) {
                Box(modifier = Modifier.fillMaxSize())
            }

            composable(
                route = Routes.OTP,
                arguments = listOf(
                    navArgument("apiUrl") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val rawUrl = entry.arguments?.getString("apiUrl") ?: ""
                val apiUrl = if (rawUrl.isBlank() || rawUrl == "{apiUrl}") "" else Uri.decode(rawUrl)
                OtpScreen(navController, apiUrl)
            }

            composable(
                route = Routes.DETAILS,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->
                val id = entry.arguments?.getString("id") ?: ""
                // Opaque so the kept-alive MainScreen underneath is never visible.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    DetailsScreen(navController, id)
                }
            }

            composable(
                route = Routes.PLAYER,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                    },
                    navArgument("mainId") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val id = entry.arguments?.getString("id") ?: ""
                val mainId = entry.arguments?.getString("mainId") ?: ""
                val type = entry.arguments?.getString("type") ?: ""
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    PlayerScreen(id = id, mainId = mainId, type = type)
                }
            }
        }
    }
}