package com.desarrollodroide.adventurelog.feature.collections.ui.screens

import com.desarrollodroide.adventurelog.feature.collections.ui.views.DayReorderActions
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adventurelog.china.ui.components.BoardingTransportCard
import com.adventurelog.china.ui.components.DestinationWeatherCard
import com.adventurelog.china.ui.components.LodgingScenicExtCard
import com.adventurelog.china.ui.components.PackingTemplatePickerContent
import com.adventurelog.china.ui.components.TripBudgetSummaryCard
import com.desarrollodroide.adventurelog.core.model.Checklist
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.ItineraryItemKind
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.core.model.MarkdownBlock
import com.desarrollodroide.adventurelog.core.model.Note
import com.desarrollodroide.adventurelog.core.model.Recommendation
import com.desarrollodroide.adventurelog.core.model.RecommendationCategory
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.core.model.ownedBy
import com.desarrollodroide.adventurelog.core.model.parseMarkdown
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.collections.ui.components.AddToCollectionMenu
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionTab
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionView
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionViewSwitcher
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsChipTone
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsErrorCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsIconBadge
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLoadingBox
import com.adventurelog.china.ui.components.ManageCollectionsSheet
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsMarkdownText
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsMetaChip
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsPlaceRow
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsTabs
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsThemeHost
import com.desarrollodroide.adventurelog.feature.collections.ui.components.ItineraryItemPicker
import com.desarrollodroide.adventurelog.feature.collections.ui.components.arrowDates
import com.desarrollodroide.adventurelog.feature.collections.ui.components.collectionMoment
import com.desarrollodroide.adventurelog.feature.collections.ui.components.ticketStub
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toBoardingCardUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toBudgetSummaryUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toCollectionWeatherCardUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toLodgingExtUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toPackingTemplateUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toScenicExtUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionBudgetUiState
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionChinaExtMap
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionWeatherUiState
import com.desarrollodroide.adventurelog.feature.collections.ui.state.PackingTemplateSheetUiState
import com.desarrollodroide.adventurelog.feature.collections.ui.state.agenda
import com.desarrollodroide.adventurelog.feature.collections.ui.state.firstDay
import com.desarrollodroide.adventurelog.feature.collections.ui.state.itinerary
import com.desarrollodroide.adventurelog.feature.collections.ui.state.plannedByDays
import com.desarrollodroide.adventurelog.feature.collections.ui.state.stats
import com.desarrollodroide.adventurelog.feature.collections.ui.views.CollectionBudgetActions
import com.desarrollodroide.adventurelog.feature.collections.ui.views.CollectionBudgetOverlays
import com.desarrollodroide.adventurelog.feature.collections.ui.views.CollectionCalendarView
import com.desarrollodroide.adventurelog.feature.collections.ui.views.CollectionItineraryView
import com.desarrollodroide.adventurelog.feature.collections.ui.views.CollectionMapView
import com.desarrollodroide.adventurelog.feature.collections.ui.views.CollectionRecommendationsView
import com.desarrollodroide.adventurelog.feature.collections.ui.views.CollectionStatsView
import com.desarrollodroide.adventurelog.feature.collections.ui.views.TripDayActions
import com.desarrollodroide.adventurelog.feature.collections.ui.views.addLabel
import com.desarrollodroide.adventurelog.feature.collections.ui.views.collectionBudgetTabItems
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.CollectionDetailViewModel
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.DeleteState
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.RecommendationsUiState
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.RecommendationsViewModel
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.UpdateCollectionsState
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.components.LocalShellActionHost
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.components.PrivateLocationShareDialog
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.session.rememberCurrentUserId
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Playlist
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.ExperimentalTime

