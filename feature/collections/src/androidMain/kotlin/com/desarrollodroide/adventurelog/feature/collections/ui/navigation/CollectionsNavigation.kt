package com.desarrollodroide.adventurelog.feature.collections.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.cash.paging.compose.LazyPagingItems
import com.desarrollodroide.adventurelog.core.common.navigation.NavigationRoutes
import com.desarrollodroide.adventurelog.core.model.Checklist
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.core.model.Note
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLoadingBox
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsThemeHost
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.AddEditCollectionScreen
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.CollectionDetailScreen
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.CollectionsScreen
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditCollectionViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import kotlinx.serialization.json.Json
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState

/**
 * Navigator interface for Collections feature
 * Defines external navigation actions that the Collections feature can trigger
 */
interface CollectionsNavigator {
    fun navigateToCollectionDetail(collectionId: String, collectionName: String)
    fun navigateToAddCollection()
    fun navigateToEditCollection(collectionId: String)
    fun navigateToAdventure(location: Location)
    /** [openImages] opens the form on its images, for "Add photo". */
    fun navigateToEditAdventure(adventure: Location, openImages: Boolean = false)
    fun navigateToAddTransportation(collectionId: String)
    /** The add-place form, for a new place created inside [collectionId]. */
    fun navigateToAddPlace(collectionId: String) {}
    fun navigateToEditTransportation(transportationId: String, transportationJson: String)
    fun navigateToAddNote(collectionId: String)
    fun navigateToEditNote(collectionId: String, noteId: String, noteJson: String)
    fun navigateToAddChecklist(collectionId: String)
    fun navigateToEditChecklist(collectionId: String, checklistId: String, checklistJson: String)
    fun navigateToAddLodging(collectionId: String)
    fun navigateToEditLodging(collectionId: String, lodgingId: String, lodgingJson: String)
    fun navigateBack()
}

/**
 * Extension function to add collections screens to a navigation graph
 */
