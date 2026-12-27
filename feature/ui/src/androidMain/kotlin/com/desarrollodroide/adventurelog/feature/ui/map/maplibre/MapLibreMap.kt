package com.desarrollodroide.adventurelog.feature.ui.map.maplibre

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.map.AppMapCamera
import com.desarrollodroide.adventurelog.feature.ui.map.AppMapSpec
import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.GeoPoint
import com.desarrollodroide.adventurelog.feature.ui.map.MapMarker
import com.desarrollodroide.adventurelog.feature.ui.theme.LocalAppDarkTheme
import com.desarrollodroide.adventurelog.feature.ui.theme.WithMiuixThemeFallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraMoveReason
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.asString
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.convertToString
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.dsl.not
import org.maplibre.compose.expressions.dsl.plus
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.expressions.value.SymbolAnchor
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MapUiOptions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.MissingImageResolver
import org.maplibre.compose.map.ResolvedStyleImage
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.DpPadding
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.min
import kotlin.time.Duration.Companion.seconds

/** How long the attribution stays open before folding: the OSMF guidelines' five seconds. */
private val AttributionOpenFor = 5.seconds

/** 高德底图失败或超时后，一键切换到的兜底底图编码（OpenFreeMap 矢量图）。 */
private const val FallbackBasemapCode = "openfreemap-liberty"

/** 底图迟迟不出图多久之后给出降级提示。 */
private val StyleLoadGrace = 12.seconds

/**
 * The MapLibre engine behind [com.desarrollodroide.adventurelog.feature.ui.map.AppMap]: the
 * account's basemap, the app's markers and lines on top.
 *
 * Markers are composables, and MapLibre draws images, so each distinct look is drawn once into a
 * bitmap when the map first asks for it (the same thing Google's `MarkerComposable` does). Image
 * ids carry the theme, so switching to dark draws them again in the new colours.
 */
