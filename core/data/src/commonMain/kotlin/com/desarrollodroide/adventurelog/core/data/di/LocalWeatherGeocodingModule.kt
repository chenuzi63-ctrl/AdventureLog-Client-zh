package com.desarrollodroide.adventurelog.core.data.di

import com.desarrollodroide.adventurelog.core.common.di.AdventureLogDispatchers
import com.desarrollodroide.adventurelog.core.common.di.commonModule
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotStore
import com.desarrollodroide.adventurelog.core.data.local.DefaultWeatherGeocodingJson
import com.desarrollodroide.adventurelog.core.data.local.LocalAmapConfigRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalGeocodingRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalWeatherRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import org.koin.core.qualifier.named
import org.koin.dsl.module

const val WEATHER_GEOCODING_HTTP_CLIENT = "weather_geocoding_http_client"
const val WEATHER_GEOCODING_CACHE = "weather_geocoding_cache"

private class InMemoryWeatherGeocodingStore : OfflineSnapshotStore {
    private val entries = mutableMapOf<String, String>()

    override fun readText(sanitizedKey: String): String? = entries[sanitizedKey]

    override fun writeTextAtomically(sanitizedKey: String, content: String) {
        entries[sanitizedKey] = content
    }

    override fun delete(sanitizedKey: String): Boolean = entries.remove(sanitizedKey) != null

    override fun deleteAll() {
        entries.clear()
    }
}

/**
 * Standalone DI module for Phase 3-1B weather, POI/reverse-geocoding, and Amap key config
 * repositories. Kept separate from `AdventureLogApplication.kt` until the integration merge.
 *
 * Host apps may optionally provide a file-backed [OfflineSnapshotCache] under
 * [WEATHER_GEOCODING_CACHE]; otherwise an in-memory store is used by default.
 */
val localWeatherGeocodingModule = module {
    includes(commonModule)

    single(named(WEATHER_GEOCODING_HTTP_CLIENT)) {
        HttpClient {
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 15_000
                requestTimeoutMillis = 20_000
            }
        }
    }

    single {
        LocalAmapConfigRepository(
            database = get(),
            httpClient = get(named(WEATHER_GEOCODING_HTTP_CLIENT)),
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
            json = DefaultWeatherGeocodingJson,
        )
    }

    single {
        val cache = getOrNull<OfflineSnapshotCache>(named(WEATHER_GEOCODING_CACHE))
            ?: OfflineSnapshotCache(
                store = InMemoryWeatherGeocodingStore(),
                json = DefaultWeatherGeocodingJson,
                ioDispatcher = get(named(AdventureLogDispatchers.IO)),
            )
        LocalGeocodingRepository(
            httpClient = get(named(WEATHER_GEOCODING_HTTP_CLIENT)),
            amapConfigRepository = get(),
            snapshotCache = cache,
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
            json = DefaultWeatherGeocodingJson,
        )
    }

    single {
        val cache = getOrNull<OfflineSnapshotCache>(named(WEATHER_GEOCODING_CACHE))
            ?: OfflineSnapshotCache(
                store = InMemoryWeatherGeocodingStore(),
                json = DefaultWeatherGeocodingJson,
                ioDispatcher = get(named(AdventureLogDispatchers.IO)),
            )
        val geocodingRepository: LocalGeocodingRepository = get()
        LocalWeatherRepository(
            httpClient = get(named(WEATHER_GEOCODING_HTTP_CLIENT)),
            amapConfigRepository = get(),
            snapshotCache = cache,
            ioDispatcher = get(named(AdventureLogDispatchers.IO)),
            adcodeResolver = { lat, lng ->
                geocodingRepository.reverseGeocode(lat, lng).getOrNull()?.adcode
            },
            json = DefaultWeatherGeocodingJson,
        )
    }
}
