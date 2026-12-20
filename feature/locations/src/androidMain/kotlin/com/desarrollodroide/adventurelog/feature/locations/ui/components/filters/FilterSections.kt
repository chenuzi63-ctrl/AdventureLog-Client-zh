package com.desarrollodroide.adventurelog.feature.locations.ui.components.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.feature.locations.localizeLocationMessage
import com.desarrollodroide.adventurelog.feature.locations.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.locations.model.LocationSortField
import com.desarrollodroide.adventurelog.feature.locations.model.TagCount
import com.desarrollodroide.adventurelog.feature.locations.model.VisitedFilter
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsFilterPill
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsIconBadge
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSegmentedChoice
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel.CategoriesState
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel.TagsState
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 筛选面板分节标题 + 可选右侧动作。 */
@Composable
internal fun FilterSection(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 30.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            trailing?.invoke()
        }
        content()
    }
}

/** 全部 / 已去过 / 计划去 分段选择。 */
@Composable
internal fun VisitChoice(visitedFilter: VisitedFilter, onChange: (VisitedFilter) -> Unit) {
    LocationsSegmentedChoice(
        options = listOf(
            VisitedFilter.ALL to "全部",
            VisitedFilter.VISITED to "已去过",
            VisitedFilter.NOT_VISITED to "计划去",
        ),
        selected = visitedFilter,
        onSelect = onChange,
    )
}

/** 排序字段与排序方向选择。 */
@Composable
internal fun SortChoice(
    sortField: LocationSortField,
    sortDirection: SortDirection,
    onFieldChange: (LocationSortField) -> Unit,
    onDirectionChange: (SortDirection) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LocationSortField.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { field ->
                    val chosen = field == sortField
                    LocationsFilterPill(
                        label = fieldLabel(field),
                        selected = chosen,
                        leadingIcon = if (chosen) ChinaIcons.Check else null,
                        onClick = { onFieldChange(field) },
                        role = Role.RadioButton,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        val (ascending, descending) = directionLabels(sortField)
        LocationsSegmentedChoice(
            options = listOf(
                SortDirection.ASCENDING to ascending,
                SortDirection.DESCENDING to descending,
            ),
            selected = sortDirection,
            onSelect = onDirectionChange,
        )
    }
}

/** 排序字段的自然方向：名称/国家升序，其余降序。 */
internal fun naturalDirection(field: LocationSortField): SortDirection =
    if (field == LocationSortField.NAME || field == LocationSortField.COUNTRY) SortDirection.ASCENDING else SortDirection.DESCENDING

internal fun fieldLabel(field: LocationSortField): String = when (field) {
    LocationSortField.UPDATED_AT -> "最近更新"
    LocationSortField.VISIT_DATE -> "到访日期"
    LocationSortField.NAME -> "名称"
    LocationSortField.RATING -> "评分"
    LocationSortField.COUNTRY -> "国家"
}

/** 升序与降序的人性化中文文案。 */
internal fun directionLabels(field: LocationSortField): Pair<String, String> = when (field) {
    LocationSortField.NAME, LocationSortField.COUNTRY -> "A → Z" to "Z → A"
    LocationSortField.RATING -> "从低到高" to "从高到低"
    LocationSortField.UPDATED_AT, LocationSortField.VISIT_DATE -> "从旧到新" to "从新到旧"
}

/** 分类多选芯片组（纯 Miuix HyperOS 胶囊）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryFilterChips(
    selected: List<String>,
    categoriesState: CategoriesState,
    onChange: (List<String>) -> Unit,
    onRetry: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    when (categoriesState) {
        is CategoriesState.Loading -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(size = 24.dp)
        }

        is CategoriesState.Error -> Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            colors = CardDefaults.defaultColors(
                color = colors.errorContainer.copy(alpha = 0.45f),
                contentColor = colors.onErrorContainer,
            ),
            insideMargin = PaddingValues(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = localizeLocationMessage(categoriesState.message),
                    style = MiuixTheme.textStyles.body2,
                    color = colors.error,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onRetry) {
                    Icon(
                        imageVector = ChinaIcons.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(text = "重试", style = MiuixTheme.textStyles.button)
                }
            }
        }

        is CategoriesState.Success -> if (categoriesState.categories.isEmpty()) {
            Text(
                text = "暂无分类",
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categoriesState.categories.forEach { category ->
                    val on = category.name in selected
                    val count = category.numAdventures.toIntOrNull() ?: 0
                    val label = buildString {
                        if (category.icon.isNotBlank()) append(category.icon).append(' ')
                        append(localizedCategoryDisplayName(category.displayName))
                        if (count > 0) append("  ").append(count)
                    }
                    LocationsFilterPill(
                        label = label,
                        selected = on,
                        leadingIcon = if (on) ChinaIcons.Check else null,
                        onClick = { onChange(if (on) selected - category.name else selected + category.name) },
                        role = Role.Checkbox,
                    )
                }
            }
        }
    }
}

/** 标签多选芯片组（纯 Miuix HyperOS 胶囊）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TagFilterChips(
    selected: List<String>,
    tagsState: TagsState?,
    onChange: (List<String>) -> Unit,
    onRetry: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    when (tagsState) {
        null, is TagsState.Loading -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(size = 24.dp)
        }

        is TagsState.Error -> Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            colors = CardDefaults.defaultColors(
                color = colors.errorContainer.copy(alpha = 0.45f),
                contentColor = colors.onErrorContainer,
            ),
            insideMargin = PaddingValues(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = localizeLocationMessage(tagsState.message),
                    style = MiuixTheme.textStyles.body2,
                    color = colors.error,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onRetry) {
                    Icon(
                        imageVector = ChinaIcons.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(text = "重试", style = MiuixTheme.textStyles.button)
                }
            }
        }

        is TagsState.Ready -> if (tagsState.tags.isEmpty()) {
            Text(
                text = "暂无标签，为地点添加标签后会显示在这里。",
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val gone = selected
                    .filter { name -> tagsState.tags.none { it.name == name } }
                    .map { TagCount(it, 0) }
                (tagsState.tags + gone).forEach { tag ->
                    val on = tag.name in selected
                    LocationsFilterPill(
                        label = if (tag.count > 0) "${tag.name}  ${tag.count}" else tag.name,
                        selected = on,
                        leadingIcon = if (on) ChinaIcons.Check else null,
                        onClick = { onChange(if (on) selected - tag.name else selected + tag.name) },
                        role = Role.Checkbox,
                    )
                }
            }
        }
    }
}

/** 分类分节右侧「管理」按钮。 */
@Composable
internal fun ManageCategoriesButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        minHeight = 32.dp,
        cornerRadius = 10.dp,
        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            imageVector = ChinaIcons.Tune,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "管理",
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** 是否同时显示已加入行程中的地点开关行（纯 Miuix `Card` + `Switch`）。 */
@Composable
internal fun CollectionsSwitchRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
                .heightIn(min = 68.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LocationsIconBadge(icon = ChinaIcons.Folder)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "行程中的地点",
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceContainer,
                )
                Text(
                    text = "同时显示已加入行程的地点",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
            )
        }
    }
}