@Composable
internal fun MapLibreMap(spec: AppMapSpec, modifier: Modifier) {
    val context = LocalContext.current
    remember { MapLibreSetup.ensure(context.applicationContext) }

    val colors = MiuixTheme.colorScheme
    val dark = if (MiuixTheme.colorSchemeMode != null) colors.background.luminance() < 0.5f else (LocalAppDarkTheme.current ?: isSystemInDarkTheme())
    // 高德底图加载失败或迟迟不出图时，用户可以一键切到 OpenFreeMap 兜底（只影响本次地图实例）。
    var useFallbackBasemap by remember { mutableStateOf(false) }
    var styleTrouble by remember { mutableStateOf(false) }
    var fallbackHintDismissed by remember { mutableStateOf(false) }
    val effectiveBasemapCode = if (useFallbackBasemap) FallbackBasemapCode else spec.basemapCode
    val useGcj02 = remember(effectiveBasemapCode) { usesGcj02(effectiveBasemapCode) }
    val baseStyle = remember(effectiveBasemapCode, dark) {
        when (val basemap = basemapFor(effectiveBasemapCode, dark)) {
            is Basemap.StyleUrl -> BaseStyle.Uri(basemap.url)
            is Basemap.Raster -> BaseStyle.Json(basemap.toStyleJson())
        }
    }
    val theme = remember(colors) { "%08x%08x".format(colors.primary.toArgb(), colors.surface.toArgb()) }
    val images = remember(spec.markers, spec.clusters, theme, useGcj02) { MarkerImages(spec, theme, useGcj02) }
    var label by remember { mutableStateOf<MapMarker?>(null) }
    // A label whose marker has left the map (a layer switched off, a filter) goes with it.
    LaunchedEffect(images) {
        if (label?.key?.let(images.byKey::containsKey) == false) label = null
    }
    val scope = rememberCoroutineScope()
    // Open as the map appears, folded after five seconds or the first touch (see MapControls).
    var attributionOpen by remember { mutableStateOf(true) }
    LaunchedEffect(attributionOpen) {
        if (attributionOpen) {
            delay(AttributionOpenFor)
            attributionOpen = false
        }
    }

    val onMarkerTap: (String) -> Unit = { key ->
        attributionOpen = false
        images.byKey[key]?.let { marker ->
            val onClick = marker.onClick
            if (onClick != null) {
                label = null
                onClick()
            } else if (marker.title != null) {
                label = marker
            }
        }
    }

    val host = LocalView.current as ViewGroup
    val compositionContext = rememberCompositionContext()
    val rasterizer = remember(host, compositionContext) { ComposableRasterizer(host, compositionContext) }
    // Pins whose image the loaded style already holds. A point only joins the map once its image is
    // there: an image that arrives after its tile was laid out stays blank until the camera moves,
    // which on a still map (a place's page) is never.
    var readyPins by remember { mutableStateOf(emptySet<String>()) }

    val mapState = rememberMapState(
        baseStyle = baseStyle,
        initialCameraPosition = CameraPosition(
            center = (spec.camera.leftAt?.first ?: spec.camera.initialCenter).toMapCoord(useGcj02).toPosition(),
            zoom = (spec.camera.leftAt?.second ?: spec.camera.initialZoom).toMapLibreZoom(),
        ),
    ) {
        spec.polylines.forEachIndexed { index, line ->
            val source = rememberGeoJsonSource(
                GeoJsonData.Features(LineString(line.points.toMapCoords(useGcj02).map { it.toPosition() })),
            )
            LineLayer(
                id = "app-line-$index",
                source = source,
                color = const(line.color),
                width = const(line.width),
                cap = const(LineCap.Round),
                join = const(LineJoin.Round),
            )
        }

        if (spec.markers.isNotEmpty()) {
            val source = rememberGeoJsonSource(GeoJsonData.Features(images.features(spec.markers, readyPins)))
            SymbolLayer(
                id = "app-markers",
                source = source,
                iconImage = image(feature["icon"].asString()),
                iconAnchor = const(SymbolAnchor.Bottom),
                // Every marker is drawn, as Google draws them, rather than hidden where two touch.
                iconAllowOverlap = const(true),
                iconIgnorePlacement = const(true),
                onClick = { features ->
                    features.firstOrNull()?.properties?.get("key")?.jsonPrimitive?.content?.let(onMarkerTap)
                    ClickResult.Consume
                },
            )
        }

        spec.clusters?.let { clusters ->
            val map = LocalMapState.current
            val source = rememberGeoJsonSource(GeoJsonData.Features(images.features(clusters.items, readyPins))) {
                cluster = true
                // maps-utils' default renderer leaves groups of fewer than four as single pins.
                clusterMinPoints = 4
            }
            SymbolLayer(
                id = "app-clusters",
                source = source,
                filter = feature.has("point_count"),
                // The count is a number: converted, not asserted, or the id comes out empty.
                iconImage = image(const("cluster:") + feature["point_count"].convertToString() + const(":$theme")),
                iconAllowOverlap = const(true),
                iconIgnorePlacement = const(true),
                onClick = { features ->
                    // Zoom in on the bubble until it splits, as the web does.
                    val point = features.firstOrNull()?.geometry as? Point
                    if (point != null && map != null) scope.launch {
                        map.animateCamera(CameraUpdate(center = point.coordinates, zoom = map.cameraPosition.zoom + 2.0))
                    }
                    ClickResult.Consume
                },
            )
            SymbolLayer(
                id = "app-cluster-items",
                source = source,
                filter = !feature.has("point_count"),
                iconImage = image(feature["icon"].asString()),
                iconAnchor = const(SymbolAnchor.Bottom),
                iconAllowOverlap = const(true),
                iconIgnorePlacement = const(true),
                onClick = { features ->
                    features.firstOrNull()?.properties?.get("key")?.jsonPrimitive?.content?.let(onMarkerTap)
                    ClickResult.Consume
                },
            )
        }

        // 蓝点：定位权限一旦开启，MapLibre 的 LocationIndicatorLayer 会直接画出未经 GCJ-02 纠偏的
        // WGS-84 坐标，在高德底图上会漂移 300–500 米。这里不画蓝点，等接入纠偏后再开。
    }

    // Every pin look goes into the style before its points do; a new style (theme, basemap) starts
    // empty, so it gets them again.
    val loadState = mapState.style.loadState
    LaunchedEffect(mapState, images, loadState) {
        if (loadState != StyleLoadState.Ready) {
            readyPins = emptySet()
            return@LaunchedEffect
        }
        val prepared = images.pinContent.filterKeys { it !in readyPins }.mapNotNull { (id, content) ->
            rasterizer.render(content)?.let { id to ResolvedStyleImage.fromBitmap(it.asImageBitmap()) }
        }.toMap()
        if (prepared.isEmpty()) return@LaunchedEffect
        mapState.style.images.setAll(prepared)
        readyPins = readyPins + prepared.keys
    }

    // 高德底图失败（样式报错）或超时不出图：给一条轻量提示，支持一键切到 OpenFreeMap，避免纯色白屏。
    LaunchedEffect(mapState, effectiveBasemapCode) {
        styleTrouble = false
        fallbackHintDismissed = false
        snapshotFlow { mapState.style.loadState }
            .filter { it is StyleLoadState.Failed }
            .collect { styleTrouble = true }
    }
    LaunchedEffect(mapState, effectiveBasemapCode) {
        delay(StyleLoadGrace)
        if (mapState.style.loadState != StyleLoadState.Ready) styleTrouble = true
    }
    val showFallbackHint = styleTrouble && !useFallbackBasemap && !fallbackHintDismissed &&
        usesGcj02(spec.basemapCode)

    // Cluster bubbles carry a count nobody knows in advance: drawn when the map asks for one.
    // Clusters only change as the camera moves, so a late image is drawn on the next frame.
    val currentImages by rememberUpdatedState(images)
    DisposableEffect(mapState, rasterizer) {
        mapState.missingImageResolver = MissingImageResolver { request ->
            val content = currentImages.contentFor(request.id) ?: return@MissingImageResolver null
            val bitmap = withContext(Dispatchers.Main) { rasterizer.render(content) } ?: return@MissingImageResolver null
            ResolvedStyleImage.fromBitmap(bitmap.asImageBitmap())
        }
        onDispose { mapState.missingImageResolver = null }
    }

    LaunchedEffect(mapState) {
        snapshotFlow { mapState.isCameraMoving && mapState.cameraMoveReason == CameraMoveReason.Gesture }
            .filter { it }
            .collect { attributionOpen = false }
    }

    // 切换底图时，先按旧底图坐标空间还原 WGS-84 再投影到新底图坐标空间，防止二次纠偏漂移。
    var appliedGcj02 by remember { mutableStateOf(useGcj02) }
    LaunchedEffect(mapState, useGcj02) {
        if (appliedGcj02 != useGcj02) {
            val current = mapState.cameraPosition.center
            val currentPoint = GeoPoint(current.latitude, normalizeLongitude(current.longitude))
            val reprojected = reprojectBetweenBasemaps(
                point = currentPoint,
                fromGcj02 = appliedGcj02,
                toGcj02 = useGcj02,
            )
            mapState.setCameraPosition(mapState.cameraPosition.copy(center = reprojected.toPosition()))
            appliedGcj02 = useGcj02
        }
    }

    val currentUseGcj02 by rememberUpdatedState(useGcj02)
    DisposableEffect(spec.camera, mapState, useGcj02) {
        val driver = MapLibreCameraDriver(mapState, useGcj02)
        spec.camera.attach(driver)
        onDispose {
            val seen = mapState.cameraPosition
            val domainCenter = GeoPoint(seen.center.latitude, normalizeLongitude(seen.center.longitude))
                .toDomainWgs84(appliedGcj02)
            spec.camera.leftAt = domainCenter to seen.zoom.toGoogleZoom()
            spec.camera.detach(driver)
        }
    }

    spec.onVisibleBoundsChanged?.let { report -> VisibleBoundsReporter(mapState, spec, useGcj02, report) }

    MaplibreMap(
        modifier = modifier,
        state = mapState,
        viewportInsets = spec.contentPadding,
        uiOptions = phoneUiOptions,
        interactions = MapInteractions {
            callbacks {
                click {
                    // Only taps that no marker took: those pick a point, and close a label.
                    onUnhandled { event ->
                        label = null
                        attributionOpen = false
                        event.position?.let { position ->
                            val tapped = GeoPoint(position.latitude, normalizeLongitude(position.longitude))
                                .toDomainWgs84(currentUseGcj02)
                            spec.onMapClick?.invoke(tapped)
                        }
                        ClickResult.Consume
                    }
                }
            }
        },
        overlay = {
            MapControls(mapState, attributionOpen, onToggleAttribution = { attributionOpen = !attributionOpen })
            label?.let { marker ->
                MarkerLabel(
                    marker = marker,
                    modifier = Modifier
                        .placedAt(marker.position.toMapCoord(useGcj02).toPosition(), alignment = Alignment.BottomCenter)
                        .padding(bottom = 52.dp),
                )
            }
            if (showFallbackHint) {
                WithMiuixThemeFallback(dark = dark) {
                    MapStyleFallbackHint(
                        onSwitch = { useFallbackBasemap = true },
                        onDismiss = { fallbackHintDismissed = true },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 56.dp),
                    )
                }
            }
            if (spec.zoomControls) {
                WithMiuixThemeFallback(dark = dark) {
                    ZoomButtons(
                        onZoomIn = { scope.launch { mapState.animateCamera(CameraUpdate(zoom = mapState.cameraPosition.zoom + 1.0)) } },
                        onZoomOut = { scope.launch { mapState.animateCamera(CameraUpdate(zoom = mapState.cameraPosition.zoom - 1.0)) } },
                        // Mid-height: the bottom corners hold the logo and the attribution.
                        modifier = Modifier.align(Alignment.CenterEnd).padding(12.dp),
                    )
                }
            }
        },
    )
}

