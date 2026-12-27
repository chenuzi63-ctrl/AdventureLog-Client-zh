package com.desarrollodroide.adventurelog.core.data.di

import com.desarrollodroide.adventurelog.core.common.di.AdventureLogDispatchers
import com.desarrollodroide.adventurelog.core.common.di.commonModule
import com.desarrollodroide.adventurelog.core.data.local.LocalChinaExtRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalFinanceRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalHomeDashboardRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalItineraryRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalPlanningRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalTravelRepository
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Standalone DI module for Phase 2 B-line local trip, planning, travel, finance, China ext,
 * and home dashboard repositories. Kept separate from [dataModule] until integration merge.
 */
val localTripsDataModule = module {
    includes(commonModule)
    single {
        LocalCollectionRepository(
            database = get(),
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
        )
    }
    single {
        LocalItineraryRepository(
            database = get(),
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
        )
    }
    single {
        LocalTravelRepository(
            database = get(),
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
        )
    }
    single {
        LocalPlanningRepository(
            database = get(),
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
        )
    }
    single {
        LocalFinanceRepository(
            database = get(),
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
        )
    }
    single {
        LocalChinaExtRepository(
            database = get(),
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
        )
    }
    single {
        LocalHomeDashboardRepository(
            database = get(),
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
        )
    }
}
