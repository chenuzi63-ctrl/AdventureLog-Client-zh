package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.common.utils.formatDateForDisplay
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.core.model.MarkdownBlock
import com.desarrollodroide.adventurelog.core.model.MarkdownSpan
import com.desarrollodroide.adventurelog.core.model.parseMarkdown
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.platform.PlatformBackHandler
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import com.desarrollodroide.adventurelog.feature.ui.util.isWebLink
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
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
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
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
 * 为 `feature/collections` 页面提供与 [SettingsRepository] 联动的统一 [ChinaMiuixTheme]
 * （支持明暗主题与莫奈动态取色）。在未启动 Koin 的独立预览或测试环境中自动降级为默认系统主题。
 */
@Composable
internal fun CollectionsThemeHost(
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
 * 基于 Miuix 0.9.4 [TextField] 封装的行程模块输入框：
 * 使用本地同步 [TextFieldValue] 草稿与在途队列防回弹机制，确保快速连续输入、
 * 中间插入或中文输入法组合态下绝不出现光标回跳，同时支持外部预填/清空同步。
 */
@Composable
internal fun CollectionsTextField(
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
            isError && errorMessage.isNotBlank() -> localizeCollectionMessage(errorMessage)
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
internal fun CollectionsIconBadge(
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
 * HyperOS 风格可折叠表单分区卡片（基于 Miuix 0.9.4 [Card]）。
 */
@Composable
internal fun CollectionsSectionCard(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    inset: Dp = 16.dp,
    leadingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = inset, vertical = 6.dp),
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
            CollectionsIconBadge(icon = icon)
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
 * 表单页面统一顶部导航栏（基于 Miuix 0.9.4 [SmallTopAppBar]）。
 */
@Composable
internal fun CollectionsFormTopBar(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    SmallTopAppBar(
        title = title,
        modifier = modifier,
        color = Color.Transparent,
        defaultWindowInsetsPadding = false,
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = ChinaIcons.Close,
                    contentDescription = "关闭",
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        actions = actions,
    )
}

/**
 * 表单页面底部固定操作栏（取消 + 主操作按钮，纯 Miuix 0.9.4 [TextButton]）。
 */
@Composable
internal fun CollectionsFormActionBar(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onCancel: (() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .imePadding()
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.5f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onCancel != null) {
                TextButton(
                    text = "取消",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    minHeight = 46.dp,
                )
            }
            TextButton(
                text = text,
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.weight(if (onCancel != null) 1.4f else 1f),
                minHeight = 46.dp,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

/**
 * 纯 Miuix 0.9.4 未保存修改返回拦截（[PlatformBackHandler] + [TopLevelDialog]）。
 */
@Composable
internal fun rememberCollectionsDiscardGuard(
    hasChanges: Boolean,
    thing: String,
    isEditing: Boolean,
    onLeave: () -> Unit,
): () -> Unit {
    var ask by remember { mutableStateOf(false) }
    val attemptLeave: () -> Unit = {
        if (hasChanges) {
            ask = true
        } else {
            onLeave()
        }
    }

    PlatformBackHandler(enabled = hasChanges) {
        ask = true
    }

    TopLevelDialog(
        show = ask,
        title = if (isEditing) "放弃对${thing}的修改？" else "放弃新建${thing}？",
        summary = "当前表单中还有未保存的内容，退出后将会丢失。",
        onDismissRequest = { ask = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "继续编辑",
                onClick = { ask = false },
                modifier = Modifier.weight(1f),
                minHeight = 44.dp,
            )
            TextButton(
                text = "放弃",
                onClick = {
                    ask = false
                    onLeave()
                },
                modifier = Modifier.weight(1f),
                minHeight = 44.dp,
                colors = ButtonDefaults.textButtonColors(
                    color = MiuixTheme.colorScheme.error,
                    textColor = MiuixTheme.colorScheme.onError,
                ),
            )
        }
    }

    return attemptLeave
}

internal enum class CollectionsChipTone { NEUTRAL, ACCENT, WARNING }

/**
 * HyperOS 风格元信息标签芯片，支持中性、强调与警告配色以及可选关闭按钮。
 */
@Composable
internal fun CollectionsMetaChip(
    text: String,
    tone: CollectionsChipTone = CollectionsChipTone.NEUTRAL,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val (bg, fg) = when (tone) {
        CollectionsChipTone.NEUTRAL -> colors.surfaceContainerHigh to colors.onSurfaceContainer
        CollectionsChipTone.ACCENT -> colors.primaryContainer to colors.onPrimaryContainer
        CollectionsChipTone.WARNING -> colors.errorContainer to colors.onErrorContainer
    }
    Row(
        modifier = modifier
            .squircleClip(10.dp)
            .squircleBackground(color = bg, cornerRadius = 10.dp)
            .then(if (onRemove != null) Modifier.clickable(onClick = onRemove) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onRemove != null) {
            Icon(
                imageVector = ChinaIcons.Close,
                contentDescription = "清除$text",
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/**
 * HyperOS 风格胶囊筛选/单选芯片。
 */
@Composable
internal fun CollectionsFilterPill(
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
        label = "collectionsPillContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceContainer,
        label = "collectionsPillContent",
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
 * HyperOS 风格分段单选条（排序方向、图片上传方式等）。
 */
@Composable
internal fun <T> CollectionsSegmentedChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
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
                label = "collectionsSegBg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariantSummary,
                label = "collectionsSegFg",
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

/**
 * 行程模块纯 Miuix 搜索输入框。
 */
@Composable
internal fun CollectionsSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    CollectionsTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        label = placeholder,
        useLabelAsPlaceholder = true,
        leadingIcon = ChinaIcons.Search,
        trailingIcon = if (searchQuery.isNotEmpty()) {
            {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(
                        imageVector = ChinaIcons.Clear,
                        contentDescription = "清空搜索",
                        tint = colors.onSurfaceVariantActions,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        cornerRadius = 16.dp,
        insideMargin = DpSize(12.dp, 12.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier,
    )
}

/**
 * 行程列表顶部筛选/排序动作按钮（带角标计数）。
 */
@Composable
internal fun CollectionsSearchBarAction(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(modifier = modifier) {
        IconButton(
            onClick = onClick,
            backgroundColor = if (active) colors.primaryContainer else colors.surfaceContainer,
            cornerRadius = 16.dp,
            minWidth = 48.dp,
            minHeight = 48.dp,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) colors.onPrimaryContainer else colors.onSurface,
                modifier = Modifier.size(21.dp),
            )
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MiuixTheme.textStyles.footnote2,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimary,
                )
            }
        }
    }
}

/**
 * 行程模块居中加载卡片。
 */
@Composable
internal fun CollectionsLoadingBox(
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
 * 行程模块错误重试状态卡片。
 */
@Composable
internal fun CollectionsErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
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
                CollectionsIconBadge(
                    icon = ChinaIcons.Info,
                    size = 48.dp,
                    iconSize = 24.dp,
                    cornerRadius = 14.dp,
                    tint = MiuixTheme.colorScheme.error,
                    containerColor = MiuixTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                )
                Text(
                    text = localizeCollectionMessage(message),
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onCancel != null) {
                        TextButton(
                            text = "取消",
                            onClick = onCancel,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        modifier = if (onCancel != null) Modifier.weight(1f) else Modifier.fillMaxWidth(),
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
}

/**
 * 可下拉刷新的居中空状态容器（内部带垂直滚动，确保 `PullToRefresh` 手势始终可触发）。
 */
@Composable
internal fun CollectionsPullableStateBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        content()
    }
}

/**
 * 纯 Miuix 滚轮日期选择弹窗（基于 `TopLevelBottomSheet` + `NumberPicker`）。
 * 返回 `yyyy-MM-dd` 格式字符串。
 */
@OptIn(ExperimentalTime::class)
@Composable
internal fun CollectionsDatePickerSheet(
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
            day = parsedInitial.dayOfMonth.coerceIn(1, collectionDaysInMonth(year, month))
        }
    }

    val maxDay = collectionDaysInMonth(year, month)
    if (day > maxDay) {
        day = maxDay
    }

    val candidateDate = remember(year, month, day) {
        LocalDate(year, month, day.coerceIn(1, collectionDaysInMonth(year, month)))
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
internal fun CollectionsTimePickerSheet(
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
internal fun CollectionsDateTimePickerField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    earliest: String? = null,
    latest: String? = null,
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

    CollectionsDatePickerSheet(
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

    CollectionsTimePickerSheet(
        show = pickingTime,
        title = "选择时间（24 小时制）",
        initialHour = time.take(2).toIntOrNull() ?: 12,
        initialMinute = time.drop(3).take(2).toIntOrNull() ?: 0,
        onDismiss = { pickingTime = false },
        onConfirm = { h, m ->
            pickingTime = false
            onValueChange("${day}T${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}")
        },
    )
}

/**
 * 纯 Miuix 分离式日期 + 时间选择行（用于交通出发/到达时间）。
 */
@Composable
internal fun CollectionsDateTimeRowField(
    date: String,
    time: String,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    isAllDay: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Card(
            modifier = Modifier
                .weight(1f)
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
            onClick = onDateClick,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.Calendar,
                    contentDescription = "选择日期",
                    tint = colors.onSurfaceVariantActions,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = if (date.isBlank()) "年/月/日" else formatDateForDisplay(date),
                    style = MiuixTheme.textStyles.body1,
                    color = if (date.isBlank()) colors.onSurfaceVariantSummary else colors.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!isAllDay) {
            Card(
                modifier = Modifier
                    .width(118.dp)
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
                onClick = onTimeClick,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Timer,
                        contentDescription = "选择时间",
                        tint = colors.onSurfaceVariantActions,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = time.ifBlank { "时间" },
                        style = MiuixTheme.textStyles.body1,
                        color = if (time.isBlank()) colors.onSurfaceVariantSummary else colors.onSurfaceContainer,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 纯 Miuix 多行描述输入区块。
 */
@Composable
internal fun CollectionsDescriptionSection(
    description: String,
    onDescriptionChange: (String) -> Unit,
    label: String = "描述",
    modifier: Modifier = Modifier,
) {
    CollectionsTextField(
        value = description,
        onValueChange = onDescriptionChange,
        label = label,
        leadingIcon = ChinaIcons.Notes,
        singleLine = false,
        minLines = 3,
        maxLines = 6,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * 纯 Miuix 封面占位图（无照片时显示渐变背景与图标/表情）。
 */
@Composable
internal fun CollectionsLocationPlaceholder(
    icon: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    colors.primaryContainer.copy(alpha = 0.75f),
                    colors.secondaryContainer.copy(alpha = 0.9f),
                ),
            ),
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (!icon.isNullOrBlank()) {
            Text(text = icon, fontSize = 28.sp)
        } else {
            Icon(
                imageVector = ChinaIcons.Location,
                contentDescription = null,
                tint = colors.onPrimaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/**
 * 纯 Miuix 0.9.4 Markdown 文本渲染组件（零 Material 3 依赖）。
 */
@Composable
internal fun CollectionsMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MiuixTheme.textStyles.body1,
    color: Color = MiuixTheme.colorScheme.onSurface,
) {
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    val colors = MiuixTheme.colorScheme

    Column(modifier = modifier.fillMaxWidth()) {
        blocks.forEachIndexed { index, block ->
            if (index > 0) Spacer(Modifier.height(if (block is MarkdownBlock.Rule) 12.dp else 8.dp))
            when (block) {
                is MarkdownBlock.Rule -> {
                    HorizontalDivider(
                        color = colors.dividerLine,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                is MarkdownBlock.Paragraph -> Text(
                    text = block.spans.toMiuixAnnotated(),
                    style = markdownHeadingStyle(block.level, style),
                    color = color,
                )
                is MarkdownBlock.ListItem -> Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (block.ordered) "${block.index}." else "•",
                        style = style,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = block.spans.toMiuixAnnotated(),
                        style = style,
                        color = color,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun markdownHeadingStyle(level: Int, base: TextStyle): TextStyle = when (level) {
    0 -> base
    1 -> base.copy(fontSize = base.fontSize * 1.35f, fontWeight = FontWeight.Bold)
    2 -> base.copy(fontSize = base.fontSize * 1.2f, fontWeight = FontWeight.Bold)
    3 -> base.copy(fontSize = base.fontSize * 1.1f, fontWeight = FontWeight.Bold)
    else -> base.copy(fontWeight = FontWeight.Bold)
}

@Composable
private fun List<MarkdownSpan>.toMiuixAnnotated(): AnnotatedString {
    val colors = MiuixTheme.colorScheme
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = colors.primary,
            textDecoration = TextDecoration.Underline,
        ),
    )
    val codeBackground = colors.surfaceContainerHigh

    return buildAnnotatedString {
        forEach { span ->
            val style = SpanStyle(
                fontWeight = if (span.bold) FontWeight.Bold else null,
                fontStyle = if (span.italic) FontStyle.Italic else null,
                fontFamily = if (span.code) FontFamily.Monospace else null,
                background = if (span.code) codeBackground else Color.Unspecified,
                fontSize = if (span.code) 14.sp else TextUnit.Unspecified,
            )
            val url = span.link?.trim()?.takeIf(::isWebLink)
            if (url != null) {
                withLink(LinkAnnotation.Url(url = url, styles = linkStyles)) {
                    withStyle(style) { append(span.text) }
                }
            } else {
                withStyle(style) { append(span.text) }
            }
        }
    }
}

/**
 * 纯 Miuix 0.9.4 五星评分条（支持再次点击同一星级取消评分）。
 */
@Composable
internal fun CollectionsRatingBar(
    rating: Int,
    onRatingChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val current = rating.coerceIn(0, 5)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (current > 0) "评分（$current / 5）" else "评分（可选）",
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariantSummary,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            (1..5).forEach { star ->
                val filled = star <= current
                IconButton(
                    onClick = { onRatingChanged(if (current == star) 0 else star) },
                    backgroundColor = if (filled) colors.primaryContainer else colors.surfaceContainerHigh,
                    cornerRadius = 12.dp,
                    minWidth = 42.dp,
                    minHeight = 42.dp,
                    modifier = Modifier.semantics { contentDescription = "评分 $star 星" },
                ) {
                    Icon(
                        imageVector = if (filled) ChinaIcons.FavoritesFill else ChinaIcons.Favorites,
                        contentDescription = null,
                        tint = if (filled) colors.primary else colors.onSurfaceVariantActions,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

internal fun collectionDaysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
    else -> 30
}
