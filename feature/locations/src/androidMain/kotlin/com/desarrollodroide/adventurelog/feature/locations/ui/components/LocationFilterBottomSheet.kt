package com.desarrollodroide.adventurelog.feature.locations.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.feature.locations.model.LocationFilters
import com.desarrollodroide.adventurelog.feature.locations.model.LocationSortField
import com.desarrollodroide.adventurelog.feature.locations.model.VisitedFilter
import com.desarrollodroide.adventurelog.feature.locations.ui.components.categories.ManageCategoriesDialog
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.CategoryFilterChips
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.CollectionsSwitchRow
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.FilterSection
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.ManageCategoriesButton
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.TagFilterChips
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel.CategoriesState
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel.TagsState
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.jetbrains.compose.ui.tooling.preview.Preview
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Reset
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地点筛选底部面板（纯 Miuix 0.9.4 `TopLevelBottomSheet`）。
 */
@Composable
fun LocationsFilterBottomSheet(
    filters: LocationFilters,
    categoriesState: CategoriesState,
    onFiltersChanged: (LocationFilters) -> Unit,
    onDismiss: () -> Unit,
    tagsState: TagsState? = null,
    onRetryLoadTags: () -> Unit = {},
    onManageCategoriesClick: () -> Unit = {},
    onRetryLoadCategories: () -> Unit = {},
    onAddCategory: ((String, String) -> Unit)? = null,
    onUpdateCategory: ((String, String, String) -> Unit)? = null,
    onDeleteCategory: ((String) -> Unit)? = null,
    show: Boolean = true,
) {
    var localFilters by remember(filters, show) { mutableStateOf(filters) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }

    TopLevelBottomSheet(
        show = show,
        title = "筛选",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(0.dp, 0.dp),
    ) {
        LocationsFilterContent(
            filters = localFilters,
            categoriesState = categoriesState,
            tagsState = tagsState,
            onRetryLoadTags = onRetryLoadTags,
            onFiltersChanged = { localFilters = it },
            onApply = {
                onFiltersChanged(localFilters)
                onDismiss()
            },
            onCancel = onDismiss,
            onManageCategoriesClick = { showManageCategoriesDialog = true },
            onRetryLoadCategories = onRetryLoadCategories,
        )
    }

    ManageCategoriesDialog(
        show = showManageCategoriesDialog,
        categoriesState = categoriesState,
        onDismiss = { showManageCategoriesDialog = false },
        onAddCategory = { name, icon ->
            onAddCategory?.invoke(name, icon)
            onManageCategoriesClick()
        },
        onEditCategory = { categoryId, name, icon ->
            onUpdateCategory?.invoke(categoryId, name, icon)
            onManageCategoriesClick()
        },
        onDeleteCategory = { categoryId ->
            onDeleteCategory?.invoke(categoryId)
            onManageCategoriesClick()
        },
        onRetryLoadCategories = onRetryLoadCategories,
    )
}

/**
 * 筛选面板主体内容：支持分类、标签和行程地点开关，保留重置、取消、应用操作。
 */
@Composable
internal fun LocationsFilterContent(
    filters: LocationFilters,
    categoriesState: CategoriesState,
    onFiltersChanged: (LocationFilters) -> Unit,
    onApply: () -> Unit,
    tagsState: TagsState? = null,
    onRetryLoadTags: () -> Unit = {},
    onCancel: () -> Unit,
    onManageCategoriesClick: () -> Unit = {},
    onRetryLoadCategories: () -> Unit = {},
) {
    val active = getActiveFiltersCount(filters)
    val colors = MiuixTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = activeFiltersLabel(active),
                style = MiuixTheme.textStyles.footnote1,
                color = if (active > 0) colors.primary else colors.onSurfaceVariantSummary,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    val defaults = LocationFilters()
                    onFiltersChanged(
                        filters.copy(
                            categoryNames = defaults.categoryNames,
                            tags = defaults.tags,
                            includeCollections = defaults.includeCollections,
                        ),
                    )
                },
                enabled = active > 0,
                backgroundColor = if (active > 0) colors.surfaceContainerHigh else colors.surfaceContainer,
                cornerRadius = 12.dp,
            ) {
                Icon(
                    imageVector = MiuixIcons.Reset,
                    contentDescription = "重置筛选",
                    tint = if (active > 0) colors.onSurfaceContainer else colors.disabledOnSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            FilterSection(
                title = if (filters.categoryNames.isEmpty()) "分类" else "分类 · 已选 ${filters.categoryNames.size} 项",
                trailing = if (categoriesState is CategoriesState.Success) {
                    { ManageCategoriesButton(onManageCategoriesClick) }
                } else null,
            ) {
                CategoryFilterChips(
                    selected = filters.categoryNames,
                    categoriesState = categoriesState,
                    onChange = { onFiltersChanged(filters.copy(categoryNames = it)) },
                    onRetry = onRetryLoadCategories,
                )
            }
            FilterSection(
                title = if (filters.tags.isEmpty()) "标签" else "标签 · 已选 ${filters.tags.size} 项",
            ) {
                TagFilterChips(
                    selected = filters.tags,
                    tagsState = tagsState,
                    onChange = { onFiltersChanged(filters.copy(tags = it)) },
                    onRetry = onRetryLoadTags,
                )
            }
            CollectionsSwitchRow(filters.includeCollections) {
                onFiltersChanged(filters.copy(includeCollections = it))
            }
        }

        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.45f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = onCancel,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = ChinaIcons.Check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "应用",
                    style = MiuixTheme.textStyles.button,
                    color = colors.onPrimary,
                )
            }
        }
    }
}

private fun activeFiltersLabel(count: Int): String = when (count) {
    0 -> "未应用筛选条件"
    1 -> "已应用 1 个筛选条件"
    else -> "已应用 $count 个筛选条件"
}

private fun getActiveFiltersCount(filters: LocationFilters): Int {
    var count = 0
    if (filters.categoryNames.isNotEmpty()) count++
    if (filters.tags.isNotEmpty()) count++
    if (!filters.includeCollections) count++
    return count
}

@Preview
@Composable
fun LocationsFilterBottomSheetPreview() {
    val mockFilters = LocationFilters(
        categoryNames = listOf("Hiking", "Camping"),
        sortField = LocationSortField.NAME,
        sortDirection = SortDirection.ASCENDING,
        visitedFilter = VisitedFilter.VISITED,
        includeCollections = true,
    )

    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface {
            LocationsFilterContent(
                filters = mockFilters,
                categoriesState = CategoriesState.Success(emptyList()),
                onFiltersChanged = {},
                onApply = {},
                onCancel = {},
                onManageCategoriesClick = {},
                onRetryLoadCategories = {},
            )
        }
    }
}
