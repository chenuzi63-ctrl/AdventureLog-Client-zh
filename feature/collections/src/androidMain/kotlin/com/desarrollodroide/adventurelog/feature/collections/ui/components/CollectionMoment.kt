package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.datetime.LocalDate
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 行程相对于今天的状态与倒计时。 */
data class CollectionMoment(val eyebrow: String?, val daysToGo: Int?)

private fun day(iso: String?): LocalDate? =
    iso?.substringBefore('T')?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/**
 * 计算行程详情头部状态标签（计划中 / 正在进行 / 已完成）。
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

/** 行程票根左侧大号数字与副标题。 */
data class TicketStub(val figure: String, val label: String)

/**
 * 行程票根核心数据：未出发倒计时、进行中第几天、已完成总天数或无日期时的地点数。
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

/** 紧凑单行中文日期跨度（同月合并月份，跨月收紧为 `12/31→1/3` 避免窄屏截断）。 */
fun arrowDates(start: String?, end: String?): String? {
    val from = day(start) ?: return null
    val to = day(end)
    return when {
        to == null || to == from -> stamp(from)
        to.monthNumber == from.monthNumber && to.year == from.year ->
            "${from.monthNumber}月${from.dayOfMonth}–${to.dayOfMonth}日"
        else -> "${from.monthNumber}/${from.dayOfMonth}→${to.monthNumber}/${to.dayOfMonth}"
    }
}

/**
 * 行程详情右下角悬浮新增菜单（纯 Miuix 0.9.4 [FloatingActionButton] + 胶囊弹出菜单）。
 */
@Composable
fun AddToCollectionMenu(
    onAddPlace: () -> Unit,
    onAddTransportation: () -> Unit,
    onAddLodging: () -> Unit,
    onAddNote: () -> Unit,
    onAddChecklist: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = ChinaIcons.Add,
    fromTrip: (() -> Unit)? = null,
    description: String = "添加到行程",
    scene: Any? = null,
) {
    key(scene) {
        var expanded by rememberSaveable { mutableStateOf(false) }
        BackHandler(expanded) { expanded = false }
        val colors = MiuixTheme.colorScheme
        val items: List<Triple<String, ImageVector, () -> Unit>> = listOfNotNull(
            fromTrip?.let { Triple("来自本次行程", ChinaIcons.Calendar, it) },
            Triple("地点", ChinaIcons.Location, onAddPlace),
            Triple("交通", ChinaIcons.World, onAddTransportation),
            Triple("住宿", ChinaIcons.Home, onAddLodging),
            Triple("笔记", ChinaIcons.Notes, onAddNote),
            Triple("清单", ChinaIcons.Tasks, onAddChecklist),
        )

        Column(
            modifier = modifier.padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items.forEach { (label, itemIcon, onClick) ->
                        Surface(
                            onClick = {
                                expanded = false
                                onClick()
                            },
                            shape = CircleShape,
                            color = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer,
                            shadowElevation = 4.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = itemIcon,
                                    contentDescription = null,
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    style = MiuixTheme.textStyles.body2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = { expanded = !expanded },
                containerColor = colors.primary,
                modifier = Modifier.semantics { contentDescription = description },
            ) {
                Icon(
                    imageVector = if (expanded) ChinaIcons.Close else icon,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
