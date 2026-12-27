package com.desarrollodroide.adventurelog.feature.locations.ui.local

import android.webkit.MimeTypeMap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.adventurelog.china.ui.components.AmapKeyConfigSheet
import com.adventurelog.china.ui.components.ChinaDatePickerSheet
import com.adventurelog.china.ui.share.rememberLocalShareCardLauncher
import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaAttachmentRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaStorage
import com.desarrollodroide.adventurelog.core.data.LocalVisitRepository
import com.desarrollodroide.adventurelog.core.data.local.ChinaStaticCatalogLoader
import com.desarrollodroide.adventurelog.core.data.local.LocalAmapConfigRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalChinaExtRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintService
import com.desarrollodroide.adventurelog.core.data.local.LocalGeocodingRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalReverseGeocodeResult
import com.desarrollodroide.adventurelog.feature.locations.local.LocalAmapKeySheetState
import com.desarrollodroide.adventurelog.feature.locations.local.LocalCategoryRecord
import com.desarrollodroide.adventurelog.feature.locations.local.LocalMediaRecord
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPlaceDetail
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPlaceEditorDraft
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPlaceRecord
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPlacesUiState
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPlacesViewModel
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPoiCandidate
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPoiCandidateSource
import com.desarrollodroide.adventurelog.feature.locations.local.LocalPoiSearchState
import com.desarrollodroide.adventurelog.feature.locations.local.LocalVisitRecord
import com.desarrollodroide.adventurelog.feature.locations.local.LocalVisitedFilter
import com.desarrollodroide.adventurelog.feature.locations.local.applyPoiSelection
import com.desarrollodroide.adventurelog.feature.locations.local.applyReverseGeocode
import com.desarrollodroide.adventurelog.feature.locations.local.formatEpochMillisAsIsoDate
import com.desarrollodroide.adventurelog.feature.locations.local.matchesCoordinates
import com.desarrollodroide.adventurelog.feature.locations.local.toEditorDraft
import com.desarrollodroide.adventurelog.feature.locations.local.validate
import com.desarrollodroide.adventurelog.feature.locations.local.withManualLatitude
import com.desarrollodroide.adventurelog.feature.locations.local.withManualLongitude
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsFilterPill
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.coroutines.delay
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import java.util.UUID

private val DestructiveRed = Color(0xFFD32F2F)
private val FavoriteGold = Color(0xFFE69B00)
private val VisitedGreen = Color(0xFF2E7D32)

/**
 * 纯本地地点主入口（Miuix 0.9.4）：
 * 直接对接本地 SQLite 仓储与私有目录媒体存储，零云端/网络依赖，
 * 支持列表实时订阅、搜索筛选、完整增删改、到访记录、本地照片与统一纯图文分享卡。
 */
