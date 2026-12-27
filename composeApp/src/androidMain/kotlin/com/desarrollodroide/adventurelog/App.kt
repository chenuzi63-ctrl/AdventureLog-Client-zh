package com.desarrollodroide.adventurelog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import coil3.serviceLoaderEnabled
import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.feature.home.ui.screen.LocalAppShell
import com.desarrollodroide.adventurelog.feature.home.ui.screen.LocalStorageState
import com.desarrollodroide.adventurelog.feature.home.ui.screen.StorageStatus
import com.desarrollodroide.adventurelog.feature.home.ui.screen.storageStates
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

@Composable
fun App() {
    val context = LocalContext.current.applicationContext
    val loader = remember(context) {
        // Keep Coil's built-in local fetchers, without discovering network providers.
        ImageLoader.Builder(context).serviceLoaderEnabled(false).build()
    }
    DisposableEffect(loader) { onDispose { loader.shutdown() } }

    val database = koinInject<AdventureLogLocalDatabase>()
    val categories = koinInject<LocalCategoryRepository>()
    val attempts = remember { MutableStateFlow(0) }
    val states = remember(database, categories) {
        attempts.storageStates {
            withContext(Dispatchers.IO) {
                database.localMetaQueries.selectByKey("version").executeAsOneOrNull()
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
