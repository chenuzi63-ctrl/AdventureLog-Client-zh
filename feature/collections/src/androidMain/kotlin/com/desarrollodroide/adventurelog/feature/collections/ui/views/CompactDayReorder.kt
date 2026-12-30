package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.desarrollodroide.adventurelog.core.model.ItineraryItemKind
import com.desarrollodroide.adventurelog.feature.collections.ui.state.ItineraryDay
import com.desarrollodroide.adventurelog.feature.collections.ui.state.moveItineraryItem
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

class DayReorderActions(
    val draft: List<String>?,
    val onChange: (List<String>?) -> Unit,
    val onDone: (List<String>) -> Unit,
)

@Composable
internal fun DayReorderButtons(day: ItineraryDay, actions: DayReorderActions, isWorking: Boolean) {
    val draft = actions.draft
    val original = day.placements.map { it.id }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (draft == null) {
            TextButton(
                text = "排序",
                enabled = !isWorking,
                onClick = { actions.onChange(original) },
                minWidth = 60.dp,
                minHeight = 38.dp,
                insideMargin = PaddingValues(horizontal = 12.dp),
            )
        } else {
            TextButton(
                text = "取消",
                enabled = !isWorking,
                onClick = { actions.onChange(null) },
                minWidth = 60.dp,
                minHeight = 38.dp,
                insideMargin = PaddingValues(horizontal = 12.dp),
            )
            if (isWorking) {
                Box(Modifier.size(60.dp, 38.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(size = 20.dp)
                }
            } else {
                TextButton(
                    text = "完成",
                    onClick = {
                        if (draft == original) actions.onChange(null) else actions.onDone(draft)
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    minWidth = 60.dp,
                    minHeight = 38.dp,
                    insideMargin = PaddingValues(horizontal = 12.dp),
                )
            }
        }
    }
}

private val RowPitch = 58.dp

@Composable
internal fun CompactDayRows(
    day: ItineraryDay,
    draft: List<String>,
    onChange: (List<String>) -> Unit,
    isWorking: Boolean,
) {
    val entries = remember(day) { day.placements.associateBy { it.id } }
    val titles = remember(day) { day.items.associate { it.entryId to it.title } }
    Column {
        draft.forEachIndexed { index, id ->
            // Keep the handle's pointer coroutine alive as its row changes position.
            key(id) {
                val title = titles[id]?.takeIf { it.isNotBlank() } ?: "未命名项目"
                val kind = when (entries.getValue(id).kind) {
                    ItineraryItemKind.LOCATION, ItineraryItemKind.VISIT -> "地点"
                    ItineraryItemKind.TRANSPORTATION -> "交通"
                    ItineraryItemKind.LODGING -> "住宿"
                    ItineraryItemKind.NOTE -> "笔记"
                    ItineraryItemKind.CHECKLIST -> "清单"
                }
                CompactRow(
                    id = id,
                    title = title,
                    kind = kind,
                    index = index,
                    draft = draft,
                    onChange = onChange,
                    isWorking = isWorking,
                )
            }
        }
    }
}

@Composable
private fun CompactRow(
    id: String,
    title: String,
    kind: String,
    index: Int,
    draft: List<String>,
    onChange: (List<String>) -> Unit,
    isWorking: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    val latestDraft by rememberUpdatedState(draft)
    val latestChange by rememberUpdatedState(onChange)
    var dragging by remember { mutableStateOf(false) }
    var offset by remember { mutableFloatStateOf(0f) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RowPitch)
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = offset }
            .padding(vertical = 3.dp)
            .background(
                if (dragging) colors.primaryContainer else colors.surfaceContainerHigh,
                RoundedCornerShape(14.dp),
            )
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("${index + 1}", color = colors.primary, fontWeight = FontWeight.Bold)
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body1,
            color = colors.onSurfaceContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(text = kind, style = MiuixTheme.textStyles.footnote1, color = colors.onSurfaceVariantSummary)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .semantics {
                    contentDescription = "拖动调整$title 的顺序"
                    if (!isWorking) customActions = buildList {
                        if (index > 0) add(CustomAccessibilityAction("上移") {
                            onChange(draft.moveItineraryItem(index, index - 1))
                            true
                        })
                        if (index < draft.lastIndex) add(CustomAccessibilityAction("下移") {
                            onChange(draft.moveItineraryItem(index, index + 1))
                            true
                        })
                    }
                }
                .pointerInput(id, isWorking) {
                    if (isWorking) return@pointerInput
                    val pitch = RowPitch.roundToPx().toFloat()
                    var order = latestDraft
                    var position = 0
                    fun release() {
                        dragging = false
                        offset = 0f
                    }
                    detectDragGestures(
                        onDragStart = {
                            order = latestDraft
                            position = order.indexOf(id)
                            dragging = true
                        },
                        onDragEnd = { release() },
                        onDragCancel = { release() },
                    ) { change, delta ->
                        change.consume()
                        val y = (offset + delta.y).coerceIn(
                            -position * pitch, (order.lastIndex - position) * pitch,
                        )
                        // Subtract the distance moved by layout so the card stays under the finger.
                        val steps = (y / pitch).toInt()
                        offset = y - steps * pitch
                        if (steps != 0) {
                            order = order.moveItineraryItem(position, position + steps)
                            position += steps
                            latestChange(order)
                        }
                    }
                },
        ) {
            Text("≡", fontSize = 26.sp, color = colors.onSurfaceVariantActions)
        }
    }
}
