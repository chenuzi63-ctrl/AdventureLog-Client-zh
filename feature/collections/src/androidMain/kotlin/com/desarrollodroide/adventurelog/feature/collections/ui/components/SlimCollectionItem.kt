package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.core.model.TripStatus
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val PhotoWidth = 112.dp

private fun dayMonth(date: String?): Pair<Int, Int>? {
    val parts = date?.substringBefore('T')?.split("-")?.takeIf { it.size == 3 } ?: return null
    val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    return day to month
}

/** 紧凑中文日期区间（例如 `9月5–9日`、跨月收紧为 `12/31–1/3` 避免卡片窄列截断）。 */
fun ticketDateRange(start: String?, end: String?): String? {
    val (fromDay, fromMonth) = dayMonth(start) ?: return null
    val to = dayMonth(end)
    return when {
        to == null || (to.first == fromDay && to.second == fromMonth) -> "${fromMonth}月${fromDay}日"
        to.second == fromMonth -> "${fromMonth}月${fromDay}–${to.first}日"
        else -> "$fromMonth/$fromDay–${to.second}/${to.first}"
    }
}

/** 票根角标文案。 */
fun collectionBadge(collection: UltraSlimCollection): String? = when {
    collection.isArchived -> "已归档"
    collection.status == TripStatus.IN_PROGRESS -> "进行中"
    collection.status == TripStatus.UPCOMING -> when (val days = collection.daysUntilStart) {
        null -> "计划中"
        0 -> "今天"
        1 -> "明天"
        else -> "$days 天后"
    }
    else -> null
}

/**
 * 行程列表票根式卡片（纯 Miuix 0.9.4 实现，保留左封面 + 虚线撕口 + 中文标题行高与紧凑日期排版）。
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SlimCollectionItem(
    collection: UltraSlimCollection,
    onClick: () -> Unit,
    onEditCollection: () -> Unit = {},
    onDeleteCollection: () -> Unit = {},
    onShareCollection: () -> Unit = {},
    onShareWithPeople: () -> Unit = {},
    onDuplicateCollection: () -> Unit = {},
    onArchiveCollection: () -> Unit = {},
    onDownloadPdf: () -> Unit = {},
    onExportZip: () -> Unit = {},
    busyLabel: String? = null,
    isOwner: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme
    val dash = colors.dividerLine

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed) 14.dp else 22.dp, label = "ticketCorner")
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, label = "ticketScale")

    Surface(
        shape = RoundedCornerShape(corner),
        color = colors.surfaceContainer,
        contentColor = colors.onSurfaceContainer,
        border = BorderStroke(1.dp, colors.dividerLine.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Box(
            Modifier
                .heightIn(min = 120.dp)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClick = onClick,
                    onLongClick = { showMenu = true },
                ),
        ) {
            Box(Modifier.matchParentSize()) {
                CollectionPhoto(collection, Modifier.width(PhotoWidth).fillMaxHeight())
                Box(
                    Modifier
                        .fillMaxHeight()
                        .padding(start = PhotoWidth, top = 12.dp, bottom = 12.dp)
                        .width(2.dp)
                        .drawBehind {
                            drawLine(
                                dash,
                                Offset(size.width / 2, 0f),
                                Offset(size.width / 2, size.height),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                            )
                        },
                )
            }
            Column(
                modifier = Modifier
                    .padding(start = PhotoWidth + 2.dp + 16.dp, top = 12.dp, bottom = 12.dp)
                    .heightIn(min = 96.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlowRow(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = collection.name,
                            style = AdventureType.display(26.sp).copy(lineHeight = 34.sp),
                            color = colors.onSurfaceContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        collectionBadge(collection)?.let { TicketBadge(it, highlighted = it != "已归档") }
                    }
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = ChinaIcons.More,
                            contentDescription = "更多选项",
                            tint = colors.onSurfaceVariantActions,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(top = 8.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ticketDateRange(collection.startDate, collection.endDate)?.let { dates ->
                        TicketStubField("日期", dates, Modifier.weight(1f))
                    }
                    TicketStubField("地点", collection.adventureCount.toString(), Modifier.widthIn(min = 44.dp))
                }
            }
        }
    }

    CollectionActionsSheet(
        show = showMenu,
        collection = collection,
        busyLabel = busyLabel,
        isOwner = isOwner,
        onDismiss = { showMenu = false },
        onOpen = { showMenu = false; onClick() },
        onEdit = { showMenu = false; onEditCollection() },
        onShare = { showMenu = false; onShareCollection() },
        onShareWithPeople = { showMenu = false; onShareWithPeople() },
        onArchive = { showMenu = false; onArchiveCollection() },
        onDownloadPdf = { showMenu = false; onDownloadPdf() },
        onExportZip = { showMenu = false; onExportZip() },
        onDuplicate = { showMenu = false; onDuplicateCollection() },
        onDelete = { showMenu = false; onDeleteCollection() },
    )
}

@Composable
private fun CollectionPhoto(collection: UltraSlimCollection, modifier: Modifier) {
    val image = collection.featuredImage?.takeIf { it.isNotBlank() }
    Box(modifier) {
        if (image != null) {
            Image(
                painter = rememberAsyncImagePainter(model = image, imageLoader = LocalImageLoader.current),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CollectionsLocationPlaceholder(icon = null, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun TicketBadge(text: String, highlighted: Boolean) {
    val colors = MiuixTheme.colorScheme
    Text(
        text = text,
        color = if (highlighted) colors.onPrimaryContainer else colors.onSurfaceVariantSummary,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        maxLines = 1,
        modifier = Modifier
            .squircleClip(8.dp)
            .squircleBackground(
                color = if (highlighted) colors.primaryContainer else colors.surfaceContainerHigh,
                cornerRadius = 8.dp,
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun TicketStubField(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Column(modifier) {
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = colors.onSurfaceVariantSummary,
        )
        Text(
            text = value,
            style = AdventureType.display(16.sp).copy(lineHeight = 21.sp),
            color = colors.onSurfaceContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
