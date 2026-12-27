package com.desarrollodroide.adventurelog.core.data.di

import app.cash.sqldelight.db.SqlDriver
import com.desarrollodroide.adventurelog.core.data.LocalBackupManager
import com.desarrollodroide.adventurelog.core.data.local.AmapKeyStore
import com.desarrollodroide.adventurelog.core.data.local.AmapPreferences
import com.desarrollodroide.adventurelog.core.data.validateSnapshot
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.LOCAL_DATABASE_NAME
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val localBackupModule = module {
    single<AmapKeyStore> { AmapPreferences(androidContext().getSharedPreferences("amap_private", 0)) }
    single {
        val context = androidContext()
        val driver = get<SqlDriver>()
        LocalBackupManager(
            database = context.getDatabasePath(LOCAL_DATABASE_NAME),
            filesDir = context.filesDir,
            appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
            schemaVersion = AdventureLogLocalDatabase.Schema.version,
            vacuumInto = { path ->
                driver.execute(null, "VACUUM INTO ?", 1) { bindString(0, path) }.value
            },
            validate = ::validateSnapshot,
            closeDatabase = driver::close,
            resolver = context.contentResolver,
        )
    }
}
