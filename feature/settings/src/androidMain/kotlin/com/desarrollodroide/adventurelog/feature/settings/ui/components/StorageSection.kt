package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.MediaUsage
import com.desarrollodroide.adventurelog.core.model.formatBytes
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.StorageSectionState
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun StorageSection(
    state: StorageSectionState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSection(title = "媒体存储", modifier = modifier) {
        val usage = state.usage
        when {
            state.isLoading && usage == null -> Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(size = 26.dp, strokeWidth = 2.5.dp)
            }

            usage == null -> ArrowPreference(
                title = "无法获取存储空间信息",
                summary = localizeSettingsMessage(state.error).ifBlank { "点击重试获取存储用量" },
                startAction = {
                    SettingsIconBadge(
                        icon = ChinaIcons.UploadCloud,
                        tint = MiuixTheme.colorScheme.error,
                    )
                },
                endActions = {
                    Text(
                        text = "重试",
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = MiuixTheme.colorScheme.primary,
                    )
                },
                onClick = onRetry,
            )

            else -> UsageBody(usage)
        }
    }
}

@Composable
private fun UsageBody(usage: MediaUsage) {
    val colors = MiuixTheme.colorScheme
    val slices = listOf(
        Slice("图片", usage.imagesBytes, usage.imagesFiles, colors.primary),
        Slice("附件", usage.attachmentsBytes, usage.attachmentsFiles, Color(0xFF00B8A9)),
        Slice("头像", usage.profilePicsBytes, usage.profilePicsFiles, Color(0xFFFF9800)),
    )
    val limit = usage.limitBytes
    val scale = (limit ?: usage.totalBytes).coerceAtLeast(1L)

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Text(
            text = formatBytes(usage.totalBytes),
            style = MiuixTheme.textStyles.title2,
            fontWeight = FontWeight.Bold,
            color = colors.onSurfaceContainer,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = buildString {
                append(if (limit == null) "已用（无配额限制）" else "/ ${formatBytes(limit)} 已用")
                append(" · ")
                append(grouped(usage.totalFiles))
                append(" 个文件")
            },
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            slices.filter { it.bytes > 0 }.forEach { slice ->
                val fraction = (slice.bytes.toFloat() / scale.toFloat()).coerceAtLeast(0.02f)
                Box(
                    modifier = Modifier
                        .weight(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(slice.color),
                )
            }
            val used = slices.sumOf { it.bytes }
            if (used < scale) {
                Box(
                    modifier = Modifier
                        .weight((scale - used).toFloat() / scale.toFloat())
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.secondaryContainer),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        slices.forEach { LegendRow(it) }
    }
}

private data class Slice(val label: String, val bytes: Long, val files: Int, val color: Color)

@Composable
private fun LegendRow(slice: Slice) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(slice.color),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = slice.label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${formatBytes(slice.bytes)} · ${grouped(slice.files)} 个",
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

private fun grouped(value: Int): String =
    value.toString().reversed().chunked(3).joinToString(",").reversed()
