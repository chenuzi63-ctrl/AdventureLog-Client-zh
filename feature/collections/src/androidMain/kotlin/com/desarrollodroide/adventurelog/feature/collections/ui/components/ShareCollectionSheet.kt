package com.desarrollodroide.adventurelog.feature.collections.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.PublicUser
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 分享行程给旅伴底部弹窗（纯 Miuix 0.9.4 [OverlayBottomSheet]）。
 */
@Composable
fun ShareCollectionSheet(
    collectionName: String,
    state: ShareSheetState,
    onInvite: (PublicUser) -> Unit,
    onRevoke: (PublicUser) -> Unit,
    onUnshare: (PublicUser) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    show: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    OverlayBottomSheet(
        show = show,
        title = "分享给旅伴",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (collectionName.isNotBlank()) {
                Text(
                    text = collectionName,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            state.message?.let { message ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    cornerRadius = 14.dp,
                    colors = CardDefaults.defaultColors(
                        color = if (message.isError) colors.errorContainer else colors.secondaryContainer,
                        contentColor = if (message.isError) colors.onErrorContainer else colors.onSecondaryContainer,
                    ),
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = localizeCollectionMessage(message.text),
                        style = MiuixTheme.textStyles.body2,
                        color = if (message.isError) colors.onErrorContainer else colors.onSecondaryContainer,
                    )
                }
            }

            when {
                state.isLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(size = 28.dp)
                }

                state.error != null -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = localizeCollectionMessage(state.error),
                        style = MiuixTheme.textStyles.body2,
                        color = colors.error,
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = onRetry) {
                        Icon(
                            imageVector = ChinaIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = "重试", style = MiuixTheme.textStyles.button)
                    }
                }

                state.people.isEmpty() -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CollectionsIconBadge(
                        icon = ChinaIcons.Community,
                        size = 56.dp,
                        iconSize = 28.dp,
                        cornerRadius = 18.dp,
                    )
                    Text(
                        text = "此服务器上暂无其他公开主页的用户，因此暂时无人可分享。用户可以在各自的设置中将个人主页设为公开。",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                }

                else -> {
                    val shared = state.people.filter { it.uuid in state.sharedWith }
                    val invited = state.people.filter {
                        it.uuid in state.invitedThisVisit && it.uuid !in state.sharedWith
                    }
                    val rest = state.people - shared.toSet() - invited.toSet()

                    if (shared.isNotEmpty()) {
                        PeopleGroup("已分享给", shared, "移除", state.busyUuid, onUnshare)
                    }

                    if (invited.isNotEmpty()) {
                        PeopleGroup("刚刚已邀请", invited, "撤销邀请", state.busyUuid, onRevoke)
                    }

                    if (rest.isNotEmpty()) {
                        PeopleGroup(
                            title = if (shared.isEmpty() && invited.isEmpty()) "旅伴" else "邀请其他人",
                            people = rest,
                            actionLabel = "邀请",
                            busyUuid = state.busyUuid,
                            onAction = onInvite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeopleGroup(
    title: String,
    people: List<PublicUser>,
    actionLabel: String,
    busyUuid: String?,
    onAction: (PublicUser) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary,
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(0.dp),
        ) {
            Column {
                people.forEachIndexed { index, person ->
                    if (index > 0) {
                        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.4f))
                    }
                    PersonRow(
                        person = person,
                        actionLabel = actionLabel,
                        busy = busyUuid == person.uuid,
                        onAction = { onAction(person) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonRow(
    person: PublicUser,
    actionLabel: String,
    busy: Boolean,
    onAction: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = person.displayName.trim().firstOrNull()?.uppercase() ?: "?",
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSecondaryContainer,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.displayName,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "@${person.username}",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (busy) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(size = 24.dp)
            }
        } else {
            TextButton(
                text = actionLabel,
                onClick = onAction,
                minHeight = 36.dp,
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = if (actionLabel == "邀请") {
                    ButtonDefaults.textButtonColorsPrimary()
                } else {
                    ButtonDefaults.textButtonColors()
                },
            )
        }
    }
}
