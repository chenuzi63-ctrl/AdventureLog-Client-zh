package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.Trail
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地点关联轨迹列表（纯 Miuix 0.9.4 分组卡片）。
 */
@Composable
fun TrailsSection(
    trails: List<Trail>,
    onOpenTrail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (trails.isEmpty()) return
    val colors = MiuixTheme.colorScheme

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        trails.forEachIndexed { index, trail ->
            TrailRow(trail = trail, onOpenTrail = onOpenTrail)
            if (index < trails.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                    color = colors.dividerLine.copy(alpha = 0.45f),
                )
            }
        }
    }
}

@Composable
private fun TrailRow(
    trail: Trail,
    onOpenTrail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val url = trail.link?.takeIf { it.isNotBlank() }
        ?: trail.wandererLink?.takeIf { it.isNotBlank() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (url != null) {
                    Modifier.clickable(role = Role.Button) { onOpenTrail(url) }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .squircleBackground(color = colors.primary.copy(alpha = 0.14f), cornerRadius = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ChinaIcons.Map,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = trail.name,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (url != null) {
                Text(
                    text = url,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (url != null) {
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = ChinaIcons.ChevronForward,
                contentDescription = "打开",
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
