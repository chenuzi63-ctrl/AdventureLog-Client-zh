package com.desarrollodroide.adventurelog.feature.map.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** A count not loaded yet is a dash, a loaded zero a zero: "0" over a spinner read as an empty account. */
internal fun statText(value: Int?): String = value?.toString() ?: "\u2013"

/** What the map shows: every place, the visited ones, or the planned ones. */
enum class MapVisibility { ALL, VISITED, PLANNED }

/** The map keeps two switches (show visited, show planned); this is the one choice they make. */
fun mapVisibilityOf(showVisited: Boolean, showPlanned: Boolean): MapVisibility? = when {
    showVisited && showPlanned -> MapVisibility.ALL
    showVisited -> MapVisibility.VISITED
    showPlanned -> MapVisibility.PLANNED
    else -> null
}

/** Which of the two switches to flip to reach [target]: (flip visited, flip planned). */
fun togglesFor(showVisited: Boolean, showPlanned: Boolean, target: MapVisibility): Pair<Boolean, Boolean> {
    val wantVisited = target != MapVisibility.PLANNED
    val wantPlanned = target != MapVisibility.VISITED
    return (showVisited != wantVisited) to (showPlanned != wantPlanned)
}

/**
 * 全部 / 已去过 / 计划去 分段筛选条（纯 Miuix 0.9.4 HyperOS 超椭圆胶囊风格），悬浮于地图上方。
 */
@Composable
fun MapVisibilityGroup(
    /** Null while the places are loading or failed: the buttons then say "–". */
    visitedCount: Int?,
    plannedCount: Int?,
    selected: MapVisibility?,
    onSelect: (MapVisibility) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val options = listOf(
        Triple(MapVisibility.ALL, "全部", if (visitedCount != null && plannedCount != null) visitedCount + plannedCount else null),
        Triple(MapVisibility.VISITED, "已去过", visitedCount),
        Triple(MapVisibility.PLANNED, "计划去", plannedCount),
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainer.copy(alpha = 0.96f),
        border = BorderStroke(0.75.dp, colors.outline.copy(alpha = 0.25f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { (choice, label, count) ->
                val checked = selected == choice
                val containerColor by animateColorAsState(
                    targetValue = if (checked) colors.primary else Color.Transparent,
                    label = "mapVisibilityBg",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (checked) colors.onPrimary else colors.onSurfaceContainer,
                    label = "mapVisibilityFg",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .squircleClip(12.dp)
                        .squircleBackground(color = containerColor, cornerRadius = 12.dp)
                        .toggleable(
                            value = checked,
                            onValueChange = { if (it) onSelect(choice) },
                            role = Role.RadioButton,
                        )
                        .semantics {
                            contentDescription = if (count == null) label else "$label，$count 个地点"
                        }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$label ${statText(count)}",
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
}

/**
 * 点击地图标点后底部弹出的地点详情浮层卡片（纯 Miuix 0.9.4 HyperOS 质感）。
 */
@Composable
fun MapPlaceCard(
    location: Location,
    onOpen: () -> Unit,
    onDirections: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(0.75.dp, colors.outline.copy(alpha = 0.25f)),
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(bottom = 14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 8.dp),
            ) {
                MapPlaceRow(
                    location = location,
                    onClick = onOpen,
                    contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    minWidth = 38.dp,
                    minHeight = 38.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Close,
                        contentDescription = "关闭",
                        tint = colors.onSurfaceVariantActions,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (onDirections != null) {
                    Button(
                        onClick = onDirections,
                        colors = ButtonDefaults.buttonColors(),
                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Location,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("导航路线", style = MiuixTheme.textStyles.button, maxLines = 1)
                    }
                }
                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Forward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("打开", style = MiuixTheme.textStyles.button, maxLines = 1)
                }
            }
        }
    }
}
