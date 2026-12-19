package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.platform.PlatformBackHandler
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixDefaultKeyColor
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class LegalDoc { TERMS, PRIVACY }

/**
 * 使用条款与隐私政策页面（纯 Miuix 0.9.4 实现）。
 */
@Composable
fun LegalScreen(
    initial: LegalDoc,
    onBack: () -> Unit,
    themeMode: ThemeMode = ThemeMode.AUTO,
    useDynamicColors: Boolean = false,
) {
    PlatformBackHandler { onBack() }
    var doc by rememberSaveable { mutableStateOf(initial) }

    ChinaMiuixTheme(
        themeMode = themeMode,
        useDynamicColors = useDynamicColors,
        keyColor = if (useDynamicColors) null else ChinaMiuixDefaultKeyColor,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                SmallTopAppBar(
                    title = "条款与隐私",
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = ChinaIcons.Back,
                                contentDescription = "返回",
                                tint = MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    },
                )
            },
        ) { innerPadding ->
            ContentColumn(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(innerPadding)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                ) {
                    TabRowWithContour(
                        tabs = listOf("条款", "隐私"),
                        selectedTabIndex = if (doc == LegalDoc.TERMS) 0 else 1,
                        onTabSelected = { index ->
                            doc = if (index == 0) LegalDoc.TERMS else LegalDoc.PRIVACY
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(16.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(18.dp),
                    ) {
                        Text(
                            text = if (doc == LegalDoc.TERMS) TermsOfUse.title else PrivacyPolicy.title,
                            style = MiuixTheme.textStyles.title2,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (doc == LegalDoc.TERMS) TermsOfUse.annotated() else PrivacyPolicy.annotated(),
                            style = MiuixTheme.textStyles.paragraph,
                            color = MiuixTheme.colorScheme.onSurfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
