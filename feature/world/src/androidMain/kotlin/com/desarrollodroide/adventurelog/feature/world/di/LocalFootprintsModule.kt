package com.desarrollodroide.adventurelog.feature.world.di

import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val localFootprintsModule = module {
    viewModel {
        LocalFootprintsViewModel(
            footprintService = get(),
            chinaExtRepository = get(),
            catalogLoader = get(),
        )
    }
}
