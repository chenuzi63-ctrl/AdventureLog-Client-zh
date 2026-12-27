package com.desarrollodroide.adventurelog.feature.locations.di

import com.desarrollodroide.adventurelog.feature.locations.local.LocalPlacesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val localLocationsFeatureModule = module {
    viewModel {
        LocalPlacesViewModel(
            locationRepository = get(),
            categoryRepository = get(),
            visitRepository = get(),
            mediaAttachmentRepository = get(),
            mediaStorage = get(),
            geocodingRepository = getOrNull(),
            footprintService = getOrNull(),
            staticCatalogLoader = getOrNull(),
            amapConfigRepository = getOrNull(),
            chinaExtRepository = getOrNull(),
        )
    }
}
