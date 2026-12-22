package com.adventurelog.china.ui.components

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.common.utils.formatDateForDisplay
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** 纯 Miuix 滚轮日期选择弹窗，返回 `yyyy-MM-dd` 格式字符串。 */
@OptIn(ExperimentalTime::class)
@Composable
fun ChinaDatePickerSheet(
    show: Boolean,
    title: String,
    initialDate: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    earliestDate: String? = null,
    latestDate: String? = null,
) {
    val today = remember {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
    val parsedInitial = remember(initialDate, show) {
        initialDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
    }
    val minDate = remember(earliestDate) {
        earliestDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }
    val maxDate = remember(latestDate) {
        latestDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    }

    var year by remember { mutableIntStateOf(parsedInitial.year) }
    var month by remember { mutableIntStateOf(parsedInitial.monthNumber) }
    var day by remember { mutableIntStateOf(parsedInitial.dayOfMonth) }

    LaunchedEffect(show, parsedInitial) {
        if (show) {
            year = parsedInitial.year.coerceIn(1970, 2099)
            month = parsedInitial.monthNumber.coerceIn(1, 12)
            day = parsedInitial.dayOfMonth.coerceIn(1, chinaDaysInMonth(year, month))
        }
    }

    val maxDay = chinaDaysInMonth(year, month)
    if (day > maxDay) {
        day = maxDay
    }

    val candidateDate = remember(year, month, day) {
        LocalDate(year, month, day.coerceIn(1, chinaDaysInMonth(year, month)))
    }
    val outOfRangeMessage = when {
        minDate != null && candidateDate < minDate -> "日期不能早于 ${formatDateForDisplay(minDate.toString())}"
        maxDate != null && candidateDate > maxDate -> "日期不能晚于 ${formatDateForDisplay(maxDate.toString())}"
        else -> null
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumberPicker(
                        value = year,
                        onValueChange = { year = it },
                        range = 1970..2099,
                        label = { "${it}年" },
                        visibleItemCount = 5,
                        modifier = Modifier.weight(1.25f),
                    )
                    NumberPicker(
                        value = month,
                        onValueChange = { month = it },
                        range = 1..12,
                        label = { "${it.toString().padStart(2, '0')}月" },
                        visibleItemCount = 5,
                        wrapAround = true,
                        modifier = Modifier.weight(1f),
                    )
                    NumberPicker(
                        value = day.coerceIn(1, maxDay),
                        onValueChange = { day = it },
                        range = 1..maxDay,
                        label = { "${it.toString().padStart(2, '0')}日" },
                        visibleItemCount = 5,
                        wrapAround = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (outOfRangeMessage != null) {
                Text(
                    text = outOfRangeMessage,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                    text = "确定",
                    onClick = { onConfirm(candidateDate.toString()) },
                    enabled = outOfRangeMessage == null,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

/** 纯 Miuix 24 小时制滚轮时间选择弹窗。 */
@Composable
fun ChinaTimePickerSheet(
    show: Boolean,
    title: String = "选择时间（24 小时制）",
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    var hour by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var minute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    LaunchedEffect(show, initialHour, initialMinute) {
        if (show) {
            hour = initialHour.coerceIn(0, 23)
            minute = initialMinute.coerceIn(0, 59)
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumberPicker(
                        value = hour,
                        onValueChange = { hour = it },
                        range = 0..23,
                        label = { "${it.toString().padStart(2, '0')} 时" },
                        visibleItemCount = 5,
                        wrapAround = true,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = ":",
                        style = MiuixTheme.textStyles.title2,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    NumberPicker(
                        value = minute,
                        onValueChange = { minute = it },
                        range = 0..59,
                        label = { "${it.toString().padStart(2, '0')} 分" },
                        visibleItemCount = 5,
                        wrapAround = true,
                        modifier = Modifier.weight(1f),
                    )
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
                    text = "确定",
                    onClick = { onConfirm(hour, minute) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

/** 纯 Miuix 日期/时间选择字段，兼容 `yyyy-MM-dd` 及 `yyyy-MM-ddTHH:mm`。 */
@Composable
fun ChinaDateTimePickerField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    earliest: String? = null,
    latest: String? = null,
    withTime: Boolean = false,
    timePickerTitle: String = "选择时间（24 小时制）",
) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    val day = value.take(10)
    val time = value.substringAfter('T', "").take(5)
    val colors = MiuixTheme.colorScheme

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariantSummary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .squircleBorder(
                    width = 1.dp,
                    color = colors.dividerLine.copy(alpha = 0.7f),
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
                    .heightIn(min = 52.dp)
                    .clickable(role = Role.Button, onClickLabel = "选择$label") { pickingDate = true }
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = ChinaIcons.Calendar,
                    contentDescription = null,
                    tint = colors.onSurfaceVariantActions,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (day.isBlank()) "点击选择日期" else formatDateForDisplay(day),
                    style = MiuixTheme.textStyles.body1,
                    color = if (day.isBlank()) colors.onSurfaceVariantSummary else colors.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (withTime && day.isNotBlank()) {
                    TextButton(
                        text = time.ifBlank { "添加时间" },
                        onClick = { pickingTime = true },
                        minHeight = 34.dp,
                        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.textButtonColors(
                            color = colors.primaryContainer,
                            textColor = colors.onPrimaryContainer,
                        ),
                    )
                }
                if (day.isNotBlank()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(
                            imageVector = ChinaIcons.Close,
                            contentDescription = "清除$label",
                            tint = colors.onSurfaceVariantActions,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    ChinaDatePickerSheet(
        show = pickingDate,
        title = label,
        initialDate = day.ifBlank { null },
        earliestDate = earliest,
        latestDate = latest,
        onDismiss = { pickingDate = false },
        onConfirm = { picked ->
            pickingDate = false
            onValueChange(if (withTime && time.isNotBlank()) "${picked}T$time" else picked)
        },
    )

    ChinaTimePickerSheet(
        show = pickingTime,
        title = timePickerTitle,
        initialHour = time.take(2).toIntOrNull() ?: 12,
        initialMinute = time.drop(3).take(2).toIntOrNull() ?: 0,
        onDismiss = { pickingTime = false },
        onConfirm = { h, m ->
            pickingTime = false
            onValueChange("${day}T${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}")
        },
    )
}

private fun chinaDaysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
    else -> 30
}
