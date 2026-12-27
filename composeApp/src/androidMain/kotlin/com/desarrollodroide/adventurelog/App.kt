package com.desarrollodroide.adventurelog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import coil3.serviceLoaderEnabled
import com.desarrollodroide.adventurelog.core.data.LocalBackupMaintenanceCoordinator
import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.data.MaintenancePhase
import com.desarrollodroide.adventurelog.core.data.local.LocalAmapConfigRepository
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.feature.home.ui.screen.LocalAppShell
import com.desarrollodroide.adventurelog.feature.home.ui.screen.LocalStorageState
import com.desarrollodroide.adventurelog.feature.home.ui.screen.StorageStatus
import com.desarrollodroide.adventurelog.feature.home.ui.screen.storageStates
import com.desarrollodroide.adventurelog.feature.settings.ui.components.restartApplication
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun App() {
    val context = LocalContext.current.applicationContext
    val phase by LocalBackupMaintenanceCoordinator.global.phase.collectAsState()
    if (phase != MaintenancePhase.Idle) {
        BackHandler { }
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false, dismissOnClickOutside = false,
                usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
            ),
        ) {
            Column(
                Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (phase == MaintenancePhase.PendingRestart) {
                    Text("请重启应用以完成数据检查")
                    TextButton(text = "立即重启", onClick = { restartApplication(context) })
                } else {
                    CircularProgressIndicator()
                    Text(if (phase == MaintenancePhase.Exporting) "正在导出备份" else "正在恢复备份")
                }
            }
        }
        if (phase == MaintenancePhase.PendingRestart) return
    }
    val loader = remember(context) {
        // Keep Coil's built-in local fetchers, without discovering network providers.
        ImageLoader.Builder(context).serviceLoaderEnabled(false).build()
    }
    DisposableEffect(loader) { onDispose { loader.shutdown() } }

    val database = koinInject<AdventureLogLocalDatabase>()
    val config = koinInject<LocalAmapConfigRepository>()
    val categories = koinInject<LocalCategoryRepository>()
    val attempts = remember { MutableStateFlow(0) }
    val states = remember(database, categories, config) {
        attempts.storageStates {
            withContext(Dispatchers.IO) {
                config.migrateLegacyKey(database)
                categories.initializeDefaults()
            }
        }
    }
    val storage by states.collectAsState(LocalStorageState.Opening)
    CompositionLocalProvider(LocalImageLoader provides loader) {
        when (storage) {
            LocalStorageState.Ready -> LocalAppShell()
            LocalStorageState.Opening -> StorageStatus()
            LocalStorageState.Unavailable -> StorageStatus(onRetry = { attempts.value++ })
        }
    }
}
