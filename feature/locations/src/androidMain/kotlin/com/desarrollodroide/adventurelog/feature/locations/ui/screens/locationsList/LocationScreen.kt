package com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cash.paging.LoadStateError
import app.cash.paging.LoadStateLoading
import app.cash.paging.LoadStateNotLoading
import app.cash.paging.compose.LazyPagingItems
import app.cash.paging.compose.collectAsLazyPagingItems
import app.cash.paging.compose.itemKey
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.model.UserStats
import com.desarrollodroide.adventurelog.feature.locations.localizeLocationMessage
import com.desarrollodroide.adventurelog.feature.locations.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.locations.model.LocationSortField
import com.desarrollodroide.adventurelog.feature.locations.model.VisitedFilter
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationListCard
import com.adventurelog.china.ui.components.AmapEnhancePill
import com.adventurelog.china.ui.components.ManageCollectionsSheet
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationPhotoCard
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsErrorCard
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsFilterBottomSheet
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsIconBadge
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsLoadingBox
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsThemeHost
import com.desarrollodroide.adventurelog.feature.locations.ui.components.categories.ManageCategoriesDialog
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel.CategoriesState
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.PrivateLocationShareDialog
import com.desarrollodroide.adventurelog.feature.ui.components.rememberShellAction
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LocationListScreen(
    onAdventureClick: (Location) -> Unit = { },
    onAddAdventureClick: () -> Unit = { },
    onEditAdventure: (Location) -> Unit = { },
    onAddPhoto: (Location) -> Unit = onEditAdventure,
    /**
     * Called once with the first place the list loads. Two-pane callers use it to fill the detail
     * side, which otherwise sits empty until something is tapped.
     */
    onFirstLoaded: (Location) -> Unit = { },
    /**
     * Called with the id of a place that has just been deleted. A two-pane caller showing that
     * place has to drop it: the pane kept a place that no longer existed (measured).
     */
    onPlaceDeleted: (String) -> Unit = { },
    hasAmapKey: Boolean = true,
    onConfigureAmapKey: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: LocationsViewModel = koinViewModel(),
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val actualSearchQuery by viewModel.actualSearchQuery.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val countryGroups by viewModel.countryGroups.collectAsStateWithLifecycle()
    val showFilters by viewModel.showFilters.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val tagsState by viewModel.tags.collectAsStateWithLifecycle()
    val countrySortAvailable by viewModel.countrySortAvailable.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val collectionsLoading by viewModel.collectionsLoading.collectAsStateWithLifecycle()
    val pagingItems = viewModel.adventuresPagingData.collectAsLazyPagingItems()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val deleteState by viewModel.deleteState.collectAsStateWithLifecycle()
    val updateCollectionsState by viewModel.updateCollectionsState.collectAsStateWithLifecycle()
    val categoryOperationState by viewModel.categoryOperationState.collectAsStateWithLifecycle()

    var locationToManageCollections by remember { mutableStateOf<Location?>(null) }
    var privateShareTarget by remember { mutableStateOf<Location?>(null) }
    var showSort by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }
    var showManageCategories by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val libraryCounts by viewModel.libraryCounts.collectAsStateWithLifecycle()

    var announcedFirst by remember { mutableStateOf(false) }
    LaunchedEffect(pagingItems.itemCount, announcedFirst) {
        if (!announcedFirst && pagingItems.itemCount > 0) {
            pagingItems.peek(0)?.let {
                announcedFirst = true
                onFirstLoaded(it)
            }
        }
    }

    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(localizeLocationMessage(it))
            viewModel.clearActionMessage()
        }
    }

    LaunchedEffect(showFilters) {
        if (showFilters) viewModel.loadTags()
    }

    LaunchedEffect(pagingItems.loadState.refresh) {
        val refresh = pagingItems.loadState.refresh
        if (refreshHasEnded(refresh)) viewModel.onRefreshComplete()
        if (refresh is LoadStateNotLoading) {
            viewModel.loadLibraryCounts()
        }
        if (refresh is LoadStateError && pagingItems.itemCount > 0) {
            snackbarHostState.showSnackbar(localizeLocationMessage(placesLoadErrorMessage(refresh.error)))
        }
    }

    LaunchedEffect(deleteState) {
        when (val state = deleteState) {
            is LocationsViewModel.DeleteState.Success -> {
                onPlaceDeleted(state.locationId)
                pagingItems.refresh()
                snackbarHostState.showSnackbar("地点已删除")
                viewModel.clearDeleteState()
            }

            is LocationsViewModel.DeleteState.Error -> {
                snackbarHostState.showSnackbar("删除失败：${localizeLocationMessage(state.message)}")
                viewModel.clearDeleteState()
            }

            else -> Unit
        }
    }

    LaunchedEffect(updateCollectionsState) {
        when (val state = updateCollectionsState) {
            is LocationsViewModel.UpdateCollectionsState.Success -> {
                pagingItems.refresh()
                snackbarHostState.showSnackbar("所属行程已更新")
                viewModel.clearUpdateCollectionsState()
            }

            is LocationsViewModel.UpdateCollectionsState.Error -> {
                snackbarHostState.showSnackbar("更新行程失败：${localizeLocationMessage(state.message)}")
                viewModel.clearUpdateCollectionsState()
            }

            else -> Unit
        }
    }

    LaunchedEffect(categoryOperationState) {
        when (val state = categoryOperationState) {
            is LocationsViewModel.CategoryOperationState.Success -> {
                snackbarHostState.showSnackbar("分类操作成功")
                viewModel.clearCategoryOperationState()
            }

            is LocationsViewModel.CategoryOperationState.Error -> {
                snackbarHostState.showSnackbar("操作失败：${localizeLocationMessage(state.message)}")
                viewModel.clearCategoryOperationState()
            }

            else -> Unit
        }
    }

    LocationsThemeHost {
        AdventureListContent(
            pagingItems = pagingItems,
            searchQuery = searchQuery,
            actualSearchQuery = actualSearchQuery,
            activeFilterCount = viewModel.activeFilterCount(),
            collections = collections,
            isRefreshing = isRefreshing,
            snackbarHostState = snackbarHostState,
            onAdventureClick = { adventure ->
                viewModel.selectLocation(adventure)
                onAdventureClick(adventure)
            },
            onAddAdventureClick = onAddAdventureClick,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onSearchSubmit = viewModel::executeSearch,
            onShowFilters = viewModel::showFilters,
            onEditAdventure = onEditAdventure,
            onAddPhoto = onAddPhoto,
            onDuplicateAdventure = viewModel::duplicateLocation,
            onShareAdventure = { adventure ->
                if (adventure.isPublic) {
                    viewModel.shareLocation(adventure)
                } else {
                    privateShareTarget = adventure
                }
            },
            onDeleteAdventure = { adventure ->
                viewModel.deleteAdventure(adventure.id)
            },
            libraryCounts = libraryCounts,
            visitedFilter = filters.visitedFilter,
            onVisitedFilterChange = { viewModel.onFiltersChanged(filters.copy(visitedFilter = it)) },
            categoryNames = filters.categoryNames.map { name ->
                val display = (categoriesState as? CategoriesState.Success)
                    ?.categories
                    ?.firstOrNull { it.name == name }
                    ?.displayName ?: name
                localizedCategoryDisplayName(display)
            },
            sortField = filters.sortField,
            sortDirection = filters.sortDirection,
            onShowSort = { showSort = true },
            countryGroups = countryGroups,
            onShowCategories = { showCategories = true },
            onManageCollections = { adventure -> locationToManageCollections = adventure },
            onRefresh = {
                viewModel.refresh()
                pagingItems.refresh()
            },
            hasAmapKey = hasAmapKey,
            onConfigureAmapKey = onConfigureAmapKey,
            overlays = {
                LocationsFilterBottomSheet(
                    show = showFilters,
                    filters = filters,
                    categoriesState = categoriesState,
                    tagsState = tagsState,
                    onRetryLoadTags = viewModel::loadTags,
                    onFiltersChanged = viewModel::onFiltersChanged,
                    onDismiss = viewModel::hideFilters,
                    onManageCategoriesClick = { viewModel.retryLoadCategories() },
                    onRetryLoadCategories = viewModel::retryLoadCategories,
                    onAddCategory = viewModel::createCategory,
                    onUpdateCategory = viewModel::updateCategory,
                    onDeleteCategory = viewModel::deleteCategory,
                )

                PlacesCategorySheet(
                    show = showCategories,
                    categoriesState = categoriesState,
                    selected = filters.categoryNames,
                    onChange = { viewModel.onFiltersChanged(filters.copy(categoryNames = it)) },
                    onManage = { showManageCategories = true },
                    onRetry = viewModel::retryLoadCategories,
                    onDismiss = { showCategories = false },
                )

                ManageCategoriesDialog(
                    show = showManageCategories,
                    categoriesState = categoriesState,
                    onDismiss = { showManageCategories = false },
                    onAddCategory = viewModel::createCategory,
                    onEditCategory = viewModel::updateCategory,
                    onDeleteCategory = viewModel::deleteCategory,
                    onRetryLoadCategories = viewModel::retryLoadCategories,
                )

                PlacesSortSheet(
                    show = showSort,
                    sortField = filters.sortField,
                    sortDirection = filters.sortDirection,
                    onChange = { field, direction ->
                        viewModel.onFiltersChanged(filters.copy(sortField = field, sortDirection = direction))
                    },
                    onDismiss = { showSort = false },
                    fields = if (countrySortAvailable) {
                        LocationSortField.entries
                    } else {
                        LocationSortField.entries - LocationSortField.COUNTRY
                    },
                )

                ManageCollectionsSheet(
                    location = locationToManageCollections,
                    allCollections = collections,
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
            },
            modifier = modifier,
        )
    }
}

