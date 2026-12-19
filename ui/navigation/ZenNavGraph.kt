package com.anivora.app.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.anivora.app.ui.details.AnimeDetailsScreen
import com.anivora.app.ui.home.HomeScreen
import com.anivora.app.ui.player.PlayerScreen

sealed class ZenRoute(val route: String) {
    data object Home : ZenRoute("home")

    data object Details : ZenRoute("details/{animeId}") {
        fun create(animeId: String): String = "details/${Uri.encode(animeId)}"
    }

    data object Player : ZenRoute(
        "player/{animeId}/{episodeId}?title={title}&streamUrl={streamUrl}&resumeMs={resumeMs}"
    ) {
        fun create(
            animeId: String,
            episodeId: String,
            title: String,
            streamUrl: String,
            resumeMs: Long = 0L
        ): String =
            "player/${Uri.encode(animeId)}/${Uri.encode(episodeId)}" +
                "?title=${Uri.encode(title)}" +
                "&streamUrl=${Uri.encode(streamUrl)}" +
                "&resumeMs=$resumeMs"
    }
}

@Composable
fun ZenNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ZenRoute.Home.route
    ) {
        composable(ZenRoute.Home.route) {
            HomeScreen(
                onAnimeClick = { animeId ->
                    navController.navigate(ZenRoute.Details.create(animeId))
                }
            )
        }

        composable(
            route = ZenRoute.Details.route,
            arguments = listOf(
                navArgument("animeId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val animeId = backStackEntry.arguments?.getString("animeId").orEmpty()
            AnimeDetailsScreen(
                onBack = { navController.popBackStack() },
                onPlayEpisode = { episode ->
                    navController.navigate(
                        ZenRoute.Player.create(
                            animeId = animeId,
                            episodeId = episode.id,
                            title = "Ep ${episode.number} - ${episode.title}",
                            streamUrl = episode.streamUrl,
                            resumeMs = episode.resumePositionMs
                        )
                    )
                }
            )
        }

        composable(
            route = ZenRoute.Player.route,
            arguments = listOf(
                navArgument("animeId") { type = NavType.StringType },
                navArgument("episodeId") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType; defaultValue = "Episode" },
                navArgument("streamUrl") { type = NavType.StringType; defaultValue = "" },
                navArgument("resumeMs") { type = NavType.LongType; defaultValue = 0L }
            )
        ) { backStackEntry ->
            val args = backStackEntry.arguments
            PlayerScreen(
                animeId = args?.getString("animeId").orEmpty(),
                episodeId = args?.getString("episodeId").orEmpty(),
                title = args?.getString("title").orEmpty(),
                streamUrl = args?.getString("streamUrl").orEmpty(),
                resumePositionMs = args?.getLong("resumeMs") ?: 0L,
                onBack = { navController.popBackStack() }
            )
        }
        
    }
}
