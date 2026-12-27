package com.desarrollodroide.adventurelog.feature.home.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.core.data.local.LocalHomeDashboardRepository
import com.desarrollodroide.adventurelog.core.domain.repository.SettingsRepository
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun StorageStatus(onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface).safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text("旅迹", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        if (onRetry == null) {
            CircularProgressIndicator()
            Text("正在打开本地记录…")
        } else {
            Text("无法打开本地记录，请检查设备存储空间后重试。")
            TextButton(text = "重试", onClick = onRetry)
        }
    }
}

enum class LocalTab(val title: String) {
    Home("首页"), Places("地点"), Trips("行程"), Footprints("足迹"), Settings("设置")
}

typealias LocalPage = @Composable (navigate: (LocalTab) -> Unit) -> Unit

/** Each replacement page owns its title, scrolling and nested back handling. */
@Composable
fun LocalAppShell(
    places: LocalPage = { Overview(LocalTab.Places, it) },
    trips: LocalPage = { Overview(LocalTab.Trips, it) },
    footprints: LocalPage = { Overview(LocalTab.Footprints, it) },
    settings: LocalPage = { LocalSettings() },
) {
    var tab by rememberSaveable { mutableStateOf(LocalTab.Home) }
    val navigate: (LocalTab) -> Unit = { tab = it }
    BackHandler(enabled = tab != LocalTab.Home) { navigate(LocalTab.Home) }
    val colors = MiuixTheme.colorScheme
    Column(Modifier.fillMaxSize().background(colors.surface).safeDrawingPadding()) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (tab) {
                LocalTab.Home -> Overview(tab, navigate)
                LocalTab.Places -> places(navigate)
                LocalTab.Trips -> trips(navigate)
                LocalTab.Footprints -> footprints(navigate)
                LocalTab.Settings -> settings(navigate)
            }
        }
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            LocalTab.entries.forEach { item ->
                val selected = tab == item
                Box(
                    Modifier.weight(1f).selectable(selected, role = Role.Tab) { navigate(item) }
                        .heightIn(min = 60.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        item.title,
                        color = if (selected) colors.primary else colors.onSurfaceVariantSummary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun Page(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun Overview(tab: LocalTab, navigate: (LocalTab) -> Unit) {
    val repository = koinInject<LocalHomeDashboardRepository>()
    var attempt by remember { mutableIntStateOf(0) }
    val flow = remember(repository, attempt) { repository.observeDashboard().dashboardStates() }
    val state by key(attempt) { flow.collectAsStateWithLifecycle(DashboardState.Loading) }
    Page(tab.title) {
        when (val data = state) {
            DashboardState.Loading -> CircularProgressIndicator()
            DashboardState.Failed -> {
                Text("暂时无法读取本地统计。")
                TextButton(text = "重试", onClick = { attempt++ })
            }
            is DashboardState.Content -> when (tab) {
                LocalTab.Home -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Metric("地点", data.locations, Modifier.weight(1f)) { navigate(LocalTab.Places) }
                        Metric("已访", data.visited, Modifier.weight(1f)) { navigate(LocalTab.Places) }
                        Metric("行程", data.trips, Modifier.weight(1f)) { navigate(LocalTab.Trips) }
                    }
                    FootprintCard(data) { navigate(LocalTab.Footprints) }
                    var showMapHint by rememberSaveable { mutableStateOf(false) }
                    TextButton(text = "地图", onClick = { showMapHint = !showMapHint })
                    if (showMapHint) Text("地图即将开放，目前可在足迹中查看省市统计。")
                    RecentTrips(data, navigate)
                }
                LocalTab.Places -> {
                    Text("共 ${data.locations} 个地点，已访问 ${data.visited} 个")
                    TextButton(text = "查看足迹", onClick = { navigate(LocalTab.Footprints) })
                }
                LocalTab.Trips -> {
                    Text("共 ${data.trips} 段行程")
                    RecentTrips(data, navigate, inTrips = true)
                }
                LocalTab.Footprints -> FootprintCard(data) { navigate(LocalTab.Places) }
                LocalTab.Settings -> Unit
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: Long, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier = modifier, insideMargin = PaddingValues(12.dp), onClick = onClick) {
        Text(label, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        Text(value.toString(), fontWeight = FontWeight.Bold, fontSize = 24.sp)
    }
}

@Composable
private fun FootprintCard(data: DashboardState.Content, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp), onClick = onClick) {
        Text("省市足迹", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        Text("${data.provinces} 个省级地区 · ${data.cities} 座城市", fontSize = 18.sp)
    }
}

@Composable
private fun RecentTrips(data: DashboardState.Content, navigate: (LocalTab) -> Unit, inTrips: Boolean = false) {
    Text("近期行程", fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (data.recent.isEmpty()) {
                Text(if (inTrips) "还没有行程，先看看可以串联的地点。" else "还没有行程，去行程页了解如何开始。")
            }
            data.recent.forEach { Text(it) }
            if (inTrips) {
                TextButton(text = "查看地点", onClick = { navigate(LocalTab.Places) })
            } else {
                TextButton(text = "查看行程", onClick = { navigate(LocalTab.Trips) })
            }
        }
    }
}

@Composable
private fun LocalSettings() {
    val settings = koinInject<SettingsRepository>()
    val mode by settings.getThemeMode().collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    Page(LocalTab.Settings.title) {
        Text("外观", fontWeight = FontWeight.Bold)
        listOf(ThemeMode.AUTO to "跟随系统", ThemeMode.LIGHT to "浅色", ThemeMode.DARK to "深色")
            .forEach { (option, label) ->
                TextButton(
                    text = if (mode == option) "$label · 当前" else label,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { scope.launch { settings.setThemeMode(option) } },
                )
            }
    }
}
