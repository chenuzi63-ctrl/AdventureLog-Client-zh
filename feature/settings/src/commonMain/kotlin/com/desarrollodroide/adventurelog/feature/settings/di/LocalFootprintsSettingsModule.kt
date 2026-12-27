package com.desarrollodroide.adventurelog.feature.settings.di

import com.desarrollodroide.adventurelog.feature.settings.domain.resolveLocalBackupGateway
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.LocalSettingsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * 纯本地设置独立 Koin 模块。
 */
val localFootprintsSettingsModule = module {
    viewModel {
        LocalSettingsViewModel(
            settingsRepository = get(),
            amapConfigRepository = getOrNull(),
            localBackupGateway = resolveLocalBackupGateway(),
        )
    }
}
