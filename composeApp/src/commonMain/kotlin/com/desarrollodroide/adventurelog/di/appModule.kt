package com.desarrollodroide.adventurelog.di

import com.desarrollodroide.adventurelog.core.data.di.localSettingsModule
import org.koin.dsl.module

// Keep the session-restoring network repositories out of the local process.
val appModule = module {
    includes(localSettingsModule)
}
