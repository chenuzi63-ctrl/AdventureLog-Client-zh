package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.core.model.TripStatus
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionSortField
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionSortOptions
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionsTab
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Update
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 行程列表筛选与排序底部面板（纯 Miuix 0.9.4 [OverlayBottomSheet]）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollectionsFilterSheet(
    tab: CollectionsTab,
    onTabSelected: (CollectionsTab) -> Unit,
    statusFilter: TripStatus?,
    onStatusFilterChanged: (TripStatus?) -> Unit,
    sortOptions: CollectionSortOptions,
    onSortOptionsChanged: (CollectionSortOptions) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    show: Boolean = true,
) {
    val isDefault = statusFilter == null && sortOptions == CollectionSortOptions()

    OverlayBottomSheet(
        show = show,
        title = "筛选与排序",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (!isDefault) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        text = "重置筛选",
                        onClick = onReset,
                        minHeight = 36.dp,
                    )
                }
            }

            if (tab == CollectionsTab.MINE) {
                SheetSection("行程状态") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusOptions.forEach { (status, label) ->
                            val selected = statusFilter == status
                            CollectionsFilterPill(
                                label = label,
                                selected = selected,
                                onClick = { onStatusFilterChanged(status) },
                                leadingIcon = if (selected) ChinaIcons.Check else null,
                                role = Role.RadioButton,
                            )
                        }
                    }
                }
            }

            SheetSection("排序方式") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    Column(Modifier.selectableGroup()) {
                        SortFields.forEachIndexed { index, (field, label) ->
                            if (index > 0) {
                                HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.4f))
                            }
                            SortRow(
                                label = label,
                                icon = sortIcon(field),
                                selected = sortOptions.sortField == field,
                                onClick = { onSortOptionsChanged(sortOptions.copy(sortField = field)) },
                            )
                        }
                    }
                }
            }

            SheetSection("排序方向") {
                val (ascending, descending) = directionLabels(sortOptions.sortField)
                CollectionsSegmentedChoice(
                    options = listOf(SortDirection.ASCENDING to ascending, SortDirection.DESCENDING to descending),
                    selected = sortOptions.sortDirection,
                    onSelect = { onSortOptionsChanged(sortOptions.copy(sortDirection = it)) },
                )
            }
        }
    }
}

/** 所有行程状态选项。 */
internal val StatusOptions: List<Pair<TripStatus?, String>> = listOf(
    null to "全部",
    TripStatus.FOLDER to "📁 文件夹",
    TripStatus.UPCOMING to "🚀 即将出发",
    TripStatus.IN_PROGRESS to "🎯 进行中",
    TripStatus.COMPLETED to "🏁 已完成",
)

private val SortFields = listOf(
    CollectionSortField.UPDATED_AT to "最近更新",
    CollectionSortField.START_DATE to "开始日期",
    CollectionSortField.NAME to "名称",
)

private fun directionLabels(field: CollectionSortField): Pair<String, String> = when (field) {
    CollectionSortField.NAME -> "A → Z" to "Z → A"
    CollectionSortField.START_DATE, CollectionSortField.UPDATED_AT -> "从旧到新" to "从新到旧"
}

private fun sortIcon(field: CollectionSortField): ImageVector = when (field) {
    CollectionSortField.UPDATED_AT -> MiuixIcons.Update
    CollectionSortField.START_DATE -> ChinaIcons.Calendar
    CollectionSortField.NAME -> ChinaIcons.Sort
}

@Composable
private fun SheetSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.primary,
        )
        content()
    }
}

@Composable
private fun SortRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val badgeBg by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.surfaceContainerHigh,
        label = "sortBadgeBg",
    )
    val badgeFg by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSurfaceVariantActions,
        label = "sortBadgeFg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CollectionsIconBadge(
            icon = icon,
            size = 36.dp,
            iconSize = 19.dp,
            cornerRadius = 10.dp,
            tint = badgeFg,
            containerColor = badgeBg,
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.body1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.primary else colors.onSurfaceContainer,
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(initialScale = 0.5f) + fadeIn(),
            exit = scaleOut(targetScale = 0.5f) + fadeOut(),
        ) {
            Icon(
                imageVector = ChinaIcons.Check,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
