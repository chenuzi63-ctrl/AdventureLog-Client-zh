package com.desarrollodroide.adventurelog.feature.map.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地图地点标点（纯 Miuix 0.9.4 HyperOS 超椭圆标点风格）：
 * 已去过使用主题强调色填充，计划去使用浅底描边；选中态展开为高对比度名称胶囊。
 */
@Composable
internal fun ExpressivePin(
    name: String,
    emoji: String?,
    visited: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    if (selected) {
        val capsuleBg = colors.onSurface
        val capsuleFg = colors.surface
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier
                    .shadow(6.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(capsuleBg)
                    .height(44.dp)
                    .padding(start = 7.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    PinGlyph(emoji, colors.onPrimaryContainer, 16)
                }
                Text(
                    text = name,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Bold,
                    color = capsuleFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PinPoint(capsuleBg)
        }
        return
    }
    val fill = if (visited) colors.primary else colors.surfaceContainer
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .shadow(4.dp, RoundedCornerShape(14.dp))
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fill)
                .then(if (visited) Modifier else Modifier.border(2.dp, colors.primary, RoundedCornerShape(14.dp))),
            contentAlignment = Alignment.Center,
        ) {
            PinGlyph(emoji, if (visited) colors.onPrimary else colors.primary, 18)
        }
        PinPoint(if (visited) fill else colors.primary)
    }
}

@Composable
private fun PinGlyph(emoji: String?, tint: Color, sizeSp: Int) {
    if (!emoji.isNullOrBlank()) {
        Text(emoji, fontSize = sizeSp.sp)
    } else {
        Icon(
            imageVector = ChinaIcons.Location,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((sizeSp + 4).dp),
        )
    }
}

/** 标点底部指示小尖角。 */
@Composable
private fun PinPoint(color: Color) {
    Box(
        Modifier
            .offset(y = (-6).dp)
            .size(10.dp)
            .rotate(45f)
            .background(color)
    )
}

/**
 * 地图聚合气泡（纯 Miuix 0.9.4 风格）：外层白边保证在标准图与卫星图上均清晰可辨。
 */
@Composable
internal fun ExpressiveClusterBubble(count: Int, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    val size = when {
        count >= 100 -> 60.dp
        count >= 25 -> 52.dp
        else -> 46.dp
    }
    Box(
        modifier
            .shadow(4.dp, CircleShape)
            .size(size + 6.dp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.Bold,
                fontSize = if (count >= 100) 16.sp else 19.sp,
                color = colors.onPrimary,
            )
        }
    }
}
