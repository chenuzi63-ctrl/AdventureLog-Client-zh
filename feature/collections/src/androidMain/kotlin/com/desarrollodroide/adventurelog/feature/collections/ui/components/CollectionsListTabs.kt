package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionsTab
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 我的 / 已归档 分段切换条（纯 Miuix 0.9.4，首版隐藏云端共享与邀请分组）。
 */
@Composable
fun CollectionsListTabs(
    selected: CollectionsTab,
    pendingInvites: Int,
    onSelect: (CollectionsTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(CollectionsTab.MINE, CollectionsTab.ARCHIVED)
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .squircleBackground(color = colors.surfaceContainerHigh, cornerRadius = 15.dp)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { tab ->
            val isSelected = selected == tab
            val count = if (tab == CollectionsTab.INVITES) pendingInvites else 0
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.primary else Color.Transparent,
                label = "listTabBg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariantSummary,
                label = "listTabFg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .squircleClip(11.dp)
                    .squircleBackground(color = bg, cornerRadius = 11.dp)
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(tab) },
                        role = Role.Tab,
                    )
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                        contentDescription = if (count > 0) "${tab.zhLabel()}，$count 条待处理" else tab.zhLabel()
                    }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = tab.zhLabel(),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (count > 0) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = count.toString(),
                            color = colors.onError,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.error)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun CollectionsTab.zhLabel(): String = when (this) {
    CollectionsTab.MINE -> "我的"
    CollectionsTab.SHARED -> "共享"
    CollectionsTab.ARCHIVED -> "已归档"
    CollectionsTab.INVITES -> "邀请"
}
