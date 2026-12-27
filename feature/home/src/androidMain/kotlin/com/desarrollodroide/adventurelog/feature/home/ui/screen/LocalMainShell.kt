package com.desarrollodroide.adventurelog.feature.home.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class LocalStorageState { Opening, Ready, Unavailable }

// No HomeViewModel here. Its lifecycle starts online session and dashboard requests.
@Composable
fun MainShell(storage: LocalStorageState) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().background(colors.surface).safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text("旅迹", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
        Text(
            text = when (storage) {
                LocalStorageState.Opening -> "正在打开本地记录…"
                LocalStorageState.Ready -> "还没有旅行记录"
                LocalStorageState.Unavailable -> "无法打开本地记录，请检查设备存储空间后重试"
            },
            color = colors.onSurfaceVariantSummary,
        )
    }
}
