package com.desarrollodroide.adventurelog.feature.world.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.desarrollodroide.adventurelog.core.common.navigation.NavigationRoutes
import com.desarrollodroide.adventurelog.feature.world.ui.screen.WorldScreen

/**
 * The World section of the shell's graph.
 *
 * The country-detail route is gone: the footprint centre never opened it, and neither its screen
 * nor its view model exists any more.
 */
fun NavGraphBuilder.worldGraph(
    navController: NavHostController,
    /** The World tab itself, when the shell draws it. */
    worldTab: (@Composable () -> Unit)? = null,
) {
    navigation(
        startDestination = NavigationRoutes.Travel.route,
        route = "world_graph"
    ) {
        composable(NavigationRoutes.Travel.route) {
            if (worldTab != null) { worldTab(); return@composable }
            WorldScreen(
                // The web puts an "Abrir mapa" button in the same corner of its list,
                // and it goes to the same map this tab sits beside.
                onMapClick = {
                    navController.navigate(NavigationRoutes.Map.route) {
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
