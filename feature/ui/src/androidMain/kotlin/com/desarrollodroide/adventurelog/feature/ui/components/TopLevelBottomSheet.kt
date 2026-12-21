package com.desarrollodroide.adventurelog.feature.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.utils.RemovePlatformDialogDefaultEffects
import top.yukonga.miuix.kmp.utils.WindowNavigationEventScope
import top.yukonga.miuix.kmp.utils.platformDialogProperties

/**
 * Hosts a Miuix bottom sheet in an independent, full-screen transparent [Dialog].
 *
 * Unlike an overlay rendered by a screen's scaffold, both the dimming layer and the sheet are above
 * the main shell's floating bottom bar and FAB. The dialog stays mounted until the Miuix dismiss
 * animation finishes, preserving swipe-to-dismiss, outside-tap dismissal and system back handling.
 * Content keeps its own [androidx.compose.foundation.verticalScroll] or bounded lazy list; this
 * host applies the navigation-bar inset exactly once around that content.
 */
@Composable
fun TopLevelBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    startAction: @Composable (() -> Unit)? = null,
    endAction: @Composable (() -> Unit)? = null,
    insideMargin: DpSize = BottomSheetDefaults.insideMargin,
    /** Called once the Miuix dismiss animation has finished and before the host unmounts. */
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var hostMounted by remember { mutableStateOf(show) }
    var showSheet by remember { mutableStateOf(false) }

    LaunchedEffect(show, hostMounted) {
        if (show) {
            if (hostMounted) {
                showSheet = true
            } else {
                // First compose the dialog with a hidden sheet so its enter animation always runs.
                hostMounted = true
            }
        } else {
            showSheet = false
        }
    }

    if (!hostMounted) return

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = platformDialogProperties(),
    ) {
        RemovePlatformDialogDefaultEffects()
        WindowNavigationEventScope {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) {
                OverlayBottomSheet(
                    show = showSheet,
                    modifier = modifier,
                    title = title,
                    startAction = startAction,
                    endAction = endAction,
                    onDismissRequest = onDismissRequest,
                    onDismissFinished = {
                        onDismissFinished?.invoke()
                        if (!show) {
                            hostMounted = false
                        }
                    },
                    insideMargin = insideMargin,
                    renderInRootScaffold = false,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding(),
                    ) {
                        content()
                    }
                }
            }
        }
    }
}
