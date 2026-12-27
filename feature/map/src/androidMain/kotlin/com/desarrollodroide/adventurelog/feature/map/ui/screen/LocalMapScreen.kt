package com.desarrollodroide.adventurelog.feature.map.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.cash.sqldelight.coroutines.asFlow
import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.domain.repository.UserRepository
import com.desarrollodroide.adventurelog.feature.map.ui.components.DefaultChinaCenter
import com.desarrollodroide.adventurelog.feature.map.ui.components.DefaultChinaZoom
import com.desarrollodroide.adventurelog.feature.map.ui.components.ExpressiveClusterBubble
import com.desarrollodroide.adventurelog.feature.map.ui.components.ExpressivePin
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.map.AppMap
import com.desarrollodroide.adventurelog.feature.ui.map.MapMarker
import com.desarrollodroide.adventurelog.feature.ui.map.MarkerClusters
import com.desarrollodroide.adventurelog.feature.ui.map.maplibre.MapPinIconState
import com.desarrollodroide.adventurelog.feature.ui.map.rememberAppMapCamera
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import org.koin.compose.KoinIsolatedContext
import org.koin.compose.koinInject
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LocalMapScreen(onBack: () -> Unit) {
    val locations = koinInject<LocalLocationRepository>()
    val categories = koinInject<LocalCategoryRepository>()
    val db = koinInject<AdventureLogLocalDatabase>()
    var retryAttempt by remember { mutableIntStateOf(0) }
    val updates = remember(db, locations, categories, retryAttempt) {
        safeLocalMapLoadStates {
            // Repositories expose snapshots. Use SQLDelight for invalidation only.
            val queries = db.placesQueries
            combine(
                queries.searchLocations(null, null, "", 1L, 0L).asFlow(),
                queries.listCategories().asFlow(),
            ) { _, _ ->
                val labels = categories.list().associate { it.id to it.display_name }
                locations.search(limit = Long.MAX_VALUE).mapNotNull { row ->
                    val point = localPoint(row.latitude, row.longitude) ?: return@mapNotNull null
                    LocalPin(
                        row.id, row.name, point, row.is_visited == 1L,
                        row.address, labels[row.category_id], row.rating,
                    )
                }
            }
        }.flowOn(Dispatchers.IO)
    }
    val loadState by key(retryAttempt) {
        updates.collectAsStateWithLifecycle(initialValue = LocalMapLoadState.Loading)
    }
    val pins = (loadState as? LocalMapLoadState.Ready)?.pins
    var filter by rememberSaveable { mutableStateOf(VisitFilter.All) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var fitRequest by remember { mutableIntStateOf(0) }
    val content = remember(pins, filter) { LocalMapContent(pins.orEmpty(), filter) }
    val selected = content.visible.firstOrNull { it.id == selectedId }
    val camera = rememberAppMapCamera(DefaultChinaCenter, DefaultChinaZoom)
    LaunchedEffect(content.bounds, fitRequest) {
        content.bounds?.let { camera.fit(it, padding = 36.dp) }
    }
    val clusters = remember(content, selected) {
        MarkerClusters(
            items = content.visible.map { pin ->
                val active = pin == selected
                val iconState = localPinIconState(visited = pin.visited, selected = active)
                MapMarker(
                    key = pin.id,
                    position = pin.point,
                    title = pin.name,
                    iconKey = iconState,
                    onClick = { selectedId = pin.id },
                    content = { LocalMapPin(iconState = iconState) },
                )
            },
            clusterContent = { ExpressiveClusterBubble(count = it) },
        )
    }
    val mapContext = remember {
        koinApplication { modules(module { single<UserRepository> { LocalMapSession } }) }
    }
    DisposableEffect(mapContext) { onDispose { mapContext.close() } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(imageVector = ChinaIcons.Back, contentDescription = "返回首页")
            }
            Text("地点地图", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
            TextButton(text = "显示全部地点", onClick = {
                selectedId = null
                filter = VisitFilter.All
                fitRequest++
            })
        }
        Row(
            Modifier.fillMaxWidth().selectableGroup().padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val colors = MiuixTheme.colorScheme
            VisitFilter.entries.forEach { option ->
                val active = option == filter
                Box(
                    Modifier.weight(1f).clip(CircleShape)
                        .background(if (active) colors.primary else colors.surfaceContainer)
                        .selectable(active, role = Role.RadioButton) {
                            selectedId = null
                            filter = option
                        }.heightIn(min = 44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(option.label, color = if (active) colors.onPrimary else colors.onSurface)
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            KoinIsolatedContext(mapContext) {
                AppMap(camera, Modifier.fillMaxSize(), clusters = clusters, onMapClick = { selectedId = null })
            }
            when (val state = loadState) {
                LocalMapLoadState.Failed -> {
                    Card(
                        modifier = Modifier.align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                            .padding(horizontal = 12.dp)
                            .padding(top = 56.dp),
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("数据库读取失败，暂时无法加载地点。")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    text = "重试",
                                    onClick = { retryAttempt++ },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                                TextButton(
                                    text = "返回首页",
                                    onClick = onBack,
                                )
                            }
                        }
                    }
                }

                is LocalMapLoadState.Ready -> if (content.visible.isEmpty()) {
                    // 与 MapLibre 左上角比例尺使用相同的安全区起点。
                    Card(
                        modifier = Modifier.align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                            .padding(horizontal = 12.dp)
                            .padding(top = 56.dp),
                    ) {
                        Text(
                            if (state.pins.isEmpty()) "暂无可显示的地点，请先为地点添加经纬度。"
                            else "暂无" + filter.label + "的地点",
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                LocalMapLoadState.Loading -> Unit
            }
        }
        selected?.let { pin -> PlaceSummary(pin) { selectedId = null } }
    }
}

@Composable
private fun LocalMapPin(iconState: MapPinIconState) {
    when (iconState) {
        MapPinIconState.Visited -> ExpressivePin("", null, visited = true, selected = false)
        MapPinIconState.Unvisited -> ExpressivePin("", null, visited = false, selected = false)
        MapPinIconState.Selected -> {
            val colors = MiuixTheme.colorScheme
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .shadow(6.dp, RoundedCornerShape(16.dp))
                        .size(46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.onSurface)
                        .border(2.dp, colors.primaryContainer, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Location,
                        contentDescription = null,
                        tint = colors.primaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Box(
                    Modifier
                        .offset(y = (-6).dp)
                        .size(11.dp)
                        .rotate(45f)
                        .background(colors.onSurface),
                )
            }
        }
    }
}

@Composable
private fun PlaceSummary(pin: LocalPin, onClose: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(12.dp), insideMargin = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(pin.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = onClose) {
                Icon(imageVector = ChinaIcons.Close, contentDescription = "关闭地点摘要")
            }
        }
        Text(pin.address?.takeIf { it.isNotBlank() } ?: "暂无地址",
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        val status = if (pin.visited) "已到访" else "未到访"
        val rating = pin.rating?.let { "评分 $it" } ?: "暂无评分"
        val category = pin.category ?: "未分类"
        Text("$category · $rating · $status",
            modifier = Modifier.padding(top = 8.dp), color = MiuixTheme.colorScheme.primary)
    }
}
