package com.desarrollodroide.adventurelog.feature.login.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.login.UNENCRYPTED_CONNECTION
import com.desarrollodroide.adventurelog.feature.login.isUnencrypted
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import isValidUrl
import org.jetbrains.compose.ui.tooling.preview.Preview
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

@Composable
fun ServerUrlTextField(
    serverUrl: String,
    serverErrorState: Boolean,
    onValueChange: (String) -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    LoginField(
        value = serverUrl,
        onValueChange = onValueChange,
        label = "服务器地址",
        icon = ChinaIcons.Link,
        isError = serverErrorState,
        errorText = "服务器地址格式无效",
        helperText = if (isUnencrypted(serverUrl)) UNENCRYPTED_CONNECTION else null,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.onFocusChanged { focusState ->
            if (isFocused && !focusState.isFocused && isValidUrl(serverUrl)) {
                onClick()
            }
            isFocused = focusState.isFocused
        },
    )
}

@Preview
@Composable
private fun ServerUrlTextFieldPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ServerUrlTextField(
                    serverUrl = "https://example-server.com",
                    serverErrorState = false,
                    onValueChange = {},
                    onClick = {},
                )
                ServerUrlTextField(
                    serverUrl = "invalid-url",
                    serverErrorState = true,
                    onValueChange = {},
                    onClick = {},
                )
            }
        }
    }
}
