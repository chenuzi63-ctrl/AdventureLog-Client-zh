package com.desarrollodroide.adventurelog.feature.home.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.RemovePlatformDialogDefaultEffects
import top.yukonga.miuix.kmp.utils.WindowNavigationEventScope
import top.yukonga.miuix.kmp.utils.platformDialogProperties

/**
 * 右上角个人中心头像入口与纯 Miuix 0.9.4 底部抽屉（`ChinaMiuixTheme` + `OverlayBottomSheet` + `Card` +
 * `ArrowPreference` / `BasicComponent` + `ChinaIcons`）。
 *
 * 宿主壳层 `MainShell` 当前尚未切换至 Miuix `Scaffold`，因此点击头像时在独立透明全屏 `Dialog` 内挂起
 * Miuix `Scaffold`（携带 `MiuixPopupHost`）承载 `OverlayBottomSheet`，确保在任意页面内都具备完整的
 * HyperOS 弹性拉起、下滑关闭、背板调暗与系统返回手势体验。
 */
@Composable
fun ProfileMenu(
    user: UserDetails?,
    userName: String,
    serverUrl: String,
    onSettings: () -> Unit,
    onCalendar: () -> Unit,
    onUsers: () -> Unit = {},
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheetHostMounted by remember { mutableStateOf(false) }
    var sheetOpen by remember { mutableStateOf(false) }

    WithShellMiuixTheme {
        IconButton(
            onClick = {
                sheetHostMounted = true
                sheetOpen = true
            },
            modifier = modifier,
            cornerRadius = 20.dp,
            minWidth = 40.dp,
            minHeight = 40.dp,
        ) {
            ProfileAvatar(
                user = user,
                userName = userName,
                serverUrl = serverUrl,
                size = 34.dp,
            )
        }
    }

    if (sheetHostMounted) {
        fun closeAndRun(action: () -> Unit) {
            sheetOpen = false
            sheetHostMounted = false
            action()
        }

        Dialog(
            onDismissRequest = { sheetOpen = false },
            properties = platformDialogProperties(),
        ) {
            RemovePlatformDialogDefaultEffects()
            WindowNavigationEventScope {
                WithShellMiuixTheme {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        var showSheet by remember { mutableStateOf(false) }
                        LaunchedEffect(sheetOpen) {
                            showSheet = sheetOpen
                        }

                        OverlayBottomSheet(
                            show = showSheet,
                            title = "个人中心",
                            insideMargin = DpSize(16.dp, 0.dp),
                            onDismissRequest = { sheetOpen = false },
                            onDismissFinished = {
                                if (!sheetOpen) {
                                    sheetHostMounted = false
                                }
                            },
                            renderInRootScaffold = false,
                        ) {
                            ProfileSheetContent(
                                user = user,
                                userName = userName,
                                serverUrl = serverUrl,
                                onCalendar = { closeAndRun(onCalendar) },
                                onUsers = { closeAndRun(onUsers) },
                                onSettings = { closeAndRun(onSettings) },
                                onLogout = { closeAndRun(onLogout) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSheetContent(
    user: UserDetails?,
    userName: String,
    serverUrl: String,
    onCalendar: () -> Unit,
    onUsers: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProfileAccountCard(
            user = user,
            fallbackName = userName,
            serverUrl = serverUrl,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        ) {
            ArrowPreference(
                title = "日历",
                summary = "所有带日期的安排",
                startAction = {
                    ProfileIconBadge(
                        icon = ChinaIcons.Calendar,
                        tint = colors.primary,
                    )
                },
                onClick = onCalendar,
            )
            ProfileItemDivider()
            ArrowPreference(
                title = "旅伴",
                summary = "公开主页的旅伴",
                startAction = {
                    ProfileIconBadge(
                        icon = ChinaIcons.Community,
                        tint = colors.primary,
                    )
                },
                onClick = onUsers,
            )
            ProfileItemDivider()
            ArrowPreference(
                title = "设置",
                summary = "个人资料、登录与外观设置",
                startAction = {
                    ProfileIconBadge(
                        icon = ChinaIcons.Settings,
                        tint = colors.primary,
                    )
                },
                onClick = onSettings,
            )
            if (serverUrl.isNotBlank()) {
                ProfileItemDivider()
                BasicComponent(
                    title = "服务器",
                    summary = serverUrl,
                    startAction = {
                        ProfileIconBadge(
                            icon = ChinaIcons.UploadCloud,
                            tint = colors.onSurfaceVariantActions,
                            containerColor = colors.secondaryContainer,
                        )
                    },
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        ) {
            BasicComponent(
                title = "退出登录",
                titleColor = BasicComponentDefaults.titleColor(color = colors.error),
                summary = "清除当前设备登录凭证",
                startAction = {
                    ProfileIconBadge(
                        icon = ChinaIcons.Delete,
                        tint = colors.error,
                        containerColor = colors.error.copy(alpha = 0.14f),
                    )
                },
                onClick = onLogout,
                role = Role.Button,
            )
        }
    }
}

@Composable
private fun ProfileAccountCard(
    user: UserDetails?,
    fallbackName: String,
    serverUrl: String,
) {
    val colors = MiuixTheme.colorScheme
    val displayName = profileDisplayName(user, fallbackName)

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileAvatar(
                user = user,
                userName = displayName,
                serverUrl = serverUrl,
                size = 56.dp,
                softContainer = true,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName.ifBlank { "已登录账号" },
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                user?.username?.takeIf { it.isNotBlank() }?.let { handle ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "@$handle",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                user?.email?.takeIf { it.isNotBlank() }?.let { email ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = email,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileIconBadge(
    icon: ImageVector,
    tint: Color = MiuixTheme.colorScheme.primary,
    containerColor: Color = tint.copy(alpha = 0.14f),
) {
    Box(
        modifier = Modifier
            .padding(end = 4.dp)
            .size(34.dp)
            .squircleBackground(color = containerColor, cornerRadius = 10.dp),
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

@Composable
private fun ProfileItemDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp, end = 16.dp),
        color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.45f),
    )
}

@Composable
private fun ProfileAvatar(
    user: UserDetails?,
    userName: String,
    serverUrl: String,
    size: Dp,
    softContainer: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val picture = resolvePicture(user?.profilePic, serverUrl)
    val bgColor = if (softContainer) colors.primary.copy(alpha = 0.15f) else colors.primary
    val fgColor = if (softContainer) colors.primary else colors.onPrimary

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        if (picture != null) {
            Image(
                painter = rememberAsyncImagePainter(model = picture),
                contentDescription = "你的账号",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
            )
        } else {
            Text(
                text = profileInitials(userName, user?.username),
                style = if (size >= 52.dp) MiuixTheme.textStyles.title3 else MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Bold,
                color = fgColor,
            )
        }
    }
}

private fun profileDisplayName(user: UserDetails?, fallbackName: String): String {
    val full = listOfNotNull(
        user?.firstName?.takeIf { it.isNotBlank() },
        user?.lastName?.takeIf { it.isNotBlank() },
    ).joinToString(" ")
    return full.ifBlank { user?.username?.takeIf { it.isNotBlank() } ?: fallbackName }
}

private fun profileInitials(displayName: String, username: String?): String {
    val trimmed = displayName.trim()
    if (trimmed.isNotEmpty()) {
        val parts = trimmed.split(' ').filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            else -> parts[0].first().uppercase()
        }
    }
    return username?.trim()?.firstOrNull()?.uppercase() ?: "旅"
}

private fun resolvePicture(raw: String?, serverUrl: String): String? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (serverUrl.isBlank()) return null
    return serverUrl.trimEnd('/') + "/" + value.trimStart('/')
}
