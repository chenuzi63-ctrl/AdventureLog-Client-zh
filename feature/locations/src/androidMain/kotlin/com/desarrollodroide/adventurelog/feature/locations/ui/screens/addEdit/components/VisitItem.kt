package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.common.utils.formatDateForDisplay
import com.desarrollodroide.adventurelog.core.model.VisitFormData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Pause
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 单条到访记录卡片（纯 Miuix 0.9.4）。
 */
@Composable
internal fun VisitItem(
    visit: VisitFormData,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        colors = CardDefaults.defaultColors(
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceContainer,
        ),
        insideMargin = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = MiuixIcons.Play,
                    contentDescription = "开始",
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (visit.isAllDay) {
                        formatDateForDisplay(visit.startDate)
                    } else {
                        "${formatDateForDisplay(visit.startDate)}, ${visit.startTime ?: "00:00"}"
                    },
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceContainer,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = MiuixIcons.Pause,
                    contentDescription = "结束",
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (visit.isAllDay) {
                        formatDateForDisplay(visit.endDate ?: visit.startDate)
                    } else {
                        "${formatDateForDisplay(visit.endDate ?: visit.startDate)}, ${visit.endTime ?: "00:00"}"
                    },
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceContainer,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VisitBadge(
                    text = visit.timezone,
                    container = colors.secondaryContainer,
                    content = colors.onSecondaryContainer,
                )
                if (visit.isAllDay) {
                    VisitBadge(
                        text = "全天",
                        container = colors.tertiaryContainer,
                        content = colors.onTertiaryContainer,
                    )
                }
            }

            if (visit.notes.isNotEmpty()) {
                Text(
                    text = visit.notes,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onEdit,
                    minHeight = 34.dp,
                    cornerRadius = 10.dp,
                    insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Edit,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "编辑",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary,
                    )
                }

                Button(
                    onClick = onDelete,
                    minHeight = 34.dp,
                    cornerRadius = 10.dp,
                    colors = ButtonDefaults.buttonColors(
                        color = colors.errorContainer.copy(alpha = 0.55f),
                        contentColor = colors.error,
                    ),
                    insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Delete,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "删除",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = colors.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun VisitBadge(text: String, container: Color, content: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container,
        contentColor = content,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote2,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