/**
 * Whenever the camera comes to rest, the first fit included, says what is on screen: the corners
 * of the view itself, less only the start padding (where a side sheet covers the map). A composable
 * of its own because it reads the camera, which changes every frame of a pan; only this recomposes.
 */
@Composable
private fun VisibleBoundsReporter(
    mapState: MapState,
    spec: AppMapSpec,
    useGcj02: Boolean,
    report: (GeoBounds) -> Unit,
) {
    val startInset = spec.contentPadding.calculateStartPadding(LocalLayoutDirection.current)
    val settled by remember(mapState) { derivedStateOf { !mapState.isCameraMoving } }
    val size by remember(mapState) { derivedStateOf { mapState.viewport?.size } }
    val currentReport by rememberUpdatedState(report)
    val currentUseGcj02 by rememberUpdatedState(useGcj02)
    LaunchedEffect(settled, size, startInset) {
        val viewSize = size
        if (!settled || viewSize == null) return@LaunchedEffect
        val corners = listOf(
            DpOffset(startInset, 0.dp), DpOffset(viewSize.width, 0.dp),
            DpOffset(startInset, viewSize.height), DpOffset(viewSize.width, viewSize.height),
        ).mapNotNull { mapState.positionFromScreenLocation(it) }
        if (corners.size == 4) currentReport(viewBounds(corners).toDomainWgs84(currentUseGcj02))
    }
}

