package com.desarrollodroide.adventurelog.feature.calendar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixDefaultKeyColor
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.koin.compose.koinInject
import org.koin.mp.KoinPlatformTools
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 为 `feature/calendar` 提供与 [SettingsRepository] 联动的统一 [ChinaMiuixTheme]。
 * 当运行在独立单测或无 Koin 环境时自动降级为默认系统主题，保证页面渲染稳定。
 */
@Composable
internal fun CalendarThemeHost(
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
 * 纯 Miuix 0.9.4 超椭圆日期牌（日程列表左侧展示月份与日期，当天使用主题主色高亮）。
 */
@Composable
internal fun CalendarDateTile(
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
 * 纯 Miuix 0.9.4 类型筛选胶囊（带完整复选框无障碍语义与勾选图标）。
 */
@Composable
internal fun CalendarFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val container = if (selected) colors.primaryContainer else colors.surfaceContainerHigh
    val content = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariantSummary

    Row(
        modifier = modifier
            .squircleClip(16.dp)
            .squircleBackground(color = container, cornerRadius = 16.dp)
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (selected) {
            Icon(
                imageVector = ChinaIcons.Check,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = content,
            maxLines = 1,
        )
    }
}

/**
 * HyperOS 风格空态/错误态超椭圆图标徽标。
 */
@Composable
internal fun CalendarIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    iconSize: Dp = 28.dp,
    cornerRadius: Dp = 18.dp,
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
