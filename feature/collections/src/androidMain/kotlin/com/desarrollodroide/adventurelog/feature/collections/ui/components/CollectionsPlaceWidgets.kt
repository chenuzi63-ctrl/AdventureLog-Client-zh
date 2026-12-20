package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.core.model.GeocodeSearchResult
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.collections.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.ui.components.CameraCapture
import com.desarrollodroide.adventurelog.feature.ui.components.ImagePicker
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData
import com.desarrollodroide.adventurelog.feature.ui.data.ImageType
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlin.math.roundToInt

private const val MAX_TRANSPORT_IMAGES = 10

/**
 * 行程详情页使用的纯 Miuix 0.9.4 地点行卡片（含超椭圆缩略图、操作底栏与删除确认弹窗）。
 */
@Composable
internal fun CollectionsPlaceRow(
    location: Location,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onAddPhoto: () -> Unit,
    onDelete: () -> Unit,
    onManageCollections: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onRemoveFromCollection: () -> Unit,
    isOwner: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick,
        onLongPress = { showMenu = true },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 74.dp)
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CollectionPlaceThumbnail(location)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = location.name,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = listOfNotNull(
                    location.region?.name?.takeIf { it.isNotBlank() }
                        ?: location.location?.substringBefore(',')?.trim()?.takeIf { it.isNotBlank() },
                    location.category?.displayName?.takeIf { it.isNotBlank() }?.let(::localizedCategoryDisplayName),
                ).joinToString(" · ")
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val rating = location.rating?.roundToInt()?.takeIf { it > 0 }
                if (rating != null || location.isVisited) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (location.isVisited) {
                            CollectionsMetaChip(text = "已去过", tone = CollectionsChipTone.ACCENT)
                        }
                        if (rating != null) {
                            CollectionsMetaChip(text = "★ $rating", tone = CollectionsChipTone.NEUTRAL)
                        }
                    }
                }
            }

            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = ChinaIcons.More,
                    contentDescription = "更多选项",
                    tint = colors.onSurfaceVariantActions,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    TopLevelBottomSheet(
        show = showMenu,
        title = location.name,
        onDismissRequest = { showMenu = false },
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(0.dp),
            ) {
                Column {
                    PlaceSheetActionRow(
                        icon = ChinaIcons.Info,
                        label = "查看详情",
                        onClick = { showMenu = false; onClick() },
                    )
                    if (isOwner) {
                        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                        PlaceSheetActionRow(
                            icon = ChinaIcons.Edit,
                            label = "编辑地点",
                            onClick = { showMenu = false; onEdit() },
                        )
                        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                        PlaceSheetActionRow(
                            icon = ChinaIcons.Photos,
                            label = "添加照片",
                            onClick = { showMenu = false; onAddPhoto() },
                        )
                        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                        PlaceSheetActionRow(
                            icon = ChinaIcons.Folder,
                            label = "管理所属行程",
                            onClick = { showMenu = false; onManageCollections() },
                        )
                    }
                    HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                    PlaceSheetActionRow(
                        icon = ChinaIcons.Copy,
                        label = "复制地点",
                        onClick = { showMenu = false; onDuplicate() },
                    )
                    HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                    PlaceSheetActionRow(
                        icon = ChinaIcons.Share,
                        label = "分享地点",
                        onClick = { showMenu = false; onShare() },
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(0.dp),
            ) {
                Column {
                    PlaceSheetActionRow(
                        icon = ChinaIcons.Close,
                        label = "从当前行程移出",
                        destructive = true,
                        onClick = { showMenu = false; onRemoveFromCollection() },
                    )
                    if (isOwner) {
                        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                        PlaceSheetActionRow(
                            icon = ChinaIcons.Delete,
                            label = "删除地点",
                            destructive = true,
                            onClick = {
                                showMenu = false
                                showDeleteConfirm = true
                            },
                        )
                    }
                }
            }
        }
    }

    TopLevelDialog(
        show = showDeleteConfirm,
        title = "删除地点",
        summary = "确定要删除“${location.name}”吗？此操作无法撤销。",
        onDismissRequest = { showDeleteConfirm = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { showDeleteConfirm = false },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "确认删除",
                onClick = {
                    showDeleteConfirm = false
                    onDelete()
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

@Composable
private fun CollectionPlaceThumbnail(location: Location) {
    val colors = MiuixTheme.colorScheme
    val photo = location.images.firstOrNull { it.isPrimary }?.image?.takeIf { it.isNotBlank() }
        ?: location.images.firstOrNull()?.image?.takeIf { it.isNotBlank() }
    val emoji = location.category?.icon?.takeIf { it.isNotBlank() }
    val corner = if (location.isVisited) 14.dp else 26.dp

    Box(
        modifier = Modifier
            .size(54.dp)
            .squircleClip(corner)
            .squircleBackground(
                color = if (location.isVisited) colors.primaryContainer else colors.surfaceContainerHigh,
                cornerRadius = corner,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(
                painter = rememberAsyncImagePainter(
                    model = photo,
                    imageLoader = LocalImageLoader.current,
                ),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (emoji != null) {
            Text(text = emoji, fontSize = 24.sp)
        } else {
            Icon(
                imageVector = ChinaIcons.Location,
                contentDescription = null,
                tint = if (location.isVisited) colors.onPrimaryContainer else colors.onSurfaceVariantActions,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PlaceSheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CollectionsIconBadge(
            icon = icon,
            size = 34.dp,
            iconSize = 18.dp,
            cornerRadius = 10.dp,
            tint = if (destructive) colors.error else colors.primary,
            containerColor = if (destructive) colors.errorContainer.copy(alpha = 0.5f) else colors.primaryContainer.copy(alpha = 0.55f),
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.Medium,
            color = if (destructive) colors.error else colors.onSurfaceContainer,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * 纯 Miuix 0.9.4「管理地点所属行程」底部弹窗（[TopLevelBottomSheet] + [Checkbox]）。
 */
@Composable
internal fun CollectionsManageCollectionsSheet(
    location: Location?,
    allCollections: List<UltraSlimCollection>,
    isLoadingCollections: Boolean,
    onUpdateCollections: (String, List<String>) -> Unit,
    onRefreshCollections: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var selectedIds by remember(location?.id) {
        mutableStateOf(location?.collections.orEmpty().toSet())
    }

    LaunchedEffect(location?.id) {
        if (location != null && allCollections.isEmpty()) {
            onRefreshCollections()
        }
    }

    TopLevelBottomSheet(
        show = location != null,
        title = "管理所属行程",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        if (location == null) return@TopLevelBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "选择「${location.name}」所属的行程：",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )

            when {
                isLoadingCollections && allCollections.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(size = 28.dp)
                    }
                }
                allCollections.isEmpty() -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = PaddingValues(18.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "暂无可选行程",
                                style = MiuixTheme.textStyles.body2,
                                color = colors.onSurfaceVariantSummary,
                            )
                            TextButton(text = "刷新列表", onClick = onRefreshCollections)
                        }
                    }
                }
                else -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        cornerRadius = 16.dp,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        LazyColumn {
                            itemsIndexed(allCollections, key = { _, item -> item.id }) { index, item ->
                                val checked = item.id in selectedIds
                                if (index > 0) {
                                    HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .toggleable(
                                            value = checked,
                                            role = Role.Checkbox,
                                            onValueChange = { next ->
                                                selectedIds = if (next) selectedIds + item.id else selectedIds - item.id
                                            },
                                        )
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Checkbox(
                                        state = if (checked) ToggleableState.On else ToggleableState.Off,
                                        onClick = null,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurfaceContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${item.adventureCount} 个地点",
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = colors.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "保存",
                    onClick = { onUpdateCollections(location.id, selectedIds.toList()) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

/**
 * 纯 Miuix 0.9.4 交通地点搜索底部弹窗（[TopLevelBottomSheet]）。
 */
@Composable
internal fun CollectionsLocationSearchSheet(
    show: Boolean,
    title: String = "搜索地点",
    searchResults: List<GeocodeSearchResult>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onLocationSelected: (GeocodeSearchResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var query by remember(show) { mutableStateOf("") }

    TopLevelBottomSheet(
        show = show,
        title = title,
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CollectionsTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = "输入车站、机场或城市名称",
                    useLabelAsPlaceholder = true,
                    leadingIcon = ChinaIcons.Search,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (query.isNotBlank()) onSearch(query.trim())
                    }),
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "搜索",
                    onClick = { if (query.isNotBlank()) onSearch(query.trim()) },
                    enabled = query.isNotBlank() && !isSearching,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                )
            }

            when {
                isSearching -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(size = 28.dp)
                    }
                }
                searchResults.isEmpty() -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = PaddingValues(18.dp),
                    ) {
                        Text(
                            text = if (query.isBlank()) "请输入关键词后点击搜索。" else "未找到匹配地点，请更换关键词重试。",
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                else -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        cornerRadius = 16.dp,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        LazyColumn {
                            items(searchResults) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onLocationSelected(item) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CollectionsIconBadge(
                                        icon = ChinaIcons.Location,
                                        size = 32.dp,
                                        iconSize = 17.dp,
                                        cornerRadius = 9.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name.ifBlank { item.displayName },
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurfaceContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (item.displayName.isNotBlank() && item.displayName != item.name) {
                                            Text(
                                                text = item.displayName,
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = colors.onSurfaceVariantSummary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 纯 Miuix 0.9.4 交通表单图片管理分组（相册 / 拍照 / URL / 设为封面 / 删除）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CollectionsImagesSection(
    images: List<ImageFormData>,
    onImagesChange: (List<ImageFormData>) -> Unit,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf("") }
    var showImagePicker by remember { mutableStateOf(false) }
    var showCameraCapture by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    val addImage: (ImageFormData) -> Unit = { incoming ->
        if (images.size < MAX_TRANSPORT_IMAGES) {
            onImagesChange(images + incoming.copy(isPrimary = images.isEmpty()))
        }
    }
    val addUrlImage = {
        val cleaned = urlInput.trim()
        if (cleaned.isNotEmpty() && images.size < MAX_TRANSPORT_IMAGES) {
            addImage(ImageFormData(uri = cleaned, type = ImageType.URL, isPrimary = images.isEmpty()))
            urlInput = ""
        }
    }

    CollectionsSectionCard(
        title = "图片 (${images.size})",
        icon = ChinaIcons.Image,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CollectionsSegmentedChoice(
                options = listOf(0 to "上传", 1 to "URL 链接"),
                selected = selectedTab,
                onSelect = { selectedTab = it },
            )

            if (images.size >= MAX_TRANSPORT_IMAGES) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    colors = CardDefaults.defaultColors(
                        color = colors.errorContainer.copy(alpha = 0.45f),
                        contentColor = colors.onErrorContainer,
                    ),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Text(
                        text = "最多可添加 $MAX_TRANSPORT_IMAGES 张图片",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.error,
                    )
                }
            } else if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { showImagePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Photos,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = "从相册选择", style = MiuixTheme.textStyles.button)
                    }
                    Button(
                        onClick = { showCameraCapture = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = "拍摄照片", style = MiuixTheme.textStyles.button)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CollectionsTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = "输入图片 URL（https://...）",
                        leadingIcon = ChinaIcons.Link,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { addUrlImage() }),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "添加",
                        onClick = addUrlImage,
                        enabled = urlInput.isNotBlank(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }

            if (images.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 3,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    images.forEachIndexed { index, image ->
                        CollectionImageThumb(
                            image = image,
                            onSetPrimary = {
                                onImagesChange(images.mapIndexed { i, item -> item.copy(isPrimary = i == index) })
                            },
                            onRemove = {
                                val next = images.filterIndexed { i, _ -> i != index }
                                val normalized = if (next.isNotEmpty() && next.none { it.isPrimary }) {
                                    next.mapIndexed { i, item -> item.copy(isPrimary = i == 0) }
                                } else {
                                    next
                                }
                                onImagesChange(normalized)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Text(
                    text = "暂未添加图片，可上传车票、登机牌或沿途风景照片。",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }

    if (showImagePicker) {
        ImagePicker(
            onImageSelected = { picked ->
                showImagePicker = false
                addImage(picked)
            },
            onDismiss = { showImagePicker = false },
        )
    }

    if (showCameraCapture) {
        CameraCapture(
            onImageCaptured = { captured ->
                showCameraCapture = false
                addImage(captured)
            },
            onDismiss = { showCameraCapture = false },
        )
    }
}

@Composable
private fun CollectionImageThumb(
    image: ImageFormData,
    onSetPrimary: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageLoader = LocalImageLoader.current
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .squircleClip(14.dp)
            .background(colors.surfaceContainerHigh)
            .clickable(onClick = onSetPrimary),
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = image.uri, imageLoader = imageLoader),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (image.isPrimary) colors.primary else Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Text(
                text = if (image.isPrimary) "封面" else "设为封面",
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.Medium,
                color = if (image.isPrimary) colors.onPrimary else Color.White,
            )
        }
        IconButton(
            onClick = onRemove,
            backgroundColor = Color.Black.copy(alpha = 0.55f),
            cornerRadius = 14.dp,
            minWidth = 28.dp,
            minHeight = 28.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .clip(CircleShape),
        ) {
            Icon(
                imageVector = ChinaIcons.Close,
                contentDescription = "移除图片",
                tint = Color.White,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
