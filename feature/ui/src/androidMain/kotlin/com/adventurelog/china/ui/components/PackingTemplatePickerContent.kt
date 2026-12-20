// F5 行前清单模板选择面板内容（适配放入 OverlayBottomSheet）
// 无状态纯展示组件：不依赖 ViewModel / Repository / Navigation / 网络 / 协程。
// 依赖：Miuix 0.9.4（top.yukonga.miuix.kmp.*）+ com.adventurelog.china.contract 数据类。

package com.adventurelog.china.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.contract.PackingTemplateUiModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Check
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 模板卡片圆角（轻量卡片，比页面主卡 20dp 收一档）。 */
private val TemplateCardCornerRadius = 16.dp

/** 面板左右内边距。 */
private val PickerHorizontalPadding = 18.dp

/** 列表区最大高度：超出后列表内部滚动，底部操作区始终固定在面板底部。 */
private val PickerListMaxHeight = 420.dp

/** 最小触控热区（按钮用 48dp，高于 44dp 下限）。 */
private val MinTouchTarget = 48.dp

/** 勾选指示器尺寸。 */
private val SelectionIndicatorSize = 22.dp

/** 预览最多展示的代表性物品数量。 */
private const val PreviewItemLimit = 5

/** 等宽数字。 */
private const val TabularFigures = "tnum"

/**
 * F5 行前清单模板选择面板内容。
 *
 * 需由宿主放入 `TopLevelBottomSheet` 的 `content` 中展示；面板标题由宿主的 `title` 提供，
 * 本组件只负责「模板列表 + 底部固定操作区」。
 *
 * @param templates 可选模板列表。
 * @param selectedIds 已选模板 id 集合（状态由宿主持有，本组件不保存任何选择状态）。
 * @param onToggleTemplate 点击某个模板卡片时回调其 id（选中 / 取消选中由宿主处理）。
 * @param onConfirmAppend 点击「追加到当前行程」主按钮回调。
 * @param modifier 外部传入的修饰符。
 */
@Composable
fun PackingTemplatePickerContent(
    templates: List<PackingTemplateUiModel>,
    selectedIds: Set<String>,
    onToggleTemplate: (String) -> Unit,
    onConfirmAppend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val selectedTemplates = templates.filter { it.id in selectedIds }
    val selectedCount = selectedTemplates.size
    val selectedItemsCount = selectedTemplates.sumOf { it.items.size }

    Column(modifier = modifier.fillMaxWidth()) {
        // ── 模板列表区（超出最大高度后内部滚动） ──
        if (templates.isEmpty()) {
            Text(
                text = "暂无可用模板",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PickerHorizontalPadding, vertical = 28.dp),
                style = MiuixTheme.textStyles.footnote1,
                color = colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = PickerListMaxHeight),
                contentPadding = PaddingValues(
                    horizontal = PickerHorizontalPadding,
                    vertical = 4.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = templates, key = { it.id }) { template ->
                    PackingTemplateRow(
                        template = template,
                        selected = template.id in selectedIds,
                        onToggle = { onToggleTemplate(template.id) },
                    )
                }
            }
        }

        // ── 底部固定操作区 ──
        HorizontalDivider(color = colorScheme.dividerLine)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = PickerHorizontalPadding,
                    vertical = 12.dp,
                ),
        ) {
            Text(
                text = "已选 $selectedCount 个模板（共 $selectedItemsCount 项，追加不覆盖已有清单）",
                style = MiuixTheme.textStyles.footnote1.tabular(),
                color = colorScheme.onSurfaceContainerVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                text = "追加到当前行程",
                onClick = onConfirmAppend,
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedCount > 0,
                minHeight = MinTouchTarget,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

/** 单个模板卡片：名称 + 分类 + 条目数徽章 + 代表性物品预览 + 右侧勾选态。 */
@Composable
private fun PackingTemplateRow(
    template: PackingTemplateUiModel,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.surfaceContainer.luminance() < 0.5f
    val accent = colorScheme.primary
    val preview = previewText(template.items)

    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = TemplateCardCornerRadius,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = template.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (template.category.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        CategoryChip(text = template.category)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    ItemCountBadge(
                        count = template.items.size,
                        accent = accent,
                        isDark = isDark,
                    )
                }
                if (preview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = preview,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colorScheme.onSurfaceContainerVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            SelectionIndicator(selected = selected, accent = accent)
        }
    }
}

/** 模板分类小标签。 */
@Composable
private fun CategoryChip(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .squircleBackground(
                color = MiuixTheme.colorScheme.secondaryContainer,
                cornerRadius = 8.dp,
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
        style = MiuixTheme.textStyles.footnote2,
        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        maxLines = 1,
    )
}

/** 条目数量徽章：`12 项`，强调色低透明度底 + 同色文字。 */
@Composable
private fun ItemCountBadge(count: Int, accent: Color, isDark: Boolean) {
    Text(
        text = "$count 项",
        modifier = Modifier
            .squircleBackground(
                color = accent.copy(alpha = if (isDark) 0.24f else 0.12f),
                cornerRadius = 8.dp,
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
        style = MiuixTheme.textStyles.footnote2.tabular(),
        fontWeight = FontWeight.Medium,
        color = accent,
        maxLines = 1,
    )
}

/** 右侧勾选态：选中为强调色实心 + 对勾，未选为细描边空心。 */
@Composable
private fun SelectionIndicator(selected: Boolean, accent: Color) {
    val colorScheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier.size(SelectionIndicatorSize),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(SelectionIndicatorSize)
                    .squircleBackground(
                        color = accent,
                        cornerRadius = SelectionIndicatorSize / 2,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIcons.Basic.Check,
                    contentDescription = "已选中",
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(SelectionIndicatorSize)
                    .squircleBorder(
                        width = 1.5.dp,
                        color = colorScheme.outline,
                        cornerRadius = SelectionIndicatorSize / 2,
                    ),
            )
        }
    }
}

/** 取前 4–5 个代表性物品拼成 `身份证 · 驾照 · 现金…`；被截断时补省略号。 */
private fun previewText(items: List<String>): String {
    val valid = items.filter { it.isNotBlank() }
    if (valid.isEmpty()) return ""
    val joined = valid.take(PreviewItemLimit).joinToString(separator = " · ")
    return if (valid.size > PreviewItemLimit) "$joined…" else joined
}

/** 启用等宽数字。 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularFigures)
