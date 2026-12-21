package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.EmailAddress
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.EmailsSectionState
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Email
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 登录安全与邮箱管理分组（纯 Miuix 0.9.4 实现）。
 */
@Composable
fun SignInGroup(
    hasPassword: Boolean,
    isChangingPassword: Boolean,
    onChangePassword: (current: String, new: String, onSuccess: () -> Unit) -> Unit,
    emails: EmailsSectionState,
    onAddEmail: (String) -> Unit,
    onVerifyEmail: (String) -> Unit,
    onSetPrimaryEmail: (String) -> Unit,
    onRemoveEmail: (String) -> Unit,
    onRetryEmails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var passwordDialogOpen by remember { mutableStateOf(false) }
    var addDialogOpen by remember { mutableStateOf(false) }
    var selectedEmailForActions by remember { mutableStateOf<EmailAddress?>(null) }
    var pendingRemoval by remember { mutableStateOf<String?>(null) }

    SettingsSection(
        title = "登录与邮箱",
        modifier = modifier,
        busy = emails.isBusy,
    ) {
        ArrowPreference(
            title = if (hasPassword) "修改密码" else "设置密码",
            summary = if (hasPassword) {
                "用于账号登录的密码"
            } else {
                "当前通过第三方身份登录，设置密码后也可直接使用密码登录"
            },
            startAction = { SettingsIconBadge(icon = ChinaIcons.Lock) },
            holdDownState = passwordDialogOpen,
            onClick = { passwordDialogOpen = true },
        )

        SettingsItemDivider()

        when {
            emails.isLoading && emails.addresses.isEmpty() -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(size = 24.dp, strokeWidth = 2.5.dp)
                }
            }

            emails.error != null && emails.addresses.isEmpty() -> {
                ArrowPreference(
                    title = "邮箱地址不可用",
                    summary = localizeSettingsMessage(emails.error),
                    startAction = {
                        SettingsIconBadge(
                            icon = MiuixIcons.Email,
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
                    onClick = onRetryEmails,
                )
            }

            else -> emails.addresses.forEachIndexed { index, address ->
                if (index > 0) SettingsItemDivider()
                val canRemove = !address.primary && emails.addresses.size > 1
                val canPromote = !address.primary && address.verified
                val canVerify = !address.verified
                val hasAction = canVerify || canPromote || canRemove
                EmailPreferenceRow(
                    address = address,
                    enabled = !emails.isBusy,
                    hasAction = hasAction,
                    isSelected = selectedEmailForActions?.email == address.email,
                    onClick = {
                        if (hasAction) selectedEmailForActions = address
                    },
                )
            }
        }

        SettingsItemDivider()

        ArrowPreference(
            title = "添加邮箱地址",
            startAction = { SettingsIconBadge(icon = ChinaIcons.Add) },
            enabled = !emails.isBusy,
            holdDownState = addDialogOpen,
            onClick = { addDialogOpen = true },
        )
    }

    ChangePasswordDialog(
        show = passwordDialogOpen,
        requiresCurrentPassword = hasPassword,
        isSaving = isChangingPassword,
        onDismiss = { passwordDialogOpen = false },
        onConfirm = { current, new ->
            onChangePassword(current, new) { passwordDialogOpen = false }
        },
    )

    AddEmailDialog(
        show = addDialogOpen,
        isSaving = emails.isBusy,
        onDismiss = { addDialogOpen = false },
        onConfirm = { address ->
            addDialogOpen = false
            onAddEmail(address)
        },
    )

    val activeEmail = selectedEmailForActions
    val canRemoveActive = activeEmail != null && !activeEmail.primary && emails.addresses.size > 1
    TopLevelDialog(
        show = activeEmail != null,
        title = activeEmail?.email ?: "邮箱操作",
        summary = "请选择要对该邮箱执行的操作",
        onDismissRequest = { selectedEmailForActions = null },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (activeEmail != null && !activeEmail.verified) {
                TextButton(
                    text = "发送验证邮件",
                    onClick = {
                        val target = activeEmail.email
                        selectedEmailForActions = null
                        onVerifyEmail(target)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
            if (activeEmail != null && !activeEmail.primary && activeEmail.verified) {
                TextButton(
                    text = "设为主要邮箱",
                    onClick = {
                        val target = activeEmail.email
                        selectedEmailForActions = null
                        onSetPrimaryEmail(target)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
            if (activeEmail != null && canRemoveActive) {
                TextButton(
                    text = "移除此邮箱",
                    onClick = {
                        val target = activeEmail.email
                        selectedEmailForActions = null
                        pendingRemoval = target
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(
                        textColor = MiuixTheme.colorScheme.error,
                    ),
                )
            }
            TextButton(
                text = "取消",
                onClick = { selectedEmailForActions = null },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    TopLevelDialog(
        show = pendingRemoval != null,
        title = "确定移除该邮箱地址吗？",
        summary = pendingRemoval?.let { "$it 将不再接收来自此服务器的邮件。" },
        onDismissRequest = { pendingRemoval = null },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { pendingRemoval = null },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "确认移除",
                onClick = {
                    val target = pendingRemoval
                    pendingRemoval = null
                    if (target != null) onRemoveEmail(target)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(
                    color = MiuixTheme.colorScheme.error,
                    textColor = MiuixTheme.colorScheme.onError,
                ),
            )
        }
    }
}

@Composable
private fun EmailPreferenceRow(
    address: EmailAddress,
    enabled: Boolean,
    hasAction: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val status = buildList {
        if (address.primary) add("主要")
        add(if (address.verified) "已验证" else "未验证")
    }.joinToString(" · ")

    val summaryColors = if (address.verified) {
        BasicComponentDefaults.summaryColor()
    } else {
        BasicComponentDefaults.summaryColor(color = MiuixTheme.colorScheme.error)
    }

    if (hasAction) {
        ArrowPreference(
            title = address.email,
            summary = status,
            summaryColor = summaryColors,
            startAction = { SettingsIconBadge(icon = MiuixIcons.Email) },
            endActions = {
                Text(
                    text = "管理",
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            },
            enabled = enabled,
            holdDownState = isSelected,
            onClick = onClick,
        )
    } else {
        BasicComponent(
            title = address.email,
            summary = status,
            summaryColor = summaryColors,
            startAction = { SettingsIconBadge(icon = MiuixIcons.Email) },
            enabled = enabled,
        )
    }
}

@Composable
private fun AddEmailDialog(
    show: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var address by remember { mutableStateOf("") }
    LaunchedEffect(show) {
        if (show) address = ""
    }
    val looksLikeAnAddress = address.contains('@') && address.substringAfter('@').contains('.')

    TopLevelDialog(
        show = show,
        title = "添加邮箱地址",
        summary = "添加后服务器将立即向该地址发送验证邮件。",
        onDismissRequest = { if (!isSaving) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            TextField(
                value = address,
                onValueChange = { address = it.trim() },
                label = "邮箱地址",
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = "添加",
                    onClick = { onConfirm(address) },
                    enabled = looksLikeAnAddress && !isSaving,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
