package com.desarrollodroide.adventurelog

import android.database.sqlite.SQLiteException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.feature.home.ui.screen.LocalStorageState
import com.desarrollodroide.adventurelog.feature.home.ui.screen.MainShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

@Composable
fun App() {
    val database = koinInject<AdventureLogLocalDatabase>()
    val storage by produceState(LocalStorageState.Opening, database) {
        value = withContext(Dispatchers.IO) {
            try {
                // AndroidSqliteDriver opens and creates the schema on first access.
                database.localMetaQueries.selectByKey("version").executeAsOneOrNull()
                LocalStorageState.Ready
            } catch (_: SQLiteException) {
                LocalStorageState.Unavailable
            }
        }
    }
    MainShell(storage)
}
