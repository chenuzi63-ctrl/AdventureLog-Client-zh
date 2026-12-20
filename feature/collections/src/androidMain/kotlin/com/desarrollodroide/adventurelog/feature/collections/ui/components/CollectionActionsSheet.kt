package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.File
import top.yukonga.miuix.kmp.icon.extended.FileDownloads
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 行程操作底部面板（纯 Miuix 0.9.4 [OverlayBottomSheet] + 分组 [Card]）。
 */
@Composable
fun CollectionActionsSheet(
    collection: UltraSlimCollection,
    busyLabel: String?,
    isOwner: Boolean = true,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onShareWithPeople: () -> Unit,
    onArchive: () -> Unit,
    onDownloadPdf: () -> Unit,
    onExportZip: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    show: Boolean = true,
) {
    val reach = buildList {
        add(SheetAction(ChinaIcons.Info, "打开行程", onOpen))
        if (isOwner) {
            add(SheetAction(ChinaIcons.Edit, "编辑行程", onEdit))
            add(SheetAction(ChinaIcons.Community, "分享给旅伴", onShareWithPeople))
        }
        add(SheetAction(ChinaIcons.Share, "对外分享", onShare))
    }
    val copies = buildList {
        if (isOwner) add(SheetAction(ChinaIcons.Copy, "复制", onDuplicate))
        add(SheetAction(MiuixIcons.File, "导出 PDF", onDownloadPdf))
        if (isOwner) {
            add(SheetAction(MiuixIcons.FileDownloads, "导出 ZIP", onExportZip))
            add(
                SheetAction(
                    icon = if (collection.isArchived) ChinaIcons.Folder else ChinaIcons.FolderFill,
                    label = if (collection.isArchived) "取消归档" else "归档",
                    onClick = onArchive,
                ),
            )
        }
    }

    OverlayBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SheetHeader(collection)

            if (busyLabel != null) {
                BusyRow(localizeCollectionMessage(busyLabel))
            }

            if (!isOwner) {
                Text(
                    text = "已共享给你。只有创建者可以修改、分享或删除。",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            ActionGroup(reach)
            ActionGroup(copies)
            if (isOwner) {
                ActionGroup(listOf(SheetAction(ChinaIcons.Delete, "删除", onDelete, destructive = true)))
            }
        }
    }
}

private class SheetAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
)

@Composable
private fun SheetHeader(collection: UltraSlimCollection) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .squircleBackground(color = colors.primaryContainer, cornerRadius = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = collection.name.trim().firstOrNull()?.uppercase() ?: "?",
                style = AdventureType.display(24.sp),
                color = colors.onPrimaryContainer,
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = collection.name,
                style = AdventureType.display(28.sp).copy(lineHeight = 34.sp),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${collection.adventureCount} 个地点",
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun BusyRow(label: String) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(
            color = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
        ),
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(size = 22.dp)
            Text(
                text = label,
                style = MiuixTheme.textStyles.body2,
                color = colors.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun ActionGroup(actions: List<SheetAction>) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        Column {
            actions.forEachIndexed { index, action ->
                if (index > 0) {
                    HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                }
                ActionRow(action)
            }
        }
    }
}

@Composable
private fun ActionRow(action: SheetAction) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = action.onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CollectionsIconBadge(
            icon = action.icon,
            size = 36.dp,
            iconSize = 19.dp,
            cornerRadius = 10.dp,
            tint = if (action.destructive) colors.error else colors.primary,
            containerColor = if (action.destructive) colors.errorContainer.copy(alpha = 0.55f) else colors.primaryContainer.copy(alpha = 0.55f),
        )
        Text(
            text = action.label,
            style = MiuixTheme.textStyles.body1,
            fontWeight = FontWeight.Medium,
            color = if (action.destructive) colors.error else colors.onSurfaceContainer,
        )
    }
}
