package com.desarrollodroide.adventurelog.feature.map.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.rememberAsyncImagePainter
import com.adventurelog.china.contract.ChinaPoiSearchItemUiModel
import com.adventurelog.china.ui.components.ChinaPoiSearchResultItem
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.core.model.ChinaPoiCategoryLabels
import com.desarrollodroide.adventurelog.core.model.ChinaPoiItem
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.feature.map.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.koin.compose.koinInject
import org.koin.mp.KoinPlatformTools
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * 为 `feature/map` 页面提供与 [SettingsRepository] 联动的统一 [ChinaMiuixTheme]（支持明暗主题与莫奈动态取色）。
 * 当在独立预览或测试环境未启动 Koin 时，自动降级为默认系统主题，避免崩溃。
 */
@Composable
internal fun MapThemeHost(
    content: @Composable () -> Unit,
) {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        ChinaMiuixTheme(content = content)
        return
    }
    val settingsRepository: SettingsRepository = koinInject()
    val themeMode by settingsRepository.getThemeMode().collectAsStateWithLifecycle(initialValue = ThemeMode.AUTO)
    val useDynamicColors by settingsRepository.getUseDynamicColors().collectAsStateWithLifecycle(initialValue = false)

    ChinaMiuixTheme(
        themeMode = themeMode,
        useDynamicColors = useDynamicColors,
        content = content,
    )
}

/**
 * 基于 Miuix 0.9.4 [TextField] 封装的地图搜索输入框：
 * 使用本地同步 [TextFieldValue] 草稿与在途队列防回弹机制，确保快速输入、
 * 中间插入及中文输入法组合态下绝不出现光标回跳，同时支持外部清空同步。
 */
@Composable
internal fun MapSearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector = ChinaIcons.Search,
    trailingIcon: (@Composable () -> Unit)? = null,
    onSearch: () -> Unit = {},
) {
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }
    val pendingSent = remember { ArrayDeque<String>() }

    LaunchedEffect(value) {
        if (value == fieldValue.text) {
            pendingSent.clear()
        } else {
            val echoIndex = pendingSent.indexOf(value)
            if (echoIndex >= 0) {
                repeat(echoIndex + 1) { pendingSent.removeFirst() }
            } else {
                pendingSent.clear()
                fieldValue = TextFieldValue(
                    text = value,
                    selection = TextRange(value.length),
                )
            }
        }
    }

    val colors = MiuixTheme.colorScheme
    TextField(
        value = fieldValue,
        onValueChange = { incoming ->
            val textChanged = incoming.text != fieldValue.text
            fieldValue = incoming
            if (textChanged) {
                if (pendingSent.size >= 32) pendingSent.removeFirst()
                pendingSent.addLast(incoming.text)
                onValueChange(incoming.text)
            }
        },
        label = label,
        useLabelAsPlaceholder = true,
        singleLine = true,
        maxLines = 1,
        cornerRadius = 16.dp,
        insideMargin = DpSize(12.dp, 12.dp),
        colors = TextFieldDefaults.textFieldColors(
            backgroundColor = colors.surfaceContainer,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.onSurfaceVariantActions,
                modifier = Modifier
                    .padding(start = 12.dp, end = 6.dp)
                    .size(20.dp),
            )
        },
        trailingIcon = trailingIcon,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * HyperOS 风格超椭圆前置图标徽标。
 */
