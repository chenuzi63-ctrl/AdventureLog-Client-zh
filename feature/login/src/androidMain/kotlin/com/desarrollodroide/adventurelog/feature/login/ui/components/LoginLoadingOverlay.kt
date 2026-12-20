package com.desarrollodroide.adventurelog.feature.login.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 纯 Miuix 0.9.4 加载遮罩，替代旧版 Material 3 `LoadingDialog`，在登录或校验验证码时展示。
 */
@Composable
internal fun LoginLoadingOverlay(
    visible: Boolean,
    message: String = "正在登录…",
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.windowDimming)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            cornerRadius = 22.dp,
            insideMargin = PaddingValues(horizontal = 30.dp, vertical = 22.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    size = 34.dp,
                    strokeWidth = 3.5.dp,
                )
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = message,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                    )
                }
            }
        }
    }
}