/** 固定有限状态的标点图标标识，用于按状态复用地图纹理，避免将地点名拼进图标 ID 导致纹理无限累积。 */
enum class MapPinIconState(val token: String) {
    Visited("visited"),
    Unvisited("unvisited"),
    Selected("selected"),
}

internal fun resolveMarkerIconId(
    hasCustomContent: Boolean,
    iconKey: Any?,
    theme: String,
): String {
    if (!hasCustomContent) return "pin:standard:$theme"
    val normalized = when (iconKey) {
        is MapPinIconState -> "state:${iconKey.token}"
        else -> iconKey.toString()
    }
    return "pin:$normalized:$theme"
}

/** The images a map's markers need, and the GeoJSON that points at them. */
private class MarkerImages(
    spec: AppMapSpec,
    private val theme: String,
    private val useGcj02: Boolean,
) {
    private val allMarkers = spec.markers + spec.clusters?.items.orEmpty()
    private val clusterContent = spec.clusters?.clusterContent
    val byKey: Map<String, MapMarker> = allMarkers.associateBy { it.key }
    /** Each pin look, by image id. */
    val pinContent: Map<String, @Composable () -> Unit> =
        allMarkers.associate { idOf(it) to (it.content ?: { StandardPin() }) }

    private fun idOf(marker: MapMarker) =
        resolveMarkerIconId(
            hasCustomContent = marker.content != null,
            iconKey = marker.iconKey,
            theme = theme,
        )

    /** The points of [markers] whose image is in the style already ([ready]). */
    fun features(markers: List<MapMarker>, ready: Set<String>) = FeatureCollection(
        markers.filter { idOf(it) in ready }.map { marker ->
            Feature(
                geometry = Point(marker.position.toMapCoord(useGcj02).toPosition()),
                properties = buildJsonObject {
                    put("key", JsonPrimitive(marker.key))
                    put("icon", JsonPrimitive(idOf(marker)))
                },
            )
        },
    )

    fun contentFor(id: String): (@Composable () -> Unit)? {
        pinContent[id]?.let { return it }
        val count = id.removePrefix("cluster:").substringBefore(':').toIntOrNull()
        val content = clusterContent
        return if (id.startsWith("cluster:") && count != null && content != null) ({ content(count) }) else null
    }
}

