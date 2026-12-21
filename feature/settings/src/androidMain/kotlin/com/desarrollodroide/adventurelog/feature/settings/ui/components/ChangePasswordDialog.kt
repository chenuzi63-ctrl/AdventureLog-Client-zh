package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 修改/设置密码弹窗（基于 Miuix 0.9.4 `TopLevelDialog`）。
 */
@Composable
fun ChangePasswordDialog(
    requiresCurrentPassword: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (current: String, new: String) -> Unit,
    show: Boolean = true,
) {
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (show) {
            current = ""
            newPassword = ""
            confirmation = ""
            reveal = false
        }
    }

    val mismatch = confirmation.isNotEmpty() && confirmation != newPassword
    val canSubmit = newPassword.isNotEmpty() &&
        confirmation == newPassword &&
        (!requiresCurrentPassword || current.isNotEmpty()) &&
        !isSaving

    TopLevelDialog(
        show = show,
        title = if (requiresCurrentPassword) "修改密码" else "设置密码",
        summary = "设置完成后，下次登录请使用新密码。",
        onDismissRequest = { if (!isSaving) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            if (requiresCurrentPassword) {
                PasswordField(
                    value = current,
                    onValueChange = { current = it },
                    label = "当前密码",
                    reveal = reveal,
                    onToggleReveal = { reveal = !reveal },
                    imeAction = ImeAction.Next,
                )
                Spacer(Modifier.height(12.dp))
            }
            PasswordField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = "新密码",
                reveal = reveal,
                onToggleReveal = { reveal = !reveal },
                imeAction = ImeAction.Next,
            )
            Spacer(Modifier.height(12.dp))
            PasswordField(
                value = confirmation,
                onValueChange = { confirmation = it },
                label = "确认新密码",
                reveal = reveal,
                onToggleReveal = { reveal = !reveal },
                imeAction = ImeAction.Done,
            )
            if (mismatch) {
                Text(
                    text = "两次输入的密码不一致。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
            }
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
                    text = if (isSaving) "提交中…" else "确认修改",
                    onClick = { onConfirm(current, newPassword) },
                    enabled = canSubmit,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    reveal: Boolean,
    onToggleReveal: () -> Unit,
    imeAction: ImeAction,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
        ),
        visualTransformation = if (reveal) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(
                onClick = onToggleReveal,
                modifier = Modifier.padding(end = 6.dp),
            ) {
                Icon(
                    imageVector = if (reveal) ChinaIcons.Hide else ChinaIcons.Show,
                    contentDescription = if (reveal) "隐藏密码" else "显示密码",
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
