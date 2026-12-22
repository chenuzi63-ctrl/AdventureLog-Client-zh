package com.desarrollodroide.adventurelog.core.data

import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.domain.repository.AccountDataCache
import com.desarrollodroide.adventurelog.core.domain.repository.CollectionTripExtensions
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRecord
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRequest
import com.desarrollodroide.adventurelog.core.model.FootprintSummary
import com.desarrollodroide.adventurelog.core.model.ScenicSpotRecord
import com.desarrollodroide.adventurelog.core.model.TransportLineRecord
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripBudgetUpdateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.core.model.TripExpenseCreateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpenseUpdateRequest
import com.desarrollodroide.adventurelog.core.network.api.ChinaApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaHomeDashboardDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplatesResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripBudgetSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseListResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.toDomain
import com.desarrollodroide.adventurelog.core.network.model.china.toDto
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

    override suspend fun getCollectionTripExtensions(
        collectionId: String,
    ): Either<ApiResponse, CollectionTripExtensions> = withContext(ioDispatcher) {
        safeCall("getCollectionTripExtensions") {
            val batch = chinaApi.getCollectionTripExtensions(collectionId)
            CollectionTripExtensions(
                transportation = batch.transportation.mapValues { (_, item) ->
                    item.toDomain(ChinaTripExtKind.TRANSPORTATION).data as ChinaTripExtData.Transportation
                },
                lodging = batch.lodging.mapValues { (_, item) ->
                    item.toDomain(ChinaTripExtKind.LODGING).data as ChinaTripExtData.Lodging
                },
                location = batch.location.mapValues { (_, item) ->
                    item.toDomain(ChinaTripExtKind.LOCATION).data as ChinaTripExtData.Location
                },
            )
        }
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
                payload = data.toJsonObject(includeNulls = true),
            ).toDomain(kind)
        }
    }

    // ── F4 旅行预算 ──

    override suspend fun getTripBudget(tripId: String): Either<ApiResponse, TripBudgetSummary> =
        withContext(ioDispatcher) {
            val cacheKey = tripBudgetCacheKey(tripId)
            val result = safeCall("getTripBudget") {
                val dto = chinaApi.getTripBudget(tripId)
                if (cacheKey != null) {
                    snapshotCache?.put(
                        cacheKey,
                        dto,
                        TripBudgetSummaryDTO.serializer(),
                    )
                }
                dto.toDomain()
            }
            if (result is Either.Left && result.value.isDegradableToCache() && cacheKey != null) {
                val cached = snapshotCache?.get(
                    cacheKey,
                    TripBudgetSummaryDTO.serializer(),
                    ttlMs = null,
                )
                if (cached != null) {
                    logger.w { "Falling back to offline trip budget snapshot for key=$cacheKey" }
                    return@withContext Either.Right(cached.toDomain())
                }
            }
            result
        }

    override suspend fun patchTripBudget(
        tripId: String,
        request: TripBudgetUpdateRequest,
    ): Either<ApiResponse, TripBudgetSummary> = withContext(ioDispatcher) {
        safeCall("patchTripBudget") {
            chinaApi.patchTripBudget(tripId, request.toDto()).toDomain()
        }
    }

    override suspend fun getTripExpenses(tripId: String): Either<ApiResponse, List<TripExpense>> =
        withContext(ioDispatcher) {
            val cacheKey = tripExpensesCacheKey(tripId)
            val result = safeCall("getTripExpenses") {
                val dto = chinaApi.getTripExpenses(tripId)
                if (cacheKey != null) {
                    snapshotCache?.put(
                        cacheKey,
                        dto,
                        TripExpenseListResponseDTO.serializer(),
                    )
                }
                dto.toDomain()
            }
            if (result is Either.Left && result.value.isDegradableToCache() && cacheKey != null) {
                val cached = snapshotCache?.get(
                    cacheKey,
                    TripExpenseListResponseDTO.serializer(),
                    ttlMs = null,
                )
                if (cached != null) {
                    logger.w { "Falling back to offline trip expenses snapshot for key=$cacheKey" }
                    return@withContext Either.Right(cached.toDomain())
                }
            }
            result
        }

    override suspend fun createTripExpense(
        tripId: String,
        request: TripExpenseCreateRequest,
    ): Either<ApiResponse, TripExpense> = withContext(ioDispatcher) {
        safeCall("createTripExpense") {
            chinaApi.createTripExpense(tripId, request.toDto()).toDomain()
        }
    }

    override suspend fun patchTripExpense(
        tripId: String,
        expenseId: String,
        request: TripExpenseUpdateRequest,
    ): Either<ApiResponse, TripExpense> = withContext(ioDispatcher) {
        safeCall("patchTripExpense") {
            chinaApi.patchTripExpense(tripId, expenseId, request.toDto()).toDomain()
        }
    }

    override suspend fun deleteTripExpense(
        tripId: String,
        expenseId: String,
    ): Either<ApiResponse, Unit> = withContext(ioDispatcher) {
        safeCall("deleteTripExpense") {
            chinaApi.deleteTripExpense(tripId, expenseId)
        }
    }

    // ── F3 中国式足迹 ──

    override suspend fun getFootprintSummary(): Either<ApiResponse, FootprintSummary> =
        withContext(ioDispatcher) {
            val result = safeCall("getFootprintSummary") {
                val dto = chinaApi.getFootprintSummary()
                snapshotCache?.put(
                    FOOTPRINT_SUMMARY_KEY,
                    dto,
                    FootprintSummaryDTO.serializer(),
                )
                dto.toDomain()
            }
            if (result is Either.Left && result.value.isDegradableToCache()) {
                val cached = snapshotCache?.get(
                    FOOTPRINT_SUMMARY_KEY,
                    FootprintSummaryDTO.serializer(),
                    ttlMs = null,
                )
                if (cached != null) {
                    logger.w { "Falling back to offline footprint summary snapshot" }
                    return@withContext Either.Right(cached.toDomain())
                }
            }
            result
        }

    override suspend fun getScenicFootprints(
        level: String?,
        province: String?,
        checkedIn: Boolean?,
    ): Either<ApiResponse, List<ScenicSpotRecord>> = withContext(ioDispatcher) {
        safeCall("getScenicFootprints") {
            chinaApi.getScenicFootprints(
                level = level,
                province = province,
                checkedIn = checkedIn,
            ).toDomain()
        }
    }

    override suspend fun getTransportFootprints(
        kind: String,
    ): Either<ApiResponse, List<TransportLineRecord>> = withContext(ioDispatcher) {
        safeCall("getTransportFootprints") {
            chinaApi.getTransportFootprints(kind.trim()).toDomain()
        }
    }

    override suspend fun createFootprintCheckIn(
        request: FootprintCheckInRequest,
    ): Either<ApiResponse, FootprintCheckInRecord> = withContext(ioDispatcher) {
        safeCall("createFootprintCheckIn") {
            chinaApi.createFootprintCheckIn(request.toDto()).toDomain()
        }
    }

    override suspend fun deleteFootprintCheckIn(
        checkInId: String,
    ): Either<ApiResponse, Unit> = withContext(ioDispatcher) {
        safeCall("deleteFootprintCheckIn") {
            chinaApi.deleteFootprintCheckIn(checkInId)
        }
    }

    override suspend fun getAnnualFootprintReport(
        year: Int?,
    ): Either<ApiResponse, AnnualFootprintReport> = withContext(ioDispatcher) {
        safeCall("getAnnualFootprintReport") {
            chinaApi.getAnnualFootprintReport(year).toDomain()
        }
    }

    override suspend fun clearAccountData() {
        snapshotCache?.clearAll()
    }

    private suspend inline fun <T> safeCall(
        operation: String,
        block: suspend () -> T,
    ): Either<ApiResponse, T> = try {
        Either.Right(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        logger.e { "HTTP error in $operation: ${e.code}" }
        Either.Left(e.toApiResponse())
    } catch (e: IOException) {
        logger.w { "IO error in $operation: ${e.message}" }
        Either.Left(ApiResponse.IOException)
    } catch (e: Exception) {
        logger.e(e) { "Unexpected error in $operation: ${e.message}" }
        Either.Left(ApiResponse.HttpError)
    }

    private fun ApiResponse.isDegradableToCache(): Boolean =
        this == ApiResponse.IOException || this is ApiResponse.HttpError

    companion object {
        const val HOME_DASHBOARD_KEY: String = "home_dashboard"
        const val PACKING_TEMPLATES_KEY: String = "packing_templates"
        const val FOOTPRINT_SUMMARY_KEY: String = "footprint_summary"
        const val WEATHER_CACHE_TTL_MS: Long = 30L * 60L * 1000L
        const val PACKING_TEMPLATES_TTL_MS: Long = 24L * 60L * 60L * 1000L

        fun tripBudgetCacheKey(tripId: String): String? =
            tripId.trim().takeIf { it.isNotEmpty() }?.let { "trip_budget_$it" }

        fun tripExpensesCacheKey(tripId: String): String? =
            tripId.trim().takeIf { it.isNotEmpty() }?.let { "trip_expenses_$it" }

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
