package com.desarrollodroide.adventurelog.feature.locations.ui.components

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.core.model.Currencies
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.model.userTags
import com.desarrollodroide.adventurelog.feature.locations.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import kotlin.math.roundToInt

/**
 * 组装地点副标题：「地区 · 分类」。
 */
internal fun locationCardSubtitle(location: Location): String = listOfNotNull(
    location.region?.name?.takeIf { it.isNotBlank() }
        ?: location.location?.substringBefore(',')?.trim()?.takeIf { it.isNotBlank() },
    location.category?.displayName?.takeIf { it.isNotBlank() }?.let(::localizedCategoryDisplayName),
).joinToString(" · ")

/**
 * HyperOS 风格地点列表行卡片（纯 Miuix 0.9.4 `Card` + 超椭圆缩略图 + `TopLevelBottomSheet` 操作面板）。
 */
@Composable
internal fun LocationListCard(
    location: Location,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onAddPhoto: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onManageCollections: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showActions: Boolean = true,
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
        onLongPress = if (showActions) ({ showMenu = true }) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LocationThumbnail(location = location)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = location.name,
                        style = MiuixTheme.textStyles.headline1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (location.isVisited) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.primary),
                        )
                    }
                }
                val subtitle = locationCardSubtitle(location)
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val rating = location.rating?.roundToInt()?.takeIf { it > 0 }
            if (rating != null) {
                LocationRatingBadge(rating = rating)
            }
            if (showActions) {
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
    }

    LocationActionsMiuixSheet(
        show = showMenu,
        location = location,
        onDismiss = { showMenu = false },
        onOpenDetails = {
            showMenu = false
            onClick()
        },
        onEdit = {
            showMenu = false
            onEdit()
        },
        onAddPhoto = if (location.images.none { it.image.isNotBlank() }) {
            {
                showMenu = false
                onAddPhoto()
            }
        } else null,
        onManageCollections = {
            showMenu = false
            onManageCollections()
        },
        onDuplicate = {
            showMenu = false
            onDuplicate()
        },
        onShare = {
            showMenu = false
            onShare()
        },
        onRequestDelete = {
            showMenu = false
            showDeleteConfirm = true
        },
    )

    LocationDeleteConfirmDialog(
        show = showDeleteConfirm,
        locationName = location.name,
        onDismiss = { showDeleteConfirm = false },
        onConfirm = {
            showDeleteConfirm = false
            onDelete()
        },
    )
}

