package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.model.preview.PreviewData
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 所属行程芯片组（纯 Miuix 0.9.4 超椭圆芯片）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollectionsSection(
    collections: List<UltraSlimCollection>,
    onCollectionClick: (UltraSlimCollection) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            collections.forEach { collection ->
                Row(
                    modifier = Modifier
                        .squircleClip(14.dp)
                        .squircleBackground(color = colors.surfaceContainer, cornerRadius = 14.dp)
                        .squircleBorder(
                            width = 1.dp,
                            color = colors.dividerLine.copy(alpha = 0.55f),
                            cornerRadius = 14.dp,
                        )
                        .clickable(role = Role.Button) { onCollectionClick(collection) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Folder,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = collection.name,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@org.jetbrains.compose.ui.tooling.preview.Preview
@Composable
private fun CollectionsSectionPreview() {
    val mockCollections = PreviewData.sampleUltraSlimCollections.take(3)

    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface(
            color = MiuixTheme.colorScheme.surface,
            modifier = Modifier.padding(16.dp),
        ) {
            CollectionsSection(
                collections = mockCollections,
                onCollectionClick = {},
            )
        }
    }
}

@org.jetbrains.compose.ui.tooling.preview.Preview
@Composable
private fun CollectionsSectionSinglePreview() {
    val mockCollections = listOf(PreviewData.sampleUltraSlimCollections[3])

    ChinaMiuixTheme(colorSchemeMode = ColorSchemeMode.Light) {
        Surface(
            color = MiuixTheme.colorScheme.surface,
            modifier = Modifier.padding(16.dp),
        ) {
            CollectionsSection(
                collections = mockCollections,
                onCollectionClick = {},
            )
        }
    }
}
