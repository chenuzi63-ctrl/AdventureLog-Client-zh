package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.utils.RemovePlatformDialogDefaultEffects
import top.yukonga.miuix.kmp.utils.WindowNavigationEventScope
import top.yukonga.miuix.kmp.utils.platformDialogProperties

/**
 * Hosts a Miuix dialog in an independent, full-screen transparent [Dialog].
 *
 * Unlike an overlay rendered by a screen's scaffold, both the dimming layer and the dialog are above
 * the main shell's floating bottom bar and FAB. The host remains mounted until the Miuix dismiss
 * animation finishes, preserving outside-tap dismissal and system back handling.
 */
@Composable
fun TopLevelDialog(
    show: Boolean,
    modifier: Modifier = Modifier,
    title: String? = null,
    titleColor: Color = DialogDefaults.titleColor(),
    summary: String? = null,
    summaryColor: Color = DialogDefaults.summaryColor(),
    backgroundColor: Color = DialogDefaults.backgroundColor(),
    enableWindowDim: Boolean = true,
    onDismissRequest: (() -> Unit)? = null,
    onDismissFinished: (() -> Unit)? = null,
    outsideMargin: DpSize = DialogDefaults.outsideMargin,
    insideMargin: DpSize = DialogDefaults.insideMargin,
    defaultWindowInsetsPadding: Boolean = true,
    maxWidth: Dp = DialogDefaults.MaxWidth,
    largeScreen: Boolean? = null,
    cornerRadius: Dp? = null,
    content: @Composable () -> Unit,
) {
    var hostMounted by remember { mutableStateOf(show) }
    var showDialog by remember { mutableStateOf(false) }

    LaunchedEffect(show, hostMounted) {
        if (show) {
            if (hostMounted) {
                showDialog = true
            } else {
                // First compose the window with a hidden dialog so its enter animation always runs.
                hostMounted = true
            }
        } else {
            showDialog = false
        }
    }

    if (!hostMounted) return

    Dialog(
        onDismissRequest = { onDismissRequest?.invoke() },
        properties = platformDialogProperties(),
    ) {
        RemovePlatformDialogDefaultEffects()
        WindowNavigationEventScope {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) {
                OverlayDialog(
                    show = showDialog,
                    modifier = modifier,
                    title = title,
                    titleColor = titleColor,
                    summary = summary,
                    summaryColor = summaryColor,
                    backgroundColor = backgroundColor,
                    enableWindowDim = enableWindowDim,
                    onDismissRequest = onDismissRequest,
                    onDismissFinished = {
                        onDismissFinished?.invoke()
                        if (!show) {
                            hostMounted = false
                        }
                    },
                    outsideMargin = outsideMargin,
                    insideMargin = insideMargin,
                    defaultWindowInsetsPadding = defaultWindowInsetsPadding,
                    renderInRootScaffold = false,
                    maxWidth = maxWidth,
                    largeScreen = largeScreen,
                    cornerRadius = cornerRadius,
                    content = content,
                )
            }
        }
    }
}
