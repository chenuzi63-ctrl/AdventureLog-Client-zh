package com.desarrollodroide.adventurelog.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.desarrollodroide.adventurelog.core.common.navigation.NavigationRoutes
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.ChecklistsNavigator
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.CollectionsNavigator
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.LodgingNavigator
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.NotesNavigator
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.TransportationsNavigator
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.checklistsScreen
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.collectionsScreen
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.lodgingScreen
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.notesScreen
import com.desarrollodroide.adventurelog.feature.collections.ui.navigation.transportationsScreen
import com.desarrollodroide.adventurelog.feature.detail.ui.navigation.DetailNavigator
import com.desarrollodroide.adventurelog.feature.detail.ui.navigation.detailNavGraph
import com.desarrollodroide.adventurelog.feature.home.ui.navigation.HomeNavigator
import com.desarrollodroide.adventurelog.feature.home.ui.navigation.homeNavGraph
import com.desarrollodroide.adventurelog.feature.locations.ui.navigation.LocationsNavigator
import com.desarrollodroide.adventurelog.feature.locations.ui.navigation.locationsScreen
import com.desarrollodroide.adventurelog.feature.login.ui.navigation.LoginNavigator
import com.desarrollodroide.adventurelog.feature.login.ui.navigation.loginNavGraph
import com.desarrollodroide.adventurelog.feature.ui.navigation.AnimatedNavHost
import kotlinx.serialization.json.Json

