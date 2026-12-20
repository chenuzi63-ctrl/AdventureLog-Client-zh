package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState

private val FloatingBottomBarClearance = 96.dp

/**
 * Shows Miuix snackbars above the system navigation inset and the shell's floating bottom bar/FAB.
 * Miuix wraps messages over two lines and ellipsizes overflow, keeping long feedback on screen.
 */
@Composable
fun FloatingBottomBarSnackbarHost(
    state: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        state = state,
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = FloatingBottomBarClearance),
    )
}
