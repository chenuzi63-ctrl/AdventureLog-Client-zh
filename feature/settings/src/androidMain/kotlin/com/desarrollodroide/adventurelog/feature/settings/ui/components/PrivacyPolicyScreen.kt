package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.runtime.Composable
import com.desarrollodroide.adventurelog.core.constants.ThemeMode

/** 打开隐私政策标签页；可在页内切换至使用条款。 */
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    themeMode: ThemeMode = ThemeMode.AUTO,
    useDynamicColors: Boolean = false,
) = LegalScreen(
    initial = LegalDoc.PRIVACY,
    onBack = onBack,
    themeMode = themeMode,
    useDynamicColors = useDynamicColors,
)
