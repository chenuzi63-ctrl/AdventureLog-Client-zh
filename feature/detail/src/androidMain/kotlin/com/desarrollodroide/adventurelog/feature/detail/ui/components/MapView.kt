package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.core.model.TrackLine
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.map.AppMap
import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.GeoPoint
import com.desarrollodroide.adventurelog.feature.ui.map.MapMarker
import com.desarrollodroide.adventurelog.feature.ui.map.geoPoints
import com.desarrollodroide.adventurelog.feature.ui.map.rememberAppMapCamera
import com.desarrollodroide.adventurelog.feature.ui.map.rememberTrackPolylines
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地点详情页嵌入式小地图（纯 Miuix 0.9.4 标点配色），支持坐标点位与 GPX 轨迹自动框选。
 */
@Composable
fun MapView(
    latitude: String?,
    longitude: String?,
    modifier: Modifier = Modifier,
    emoji: String? = null,
    visited: Boolean = true,
    tracks: List<TrackLine> = emptyList(),
) {
    val point = remember(latitude, longitude) {
        val lat = latitude?.toDoubleOrNull()
        val lng = longitude?.toDoubleOrNull()
        if (lat != null && lng != null) GeoPoint(lat, lng) else null
    }
    val trackBounds = remember(tracks, point) {
        tracks.geoPoints().takeIf { it.isNotEmpty() }?.let { GeoBounds.of(it + listOfNotNull(point)) }
    }
    val camera = rememberAppMapCamera(
        center = point ?: trackBounds?.let { GeoPoint((it.south + it.north) / 2, (it.west + it.east) / 2) }
            ?: GeoPoint(0.0, 0.0),
        zoom = 15f,
    )

    LaunchedEffect(point, trackBounds) {
        when {
            trackBounds != null -> camera.fit(trackBounds, padding = 32.dp, animate = false)
            point != null -> camera.moveTo(point, zoom = 15f, animate = false)
        }
    }

    AppMap(
        camera = camera,
        modifier = modifier.fillMaxSize(),
        markers = listOfNotNull(
            point?.let {
                MapMarker(
                    key = "place",
                    position = it,
                    title = "地点位置",
                    iconKey = (emoji ?: "") to visited,
                    content = { PlacePin(emoji = emoji, visited = visited) },
                )
            },
        ),
        polylines = rememberTrackPolylines(tracks),
    )
}

@Composable
private fun PlacePin(emoji: String?, visited: Boolean) {
    val colors = MiuixTheme.colorScheme
    val fill = if (visited) colors.primary else colors.surface
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fill)
                .then(if (visited) Modifier else Modifier.border(2.dp, colors.primary, RoundedCornerShape(14.dp))),
            contentAlignment = Alignment.Center,
        ) {
            if (!emoji.isNullOrBlank()) {
                Text(emoji, fontSize = 18.sp)
            } else {
                Icon(
                    imageVector = ChinaIcons.Location,
                    contentDescription = null,
                    tint = if (visited) colors.onPrimary else colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Box(
            Modifier
                .offset(y = (-6).dp)
                .size(10.dp)
                .rotate(45f)
                .background(if (visited) fill else colors.primary),
        )
    }
}
