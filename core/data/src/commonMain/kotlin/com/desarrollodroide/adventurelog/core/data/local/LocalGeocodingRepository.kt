package com.desarrollodroide.adventurelog.core.data.local

import com.desarrollodroide.adventurelog.core.common.coord.ChinaCoordTransform
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.currentEpochMillis
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
enum class GeocodingSource {
    OSM_NOMINATIM,
    AMAP,
}

@Serializable
data class LocalPoiResult(
    val id: String? = null,
    val name: String,
    val address: String? = null,
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val adcode: String? = null,
    val province: String? = null,
    val city: String? = null,
    val district: String? = null,
    val category: String? = null,
    val source: GeocodingSource,
)

@Serializable
data class LocalReverseGeocodeResult(
    val displayName: String,
    val province: String? = null,
    val city: String? = null,
    val district: String? = null,
    val adcode: String? = null,
    val countryCode: String? = null,
    val latitude: Double,
    val longitude: Double,
    val source: GeocodingSource,
    val fetchedAtEpochMs: Long,
)

/**
 * Local POI search and reverse-geocoding repository combining:
 * - Default keyless channel: **OSM Nominatim** (with compliant `User-Agent`)
 * - Enhanced domestic channel: **Amap WebService** (when user key is set; converts GCJ-02 <->
 *   WGS-84 at the API boundary and returns 6-digit `adcode`; automatically falls back to OSM)
 * - TTL-aware reverse-geocode cache: 10 minutes keyed by rounded coordinates.
 */
