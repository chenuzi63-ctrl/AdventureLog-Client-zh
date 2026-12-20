package com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.feature.locations.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.locations.model.LocationSortField
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsFilterPill
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.GridView
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地点列表视图模式：紧凑行卡片或大图卡片网格。
 */
enum class PlacesView { ROWS, PHOTOS }

private const val Prefs = "places_ui"
private const val Key = "view"

@Composable
internal fun rememberPlacesView(): Pair<PlacesView, (PlacesView) -> Unit> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(Prefs, Context.MODE_PRIVATE) }
    var view by remember {
        val saved = prefs.getString(Key, null)
        mutableStateOf(PlacesView.entries.firstOrNull { it.name == saved } ?: PlacesView.ROWS)
    }
    return view to { chosen ->
        view = chosen
        prefs.edit().putString(Key, chosen.name).apply()
    }
}

/**
 * 搜索栏右侧视图切换按钮（纯 Miuix `IconButton` + `miuix-icons`）。
 */
@Composable
internal fun PlacesViewToggle(
    view: PlacesView,
    onChange: (PlacesView) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon, description, next) = when (view) {
        PlacesView.ROWS -> Triple(MiuixIcons.GridView, "网格视图", PlacesView.PHOTOS)
        PlacesView.PHOTOS -> Triple(MiuixIcons.ListView, "列表视图", PlacesView.ROWS)
    }
    IconButton(
        onClick = { onChange(next) },
        backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
        cornerRadius = 14.dp,
        minWidth = 46.dp,
        minHeight = 46.dp,
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MiuixTheme.colorScheme.onSurfaceContainer,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** 排序芯片文案。 */
internal fun sortLabel(field: LocationSortField): String = when (field) {
    LocationSortField.UPDATED_AT -> "最近更新"
    LocationSortField.VISIT_DATE -> "到访日期"
    LocationSortField.NAME -> "名称"
    LocationSortField.RATING -> "评分"
    LocationSortField.COUNTRY -> "国家"
}

/** 分类芯片文案，自动将 `General` 映射为「通用」。 */
internal fun categoryLabel(names: List<String>): String = when (names.size) {
    0 -> "分类"
    1 -> localizedCategoryDisplayName(names.first())
    else -> "${localizedCategoryDisplayName(names.first())} +${names.size - 1}"
}

/**
 * 地点筛选芯片行：筛选、分类、排序（纯 Miuix HyperOS 胶囊风格）。
 */
@Composable
internal fun PlacesFilterChips(
    sheetFilterCount: Int,
    categoryNames: List<String>,
    sortField: LocationSortField,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    sortDirection: SortDirection = SortDirection.DESCENDING,
    onOpenSort: () -> Unit = onOpen,
    onOpenCategories: () -> Unit = onOpen,
) {
    val directionMark = if (sortDirection == SortDirection.ASCENDING) "↑" else "↓"
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocationsFilterPill(
            label = if (sheetFilterCount > 0) "筛选 · $sheetFilterCount" else "筛选",
            selected = sheetFilterCount > 0,
            leadingIcon = ChinaIcons.Tune,
            onClick = onOpen,
        )
        LocationsFilterPill(
            label = categoryLabel(categoryNames),
            selected = categoryNames.isNotEmpty(),
            trailingIcon = ChinaIcons.ExpandMore,
            onClick = onOpenCategories,
        )
        LocationsFilterPill(
            label = "排序：${sortLabel(sortField)} $directionMark",
            selected = sortField != LocationSortField.UPDATED_AT || sortDirection != SortDirection.DESCENDING,
            leadingIcon = ChinaIcons.Sort,
            onClick = onOpenSort,
        )
    }
}
