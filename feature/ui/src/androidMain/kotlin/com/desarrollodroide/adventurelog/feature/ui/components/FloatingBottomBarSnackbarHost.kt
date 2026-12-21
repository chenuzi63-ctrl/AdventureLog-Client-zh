package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState

/**
 * Shows Miuix snackbars above the system navigation inset, IME and optional floating bottom bar.
 * Miuix wraps messages over two lines and ellipsizes overflow, keeping long feedback on screen.
 */
@Composable
fun FloatingBottomBarSnackbarHost(
    state: SnackbarHostState,
    modifier: Modifier = Modifier,
    bottomBarClearance: Dp = 96.dp,
) {
    SnackbarHost(
        state = state,
        modifier = modifier
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = bottomBarClearance),
    )
}
