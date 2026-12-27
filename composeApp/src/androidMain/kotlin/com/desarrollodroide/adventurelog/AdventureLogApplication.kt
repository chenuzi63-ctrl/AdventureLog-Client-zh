package com.desarrollodroide.adventurelog

import android.app.Application
import com.desarrollodroide.adventurelog.core.data.di.localPlacesDataModule
import com.desarrollodroide.adventurelog.core.data.di.localTripsDataModule
import com.desarrollodroide.adventurelog.core.database.localDatabaseModule
import com.desarrollodroide.adventurelog.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class AdventureLogApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            if (BuildConfig.DEBUG) androidLogger()
            androidContext(applicationContext)
            modules(appModule, localDatabaseModule, localPlacesDataModule, localTripsDataModule)
        }
    }
}
