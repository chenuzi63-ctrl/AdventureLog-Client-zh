package com.desarrollodroide.adventurelog.core.data.local

import com.desarrollodroide.adventurelog.core.common.coord.ChinaCoordTransform
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.currentEpochMillis
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.pow
import kotlin.math.round

@Serializable
enum class WeatherSource {
    OPEN_METEO,
    AMAP,
}

@Serializable
data class LocalCurrentWeather(
    val temperatureC: Double,
    val apparentTemperatureC: Double? = null,
    val weatherCode: Int? = null,
    val conditionText: String,
    val humidityPercent: Int? = null,
    val windSpeedKmh: Double? = null,
    val windDirection: String? = null,
    val adcode: String? = null,
    val city: String? = null,
    val observedAt: String? = null,
    val source: WeatherSource,
    val fetchedAtEpochMs: Long,
)

@Serializable
data class LocalWeatherForecastDay(
    val date: String,
    val conditionText: String,
    val weatherCode: Int? = null,
    val tempMinC: Double? = null,
    val tempMaxC: Double? = null,
    val dayWind: String? = null,
    val nightWind: String? = null,
)

@Serializable
data class LocalWeatherForecast(
    val adcode: String? = null,
    val city: String? = null,
    val days: List<LocalWeatherForecastDay>,
    val source: WeatherSource,
    val fetchedAtEpochMs: Long,
)

/**
 * Local weather repository combining:
 * - Default keyless channel: **Open-Meteo** (no API key required)
 * - Enhanced domestic channel: **Amap Weather WebService** (when user key is set and coordinate
 *   or 6-digit `adcode` is in China; automatically falls back to Open-Meteo on any error)
 * - TTL-aware local snapshot cache: 30 minutes for current weather, 3 hours for forecast.
 */
