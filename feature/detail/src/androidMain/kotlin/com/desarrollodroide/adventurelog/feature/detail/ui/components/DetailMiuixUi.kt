package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.core.model.MarkdownBlock
import com.desarrollodroide.adventurelog.core.model.MarkdownSpan
import com.desarrollodroide.adventurelog.core.model.parseMarkdown
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixDefaultKeyColor
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import com.desarrollodroide.adventurelog.feature.ui.util.isWebLink
import org.koin.compose.koinInject
import org.koin.mp.KoinPlatformTools
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 为 `feature/detail` 提供与 [SettingsRepository] 联动的统一 [ChinaMiuixTheme]（支持明暗主题与莫奈动态取色）。
 * 当运行在独立预览或无 Koin 测试环境中时自动降级为默认系统主题，保证页面渲染稳定。
 */
@Composable
internal fun DetailThemeHost(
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
        keyColor = if (useDynamicColors) null else ChinaMiuixDefaultKeyColor,
        content = content,
    )
}

/**
 * 将默认英文分类名 `General` 映射为中文「通用」，其他分类名称保持原样。
 */
internal fun localizedDetailCategoryName(displayName: String): String =
    if (displayName.trim().equals("General", ignoreCase = true)) "通用" else displayName

/**
 * 纯 Miuix 0.9.4 超椭圆日期牌（用于到访记录列表左侧展示月份与日期，最近一次到访以主题主色高亮）。
 */
@Composable
internal fun DetailDateTile(
    month: String,
    day: Int,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val container = if (highlighted) colors.primary else colors.primary.copy(alpha = 0.12f)
    val ink = if (highlighted) colors.onPrimary else colors.primary
    Column(
        modifier = modifier
            .size(width = 48.dp, height = 52.dp)
            .squircleBackground(color = container, cornerRadius = 14.dp)
            .clearAndSetSemantics { contentDescription = "${month}${day}日" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = month,
            color = ink,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Text(
            text = day.toString(),
            color = ink,
            fontSize = 22.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/**
 * 纯 Miuix 0.9.4 Markdown 渲染组件：基于 `core:model` 的 [parseMarkdown]，
 * 全部配色与分割线均取自 [MiuixTheme.colorScheme]，无任何 Material 3 依赖。
 */
@Composable
internal fun DetailMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MiuixTheme.textStyles.body1,
    color: Color = MiuixTheme.colorScheme.onSurfaceContainer,
) {
    val blocks = parseMarkdown(markdown)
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
                    style = detailHeadingStyle(block.level, style),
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

private fun detailHeadingStyle(level: Int, base: TextStyle): TextStyle = when (level) {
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