@Composable
fun LocalPlacesTab(
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    viewModel: LocalPlacesViewModel? = null,
    bottomContentPadding: Dp = 104.dp,
) {
    val resolvedViewModel = viewModel ?: rememberLocalPlacesViewModel()
    val uiState by resolvedViewModel.uiState.collectAsStateWithLifecycle()
    val poiSearchState by resolvedViewModel.poiSearchState.collectAsStateWithLifecycle()
    val amapKeySheetState by resolvedViewModel.amapKeySheetState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var editorDraft by remember { mutableStateOf<LocalPlaceEditorDraft?>(null) }
    var deleteCandidate by remember { mutableStateOf<LocalPlaceRecord?>(null) }
    var visitDialogPlaceId by remember { mutableStateOf<String?>(null) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    var pendingPhotoPlaceId by rememberSaveable { mutableStateOf<String?>(null) }
    val appContext = remember(context) { context.applicationContext }

    val shareCardLauncher = rememberLocalShareCardLauncher(
        onMessage = { message -> bannerMessage = message },
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        val targetPlaceId = pendingPhotoPlaceId
        pendingPhotoPlaceId = null
        if (uri != null && targetPlaceId != null) {
            resolvedViewModel.importLocalPhoto(
                locationId = targetPlaceId,
                openStream = { appContext.contentResolver.openInputStream(uri) },
                resolveMimeType = { appContext.contentResolver.getType(uri) },
                resolveExtension = { mime ->
                    MimeTypeMap.getSingleton()
                        .getExtensionFromMimeType(mime)
                        ?.takeIf { it.isNotBlank() }
                        ?: "jpg"
                },
            )
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        bannerMessage = msg
        resolvedViewModel.consumeStatusMessage()
    }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2_800L)
            bannerMessage = null
        }
    }

    BackHandler(enabled = editorDraft != null || uiState.selectedDetail != null) {
        when {
            editorDraft != null -> {
                resolvedViewModel.clearError()
                resolvedViewModel.clearPoiSearch()
                editorDraft = null
            }
            uiState.selectedDetail != null -> resolvedViewModel.closeDetail()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        when {
            editorDraft != null -> {
                LocalPlaceEditorScreen(
                    initialDraft = editorDraft!!,
                    categories = uiState.sortedCategories,
                    poiSearchState = poiSearchState,
                    amapKeySheetState = amapKeySheetState,
                    isSaving = uiState.isSaving,
                    errorMessage = uiState.errorMessage,
                    onDismissError = resolvedViewModel::clearError,
                    onSearchPoi = resolvedViewModel::searchPoi,
                    onClearPoiSearch = resolvedViewModel::clearPoiSearch,
                    onInvalidateReverseGeocode = { resolvedViewModel.invalidateReverseGeocode() },
                    onReverseGeocode = resolvedViewModel::reverseGeocode,
                    onOpenAmapKeyConfig = resolvedViewModel::openAmapKeyConfig,
                    onDismissAmapKeyConfig = resolvedViewModel::dismissAmapKeyConfig,
                    onTestAmapKey = resolvedViewModel::testAmapKey,
                    onSaveAmapKey = resolvedViewModel::saveAmapKey,
                    onClearAmapKey = resolvedViewModel::clearAmapKey,
                    onAmapKeyDraftChanged = resolvedViewModel::clearAmapKeyValidation,
                    onBack = {
                        resolvedViewModel.clearError()
                        resolvedViewModel.clearPoiSearch()
                        editorDraft = null
                    },
                    onSave = { updatedDraft ->
                        resolvedViewModel.savePlace(updatedDraft) {
                            resolvedViewModel.clearPoiSearch()
                            editorDraft = null
                        }
                    },
                )
            }

            uiState.selectedDetail != null -> {
                val detail = uiState.selectedDetail!!
                LocalPlaceDetailView(
                    detail = detail,
                    isSharing = shareCardLauncher.isExporting,
                    errorMessage = uiState.errorMessage,
                    bottomContentPadding = bottomContentPadding,
                    onDismissError = resolvedViewModel::clearError,
                    onBack = { resolvedViewModel.closeDetail() },
                    onEdit = {
                        resolvedViewModel.clearError()
                        editorDraft = detail.place.toEditorDraft()
                    },
                    onDelete = { deleteCandidate = detail.place },
                    onShare = {
                        resolvedViewModel.prepareShareLocation(detail.place.id) { shareable ->
                            shareCardLauncher.shareLocation(shareable)
                        }
                    },
                    onToggleFavorite = { resolvedViewModel.toggleFavorite(detail.place.id) },
                    onToggleVisited = { resolvedViewModel.toggleVisited(detail.place.id) },
                    onAddVisit = { visitDialogPlaceId = detail.place.id },
                    onDeleteVisit = { visitId ->
                        resolvedViewModel.deleteVisit(detail.place.id, visitId)
                    },
                    onAddPhoto = {
                        pendingPhotoPlaceId = detail.place.id
                        photoPickerLauncher.launch("image/*")
                    },
                    onSetPrimaryPhoto = { mediaId ->
                        resolvedViewModel.setPrimaryMedia(detail.place.id, mediaId)
                    },
                    onDeletePhoto = { mediaId ->
                        resolvedViewModel.deleteMedia(detail.place.id, mediaId)
                    },
                )
            }

            else -> {
                LocalPlacesListView(
                    uiState = uiState,
                    isSharing = shareCardLauncher.isExporting,
                    bottomContentPadding = bottomContentPadding,
                    onNavigateBack = onNavigateBack,
                    onAddClick = {
                        resolvedViewModel.clearError()
                        editorDraft = LocalPlaceEditorDraft(
                            id = UUID.randomUUID().toString(),
                            categoryId = uiState.sortedCategories.firstOrNull()?.id,
                            isNew = true,
                        )
                    },
                    onKeywordChange = resolvedViewModel::updateKeyword,
                    onSelectCategory = resolvedViewModel::selectCategory,
                    onSelectVisitedFilter = resolvedViewModel::selectVisitedFilter,
                    onToggleFavoritesOnly = resolvedViewModel::toggleFavoritesOnly,
                    onClearFilters = resolvedViewModel::clearFilters,
                    onRetry = resolvedViewModel::refresh,
                    onOpenDetail = resolvedViewModel::openDetail,
                    onEditPlace = { place ->
                        resolvedViewModel.clearError()
                        editorDraft = place.toEditorDraft()
                    },
                    onToggleFavorite = resolvedViewModel::toggleFavorite,
                    onToggleVisited = resolvedViewModel::toggleVisited,
                    onSharePlace = { place ->
                        resolvedViewModel.prepareShareLocation(place.id) { shareable ->
                            shareCardLauncher.shareLocation(shareable)
                        }
                    },
                )
            }
        }

        bannerMessage?.let { message ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = bottomContentPadding)
                    .squircleBackground(
                        color = MiuixTheme.colorScheme.onSurface,
                        cornerRadius = 14.dp,
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = message,
                    color = MiuixTheme.colorScheme.surface,
                    fontSize = 13.sp,
                )
            }
        }
    }

    deleteCandidate?.let { target ->
        TopLevelDialog(
            show = true,
            title = "删除地点",
            summary = "确定删除「${target.name}」吗？该地点的到访记录及私有目录中的本地照片将一并清理。",
            onDismissRequest = { deleteCandidate = null },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = { deleteCandidate = null },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "删除",
                    onClick = {
                        val id = target.id
                        deleteCandidate = null
                        resolvedViewModel.deletePlace(id)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    visitDialogPlaceId?.let { placeId ->
        AddLocalVisitDialog(
            onDismiss = { visitDialogPlaceId = null },
            onConfirm = { dateIso, notes ->
                visitDialogPlaceId = null
                resolvedViewModel.addVisit(placeId, dateIso, notes)
            },
        )
    }
}

@Composable
private fun rememberLocalPlacesViewModel(): LocalPlacesViewModel {
    val koin = getKoin()
    val locationRepository: LocalLocationRepository = koinInject()
    val categoryRepository: LocalCategoryRepository = koinInject()
    val visitRepository: LocalVisitRepository = koinInject()
    val mediaAttachmentRepository: LocalMediaAttachmentRepository = koinInject()
    val mediaStorage: LocalMediaStorage = koinInject()
    val geocodingRepository: LocalGeocodingRepository? = remember(koin) { koin.getOrNull() }
    val footprintService: LocalFootprintService? = remember(koin) { koin.getOrNull() }
    val staticCatalogLoader: ChinaStaticCatalogLoader? = remember(koin) { koin.getOrNull() }
    val amapConfigRepository: LocalAmapConfigRepository? = remember(koin) { koin.getOrNull() }
    val chinaExtRepository: LocalChinaExtRepository? = remember(koin) { koin.getOrNull() }
    return remember(
        locationRepository,
        categoryRepository,
        visitRepository,
        mediaAttachmentRepository,
        mediaStorage,
        geocodingRepository,
        footprintService,
        staticCatalogLoader,
        amapConfigRepository,
        chinaExtRepository,
    ) {
        LocalPlacesViewModel(
            locationRepository = locationRepository,
            categoryRepository = categoryRepository,
            visitRepository = visitRepository,
            mediaAttachmentRepository = mediaAttachmentRepository,
            mediaStorage = mediaStorage,
            geocodingRepository = geocodingRepository,
            footprintService = footprintService,
            staticCatalogLoader = staticCatalogLoader,
            amapConfigRepository = amapConfigRepository,
            chinaExtRepository = chinaExtRepository,
        )
    }
}

@Composable
private fun LocalPlacesListView(
    uiState: LocalPlacesUiState,
    isSharing: Boolean,
    bottomContentPadding: Dp,
    onNavigateBack: (() -> Unit)?,
    onAddClick: () -> Unit,
    onKeywordChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectVisitedFilter: (LocalVisitedFilter) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onEditPlace: (LocalPlaceRecord) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleVisited: (String) -> Unit,
    onSharePlace: (LocalPlaceRecord) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val filtered = uiState.filteredPlaces

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(ChinaIcons.Back, contentDescription = "返回")
                        }
                    }
                    Column {
                        Text(
                            text = "地点",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "共 ${uiState.places.size} 处 · 已访 ${uiState.visitedCount} · 收藏 ${uiState.favoriteCount}",
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                ActionPillButton(
                    label = "新增地点",
                    highlighted = true,
                    onClick = onAddClick,
                )
            }
        }

        item(key = "search") {
            LocationsTextField(
                value = uiState.filter.keyword,
                onValueChange = onKeywordChange,
                label = "搜索名称、地址或备注",
                leadingIcon = ChinaIcons.Search,
                useLabelAsPlaceholder = true,
                trailingIcon = if (uiState.filter.keyword.isNotEmpty()) {
                    {
                        IconButton(onClick = { onKeywordChange("") }) {
                            Icon(ChinaIcons.Clear, contentDescription = "清空搜索")
                        }
                    }
                } else {
                    null
                },
            )
        }

        item(key = "status_filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LocalVisitedFilter.entries, key = { it.name }) { option ->
                    LocationsFilterPill(
                        label = option.label,
                        selected = uiState.filter.visitedFilter == option,
                        onClick = { onSelectVisitedFilter(option) },
                    )
                }
                item(key = "favorites_only") {
                    LocationsFilterPill(
                        label = "仅看收藏",
                        selected = uiState.filter.favoritesOnly,
                        leadingIcon = if (uiState.filter.favoritesOnly) ChinaIcons.FavoritesFill else ChinaIcons.Favorites,
                        onClick = onToggleFavoritesOnly,
                    )
                }
            }
        }

        if (uiState.sortedCategories.isNotEmpty()) {
            item(key = "category_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "cat_all") {
                        LocationsFilterPill(
                            label = "全部分类",
                            selected = uiState.filter.categoryId == null,
                            onClick = { onSelectCategory(null) },
                        )
                    }
                    items(uiState.sortedCategories, key = { it.id }) { category ->
                        LocationsFilterPill(
                            label = category.displayName,
                            selected = uiState.filter.categoryId == category.id,
                            onClick = {
                                onSelectCategory(if (uiState.filter.categoryId == category.id) null else category.id)
                            },
                        )
                    }
                }
            }
        }

        uiState.errorMessage?.let { error ->
            item(key = "error") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(error, color = DestructiveRed, fontSize = 14.sp)
                        TextButton(text = "重试", onClick = onRetry)
                    }
                }
            }
        }

        if (uiState.isLoading && uiState.places.isEmpty()) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filtered.isEmpty()) {
            item(key = "empty") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Location,
                            contentDescription = null,
                            tint = colors.onSurfaceVariantSummary,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = if (uiState.filter.isActive) "没有符合筛选条件的地点" else "还没有本地地点记录",
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = if (uiState.filter.isActive) {
                                "试试调整关键词或筛选条件"
                            } else {
                                "完全离线保存你的足迹、评分、照片与到访日记"
                            },
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                        if (uiState.filter.isActive) {
                            TextButton(text = "清空筛选", onClick = onClearFilters)
                        } else {
                            TextButton(text = "新增第一个地点", onClick = onAddClick)
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { place ->
                LocalPlaceCard(
                    place = place,
                    category = uiState.categoryById(place.categoryId),
                    coverUri = uiState.coverUris[place.id],
                    isSharing = isSharing,
                    onClick = { onOpenDetail(place.id) },
                    onEdit = { onEditPlace(place) },
                    onToggleFavorite = { onToggleFavorite(place.id) },
                    onToggleVisited = { onToggleVisited(place.id) },
                    onShare = { onSharePlace(place) },
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LocalPlaceCard(
    place: LocalPlaceRecord,
    category: LocalCategoryRecord?,
    coverUri: String?,
    isSharing: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleVisited: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (coverUri != null) {
                        AsyncImage(
                            model = coverUri,
                            contentDescription = place.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = ChinaIcons.Location,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = place.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        category?.let {
                            StatusTag(
                                text = it.displayName,
                                container = colors.surfaceContainerHigh,
                                tint = colors.onSurface,
                            )
                        }
                    }

                    place.address?.takeIf { it.isNotBlank() }?.let { addr ->
                        Text(
                            text = addr,
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusTag(
                            text = if (place.isVisited) "已到访" else "未到访",
                            container = if (place.isVisited) VisitedGreen.copy(alpha = 0.14f) else colors.surfaceContainerHigh,
                            tint = if (place.isVisited) VisitedGreen else colors.onSurfaceVariantSummary,
                        )
                        place.rating?.let { r ->
                            Text(
                                text = "★ ${String.format(Locale.US, "%.1f", r)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = FavoriteGold,
                            )
                        }
                    }
                }
            }

            place.description?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ActionPillButton(
                        label = if (place.isVisited) "已到访" else "标记已访",
                        highlighted = place.isVisited,
                        onClick = onToggleVisited,
                    )
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (place.isFavorite) ChinaIcons.FavoritesFill else ChinaIcons.Favorites,
                            contentDescription = if (place.isFavorite) "取消收藏" else "收藏",
                            tint = if (place.isFavorite) FavoriteGold else colors.onSurfaceVariantSummary,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onEdit) {
                        Icon(ChinaIcons.Edit, contentDescription = "编辑", tint = colors.onSurface)
                    }
                    IconButton(onClick = onShare, enabled = !isSharing) {
                        Icon(ChinaIcons.Share, contentDescription = "分享图文卡片", tint = colors.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalPlaceDetailView(
    detail: LocalPlaceDetail,
    isSharing: Boolean,
    errorMessage: String?,
    bottomContentPadding: Dp,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleVisited: () -> Unit,
    onAddVisit: () -> Unit,
    onDeleteVisit: (String) -> Unit,
    onAddPhoto: () -> Unit,
    onSetPrimaryPhoto: (String) -> Unit,
    onDeletePhoto: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val place = detail.place

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(onClick = onBack) {
                    Icon(ChinaIcons.Back, contentDescription = "返回列表")
                }
                Text(
                    text = place.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row {
                IconButton(onClick = onShare, enabled = !isSharing) {
                    Icon(ChinaIcons.Share, contentDescription = "分享图文卡片", tint = colors.primary)
                }
                IconButton(onClick = onEdit) {
                    Icon(ChinaIcons.Edit, contentDescription = "编辑地点", tint = colors.onSurface)
                }
                IconButton(onClick = onDelete) {
                    Icon(ChinaIcons.Delete, contentDescription = "删除地点", tint = DestructiveRed)
                }
            }
        }

        errorMessage?.let { error ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = error,
                        color = DestructiveRed,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(text = "关闭", onClick = onDismissError)
                }
            }
        }

        val primaryCover = detail.media.firstOrNull { it.isPrimary }?.resolvedUri
            ?: detail.media.firstOrNull()?.resolvedUri
        if (primaryCover != null) {
            AsyncImage(
                model = primaryCover,
                contentDescription = place.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    detail.category?.let {
                        StatusTag(it.displayName, colors.surfaceContainerHigh, colors.onSurface)
                    }
                    place.rating?.let { r ->
                        StatusTag(
                            "★ ${String.format(Locale.US, "%.1f", r)}",
                            FavoriteGold.copy(alpha = 0.14f),
                            FavoriteGold,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    ActionPillButton(
                        label = if (place.isVisited) "已到访" else "未到访",
                        highlighted = place.isVisited,
                        onClick = onToggleVisited,
                    )
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (place.isFavorite) ChinaIcons.FavoritesFill else ChinaIcons.Favorites,
                            contentDescription = "收藏切换",
                            tint = if (place.isFavorite) FavoriteGold else colors.onSurfaceVariantSummary,
                        )
                    }
                }

                place.address?.takeIf { it.isNotBlank() }?.let { addr ->
                    DetailMetaRow(label = "地址", value = addr)
                }
                if (place.latitude != null && place.longitude != null) {
                    DetailMetaRow(
                        label = "经纬度",
                        value = "${String.format(Locale.US, "%.5f", place.latitude)}, ${String.format(Locale.US, "%.5f", place.longitude)}",
                    )
                }
                place.description?.takeIf { it.isNotBlank() }?.let { note ->
                    HorizontalDivider()
                    Text(text = note, fontSize = 14.sp, color = colors.onSurface)
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("本地照片 (${detail.media.size})", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    ActionPillButton(label = "添加照片", highlighted = true, onClick = onAddPhoto)
                }

                if (detail.media.isEmpty()) {
                    Text(
                        text = "暂无照片，添加后将保存在应用私有目录，删除地点时自动清理。",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(detail.media, key = { it.id }) { media ->
                            LocalMediaThumbnailCard(
                                media = media,
                                onSetPrimary = { onSetPrimaryPhoto(media.id) },
                                onDelete = { onDeletePhoto(media.id) },
                            )
                        }
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("到访记录 (${detail.visits.size})", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    ActionPillButton(label = "添加记录", highlighted = true, onClick = onAddVisit)
                }

                if (detail.visits.isEmpty()) {
                    Text("还没有到访记录", fontSize = 13.sp, color = colors.onSurfaceVariantSummary)
                } else {
                    detail.visits.forEachIndexed { index, visit ->
                        if (index > 0) HorizontalDivider()
                        LocalVisitRow(visit = visit, onDelete = { onDeleteVisit(visit.id) })
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun LocalMediaThumbnailCard(
    media: LocalMediaRecord,
    onSetPrimary: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .width(124.dp)
            .squircleBackground(colors.surfaceContainerHigh, 14.dp)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (media.resolvedUri != null) {
                AsyncImage(
                    model = media.resolvedUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(ChinaIcons.Photos, contentDescription = null, tint = colors.onSurfaceVariantSummary)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (media.isPrimary) "封面" else "设为封面",
                fontSize = 11.sp,
                fontWeight = if (media.isPrimary) FontWeight.Bold else FontWeight.Normal,
                color = if (media.isPrimary) colors.primary else colors.onSurfaceVariantSummary,
                modifier = Modifier.clickable(enabled = !media.isPrimary, onClick = onSetPrimary),
            )
            Text(
                text = "删除",
                fontSize = 11.sp,
                color = DestructiveRed,
                modifier = Modifier.clickable(onClick = onDelete),
            )
        }
    }
}

@Composable
private fun LocalVisitRow(
    visit: LocalVisitRecord,
    onDelete: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = visit.startDateMillis?.let(::formatEpochMillisAsIsoDate) ?: "未指定日期",
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = colors.onSurface,
            )
            visit.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                Text(
                    text = notes,
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(ChinaIcons.Delete, contentDescription = "删除到访记录", tint = DestructiveRed)
        }
    }
}

@Composable
private fun LocalPlaceEditorScreen(
    initialDraft: LocalPlaceEditorDraft,
    categories: List<LocalCategoryRecord>,
    poiSearchState: LocalPoiSearchState,
    amapKeySheetState: LocalAmapKeySheetState,
    isSaving: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onSearchPoi: (String) -> Unit,
    onClearPoiSearch: () -> Unit,
    onInvalidateReverseGeocode: () -> Unit,
    onReverseGeocode: (Double, Double, (Double, Double) -> Boolean, (LocalReverseGeocodeResult) -> Unit) -> Unit,
    onOpenAmapKeyConfig: () -> Unit,
    onDismissAmapKeyConfig: () -> Unit,
    onTestAmapKey: (String) -> Unit,
    onSaveAmapKey: (String, String?) -> Unit,
    onClearAmapKey: () -> Unit,
    onAmapKeyDraftChanged: () -> Unit,
    onBack: () -> Unit,
    onSave: (LocalPlaceEditorDraft) -> Unit,
) {
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    var attemptedSubmit by remember(initialDraft) { mutableStateOf(false) }
    var showPoiSheet by remember(initialDraft) { mutableStateOf(false) }
    var poiQuery by remember(initialDraft) { mutableStateOf(initialDraft.name) }
    var reverseGeocodeGeneration by remember(initialDraft) { mutableStateOf(0L) }
    val validation = remember(draft) { draft.validate() }
    val colors = MiuixTheme.colorScheme
    val parsedLat = draft.latitudeText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it in -90.0..90.0 }
    val parsedLng = draft.longitudeText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it in -180.0..180.0 }
    val canReverseGeocode = parsedLat != null && parsedLng != null && !poiSearchState.isReverseGeocoding

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(ChinaIcons.Back, contentDescription = "取消")
                }
                Text(
                    text = if (draft.isNew) "新增地点" else "编辑地点",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
            }
            ActionPillButton(
                label = if (isSaving) "保存中…" else "保存",
                highlighted = !isSaving,
                enabled = !isSaving,
                onClick = {
                    if (isSaving) return@ActionPillButton
                    attemptedSubmit = true
                    if (validation.isValid) {
                        onSave(draft)
                    }
                },
            )
        }

        errorMessage?.let { error ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = error,
                        color = DestructiveRed,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(text = "关闭", onClick = onDismissError)
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "快速搜点（POI）",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = "自动回填名称、地址、经纬度与行政区划",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                    ActionPillButton(
                        label = "搜索地点",
                        highlighted = true,
                        onClick = {
                            poiQuery = draft.name.ifBlank { poiQuery }
                            showPoiSheet = true
                        },
                    )
                }

                HorizontalDivider()

                LocationsTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    label = "地点名称 *",
                    isError = attemptedSubmit && validation.nameError != null,
                    errorMessage = validation.nameError.orEmpty(),
                )

                if (categories.isNotEmpty()) {
                    Text("分类", fontSize = 13.sp, color = colors.onSurfaceVariantSummary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            LocationsFilterPill(
                                label = cat.displayName,
                                selected = draft.categoryId == cat.id,
                                onClick = { draft = draft.copy(categoryId = cat.id) },
                            )
                        }
                    }
                }

                LocationsTextField(
                    value = draft.address,
                    onValueChange = { draft = draft.copy(address = it) },
                    label = "地址",
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LocationsTextField(
                        value = draft.latitudeText,
                        onValueChange = {
                            if (it != draft.latitudeText) {
                                draft = draft.withManualLatitude(it)
                                reverseGeocodeGeneration += 1L
                                onInvalidateReverseGeocode()
                            }
                        },
                        label = "纬度",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = attemptedSubmit && validation.latitudeError != null,
                        errorMessage = validation.latitudeError.orEmpty(),
                    )
                    LocationsTextField(
                        value = draft.longitudeText,
                        onValueChange = {
                            if (it != draft.longitudeText) {
                                draft = draft.withManualLongitude(it)
                                reverseGeocodeGeneration += 1L
                                onInvalidateReverseGeocode()
                            }
                        },
                        label = "经度",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = attemptedSubmit && validation.longitudeError != null,
                        errorMessage = validation.longitudeError.orEmpty(),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    draft.adcode?.takeIf { it.isNotBlank() }?.let { code ->
                        StatusTag(
                            text = "行政区划 $code",
                            container = colors.surfaceContainerHigh,
                            tint = colors.onSurfaceVariantSummary,
                        )
                    } ?: Text(
                        text = "填写经纬度后可逆地理解析地址",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                    ActionPillButton(
                        label = if (poiSearchState.isReverseGeocoding) "解析中…" else "解析地址",
                        highlighted = canReverseGeocode,
                        enabled = canReverseGeocode,
                        onClick = {
                            if (canReverseGeocode && parsedLat != null && parsedLng != null) {
                                val snapshotGeneration = reverseGeocodeGeneration
                                val snapshotLat = parsedLat
                                val snapshotLng = parsedLng
                                onReverseGeocode(
                                    snapshotLat,
                                    snapshotLng,
                                    { lat, lng ->
                                        reverseGeocodeGeneration == snapshotGeneration &&
                                            draft.matchesCoordinates(lat, lng)
                                    },
                                ) { resolved ->
                                    if (reverseGeocodeGeneration == snapshotGeneration &&
                                        draft.matchesCoordinates(snapshotLat, snapshotLng)
                                    ) {
                                        draft = applyReverseGeocode(
                                            draft = draft,
                                            displayName = resolved.displayName,
                                            adcode = resolved.adcode,
                                        )
                                    }
                                }
                            }
                        },
                    )
                }

                LocationsTextField(
                    value = draft.ratingText,
                    onValueChange = { draft = draft.copy(ratingText = it) },
                    label = "评分 (0 - 5)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = attemptedSubmit && validation.ratingError != null,
                    errorMessage = validation.ratingError.orEmpty(),
                )

                LocationsTextField(
                    value = draft.description,
                    onValueChange = { draft = draft.copy(description = it) },
                    label = "备注",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LocationsFilterPill(
                        label = if (draft.isVisited) "已到访" else "未到访",
                        selected = draft.isVisited,
                        onClick = { draft = draft.copy(isVisited = !draft.isVisited) },
                    )
                    LocationsFilterPill(
                        label = if (draft.isFavorite) "已收藏" else "收藏",
                        selected = draft.isFavorite,
                        leadingIcon = if (draft.isFavorite) ChinaIcons.FavoritesFill else ChinaIcons.Favorites,
                        onClick = { draft = draft.copy(isFavorite = !draft.isFavorite) },
                    )
                }
            }
        }
    }

    PoiSearchBottomSheet(
        show = showPoiSheet,
        query = poiQuery,
        searchState = poiSearchState,
        onQueryChange = { poiQuery = it },
        onSearch = { onSearchPoi(poiQuery) },
        onConfigureAmapKey = onOpenAmapKeyConfig,
        onDismiss = {
            showPoiSheet = false
            onClearPoiSearch()
        },
        onSelectPoi = { poi ->
            reverseGeocodeGeneration += 1L
            onInvalidateReverseGeocode()
            draft = applyPoiSelection(
                draft = draft,
                name = poi.name,
                address = poi.address ?: poi.displayName,
                latitude = poi.latitude,
                longitude = poi.longitude,
                adcode = poi.adcode,
            )
            showPoiSheet = false
            onClearPoiSearch()
        },
    )

    AmapKeyConfigSheet(
        show = amapKeySheetState.show,
        hasKey = amapKeySheetState.hasKey,
        savedKey = amapKeySheetState.savedKey,
        isTesting = amapKeySheetState.isTesting,
        isSaving = amapKeySheetState.isSaving,
        validationMessage = amapKeySheetState.validationMessage,
        validationSuccess = amapKeySheetState.validationSuccess,
        onTestKey = onTestAmapKey,
        onSaveKey = { key -> onSaveAmapKey(key, poiQuery.trim().takeIf { it.isNotEmpty() }) },
        onClearKey = onClearAmapKey,
        onDismissRequest = onDismissAmapKeyConfig,
        onDraftChanged = onAmapKeyDraftChanged,
    )
}

@Composable
private fun PoiSearchBottomSheet(
    show: Boolean,
    query: String,
    searchState: LocalPoiSearchState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onConfigureAmapKey: () -> Unit,
    onDismiss: () -> Unit,
    onSelectPoi: (LocalPoiCandidate) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    TopLevelBottomSheet(
        show = show,
        title = "搜索地点（POI）",
        onDismissRequest = onDismiss,
        startAction = {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = ChinaIcons.Close,
                    contentDescription = "关闭",
                    tint = colors.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LocationsTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = "输入景点、地标或地址关键词",
                    leadingIcon = ChinaIcons.Search,
                    useLabelAsPlaceholder = true,
                    modifier = Modifier.weight(1f),
                )
                ActionPillButton(
                    label = if (searchState.isSearching) "联网中" else "搜索",
                    highlighted = true,
                    onClick = onSearch,
                )
            }

            if (searchState.isSearching && searchState.results.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                if (searchState.isSearching && searchState.results.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .squircleBackground(
                                color = colors.surfaceContainerHigh,
                                cornerRadius = 12.dp,
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                        Text(
                            text = "已秒出本地目录结果，正在联网补充更多地点…",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                searchState.errorMessage?.let { notice ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .squircleBackground(
                                color = colors.surfaceContainerHigh,
                                cornerRadius = 14.dp,
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = notice,
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                            if (searchState.showAmapKeyGuide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    ActionPillButton(
                                        label = "配置高德 Key",
                                        highlighted = true,
                                        onClick = onConfigureAmapKey,
                                    )
                                }
                            }
                        }
                    }
                }

                if (searchState.results.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = searchState.results,
                            key = { "${it.source.name}_${it.id ?: it.name}_${it.latitude}_${it.longitude}" },
                        ) { poi ->
                            val isLocalSource = poi.source == LocalPoiCandidateSource.LOCAL
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectPoi(poi) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = poi.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusTag(
                                            text = poi.source.badgeLabel,
                                            container = if (isLocalSource) {
                                                colors.primary.copy(alpha = 0.14f)
                                            } else {
                                                colors.surfaceContainerHigh
                                            },
                                            tint = if (isLocalSource) {
                                                colors.primary
                                            } else {
                                                colors.onSurfaceVariantSummary
                                            },
                                        )
                                    }
                                    Text(
                                        text = poi.address?.takeIf { it.isNotBlank() } ?: poi.displayName,
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariantSummary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                } else if (searchState.errorMessage == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (searchState.hasAmapKey) {
                                "已启用高德国内 POI 联想与本地省市/景区目录兜底。"
                            } else {
                                "支持本地省市/景区目录离线兜底与 OSM 搜点；配置高德 Key 可解锁国内全量联想。"
                            },
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f),
                        )
                        if (!searchState.hasAmapKey) {
                            Spacer(modifier = Modifier.width(8.dp))
                            ActionPillButton(
                                label = "配置高德 Key",
                                highlighted = false,
                                onClick = onConfigureAmapKey,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddLocalVisitDialog(
    onDismiss: () -> Unit,
    onConfirm: (dateIso: String, notes: String) -> Unit,
) {
    var dateText by remember { mutableStateOf(formatEpochMillisAsIsoDate(System.currentTimeMillis())) }
    var notesText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    TopLevelDialog(
        show = true,
        title = "添加到访记录",
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .squircleBackground(colors.surfaceContainerHigh, 14.dp)
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Calendar,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "到访日期",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                        Text(
                            text = dateText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                        )
                    }
                }
                Text(
                    text = "选择",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary,
                )
            }
            LocationsTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = "到访备注（选填）",
                singleLine = false,
                minLines = 2,
                maxLines = 4,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    text = "添加",
                    onClick = { onConfirm(dateText.trim(), notesText.trim()) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    ChinaDatePickerSheet(
        show = showDatePicker,
        title = "选择到访日期",
        initialDate = dateText,
        onDismiss = { showDatePicker = false },
        onConfirm = { picked ->
            dateText = picked
            showDatePicker = false
        },
    )
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = colors.onSurfaceVariantSummary,
            modifier = Modifier.width(56.dp),
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatusTag(text: String, container: Color, tint: Color) {
    Box(
        modifier = Modifier
            .squircleBackground(color = container, cornerRadius = 8.dp)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text = text, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = tint)
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    highlighted: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val backgroundColor = when {
        !enabled -> colors.surfaceContainerHigh.copy(alpha = 0.6f)
        highlighted -> colors.primary
        else -> colors.surfaceContainerHigh
    }
    val textColor = when {
        !enabled -> colors.onSurfaceVariantSummary.copy(alpha = 0.6f)
        highlighted -> colors.onPrimary
        else -> colors.onSurface
    }
    Box(
        modifier = Modifier
            .squircleBackground(
                color = backgroundColor,
                cornerRadius = 12.dp,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
        )
    }
}
