package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.runtime.Composable
import com.desarrollodroide.adventurelog.core.constants.ThemeMode

/** 打开使用条款标签页；可在页内切换至隐私政策。 */
@Composable
fun TermsOfUseScreen(
    onBack: () -> Unit,
    themeMode: ThemeMode = ThemeMode.AUTO,
    useDynamicColors: Boolean = false,
) = LegalScreen(
    initial = LegalDoc.TERMS,
    onBack = onBack,
    themeMode = themeMode,
    useDynamicColors = useDynamicColors,
)
