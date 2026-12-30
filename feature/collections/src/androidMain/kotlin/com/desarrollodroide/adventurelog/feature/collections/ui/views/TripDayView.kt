package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.adventurelog.china.ui.components.BoardingTransportCard
import com.desarrollodroide.adventurelog.core.model.Checklist
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.core.model.MarkdownBlock
import com.desarrollodroide.adventurelog.core.model.Note
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.core.model.Visit
import com.desarrollodroide.adventurelog.core.model.parseMarkdown
import com.desarrollodroide.adventurelog.feature.collections.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLocationPlaceholder
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsMarkdownText
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toBoardingCardUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionChinaExtMap
import com.desarrollodroide.adventurelog.feature.collections.ui.state.DayRow
import com.desarrollodroide.adventurelog.feature.collections.ui.state.ItineraryDay
import com.desarrollodroide.adventurelog.feature.collections.ui.state.StayPill
import com.desarrollodroide.adventurelog.feature.collections.ui.state.clock
import com.desarrollodroide.adventurelog.feature.collections.ui.state.dayRows
import com.desarrollodroide.adventurelog.feature.collections.ui.state.toZone
import com.desarrollodroide.adventurelog.feature.ui.components.bleedHorizontally
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** 每日日程条目的交互回调集合。 */
class TripDayActions(
    val onOpenPlace: (Location) -> Unit,
    val onEditStay: (Lodging) -> Unit,
    val onEditJourney: (Transportation) -> Unit,
    val onEditNote: (Note) -> Unit,
    val onEditList: (Checklist) -> Unit,
    val onRemoveEntry: (String) -> Unit,
    val onAdd: () -> Unit,
    val onFindNearby: () -> Unit,
    val reorder: DayReorderActions? = null,
)

@Composable
private fun largeText(): Boolean = LocalDensity.current.fontScale >= 1.5f

/**
 * 行程每日切换条（纯 Miuix 0.9.4 实现）。
 */
