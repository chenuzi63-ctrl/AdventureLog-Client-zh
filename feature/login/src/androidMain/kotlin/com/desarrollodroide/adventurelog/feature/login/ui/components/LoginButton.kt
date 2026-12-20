package com.desarrollodroide.adventurelog.feature.login.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.jetbrains.compose.ui.tooling.preview.Preview
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 登录页主操作按钮：Miuix 0.9.4 HyperOS 超椭圆主按钮。 */
@Composable
fun LoginButton(
    onClickLoginButton: () -> Unit,
    text: String = "登录",
    enabled: Boolean = true,
) {
    Button(
        onClick = onClickLoginButton,
        enabled = enabled,
        cornerRadius = 16.dp,
        minHeight = 54.dp,
        colors = ButtonDefaults.buttonColorsPrimary(),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) {
                MiuixTheme.colorScheme.onPrimary
            } else {
                MiuixTheme.colorScheme.disabledOnPrimaryButton
            },
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = ChinaIcons.Forward,
            contentDescription = null,
            tint = if (enabled) {
                MiuixTheme.colorScheme.onPrimary
            } else {
                MiuixTheme.colorScheme.disabledOnPrimaryButton
            },
            modifier = Modifier.size(18.dp),
        )
    }
}

@Preview
@Composable
private fun LoginButtonPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface {
            Column(modifier = Modifier.padding(16.dp)) {
                LoginButton(onClickLoginButton = {})
            }
        }
    }
}