private class MapLibreCameraDriver(
    private val state: MapState,
    private val useGcj02: Boolean,
) : AppMapCamera.Driver {

    override suspend fun fit(bounds: GeoBounds, padding: androidx.compose.ui.unit.Dp, animate: Boolean) {
        val mapBounds = bounds.toMapBounds(useGcj02)
        val box = BoundingBox(
            west = mapBounds.west,
            south = mapBounds.south,
            east = mapBounds.east,
            north = mapBounds.north,
        )
        // Pins stand on their point, so the top edge keeps room for one, or the northernmost is cut.
        val fitPadding = DpPadding(left = padding, top = padding + PinHeight, right = padding, bottom = padding)
        val camera = state.cameraForBounds(box, CameraFit(fitPadding = fitPadding))
            ?: return
        // A single place would otherwise fill the screen at the deepest zoom there is.
        val update = camera.copy(zoom = min(camera.zoom, MaxFitZoom)).toCameraUpdate()
        if (animate) state.animateCamera(update, CameraAnimation.Ease { duration = 1.seconds })
        else state.setCameraPosition(camera.copy(zoom = min(camera.zoom, MaxFitZoom)))
    }

    override suspend fun moveTo(center: GeoPoint, zoom: Float, animate: Boolean) {
        val mapCenter = center.toMapCoord(useGcj02).toPosition()
        val update = CameraUpdate(center = mapCenter, zoom = zoom.toMapLibreZoom())
        if (animate) state.animateCamera(update, CameraAnimation.Ease { duration = 1.seconds })
        else state.setCameraPosition(state.cameraPosition.copy(center = mapCenter, zoom = zoom.toMapLibreZoom()))
    }

    private companion object {
        /** Google's 16, a few streets. */
        const val MaxFitZoom = 15.0
        val PinHeight = 48.dp
    }
}

