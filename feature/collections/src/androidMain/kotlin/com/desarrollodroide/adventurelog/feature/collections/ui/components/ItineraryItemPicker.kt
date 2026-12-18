package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.ItineraryItemKind
import com.desarrollodroide.adventurelog.feature.ui.components.SegmentedListDefaults
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType

/**
 * Everything in the collection that could go on a day, to pick one from.
 *
 * The list is the collection's own contents and nothing else - an itinerary entry can only point
 * at something the collection already holds, so a picker that could reach further would only be
 * offering an error.
 *
 * Things already placed are still listed: the server allows the same place on two days, and on a
 * trip that returns to the same city that is the point.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItineraryItemPicker(
    collection: Collection,
    dayLabel: String,
    onPick: (ItineraryItemKind, String) -> Unit,
    onDismiss: () -> Unit,
    /** Server 0.14 takes only notes and lists for the whole trip; anything else answers 400. */
    notesAndListsOnly: Boolean = false
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.Gap)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // 30sp, not 34: a day's label ("Tuesday 12 May") is long for a title.
                    Text(
                        text = "添加到$dayLabel",
                        style = AdventureType.display(30.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (notesAndListsOnly) "笔记和清单可以放到这里" else "此行程中的任意项目都可放到这里",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!notesAndListsOnly) {
                group("地点", collection.locations.map { it.id to it.name }, ItineraryItemKind.LOCATION, onPick)
                group(
                    "交通",
                    collection.transportations.map { it.id to it.name },
                    ItineraryItemKind.TRANSPORTATION,
                    onPick
                )
                group("住宿", collection.lodging.map { it.id to it.name }, ItineraryItemKind.LODGING, onPick)
            }
            group("笔记", collection.notes.map { it.id to it.name }, ItineraryItemKind.NOTE, onPick)
            group(
                "清单",
                collection.checklists.map { it.id to it.name },
                ItineraryItemKind.CHECKLIST,
                onPick
            )

            if (notesAndListsOnly && collection.notes.isEmpty() && collection.checklists.isEmpty()) {
                item {
                    Text(
                        text = "该行程还没有笔记或清单。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else if (collection.isEmptyOfItems()) {
                item {
                    Text(
                        text = "这个行程里还没有任何内容。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }

            item { Column(modifier = Modifier.padding(bottom = 32.dp)) {} }
        }
    }
}

private fun Collection.isEmptyOfItems(): Boolean =
    locations.isEmpty() && transportations.isEmpty() && lodging.isEmpty() &&
        notes.isEmpty() && checklists.isEmpty()

/** A heading in the label voice, then the kind's entries as one segmented block. */
private fun LazyListScope.group(
    title: String,
    entries: List<Pair<String, String>>,
    kind: ItineraryItemKind,
    onPick: (ItineraryItemKind, String) -> Unit
) {
    if (entries.isEmpty()) return
    item {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 16.dp, bottom = 7.dp)
        )
    }
    items(entries.size) { index ->
        val (id, name) = entries[index]
        val colors = MaterialTheme.colorScheme
        Surface(
            shape = SegmentedListDefaults.shapeFor(index, entries.size),
            color = colors.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .clickable { onPick(kind, id) }
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceContainerHighest,
                    contentColor = colors.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (kind) {
                                ItineraryItemKind.TRANSPORTATION -> Icons.Default.Flight
                                ItineraryItemKind.LODGING -> Icons.Default.Hotel
                                ItineraryItemKind.NOTE -> Icons.AutoMirrored.Filled.Notes
                                ItineraryItemKind.CHECKLIST -> Icons.Default.Checklist
                                else -> Icons.Default.Place
                            },
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
