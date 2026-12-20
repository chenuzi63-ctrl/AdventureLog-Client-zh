package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.tracks
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsIconBadge
import com.desarrollodroide.adventurelog.feature.map.ui.components.AdventureMapView
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 行程内地点与 GPX 轨迹地图视图（纯 Miuix 0.9.4 实现）。
 */
@Composable
fun CollectionMapView(
    locations: List<Location>,
    onLocationClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val placed = locations.filter { !it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank() }
    val missing = locations.size - placed.size
    val tracks = remember(locations) { locations.flatMap { it.tracks } }
    val colors = MiuixTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (placed.isEmpty() && tracks.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                insideMargin = PaddingValues(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CollectionsIconBadge(
                        icon = ChinaIcons.Map,
                        size = 52.dp,
                        iconSize = 26.dp,
                        cornerRadius = 16.dp,
                    )
                    Text(
                        text = "暂无可显示在地图上的地点",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceContainer,
                    )
                    Text(
                        text = "此行程中的地点均尚未设置坐标。",
                        style = MiuixTheme.textStyles.body2,
                        textAlign = TextAlign.Center,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }
            return@Column
        }

        AdventureMapView(
            locations = placed,
            visitedRegions = emptyList(),
            visitedCities = emptyList(),
            showCities = false,
            showRegions = false,
            onAdventureClick = onLocationClick,
            tracks = tracks,
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .squircleClip(18.dp),
        )

        if (missing > 0) {
            Text(
                text = "有 $missing 个地点未设置坐标，暂未在地图显示",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