@Composable
fun TripDayBar(
    days: List<ItineraryDay>,
    selection: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val large = largeText()
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (selection - 1).coerceAtLeast(0))
    LaunchedEffect(selection) { state.animateScrollToItem((selection - 1).coerceAtLeast(0)) }

    LazyRow(
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .bleedHorizontally(16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(listOf<ItineraryDay?>(null) + days, key = { index, _ -> index }) { index, day ->
            val on = index == selection
            val bg = if (on) colors.primary else colors.surfaceContainerHigh
            val fg = if (on) colors.onPrimary else colors.onSurfaceContainer
            Surface(
                onClick = { onSelect(index) },
                shape = CircleShape,
                color = bg,
                contentColor = fg,
                modifier = Modifier
                    .heightIn(min = if (large) 52.dp else 40.dp)
                    .semantics {
                        role = Role.Tab
                        selected = on
                        if (day == null) contentDescription = "整个行程"
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (day == null) 12.dp else 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (day == null) {
                        Icon(
                            imageVector = MiuixIcons.ListView,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        if (on) {
                            Icon(
                                imageVector = ChinaIcons.Check,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = if (large) {
                                day.date.dayOfMonth.toString()
                            } else {
                                "${TripDates.weekday(day.date, short = true)} ${day.date.dayOfMonth}日"
                            },
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 单日日程时间轴视图（纯 Miuix 0.9.4 实现，完整保留登机牌卡片、住宿与景点国内扩展摘要）。
 */
@Composable
fun TripDay(
    day: ItineraryDay,
    collection: Collection,
    actions: TripDayActions,
    chinaExts: CollectionChinaExtMap = CollectionChinaExtMap(),
    modifier: Modifier = Modifier,
    isWorking: Boolean = false,
) {
    val reorder = actions.reorder?.takeIf { day.placements.size >= 2 }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 2.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayHeading(day, Modifier.weight(1f))
            if (reorder != null) DayReorderButtons(day, reorder, isWorking)
        }
        if (reorder?.draft != null) {
            CompactDayRows(day, reorder.draft, reorder.onChange, isWorking)
            return@Column
        }
        val rows = remember(day, collection) { dayRows(day, collection) }
        val lastOnLine = rows.indexOfLast { it !is DayRow.Empty }
        rows.forEachIndexed { index, row ->
            DayRowView(
                row = row,
                first = index == 0,
                last = index >= lastOnLine,
                actions = actions,
                chinaExts = chinaExts,
            )
        }
    }
}

@Composable
private fun DayHeading(day: ItineraryDay, modifier: Modifier) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = day.name.ifBlank {
                "${TripDates.month(day.date, short = false)}${day.date.dayOfMonth}日 ${TripDates.weekday(day.date, short = false)}"
            },
            style = AdventureType.display(26.sp).copy(lineHeight = 32.sp),
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = if (day.name.isBlank()) {
                "第 ${day.dayNumber} 天"
            } else {
                "第 ${day.dayNumber} 天 · ${TripDates.month(day.date, short = true)}${day.date.dayOfMonth}日 ${TripDates.weekday(day.date, short = false)}"
            },
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

private val NodeSlot = 36.dp
private val NodeSize = 30.dp

@Composable
private fun DayRowView(
    row: DayRow,
    first: Boolean,
    last: Boolean,
    actions: TripDayActions,
    chinaExts: CollectionChinaExtMap,
) {
    val large = largeText()
    val colors = MiuixTheme.colorScheme
    when (row) {
        is DayRow.Stay -> Railed(lineTop = !first, lineBottom = !last, nodeTop = 8.dp, node = { StayNode() }) {
            Pressable(
                row = row,
                actions = actions,
                onClick = { actions.onEditStay(row.stay) },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                StayStrip(row.stay, row.kicker.text, row.pill, chinaExts.lodging[row.stay.id])
            }
        }

        is DayRow.Leg -> Railed(lineTop = true, lineBottom = true, nodeTop = 0.dp, node = null) {
            LegPill(row.meters)
        }

        is DayRow.Stop -> Railed(
            lineTop = !first,
            lineBottom = !last,
            nodeTop = if (large) 8.dp else 14.dp,
            node = { StopNode(row.number) },
        ) {
            Pressable(
                row = row,
                actions = actions,
                onClick = { actions.onOpenPlace(row.place) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                StopCard(row.place, row.visit, chinaExts.locations[row.place.id])
            }
        }

        is DayRow.Journey -> Railed(
            lineTop = !first,
            lineBottom = !last,
            nodeTop = 9.dp,
            node = { RoundNode(TripDates.icon(row.journey.type), colors.surfaceContainerHigh, colors.onSurfaceContainer) },
        ) {
            Box(modifier = Modifier.padding(bottom = 14.dp)) {
                BoardingTransportCard(
                    model = row.journey.toBoardingCardUiModel(chinaExts.transportations[row.journey.id]),
                    onClick = { actions.onEditJourney(row.journey) },
                )
            }
        }

        is DayRow.NoteCard -> {
            val (fill, ink) = noteTone(row.tone)
            Railed(
                lineTop = !first,
                lineBottom = !last,
                nodeTop = 9.dp,
                node = { RoundNode(ChinaIcons.Notes, fill, ink) },
            ) {
                Pressable(
                    row = row,
                    actions = actions,
                    onClick = { actions.onEditNote(row.note) },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(bottom = 14.dp),
                ) {
                    NoteCard(row.note, fill, ink)
                }
            }
        }

        is DayRow.ListCard -> Railed(
            lineTop = !first,
            lineBottom = !last,
            nodeTop = 9.dp,
            node = { RoundNode(ChinaIcons.Tasks, colors.surfaceContainerHigh, colors.onSurfaceContainer) },
        ) {
            Pressable(
                row = row,
                actions = actions,
                onClick = { actions.onEditList(row.list) },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.padding(bottom = 14.dp),
            ) {
                ListCard(row.list)
            }
        }

        DayRow.Empty -> Railed(lineTop = false, lineBottom = false, nodeTop = 0.dp, node = null) {
            Box(Modifier.padding(top = 4.dp, bottom = 14.dp)) { EmptyDayCard(actions) }
        }
    }
}

@Composable
private fun Railed(
    lineTop: Boolean,
    lineBottom: Boolean,
    nodeTop: Dp,
    node: (@Composable () -> Unit)?,
    content: @Composable () -> Unit,
) {
    val line = MiuixTheme.colorScheme.dividerLine
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = NodeSlot.toPx() / 2
                val middle = (nodeTop + NodeSlot / 2).toPx()
                val width = 3.dp.toPx()
                if (lineTop) drawLine(line, Offset(x, 0f), Offset(x, middle), width, StrokeCap.Butt)
                if (lineBottom) drawLine(line, Offset(x, middle), Offset(x, size.height), width, StrokeCap.Butt)
            },
    ) {
        Box(
            modifier = Modifier
                .width(NodeSlot)
                .padding(top = nodeTop),
            contentAlignment = Alignment.TopCenter,
        ) {
            node?.invoke()
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Pressable(
    row: DayRow,
    actions: TripDayActions,
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val entryId = row.entryId
    Box(modifier) {
        Box(
            Modifier
                .clip(shape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = if (entryId != null) ({ menu = true }) else null,
                )
                .semantics {
                    if (entryId != null) {
                        customActions = listOf(
                            CustomAccessibilityAction("从日程中移除") {
                                actions.onRemoveEntry(entryId)
                                true
                            },
                        )
                    }
                },
        ) { content() }
        if (entryId != null) {
            OverlayListPopup(
                show = menu,
                alignment = PopupPositionProvider.Align.TopEnd,
                onDismissRequest = { menu = false },
            ) {
                ListPopupColumn {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                menu = false
                                actions.onRemoveEntry(entryId)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "从日程中移除",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Ringed(shape: Shape, fill: Color, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(NodeSlot)
            .clip(shape)
            .background(MiuixTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(NodeSize)
                .clip(shape)
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun StayNode() {
    val colors = MiuixTheme.colorScheme
    Ringed(RoundedCornerShape(10.dp), colors.primary) {
        Icon(
            imageVector = ChinaIcons.Home,
            contentDescription = null,
            tint = colors.onPrimary,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun StopNode(number: Int) {
    val colors = MiuixTheme.colorScheme
    Ringed(RoundedCornerShape(10.dp), colors.secondaryContainer) {
        Text(
            text = "$number",
            fontSize = with(LocalDensity.current) { 13.dp.toSp() },
            fontWeight = FontWeight.ExtraBold,
            color = colors.onSecondaryContainer,
        )
    }
}

@Composable
private fun RoundNode(icon: ImageVector, fill: Color, ink: Color) {
    Ringed(CircleShape, fill) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun StayStrip(
    stay: Lodging,
    kicker: String,
    pill: StayPill?,
    ext: ChinaTripExtData.Lodging? = null,
) {
    val colors = MiuixTheme.colorScheme
    val subLine = listOfNotNull(
        ext?.roomType?.trim()?.takeIf { it.isNotEmpty() },
        ext?.nearbyTransit?.trim()?.takeIf { it.isNotEmpty() },
    ).joinToString(" · ").takeIf { it.isNotBlank() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(colors.surfaceContainer)
            .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = kicker,
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = colors.onSurfaceVariantSummary,
            )
            Text(
                text = stay.name,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )
            if (subLine != null) {
                Text(
                    text = subLine,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        pill?.let {
            Text(
                text = it.text,
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                color = if (it.leaving) colors.onErrorContainer else colors.onPrimaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (it.leaving) colors.errorContainer else colors.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun LegPill(meters: Double) {
    val colors = MiuixTheme.colorScheme
    Box(Modifier.height(40.dp), contentAlignment = Alignment.CenterStart) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceContainerHigh)
                .heightIn(min = 28.dp)
                .padding(horizontal = 10.dp)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = ChinaIcons.Location,
                contentDescription = null,
                tint = colors.onSurfaceVariantActions,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = TripDates.distance(meters),
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceContainer,
            )
            Text(
                text = "直线距离",
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun StopCard(
    place: Location,
    visit: Visit?,
    ext: ChinaTripExtData.Location? = null,
) {
    val large = largeText()
    val colors = MiuixTheme.colorScheme
    val photo: @Composable (Modifier) -> Unit = { frame ->
        val url = place.images.firstOrNull { it.isPrimary }?.image?.takeIf { it.isNotBlank() }
            ?: place.images.firstOrNull()?.image?.takeIf { it.isNotBlank() }
        Box(frame) {
            if (url != null) {
                Image(
                    painter = rememberAsyncImagePainter(model = url, imageLoader = LocalImageLoader.current),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CollectionsLocationPlaceholder(icon = place.category?.icon, modifier = Modifier.fillMaxSize())
            }
        }
    }
    val text: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = place.name,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
            place.category?.let {
                Text(
                    text = "${it.icon} ${localizedCategoryDisplayName(it.displayName)}".trim(),
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            val scenicSummary = listOfNotNull(
                "需提前预约".takeIf { ext?.reservationRequired == true },
                ext?.openingHours?.trim()?.takeIf { it.isNotEmpty() },
                ext?.ticketPriceNote?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" · ").takeIf { it.isNotBlank() }
            if (scenicSummary != null) {
                Text(
                    text = scenicSummary,
                    style = MiuixTheme.textStyles.footnote2,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            place.description?.let(::plainText)?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = if (large) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            val time = visit?.let { clock(it.startDate, it.timezone.toZone(TimeZone.currentSystemDefault())) }
            val note = visit?.notes?.takeIf { it.isNotBlank() }
            if (time != null || note != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(top = 5.dp)) {
                    time?.let { TimeChip(it, colors.primaryContainer, colors.onPrimaryContainer) }
                    note?.let { Text(it, style = MiuixTheme.textStyles.body2, color = colors.onSurface) }
                }
            }
        }
    }
    if (large) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            photo(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)))
            text()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            photo(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)))
            Box(Modifier.weight(1f)) { text() }
        }
    }
}

@Composable
private fun NoteCard(note: Note, fill: Color, ink: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(fill)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            clock(note.date, TimeZone.currentSystemDefault())?.let {
                TimeChip(it, Color.White.copy(alpha = if (fill.luminance() > 0.5f) 0.6f else 0.12f), ink)
            }
            Text(
                text = note.name,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Bold,
                color = ink,
            )
        }
        note.content?.takeIf { it.isNotBlank() }?.let {
            CollectionsMarkdownText(
                markdown = it,
                style = MiuixTheme.textStyles.body2,
                color = ink.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun ListCard(list: Checklist) {
    val colors = MiuixTheme.colorScheme
    val done = list.items.count { it.isChecked }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = list.name,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.Bold,
            color = colors.onSurfaceContainer,
        )
        Text(
            text = if (list.items.isEmpty()) "暂无项目" else "已完成 $done / ${list.items.size}",
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun EmptyDayCard(actions: TripDayActions) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surfaceContainer)
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "暂无计划",
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.Bold,
            color = colors.onSurfaceContainer,
        )
        Text(
            text = "自由活动日，也可以添加地点、笔记或清单。",
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 10.dp),
        ) {
            TextButton(
                text = "添加",
                onClick = actions.onAdd,
                minHeight = 38.dp,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            TextButton(
                text = "探索周边",
                onClick = actions.onFindNearby,
                minHeight = 38.dp,
            )
        }
    }
}

@Composable
private fun TimeChip(text: String, fill: Color, ink: Color) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.Bold,
        color = ink,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fill)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun noteTone(tone: Int): Pair<Color, Color> {
    val colors = MiuixTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    return when (tone) {
        0 -> if (dark) Color(0xFF6B3B12) to Color(0xFFFFDCC2) else Color(0xFFFFDCC2) to Color(0xFF2E1500)
        1 -> colors.tertiaryContainer to colors.onTertiaryContainer
        else -> colors.secondaryContainer to colors.onSecondaryContainer
    }
}

private fun plainText(markdown: String): String =
    parseMarkdown(markdown).mapNotNull { block ->
        when (block) {
            is MarkdownBlock.Paragraph -> block.spans.joinToString("") { it.text }
            is MarkdownBlock.ListItem -> block.spans.joinToString("") { it.text }
            MarkdownBlock.Rule -> null
        }
    }.joinToString(" ")

internal object TripDates {
    fun weekday(date: LocalDate, short: Boolean): String {
        val name = when (date.dayOfWeek.ordinal) {
            0 -> "周一"; 1 -> "周二"; 2 -> "周三"; 3 -> "周四"
            4 -> "周五"; 5 -> "周六"; else -> "周日"
        }
        return if (short) name.take(3) else name
    }

    fun month(date: LocalDate, short: Boolean): String {
        val name = when (date.month.ordinal) {
            0 -> "1月"; 1 -> "2月"; 2 -> "3月"; 3 -> "4月"; 4 -> "5月"; 5 -> "6月"
            6 -> "7月"; 7 -> "8月"; 8 -> "9月"; 9 -> "10月"; 10 -> "11月"; else -> "12月"
        }
        return if (short) name.take(3) else name
    }

    fun distance(meters: Double): String = when {
        meters < 1_000 -> "${(meters / 10).roundToInt() * 10} 米"
        meters < 10_000 -> "${(meters / 100).roundToInt() / 10.0} 公里"
        else -> "${(meters / 1_000).roundToInt()} 公里"
    }

    fun duration(minutes: Long): String {
        if (minutes < 60) return "${minutes.coerceAtLeast(1)} 分钟"
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0L) "$h 小时" else "$h 小时 $m 分钟"
    }

    @OptIn(ExperimentalTime::class)
    fun journeyHeader(journey: Transportation): String {
        val parts = mutableListOf(typeName(journey.type))
        val from = journey.date?.let { runCatching { Instant.parse(it) }.getOrNull() }
        val to = journey.endDate?.let { runCatching { Instant.parse(it) }.getOrNull() }
        if (from != null && to != null && to > from) parts += duration((to - from).inWholeMinutes)
        journey.distance?.toDoubleOrNull()?.takeIf { it > 0 }?.let { parts += distance(it * 1_000) }
        return parts.joinToString(" · ")
    }

    fun typeName(type: String): String = when (type.lowercase()) {
        "plane", "flight", "airplane" -> "飞机"
        "train" -> "火车"
        "bus" -> "巴士"
        "boat", "ship", "ferry" -> "船"
        "bicycle", "bike" -> "骑行"
        "motorcycle" -> "摩托车"
        "taxi" -> "出租车"
        "subway", "metro" -> "地铁"
        "walking", "walk" -> "步行"
        "car", "automobile" -> "汽车"
        else -> type.replaceFirstChar { it.uppercase() }
    }

    fun icon(type: String): ImageVector = when (type.lowercase()) {
        "plane", "flight", "train", "bus", "boat", "ferry", "bike", "bicycle", "walking", "walk" -> ChinaIcons.World
        else -> ChinaIcons.Location
    }
}

internal fun addLabel(day: ItineraryDay?): String =
    day?.let { "${TripDates.weekday(it.date, short = false)} ${it.date.dayOfMonth} 日" } ?: "整趟行程"