fun NavGraphBuilder.collectionsScreen(
    navigator: CollectionsNavigator,
    registerListRoute: Boolean = true,
    standalone: Boolean = false,
) {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    // Collections List Screen
    if (registerListRoute) composable(route = NavigationRoutes.Collections.route) { backStackEntry ->
        val pagingItems = remember { mutableStateOf<LazyPagingItems<UltraSlimCollection>?>(null) }

        val refresh = backStackEntry.savedStateHandle.get<Boolean>("refresh") ?: false
        LaunchedEffect(refresh) {
            if (refresh) {
                pagingItems.value?.refresh()
                backStackEntry.savedStateHandle["refresh"] = false
            }
        }

        CollectionsScreen(
            onCollectionClick = { collectionId, collectionName ->
                navigator.navigateToCollectionDetail(collectionId, collectionName)
            },
            onAddCollectionClick = {
                navigator.navigateToAddCollection()
            },
            onEditCollection = { collection ->
                navigator.navigateToEditCollection(collection.id)
            },
            onPagingItemsReady = { items ->
                pagingItems.value = items
            },
        )
    }

    // Collection Detail Screen
    composable(
        route = NavigationRoutes.Collections.detailRoute,
        arguments = listOf(
            navArgument("collectionId") { type = NavType.StringType },
            navArgument("collectionName") { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val collectionId = backStackEntry.savedStateHandle.get<String>("collectionId") ?: ""
        CollectionDetailScreen(
            collectionId = collectionId,
            showTitle = standalone,
            onEditCollection = { navigator.navigateToEditCollection(collectionId) },
            modifier = if (standalone) Modifier.statusBarsPadding() else Modifier,
            onBackClick = { navigator.navigateBack() },
            onAdventureClick = { adventure -> navigator.navigateToAdventure(adventure) },
            onEditAdventure = { adventure -> navigator.navigateToEditAdventure(adventure) },
            onAddPhoto = { adventure -> navigator.navigateToEditAdventure(adventure, openImages = true) },
            onAddPlace = { navigator.navigateToAddPlace(collectionId) },
            onAddTransportation = { navigator.navigateToAddTransportation(collectionId) },
            onEditTransportation = { transportation ->
                val transportationJson = json.encodeToString(
                    serializer = Transportation.serializer(),
                    value = transportation,
                )
                navigator.navigateToEditTransportation(transportation.id, transportationJson)
            },
            onAddNote = { id -> navigator.navigateToAddNote(id) },
            onAddChecklist = { id -> navigator.navigateToAddChecklist(id) },
            onAddLodging = { id -> navigator.navigateToAddLodging(id) },
            onEditLodging = { id, stay ->
                navigator.navigateToEditLodging(
                    collectionId = id,
                    lodgingId = stay.id,
                    lodgingJson = json.encodeToString(serializer = Lodging.serializer(), value = stay),
                )
            },
            onEditChecklist = { id, list ->
                navigator.navigateToEditChecklist(
                    collectionId = id,
                    checklistId = list.id,
                    checklistJson = json.encodeToString(serializer = Checklist.serializer(), value = list),
                )
            },
            onEditNote = { id, note ->
                navigator.navigateToEditNote(
                    collectionId = id,
                    noteId = note.id,
                    noteJson = json.encodeToString(serializer = Note.serializer(), value = note),
                )
            },
        )
    }

    // Add Collection Screen
    composable(route = NavigationRoutes.Collections.add) {
        val viewModel = koinViewModel<AddEditCollectionViewModel> {
            parametersOf(null)
        }
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(uiState.isSaved) {
            if (uiState.isSaved) {
                navigator.navigateBack()
                viewModel.clearSavedState()
            }
        }

        LaunchedEffect(uiState.errorMessage) {
            uiState.errorMessage?.let { message ->
                snackbarHostState.showSnackbar(localizeCollectionMessage(message))
            }
        }

        CollectionsThemeHost {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = {
                    FloatingBottomBarSnackbarHost(
                        state = snackbarHostState,
                        bottomBarClearance = 16.dp,
                    )
                },
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0),
            ) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CollectionsLoadingBox(message = "正在加载行程…")
                    }
                } else {
                    AddEditCollectionScreen(
                        onNavigateBack = { navigator.navigateBack() },
                        onSave = { formData -> viewModel.saveCollection(formData) },
                        initialData = uiState.initialData,
                        isSaving = uiState.isSaving,
                    )
                }
            }
        }
    }

    // Edit Collection Screen
    composable(
        route = NavigationRoutes.Collections.editRoute,
        arguments = listOf(
            navArgument("collectionId") { type = NavType.StringType },
        ),
    ) { backStackEntry ->
        val collectionId = backStackEntry.savedStateHandle.get<String>("collectionId") ?: ""
        val viewModel = koinViewModel<AddEditCollectionViewModel> {
            parametersOf(collectionId)
        }
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(uiState.isSaved) {
            if (uiState.isSaved) {
                backStackEntry.savedStateHandle["refresh"] = true
                navigator.navigateBack()
                viewModel.clearSavedState()
            }
        }

        LaunchedEffect(uiState.errorMessage) {
            uiState.errorMessage?.let { message ->
                snackbarHostState.showSnackbar(localizeCollectionMessage(message))
            }
        }

        CollectionsThemeHost {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = {
                    FloatingBottomBarSnackbarHost(
                        state = snackbarHostState,
                        bottomBarClearance = 16.dp,
                    )
                },
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0),
            ) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CollectionsLoadingBox(message = "正在加载行程…")
                    }
                } else {
                    AddEditCollectionScreen(
                        onNavigateBack = { navigator.navigateBack() },
                        onSave = { formData -> viewModel.saveCollection(formData) },
                        initialData = uiState.initialData,
                        isSaving = uiState.isSaving,
                    )
                }
            }
        }
    }
}
