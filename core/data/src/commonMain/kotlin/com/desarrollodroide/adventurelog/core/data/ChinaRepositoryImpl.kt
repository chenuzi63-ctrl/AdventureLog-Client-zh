package com.desarrollodroide.adventurelog.core.data

import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.domain.repository.AccountDataCache
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.network.api.ChinaApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaHomeDashboardDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplatesResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.toDomain
import com.desarrollodroide.adventurelog.core.network.model.china.toJsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.io.IOException

/**
 * Repository bridging [ChinaApi] (`/api/china/` endpoints) with [OfflineSnapshotCache] for weak-network
 * resilience and [AccountDataCache] so sign-out wipes persisted snapshots cleanly.
 */
class ChinaRepositoryImpl(
    private val chinaApi: ChinaApi,
    private val snapshotCache: OfflineSnapshotCache? = null,
    private val ioDispatcher: CoroutineDispatcher,
) : ChinaRepository, AccountDataCache {

    private val logger = Logger.withTag("ChinaRepository")

    override suspend fun searchPoi(
        query: String,
        city: String?,
        page: Int,
        size: Int,
    ): Either<ApiResponse, ChinaPoiSearchResult> = withContext(ioDispatcher) {
        safeCall("searchPoi") {
            chinaApi.searchPoi(query = query, city = city, page = page, size = size).toDomain()
        }
    }

    override suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
    ): Either<ApiResponse, ChinaReverseGeocodeResult> = withContext(ioDispatcher) {
        safeCall("reverseGeocode") {
            chinaApi.reverseGeocode(lat = lat, lon = lon).toDomain()
        }
    }

    override suspend fun getWeather(
        adcode: String?,
        city: String?,
    ): Either<ApiResponse, ChinaWeather> = withContext(ioDispatcher) {
        val cacheKey = weatherCacheKey(adcode, city)
        val fresh = cacheKey?.let {
            snapshotCache?.get(it, ChinaWeatherResponseDTO.serializer(), ttlMs = WEATHER_CACHE_TTL_MS)
        }
        if (fresh != null) {
            return@withContext Either.Right(fresh.toDomain())
        }
        val result = safeCall("getWeather") {
            val dto = chinaApi.getWeather(adcode = adcode, city = city)
            if (cacheKey != null) {
                snapshotCache?.put(cacheKey, dto, ChinaWeatherResponseDTO.serializer())
            }
            dto.toDomain()
        }
        if (result is Either.Left && result.value.isDegradableToCache() && cacheKey != null) {
            val stale = snapshotCache?.get(cacheKey, ChinaWeatherResponseDTO.serializer(), ttlMs = null)
            if (stale != null) {
                logger.w { "Falling back to stale weather snapshot for key=$cacheKey" }
                return@withContext Either.Right(stale.toDomain())
            }
        }
        result
    }

    override suspend fun getPackingTemplates(): Either<ApiResponse, List<ChinaPackingTemplate>> =
        withContext(ioDispatcher) {
            val fresh = snapshotCache?.get(
                PACKING_TEMPLATES_KEY,
                ChinaPackingTemplatesResponseDTO.serializer(),
                ttlMs = PACKING_TEMPLATES_TTL_MS,
            )
            if (fresh != null) {
                return@withContext Either.Right(fresh.templates.map { it.toDomain() })
            }
            val result = safeCall("getPackingTemplates") {
                val dto = chinaApi.getPackingTemplates()
                snapshotCache?.put(
                    PACKING_TEMPLATES_KEY,
                    dto,
                    ChinaPackingTemplatesResponseDTO.serializer(),
                )
                dto.templates.map { it.toDomain() }
            }
            if (result is Either.Left && result.value.isDegradableToCache()) {
                val stale = snapshotCache?.get(
                    PACKING_TEMPLATES_KEY,
                    ChinaPackingTemplatesResponseDTO.serializer(),
                    ttlMs = null,
                )
                if (stale != null) {
                    logger.w { "Falling back to stale packing templates snapshot" }
                    return@withContext Either.Right(stale.templates.map { it.toDomain() })
                }
            }
            result
        }

    override suspend fun getHomeDashboard(): Either<ApiResponse, ChinaHomeDashboard> =
        withContext(ioDispatcher) {
            val result = safeCall("getHomeDashboard") {
                val dto = chinaApi.getHomeDashboard()
                snapshotCache?.put(
                    HOME_DASHBOARD_KEY,
                    dto,
                    ChinaHomeDashboardDTO.serializer(),
                )
                dto.toDomain()
            }
            if (result is Either.Left && result.value.isDegradableToCache()) {
                val cached = snapshotCache?.get(
                    HOME_DASHBOARD_KEY,
                    ChinaHomeDashboardDTO.serializer(),
                    ttlMs = null,
                )
                if (cached != null) {
                    logger.w { "Falling back to offline home dashboard snapshot" }
                    return@withContext Either.Right(cached.toDomain())
                }
            }
            result
        }

    override suspend fun getTripExt(
        kind: ChinaTripExtKind,
        id: String,
    ): Either<ApiResponse, ChinaTripExt> = withContext(ioDispatcher) {
        safeCall("getTripExt") {
            chinaApi.getTripExt(kind = kind.pathSegment, id = id).toDomain(kind)
        }
    }

    override suspend fun patchTripExt(
        kind: ChinaTripExtKind,
        id: String,
        data: ChinaTripExtData,
    ): Either<ApiResponse, ChinaTripExt> = withContext(ioDispatcher) {
        safeCall("patchTripExt") {
            chinaApi.patchTripExt(
                kind = kind.pathSegment,
                id = id,
                payload = data.toJsonObject(),
            ).toDomain(kind)
        }
    }

    override fun clearAccountData() {
        snapshotCache?.clearAll()
    }

    private suspend inline fun <T> safeCall(
        operation: String,
        block: () -> T,
    ): Either<ApiResponse, T> = try {
        Either.Right(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        logger.e { "HTTP error in $operation: ${e.code}" }
        Either.Left(
            when (e.code) {
                401 -> ApiResponse.InvalidCredentials
                403 -> ApiResponse.Forbidden
                else -> ApiResponse.HttpError
            }
        )
    } catch (e: IOException) {
        logger.w { "IO error in $operation: ${e.message}" }
        Either.Left(ApiResponse.IOException)
    } catch (e: Exception) {
        logger.e(e) { "Unexpected error in $operation: ${e.message}" }
        Either.Left(ApiResponse.HttpError)
    }

    private fun ApiResponse.isDegradableToCache(): Boolean =
        this == ApiResponse.IOException || this == ApiResponse.HttpError

    companion object {
        const val HOME_DASHBOARD_KEY: String = "home_dashboard"
        const val PACKING_TEMPLATES_KEY: String = "packing_templates"
        const val WEATHER_CACHE_TTL_MS: Long = 30L * 60L * 1000L
        const val PACKING_TEMPLATES_TTL_MS: Long = 24L * 60L * 60L * 1000L

        internal fun weatherCacheKey(adcode: String?, city: String?): String? {
            val cleanAdcode = adcode?.trim()?.takeIf { it.isNotEmpty() }
            val cleanCity = city?.trim()?.takeIf { it.isNotEmpty() }
            return when {
                cleanAdcode != null -> "weather_$cleanAdcode"
                cleanCity != null -> "weather_$cleanCity"
                else -> null
            }
        }
    }
}