@Composable
fun CollectionDetailScreen(
    collectionId: String,
    onBackClick: () -> Unit,
    onAdventureClick: (Location) -> Unit,
    onEditAdventure: (Location) -> Unit,
    onAddPhoto: (Location) -> Unit = onEditAdventure,
    onAddPlace: () -> Unit = {},
    onAddTransportation: () -> Unit,
    onEditTransportation: (Transportation) -> Unit,
    onAddNote: (String) -> Unit = {},
    onEditNote: (String, Note) -> Unit = { _, _ -> },
    onAddChecklist: (String) -> Unit = {},
    onEditChecklist: (String, Checklist) -> Unit = { _, _ -> },
    onAddLodging: (String) -> Unit = {},
    onEditLodging: (String, Lodging) -> Unit = { _, _ -> },
    showTitle: Boolean = false,
    showBack: Boolean = true,
    scene: Any? = null,
    onEditCollection: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: CollectionDetailViewModel = koinViewModel(),
    recommendationsViewModel: RecommendationsViewModel = koinViewModel(),
) {
    val onPhoneInShell = LocalShellActionHost.current != null
    if (onPhoneInShell) HideShellChrome()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedView by viewModel.selectedView.collectAsStateWithLifecycle()
    val itineraryWorking by viewModel.itineraryWorking.collectAsStateWithLifecycle()
    val itineraryTarget by viewModel.itineraryTarget.collectAsStateWithLifecycle()
    val recommendations by recommendationsViewModel.uiState.collectAsStateWithLifecycle()
    val allCollections by viewModel.allCollections.collectAsStateWithLifecycle()
    val collectionsLoading by viewModel.collectionsLoading.collectAsStateWithLifecycle()
    val deleteState by viewModel.deleteState.collectAsStateWithLifecycle()
    val updateCollectionsState by viewModel.updateCollectionsState.collectAsStateWithLifecycle()
    val chinaExts by viewModel.chinaExts.collectAsStateWithLifecycle()
    val budgetState by viewModel.budgetState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val templateSheetState by viewModel.templateSheetState.collectAsStateWithLifecycle()
    val isOfflineFallback = uiState.isOfflineFallback || budgetState.isOfflineFallback

    val guardOfflineWrite: (() -> Unit) -> () -> Unit = remember(viewModel) {
        { action ->
            {
                if (!viewModel.notifyOfflineWriteBlocked()) {
                    action()
                }
            }
        }
    }

    val budgetActions = remember(viewModel) {
        CollectionBudgetActions(
            onOpenBudgetEditor = viewModel::openBudgetEditor,
            onDismissBudgetEditor = viewModel::dismissBudgetEditor,
            onBudgetYuanChange = viewModel::onBudgetYuanChange,
            onBudgetNoteChange = viewModel::onBudgetNoteChange,
            onSaveBudget = viewModel::saveBudget,
            onOpenNewExpense = viewModel::openNewExpense,
            onOpenEditExpense = viewModel::openEditExpense,
            onDismissExpenseEditor = viewModel::dismissExpenseEditor,
            onExpenseTitleChange = viewModel::onExpenseTitleChange,
            onExpenseAmountChange = viewModel::onExpenseAmountChange,
            onExpenseCategoryChange = viewModel::onExpenseCategoryChange,
            onExpenseDateChange = viewModel::onExpenseDateChange,
            onExpenseNoteChange = viewModel::onExpenseNoteChange,
            onExpenseLocationChange = viewModel::onExpenseLocationChange,
            onSaveExpense = viewModel::saveExpense,
            onRequestDeleteExpense = viewModel::requestDeleteExpense,
            onDismissDeleteExpense = viewModel::dismissDeleteExpense,
            onConfirmDeleteExpense = viewModel::confirmDeleteExpense,
            onRetryLoad = { viewModel.loadBudget() },
        )
    }

    var locationToManageCollections by remember { mutableStateOf<Location?>(null) }
    var privateShareTarget by remember { mutableStateOf<Location?>(null) }
    var dayPick by rememberSaveable(collectionId) { mutableStateOf<Int?>(null) }
    val itinerary = remember(uiState.collection) { uiState.collection?.itinerary() }
    val itineraryDay = dayPick ?: itinerary?.firstDay(rememberToday()) ?: 0
    val addToItineraryDay = {
        val day = itinerary?.days?.firstOrNull { it.dayNumber == itineraryDay }
        viewModel.openItineraryPicker(day?.date?.toString(), addLabel(day))
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentUserId = rememberCurrentUserId()
    val canReorder = !isOfflineFallback && viewModel.supportsItineraryReorder &&
        uiState.collection?.let { trip ->
            trip.canEdit ?: (!currentUserId.isNullOrBlank() && currentUserId == trip.userId)
        } == true
    var draft by remember(collectionId, selectedView, itineraryDay, itinerary, canReorder) {
        mutableStateOf<List<String>?>(null)
    }
    val reorder = if (canReorder) {
        DayReorderActions(
            draft = draft,
            onChange = { draft = it },
            onDone = { ids -> viewModel.reorderDayItinerary(itineraryDay, ids) { draft = null } },
        )
    } else null

    LaunchedEffect(collectionId) {
        viewModel.loadCollection(collectionId)
    }

    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(localizeCollectionMessage(it))
            viewModel.clearActionMessage()
        }
    }

    LaunchedEffect(deleteState) {
        when (val state = deleteState) {
            is DeleteState.Success -> {
                snackbarHostState.showSnackbar(localizeCollectionMessage(state.message))
                viewModel.clearDeleteState()
            }
            is DeleteState.Error -> {
                snackbarHostState.showSnackbar("错误：${localizeCollectionMessage(state.message)}")
                viewModel.clearDeleteState()
            }
            else -> Unit
        }
    }

    LaunchedEffect(updateCollectionsState) {
        when (val state = updateCollectionsState) {
            is UpdateCollectionsState.Success -> {
                snackbarHostState.showSnackbar("行程已更新")
                viewModel.clearUpdateCollectionsState()
            }
            is UpdateCollectionsState.Error -> {
                snackbarHostState.showSnackbar("更新行程失败：${localizeCollectionMessage(state.message)}")
                viewModel.clearUpdateCollectionsState()
            }
            else -> Unit
        }
    }

    CollectionsThemeHost {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { FloatingBottomBarSnackbarHost(state = snackbarHostState) },
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isLoading && uiState.collection?.id != collectionId -> {
                        var slow by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            delay(400)
                            slow = true
                        }
                        if (slow) {
                            CollectionsLoadingBox(
                                message = "正在加载行程详情…",
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }

                    uiState.errorMessage != null && uiState.collection == null -> {
                        CollectionsErrorCard(
                            message = uiState.errorMessage!!,
                            onRetry = { viewModel.loadCollection(collectionId, force = true) },
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    uiState.collection != null -> {
                        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
                        AnimatedVisibility(visibleState = shown, enter = fadeIn(tween(220))) {
                            CollectionDetailContent(
                                currentUserId = currentUserId,
                                collection = uiState.collection!!,
                                chinaExts = chinaExts,
                                budgetState = budgetState,
                                budgetActions = budgetActions,
                                weatherState = weatherState,
                                isOfflineFallback = isOfflineFallback,
                                onRetryOffline = { viewModel.loadCollection(collectionId, force = true) },
                                onRefreshWeather = viewModel::refreshWeather,
                                onOpenPackingTemplates = { targetChecklistId ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        viewModel.openPackingTemplatePicker(targetChecklistId)
                                    }
                                },
                                showTitle = showTitle || onPhoneInShell,
                                showBack = showBack,
                                onBackClick = onBackClick,
                                onEditCollection = onEditCollection?.let(guardOfflineWrite),
                                selectedTab = selectedTab,
                                onTabSelected = viewModel::onTabSelected,
                                selectedView = selectedView,
                                onViewSelected = viewModel::onViewSelected,
                                itineraryWorking = itineraryWorking,
                                reorder = reorder,
                                onAutoGenerateItinerary = viewModel::autoGenerateItinerary,
                                onAddToItineraryDay = viewModel::openItineraryPicker,
                                onRemoveFromItinerary = viewModel::removeFromItinerary,
                                itineraryDay = itineraryDay,
                                onItineraryDay = { dayPick = it },
                                onAddToThisDay = addToItineraryDay,
                                onAddToItinerary = viewModel::addToItinerary,
                                recommendations = recommendations,
                                onRecommendationAnchor = recommendationsViewModel::onAnchorSelected,
                                onRecommendationQuery = recommendationsViewModel::onQueryChanged,
                                onRecommendationCategory = recommendationsViewModel::onCategorySelected,
                                onRecommendationRadius = recommendationsViewModel::onRadiusSelected,
                                onRecommendationSearch = { anchor ->
                                    recommendationsViewModel.search(anchor)
                                },
                                onRecommendationAdd = { recommendation ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        recommendationsViewModel.addAsPlace(
                                            recommendation = recommendation,
                                            collectionId = collectionId,
                                        ) { viewModel.loadCollection(collectionId, force = true) }
                                    }
                                },
                                onAdventureClick = onAdventureClick,
                                onEditAdventure = { adventure ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        onEditAdventure(adventure)
                                    }
                                },
                                onAddPhoto = { adventure ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        onAddPhoto(adventure)
                                    }
                                },
                                onDeleteAdventure = { adventure -> viewModel.deleteAdventure(adventure.id) },
                                onManageCollections = { adventure ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        locationToManageCollections = adventure
                                    }
                                },
                                onDuplicateAdventure = viewModel::duplicateLocation,
                                onShareAdventure = { adventure ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        if (adventure.isPublic) {
                                            viewModel.shareLocation(adventure)
                                        } else {
                                            privateShareTarget = adventure
                                        }
                                    }
                                },
                                onRemoveFromCollection = { adventure ->
                                    viewModel.removeFromCollection(adventure, collectionId)
                                },
                                onAddPlace = guardOfflineWrite(onAddPlace),
                                onAddTransportation = guardOfflineWrite(onAddTransportation),
                                onEditTransportation = { transportation ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        onEditTransportation(transportation)
                                    }
                                },
                                onDeleteTransportation = { transportation ->
                                    viewModel.deleteTransportation(transportation.id)
                                },
                                onAddNote = guardOfflineWrite { onAddNote(collectionId) },
                                onEditNote = { note ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        onEditNote(collectionId, note)
                                    }
                                },
                                onDeleteNote = { note -> viewModel.deleteNote(note.id) },
                                onAddChecklist = guardOfflineWrite { onAddChecklist(collectionId) },
                                onEditChecklist = { list ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        onEditChecklist(collectionId, list)
                                    }
                                },
                                onDeleteChecklist = { list -> viewModel.deleteChecklist(list.id) },
                                onAddLodging = guardOfflineWrite { onAddLodging(collectionId) },
                                onEditLodging = { stay ->
                                    if (!viewModel.notifyOfflineWriteBlocked()) {
                                        onEditLodging(collectionId, stay)
                                    }
                                },
                                onDeleteLodging = { stay -> viewModel.deleteLodging(stay.id) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                if (uiState.collection?.id == collectionId && selectedView == CollectionView.ITEMS && selectedTab != CollectionTab.BUDGET) {
                    AddToCollectionMenu(
                        onAddPlace = guardOfflineWrite(onAddPlace),
                        onAddTransportation = guardOfflineWrite(onAddTransportation),
                        onAddLodging = guardOfflineWrite { onAddLodging(collectionId) },
                        onAddNote = guardOfflineWrite { onAddNote(collectionId) },
                        onAddChecklist = guardOfflineWrite { onAddChecklist(collectionId) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding(),
                        icon = if (showBack) ChinaIcons.Add else MiuixIcons.Playlist,
                        scene = scene,
                    )
                }

                if (uiState.collection?.id == collectionId && selectedView == CollectionView.ITINERARY &&
                    draft == null && itinerary?.days?.isNotEmpty() == true
                ) {
                    AddToCollectionMenu(
                        onAddPlace = guardOfflineWrite(onAddPlace),
                        onAddTransportation = guardOfflineWrite(onAddTransportation),
                        onAddLodging = guardOfflineWrite { onAddLodging(collectionId) },
                        onAddNote = guardOfflineWrite { onAddNote(collectionId) },
                        onAddChecklist = guardOfflineWrite { onAddChecklist(collectionId) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding(),
                        fromTrip = addToItineraryDay,
                        description = "添加到${addLabel(itinerary.days.firstOrNull { it.dayNumber == itineraryDay })}",
                        scene = scene,
                    )
                }

                CollectionBudgetOverlays(
                    state = budgetState,
                    tripLocations = uiState.collection?.locations.orEmpty(),
                    actions = budgetActions,
                )

                PackingTemplateImportOverlay(
                    sheetState = templateSheetState,
                    checklists = uiState.collection?.checklists.orEmpty(),
                    onDismiss = viewModel::dismissPackingTemplatePicker,
                    onSelectChecklist = viewModel::selectTargetChecklist,
                    onToggleTemplate = viewModel::togglePackingTemplate,
                    onConfirmAppend = viewModel::confirmAppendPackingTemplates,
                    onRetryLoad = viewModel::loadPackingTemplates,
                )

                uiState.collection?.let { collection ->
                    ItineraryItemPicker(
                        show = itineraryTarget != null,
                        collection = collection,
                        dayLabel = itineraryTarget?.label.orEmpty(),
                        onPick = { kind, itemId ->
                            itineraryTarget?.let { target ->
                                viewModel.addToItinerary(kind, itemId, target.date)
                            }
                        },
                        onDismiss = viewModel::dismissItineraryPicker,
                        notesAndListsOnly = itineraryTarget?.date == null && collection.plannedByDays(),
                    )
                }

                ManageCollectionsSheet(
                    location = locationToManageCollections,
                    allCollections = allCollections,
                    isLoadingCollections = collectionsLoading,
                    onUpdateCollections = { adventureId, collectionIds ->
                        viewModel.updateAdventureCollections(adventureId, collectionIds)
                        locationToManageCollections = null
                    },
                    onRefreshCollections = { viewModel.refreshCollections() },
                    onDismiss = { locationToManageCollections = null },
                )

                PrivateLocationShareDialog(
                    show = privateShareTarget != null,
                    onShareWithoutQr = {
                        val target = privateShareTarget
                        privateShareTarget = null
                        target?.let { viewModel.shareLocation(it, includeQr = false) }
                    },
                    onShareWithQr = {
                        val target = privateShareTarget
                        privateShareTarget = null
                        target?.let { viewModel.shareLocation(it, includeQr = true) }
                    },
                    onDismiss = { privateShareTarget = null },
                )
            }
        }
    }
}

