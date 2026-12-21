package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置页单选条目数据模型。
 */
data class ChoiceEntry(
    val value: String,
    val label: String,
    val supporting: String? = null,
    val icon: ImageVector? = null,
    val group: String? = null,
    val enabled: Boolean = true,
)

private data class ChoiceGroupBlock(
    val groupName: String?,
    val entries: List<ChoiceEntry>,
)

/**
 * HyperOS 风格底部单选面板（基于 Miuix 0.9.4 `TopLevelBottomSheet` + `Card` + `RadioButtonPreference`）。
 */
@Composable
fun SettingsChoiceSheet(
    title: String,
    entries: List<ChoiceEntry>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    show: Boolean = true,
) {
    val listState = rememberLazyListState()
    val groups = remember(entries) { groupChoiceEntries(entries) }

    LaunchedEffect(show, groups, selected) {
        if (show) {
            val groupIndex = groups.indexOfFirst { block -> block.entries.any { it.value == selected } }
            if (groupIndex > 1) {
                listState.scrollToItem((groupIndex - 1).coerceAtLeast(0))
            }
        }
    }

    TopLevelBottomSheet(
        show = show,
        modifier = modifier,
        title = title,
        onDismissRequest = onDismiss,
        insideMargin = DpSize(0.dp, 0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!note.isNullOrBlank()) {
                Text(
                    text = note,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            ) {
                itemsIndexed(groups, key = { index, block -> "${block.groupName.orEmpty()}_$index" }) { index, block ->
                    if (!block.groupName.isNullOrBlank()) {
                        SmallTitle(
                            text = block.groupName,
                            insideMargin = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = if (index == 0) 4.dp else 14.dp,
                                bottom = 6.dp,
                            ),
                        )
                    } else if (index > 0) {
                        Spacer(Modifier.height(10.dp))
                    }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        block.entries.forEachIndexed { entryIndex, entry ->
                            if (entryIndex > 0) {
                                SettingsItemDivider(insetStart = if (entry.icon != null) 56.dp else 16.dp)
                            }
                            RadioButtonPreference(
                                title = entry.label,
                                summary = entry.supporting,
                                selected = entry.value == selected,
                                enabled = entry.enabled,
                                radioButtonLocation = RadioButtonLocation.End,
                                startAction = entry.icon?.let { icon ->
                                    { SettingsIconBadge(icon = icon) }
                                },
                                onClick = { onSelect(entry.value) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun groupChoiceEntries(entries: List<ChoiceEntry>): List<ChoiceGroupBlock> {
    if (entries.isEmpty()) return emptyList()
    val blocks = mutableListOf<ChoiceGroupBlock>()
    var index = 0
    while (index < entries.size) {
        val currentGroup = entries[index].group
        var end = index + 1
        while (end < entries.size && entries[end].group == currentGroup) {
            end++
        }
        blocks += ChoiceGroupBlock(
            groupName = currentGroup,
            entries = entries.subList(index, end),
        )
        index = end
    }
    return blocks
}