@Composable
fun AdventureLogNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    val loginNavigator = object : LoginNavigator {
        override fun goToHome() {
            navController.navigate(NavigationRoutes.Home.graph) {
                popUpTo(NavigationRoutes.Login.graph) { inclusive = true }
            }
        }
    }

    val homeNavigator = object : HomeNavigator {
        override fun goToDetail(location: Location) {
            navController.navigate("detail/${location.id}")
        }

        override fun goToDetailById(locationId: String) {
            navController.navigate("detail/$locationId")
        }

        override fun goToLogin() {
            navController.navigate(NavigationRoutes.Login.graph) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    val detailNavigator = object : DetailNavigator {
        override fun navigateUp() {
            navController.navigateUp()
        }

        override fun navigateToCollection(collectionId: String, collectionName: String) {
            navController.navigate(
                NavigationRoutes.Collections.createDetailRoute(collectionId, collectionName)
            )
        }

        override fun navigateToEditLocation(location: Location, openImages: Boolean, openVisits: Boolean) {
            navController.navigate(
                NavigationRoutes.Locations.createEditRoute(location.id, json.encodeToString(location), openImages, openVisits)
            ) { launchSingleTop = true }
        }
    }

    val locationsFromDetailNavigator = object : LocationsNavigator {
        override fun navigateToLocationDetail(location: Location) {
            navController.navigate("detail/${location.id}")
        }

        override fun navigateToAddLocation() {
            navController.navigate(NavigationRoutes.Locations.add) { launchSingleTop = true }
        }

        override fun navigateToEditLocation(locationId: String, locationJson: String, openImages: Boolean) {
            navController.navigate(NavigationRoutes.Locations.createEditRoute(locationId, locationJson, openImages)) {
                launchSingleTop = true
            }
        }

        override fun navigateBack() {
            navController.popBackStack()
        }
    }

    // A place's detail screen uses this top-level controller. Register the same collection
    // destinations as the main shell so every editor opened from a collection returns to that
    // collection instead of sending the user back to Home.
    val collectionsFromDetailNavigator = object : CollectionsNavigator, LodgingNavigator,
        ChecklistsNavigator, NotesNavigator, TransportationsNavigator {
        override fun navigateToCollectionDetail(collectionId: String, collectionName: String) {
            navController.navigate(
                NavigationRoutes.Collections.createDetailRoute(collectionId, collectionName)
            )
        }

        override fun navigateToAddCollection() {
            navController.navigate(NavigationRoutes.Collections.add) { launchSingleTop = true }
        }

        override fun navigateToEditCollection(collectionId: String) {
            navController.navigate(NavigationRoutes.Collections.createEditRoute(collectionId)) {
                launchSingleTop = true
            }
        }

        override fun navigateToAdventure(location: Location) {
            navController.navigate("detail/${location.id}")
        }

        override fun navigateToEditAdventure(adventure: Location, openImages: Boolean) {
            navController.navigate(
                NavigationRoutes.Locations.createEditRoute(
                    adventure.id,
                    json.encodeToString(adventure),
                    openImages,
                )
            ) { launchSingleTop = true }
        }

        override fun navigateToAddPlace(collectionId: String) {
            navController.navigate(NavigationRoutes.Locations.createAddRoute(collectionId)) {
                launchSingleTop = true
            }
        }

        override fun navigateToAddTransportation(collectionId: String) {
            navController.navigate(NavigationRoutes.Collections.Transportations.createAddRoute(collectionId)) {
                launchSingleTop = true
            }
        }

        override fun navigateToEditTransportation(transportationId: String, transportationJson: String) {
            navController.navigate(
                NavigationRoutes.Collections.Transportations.createEditRoute(
                    transportationId,
                    transportationJson,
                )
            ) { launchSingleTop = true }
        }

        override fun navigateToAddNote(collectionId: String) {
            navController.navigate(NavigationRoutes.Collections.Notes.createAddRoute(collectionId)) {
                launchSingleTop = true
            }
        }

        override fun navigateToEditNote(collectionId: String, noteId: String, noteJson: String) {
            navController.navigate(
                NavigationRoutes.Collections.Notes.createEditRoute(collectionId, noteId, noteJson)
            ) { launchSingleTop = true }
        }

        override fun navigateToAddChecklist(collectionId: String) {
            navController.navigate(NavigationRoutes.Collections.Checklists.createAddRoute(collectionId)) {
                launchSingleTop = true
            }
        }

        override fun navigateToEditChecklist(collectionId: String, checklistId: String, checklistJson: String) {
            navController.navigate(
                NavigationRoutes.Collections.Checklists.createEditRoute(collectionId, checklistId, checklistJson)
            ) { launchSingleTop = true }
        }

        override fun navigateToAddLodging(collectionId: String) {
            navController.navigate(NavigationRoutes.Collections.Lodgings.createAddRoute(collectionId)) {
                launchSingleTop = true
            }
        }

        override fun navigateToEditLodging(collectionId: String, lodgingId: String, lodgingJson: String) {
            navController.navigate(
                NavigationRoutes.Collections.Lodgings.createEditRoute(collectionId, lodgingId, lodgingJson)
            ) { launchSingleTop = true }
        }

        override fun navigateBack() {
            navController.navigateUp()
        }
    }

    AnimatedNavHost(
        modifier = modifier,
        startDestination = NavigationRoutes.Login.graph,
        navController = navController
    ) {
        loginNavGraph(navigator = loginNavigator)
        homeNavGraph(navigator = homeNavigator)
        detailNavGraph(navigator = detailNavigator)
        collectionsFeatureDestinations(
            collectionsNavigator = collectionsFromDetailNavigator,
            locationsNavigator = locationsFromDetailNavigator,
            lodgingNavigator = collectionsFromDetailNavigator,
            checklistsNavigator = collectionsFromDetailNavigator,
            notesNavigator = collectionsFromDetailNavigator,
            transportationsNavigator = collectionsFromDetailNavigator,
        )
    }
}

/** Collection detail plus every editor it can open, for nav controllers outside MainShell. */
private fun NavGraphBuilder.collectionsFeatureDestinations(
    collectionsNavigator: CollectionsNavigator,
    locationsNavigator: LocationsNavigator,
    lodgingNavigator: LodgingNavigator,
    checklistsNavigator: ChecklistsNavigator,
    notesNavigator: NotesNavigator,
    transportationsNavigator: TransportationsNavigator,
) {
    collectionsScreen(
        navigator = collectionsNavigator,
        registerListRoute = false,
        standalone = true,
    )
    locationsScreen(
        navigator = locationsNavigator,
        registerListRoute = false,
        standalone = true,
    )
    lodgingScreen(navigator = lodgingNavigator)
    checklistsScreen(navigator = checklistsNavigator)
    notesScreen(navigator = notesNavigator)
    transportationsScreen(navigator = transportationsNavigator)
}
