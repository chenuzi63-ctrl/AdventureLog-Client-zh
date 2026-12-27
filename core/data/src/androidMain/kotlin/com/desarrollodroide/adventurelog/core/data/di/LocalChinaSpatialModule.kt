package com.desarrollodroide.adventurelog.core.data.di

import com.desarrollodroide.adventurelog.core.common.di.AdventureLogDispatchers
import com.desarrollodroide.adventurelog.core.data.local.ChinaStaticCatalogLoader
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintService
import com.desarrollodroide.adventurelog.core.data.local.LocalSpatialMatcher
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module

val localChinaSpatialModule = module {
    includes(localTripsDataModule)
    single { ChinaStaticCatalogLoader(androidContext().assets) }
    single {
        val loader = get<ChinaStaticCatalogLoader>()
        LocalSpatialMatcher { loader.provinces }
    }
    single { LocalFootprintService(get(), get(), get(named(AdventureLogDispatchers.IO))) }
}
