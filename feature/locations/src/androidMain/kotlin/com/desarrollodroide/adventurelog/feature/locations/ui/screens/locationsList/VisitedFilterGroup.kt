package com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.UserStats
import com.desarrollodroide.adventurelog.feature.locations.model.VisitedFilter
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全部 / 已去过 / 计划去 分段筛选条（纯 Miuix 0.9.4 HyperOS 超椭圆胶囊风格）。
 */
@Composable
fun VisitedFilterGroup(
    counts: UserStats?,
    selected: VisitedFilter,
    onSelect: (VisitedFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val options = listOf(
        Triple(VisitedFilter.ALL, "全部", counts?.locationCount),
        Triple(VisitedFilter.VISITED, "已去过", counts?.visitedLocationCount),
        Triple(
            VisitedFilter.NOT_VISITED,
            "计划去",
            counts?.let { (it.locationCount - it.visitedLocationCount).coerceAtLeast(0) },
        ),
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .squircleBackground(color = colors.surfaceContainerHigh, cornerRadius = 15.dp)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (filter, label, count) ->
            val checked = selected == filter
            val containerColor by animateColorAsState(
                targetValue = if (checked) colors.primary else Color.Transparent,
                label = "visitedSegmentBg",
            )
            val contentColor by animateColorAsState(
                targetValue = if (checked) colors.onPrimary else colors.onSurfaceVariantSummary,
                label = "visitedSegmentFg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .squircleClip(12.dp)
                    .squircleBackground(color = containerColor, cornerRadius = 12.dp)
                    .toggleable(
                        value = checked,
                        onValueChange = { if (it) onSelect(filter) },
                        role = Role.RadioButton,
                    )
                    .semantics {
                        contentDescription = if (count == null) label else "$label，$count 个地点"
                    }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (count == null) label else "$label $count",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
