package com.desarrollodroide.adventurelog.feature.collections.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cash.paging.LoadStateError
import app.cash.paging.LoadStateLoading
import app.cash.paging.LoadStateNotLoading
import app.cash.paging.compose.LazyPagingItems
import app.cash.paging.compose.collectAsLazyPagingItems
import com.desarrollodroide.adventurelog.feature.collections.model.sortedWith
import com.desarrollodroide.adventurelog.core.model.CollectionExport
import com.desarrollodroide.adventurelog.core.model.CollectionInvite
import com.desarrollodroide.adventurelog.core.model.TripStatus
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.model.ownedBy
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionsHeader
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionSortOptions
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionsTab
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionsTabContent
import com.desarrollodroide.adventurelog.feature.collections.model.collectionsHeader
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsChipTone
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsErrorCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFilterSheet
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsIconBadge
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsListTabs
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLoadingBox
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsMetaChip
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsPullableStateBox
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsSearchBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsSearchBarAction
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsThemeHost
import com.desarrollodroide.adventurelog.feature.collections.ui.components.ShareCollectionSheet
import com.desarrollodroide.adventurelog.feature.collections.ui.components.SlimCollectionItem
import com.desarrollodroide.adventurelog.feature.collections.ui.components.StatusOptions
import com.desarrollodroide.adventurelog.feature.collections.ui.state.collectionsLoadErrorMessage
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.CollectionsViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.components.rememberShellAction
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.session.rememberCurrentUserId
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun CollectionsScreen(
    onCollectionClick: (String, String) -> Unit = { _, _ -> },
    onAddCollectionClick: () -> Unit = { },
    onEditCollection: (UltraSlimCollection) -> Unit = { },
    onPagingItemsReady: (LazyPagingItems<UltraSlimCollection>) -> Unit = { },
    onFirstLoaded: (UltraSlimCollection) -> Unit = { },
    onCollectionDeleted: (String) -> Unit = { },
    openInvites: Boolean = false,
    onInvitesOpened: () -> Unit = { },
    modifier: Modifier = Modifier,
    viewModel: CollectionsViewModel = koinViewModel(),
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOptions by viewModel.sortOptions.collectAsStateWithLifecycle()
    val showSortSheet by viewModel.showSortSheet.collectAsStateWithLifecycle()
    val pagingItems = viewModel.collectionsPagingData.collectAsLazyPagingItems()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val deleteState by viewModel.deleteState.collectAsStateWithLifecycle()
    val collectionCount by viewModel.collectionCount.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val pendingInvites by viewModel.pendingInvites.collectAsStateWithLifecycle()
    val sharing by viewModel.sharing.collectAsStateWithLifecycle()
    val busyLabel by viewModel.busyLabel.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val tabContent by viewModel.tabContent.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var announcedFirst by remember { mutableStateOf(false) }
    LaunchedEffect(pagingItems.itemCount, announcedFirst) {
        if (!announcedFirst && pagingItems.itemCount > 0) {
            pagingItems.peek(0)?.let {
                announcedFirst = true
                onFirstLoaded(it)
            }
        }
    }

    var collectionToDelete by remember { mutableStateOf<UltraSlimCollection?>(null) }
    // A private trip's share link answers 404 for whoever scans it, so the card is asked for
    // before it is made rather than after somebody has tried the code.
    var privateShareTarget by remember { mutableStateOf<UltraSlimCollection?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentUserId = rememberCurrentUserId()

    LaunchedEffect(openInvites) {
        if (openInvites) {
            viewModel.showInvites()
            onInvitesOpened()
        }
    }

    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(localizeCollectionMessage(it))
            viewModel.clearActionMessage()
        }
    }

    LaunchedEffect(pagingItems) {
        onPagingItemsReady(pagingItems)
    }

    LaunchedEffect(deleteState) {
        when (val state = deleteState) {
            is CollectionsViewModel.DeleteState.Success -> {
                onCollectionDeleted(state.collectionId)
                pagingItems.refresh()
                snackbarHostState.showSnackbar("行程已删除")
                viewModel.clearDeleteState()
            }

            is CollectionsViewModel.DeleteState.Error -> {
                snackbarHostState.showSnackbar("错误：${localizeCollectionMessage(state.message)}")
                viewModel.clearDeleteState()
            }

            else -> Unit
        }
    }

    CollectionsThemeHost {
        CollectionsContent(
            pagingItems = pagingItems,
            searchQuery = searchQuery,
            sortOptions = sortOptions,
            activeFilterCount = viewModel.activeFilterCount(),
            isRefreshing = isRefreshing,
            snackbarHostState = snackbarHostState,
            onCollectionClick = onCollectionClick,
            onAddCollectionClick = onAddCollectionClick,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onShowSort = viewModel::showSortSheet,
            onEditCollection = onEditCollection,
            onDeleteCollection = { collection -> collectionToDelete = collection },
            onRefresh = {
                viewModel.refresh()
                pagingItems.refresh()
            },
            tab = tab,
            onTabSelected = viewModel::onTabSelected,
            tabContent = tabContent,
            onRespondToInvite = viewModel::respondToInvite,
            onShareCollection = { collection ->
                if (collection.isPublic) {
                    viewModel.exportCollection(collection, CollectionExport.SHARE_CARD)
                } else {
                    privateShareTarget = collection
                }
            },
            onShareWithPeople = viewModel::openSharing,
            onDuplicateCollection = viewModel::duplicateCollection,
            onArchiveCollection = { viewModel.setArchived(it, !it.isArchived) },
            onDownloadPdf = { viewModel.exportCollection(it, CollectionExport.PDF) },
            onExportZip = { viewModel.exportCollection(it, CollectionExport.ZIP) },
            busyLabel = busyLabel,
            currentUserId = currentUserId,
            collectionCount = collectionCount,
            pendingInvites = pendingInvites,
            statusFilter = statusFilter,
            onStatusFilterChanged = viewModel::onStatusFilterChanged,
            overlays = {
                ShareCollectionSheet(
                    show = sharing != null,
                    collectionName = sharing?.collectionName.orEmpty(),
                    state = sharing?.state ?: com.desarrollodroide.adventurelog.feature.collections.ui.components.ShareSheetState(),
                    onInvite = viewModel::invite,
                    onRevoke = viewModel::revoke,
                    onUnshare = viewModel::unshare,
                    onRetry = { viewModel.retrySharing() },
                    onDismiss = viewModel::closeSharing,
                )

                CollectionsFilterSheet(
                    show = showSortSheet,
                    tab = tab,
                    onTabSelected = viewModel::onTabSelected,
                    statusFilter = statusFilter,
                    onStatusFilterChanged = viewModel::onStatusFilterChanged,
                    sortOptions = sortOptions,
                    onSortOptionsChanged = viewModel::onSortOptionsChanged,
                    onReset = {
                        viewModel.onStatusFilterChanged(null)
                        viewModel.onSortOptionsChanged(CollectionSortOptions())
                    },
                    onDismiss = viewModel::hideSortSheet,
                )

                TopLevelDialog(
                    show = privateShareTarget != null,
                    title = "当前行程为私密",
                    summary = "当前行程为私密，他人扫码将无法打开网页。",
                    onDismissRequest = { privateShareTarget = null },
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextButton(
                            text = "生成纯图文卡片（不含二维码，推荐）",
                            onClick = {
                                val target = privateShareTarget
                                privateShareTarget = null
                                target?.let {
                                    viewModel.exportCollection(it, CollectionExport.SHARE_CARD, includeQr = false)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                        TextButton(
                            text = "仍附带链接二维码",
                            onClick = {
                                val target = privateShareTarget
                                privateShareTarget = null
                                target?.let {
                                    viewModel.exportCollection(it, CollectionExport.SHARE_CARD, includeQr = true)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(
                            text = "取消",
                            onClick = { privateShareTarget = null },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                TopLevelDialog(
                    show = collectionToDelete != null,
                    title = "删除行程",
                    summary = collectionToDelete?.let { "确定要删除“${it.name}”吗？此操作无法撤销。" },
                    onDismissRequest = { collectionToDelete = null },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(
                            text = "取消",
                            onClick = { collectionToDelete = null },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "删除",
                            onClick = {
                                val target = collectionToDelete
                                collectionToDelete = null
                                target?.let { viewModel.deleteCollection(it.id) }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColors(
                                color = MiuixTheme.colorScheme.error,
                                textColor = MiuixTheme.colorScheme.onError,
                            ),
                        )
                    }
                }
            },
            modifier = modifier,
        )
    }
}

@Composable
private fun CollectionsContent(
    pagingItems: LazyPagingItems<UltraSlimCollection>,
    searchQuery: String,
    sortOptions: CollectionSortOptions = CollectionSortOptions(),
    activeFilterCount: Int,
    isRefreshing: Boolean,
    snackbarHostState: SnackbarHostState,
    onCollectionClick: (String, String) -> Unit,
    onAddCollectionClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onShowSort: () -> Unit,
    onEditCollection: (UltraSlimCollection) -> Unit,
    onDeleteCollection: (UltraSlimCollection) -> Unit,
    onRefresh: () -> Unit,
    tab: CollectionsTab = CollectionsTab.MINE,
    onTabSelected: (CollectionsTab) -> Unit = {},
    tabContent: CollectionsTabContent = CollectionsTabContent(),
    onRespondToInvite: (CollectionInvite, Boolean) -> Unit = { _, _ -> },
    onShareCollection: (UltraSlimCollection) -> Unit = {},
    onShareWithPeople: (UltraSlimCollection) -> Unit = {},
    onDuplicateCollection: (UltraSlimCollection) -> Unit = {},
    onArchiveCollection: (UltraSlimCollection) -> Unit = {},
    onDownloadPdf: (UltraSlimCollection) -> Unit = {},
    onExportZip: (UltraSlimCollection) -> Unit = {},
    busyLabel: String? = null,
    currentUserId: String? = null,
    collectionCount: Int = 0,
    pendingInvites: List<CollectionInvite> = emptyList(),
    statusFilter: TripStatus? = null,
    onStatusFilterChanged: (TripStatus?) -> Unit = {},
    overlays: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val pullToRefreshState = rememberPullToRefreshState()
    val handedToShell = rememberShellAction(ChinaIcons.Add, "新建行程", onAddCollectionClick)
    val colors = MiuixTheme.colorScheme

    Scaffold(
        modifier = modifier,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = localizeCollectionsHeader(collectionsHeader(tab, collectionCount, tabContent)),
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 20.dp, top = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CollectionsSearchBar(
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        placeholder = "搜索行程",
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    val sheetFilterCount = activeFilterCount - if (tab != CollectionsTab.MINE) 1 else 0
                    CollectionsSearchBarAction(
                        icon = ChinaIcons.Tune,
                        contentDescription = "筛选与排序",
                        active = sheetFilterCount > 0,
                        badgeCount = sheetFilterCount,
                        onClick = onShowSort,
                    )
                }

                CollectionsListTabs(
                    selected = tab,
                    pendingInvites = pendingInvites.size,
                    onSelect = onTabSelected,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )

                ActiveFilters(
                    tab = CollectionsTab.MINE,
                    statusFilter = statusFilter,
                    onClearTab = {},
                    onClearStatus = { onStatusFilterChanged(null) },
                )
            }
        },
        floatingActionButton = {
            if (!handedToShell) {
                FloatingActionButton(
                    onClick = onAddCollectionClick,
                    containerColor = colors.primary,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Add,
                        contentDescription = "新建行程",
                        tint = colors.onPrimary,
                    )
                }
            }
        },
        snackbarHost = { FloatingBottomBarSnackbarHost(state = snackbarHostState) },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
        ) {
            PullToRefresh(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                pullToRefreshState = pullToRefreshState,
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    tab != CollectionsTab.MINE -> {
                        TabContentList(
                            tab = tab,
                            content = tabContent,
                            onCollectionClick = onCollectionClick,
                            onRespondToInvite = onRespondToInvite,
                            onEditCollection = onEditCollection,
                            onDeleteCollection = onDeleteCollection,
                            onShareCollection = onShareCollection,
                            onShareWithPeople = onShareWithPeople,
                            onDuplicateCollection = onDuplicateCollection,
                            onArchiveCollection = onArchiveCollection,
                            onDownloadPdf = onDownloadPdf,
                            onExportZip = onExportZip,
                            busyLabel = busyLabel,
                            currentUserId = currentUserId,
                        )
                    }

                    isRefreshing && pagingItems.itemCount > 0 -> {
                        CollectionsPagingList(
                            pagingItems = pagingItems,
                            sortOptions = sortOptions,
                            onCollectionClick = onCollectionClick,
                            onEditCollection = onEditCollection,
                            onDeleteCollection = onDeleteCollection,
                            onShareCollection = onShareCollection,
                            onShareWithPeople = onShareWithPeople,
                            onDuplicateCollection = onDuplicateCollection,
                            onArchiveCollection = onArchiveCollection,
                            onDownloadPdf = onDownloadPdf,
                            onExportZip = onExportZip,
                            busyLabel = busyLabel,
                            currentUserId = currentUserId,
                        )
                    }

                    pagingItems.loadState.refresh is LoadStateLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CollectionsLoadingBox(message = "正在加载行程…")
                        }
                    }

                    pagingItems.loadState.refresh is LoadStateError -> {
                        val error = pagingItems.loadState.refresh as LoadStateError
                        CollectionsErrorCard(
                            message = collectionsLoadErrorMessage(error.error),
                            onRetry = { pagingItems.retry() },
                        )
                    }

                    pagingItems.loadState.refresh is LoadStateNotLoading -> {
                        when {
                            pagingItems.itemCount == 0 &&
                                searchQuery.isEmpty() && statusFilter == null -> {
                                EmptyState()
                            }

                            pagingItems.itemCount == 0 -> {
                                NoSearchResultsState(
                                    searchQuery = searchQuery,
                                    statusFilter = statusFilter,
                                )
                            }

                            else -> {
                                CollectionsPagingList(
                                    pagingItems = pagingItems,
                                    sortOptions = sortOptions,
                                    onCollectionClick = onCollectionClick,
                                    onEditCollection = onEditCollection,
                                    onDeleteCollection = onDeleteCollection,
                                    onShareCollection = onShareCollection,
                                    onShareWithPeople = onShareWithPeople,
                                    onDuplicateCollection = onDuplicateCollection,
                                    onArchiveCollection = onArchiveCollection,
                                    onDownloadPdf = onDownloadPdf,
                                    onExportZip = onExportZip,
                                    busyLabel = busyLabel,
                                    currentUserId = currentUserId,
                                )
                            }
                        }
                    }
                }
            }
            overlays()
        }
    }
}

