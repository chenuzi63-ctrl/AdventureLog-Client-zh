package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.Attachment
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地点附件列表（纯 Miuix 0.9.4 分组卡片）。
 * 点击后通过鉴权客户端下载并交由系统应用打开。
 */
@Composable
fun AttachmentsSection(
    attachments: List<Attachment>,
    openingAttachmentId: String?,
    onOpenAttachment: (Attachment) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (attachments.isEmpty()) return
    val colors = MiuixTheme.colorScheme

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        attachments.forEachIndexed { index, attachment ->
            AttachmentRow(
                attachment = attachment,
                isOpening = openingAttachmentId == attachment.id,
                onClick = { onOpenAttachment(attachment) },
            )
            if (index < attachments.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 74.dp, end = 16.dp),
                    color = colors.dividerLine.copy(alpha = 0.45f),
                )
            }
        }
    }
}

@Composable
private fun AttachmentRow(
    attachment: Attachment,
    isOpening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !isOpening, role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExtensionBadge(attachment.extension)
        Text(
            text = attachment.name?.takeIf { it.isNotBlank() }
                ?: attachment.file.substringAfterLast('/'),
            style = MiuixTheme.textStyles.body1,
            color = colors.onSurfaceContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (isOpening) {
                CircularProgressIndicator(size = 20.dp, strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = ChinaIcons.ChevronForward,
                    contentDescription = "打开",
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** 文件扩展名超椭圆徽标。 */
@Composable
private fun ExtensionBadge(extension: String, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    val label = extension.trimStart('.').uppercase().take(4).ifBlank { "文件" }
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 40.dp)
            .squircleBackground(color = colors.primaryContainer, cornerRadius = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Bold,
            color = colors.onPrimaryContainer,
            maxLines = 1,
        )
    }
}
