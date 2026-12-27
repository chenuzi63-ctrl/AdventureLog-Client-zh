package com.desarrollodroide.adventurelog.feature.map.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.desarrollodroide.adventurelog.feature.ui.map.rememberAppMapCamera
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import org.koin.compose.KoinIsolatedContext
import org.koin.compose.koinInject
import org.koin.dsl.koinApplication
import org.koin.dsl.module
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
    val updates = remember(db, locations, categories) {
        // Repositories expose snapshots. Use SQLDelight for invalidation only.
        val queries = db.placesQueries
        combine(
            queries.searchLocations(null, null, "", 1L, 0L).asFlow(),
            queries.listCategories().asFlow(),
        ) { _, _ ->
            val labels = categories.list().associate { it.id to it.display_name }
            locations.search(limit = Long.MAX_VALUE).mapNotNull { row ->
                val point = localPoint(row.latitude, row.longitude) ?: return@mapNotNull null
                LocalPin(row.id, row.name, point, row.is_visited == 1L,
                    row.address, labels[row.category_id], row.rating)
            }
        }.flowOn(Dispatchers.IO)
    }
    val pins by updates.collectAsStateWithLifecycle(initialValue = null)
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
                MapMarker(
                    key = pin.id,
                    position = pin.point,
                    title = pin.name,
                    iconKey = pin.visited to pin.name.takeIf { active },
                    onClick = { selectedId = pin.id },
                    content = { ExpressivePin(pin.name, null, pin.visited, active) },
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
            if (pins != null && content.visible.isEmpty()) {
                // 与 MapLibre 左上角比例尺使用相同的安全区起点。
                Card(
                    modifier = Modifier.align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                        .padding(horizontal = 12.dp)
                        .padding(top = 56.dp),
                ) {
                    Text(
                        if (pins.isNullOrEmpty()) "暂无可显示的地点，请先为地点添加经纬度。"
                        else "暂无" + filter.label + "的地点",
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        selected?.let { pin -> PlaceSummary(pin) { selectedId = null } }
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