@Composable
fun CollectionDetailContent(
    collection: Collection,
    chinaExts: CollectionChinaExtMap = CollectionChinaExtMap(),
    budgetState: CollectionBudgetUiState = CollectionBudgetUiState(),
    budgetActions: CollectionBudgetActions = EmptyBudgetActions,
    weatherState: CollectionWeatherUiState = CollectionWeatherUiState(),
    isOfflineFallback: Boolean = false,
    onRetryOffline: () -> Unit = {},
    onRefreshWeather: () -> Unit = {},
    onOpenPackingTemplates: (String?) -> Unit = {},
    showTitle: Boolean = false,
    showBack: Boolean = true,
    onBackClick: () -> Unit = {},
    onEditCollection: (() -> Unit)? = null,
    selectedTab: CollectionTab,
    onTabSelected: (CollectionTab) -> Unit,
    selectedView: CollectionView = CollectionView.ITEMS,
    onViewSelected: (CollectionView) -> Unit = {},
    itineraryWorking: Boolean = false,
    reorder: DayReorderActions? = null,
    onAutoGenerateItinerary: () -> Unit = {},
    onAddToItineraryDay: (String?, String) -> Unit = { _, _ -> },
    onRemoveFromItinerary: (String) -> Unit = {},
    itineraryDay: Int = 0,
    onItineraryDay: (Int) -> Unit = {},
    onAddToThisDay: () -> Unit = {},
    onAddToItinerary: (ItineraryItemKind, String, String?) -> Unit = { _, _, _ -> },
    recommendations: RecommendationsUiState = RecommendationsUiState(),
    onRecommendationAnchor: (String?) -> Unit = {},
    onRecommendationQuery: (String) -> Unit = {},
    onRecommendationCategory: (RecommendationCategory) -> Unit = {},
    onRecommendationRadius: (Int) -> Unit = {},
    onRecommendationSearch: (Pair<Double, Double>?) -> Unit = {},
    onRecommendationAdd: (Recommendation) -> Unit = {},
    onAdventureClick: (Location) -> Unit,
    onEditAdventure: (Location) -> Unit,
    onAddPhoto: (Location) -> Unit = onEditAdventure,
    onDeleteAdventure: (Location) -> Unit,
    onManageCollections: (Location) -> Unit,
    onDuplicateAdventure: (Location) -> Unit = {},
    onShareAdventure: (Location) -> Unit = {},
    onRemoveFromCollection: (Location) -> Unit = {},
    onAddPlace: () -> Unit = {},
    onAddTransportation: () -> Unit,
    onEditTransportation: (Transportation) -> Unit,
    onDeleteTransportation: (Transportation) -> Unit,
    onAddNote: () -> Unit = {},
    onEditNote: (Note) -> Unit = {},
    onDeleteNote: (Note) -> Unit = {},
    onAddChecklist: () -> Unit = {},
    onEditChecklist: (Checklist) -> Unit = {},
    onDeleteChecklist: (Checklist) -> Unit = {},
    onAddLodging: () -> Unit = {},
    onEditLodging: (Lodging) -> Unit = {},
    onDeleteLodging: (Lodging) -> Unit = {},
    currentUserId: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var pendingDeleteTransport by remember { mutableStateOf<Transportation?>(null) }
    var pendingDeleteLodging by remember { mutableStateOf<Lodging?>(null) }

    CollectionsThemeHost {
        val colors = MiuixTheme.colorScheme
        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                CollectionHeader(
                    collection = collection,
                    showTitle = showTitle,
                    showBack = showBack,
                    onBackClick = onBackClick,
                    onEditCollection = onEditCollection,
                    isOfflineFallback = isOfflineFallback,
                    onRetryOffline = onRetryOffline,
                )
            }

            // ── F5 目的地未来 4 天天气卡（独立降级不阻塞主页面） ──
            val weatherCardModel = weatherState.weather?.toCollectionWeatherCardUiModel(weatherState.outOfRangeTip)
            if (weatherCardModel != null || weatherState.isLoading || weatherState.isDegraded) {
                item(key = "collection-weather") {
                    when {
                        weatherCardModel != null -> DestinationWeatherCard(
                            model = weatherCardModel,
                            onRefresh = onRefreshWeather,
                        )
                        weatherState.isLoading -> Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(size = 22.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "正在获取目的地天气预报…",
                                    style = MiuixTheme.textStyles.body2,
                                    color = colors.onSurfaceContainer,
                                )
                            }
                        }
                        weatherState.isDegraded -> Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = weatherState.degradedMessage ?: "目的地天气暂不可用，不影响行程浏览。",
                                    style = MiuixTheme.textStyles.body2,
                                    color = colors.onSurfaceContainerVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    text = "重试天气",
                                    onClick = onRefreshWeather,
                                )
                            }
                        }
                    }
                }
            }

            item {
                CollectionViewSwitcher(
                    modifier = Modifier.padding(top = 4.dp),
                    selectedView = selectedView,
                    onViewSelected = { view ->
                        onViewSelected(view)
                        if (view == CollectionView.ITINERARY) {
                            scope.launch { listState.animateScrollToItem(1) }
                        }
                    },
                    views = CollectionView.entries,
                    bleed = 16.dp,
                )
            }

            if (selectedView == CollectionView.ITEMS) {
                item {
                    CollectionsTabs(
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        counts = mapOf(
                            CollectionTab.LOCATIONS to collection.locations.size,
                            CollectionTab.TRANSPORTATIONS to collection.transportations.size,
                            CollectionTab.LODGING to collection.lodging.size,
                            CollectionTab.NOTES to collection.notes.size,
                            CollectionTab.CHECKLISTS to collection.checklists.size,
                            CollectionTab.BUDGET to budgetState.expenses.size,
                        ),
                    )
                }
            }

            when (selectedView) {
                CollectionView.STATS -> item { CollectionStatsView(stats = collection.stats()) }
                CollectionView.CALENDAR -> item { CollectionCalendarView(days = collection.agenda()) }
                CollectionView.MAP -> item {
                    CollectionMapView(
                        locations = collection.locations,
                        onLocationClick = { id ->
                            collection.locations.find { it.id == id }?.let(onAdventureClick)
                        },
                    )
                }
                CollectionView.ITINERARY -> item {
                    CollectionItineraryView(
                        collection = collection,
                        itinerary = remember(collection) { collection.itinerary() },
                        selection = itineraryDay,
                        onSelect = onItineraryDay,
                        isWorking = itineraryWorking,
                        onAutoGenerate = onAutoGenerateItinerary,
                        onAddToDay = onAddToItineraryDay,
                        onAddToPlan = onAddToItinerary,
                        chinaExts = chinaExts,
                        actions = TripDayActions(
                            onOpenPlace = onAdventureClick,
                            onEditStay = onEditLodging,
                            onEditJourney = onEditTransportation,
                            onEditNote = onEditNote,
                            onEditList = onEditChecklist,
                            onRemoveEntry = onRemoveFromItinerary,
                            reorder = reorder,
                            onAdd = onAddToThisDay,
                            onFindNearby = { onViewSelected(CollectionView.RECOMMENDATIONS) },
                        ),
                    )
                }
                CollectionView.RECOMMENDATIONS -> item {
                    val anchors = collection.locations.filter {
                        !it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank()
                    }
                    CollectionRecommendationsView(
                        state = recommendations,
                        anchors = anchors,
                        onAnchorSelected = onRecommendationAnchor,
                        onQueryChanged = onRecommendationQuery,
                        onCategorySelected = onRecommendationCategory,
                        onRadiusSelected = onRecommendationRadius,
                        onSearch = {
                            val anchor = anchors
                                .firstOrNull { it.id == recommendations.anchorLocationId }
                                ?.let { place ->
                                    val lat = place.latitude?.toDoubleOrNull()
                                    val lon = place.longitude?.toDoubleOrNull()
                                    if (lat != null && lon != null) lat to lon else null
                                }
                            onRecommendationSearch(anchor)
                        },
                        onAdd = onRecommendationAdd,
                    )
                }
                CollectionView.ITEMS -> Unit
            }

            if (selectedView == CollectionView.ITEMS) when (selectedTab) {
                CollectionTab.ALL, CollectionTab.LOCATIONS -> {
                    item { TabHeading("地点", onAdd = onAddPlace) }

                    if (collection.locations.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 18.dp,
                                insideMargin = PaddingValues(24.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CollectionsIconBadge(
                                        icon = ChinaIcons.Location,
                                        size = 48.dp,
                                        iconSize = 24.dp,
                                        cornerRadius = 14.dp,
                                    )
                                    Text(
                                        text = "这个行程里还没有地点",
                                        style = MiuixTheme.textStyles.title4,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurfaceContainer,
                                    )
                                    Text(
                                        text = "点击 + 新建，或在「地点」页的菜单中把已有地点加入行程。",
                                        style = MiuixTheme.textStyles.body2,
                                        color = colors.onSurfaceVariantSummary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                collection.locations.forEach { adventure ->
                                    CollectionsPlaceRow(
                                        location = adventure,
                                        onClick = { onAdventureClick(adventure) },
                                        onEdit = { onEditAdventure(adventure) },
                                        onAddPhoto = { onAddPhoto(adventure) },
                                        onDelete = { onDeleteAdventure(adventure) },
                                        onManageCollections = { onManageCollections(adventure) },
                                        onDuplicate = { onDuplicateAdventure(adventure) },
                                        onShare = { onShareAdventure(adventure) },
                                        onRemoveFromCollection = { onRemoveFromCollection(adventure) },
                                        isOwner = ownedBy(adventure.user.uuid, currentUserId),
                                    )
                                    chinaExts.locations[adventure.id]?.let { scenicExt ->
                                        LodgingScenicExtCard(
                                            model = adventure.toScenicExtUiModel(scenicExt),
                                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedTab == CollectionTab.ALL) {
                        if (budgetState.effectiveSummary.totalBudgetCents > 0L || budgetState.expenses.isNotEmpty()) {
                            item(key = "all-budget-overview") {
                                TripBudgetSummaryCard(
                                    model = budgetState.effectiveSummary.toBudgetSummaryUiModel(),
                                    onClick = { onTabSelected(CollectionTab.BUDGET) },
                                )
                            }
                        }

                        if (collection.transportations.isNotEmpty()) {
                            item { TabHeading("交通", onAdd = onAddTransportation) }
                            items(
                                items = collection.transportations,
                                key = { "all-transport-${it.id}" },
                            ) { transportation ->
                                ChinaTransportationCardBlock(
                                    transportation = transportation,
                                    ext = chinaExts.transportations[transportation.id],
                                    isOutOfDateRange = isTransportationOutOfRange(
                                        transportation = transportation,
                                        collectionStartDate = collection.startDate,
                                        collectionEndDate = collection.endDate,
                                    ),
                                    onEdit = { onEditTransportation(transportation) },
                                    onRequestDelete = { pendingDeleteTransport = transportation },
                                )
                            }
                        }

                        if (collection.lodging.isNotEmpty()) {
                            item { TabHeading("住宿", onAdd = onAddLodging) }
                            chinaLodgingItems(
                                lodging = collection.lodging,
                                lodgingExts = chinaExts.lodging,
                                onEdit = onEditLodging,
                                onRequestDelete = { pendingDeleteLodging = it },
                                onDialOrCopyPhone = { phone -> copyAndDialPhone(context, phone) },
                            )
                        }

                        if (collection.notes.isNotEmpty()) {
                            item { TabHeading("笔记", onAdd = onAddNote) }
                            noteItems(collection.notes, onEditNote, onDeleteNote)
                        }

                        item {
                            ChecklistSectionHeading(
                                onImportTemplates = { onOpenPackingTemplates(collection.checklists.firstOrNull()?.id) },
                                onAddChecklist = onAddChecklist,
                            )
                        }
                        if (collection.checklists.isEmpty()) {
                            item {
                                EmptyChecklistImportCard(
                                    onImportTemplates = { onOpenPackingTemplates(null) },
                                    onAddChecklist = onAddChecklist,
                                )
                            }
                        } else {
                            checklistItems(collection.checklists, onEditChecklist, onDeleteChecklist)
                        }
                    }
                }

                CollectionTab.TRANSPORTATIONS -> {
                    item { TabHeading("交通", onAdd = onAddTransportation) }
                    if (collection.transportations.isEmpty()) {
                        item { EmptyTab("暂无交通记录，点击右上角 + 添加高铁、飞机或自驾行程。") }
                    } else {
                        items(
                            items = collection.transportations,
                            key = { "tab-transport-${it.id}" },
                        ) { transportation ->
                            ChinaTransportationCardBlock(
                                transportation = transportation,
                                ext = chinaExts.transportations[transportation.id],
                                isOutOfDateRange = isTransportationOutOfRange(
                                    transportation = transportation,
                                    collectionStartDate = collection.startDate,
                                    collectionEndDate = collection.endDate,
                                ),
                                onEdit = { onEditTransportation(transportation) },
                                onRequestDelete = { pendingDeleteTransport = transportation },
                            )
                        }
                    }
                }

                CollectionTab.LODGING -> {
                    item { TabHeading("住宿", onAdd = onAddLodging) }
                    if (collection.lodging.isEmpty()) {
                        item { EmptyTab("该行程还没有住宿记录。") }
                    } else {
                        chinaLodgingItems(
                            lodging = collection.lodging,
                            lodgingExts = chinaExts.lodging,
                            onEdit = onEditLodging,
                            onRequestDelete = { pendingDeleteLodging = it },
                            onDialOrCopyPhone = { phone -> copyAndDialPhone(context, phone) },
                        )
                    }
                }

                CollectionTab.NOTES -> {
                    item { TabHeading("笔记", onAdd = onAddNote) }
                    if (collection.notes.isEmpty()) {
                        item { EmptyTab("该行程还没有笔记。") }
                    } else {
                        noteItems(collection.notes, onEditNote, onDeleteNote)
                    }
                }

                CollectionTab.CHECKLISTS -> {
                    item {
                        ChecklistSectionHeading(
                            onImportTemplates = { onOpenPackingTemplates(collection.checklists.firstOrNull()?.id) },
                            onAddChecklist = onAddChecklist,
                        )
                    }
                    if (collection.checklists.isEmpty()) {
                        item {
                            EmptyChecklistImportCard(
                                onImportTemplates = { onOpenPackingTemplates(null) },
                                onAddChecklist = onAddChecklist,
                            )
                        }
                    } else {
                        checklistItems(collection.checklists, onEditChecklist, onDeleteChecklist)
                    }
                }

                CollectionTab.BUDGET -> {
                    collectionBudgetTabItems(
                        state = budgetState,
                        actions = budgetActions,
                    )
                }
            }
        }

        // F2 交通与住宿删除确认弹窗（顶层 Miuix Dialog）
        TopLevelDialog(
            show = pendingDeleteTransport != null,
            title = "删除交通记录",
            summary = pendingDeleteTransport?.let { "确定要删除“${it.name}”吗？此操作无法撤销。" },
            onDismissRequest = { pendingDeleteTransport = null },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = { pendingDeleteTransport = null },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "确认删除",
                    onClick = {
                        val target = pendingDeleteTransport
                        pendingDeleteTransport = null
                        target?.let(onDeleteTransportation)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(
                        color = colors.error,
                        textColor = colors.onError,
                    ),
                )
            }
        }

        TopLevelDialog(
            show = pendingDeleteLodging != null,
            title = "删除住宿记录",
            summary = pendingDeleteLodging?.let { "确定要删除“${it.name}”吗？此操作无法撤销。" },
            onDismissRequest = { pendingDeleteLodging = null },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = { pendingDeleteLodging = null },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "确认删除",
                    onClick = {
                        val target = pendingDeleteLodging
                        pendingDeleteLodging = null
                        target?.let(onDeleteLodging)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(
                        color = colors.error,
                        textColor = colors.onError,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
fun CollectionHeader(
    collection: Collection,
    modifier: Modifier = Modifier,
    showTitle: Boolean = false,
    showBack: Boolean = true,
    onBackClick: () -> Unit = {},
    onEditCollection: (() -> Unit)? = null,
    isOfflineFallback: Boolean = false,
    onRetryOffline: (() -> Unit)? = null,
    today: LocalDate = remember {
        kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    },
) {
    val colors = MiuixTheme.colorScheme
    val moment = collectionMoment(collection.startDate, collection.endDate, today)
    val dates = arrowDates(collection.startDate, collection.endDate)
    val checklist = collection.checklists.firstOrNull { it.items.isNotEmpty() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if ((showTitle && showBack) || onEditCollection != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showTitle && showBack) {
                    IconButton(
                        onClick = onBackClick,
                        backgroundColor = colors.surfaceContainer,
                        cornerRadius = 14.dp,
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Back,
                            contentDescription = "返回",
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (onEditCollection != null) {
                    IconButton(
                        onClick = onEditCollection,
                        backgroundColor = colors.primaryContainer,
                        cornerRadius = 14.dp,
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Edit,
                            contentDescription = "编辑行程",
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (isOfflineFallback) {
            CollectionOfflineNoticeBanner(onRetry = onRetryOffline)
        }

        moment.eyebrow?.let {
            Text(
                text = it,
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = colors.primary,
            )
        }
        Text(
            text = collection.name,
            style = AdventureType.display(58.sp).copy(lineHeight = 68.sp),
            color = colors.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )

        val stub = ticketStub(collection.startDate, collection.endDate, today, collection.locations.size)
        val background = colors.background
        val edge = colors.dividerLine
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainer,
            contentColor = colors.onSurfaceContainer,
            border = BorderStroke(1.dp, edge.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .width(116.dp)
                        .padding(start = 20.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stub.figure,
                        style = AdventureType.display(56.sp),
                        color = colors.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = stub.label,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(2.dp)
                        .drawBehind {
                            drawLine(
                                edge,
                                Offset(size.width / 2, 18.dp.toPx()),
                                Offset(size.width / 2, size.height - 18.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                            )
                            val r = 12.dp.toPx()
                            drawCircle(background, r, Offset(size.width / 2, -1.dp.toPx()))
                            drawCircle(background, r, Offset(size.width / 2, size.height + 1.dp.toPx()))
                        },
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = dates ?: "未设日期",
                        style = AdventureType.display(20.sp).copy(lineHeight = 25.sp),
                        color = colors.onSurfaceContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (checklist != null) {
                        val done = checklist.items.count { it.isChecked }
                        Text(
                            text = "${checklist.name} · 已完成 $done/${checklist.items.size}",
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        LinearProgressIndicator(
                            progress = done.toFloat() / checklist.items.size,
                            modifier = Modifier.fillMaxWidth(),
                            height = 6.dp,
                        )
                    } else {
                        val places = collection.locations.size
                        Text(
                            text = "$places 个地点",
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }

        if (collection.description.isNotBlank()) {
            var expanded by rememberSaveable(collection.id) { mutableStateOf(false) }
            val long = collection.description.length > 70 || collection.description.trim().contains('\n')
            if (expanded || !long) {
                CollectionsMarkdownText(
                    markdown = collection.description,
                    style = MiuixTheme.textStyles.body1,
                    color = colors.onSurfaceVariantSummary,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "展开全部描述") { expanded = true },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = plainDescription(collection.description),
                        style = MiuixTheme.textStyles.body1,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = "更多",
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CollectionsMetaChip(
                text = if (collection.isPublic) "🌍 公开" else "🔒 私密",
                tone = CollectionsChipTone.NEUTRAL,
            )
            if (collection.isArchived) {
                CollectionsMetaChip(text = "📦 已归档", tone = CollectionsChipTone.NEUTRAL)
            }
        }
    }
}

@Composable
fun CollectionOfflineNoticeBanner(
    message: String = CollectionDetailViewModel.OFFLINE_NOTICE_MESSAGE,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    text = "重试",
                    onClick = onRetry,
                    minHeight = 34.dp,
                )
            }
        }
    }
}

private fun isTransportationOutOfRange(
    transportation: Transportation,
    collectionStartDate: String?,
    collectionEndDate: String?,
): Boolean {
    if (collectionStartDate == null || collectionEndDate == null) return false
    return !isTransportationInCollectionDateRange(transportation, collectionStartDate, collectionEndDate)
}

private fun isTransportationInCollectionDateRange(
    transportation: Transportation,
    collectionStartDate: String,
    collectionEndDate: String,
): Boolean {
    return try {
        val transportationStart = transportation.date
        val transportationEnd = transportation.endDate ?: transportation.date
        if (transportationStart == null) return true

        val transportationStartIsAllDay = isAllDay(transportationStart)
        val transportationEndIsAllDay = transportationEnd?.let { isAllDay(it) } ?: transportationStartIsAllDay
        val collectionStartIsAllDay = isAllDay(collectionStartDate)
        val collectionEndIsAllDay = isAllDay(collectionEndDate)

        if (transportationStartIsAllDay || transportationEndIsAllDay || collectionStartIsAllDay || collectionEndIsAllDay) {
            val entStartDate = extractDatePortion(transportationStart)
            val entEndDate = extractDatePortion(transportationEnd ?: transportationStart)
            val colStartDate = extractDatePortion(collectionStartDate)
            val colEndDate = extractDatePortion(collectionEndDate)
            entStartDate <= colEndDate && entEndDate >= colStartDate
        } else {
            val entStart = parseDateTimeToComparable(transportationStart)
            val entEnd = parseDateTimeToComparable(transportationEnd ?: transportationStart)
            val colStart = parseDateTimeToComparable(collectionStartDate)
            val colEnd = parseDateTimeToComparable(collectionEndDate)
            entStart <= colEnd && entEnd >= colStart
        }
    } catch (_: Exception) {
        true
    }
}

private fun isAllDay(dateString: String?): Boolean = dateString?.length == 10

private fun extractDatePortion(dateString: String): Int {
    return try {
        val datePart = if (dateString.length > 10) dateString.substring(0, 10) else dateString
        val parts = datePart.split("-")
        if (parts.size >= 3) {
            parts[0].toInt() * 10000 + parts[1].toInt() * 100 + parts[2].toInt()
        } else {
            0
        }
    } catch (_: Exception) {
        0
    }
}

private fun parseDateTimeToComparable(dateString: String): Long {
    return try {
        dateString.replace("T", "").replace(":", "").replace("-", "").replace("Z", "").toLongOrNull() ?: 0L
    } catch (_: Exception) {
        0L
    }
}

@Composable
private fun TabHeading(title: String, onAdd: (() -> Unit)? = null) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
        )
        if (onAdd != null) {
            IconButton(onClick = onAdd) {
                Icon(
                    imageVector = ChinaIcons.Add,
                    contentDescription = "添加$title",
                    tint = colors.onSurface,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyTab(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(26.dp),
    ) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SimpleEntryCard(
    title: String,
    lines: List<String>,
    badge: String?,
    markdown: String? = null,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    kind: String = "项目",
) {
    val colors = MiuixTheme.colorScheme
    var confirmDelete by remember { mutableStateOf(false) }

    TopLevelDialog(
        show = confirmDelete && onDelete != null,
        title = "确定删除此${kind}吗？",
        summary = "“$title”将被删除，此操作无法撤销。",
        onDismissRequest = { confirmDelete = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { confirmDelete = false },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "删除",
                onClick = {
                    confirmDelete = false
                    onDelete?.invoke()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColors(
                    color = colors.error,
                    textColor = colors.onError,
                ),
            )
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (badge != null) {
                    Spacer(Modifier.width(10.dp))
                    CollectionsMetaChip(text = badge, tone = CollectionsChipTone.NEUTRAL)
                }
                if (onDelete != null) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(
                            imageVector = ChinaIcons.Delete,
                            contentDescription = "删除",
                            tint = colors.onSurfaceVariantActions,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
            if (markdown != null) {
                Spacer(Modifier.height(4.dp))
                CollectionsMarkdownText(
                    markdown = markdown,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            lines.forEach { line ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = line,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun LazyListScope.noteItems(
    notes: List<Note>,
    onEdit: (Note) -> Unit,
    onDelete: (Note) -> Unit,
) {
    items(notes, key = { "note-${it.id}" }) { note ->
        SimpleEntryCard(
            title = note.name,
            markdown = note.content?.takeIf { it.isNotBlank() },
            lines = listOfNotNull(note.date?.substringBefore('T')?.takeIf { it.isNotBlank() }),
            badge = null,
            onClick = { onEdit(note) },
            onDelete = { onDelete(note) },
            kind = "笔记",
        )
    }
}

private fun LazyListScope.checklistItems(
    checklists: List<Checklist>,
    onEdit: (Checklist) -> Unit,
    onDelete: (Checklist) -> Unit,
) {
    items(checklists, key = { "checklist-${it.id}" }) { checklist ->
        val done = checklist.items.count { it.isChecked }
        SimpleEntryCard(
            onClick = { onEdit(checklist) },
            onDelete = { onDelete(checklist) },
            kind = "清单",
            title = checklist.name,
            lines = checklist.items.take(4).map { item ->
                (if (item.isChecked) "✓ " else "○ ") + item.name
            } + listOfNotNull(
                "还有 ${checklist.items.size - 4} 项".takeIf { checklist.items.size > 4 },
            ),
            badge = if (checklist.items.isEmpty()) null else "$done / ${checklist.items.size}",
        )
    }
}

private fun plainDescription(markdown: String): String =
    parseMarkdown(markdown).mapNotNull { block ->
        when (block) {
            is MarkdownBlock.Paragraph -> block.spans.joinToString("") { it.text }
            is MarkdownBlock.ListItem -> block.spans.joinToString("") { it.text }
            MarkdownBlock.Rule -> null
        }
    }.joinToString(" ")

@OptIn(ExperimentalTime::class)
@Composable
private fun rememberToday(): LocalDate = remember {
    kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
}

private val EmptyBudgetActions = CollectionBudgetActions(
    onOpenBudgetEditor = {},
    onDismissBudgetEditor = {},
    onBudgetYuanChange = {},
    onBudgetNoteChange = {},
    onSaveBudget = {},
    onOpenNewExpense = {},
    onOpenEditExpense = {},
    onDismissExpenseEditor = {},
    onExpenseTitleChange = {},
    onExpenseAmountChange = {},
    onExpenseCategoryChange = {},
    onExpenseDateChange = {},
    onExpenseNoteChange = {},
    onExpenseLocationChange = {},
    onSaveExpense = {},
    onRequestDeleteExpense = {},
    onDismissDeleteExpense = {},
    onConfirmDeleteExpense = {},
    onRetryLoad = {},
)

@Composable
private fun ChinaTransportationCardBlock(
    transportation: Transportation,
    ext: ChinaTripExtData.Transportation?,
    isOutOfDateRange: Boolean,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoardingTransportCard(
            model = transportation.toBoardingCardUiModel(ext),
            onClick = onEdit,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isOutOfDateRange) {
                CollectionsMetaChip(
                    text = "不在日程日期范围内",
                    tone = CollectionsChipTone.WARNING,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            TextButton(
                text = "编辑",
                onClick = onEdit,
                minHeight = 34.dp,
            )
            Spacer(modifier = Modifier.width(6.dp))
            TextButton(
                text = "删除",
                onClick = onRequestDelete,
                minHeight = 34.dp,
            )
        }
    }
}

private fun LazyListScope.chinaLodgingItems(
    lodging: List<Lodging>,
    lodgingExts: Map<String, ChinaTripExtData.Lodging>,
    onEdit: (Lodging) -> Unit,
    onRequestDelete: (Lodging) -> Unit,
    onDialOrCopyPhone: (String) -> Unit,
) {
    items(lodging, key = { "china-lodging-${it.id}" }) { stay ->
        val ext = lodgingExts[stay.id]
        val phone = ext?.phone?.trim()?.takeIf { it.isNotEmpty() }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LodgingScenicExtCard(
                model = stay.toLodgingExtUiModel(ext),
                onActionClick = { phone?.let(onDialOrCopyPhone) },
                modifier = Modifier.clickable { onEdit(stay) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    text = "编辑",
                    onClick = { onEdit(stay) },
                    minHeight = 34.dp,
                )
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(
                    text = "删除",
                    onClick = { onRequestDelete(stay) },
                    minHeight = 34.dp,
                )
            }
        }
    }
}

@Composable
private fun ChecklistSectionHeading(
    onImportTemplates: () -> Unit,
    onAddChecklist: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "清单",
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            text = "从模板导入",
            onClick = onImportTemplates,
            minHeight = 36.dp,
        )
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(onClick = onAddChecklist) {
            Icon(
                imageVector = ChinaIcons.Add,
                contentDescription = "添加清单",
                tint = colors.onSurface,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun EmptyChecklistImportCard(
    onImportTemplates: () -> Unit,
    onAddChecklist: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(22.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "还没有准备行前清单",
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )
            Text(
                text = "可一键从国内出行模板导入常用证件、数码、自驾或冬季清单，也可手动新建。",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceContainerVariant,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = "手动新建",
                    onClick = onAddChecklist,
                    modifier = Modifier.weight(1f),
                    minHeight = 42.dp,
                )
                TextButton(
                    text = "从模板导入",
                    onClick = onImportTemplates,
                    modifier = Modifier.weight(1f),
                    minHeight = 42.dp,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackingTemplateImportOverlay(
    sheetState: PackingTemplateSheetUiState,
    checklists: List<Checklist>,
    onDismiss: () -> Unit,
    onSelectChecklist: (String) -> Unit,
    onToggleTemplate: (String) -> Unit,
    onConfirmAppend: () -> Unit,
    onRetryLoad: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    TopLevelBottomSheet(
        show = sheetState.isVisible,
        title = "从模板导入行前清单",
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (checklists.size > 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "追加至目标清单（保留原有全部条目）：",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceContainerVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val activeId = sheetState.targetChecklistId ?: checklists.first().id
                        checklists.forEach { list ->
                            val selected = list.id == activeId
                            Box(
                                modifier = Modifier
                                    .squircleBackground(
                                        color = if (selected) colors.primary else colors.secondaryContainer,
                                        cornerRadius = 10.dp,
                                    )
                                    .clickable { onSelectChecklist(list.id) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = list.name,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = if (selected) colors.onPrimary else colors.onSurfaceContainer,
                                )
                            }
                        }
                    }
                }
            }

            when {
                sheetState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(size = 28.dp)
                    }
                }
                sheetState.errorMessage != null && sheetState.templates.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = localizeCollectionMessage(sheetState.errorMessage),
                            style = MiuixTheme.textStyles.body2,
                            color = colors.error,
                        )
                        TextButton(
                            text = "重试",
                            onClick = onRetryLoad,
                        )
                    }
                }
                else -> {
                    PackingTemplatePickerContent(
                        templates = sheetState.templates.map { it.toPackingTemplateUiModel() },
                        selectedIds = sheetState.selectedTemplateIds,
                        onToggleTemplate = onToggleTemplate,
                        onConfirmAppend = onConfirmAppend,
                    )
                }
            }
        }
    }
}

private fun copyAndDialPhone(context: Context, phone: String) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("住宿联系电话", phone))
    }
    runCatching {
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(dialIntent)
    }
}
