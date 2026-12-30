package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.ItineraryItemKind
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsIconBadge
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionChinaExtMap
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionItinerary
import com.desarrollodroide.adventurelog.feature.collections.ui.state.ItineraryDay
import com.desarrollodroide.adventurelog.feature.collections.ui.state.ItineraryItem
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.MindMap
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 行程按天编排视图（纯 Miuix 0.9.4 实现）。
 */
@Composable
fun CollectionItineraryView(
    collection: Collection,
    itinerary: CollectionItinerary,
    selection: Int,
    onSelect: (Int) -> Unit,
    isWorking: Boolean,
    onAutoGenerate: () -> Unit,
    onAddToDay: (date: String?, label: String) -> Unit,
    onAddToPlan: (kind: ItineraryItemKind, itemId: String, date: String?) -> Unit,
    actions: TripDayActions,
    chinaExts: CollectionChinaExtMap = CollectionChinaExtMap(),
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (itinerary.days.isEmpty()) {
            NoDatesCard()
            return@Column
        }

        TripDayBar(
            days = itinerary.days,
            selection = selection,
            onSelect = onSelect,
            modifier = Modifier.padding(bottom = 6.dp),
        )

        val day = itinerary.days.firstOrNull { it.dayNumber == selection }
        if (day != null) {
            TripDay(
                day = day,
                collection = collection,
                actions = actions,
                chinaExts = chinaExts,
                isWorking = isWorking,
            )
            return@Column
        }

        if (itinerary.isEmpty && itinerary.canAutoGenerate) {
            AutoGenerateCard(isWorking = isWorking, onAutoGenerate = onAutoGenerate)
        }

        TripWideCard(
            items = itinerary.tripContext,
            onAdd = { onAddToDay(null, "整趟行程") },
            onRemove = actions.onRemoveEntry,
        )

        if (itinerary.ideas.isNotEmpty()) {
            IdeasCard(items = itinerary.ideas, onRemove = actions.onRemoveEntry)
        }

        NotInPlanCard(
            collection = collection,
            itinerary = itinerary,
            onAddToPlan = onAddToPlan,
            actions = actions,
        )
    }
}

