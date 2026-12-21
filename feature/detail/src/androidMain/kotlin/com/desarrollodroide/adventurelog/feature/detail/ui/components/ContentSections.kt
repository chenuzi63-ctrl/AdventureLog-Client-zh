package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.TrackLine
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * 地点简介正文（纯 Miuix 0.9.4 卡片 + Markdown 渲染）。
 */
@Composable
fun AboutBody(description: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(16.dp),
    ) {
        DetailMarkdownText(
            markdown = description,
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
        )
    }
}

/**
 * 地点地图预览卡片（纯 Miuix 0.9.4，包含坐标点与 GPX 轨迹）。
 */
@Composable
fun MapBody(
    latitude: String?,
    longitude: String?,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    visited: Boolean = true,
    tracks: List<TrackLine> = emptyList(),
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(0.dp),
        ) {
            MapView(
                latitude = latitude,
                longitude = longitude,
                modifier = Modifier.fillMaxSize(),
                emoji = emoji,
                visited = visited,
                tracks = tracks,
            )
        }
    }
}

/**
 * 外链跳转行（纯 Miuix 0.9.4）。
 */
@Composable
fun LinkBody(link: String, onOpenLink: (String) -> Unit, modifier: Modifier = Modifier) {
    ActionRow(
        icon = ChinaIcons.Link,
        text = link,
        onClick = { onOpenLink(link) },
        modifier = modifier,
    )
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .squircleBackground(color = colors.primary.copy(alpha = 0.14f), cornerRadius = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = ChinaIcons.ChevronForward,
                contentDescription = "打开链接",
                tint = colors.onSurfaceVariantActions,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