@Composable
private fun CollectionsPagingList(
    pagingItems: LazyPagingItems<UltraSlimCollection>,
    sortOptions: CollectionSortOptions = CollectionSortOptions(),
    onCollectionClick: (String, String) -> Unit,
    onEditCollection: (UltraSlimCollection) -> Unit,
    onDeleteCollection: (UltraSlimCollection) -> Unit,
    onShareCollection: (UltraSlimCollection) -> Unit = {},
    onShareWithPeople: (UltraSlimCollection) -> Unit = {},
    onDuplicateCollection: (UltraSlimCollection) -> Unit = {},
    onArchiveCollection: (UltraSlimCollection) -> Unit = {},
    onDownloadPdf: (UltraSlimCollection) -> Unit = {},
    onExportZip: (UltraSlimCollection) -> Unit = {},
    busyLabel: String? = null,
    currentUserId: String? = null,
) {
    // The repository loads all collections in one page, so this is a global, not per-page, sort.
    val collections = pagingItems.itemSnapshotList.items.sortedWith(sortOptions)
    ContentColumn {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(collections, key = { it.id }) { collection ->
                SlimCollectionItem(
                    collection = collection,
                    onClick = { onCollectionClick(collection.id, collection.name) },
                    onEditCollection = { onEditCollection(collection) },
                    onDeleteCollection = { onDeleteCollection(collection) },
                    onShareCollection = { onShareCollection(collection) },
                    onShareWithPeople = { onShareWithPeople(collection) },
                    onDuplicateCollection = { onDuplicateCollection(collection) },
                    onArchiveCollection = { onArchiveCollection(collection) },
                    onDownloadPdf = { onDownloadPdf(collection) },
                    onExportZip = { onExportZip(collection) },
                    busyLabel = busyLabel,
                    isOwner = ownedBy(collection.ownerId, currentUserId),
                )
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
                            text = localizeCollectionMessage(collectionsLoadErrorMessage(append.error)),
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
    CollectionsPullableStateBox {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CollectionsIconBadge(
                icon = ChinaIcons.FolderFill,
                size = 64.dp,
                iconSize = 32.dp,
                cornerRadius = 20.dp,
            )
            Text(
                text = "暂无行程",
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = "创建你的第一个行程，把想去的地点整理到一起。",
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NoSearchResultsState(searchQuery: String, statusFilter: TripStatus? = null) {
    val colors = MiuixTheme.colorScheme
    val statusLabel = when (statusFilter) {
        TripStatus.FOLDER -> "文件夹"
        TripStatus.UPCOMING -> "即将出发的行程"
        TripStatus.IN_PROGRESS -> "进行中的行程"
        TripStatus.COMPLETED -> "已完成的行程"
        null -> null
    }

    CollectionsPullableStateBox {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = when {
                    searchQuery.isNotEmpty() && statusLabel != null ->
                        "未找到匹配“$searchQuery”的$statusLabel"
                    searchQuery.isNotEmpty() -> "未找到“$searchQuery”的相关结果"
                    statusLabel != null -> "暂无$statusLabel"
                    else -> "暂无内容"
                },
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (searchQuery.isNotEmpty()) {
                    "试试换个关键词搜索"
                } else {
                    "当前状态下暂无行程"
                },
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveFilters(
    tab: CollectionsTab,
    statusFilter: TripStatus?,
    onClearTab: () -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tab == CollectionsTab.MINE && statusFilter == null) return

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (tab != CollectionsTab.MINE) {
            CollectionsMetaChip(text = tab.label, tone = CollectionsChipTone.ACCENT, onRemove = onClearTab)
        }
        statusFilter?.let { status ->
            val label = StatusOptions.firstOrNull { it.first == status }?.second ?: status.name
            CollectionsMetaChip(text = label, tone = CollectionsChipTone.ACCENT, onRemove = onClearStatus)
        }
    }
}

@Composable
private fun TabContentList(
    tab: CollectionsTab,
    content: CollectionsTabContent,
    onCollectionClick: (String, String) -> Unit,
    onRespondToInvite: (CollectionInvite, Boolean) -> Unit,
    onEditCollection: (UltraSlimCollection) -> Unit,
    onDeleteCollection: (UltraSlimCollection) -> Unit,
    onShareCollection: (UltraSlimCollection) -> Unit,
    onShareWithPeople: (UltraSlimCollection) -> Unit,
    onDuplicateCollection: (UltraSlimCollection) -> Unit,
    onArchiveCollection: (UltraSlimCollection) -> Unit,
    onDownloadPdf: (UltraSlimCollection) -> Unit,
    onExportZip: (UltraSlimCollection) -> Unit,
    busyLabel: String?,
    currentUserId: String?,
    modifier: Modifier = Modifier,
) {
    when {
        content.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(size = 28.dp)
        }

        content.error != null -> Box(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = localizeCollectionMessage(content.error),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }

        tab == CollectionsTab.INVITES && content.invites.isEmpty() ->
            TabEmpty("暂无邀请", "其他人邀请你加入的行程会显示在这里。")

        tab != CollectionsTab.INVITES && content.collections.isEmpty() -> TabEmpty(
            title = if (tab == CollectionsTab.ARCHIVED) "暂无已归档行程" else "暂无共享行程",
            body = if (tab == CollectionsTab.ARCHIVED) {
                "你归档的行程会保存在这里。"
            } else {
                "其他人分享给你的行程会显示在这里。"
            },
        )

        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (tab == CollectionsTab.INVITES) {
                items(content.invites, key = { it.id }) { invite ->
                    InviteCard(invite = invite, onRespond = onRespondToInvite)
                }
            } else {
                items(content.collections, key = { it.id }) { collection ->
                    SlimCollectionItem(
                        collection = collection,
                        onClick = { onCollectionClick(collection.id, collection.name) },
                        onEditCollection = { onEditCollection(collection) },
                        onDeleteCollection = { onDeleteCollection(collection) },
                        onShareCollection = { onShareCollection(collection) },
                        onShareWithPeople = { onShareWithPeople(collection) },
                        onDuplicateCollection = { onDuplicateCollection(collection) },
                        onArchiveCollection = { onArchiveCollection(collection) },
                        onDownloadPdf = { onDownloadPdf(collection) },
                        onExportZip = { onExportZip(collection) },
                        busyLabel = busyLabel,
                        isOwner = ownedBy(collection.ownerId, currentUserId),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabEmpty(title: String, body: String) {
    val colors = MiuixTheme.colorScheme
    CollectionsPullableStateBox {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = body,
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun InviteCard(
    invite: CollectionInvite,
    onRespond: (CollectionInvite, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(16.dp),
    ) {
        Column {
            Text(
                text = invite.collectionName,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceContainer,
            )
            Text(
                text = "由 ${invite.ownerDisplayName} 分享",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    text = "拒绝",
                    onClick = { onRespond(invite, false) },
                    minHeight = 38.dp,
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    text = "接受",
                    onClick = { onRespond(invite, true) },
                    minHeight = 38.dp,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