@Composable
private fun AdventureListContent(
    pagingItems: LazyPagingItems<Location>,
    searchQuery: String,
    actualSearchQuery: String,
    activeFilterCount: Int,
    collections: List<UltraSlimCollection>,
    isRefreshing: Boolean,
    snackbarHostState: SnackbarHostState,
    onAdventureClick: (Location) -> Unit,
    onAddAdventureClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onShowFilters: () -> Unit,
    onEditAdventure: (Location) -> Unit,
    onAddPhoto: (Location) -> Unit = onEditAdventure,
    onDuplicateAdventure: (Location) -> Unit,
    onShareAdventure: (Location) -> Unit,
    onDeleteAdventure: (Location) -> Unit,
    onManageCollections: (Location) -> Unit,
    onRefresh: () -> Unit,
    libraryCounts: UserStats? = null,
    visitedFilter: VisitedFilter = VisitedFilter.ALL,
    onVisitedFilterChange: (VisitedFilter) -> Unit = {},
    categoryNames: List<String> = emptyList(),
    sortField: LocationSortField = LocationSortField.UPDATED_AT,
    sortDirection: SortDirection = SortDirection.DESCENDING,
    onShowSort: () -> Unit = onShowFilters,
    countryGroups: LocationsViewModel.CountryGroupsState? = null,
    onShowCategories: () -> Unit = onShowFilters,
    hasAmapKey: Boolean = true,
    onConfigureAmapKey: (() -> Unit)? = null,
    overlays: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val pullToRefreshState = rememberPullToRefreshState()
    val handedToShell = rememberShellAction(ChinaIcons.Add, "添加地点", onAddAdventureClick)
    val (view, onViewChange) = rememberPlacesView()
    val colors = MiuixTheme.colorScheme

    Scaffold(
        modifier = modifier,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                val showAmapEntry = !hasAmapKey && onConfigureAmapKey != null
                if (libraryCounts != null || showAmapEntry) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 16.dp, top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            libraryCounts?.let { counts ->
                                Text(
                                    text = buildString {
                                        append(counts.locationCount)
                                        append(" 个地点")
                                        if (counts.visitedCountryCount > 0) {
                                            append(" · ")
                                            append(counts.visitedCountryCount)
                                            append(" 个已访国家")
                                        }
                                    },
                                    style = MiuixTheme.textStyles.footnote1,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                        }
                        if (showAmapEntry) {
                            AmapEnhancePill(onClick = onConfigureAmapKey)
                        }
                    }
                }

                val sortChanged = sortField != LocationSortField.UPDATED_AT || sortDirection != SortDirection.DESCENDING
                val sheetFilterCount = activeFilterCount -
                    (if (visitedFilter != VisitedFilter.ALL) 1 else 0) -
                    (if (sortChanged) 1 else 0)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LocationsSearchBar(
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        onSearchSubmit = onSearchSubmit,
                        appliedQuery = actualSearchQuery,
                        placeholder = "搜索地点",
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    PlacesViewToggle(view, onViewChange)
                }

                VisitedFilterGroup(
                    counts = libraryCounts,
                    selected = visitedFilter,
                    onSelect = onVisitedFilterChange,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )

                PlacesFilterChips(
                    sheetFilterCount = sheetFilterCount,
                    categoryNames = categoryNames,
                    sortField = sortField,
                    sortDirection = sortDirection,
                    onOpen = onShowFilters,
                    onOpenSort = onShowSort,
                    onOpenCategories = onShowCategories,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        },
        floatingActionButton = {
            if (!handedToShell) {
                FloatingActionButton(
                    onClick = onAddAdventureClick,
                    containerColor = colors.primary,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Add,
                        contentDescription = "添加地点",
                        tint = colors.onPrimary,
                    )
                }
            }
        },
        snackbarHost = { FloatingBottomBarSnackbarHost(state = snackbarHostState) },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { paddingValues ->
        PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            pullToRefreshState = pullToRefreshState,
            refreshTexts = listOf("下拉刷新", "松开刷新", "正在刷新…", "刷新成功"),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
        ) {
            when {
                countryGroups != null -> when (countryGroups) {
                    is LocationsViewModel.CountryGroupsState.Loading -> CountryGroupsLoading()
                    is LocationsViewModel.CountryGroupsState.Error -> LocationsErrorCard(
                        message = countryGroups.message,
                        onRetry = onRefresh,
                        modifier = Modifier.fillMaxSize(),
                    )
                    is LocationsViewModel.CountryGroupsState.Ready -> if (countryGroups.groups.isEmpty()) {
                        NoSearchResultsState(
                            searchQuery = actualSearchQuery,
                            hasFilters = activeFilterCount > 0,
                        )
                    } else {
                        CountryGroupedList(
                            groups = countryGroups.groups,
                            onPlaceClick = onAdventureClick,
                            onEdit = onEditAdventure,
                            onAddPhoto = onAddPhoto,
                            onDuplicate = onDuplicateAdventure,
                            onShare = onShareAdventure,
                            onDelete = onDeleteAdventure,
                            onManageCollections = onManageCollections,
                        )
                    }
                }

                isRefreshing && pagingItems.itemCount > 0 -> {
                    AdventuresPagingList(
                        pagingItems = pagingItems,
                        view = view,
                        collections = collections,
                        onAdventureClick = onAdventureClick,
                        onEditAdventure = onEditAdventure,
                        onAddPhoto = onAddPhoto,
                        onDuplicateAdventure = onDuplicateAdventure,
                        onShareAdventure = onShareAdventure,
                        onDeleteAdventure = onDeleteAdventure,
                        onManageCollections = onManageCollections,
                    )
                }

                pagingItems.loadState.refresh is LoadStateLoading -> {
                    LocationsLoadingBox(
                        message = "正在加载地点…",
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                pagingItems.loadState.refresh is LoadStateError && pagingItems.itemCount > 0 -> {
                    AdventuresPagingList(
                        pagingItems = pagingItems,
                        view = view,
                        collections = collections,
                        onAdventureClick = onAdventureClick,
                        onEditAdventure = onEditAdventure,
                        onAddPhoto = onAddPhoto,
                        onDuplicateAdventure = onDuplicateAdventure,
                        onShareAdventure = onShareAdventure,
                        onDeleteAdventure = onDeleteAdventure,
                        onManageCollections = onManageCollections,
                    )
                }

                pagingItems.loadState.refresh is LoadStateError -> {
                    val error = pagingItems.loadState.refresh as LoadStateError
                    LocationsErrorCard(
                        message = placesLoadErrorMessage(error.error),
                        onRetry = { pagingItems.retry() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                pagingItems.loadState.refresh is LoadStateNotLoading -> {
                    when {
                        pagingItems.itemCount == 0 && actualSearchQuery.isEmpty() && activeFilterCount == 0 -> {
                            EmptyState()
                        }

                        pagingItems.itemCount == 0 -> {
                            NoSearchResultsState(
                                searchQuery = actualSearchQuery,
                                hasFilters = activeFilterCount > 0,
                            )
                        }

                        else -> {
                            AdventuresPagingList(
                                pagingItems = pagingItems,
                                view = view,
                                collections = collections,
                                onAdventureClick = onAdventureClick,
                                onEditAdventure = onEditAdventure,
                                onAddPhoto = onAddPhoto,
                                onDuplicateAdventure = onDuplicateAdventure,
                                onShareAdventure = onShareAdventure,
                                onDeleteAdventure = onDeleteAdventure,
                                onManageCollections = onManageCollections,
                            )
                        }
                    }
                }
            }
        }

        // TopLevelBottomSheet 与 TopLevelDialog 均使用独立 Dialog 宿主，悬浮于主壳层底栏之上
        overlays()
    }
}

@Composable
private fun LocationsSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    appliedQuery: String,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val hasActiveText = searchQuery.isNotEmpty() || appliedQuery.isNotEmpty()
    LocationsTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        label = placeholder,
        useLabelAsPlaceholder = true,
        singleLine = true,
        leadingIcon = ChinaIcons.Search,
        trailingIcon = if (hasActiveText) {
            {
                IconButton(
                    onClick = {
                        onSearchQueryChange("")
                        onSearchSubmit()
                        focusManager.clearFocus()
                    },
                ) {
                    Icon(
                        imageVector = ChinaIcons.Clear,
                        contentDescription = "清除搜索",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else null,
        cornerRadius = 15.dp,
        insideMargin = DpSize(12.dp, 12.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                onSearchSubmit()
                focusManager.clearFocus()
            },
        ),
        modifier = modifier,
    )
}

@Composable
private fun AdventuresPagingList(
    pagingItems: LazyPagingItems<Location>,
    view: PlacesView,
    collections: List<UltraSlimCollection>,
    onAdventureClick: (Location) -> Unit,
    onEditAdventure: (Location) -> Unit,
    onAddPhoto: (Location) -> Unit = onEditAdventure,
    onDuplicateAdventure: (Location) -> Unit,
    onShareAdventure: (Location) -> Unit,
    onDeleteAdventure: (Location) -> Unit,
    onManageCollections: (Location) -> Unit,
) {
    if (view == PlacesView.PHOTOS) {
        PlacesPhotoGrid(
            pagingItems = pagingItems,
            collections = collections,
            onAdventureClick = onAdventureClick,
            onEditAdventure = onEditAdventure,
            onAddPhoto = onAddPhoto,
            onDuplicateAdventure = onDuplicateAdventure,
            onShareAdventure = onShareAdventure,
            onDeleteAdventure = onDeleteAdventure,
            onManageCollections = onManageCollections,
        )
        return
    }
    ContentColumn {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                count = pagingItems.itemCount,
                key = pagingItems.itemKey { it.id },
            ) { index ->
                val adventure = pagingItems[index]
                if (adventure != null) {
                    LocationListCard(
                        location = adventure,
                        onClick = { onAdventureClick(adventure) },
                        onEdit = { onEditAdventure(adventure) },
                        onAddPhoto = { onAddPhoto(adventure) },
                        onDuplicate = { onDuplicateAdventure(adventure) },
                        onShare = { onShareAdventure(adventure) },
                        onDelete = { onDeleteAdventure(adventure) },
                        onManageCollections = { onManageCollections(adventure) },
                    )
                }
            }

            when (val append = pagingItems.loadState.append) {
                is LoadStateLoading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(size = 24.dp)
                    }
                }

                is LoadStateError -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = localizeLocationMessage(placesLoadErrorMessage(append.error)),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.error,
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun PlacesPhotoGrid(
    pagingItems: LazyPagingItems<Location>,
    collections: List<UltraSlimCollection>,
    onAdventureClick: (Location) -> Unit,
    onEditAdventure: (Location) -> Unit,
    onAddPhoto: (Location) -> Unit,
    onDuplicateAdventure: (Location) -> Unit,
    onShareAdventure: (Location) -> Unit,
    onDeleteAdventure: (Location) -> Unit,
    onManageCollections: (Location) -> Unit,
) {
    ContentColumn {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(count = pagingItems.itemCount, key = pagingItems.itemKey { it.id }) { index ->
                val adventure = pagingItems[index]
                if (adventure != null) {
                    LocationPhotoCard(
                        location = adventure,
                        collections = collections,
                        onClick = { onAdventureClick(adventure) },
                        onEdit = { onEditAdventure(adventure) },
                        onAddPhoto = { onAddPhoto(adventure) },
                        onDuplicate = { onDuplicateAdventure(adventure) },
                        onShare = { onShareAdventure(adventure) },
                        onDelete = { onDeleteAdventure(adventure) },
                        onManageCollections = { onManageCollections(adventure) },
                    )
                }
            }
            when (val append = pagingItems.loadState.append) {
                is LoadStateLoading -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(size = 24.dp)
                    }
                }

                is LoadStateError -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = localizeLocationMessage(placesLoadErrorMessage(append.error)),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.error,
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun EmptyState() {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            insideMargin = PaddingValues(24.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LocationsIconBadge(
                    icon = ChinaIcons.Location,
                    size = 56.dp,
                    iconSize = 28.dp,
                    cornerRadius = 16.dp,
                )
                Text(
                    text = "暂无地点",
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                )
                Text(
                    text = "点击 + 添加第一个地点——去过的地方，或计划要去的地方。",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun NoSearchResultsState(
    searchQuery: String,
    hasFilters: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            insideMargin = PaddingValues(24.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LocationsIconBadge(
                    icon = ChinaIcons.Search,
                    size = 52.dp,
                    iconSize = 24.dp,
                    cornerRadius = 15.dp,
                )
                Text(
                    text = when {
                        searchQuery.isNotEmpty() && hasFilters -> "当前筛选条件下未找到“$searchQuery”的相关结果"
                        searchQuery.isNotEmpty() -> "未找到“$searchQuery”的相关结果"
                        else -> "当前筛选条件下暂无结果"
                    },
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (hasFilters) "试试调整筛选条件或搜索词" else "试试换个关键词搜索",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
