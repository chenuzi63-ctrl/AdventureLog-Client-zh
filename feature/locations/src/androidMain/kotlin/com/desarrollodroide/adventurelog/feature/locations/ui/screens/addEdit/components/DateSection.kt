package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.common.data.TimezoneData
import com.desarrollodroide.adventurelog.core.common.utils.formatDateForDisplay
import com.desarrollodroide.adventurelog.core.model.VisitFormData
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsDatePickerSheet
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsIconBadge
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSectionCard
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTimePickerSheet
import com.desarrollodroide.adventurelog.feature.locations.ui.components.filters.FilterSection
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DateSection(
    formData: LocationFormData,
    onFormDataChange: (LocationFormData) -> Unit,
    initiallyExpanded: Boolean = false,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var editingVisitIndex by remember { mutableStateOf<Int?>(null) }
    var tempVisitData by remember {
        mutableStateOf(VisitFormData(timezone = TimezoneData.DEFAULT_TIMEZONE))
    }

    LocationsSectionCard(
        title = "日期信息",
        icon = ChinaIcons.Calendar,
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FilterSection("设置") {
                AllDayRow(
                    checked = tempVisitData.isAllDay,
                    onCheckedChange = { isAllDay ->
                        tempVisitData = tempVisitData.copy(isAllDay = isAllDay)
                    },
                )
            }

            VisitDateTimeRow(
                label = "开始日期",
                date = tempVisitData.startDate,
                time = if (tempVisitData.isAllDay) null else tempVisitData.startTime,
                isAllDay = tempVisitData.isAllDay,
                onDateClick = { showStartDatePicker = true },
                onTimeClick = { showStartTimePicker = true },
            )

            VisitDateTimeRow(
                label = "结束日期",
                date = tempVisitData.endDate ?: tempVisitData.startDate,
                time = if (tempVisitData.isAllDay) null else tempVisitData.endTime,
                isAllDay = tempVisitData.isAllDay,
                onDateClick = { showEndDatePicker = true },
                onTimeClick = { showEndTimePicker = true },
            )

            LocationsTextField(
                value = tempVisitData.notes,
                onValueChange = { notes ->
                    tempVisitData = tempVisitData.copy(notes = notes)
                },
                label = "添加本次到访备注",
                leadingIcon = ChinaIcons.Notes,
                singleLine = false,
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            )

            val isFormValid = tempVisitData.startDate.isNotEmpty() &&
                (tempVisitData.isAllDay || (!tempVisitData.startTime.isNullOrEmpty() && !tempVisitData.endTime.isNullOrEmpty()))

            TextButton(
                text = if (editingVisitIndex != null) "更新到访记录" else "添加到访记录",
                onClick = {
                    if (isFormValid) {
                        onFormDataChange(
                            formData.copy(visits = formData.visits.withVisitSaved(editingVisitIndex, tempVisitData)),
                        )
                        tempVisitData = VisitFormData(timezone = TimezoneData.DEFAULT_TIMEZONE)
                        editingVisitIndex = null
                    }
                },
                enabled = isFormValid,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
            )

            FilterSection("到访记录 (${formData.visits.size})") {
                if (formData.visits.isEmpty()) {
                    Text(
                        text = "暂无到访记录",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        formData.visits.forEachIndexed { index, visit ->
                            VisitItem(
                                visit = visit,
                                onEdit = {
                                    tempVisitData = visit
                                    editingVisitIndex = index
                                },
                                onDelete = {
                                    val updatedVisits = formData.visits.toMutableList().apply {
                                        removeAt(index)
                                    }
                                    val stillEditing = editingVisitIndex?.let { editingIndexAfterDelete(it, index) }
                                    if (editingVisitIndex != null && stillEditing == null) {
                                        tempVisitData = VisitFormData(timezone = TimezoneData.DEFAULT_TIMEZONE)
                                    }
                                    editingVisitIndex = stillEditing
                                    onFormDataChange(formData.copy(visits = updatedVisits))
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    LocationsDatePickerSheet(
        show = showStartDatePicker,
        title = "选择开始日期",
        initialDate = tempVisitData.startDate.ifBlank { null },
        latestDate = tempVisitData.endDate?.takeIf { it.isNotBlank() },
        onDismiss = { showStartDatePicker = false },
        onConfirm = { picked ->
            tempVisitData = tempVisitData.copy(
                startDate = picked,
                endDate = if (tempVisitData.endDate.isNullOrEmpty()) picked else tempVisitData.endDate,
            )
            showStartDatePicker = false
        },
    )

    LocationsDatePickerSheet(
        show = showEndDatePicker,
        title = "选择结束日期",
        initialDate = (tempVisitData.endDate ?: tempVisitData.startDate).ifBlank { null },
        earliestDate = tempVisitData.startDate.takeIf { it.isNotBlank() },
        onDismiss = { showEndDatePicker = false },
        onConfirm = { picked ->
            tempVisitData = tempVisitData.copy(endDate = picked)
            showEndDatePicker = false
        },
    )

    val (startHour, startMinute) = parseHourMinute(tempVisitData.startTime)
    LocationsTimePickerSheet(
        show = showStartTimePicker,
        title = "选择开始时间（24 小时制）",
        initialHour = startHour,
        initialMinute = startMinute,
        onDismiss = { showStartTimePicker = false },
        onConfirm = { h, m ->
            tempVisitData = tempVisitData.copy(
                startTime = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}",
            )
            showStartTimePicker = false
        },
    )

    val (endHour, endMinute) = parseHourMinute(tempVisitData.endTime)
    LocationsTimePickerSheet(
        show = showEndTimePicker,
        title = "选择结束时间（24 小时制）",
        initialHour = endHour,
        initialMinute = endMinute,
        onDismiss = { showEndTimePicker = false },
        onConfirm = { h, m ->
            tempVisitData = tempVisitData.copy(
                endTime = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}",
            )
            showEndTimePicker = false
        },
    )
}

@Composable
private fun VisitDateTimeRow(
    label: String,
    date: String,
    time: String?,
    isAllDay: Boolean,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariantSummary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DateTimeSelectCard(
                icon = ChinaIcons.Calendar,
                text = if (date.isBlank()) "选择日期" else formatDateForDisplay(date),
                placeholder = date.isBlank(),
                onClick = onDateClick,
                modifier = Modifier.weight(1.3f),
            )
            if (!isAllDay) {
                DateTimeSelectCard(
                    icon = ChinaIcons.Timer,
                    text = time?.takeIf { it.isNotBlank() } ?: "选择时间",
                    placeholder = time.isNullOrBlank(),
                    onClick = onTimeClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DateTimeSelectCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    placeholder: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier.squircleBorder(
            width = 1.dp,
            color = colors.dividerLine.copy(alpha = 0.65f),
            cornerRadius = 14.dp,
        ),
        cornerRadius = 14.dp,
        colors = CardDefaults.defaultColors(
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceContainer,
        ),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSurfaceVariantActions,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MiuixTheme.textStyles.body2,
                color = if (placeholder) colors.onSurfaceVariantSummary else colors.onSurfaceContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AllDayRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        colors = CardDefaults.defaultColors(
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceContainer,
        ),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch)
                .heightIn(min = 58.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LocationsIconBadge(icon = ChinaIcons.Calendar)
            Text(
                text = "全天",
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = checked,
                onCheckedChange = null,
            )
        }
    }
}

private fun parseHourMinute(raw: String?): Pair<Int, Int> {
    if (raw.isNullOrBlank()) return 9 to 0
    val parts = raw.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    return hour to minute
}
