package com.desarrollodroide.adventurelog.core.data.di

import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaAttachmentRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaStorage
import com.desarrollodroide.adventurelog.core.data.LocalTrailRepository
import com.desarrollodroide.adventurelog.core.data.LocalVisitRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val localPlacesDataModule = module {
    single { LocalMediaStorage(androidContext().filesDir) }
    single { LocalCategoryRepository(get()).apply { initializeDefaults() } }
    single { LocalLocationRepository(get(), get()) }
    single { LocalVisitRepository(get(), get()) }
    single { LocalTrailRepository(get(), get()) }
    single { LocalMediaAttachmentRepository(get(), get()) }
}