/**
 * HyperOS 风格地点大图卡片（网格视图，纯 Miuix 0.9.4 `Card`）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LocationPhotoCard(
    location: Location,
    collections: List<UltraSlimCollection>,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onAddPhoto: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onManageCollections: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme
    val imageLoader = LocalImageLoader.current
    val coverUrl = location.images.firstOrNull()?.image?.takeIf { it.isNotBlank() }
    val hasImage = coverUrl != null

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick,
        onLongPress = { showMenu = true },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            val photoModifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 2f)
            if (hasImage) {
                Image(
                    painter = rememberAsyncImagePainter(model = coverUrl, imageLoader = imageLoader),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = photoModifier,
                )
            } else {
                Box(
                    modifier = photoModifier.background(colors.secondaryContainer.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = location.category?.icon?.takeIf { it.isNotBlank() } ?: "📍",
                        fontSize = 44.sp,
                        modifier = Modifier.padding(bottom = 36.dp),
                    )
                }
            }

            val ink = if (hasImage) Color.White else colors.onSurfaceContainer
            val softInk = if (hasImage) Color.White.copy(alpha = 0.82f) else colors.onSurfaceVariantSummary
            val scrim = if (hasImage) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.55f),
                        Color.Black.copy(alpha = 0.9f),
                    ),
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        colors.surfaceContainer.copy(alpha = 0.92f),
                        colors.surfaceContainer,
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(brush = scrim)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = location.name,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                location.location?.takeIf { it.isNotBlank() }?.let { address ->
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Location,
                            contentDescription = null,
                            tint = softInk,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = address,
                            style = MiuixTheme.textStyles.footnote1,
                            color = softInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val rating = location.rating?.roundToInt()?.takeIf { it > 0 }
                val categoryName = location.category?.displayName?.takeIf { it.isNotBlank() }?.let(::localizedCategoryDisplayName)
                if (rating != null || categoryName != null) {
                    Spacer(Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (rating != null) {
                            Text(
                                text = "★".repeat(rating.coerceAtMost(5)),
                                style = MiuixTheme.textStyles.footnote1,
                                color = ink,
                            )
                        }
                        if (categoryName != null) {
                            Text(
                                text = categoryName,
                                style = MiuixTheme.textStyles.footnote1,
                                color = softInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                location.price?.let { price ->
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "¥ ${Currencies.formatAmount(price)} CNY",
                        style = MiuixTheme.textStyles.footnote1,
                        color = softInk,
                    )
                }

                val tags = location.tags.userTags()
                val collectionNames = location.collections.mapNotNull { id ->
                    collections.find { it.id == id }?.name
                }
                if (!location.isPublic || collectionNames.isNotEmpty() || tags.isNotEmpty() || !hasImage) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val chipBg = if (hasImage) Color.White.copy(alpha = 0.22f) else colors.surfaceContainerHigh
                        val chipFg = if (hasImage) Color.White else colors.onSurfaceContainer
                        if (!location.isPublic) {
                            CardMetaChip(text = "🔒 私密", background = chipBg, foreground = chipFg)
                        }
                        collectionNames.take(2).forEach { name ->
                            CardMetaChip(text = "📁 $name", background = chipBg, foreground = chipFg)
                        }
                        if (collectionNames.size > 2) {
                            CardMetaChip(text = "+${collectionNames.size - 2}", background = chipBg, foreground = chipFg)
                        }
                        tags.take(3).forEach { tag ->
                            CardMetaChip(text = "#$tag", background = chipBg, foreground = chipFg)
                        }
                        if (!hasImage) {
                            Surface(
                                onClick = onAddPhoto,
                                shape = CircleShape,
                                color = colors.primaryContainer,
                                contentColor = colors.onPrimaryContainer,
                            ) {
                                Text(
                                    text = "+ 添加照片",
                                    style = MiuixTheme.textStyles.footnote2,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Top-end more button
            IconButton(
                onClick = { showMenu = true },
                backgroundColor = Color.Black.copy(alpha = 0.45f),
                cornerRadius = 18.dp,
                minWidth = 36.dp,
                minHeight = 36.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.More,
                    contentDescription = "更多选项",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    LocationActionsMiuixSheet(
        show = showMenu,
        location = location,
        onDismiss = { showMenu = false },
        onOpenDetails = {
            showMenu = false
            onClick()
        },
        onEdit = {
            showMenu = false
            onEdit()
        },
        onAddPhoto = if (!hasImage) {
            {
                showMenu = false
                onAddPhoto()
            }
        } else null,
        onManageCollections = {
            showMenu = false
            onManageCollections()
        },
        onDuplicate = {
            showMenu = false
            onDuplicate()
        },
        onShare = {
            showMenu = false
            onShare()
        },
        onRequestDelete = {
            showMenu = false
            showDeleteConfirm = true
        },
    )

    LocationDeleteConfirmDialog(
        show = showDeleteConfirm,
        locationName = location.name,
        onDismiss = { showDeleteConfirm = false },
        onConfirm = {
            showDeleteConfirm = false
            onDelete()
        },
    )
}

@Composable
private fun LocationThumbnail(location: Location) {
    val photo = location.images.firstOrNull()?.image?.takeIf { it.isNotBlank() }
    val colors = MiuixTheme.colorScheme
    val corner = if (location.isVisited) 16.dp else 28.dp
    Box(
        modifier = Modifier
            .size(56.dp)
            .squircleClip(corner)
            .background(
                if (location.isVisited) colors.primaryContainer.copy(alpha = 0.5f)
                else colors.surfaceContainerHigh,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(
                painter = rememberAsyncImagePainter(model = photo, imageLoader = LocalImageLoader.current),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = location.category?.icon?.takeIf { it.isNotBlank() } ?: "📍",
                fontSize = 24.sp,
            )
        }
    }
}

@Composable
private fun LocationRatingBadge(rating: Int) {
    val colors = MiuixTheme.colorScheme
    val isTop = rating >= 5
    val bg = if (isTop) colors.primaryContainer else colors.secondaryContainer
    val fg = if (isTop) colors.onPrimaryContainer else colors.onSecondaryContainer
    Box(
        modifier = Modifier
            .squircleBackground(color = bg, cornerRadius = 11.dp)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .clearAndSetSemantics { contentDescription = "评分 $rating / 5" },
    ) {
        Text(
            text = "★ $rating",
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Bold,
            color = fg,
        )
    }
}

@Composable
private fun CardMetaChip(text: String, background: Color, foreground: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote2,
            color = foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LocationActionsMiuixSheet(
    show: Boolean,
    location: Location,
    onDismiss: () -> Unit,
    onOpenDetails: () -> Unit,
    onEdit: () -> Unit,
    onAddPhoto: (() -> Unit)?,
    onManageCollections: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    TopLevelBottomSheet(
        show = show,
        title = location.name,
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                ActionSheetRow(icon = ChinaIcons.Info, label = "查看详情", onClick = onOpenDetails)
                ActionSheetDivider()
                ActionSheetRow(icon = ChinaIcons.Edit, label = "编辑地点", onClick = onEdit)
                if (onAddPhoto != null) {
                    ActionSheetDivider()
                    ActionSheetRow(icon = ChinaIcons.Photos, label = "添加照片", onClick = onAddPhoto)
                }
                ActionSheetDivider()
                ActionSheetRow(icon = ChinaIcons.Folder, label = "管理所属行程", onClick = onManageCollections)
                ActionSheetDivider()
                ActionSheetRow(icon = ChinaIcons.Copy, label = "复制地点", onClick = onDuplicate)
                ActionSheetDivider()
                ActionSheetRow(icon = ChinaIcons.Share, label = "分享地点卡片", onClick = onShare)
            }
            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                ActionSheetRow(
                    icon = ChinaIcons.Delete,
                    label = "删除地点",
                    tint = colors.error,
                    onClick = onRequestDelete,
                )
            }
        }
    }
}

@Composable
private fun ActionSheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MiuixTheme.colorScheme.onSurfaceContainer,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LocationsIconBadge(
            icon = icon,
            size = 32.dp,
            iconSize = 18.dp,
            cornerRadius = 9.dp,
            tint = if (tint == MiuixTheme.colorScheme.error) tint else MiuixTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.Medium,
            color = tint,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = ChinaIcons.ChevronForward,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun ActionSheetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 60.dp, end = 16.dp),
        color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.45f),
    )
}

@Composable
private fun LocationDeleteConfirmDialog(
    show: Boolean,
    locationName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    TopLevelDialog(
        show = show,
        title = "确定删除“$locationName”吗？",
        summary = "删除后无法撤销，该地点的到访记录和照片关联也会一并移除。",
        onDismissRequest = onDismiss,
    ) {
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
                text = "删除",
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColors(
                    color = MiuixTheme.colorScheme.error,
                    textColor = MiuixTheme.colorScheme.onError,
                ),
            )
        }
    }
}

/**
 * 纯 Miuix 管理地点所属行程面板（替代 `feature/ui` 中的 M3 `ManageCollectionsDialog`）。
 */