class LocalGeocodingRepository(
    private val httpClient: HttpClient,
    private val amapConfigRepository: LocalAmapConfigRepository,
    private val snapshotCache: OfflineSnapshotCache,
    private val ioDispatcher: CoroutineDispatcher,
    private val userAgent: String = NOMINATIM_USER_AGENT,
    private val clock: () -> Long = { currentEpochMillis() },
    private val json: Json = DefaultWeatherGeocodingJson,
) {
    suspend fun searchPoi(
        query: String,
        city: String? = null,
        limit: Int = 10,
    ): Result<List<LocalPoiResult>> = withContext(ioDispatcher) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
        val safeLimit = limit.coerceIn(1, 25)

        val amapKey = amapConfigRepository.getKey()
        if (amapKey != null) {
            try {
                return@withContext Result.success(fetchAmapPoi(amapKey, trimmed, city, safeLimit))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Fall back to OSM Nominatim when Amap fails or returns invalid data.
            }
        }

        try {
            Result.success(fetchNominatimPoi(trimmed, safeLimit))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reverseGeocode(
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false,
    ): Result<LocalReverseGeocodeResult> = withContext(ioDispatcher) {
        val cacheKey = "geocode_rev_${formatCoord(latitude, 4)}_${formatCoord(longitude, 4)}"
        if (!forceRefresh) {
            snapshotCache.get<LocalReverseGeocodeResult>(
                key = cacheKey,
                ttlMs = REVERSE_GEOCODE_CACHE_TTL_MS,
            )?.let { return@withContext Result.success(it) }
        }

        val amapKey = amapConfigRepository.getKey()
        val isDomestic = !ChinaCoordTransform.outOfChina(longitude, latitude)
        val fetched = if (amapKey != null && isDomestic) {
            try {
                Result.success(fetchAmapReverseGeocode(amapKey, latitude, longitude))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                fetchNominatimReverseGeocodeResult(latitude, longitude)
            }
        } else {
            fetchNominatimReverseGeocodeResult(latitude, longitude)
        }
        fetched.onSuccess { snapshotCache.put(cacheKey, it) }
        fetched
    }

    private suspend fun fetchNominatimReverseGeocodeResult(
        latitude: Double,
        longitude: Double,
    ): Result<LocalReverseGeocodeResult> = try {
        Result.success(fetchNominatimReverseGeocode(latitude, longitude))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun fetchAmapPoi(
        key: String,
        query: String,
        city: String?,
        limit: Int,
    ): List<LocalPoiResult> {
        val response = httpClient.get(AMAP_POI_SEARCH_URL) {
            parameter("key", key)
            parameter("keywords", query)
            parameter("offset", limit.toString())
            parameter("page", "1")
            parameter("extensions", "base")
            if (!city.isNullOrBlank()) {
                parameter("city", city.trim())
            }
        }
        if (!response.status.isSuccess()) {
            error("Amap POI HTTP ${response.status.value}")
        }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val status = root["status"]?.asCleanString()
        if (status != "1") {
            error(mapAmapErrorReason(root["infocode"]?.asCleanString(), root["info"]?.asCleanString()))
        }
        val pois = root["pois"]?.jsonArray ?: return emptyList()
        return pois.mapNotNull { element ->
            val obj = element.jsonObject
            val locParts = obj["location"]?.asCleanString()?.split(',') ?: return@mapNotNull null
            if (locParts.size != 2) return@mapNotNull null
            val gcjLng = locParts[0].trim().toDoubleOrNull() ?: return@mapNotNull null
            val gcjLat = locParts[1].trim().toDoubleOrNull() ?: return@mapNotNull null
            val (wgsLng, wgsLat) = ChinaCoordTransform.gcj02ToWgs84(gcjLng, gcjLat)
            val name = obj["name"]?.asCleanString() ?: return@mapNotNull null
            val province = obj["pname"]?.asCleanString()
            val cityName = obj["cityname"]?.asCleanString()
            val district = obj["adname"]?.asCleanString()
            val address = obj["address"]?.asCleanString()
            val display = listOfNotNull(province, cityName, district, address, name)
                .distinct()
                .joinToString(" ")
            LocalPoiResult(
                id = obj["id"]?.asCleanString(),
                name = name,
                address = address,
                displayName = display.ifEmpty { name },
                latitude = wgsLat,
                longitude = wgsLng,
                adcode = obj["adcode"]?.asCleanString()?.takeIf(::isSixDigitAdcode),
                province = province,
                city = cityName,
                district = district,
                category = obj["type"]?.asCleanString(),
                source = GeocodingSource.AMAP,
            )
        }
    }

    private suspend fun fetchAmapReverseGeocode(
        key: String,
        wgsLat: Double,
        wgsLng: Double,
    ): LocalReverseGeocodeResult {
        val (gcjLng, gcjLat) = ChinaCoordTransform.wgs84ToGcj02(wgsLng, wgsLat)
        val response = httpClient.get(AMAP_REGEO_URL) {
            parameter("key", key)
            parameter("location", "${formatCoord(gcjLng, 6)},${formatCoord(gcjLat, 6)}")
            parameter("extensions", "base")
            parameter("output", "JSON")
        }
        if (!response.status.isSuccess()) {
            error("Amap regeo HTTP ${response.status.value}")
        }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val status = root["status"]?.asCleanString()
        if (status != "1") {
            error(mapAmapErrorReason(root["infocode"]?.asCleanString(), root["info"]?.asCleanString()))
        }
        val regeocode = root["regeocode"]?.jsonObject ?: error("Amap regeo missing regeocode object")
        val addr = regeocode["addressComponent"]?.jsonObject
        val province = addr?.get("province")?.asCleanString()
        val district = addr?.get("district")?.asCleanString()
        // Amap returns an empty JSON array [] for direct-administered municipalities (e.g. Beijing).
        val city = addr?.get("city")?.asCleanString() ?: province
        val adcode = addr?.get("adcode")?.asCleanString()?.takeIf(::isSixDigitAdcode)
        val displayName = regeocode["formatted_address"]?.asCleanString()
            ?: listOfNotNull(province, city, district).distinct().joinToString("")
        return LocalReverseGeocodeResult(
            displayName = displayName,
            province = province,
            city = city,
            district = district,
            adcode = adcode,
            countryCode = "CN",
            latitude = wgsLat,
            longitude = wgsLng,
            source = GeocodingSource.AMAP,
            fetchedAtEpochMs = clock(),
        )
    }

    private suspend fun fetchNominatimPoi(query: String, limit: Int): List<LocalPoiResult> {
        val response = httpClient.get(NOMINATIM_SEARCH_URL) {
            header(HttpHeaders.UserAgent, userAgent)
            parameter("q", query)
            parameter("format", "jsonv2")
            parameter("addressdetails", "1")
            parameter("limit", limit.toString())
        }
        if (!response.status.isSuccess()) {
            error("OSM Nominatim search HTTP ${response.status.value}")
        }
        val array = json.parseToJsonElement(response.bodyAsText()).jsonArray
        return array.mapNotNull { element ->
            val obj = element.jsonObject
            val lat = obj["lat"]?.jsonPrimitive?.doubleOrNull
                ?: obj["lat"]?.asCleanString()?.toDoubleOrNull()
                ?: return@mapNotNull null
            val lng = obj["lon"]?.jsonPrimitive?.doubleOrNull
                ?: obj["lon"]?.asCleanString()?.toDoubleOrNull()
                ?: return@mapNotNull null
            val displayName = obj["display_name"]?.asCleanString() ?: return@mapNotNull null
            val name = obj["name"]?.asCleanString() ?: displayName.substringBefore(',').trim()
            val addr = obj["address"]?.jsonObject
            LocalPoiResult(
                id = obj["place_id"]?.asCleanString(),
                name = name,
                address = displayName,
                displayName = displayName,
                latitude = lat,
                longitude = lng,
                adcode = null,
                province = addr?.get("state")?.asCleanString(),
                city = addr?.get("city")?.asCleanString()
                    ?: addr?.get("town")?.asCleanString()
                    ?: addr?.get("county")?.asCleanString(),
                district = addr?.get("suburb")?.asCleanString()
                    ?: addr?.get("city_district")?.asCleanString()
                    ?: addr?.get("district")?.asCleanString(),
                category = obj["type"]?.asCleanString(),
                source = GeocodingSource.OSM_NOMINATIM,
            )
        }
    }

    private suspend fun fetchNominatimReverseGeocode(
        latitude: Double,
        longitude: Double,
    ): LocalReverseGeocodeResult {
        val response = httpClient.get(NOMINATIM_REVERSE_URL) {
            header(HttpHeaders.UserAgent, userAgent)
            parameter("lat", formatCoord(latitude, 6))
            parameter("lon", formatCoord(longitude, 6))
            parameter("format", "jsonv2")
            parameter("addressdetails", "1")
        }
        if (!response.status.isSuccess()) {
            error("OSM Nominatim reverse HTTP ${response.status.value}")
        }
        val obj = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val addr = obj["address"]?.jsonObject
        return LocalReverseGeocodeResult(
            displayName = obj["display_name"]?.asCleanString().orEmpty(),
            province = addr?.get("state")?.asCleanString(),
            city = addr?.get("city")?.asCleanString()
                ?: addr?.get("town")?.asCleanString()
                ?: addr?.get("county")?.asCleanString(),
            district = addr?.get("suburb")?.asCleanString()
                ?: addr?.get("city_district")?.asCleanString()
                ?: addr?.get("district")?.asCleanString(),
            adcode = null,
            countryCode = addr?.get("country_code")?.asCleanString()?.uppercase(),
            latitude = latitude,
            longitude = longitude,
            source = GeocodingSource.OSM_NOMINATIM,
            fetchedAtEpochMs = clock(),
        )
    }

    companion object {
        const val REVERSE_GEOCODE_CACHE_TTL_MS: Long = 10L * 60L * 1000L
        const val NOMINATIM_USER_AGENT: String =
            "AdventureLogLocal/1.0 (https://github.com/seanmazzarella/adventurelog; local-offline-app)"
        internal const val NOMINATIM_SEARCH_URL: String = "https://nominatim.openstreetmap.org/search"
        internal const val NOMINATIM_REVERSE_URL: String = "https://nominatim.openstreetmap.org/reverse"
        internal const val AMAP_POI_SEARCH_URL: String = "https://restapi.amap.com/v3/place/text"
        internal const val AMAP_REGEO_URL: String = "https://restapi.amap.com/v3/geocode/regeo"
    }
}
