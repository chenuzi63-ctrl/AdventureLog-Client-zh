package com.desarrollodroide.adventurelog.feature.map.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.VisitedCity
import com.desarrollodroide.adventurelog.core.model.VisitedRegion
import com.desarrollodroide.adventurelog.feature.map.localizeMapMessage
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.map.AppMapCamera
import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.MapMarker
import com.desarrollodroide.adventurelog.feature.ui.map.rememberAppMapCamera
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MapContent(
    locations: List<Location>,
    visitedRegions: List<VisitedRegion>,
    showRegions: Boolean,
    visitedCities: List<VisitedCity> = emptyList(),
    showCities: Boolean = false,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit = {},
    onAdventureClick: (adventureId: String) -> Unit,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
    contentPadding: PaddingValues = PaddingValues(),
    onVisibleBoundsChanged: ((GeoBounds) -> Unit)? = null,
    camera: AppMapCamera = rememberAppMapCamera(center = DefaultChinaCenter, zoom = DefaultChinaZoom),
    extraMarkers: List<MapMarker> = emptyList(),
    onBoundsComputed: ((GeoBounds?) -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        when {
            isLoading -> {
                Card(
                    modifier = Modifier.align(Alignment.Center),
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(size = 36.dp)
                        Text(
                            text = "正在加载地图数据...",
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }

            error != null -> {
                Card(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 360.dp),
                    cornerRadius = 22.dp,
                    insideMargin = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MapIconBadge(
                            icon = ChinaIcons.Map,
                            size = 48.dp,
                            iconSize = 24.dp,
                            cornerRadius = 14.dp,
                            tint = colors.error,
                            containerColor = colors.errorContainer.copy(alpha = 0.5f),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "加载地图数据失败",
                            style = MiuixTheme.textStyles.title4,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurfaceContainer,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = localizeMapMessage(error),
                            style = MiuixTheme.textStyles.body2,
                            textAlign = TextAlign.Center,
                            color = colors.onSurfaceVariantSummary,
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        TextButton(
                            text = "重试",
                            onClick = onRetry,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }

            else -> {
                // Edge to edge, as the canvas draws the Map tab: the controls float over it.
                Box(Modifier.fillMaxSize()) {
                    AdventureMapView(
                        locations = locations,
                        visitedCities = visitedCities,
                        showCities = showCities,
                        visitedRegions = visitedRegions,
                        showRegions = showRegions,
                        onAdventureClick = onAdventureClick,
                        modifier = Modifier.fillMaxSize(),
                        selectedId = selectedId,
                        contentPadding = contentPadding,
                        rounded = false,
                        onVisibleBoundsChanged = onVisibleBoundsChanged,
                        camera = camera,
                        extraMarkers = extraMarkers,
                        onBoundsComputed = onBoundsComputed,
                    )
                }
            }
        }
    }
}
