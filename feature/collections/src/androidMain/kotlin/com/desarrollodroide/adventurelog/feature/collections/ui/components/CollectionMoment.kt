package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.datetime.LocalDate

/** Where a collection stands against today: "PLANNED" and the days to go, or how it stands now. */
data class CollectionMoment(val eyebrow: String?, val daysToGo: Int?)

private fun day(iso: String?): LocalDate? =
    iso?.substringBefore('T')?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/**
 * The header's "PLANNED · 8 DAYS TO GO". The detail screen's [com.desarrollodroide.adventurelog.core.model.Collection]
 * carries no status of its own (the list's slim collection does), so it is worked out here from the
 * dates against [today]. No dates: a folder, which says nothing.
 */
fun collectionMoment(start: String?, end: String?, today: LocalDate): CollectionMoment {
    val from = day(start) ?: return CollectionMoment(null, null)
    val to = day(end) ?: from
    return when {
        today < from -> CollectionMoment("计划中", (from.toEpochDays() - today.toEpochDays()).toInt())
        today <= to -> CollectionMoment("正在进行", null)
        else -> CollectionMoment("已完成", null)
    }
}

/** The big figure on the ticket's stub and the word under it. */
data class TicketStub(val figure: String, val label: String)

/**
 * What the ticket's stub says, whatever the trip's moment: the days to go before it, the day it
 * has reached while it runs, how long it lasted once over - and, for a folder with no dates, how
 * many places are in it. Always something, so the ticket always has its stub.
 */
fun ticketStub(start: String?, end: String?, today: LocalDate, places: Int): TicketStub {
    val from = day(start) ?: return TicketStub(places.toString(), "地点")
    val to = day(end) ?: from
    val length = (to.toEpochDays() - from.toEpochDays()).toInt() + 1
    return when {
        today < from -> {
            val days = (from.toEpochDays() - today.toEpochDays()).toInt()
            TicketStub(days.toString(), "天后出发")
        }
        today <= to -> TicketStub(((today.toEpochDays() - from.toEpochDays()).toInt() + 1).toString(), "天 / 共 $length 天")
        else -> TicketStub(length.toString(), "天")
    }
}

private fun stamp(date: LocalDate) = "${date.monthNumber}月${date.dayOfMonth}日"

/** A compact single-line span; repeating the month on a same-month range only forces wrapping. */
fun arrowDates(start: String?, end: String?): String? {
    val from = day(start) ?: return null
    val to = day(end)
    return when {
        to == null || to == from -> stamp(from)
        to.monthNumber == from.monthNumber && to.year == from.year ->
            "${from.monthNumber}月${from.dayOfMonth}–${to.dayOfMonth}日"
        else -> "${stamp(from)}→${stamp(to)}"
    }
}

/**
 * The collection's "+": Material's FAB menu, opening onto the five kinds of thing a collection
 * holds. One button where the canvas draws one; the per-section "+" headings stay for adding from
 * where you are reading. [icon] is its closed face: "+" on a phone, "add to list" beside the list
 * on a tablet, where the rail's "+" already means a new collection.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddToCollectionMenu(
    onAddPlace: () -> Unit,
    onAddTransportation: () -> Unit,
    onAddLodging: () -> Unit,
    onAddNote: () -> Unit,
    onAddChecklist: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.Add,
    /** On the itinerary: put something the trip already holds on the day picked. */
    fromTrip: (() -> Unit)? = null,
    description: String = "添加到行程",
    /** The navigation scene the page is in. The menu starts over, closed, when the page moves. */
    scene: Any? = null,
) {
    // Turning a tablet moves the page between a scene of two panes and one of its own, and
    // Material's menu does not survive the move: its icon goes blank, and it crashes as it closes
    // (Compose 1.12 leaves its items half in the two-pane scaffold's lookahead). So the menu is
    // built anew in each scene - keyed on the scene and not on how many panes fit, because
    // Navigation 3 moves the page some frames after the window has changed.
    key(scene) {
        var expanded by rememberSaveable { mutableStateOf(false) }
        BackHandler(expanded) { expanded = false }
        val items: List<Triple<String, ImageVector, () -> Unit>> = listOfNotNull(
            fromTrip?.let { Triple("来自本次行程", Icons.Outlined.EventAvailable, it) },
            Triple("地点", Icons.Outlined.Place, onAddPlace),
            Triple("交通", Icons.Outlined.DirectionsBus, onAddTransportation),
            Triple("住宿", Icons.Outlined.Hotel, onAddLodging),
            Triple("笔记", Icons.AutoMirrored.Outlined.Notes, onAddNote),
            Triple("清单", Icons.Outlined.Checklist, onAddChecklist),
        )
        FloatingActionButtonMenu(
            expanded = expanded,
            modifier = modifier,
            button = {
                ToggleFloatingActionButton(
                    checked = expanded,
                    onCheckedChange = { expanded = it },
                    modifier = Modifier.semantics { contentDescription = description },
                ) {
                    val face = if (checkedProgress > 0.5f) Icons.Filled.Close else icon
                    Icon(face, contentDescription = null, modifier = Modifier.animateIcon({ checkedProgress }))
                }
            },
        ) {
            items.forEach { (label, icon, onClick) ->
                FloatingActionButtonMenuItem(
                    onClick = { expanded = false; onClick() },
                    text = { Text(label) },
                    icon = { Icon(icon, contentDescription = null) },
                )
            }
        }
    }
}
