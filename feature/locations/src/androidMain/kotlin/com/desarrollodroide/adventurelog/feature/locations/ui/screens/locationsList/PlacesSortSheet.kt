package com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.feature.locations.model.LocationSortField
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsIconBadge
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSegmentedChoice
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.FilterSection
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.directionLabels
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.fieldLabel
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.naturalDirection
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Update
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地点排序底部面板（纯 Miuix 0.9.4 `TopLevelBottomSheet` + `Card` + `RadioButtonPreference`）。
 */
@Composable
internal fun PlacesSortSheet(
    sortField: LocationSortField,
    sortDirection: SortDirection,
    onChange: (LocationSortField, SortDirection) -> Unit,
    onDismiss: () -> Unit,
    fields: List<LocationSortField> = LocationSortField.entries,
    show: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    TopLevelBottomSheet(
        show = show,
        title = "排序",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = sortSummary(sortField, sortDirection),
                style = MiuixTheme.textStyles.footnote1,
                color = colors.primary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                fields.forEachIndexed { index, field ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp, end = 16.dp),
                            color = colors.dividerLine.copy(alpha = 0.45f),
                        )
                    }
                    val isSelected = field == sortField
                    RadioButtonPreference(
                        title = fieldLabel(field),
                        selected = isSelected,
                        radioButtonLocation = RadioButtonLocation.End,
                        startAction = {
                            LocationsIconBadge(
                                icon = fieldIcon(field),
                                size = 34.dp,
                                iconSize = 18.dp,
                                tint = if (isSelected) colors.primary else colors.onSurfaceVariantActions,
                                containerColor = if (isSelected) {
                                    colors.primary.copy(alpha = 0.14f)
                                } else {
                                    colors.surfaceContainerHigh
                                },
                            )
                        },
                        onClick = {
                            if (field != sortField) {
                                onChange(field, naturalDirection(field))
                            }
                        },
                    )
                }
            }

            FilterSection("排序方向") {
                val (ascending, descending) = directionLabels(sortField)
                LocationsSegmentedChoice(
                    options = listOf(
                        SortDirection.ASCENDING to ascending,
                        SortDirection.DESCENDING to descending,
                    ),
                    selected = sortDirection,
                    onSelect = { onChange(sortField, it) },
                )
            }

            TextButton(
                text = "完成",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

private fun fieldIcon(field: LocationSortField): ImageVector = when (field) {
    LocationSortField.UPDATED_AT -> MiuixIcons.Update
    LocationSortField.VISIT_DATE -> ChinaIcons.Calendar
    LocationSortField.NAME -> ChinaIcons.Sort
    LocationSortField.RATING -> ChinaIcons.Favorites
    LocationSortField.COUNTRY -> ChinaIcons.World
}

/** 排序摘要，如「名称 · A → Z」。 */
internal fun sortSummary(field: LocationSortField, direction: SortDirection): String {
    val (ascending, descending) = directionLabels(field)
    return "${fieldLabel(field)} · ${if (direction == SortDirection.ASCENDING) ascending else descending}"
}
