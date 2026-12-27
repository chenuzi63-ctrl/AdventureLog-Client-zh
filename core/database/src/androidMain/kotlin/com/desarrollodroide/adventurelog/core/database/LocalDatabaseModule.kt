package com.desarrollodroide.adventurelog.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val localDatabaseModule = module {
    single {
        val driver = AndroidSqliteDriver(
            AdventureLogLocalDatabase.Schema,
            androidContext(),
            "adventurelog-local.db",
            callback = object : AndroidSqliteDriver.Callback(AdventureLogLocalDatabase.Schema) {
                override fun onConfigure(db: SupportSQLiteDatabase) {
                    super.onConfigure(db)
                    db.setForeignKeyConstraintsEnabled(true)
                }
            },
        )
        AdventureLogLocalDatabase(driver)
    }
}