@Composable
private fun NotInPlanCard(
    collection: Collection,
    itinerary: CollectionItinerary,
    onAddToPlan: (ItineraryItemKind, String, String?) -> Unit,
    actions: TripDayActions,
) {
    val planned = collection.itinerary.map { it.itemId }.toSet()
    data class Unplanned(
        val kind: ItineraryItemKind,
        val id: String,
        val title: String,
        val subtitle: String?,
        val open: () -> Unit,
    )
    val unplanned =
        collection.locations.filter { place -> place.id !in planned && place.visits.none { it.id in planned } }
            .map { Unplanned(ItineraryItemKind.LOCATION, it.id, it.name, it.location?.takeIf(String::isNotBlank)) { actions.onOpenPlace(it) } } +
            collection.transportations.filter { it.id !in planned }.map { leg ->
                val route = listOfNotNull(leg.fromLocation, leg.toLocation)
                    .filter { it.isNotBlank() }
                    .takeIf { it.size == 2 }
                    ?.joinToString(" → ")
                Unplanned(ItineraryItemKind.TRANSPORTATION, leg.id, leg.name, route) { actions.onEditJourney(leg) }
            } +
            collection.lodging.filter { it.id !in planned }
                .map { Unplanned(ItineraryItemKind.LODGING, it.id, it.name, it.location?.takeIf(String::isNotBlank)) { actions.onEditStay(it) } }
    if (unplanned.isEmpty()) return

    val colors = MiuixTheme.colorScheme
    ItineraryCard {
        Text(
            text = "未排入日程",
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceContainer,
        )
        Text(
            text = "已加入行程，暂未分配到具体哪一天",
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )
        unplanned.forEach { item ->
            var menu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .squircleClip(12.dp)
                    .clickable(onClick = item.open)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KindIcon(item.kind)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceContainer,
                    )
                    item.subtitle?.let {
                        Text(
                            text = it,
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(
                            imageVector = ChinaIcons.Calendar,
                            contentDescription = "将 ${item.title} 安排到某一天",
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    OverlayListPopup(
                        show = menu,
                        alignment = PopupPositionProvider.Align.TopEnd,
                        onDismissRequest = { menu = false },
                    ) {
                        ListPopupColumn {
                            if (!itinerary.plannedByDays) {
                                PopupDayOption(
                                    label = "整个行程",
                                    onClick = {
                                        menu = false
                                        onAddToPlan(item.kind, item.id, null)
                                    },
                                )
                                HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                            }
                            itinerary.days.forEachIndexed { idx, day ->
                                if (idx > 0) {
                                    HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                                }
                                PopupDayOption(
                                    label = dayLabel(day),
                                    onClick = {
                                        menu = false
                                        onAddToPlan(item.kind, item.id, day.date.toString())
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupDayOption(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
        )
    }
}

internal fun dayLabel(day: ItineraryDay): String {
    val date = "${TripDates.month(day.date, short = true)}${day.date.dayOfMonth}日 ${TripDates.weekday(day.date, short = true)}"
    return if (day.name.isBlank()) "$date · 第 ${day.dayNumber} 天" else "$date · ${day.name}"
}

@Composable
private fun AutoGenerateCard(isWorking: Boolean, onAutoGenerate: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    ItineraryCard {
        Text(
            text = "根据已有日期自动生成",
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceContainer,
        )
        Text(
            text = "此行程已有带日期的记录，但尚未编排进日程表。可以一键按日期编排进每天的日程中。",
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )
        Button(
            onClick = onAutoGenerate,
            enabled = !isWorking,
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            if (isWorking) {
                CircularProgressIndicator(size = 20.dp)
            } else {
                Text(
                    text = "生成日程表",
                    style = MiuixTheme.textStyles.button,
                    color = colors.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun TripWideCard(
    items: List<ItineraryItem>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    if (items.isEmpty()) {
        Button(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = ChinaIcons.Add,
                contentDescription = null,
                tint = colors.onSurfaceContainer,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "为整个行程添加内容",
                style = MiuixTheme.textStyles.button,
                color = colors.onSurfaceContainer,
            )
        }
        return
    }
    ItineraryCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "全程通用",
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                )
                Text(
                    text = "适用于整个行程，不限某一天",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            AddButton(onAdd)
        }
        items.forEach { ItemRow(it, onRemove) }
    }
}

@Composable
private fun IdeasCard(items: List<ItineraryItem>, onRemove: (String) -> Unit) {
    val colors = MiuixTheme.colorScheme
    ItineraryCard {
        Text(
            text = "灵感备选",
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceContainer,
        )
        Text(
            text = "已加入行程，暂未分配到具体哪一天",
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )
        items.forEach { ItemRow(it, onRemove) }
    }
}

@Composable
private fun ItemRow(item: ItineraryItem, onRemove: (String) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KindIcon(item.kind)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )
            item.subtitle?.let {
                Text(
                    text = it,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
        IconButton(onClick = { onRemove(item.entryId) }) {
            Icon(
                imageVector = ChinaIcons.Close,
                contentDescription = "将 ${item.title} 从当天移除",
                tint = colors.onSurfaceVariantActions,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun KindIcon(kind: ItineraryItemKind) {
    CollectionsIconBadge(
        icon = when (kind) {
            ItineraryItemKind.LOCATION, ItineraryItemKind.VISIT -> ChinaIcons.Location
            ItineraryItemKind.TRANSPORTATION -> ChinaIcons.World
            ItineraryItemKind.LODGING -> ChinaIcons.Home
            ItineraryItemKind.NOTE -> ChinaIcons.Notes
            ItineraryItemKind.CHECKLIST -> ChinaIcons.Tasks
        },
        size = 38.dp,
        iconSize = 20.dp,
        cornerRadius = 11.dp,
    )
}

@Composable
private fun AddButton(onAdd: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    IconButton(
        onClick = onAdd,
        backgroundColor = colors.primaryContainer,
        cornerRadius = 12.dp,
    ) {
        Icon(
            imageVector = ChinaIcons.Add,
            contentDescription = "在这里添加内容",
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun NoDatesCard() {
    val colors = MiuixTheme.colorScheme
    ItineraryCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CollectionsIconBadge(
                icon = MiuixIcons.MindMap,
                size = 56.dp,
                iconSize = 28.dp,
                cornerRadius = 18.dp,
            )
            Text(
                text = "该行程尚未设置起止日期",
                style = AdventureType.display(26.sp).copy(lineHeight = 32.sp),
                color = colors.onSurfaceContainer,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "日程表按天编排，请先为行程设置开始和结束日期后，日程就会显示在这里。",
                style = MiuixTheme.textStyles.body2,
                textAlign = TextAlign.Center,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun ItineraryCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}
