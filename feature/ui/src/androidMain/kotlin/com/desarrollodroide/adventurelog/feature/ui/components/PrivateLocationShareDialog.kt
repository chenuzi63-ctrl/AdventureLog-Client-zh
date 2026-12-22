package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton

/**
 * 私密地点分享二维码二次确认弹窗（纯 Miuix 0.9.4 [TopLevelDialog]）。
 *
 * 与行程分享确认保持一致：私密地点链接他人扫码会返回 404，默认推荐生成不含二维码的纯图文卡片。
 */
@Composable
fun PrivateLocationShareDialog(
    show: Boolean,
    onShareWithoutQr: () -> Unit,
    onShareWithQr: () -> Unit,
    onDismiss: () -> Unit,
) {
    TopLevelDialog(
        show = show,
        title = "当前地点为私密",
        summary = "当前地点为私密，他人扫码将无法打开网页。",
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextButton(
                text = "生成纯图文卡片（不含二维码，推荐）",
                onClick = onShareWithoutQr,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            TextButton(
                text = "仍附带链接二维码",
                onClick = onShareWithQr,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
