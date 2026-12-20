package com.desarrollodroide.adventurelog.feature.locations.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.common.utils.formatDateForDisplay
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.feature.locations.localizeLocationMessage
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * 为 `feature/locations` 页面提供与 [SettingsRepository] 联动的统一 [ChinaMiuixTheme]（支持明暗主题与莫奈动态取色）。
 */
@Composable
internal fun LocationsThemeHost(
    content: @Composable () -> Unit,
) {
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
 * 基于 Miuix 0.9.4 [TextField] 封装的地点模块输入框：
 * 使用本地同步 [TextFieldValue] 草稿与在途队列防回弹机制，确保快速连续输入、
 * 中间插入或中文输入法组合态下绝不出现光标回跳，同时支持外部预填/清空同步。
 */
@Composable
internal fun LocationsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String = "",
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    useLabelAsPlaceholder: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorMessage: String = "",
    helperText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    inputFilter: ((String) -> String)? = null,
    cornerRadius: Dp = TextFieldDefaults.CornerRadius,
    insideMargin: DpSize = TextFieldDefaults.InsideMargin,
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

    val fieldColors = if (isError) {
        TextFieldDefaults.textFieldColors(
            backgroundColor = MiuixTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
            labelColor = MiuixTheme.colorScheme.error,
            borderColor = MiuixTheme.colorScheme.error,
        )
    } else {
        TextFieldDefaults.textFieldColors()
    }

    Column(modifier = modifier) {
        TextField(
            value = fieldValue,
            onValueChange = { incoming ->
                val filtered = inputFilter?.invoke(incoming.text) ?: incoming.text
                val nextValue = if (filtered == incoming.text) {
                    incoming
                } else {
                    TextFieldValue(
                        text = filtered,
                        selection = TextRange(incoming.selection.end.coerceAtMost(filtered.length)),
                    )
                }
                val textChanged = nextValue.text != fieldValue.text
                fieldValue = nextValue
                if (textChanged) {
                    if (pendingSent.size >= 32) pendingSent.removeFirst()
                    pendingSent.addLast(nextValue.text)
                    onValueChange(nextValue.text)
                }
            },
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            enabled = enabled,
            colors = fieldColors,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            leadingIcon = leadingIcon?.let { icon ->
                {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isError) {
                            MiuixTheme.colorScheme.error
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantActions
                        },
                        modifier = Modifier
                            .padding(start = 14.dp, end = 6.dp)
                            .size(20.dp),
                    )
                }
            },
            trailingIcon = trailingIcon,
            modifier = Modifier.fillMaxWidth(),
        )

        val message = when {
            isError && errorMessage.isNotBlank() -> localizeLocationMessage(errorMessage)
            !isError && !helperText.isNullOrBlank() -> helperText
            else -> null
        }
        if (message != null) {
            Text(
                text = message,
                style = MiuixTheme.textStyles.footnote1,
                color = if (isError) {
                    MiuixTheme.colorScheme.error
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
                modifier = Modifier.padding(start = 6.dp, top = 5.dp),
            )
        }
    }
}

/**
 * HyperOS 风格超椭圆前置图标徽标。
 */
@Composable
internal fun LocationsIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 10.dp,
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
 * HyperOS 风格超椭圆 Emoji 徽标（替代旧 MaterialShapes.Cookie）。
 */
@Composable
internal fun LocationsEmojiBadge(
    emoji: String,
    size: Dp = 44.dp,
    containerColor: Color = MiuixTheme.colorScheme.secondaryContainer,
    modifier: Modifier = Modifier,
) {
    val corner = (size.value * 0.3f).dp
    val fontSp = (size.value * 0.46f).sp
    Box(
        modifier = modifier
            .size(size)
            .squircleBackground(color = containerColor, cornerRadius = corner),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = emoji.ifBlank { "📁" },
            fontSize = fontSp,
        )
    }
}

/**
 * 地点新建/编辑表单使用的 HyperOS 可折叠分区卡片。
 */
@Composable
internal fun LocationsSectionCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpandedChange(!expanded) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leadingContent?.invoke()
            LocationsIconBadge(icon = icon)
            Text(
                text = title,
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurfaceContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) ChinaIcons.ExpandLess else ChinaIcons.ExpandMore,
                contentDescription = if (expanded) "收起$title" else "展开$title",
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                modifier = Modifier.size(20.dp),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            ) {
                HorizontalDivider(
                    color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.45f),
                    modifier = Modifier.padding(bottom = 14.dp),
                )
                content()
            }
        }
    }
}

