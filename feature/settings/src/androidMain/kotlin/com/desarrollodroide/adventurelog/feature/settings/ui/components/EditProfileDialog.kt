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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.ProfileForm
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 编辑个人资料弹窗（基于 Miuix 0.9.4 `TopLevelDialog`）。
 */
@Composable
fun EditProfileDialog(
    initial: ProfileForm,
    isSaving: Boolean,
    error: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (username: String, firstName: String, lastName: String) -> Unit,
    show: Boolean = true,
) {
    var username by remember { mutableStateOf(initial.username) }
    var firstName by remember { mutableStateOf(initial.firstName) }
    var lastName by remember { mutableStateOf(initial.lastName) }

    LaunchedEffect(show) {
        if (show) {
            username = initial.username
            firstName = initial.firstName
            lastName = initial.lastName
        }
    }

    val blankUsername = username.isBlank()
    val changed = username != initial.username ||
        firstName != initial.firstName ||
        lastName != initial.lastName

    TopLevelDialog(
        show = show,
        title = "编辑资料",
        summary = "其他用户可通过用户名搜索你的公开主页。",
        onDismissRequest = { if (!isSaving) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            if (!error.isNullOrBlank()) {
                Text(
                    text = localizeSettingsMessage(error),
                    color = MiuixTheme.colorScheme.error,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            TextField(
                value = username,
                onValueChange = { username = it },
                label = "用户名",
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = ChinaIcons.Contacts,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp).size(20.dp),
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            if (blankUsername) {
                Text(
                    text = "用户名不能为空。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            TextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = "名",
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            TextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = "姓",
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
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
                    text = if (isSaving) "保存中…" else "保存",
                    onClick = { onConfirm(username.trim(), firstName.trim(), lastName.trim()) },
                    enabled = changed && !blankUsername && !isSaving,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
