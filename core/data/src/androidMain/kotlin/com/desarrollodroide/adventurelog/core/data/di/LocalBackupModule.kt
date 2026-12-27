package com.desarrollodroide.adventurelog.core.data.di

import android.database.sqlite.SQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import com.desarrollodroide.adventurelog.core.data.LocalBackupManager
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.LOCAL_DATABASE_NAME
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val localBackupModule = module {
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
            integrityCheck = { file ->
                SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                    db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                        cursor.moveToFirst() && cursor.getString(0) == "ok" && !cursor.moveToNext()
                    }
                }
            },
            closeDatabase = driver::close,
            resolver = context.contentResolver,
        )
    }
}
