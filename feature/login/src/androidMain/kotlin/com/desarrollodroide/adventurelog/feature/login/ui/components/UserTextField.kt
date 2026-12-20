package com.desarrollodroide.adventurelog.feature.login.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.jetbrains.compose.ui.tooling.preview.Preview
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

@Composable
fun UserTextField(
    user: String,
    userError: Boolean,
    onUserChange: (String) -> Unit
) {
    LoginField(
        value = user,
        onValueChange = onUserChange,
        label = "用户名",
        icon = ChinaIcons.Contacts,
        isError = userError,
        errorText = "请输入用户名",
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
    )
}

@Preview
@Composable
private fun UserTextFieldPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                UserTextField(user = "traveler@example.com", userError = false, onUserChange = {})
                UserTextField(user = "", userError = true, onUserChange = {})
            }
        }
    }
}