class LocalWeatherRepository(
    private val httpClient: HttpClient,
    private val amapConfigRepository: LocalAmapConfigRepository,
    private val snapshotCache: OfflineSnapshotCache,
    private val ioDispatcher: CoroutineDispatcher,
    private val adcodeResolver: (suspend (latitude: Double, longitude: Double) -> String?)? = null,
    private val clock: () -> Long = { currentEpochMillis() },
    private val json: Json = DefaultWeatherGeocodingJson,
) {
    suspend fun getCurrentWeather(
        latitude: Double,
        longitude: Double,
        adcode: String? = null,
        forceRefresh: Boolean = false,
    ): Result<LocalCurrentWeather> = withContext(ioDispatcher) {
        val validAdcode = adcode?.trim()?.takeIf(::isSixDigitAdcode)
        val cacheKey = buildWeatherCacheKey(
            prefix = "weather_current",
            latitude = latitude,
            longitude = longitude,
            adcode = validAdcode,
        )
        if (!forceRefresh) {
            snapshotCache.get<LocalCurrentWeather>(cacheKey, ttlMs = CURRENT_CACHE_TTL_MS)?.let {
                return@withContext Result.success(it)
            }
        }

        val fetched = runWeatherWithFallback(
            latitude = latitude,
            longitude = longitude,
            explicitAdcode = validAdcode,
            fetchAmap = { key, resolvedAdcode ->
                fetchAmapCurrentWeather(key, resolvedAdcode)
            },
            fetchOpenMeteo = {
                fetchOpenMeteoCurrentWeather(latitude, longitude, validAdcode)
            },
        )
        fetched.onSuccess { snapshotCache.put(cacheKey, it) }
        fetched
    }

    suspend fun getForecast(
        latitude: Double,
        longitude: Double,
        adcode: String? = null,
        forceRefresh: Boolean = false,
    ): Result<LocalWeatherForecast> = withContext(ioDispatcher) {
        val validAdcode = adcode?.trim()?.takeIf(::isSixDigitAdcode)
        val cacheKey = buildWeatherCacheKey(
            prefix = "weather_forecast",
            latitude = latitude,
            longitude = longitude,
            adcode = validAdcode,
        )
        if (!forceRefresh) {
            snapshotCache.get<LocalWeatherForecast>(cacheKey, ttlMs = FORECAST_CACHE_TTL_MS)?.let {
                return@withContext Result.success(it)
            }
        }

        val fetched = runWeatherWithFallback(
            latitude = latitude,
            longitude = longitude,
            explicitAdcode = validAdcode,
            fetchAmap = { key, resolvedAdcode ->
                fetchAmapForecast(key, resolvedAdcode)
            },
            fetchOpenMeteo = {
                fetchOpenMeteoForecast(latitude, longitude, validAdcode)
            },
        )
        fetched.onSuccess { snapshotCache.put(cacheKey, it) }
        fetched
    }

    private suspend fun <T> runWeatherWithFallback(
        latitude: Double,
        longitude: Double,
        explicitAdcode: String?,
        fetchAmap: suspend (key: String, adcode: String) -> T,
        fetchOpenMeteo: suspend () -> T,
    ): Result<T> {
        val amapKey = amapConfigRepository.getKey()
        val isDomestic = explicitAdcode != null || !ChinaCoordTransform.outOfChina(longitude, latitude)
        if (amapKey != null && isDomestic) {
            val resolvedAdcode = explicitAdcode ?: try {
                adcodeResolver?.invoke(latitude, longitude)?.takeIf(::isSixDigitAdcode)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (resolvedAdcode != null) {
                try {
                    return Result.success(fetchAmap(amapKey, resolvedAdcode))
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Fall back to Open-Meteo when Amap fails or returns invalid data.
                }
            }
        }
        return try {
            Result.success(fetchOpenMeteo())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchAmapCurrentWeather(key: String, adcode: String): LocalCurrentWeather {
        val response = httpClient.get(AMAP_WEATHER_URL) {
            parameter("key", key)
            parameter("city", adcode)
            parameter("extensions", "base")
            parameter("output", "JSON")
        }
        if (!response.status.isSuccess()) {
            error("Amap weather HTTP ${response.status.value}")
        }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val status = root["status"]?.jsonPrimitive?.contentOrNull
        if (status != "1") {
            val infoCode = root["infocode"]?.jsonPrimitive?.contentOrNull
            val info = root["info"]?.jsonPrimitive?.contentOrNull
            error(mapAmapErrorReason(infoCode, info))
        }
        val live = root["lives"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: error("Amap weather returned empty lives")
        val temp = live["temperature_float"]?.asCleanString()?.toDoubleOrNull()
            ?: live["temperature"]?.asCleanString()?.toDoubleOrNull()
            ?: error("Amap weather missing temperature")
        return LocalCurrentWeather(
            temperatureC = temp,
            apparentTemperatureC = null,
            weatherCode = null,
            conditionText = live["weather"]?.asCleanString().orEmpty().ifEmpty { "未知" },
            humidityPercent = live["humidity_float"]?.asCleanString()?.toDoubleOrNull()?.toInt()
                ?: live["humidity"]?.asCleanString()?.toIntOrNull(),
            windSpeedKmh = null,
            windDirection = live["winddirection"]?.asCleanString(),
            adcode = live["adcode"]?.asCleanString() ?: adcode,
            city = live["city"]?.asCleanString(),
            observedAt = live["reporttime"]?.asCleanString(),
            source = WeatherSource.AMAP,
            fetchedAtEpochMs = clock(),
        )
    }

    private suspend fun fetchAmapForecast(key: String, adcode: String): LocalWeatherForecast {
        val response = httpClient.get(AMAP_WEATHER_URL) {
            parameter("key", key)
            parameter("city", adcode)
            parameter("extensions", "all")
            parameter("output", "JSON")
        }
        if (!response.status.isSuccess()) {
            error("Amap forecast HTTP ${response.status.value}")
        }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val status = root["status"]?.jsonPrimitive?.contentOrNull
        if (status != "1") {
            val infoCode = root["infocode"]?.jsonPrimitive?.contentOrNull
            val info = root["info"]?.jsonPrimitive?.contentOrNull
            error(mapAmapErrorReason(infoCode, info))
        }
        val forecast = root["forecasts"]?.jsonArray?.firstOrNull()?.jsonObject
            ?: error("Amap forecast returned empty forecasts")
        val casts = forecast["casts"]?.jsonArray
            ?: error("Amap forecast missing casts")
        if (casts.isEmpty()) error("Amap forecast returned empty casts")
        val days = casts.mapNotNull { item ->
            val obj = item.jsonObject
            val date = obj["date"]?.asCleanString() ?: return@mapNotNull null
            LocalWeatherForecastDay(
                date = date,
                conditionText = obj["dayweather"]?.asCleanString()
                    ?: obj["nightweather"]?.asCleanString()
                    ?: "未知",
                weatherCode = null,
                tempMinC = obj["nighttemp_float"]?.asCleanString()?.toDoubleOrNull()
                    ?: obj["nighttemp"]?.asCleanString()?.toDoubleOrNull(),
                tempMaxC = obj["daytemp_float"]?.asCleanString()?.toDoubleOrNull()
                    ?: obj["daytemp"]?.asCleanString()?.toDoubleOrNull(),
                dayWind = obj["daywind"]?.asCleanString(),
                nightWind = obj["nightwind"]?.asCleanString(),
            )
        }
        if (days.isEmpty()) error("Amap forecast had no valid day entries")
        return LocalWeatherForecast(
            adcode = forecast["adcode"]?.asCleanString() ?: adcode,
            city = forecast["city"]?.asCleanString(),
            days = days,
            source = WeatherSource.AMAP,
            fetchedAtEpochMs = clock(),
        )
    }

    private suspend fun fetchOpenMeteoCurrentWeather(
        latitude: Double,
        longitude: Double,
        adcode: String?,
    ): LocalCurrentWeather {
        val response = httpClient.get(OPEN_METEO_FORECAST_URL) {
            parameter("latitude", formatCoord(latitude, 4))
            parameter("longitude", formatCoord(longitude, 4))
            parameter(
                "current",
                "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m",
            )
            parameter("timezone", "auto")
        }
        if (!response.status.isSuccess()) {
            error("Open-Meteo HTTP ${response.status.value}")
        }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val current = root["current"]?.jsonObject ?: error("Open-Meteo missing current payload")
        val temp = current["temperature_2m"]?.jsonPrimitive?.doubleOrNull
            ?: error("Open-Meteo missing temperature_2m")
        val code = current["weather_code"]?.jsonPrimitive?.intOrNull
        return LocalCurrentWeather(
            temperatureC = temp,
            apparentTemperatureC = current["apparent_temperature"]?.jsonPrimitive?.doubleOrNull,
            weatherCode = code,
            conditionText = mapWmoWeatherCode(code),
            humidityPercent = current["relative_humidity_2m"]?.jsonPrimitive?.intOrNull,
            windSpeedKmh = current["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull,
            windDirection = null,
            adcode = adcode,
            city = null,
            observedAt = current["time"]?.jsonPrimitive?.contentOrNull,
            source = WeatherSource.OPEN_METEO,
            fetchedAtEpochMs = clock(),
        )
    }

    private suspend fun fetchOpenMeteoForecast(
        latitude: Double,
        longitude: Double,
        adcode: String?,
    ): LocalWeatherForecast {
        val response = httpClient.get(OPEN_METEO_FORECAST_URL) {
            parameter("latitude", formatCoord(latitude, 4))
            parameter("longitude", formatCoord(longitude, 4))
            parameter("daily", "weather_code,temperature_2m_max,temperature_2m_min")
            parameter("forecast_days", "7")
            parameter("timezone", "auto")
        }
        if (!response.status.isSuccess()) {
            error("Open-Meteo forecast HTTP ${response.status.value}")
        }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val daily = root["daily"]?.jsonObject ?: error("Open-Meteo missing daily payload")
        val times = daily["time"]?.jsonArray ?: error("Open-Meteo missing daily time")
        val codes = daily["weather_code"]?.jsonArray
        val maxTemps = daily["temperature_2m_max"]?.jsonArray
        val minTemps = daily["temperature_2m_min"]?.jsonArray
        val days = times.indices.mapNotNull { i ->
            val date = times[i].jsonPrimitive.contentOrNull ?: return@mapNotNull null
            val code = codes?.getOrNull(i)?.jsonPrimitive?.intOrNull
            LocalWeatherForecastDay(
                date = date,
                conditionText = mapWmoWeatherCode(code),
                weatherCode = code,
                tempMinC = minTemps?.getOrNull(i)?.jsonPrimitive?.doubleOrNull,
                tempMaxC = maxTemps?.getOrNull(i)?.jsonPrimitive?.doubleOrNull,
            )
        }
        return LocalWeatherForecast(
            adcode = adcode,
            city = null,
            days = days,
            source = WeatherSource.OPEN_METEO,
            fetchedAtEpochMs = clock(),
        )
    }

    companion object {
        const val CURRENT_CACHE_TTL_MS: Long = 30L * 60L * 1000L
        const val FORECAST_CACHE_TTL_MS: Long = 3L * 60L * 60L * 1000L
        internal const val OPEN_METEO_FORECAST_URL: String = "https://api.open-meteo.com/v1/forecast"
        internal const val AMAP_WEATHER_URL: String = "https://restapi.amap.com/v3/weather/weatherInfo"
    }
}

internal fun isSixDigitAdcode(value: String): Boolean =
    value.length == 6 && value.all { it in '0'..'9' }

internal fun buildWeatherCacheKey(
    prefix: String,
    latitude: Double,
    longitude: Double,
    adcode: String?,
): String = if (adcode != null) {
    "${prefix}_adcode_$adcode"
} else {
    "${prefix}_geo_${formatCoord(latitude, 2)}_${formatCoord(longitude, 2)}"
}

internal fun formatCoord(value: Double, decimals: Int): String {
    val factor = 10.0.pow(decimals)
    val scaled = round(value * factor).toLong()
    val sign = if (scaled < 0L) "-" else ""
    val absScaled = if (scaled < 0L) -scaled else scaled
    val divisor = factor.toLong()
    val whole = absScaled / divisor
    val fraction = (absScaled % divisor).toString().padStart(decimals, '0')
    return "$sign$whole.$fraction"
}

/**
 * Safely reads a string from Amap JSON fields, returning `null` for `[]`, `null`, or blank values.
 */
internal fun JsonElement.asCleanString(): String? =
    (this as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

internal fun mapWmoWeatherCode(code: Int?): String = when (code) {
    0 -> "晴"
    1 -> "大部晴朗"
    2 -> "多云"
    3 -> "阴"
    45, 48 -> "雾"
    51, 53, 55 -> "毛毛雨"
    56, 57 -> "冻毛毛雨"
    61 -> "小雨"
    63 -> "中雨"
    65 -> "大雨"
    66, 67 -> "冻雨"
    71 -> "小雪"
    73 -> "中雪"
    75 -> "大雪"
    77 -> "雪粒"
    80, 81, 82 -> "阵雨"
    85, 86 -> "阵雪"
    95 -> "雷暴"
    96, 99 -> "雷暴伴冰雹"
    else -> "未知"
}
