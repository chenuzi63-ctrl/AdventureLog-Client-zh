package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * HyperOS 风格设置分组容器：顶部 `SmallTitle` + 中部 Miuix `Card` + 可选底部说明文案。
 */
@Composable
internal fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    busy: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SmallTitle(
                text = title,
                insideMargin = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
            )
            if (busy) {
                CircularProgressIndicator(
                    size = 16.dp,
                    strokeWidth = 2.dp,
                    modifier = Modifier.padding(end = 16.dp),
                )
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
        if (!caption.isNullOrBlank()) {
            Text(
                text = caption,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
            )
        }
    }
}

/**
 * HyperOS 设置项前置超椭圆图标徽标。
 */
@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color = MiuixTheme.colorScheme.primary,
    containerColor: Color = tint.copy(alpha = 0.14f),
) {
    Box(
        modifier = Modifier
            .padding(end = 4.dp)
            .size(32.dp)
            .squircleBackground(color = containerColor, cornerRadius = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * 分组卡片内设置项之间的细分割线。
 */
@Composable
internal fun SettingsItemDivider(insetStart: Dp = 56.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = insetStart, end = 16.dp),
        color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.45f),
    )
}

/**
 * 设置页顶部账号卡片（纯 Miuix `Card` 实现）。
 */
@Composable
internal fun SettingsAccountCard(
    user: UserDetails?,
    primaryEmail: String?,
    serverUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayName = listOfNotNull(
        user?.firstName?.takeIf { it.isNotBlank() },
        user?.lastName?.takeIf { it.isNotBlank() },
    ).joinToString(" ").ifBlank { user?.username.orEmpty() }

    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsUserAvatar(
                imageUrl = resolveSettingsProfilePic(user?.profilePic, serverUrl),
                initials = settingsInitialsOf(displayName, user?.username),
                size = 60.dp,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName.ifBlank { "已登录账号" },
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                user?.username?.takeIf { it.isNotBlank() }?.let { handle ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "@$handle",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val subtitle = primaryEmail?.takeIf { it.isNotBlank() } ?: serverUrl.takeIf { it.isNotBlank() }
                subtitle?.let { info ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = info,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .squircleBackground(
                        color = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f),
                        cornerRadius = 10.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ChinaIcons.Edit,
                    contentDescription = "编辑个人资料",
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun SettingsUserAvatar(
    imageUrl: String?,
    initials: String,
    size: Dp = 48.dp,
) {
    val imageLoader = LocalImageLoader.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageUrl.isNullOrBlank()) {
            Image(
                painter = rememberAsyncImagePainter(model = imageUrl, imageLoader = imageLoader),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
            )
        } else {
            Text(
                text = initials,
                style = if (size >= 56.dp) MiuixTheme.textStyles.title3 else MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.primary,
            )
        }
    }
}

internal fun resolveSettingsProfilePic(raw: String?, serverUrl: String): String? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (serverUrl.isBlank()) return null
    return serverUrl.trimEnd('/') + "/" + value.trimStart('/')
}

internal fun settingsInitialsOf(displayName: String, username: String?): String {
    val parts = displayName.split(' ').filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> username?.take(2)?.uppercase() ?: "旅"
    }
}

/**
 * 将底层仓库或网络层可能直接透传的英文错误提示兜底转换为简体中文，保证界面 100% 简体中文。
 */
internal fun localizeSettingsMessage(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return ""
    return when (text) {
        "Can't reach the server. Check your connection." -> "无法连接服务器，请检查网络连接。"
        "Could not update that, try again later" -> "更新失败，请稍后重试。"
        "You don't have permission to do that." -> "你没有执行此操作的权限。"
        "Session expired, please log in again",
        "Session expired. Please log in again.",
        -> "登录状态已过期，请重新登录。"
        "Failed to load user statistics. Please try again." -> "加载用户统计数据失败，请重试。"
        "offline" -> "当前处于离线状态，请检查网络。"
        else -> text
    }
}
