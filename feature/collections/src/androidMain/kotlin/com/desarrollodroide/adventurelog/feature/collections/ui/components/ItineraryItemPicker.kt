package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.ItineraryItemKind
import com.desarrollodroide.adventurelog.feature.collections.ui.state.itineraryLocationPickerEntries
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 从行程已有项目中选择加入某一天日程的底部选择器（纯 Miuix 0.9.4 [TopLevelBottomSheet]）。
 */
@Composable
fun ItineraryItemPicker(
    collection: Collection,
    dayLabel: String,
    onPick: (ItineraryItemKind, String) -> Unit,
    onDismiss: () -> Unit,
    notesAndListsOnly: Boolean = false,
    show: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    TopLevelBottomSheet(
        show = show,
        title = "添加到$dayLabel",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Text(
                    text = if (notesAndListsOnly) "笔记和清单可以放到这里" else "此行程中的任意项目都可放到这里",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            }

            if (!notesAndListsOnly) {
                pickerGroup("地点", collection.itineraryLocationPickerEntries(), ItineraryItemKind.LOCATION, onPick)
                pickerGroup("交通", collection.transportations.map { it.id to it.name }, ItineraryItemKind.TRANSPORTATION, onPick)
                pickerGroup("住宿", collection.lodging.map { it.id to it.name }, ItineraryItemKind.LODGING, onPick)
            }
            pickerGroup("笔记", collection.notes.map { it.id to it.name }, ItineraryItemKind.NOTE, onPick)
            pickerGroup("清单", collection.checklists.map { it.id to it.name }, ItineraryItemKind.CHECKLIST, onPick)

            if (notesAndListsOnly && collection.notes.isEmpty() && collection.checklists.isEmpty()) {
                item {
                    Text(
                        text = "该行程还没有笔记或清单。",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                }
            } else if (collection.isEmptyOfItems()) {
                item {
                    Text(
                        text = "这个行程里还没有任何内容。",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

private fun Collection.isEmptyOfItems(): Boolean =
    locations.isEmpty() && transportations.isEmpty() && lodging.isEmpty() &&
        notes.isEmpty() && checklists.isEmpty()

private fun LazyListScope.pickerGroup(
    title: String,
    entries: List<Pair<String, String>>,
    kind: ItineraryItemKind,
    onPick: (ItineraryItemKind, String) -> Unit,
) {
    if (entries.isEmpty()) return
    item {
        val colors = MiuixTheme.colorScheme
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(0.dp),
            ) {
                Column {
                    entries.forEachIndexed { index, (id, name) ->
                        if (index > 0) {
                            HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(kind, id) }
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CollectionsIconBadge(
                                icon = when (kind) {
                                    ItineraryItemKind.TRANSPORTATION -> ChinaIcons.World
                                    ItineraryItemKind.LODGING -> ChinaIcons.Home
                                    ItineraryItemKind.NOTE -> ChinaIcons.Notes
                                    ItineraryItemKind.CHECKLIST -> ChinaIcons.Tasks
                                    else -> ChinaIcons.Location
                                },
                                size = 36.dp,
                                iconSize = 19.dp,
                                cornerRadius = 10.dp,
                            )
                            Text(
                                text = name,
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurfaceContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = ChinaIcons.Add,
                                contentDescription = null,
                                tint = colors.onSurfaceVariantActions,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
