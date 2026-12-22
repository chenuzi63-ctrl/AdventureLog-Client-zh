package com.desarrollodroide.adventurelog.di

import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Bindings only the Android Compose UI uses. Started next to [appModule]. */
val androidUiModule = module {
    single<OfflineSnapshotCache> {
        OfflineSnapshotCache(androidContext())
    }
}
