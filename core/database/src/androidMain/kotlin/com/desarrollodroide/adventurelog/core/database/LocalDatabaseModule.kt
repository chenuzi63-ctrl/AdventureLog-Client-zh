package com.desarrollodroide.adventurelog.core.database

import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val localDatabaseModule = module {
    single {
        val driver = AndroidSqliteDriver(
            AdventureLogLocalDatabase.Schema,
            androidContext(),
            "adventurelog-local.db",
        )
        AdventureLogLocalDatabase(driver)
    }
}
