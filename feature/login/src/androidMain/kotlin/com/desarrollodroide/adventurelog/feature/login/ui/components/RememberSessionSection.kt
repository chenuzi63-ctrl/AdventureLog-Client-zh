package com.desarrollodroide.adventurelog.feature.login.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.jetbrains.compose.ui.tooling.preview.Preview
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun RememberSessionSection(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    // 整行作为无障碍与点击热区，保证 >=48dp 触控高度。
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            state = ToggleableState(checked),
            onClick = null,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "记住登录状态",
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
        )
    }
}

@Preview
@Composable
private fun RememberSessionSectionPreview() {
    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface {
            Column(modifier = Modifier.padding(16.dp)) {
                RememberSessionSection(checked = false, onCheckedChange = {})
                Spacer(modifier = Modifier.height(12.dp))
                RememberSessionSection(checked = true, onCheckedChange = {})
            }
        }
    }
}
