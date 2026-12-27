package com.desarrollodroide.adventurelog.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

const val LOCAL_DATABASE_NAME = "adventurelog-local.db"

val localDatabaseModule = module {
    single<SqlDriver> {
        AndroidSqliteDriver(
            AdventureLogLocalDatabase.Schema,
            androidContext(),
            LOCAL_DATABASE_NAME,
            callback = object : AndroidSqliteDriver.Callback(AdventureLogLocalDatabase.Schema) {
                override fun onConfigure(db: SupportSQLiteDatabase) {
                    super.onConfigure(db)
                    db.setForeignKeyConstraintsEnabled(true)
                }
            },
        )
    }
    single { AdventureLogLocalDatabase(get<SqlDriver>()) }
}