@Composable
internal fun LocationManageCollectionsSheet(
    location: Location?,
    allCollections: List<UltraSlimCollection>,
    isLoadingCollections: Boolean,
    onUpdateCollections: (adventureId: String, collectionIds: List<String>) -> Unit,
    onRefreshCollections: () -> Unit,
    onDismiss: () -> Unit,
) {
    val show = location != null
    var selectedIds by remember(location?.id) {
        mutableStateOf(location?.collections?.toSet().orEmpty())
    }
    LaunchedEffect(location?.id) {
        if (location != null) {
            selectedIds = location.collections.toSet()
        }
    }

    TopLevelBottomSheet(
        show = show,
        title = "管理所属行程",
        endAction = {
            IconButton(onClick = onRefreshCollections) {
                Icon(
                    imageVector = ChinaIcons.Refresh,
                    contentDescription = "刷新行程列表",
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        val currentLocation = location ?: return@TopLevelBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "为“${currentLocation.name}”选择所属行程（已选 ${selectedIds.size} 个）",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            when {
                isLoadingCollections -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(size = 28.dp)
                }

                allCollections.isEmpty() -> Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    insideMargin = PaddingValues(20.dp),
                ) {
                    Text(
                        text = "暂无可选行程，请先在「行程」页创建行程。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                else -> Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    cornerRadius = 16.dp,
                ) {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        itemsIndexed(allCollections, key = { _, item -> item.id }) { index, collection ->
                            val checked = collection.id in selectedIds
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp),
                                    color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.45f),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { on ->
                                            selectedIds = if (on) selectedIds + collection.id else selectedIds - collection.id
                                        },
                                    )
                                    .heightIn(min = 56.dp)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LocationsIconBadge(icon = ChinaIcons.Folder)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = collection.name,
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = FontWeight.Medium,
                                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val dateRange = listOfNotNull(
                                        collection.startDate?.takeIf { it.isNotBlank() },
                                        collection.endDate?.takeIf { it.isNotBlank() },
                                    ).joinToString(" ~ ")
                                    if (dateRange.isNotEmpty()) {
                                        Text(
                                            text = dateRange,
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Checkbox(
                                    state = if (checked) ToggleableState.On else ToggleableState.Off,
                                    onClick = null,
                                )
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
                    onClick = { onUpdateCollections(currentLocation.id, selectedIds.toList()) },
                    enabled = !isLoadingCollections,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