/** The map's standard pin, for markers that bring no look of their own. */
@Composable
private fun StandardPin() {
    MiuixIcon(
        imageVector = Icons.Filled.Place,
        contentDescription = null,
        tint = Color(0xFFEA4335),
        modifier = Modifier.size(44.dp),
    )
}

/** What Google shows as an info window: the tapped marker's title, and its snippet. */
@Composable
private fun MarkerLabel(marker: MapMarker, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier
            .widthIn(max = 260.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHighest)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        MiuixText(
            text = marker.title.orEmpty(),
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceContainerHighest,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        marker.snippet?.takeIf { it.isNotBlank() }?.let {
            MiuixText(
                text = it,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceContainerHighest.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 缩放按钮（纯 Miuix 0.9.4，44dp 热区）。 */
@Composable
private fun ZoomButtons(onZoomIn: () -> Unit, onZoomOut: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MapZoomButton(icon = ChinaIcons.Add, description = "放大", onClick = onZoomIn)
        MapZoomButton(icon = ChinaIcons.Minus, description = "缩小", onClick = onZoomOut)
    }
}

@Composable
private fun MapZoomButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    IconButton(
        onClick = onClick,
        backgroundColor = colors.surfaceContainer.copy(alpha = 0.96f),
        cornerRadius = 14.dp,
        minWidth = 44.dp,
        minHeight = 44.dp,
    ) {
        MiuixIcon(
            imageVector = icon,
            contentDescription = description,
            tint = colors.onSurfaceContainer,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** 底图加载失败或超时时的轻量提示条：一键切到 OpenFreeMap 兜底。 */
@Composable
private fun MapStyleFallbackHint(
    onSwitch: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier,
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        colors = CardDefaults.defaultColors(color = colors.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MiuixText(
                    text = "底图未能加载",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceContainer,
                )
                MiuixText(
                    text = "高德底图暂时不可用，可切换到 OpenFreeMap。",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            TextButton(
                text = "切换",
                onClick = onSwitch,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            TextButton(
                text = "忽略",
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(),
            )
        }
    }
}

private fun GeoPoint.toPosition() = Position(longitude = longitude, latitude = latitude)

/** MapLibre's tiles are 512 wide where Google's are 256, so its zoom levels sit one lower. */
private fun Float.toMapLibreZoom(): Double = (this - 1f).toDouble().coerceAtLeast(0.0)

/** Back to Google's levels, as [AppMapCamera] speaks them. */
private fun Double.toGoogleZoom(): Float = (this + 1.0).toFloat()

private fun normalizeLongitude(longitude: Double): Double = ((longitude + 540.0) % 360.0) - 180.0

/**
 * The box around the view's corners. MapLibre repeats the world sideways, so a view over the
 * Pacific reports longitudes past 180; folded back, its west edge ends up east of its east edge,
 * which is how [GeoBounds] says it crosses the antimeridian.
 */
private fun viewBounds(corners: List<Position>): GeoBounds {
    val west = corners.minOf { it.longitude }
    val east = corners.maxOf { it.longitude }
    val south = corners.minOf { it.latitude }
    val north = corners.maxOf { it.latitude }
    return if (east - west >= 360.0) GeoBounds(south, -180.0, north, 180.0)
    else GeoBounds(south, normalizeLongitude(west), north, normalizeLongitude(east))
}

/**
 * No keyboard or watch-crown control of the camera. With either on, the map is focusable and asks
 * for focus on its first gesture, and a focused node scrolls itself into view: on a page that
 * scrolls, the first tap on a map partly off screen jumped the page to show it whole (212 px on a
 * trip's Map view, issue #64). The app has no keyboard use for its maps.
 */
private val phoneUiOptions = MapUiOptions {
    bindings {
        keys { enabled = false }
        rotary { enabled = false }
    }
}
