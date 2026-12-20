package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsDatePickerSheet
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsDateTimeRowField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsSectionCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsTimePickerSheet
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportDates
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportationFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.ExperimentalTime

@Composable
fun DateTransportationSection(
    formData: TransportationFormData,
    onFormDataChange: (TransportationFormData) -> Unit,
    collectionStart: String? = null,
    collectionEnd: String? = null,
) {
    val collectionRange = if (collectionStart != null && collectionEnd != null) {
        collectionStart.take(10) to collectionEnd.take(10)
    } else {
        null
    }
    val allowedRange = collectionRange?.takeIf { formData.constrainToCollectionDates }
    var expanded by remember { mutableStateOf(false) }
    var showDepartureDatePicker by remember { mutableStateOf(false) }
    var showDepartureTimePicker by remember { mutableStateOf(false) }
    var showArrivalDatePicker by remember { mutableStateOf(false) }
    var showArrivalTimePicker by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    CollectionsSectionCard(
        title = "日期信息",
        icon = ChinaIcons.Calendar,
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "设置",
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
            )

            TransportSwitchRow(
                title = "全天",
                checked = formData.isAllDay,
                onCheckedChange = { allDay ->
                    onFormDataChange(
                        formData.copy(
                            isAllDay = allDay,
                            departureDate = TransportDates.switchAllDay(
                                formData.departureDate,
                                formData.departureTimezone,
                                allDay,
                            ),
                            arrivalDate = TransportDates.switchAllDay(
                                formData.arrivalDate,
                                formData.arrivalTimezone,
                                allDay,
                            ),
                        ),
                    )
                },
            )

            if (collectionRange != null) {
                TransportSwitchRow(
                    title = "限制在行程日期范围内",
                    checked = formData.constrainToCollectionDates,
                    onCheckedChange = { onFormDataChange(formData.copy(constrainToCollectionDates = it)) },
                )
            }

            Text(
                text = "选择日期",
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
            )

            val departure = TransportDates.toLocal(formData.departureDate, formData.departureTimezone, formData.isAllDay)
            val arrival = TransportDates.toLocal(formData.arrivalDate, formData.arrivalTimezone, formData.isAllDay)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "出发",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
                CollectionsDateTimeRowField(
                    date = departure.date,
                    time = departure.time.orEmpty(),
                    onDateClick = { showDepartureDatePicker = true },
                    onTimeClick = { showDepartureTimePicker = true },
                    isAllDay = formData.isAllDay,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "到达",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
                CollectionsDateTimeRowField(
                    date = arrival.date,
                    time = arrival.time.orEmpty(),
                    onDateClick = { showArrivalDatePicker = true },
                    onTimeClick = { showArrivalTimePicker = true },
                    isAllDay = formData.isAllDay,
                )
            }
        }
    }

    val departureLocal = TransportDates.toLocal(formData.departureDate, formData.departureTimezone, formData.isAllDay)
    val arrivalLocal = TransportDates.toLocal(formData.arrivalDate, formData.arrivalTimezone, formData.isAllDay)

    CollectionsDatePickerSheet(
        show = showDepartureDatePicker,
        title = "选择出发日期",
        initialDate = departureLocal.date.ifBlank { null },
        earliestDate = allowedRange?.first,
        latestDate = allowedRange?.second,
        onDismiss = { showDepartureDatePicker = false },
        onConfirm = { day ->
            showDepartureDatePicker = false
            val time = departureLocal.time
            val departure = TransportDates.toStored(day, time, formData.departureTimezone, formData.isAllDay)
            onFormDataChange(
                formData.copy(
                    departureDate = departure,
                    arrivalDate = formData.arrivalDate
                        .takeUnless { it.isBlank() || TransportDates.arrivesBeforeDeparting(departure, it) }
                        ?: departure,
                ),
            )
        },
    )

    CollectionsDatePickerSheet(
        show = showArrivalDatePicker,
        title = "选择到达日期",
        initialDate = arrivalLocal.date.ifBlank { null },
        earliestDate = listOfNotNull(
            allowedRange?.first,
            departureLocal.date.ifBlank { null },
        ).maxOrNull(),
        latestDate = allowedRange?.second,
        onDismiss = { showArrivalDatePicker = false },
        onConfirm = { day ->
            showArrivalDatePicker = false
            val time = arrivalLocal.time
            onFormDataChange(
                formData.copy(
                    arrivalDate = TransportDates.toStored(day, time, formData.arrivalTimezone, formData.isAllDay),
                ),
            )
        },
    )

    val departureTimed = TransportDates.toLocal(formData.departureDate, formData.departureTimezone, allDay = false)
    val depParts = departureTimed.time?.split(":")?.mapNotNull { it.toIntOrNull() }
    CollectionsTimePickerSheet(
        show = showDepartureTimePicker,
        title = "选择出发时间（24 小时制）",
        initialHour = depParts?.getOrNull(0) ?: 0,
        initialMinute = depParts?.getOrNull(1) ?: 0,
        onDismiss = { showDepartureTimePicker = false },
        onConfirm = { hour, minute ->
            showDepartureTimePicker = false
            val time = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
            val day = departureTimed.date.ifBlank { todayIn(formData.departureTimezone) }
            onFormDataChange(
                formData.copy(
                    departureDate = TransportDates.toStored(day, time, formData.departureTimezone, allDay = false),
                ),
            )
        },
    )

    val arrivalTimed = TransportDates.toLocal(formData.arrivalDate, formData.arrivalTimezone, allDay = false)
    val arrParts = arrivalTimed.time?.split(":")?.mapNotNull { it.toIntOrNull() }
    CollectionsTimePickerSheet(
        show = showArrivalTimePicker,
        title = "选择到达时间（24 小时制）",
        initialHour = arrParts?.getOrNull(0) ?: 0,
        initialMinute = arrParts?.getOrNull(1) ?: 0,
        onDismiss = { showArrivalTimePicker = false },
        onConfirm = { hour, minute ->
            showArrivalTimePicker = false
            val time = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
            val day = arrivalTimed.date.ifBlank {
                departureTimed.date.ifBlank { todayIn(formData.arrivalTimezone) }
            }
            onFormDataChange(
                formData.copy(
                    arrivalDate = TransportDates.toStored(day, time, formData.arrivalTimezone, allDay = false),
                ),
            )
        },
    )
}

@OptIn(ExperimentalTime::class)
private fun todayIn(zone: String): String =
    kotlin.time.Clock.System.now()
        .toLocalDateTime(runCatching { TimeZone.of(zone) }.getOrDefault(TimeZone.UTC))
        .date
        .toString()

@Composable
private fun TransportSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}
