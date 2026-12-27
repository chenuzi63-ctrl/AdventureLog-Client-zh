package com.desarrollodroide.adventurelog

import android.app.Application
import com.desarrollodroide.adventurelog.core.data.recoverLocalBackup
import com.desarrollodroide.adventurelog.core.data.di.localBackupModule
import com.desarrollodroide.adventurelog.core.data.di.localChinaSpatialModule
import com.desarrollodroide.adventurelog.core.data.di.localPlacesDataModule
import com.desarrollodroide.adventurelog.core.data.di.localWeatherGeocodingModule
import com.desarrollodroide.adventurelog.core.database.localDatabaseModule
import com.desarrollodroide.adventurelog.di.appModule
import com.desarrollodroide.adventurelog.feature.locations.di.localLocationsFeatureModule
import com.desarrollodroide.adventurelog.feature.settings.di.localFootprintsSettingsModule
import com.desarrollodroide.adventurelog.feature.world.di.localFootprintsModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class AdventureLogApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        recoverLocalBackup(this)
        startKoin {
            if (BuildConfig.DEBUG) androidLogger()
            androidContext(applicationContext)
            modules(
                appModule,
                localDatabaseModule,
                localPlacesDataModule,
                localChinaSpatialModule,
                localWeatherGeocodingModule,
                localBackupModule,
                localLocationsFeatureModule,
                localFootprintsModule,
                localFootprintsSettingsModule,
            )
        }
    }
}