/**
 * HyperOS 风格胶囊筛选/分类芯片。
 */
@Composable
internal fun LocationsFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    role: Role = Role.Button,
) {
    val colors = MiuixTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainer,
        label = "pillContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceContainer,
        label = "pillContent",
    )
    val border = if (selected) null else BorderStroke(1.dp, colors.dividerLine.copy(alpha = 0.6f))

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier
            .heightIn(min = 36.dp)
            .semantics { this.role = role },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MiuixTheme.textStyles.body2,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

/**
 * HyperOS 风格分段单选条（用于排序方向、图片上传方式等）。
 */
@Composable
internal fun <T> LocationsSegmentedChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable (T, Color) -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .squircleBackground(color = colors.surfaceContainerHigh, cornerRadius = 14.dp)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.primary else Color.Transparent,
                label = "segBg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariantSummary,
                label = "segFg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .squircleClip(11.dp)
                    .squircleBackground(color = bg, cornerRadius = 11.dp)
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(value) },
                        role = Role.RadioButton,
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    icon?.invoke(value, fg)
                    Text(
                        text = label,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * 地点模块居中加载指示卡片。
 */
@Composable
internal fun LocationsLoadingBox(
    message: String = "正在加载…",
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            cornerRadius = 18.dp,
            insideMargin = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(size = 28.dp)
                Text(
                    text = message,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/**
 * 地点模块错误重试状态视图。
 */
@Composable
internal fun LocationsErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LocationsIconBadge(
                    icon = ChinaIcons.Info,
                    size = 48.dp,
                    iconSize = 24.dp,
                    cornerRadius = 14.dp,
                    tint = MiuixTheme.colorScheme.error,
                    containerColor = MiuixTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                )
                Text(
                    text = localizeLocationMessage(message),
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Refresh,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "重试",
                        style = MiuixTheme.textStyles.button,
                        color = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

/**
 * 未保存修改返回拦截弹窗（顶层 Miuix `TopLevelDialog`）。
 */
@Composable
internal fun LocationsDiscardDialog(
    show: Boolean,
    isEditing: Boolean,
    onDiscard: () -> Unit,
    onKeepEditing: () -> Unit,
) {
    TopLevelDialog(
        show = show,
        title = if (isEditing) "放弃对地点的修改？" else "放弃新建地点？",
        summary = "当前表单中还有未保存的内容，退出后将会丢失。",
        onDismissRequest = onKeepEditing,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "继续编辑",
                onClick = onKeepEditing,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "放弃",
                onClick = onDiscard,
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
 * 纯 Miuix 滚轮日期选择弹窗（基于 `TopLevelBottomSheet` + `NumberPicker`）。
 * 返回 `yyyy-MM-dd` 格式字符串。
 */
@OptIn(ExperimentalTime::class)
@Composable
internal fun LocationsDatePickerSheet(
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
            day = parsedInitial.dayOfMonth.coerceIn(1, daysInMonth(year, month))
        }
    }

    val maxDay = daysInMonth(year, month)
    if (day > maxDay) {
        day = maxDay
    }

    val candidateDate = remember(year, month, day) {
        LocalDate(year, month, day.coerceIn(1, daysInMonth(year, month)))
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

/**
 * 纯 Miuix 24 小时制滚轮时间选择弹窗（基于 `TopLevelBottomSheet` + `NumberPicker`）。
 */
@Composable
internal fun LocationsTimePickerSheet(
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

/**
 * 纯 Miuix 风格的日期/时间选择字段，兼容 `yyyy-MM-dd` 及 `yyyy-MM-ddTHH:mm` 格式。
 */
@Composable
internal fun LocationsDateTimePickerField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    earliest: String? = null,
    withTime: Boolean = false,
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

    LocationsDatePickerSheet(
        show = pickingDate,
        title = label,
        initialDate = day.ifBlank { null },
        earliestDate = earliest,
        onDismiss = { pickingDate = false },
        onConfirm = { picked ->
            pickingDate = false
            onValueChange(if (withTime && time.isNotBlank()) "${picked}T$time" else picked)
        },
    )

    LocationsTimePickerSheet(
        show = pickingTime,
        title = "选择预约时间（24 小时制）",
        initialHour = time.take(2).toIntOrNull() ?: 12,
        initialMinute = time.drop(3).take(2).toIntOrNull() ?: 0,
        onDismiss = { pickingTime = false },
        onConfirm = { h, m ->
            pickingTime = false
            onValueChange("${day}T${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}")
        },
    )
}

internal fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
    else -> 30
}