@Composable
internal fun MapIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 11.dp,
    tint: Color = MiuixTheme.colorScheme.primary,
    containerColor: Color = tint.copy(alpha = 0.14f),
) {
    Box(
        modifier = modifier
            .size(size)
            .squircleBackground(color = containerColor, cornerRadius = cornerRadius),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * 格式化地点副标题（如「云南省 · 景区」），并将 `General` 分类本地化为「通用」。
 */
internal fun mapPlaceRowDetail(location: Location): String = listOfNotNull(
    location.region?.name?.takeIf { it.isNotBlank() }
        ?: location.location?.substringBefore(',')?.trim()?.takeIf { it.isNotBlank() },
    location.category?.displayName?.takeIf { it.isNotBlank() }?.let(::localizedCategoryDisplayName),
).joinToString(" · ")

/**
 * 纯 Miuix 0.9.4 地点信息行，用于标点详情浮层与平板视野侧边栏（零 Material 3 依赖）。
 */
@Composable
internal fun MapPlaceRow(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MapPlaceThumbnail(location)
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
            val detail = mapPlaceRowDetail(location)
            if (detail.isNotEmpty()) {
                Text(
                    text = detail,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val rating = location.rating?.roundToInt()?.takeIf { it > 0 }
        if (rating != null) {
            MapRatingPill(rating = rating)
        }
    }
}

@Composable
private fun MapPlaceThumbnail(location: Location) {
    val colors = MiuixTheme.colorScheme
    val photo = location.images.firstOrNull()?.image?.takeIf { it.isNotBlank() }
    val emoji = location.category?.icon?.takeIf { it.isNotBlank() }
    val corner = if (location.isVisited) 16.dp else 28.dp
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
            Text(text = emoji, fontSize = 22.sp)
        } else {
            Icon(
                imageVector = ChinaIcons.Location,
                contentDescription = null,
                tint = if (location.isVisited) colors.onPrimaryContainer else colors.onSurfaceVariantActions,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun MapRatingPill(rating: Int) {
    val colors = MiuixTheme.colorScheme
    val top = rating >= 5
    Box(
        modifier = Modifier
            .squircleBackground(
                color = if (top) colors.primaryContainer else colors.secondaryContainer,
                cornerRadius = 10.dp,
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clearAndSetSemantics { contentDescription = "评分 $rating / 5" },
    ) {
        Text(
            text = "★ $rating",
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = FontWeight.Bold,
            color = if (top) colors.onPrimaryContainer else colors.onSecondaryContainer,
        )
    }
}

/**
 * 纯 Miuix 0.9.4 位置操作底栏（替代 Material 3 `OpenInMapsSheet`）：
 * 不唤起任何第三方外部导航软件，仅提供「复制地址」与「复制经纬度」。
 */
@Composable
internal fun MapLocationActionsSheet(
    show: Boolean,
    placeName: String,
    latitude: String,
    longitude: String,
    address: String?,
    onCopied: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val colors = MiuixTheme.colorScheme
    val hasCoordinates = latitude.isNotBlank() && longitude.isNotBlank()
    val coordinates = if (hasCoordinates) "$latitude, $longitude" else ""
    val addressText = address?.takeIf { it.isNotBlank() } ?: placeName

    TopLevelBottomSheet(
        show = show,
        title = "位置操作",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(0.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = placeName,
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!address.isNullOrBlank() && address != placeName) {
                    Text(
                        text = address,
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (hasCoordinates) {
                    Text(
                        text = "经纬度：$coordinates",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(color = colors.surfaceContainerHigh),
            ) {
                if (addressText.isNotBlank()) {
                    MapActionItemRow(
                        icon = ChinaIcons.Location,
                        title = "复制地址",
                        subtitle = addressText,
                        onClick = {
                            clipboard.setText(AnnotatedString(addressText))
                            onCopied("已复制地址")
                            onDismiss()
                        },
                    )
                }
                if (addressText.isNotBlank() && hasCoordinates) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
                if (hasCoordinates) {
                    MapActionItemRow(
                        icon = ChinaIcons.Copy,
                        title = "复制经纬度",
                        subtitle = coordinates,
                        onClick = {
                            clipboard.setText(AnnotatedString(coordinates))
                            onCopied("已复制经纬度")
                            onDismiss()
                        },
                    )
                }
            }

            TextButton(
                text = "关闭",
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MapActionItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MapIconBadge(
            icon = icon,
            tint = colors.primary,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 地图右侧悬浮辅助按钮组（缩放 / 复位全景 / 刷新），纯 Miuix 0.9.4 HyperOS 超椭圆胶囊风格。
 */
@Composable
internal fun MapAuxiliaryControls(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRecenter: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceContainer.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, colors.outline.copy(alpha = 0.25f)),
            shadowElevation = 6.dp,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onZoomIn,
                    minWidth = 44.dp,
                    minHeight = 44.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Add,
                        contentDescription = "放大",
                        tint = colors.onSurfaceContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                HorizontalDivider(modifier = Modifier.width(26.dp))
                IconButton(
                    onClick = onZoomOut,
                    minWidth = 44.dp,
                    minHeight = 44.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Minus,
                        contentDescription = "缩小",
                        tint = colors.onSurfaceContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceContainer.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, colors.outline.copy(alpha = 0.25f)),
            shadowElevation = 6.dp,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onRecenter,
                    minWidth = 44.dp,
                    minHeight = 44.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Location,
                        contentDescription = "定位全景",
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                HorizontalDivider(modifier = Modifier.width(26.dp))
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    minWidth = 44.dp,
                    minHeight = 44.dp,
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(size = 18.dp)
                    } else {
                        Icon(
                            imageVector = ChinaIcons.Refresh,
                            contentDescription = "刷新地图",
                            tint = colors.onSurfaceContainer,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 地图顶部展开式国内 POI 搜索栏与结果浮层（纯 Miuix 0.9.4 + [ChinaPoiSearchResultItem]）。
 */
@Composable
internal fun MapPoiSearchOverlay(
    visible: Boolean,
    query: String,
    results: List<ChinaPoiItem>,
    isSearching: Boolean,
    degraded: Boolean,
    degradedMessage: String?,
    errorMessage: String?,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
    onSelectPoi: (ChinaPoiItem) -> Unit,
    onCopyPoiAddress: (ChinaPoiItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface.copy(alpha = 0.97f),
            border = BorderStroke(0.75.dp, colors.outline.copy(alpha = 0.25f)),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MapSearchTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        label = "搜索国内景点、城市或地标 POI",
                        onSearch = onSearch,
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = onClear,
                                    minWidth = 36.dp,
                                    minHeight = 36.dp,
                                ) {
                                    Icon(
                                        imageVector = ChinaIcons.Clear,
                                        contentDescription = "清空搜索",
                                        tint = colors.onSurfaceVariantActions,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (isSearching) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(size = 20.dp)
                        }
                    } else if (query.isNotBlank()) {
                        TextButton(
                            text = "搜索",
                            onClick = onSearch,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        )
                    } else {
                        IconButton(
                            onClick = onClose,
                            minWidth = 40.dp,
                            minHeight = 40.dp,
                        ) {
                            Icon(
                                imageVector = ChinaIcons.Close,
                                contentDescription = "收起搜索",
                                tint = colors.onSurfaceVariantActions,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (degraded && !degradedMessage.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .squircleBackground(
                                color = colors.secondaryContainer,
                                cornerRadius = 12.dp,
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Info,
                            contentDescription = null,
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = degradedMessage,
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSecondaryContainer,
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.error,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                if (results.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(results, key = { "${it.id}_${it.lat}_${it.lon}" }) { poi ->
                            val address = poi.displayName.ifBlank {
                                listOfNotNull(poi.province, poi.city, poi.district)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ")
                                    .ifBlank { poi.name }
                            }
                            ChinaPoiSearchResultItem(
                                model = ChinaPoiSearchItemUiModel(
                                    id = poi.id,
                                    name = poi.name,
                                    address = address,
                                    categoryLabel = ChinaPoiCategoryLabels.labelFor(poi.category),
                                    providerLabel = ChinaPoiCategoryLabels.providerLabelFor(poi.provider),
                                ),
                                onSelect = { onSelectPoi(poi) },
                                onCopyAddress = { onCopyPoiAddress(poi) },
                            )
                        }
                    }
                } else if (!isSearching && errorMessage == null && query.trim().length >= 2) {
                    Text(
                        text = "未找到匹配的国内 POI，可尝试更具体的地标名称。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * 选中搜索结果 POI 后展示的底部详情浮层（支持复制地址、复制经纬度与快速添加地点）。
 */
@Composable
internal fun MapPoiDetailCard(
    poi: ChinaPoiItem,
    onCopyAddress: () -> Unit,
    onCopyCoordinates: () -> Unit,
    onAddLocation: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val address = poi.displayName.ifBlank {
        listOfNotNull(poi.province, poi.city, poi.district)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { poi.name }
    }
    val categoryLabel = ChinaPoiCategoryLabels.labelFor(poi.category)
    val providerLabel = ChinaPoiCategoryLabels.providerLabelFor(poi.provider)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(0.75.dp, colors.outline.copy(alpha = 0.25f)),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MapIconBadge(
                    icon = ChinaIcons.Location,
                    size = 42.dp,
                    iconSize = 22.dp,
                    tint = colors.primary,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = poi.name,
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurfaceContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(
                            modifier = Modifier
                                .squircleBackground(
                                    color = colors.primaryContainer,
                                    cornerRadius = 6.dp,
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "$categoryLabel · $providerLabel",
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onPrimaryContainer,
                            )
                        }
                    }
                    Text(
                        text = address,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    minWidth = 36.dp,
                    minHeight = 36.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Close,
                        contentDescription = "关闭",
                        tint = colors.onSurfaceVariantActions,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onCopyAddress,
                    colors = ButtonDefaults.buttonColors(),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Copy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("复制地址", style = MiuixTheme.textStyles.button, maxLines = 1)
                }
                Button(
                    onClick = onCopyCoordinates,
                    colors = ButtonDefaults.buttonColors(),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Location,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("复制坐标", style = MiuixTheme.textStyles.button, maxLines = 1)
                }
                Button(
                    onClick = onAddLocation,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("记为地点", style = MiuixTheme.textStyles.button, maxLines = 1)
                }
            }
        }
    }
}
