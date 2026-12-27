package com.desarrollodroide.adventurelog.feature.home.ui.screen

import com.desarrollodroide.adventurelog.core.data.local.LocalCurrentWeather
import com.desarrollodroide.adventurelog.core.data.local.LocalHomeDashboardSnapshot
import com.desarrollodroide.adventurelog.core.data.local.LocalWeatherForecast
import com.desarrollodroide.adventurelog.core.data.local.LocalWeatherForecastDay
import com.desarrollodroide.adventurelog.core.data.local.WeatherSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class LocalStorageState { Opening, Ready, Unavailable }

fun Flow<Int>.storageStates(open: suspend () -> Unit): Flow<LocalStorageState> = transform {
    emit(LocalStorageState.Opening)
    val result = try {
        open()
        LocalStorageState.Ready
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        LocalStorageState.Unavailable
    }
    emit(result)
}

internal sealed interface DashboardState {
    data object Loading : DashboardState
    data object Failed : DashboardState
    data class Content(
        val locations: Long,
        val visited: Long,
        val trips: Long,
        val provinces: Long,
        val cities: Long,
        val recent: List<String>,
    ) : DashboardState
}

internal fun Flow<LocalHomeDashboardSnapshot>.dashboardStates(): Flow<DashboardState> =
    map<LocalHomeDashboardSnapshot, DashboardState> {
        DashboardState.Content(
            it.totalLocations, it.visitedLocations, it.totalCollections,
            it.footprintStats.provincesCount, it.footprintStats.citiesCount,
            it.recentCollections.map { trip -> trip.name },
        )
    }.catch { emit(DashboardState.Failed) }

internal const val DEFAULT_WEATHER_LATITUDE: Double = 39.9042
internal const val DEFAULT_WEATHER_LONGITUDE: Double = 116.4074
internal const val DEFAULT_WEATHER_CITY_LABEL: String = "北京"
internal const val DEFAULT_WEATHER_REFERENCE_TAG: String = "默认参考"
internal const val OFFLINE_WEATHER_MESSAGE: String = "当前离线，已隐藏实时天气（点击重试）"

internal data class LocalWeatherCoordinateCandidate(
    val name: String,
    val latitude: Double?,
    val longitude: Double?,
    val adcode: String? = null,
)

internal data class HomeWeatherTarget(
    val latitude: Double,
    val longitude: Double,
    val adcode: String? = null,
    val label: String,
    val isDefaultReference: Boolean,
)

internal data class HomeWeatherRequest(
    val triggerId: Int = 0,
    val forceRefresh: Boolean = false,
)

internal sealed interface HomeWeatherState {
    data object Loading : HomeWeatherState
    data class Content(
        val target: HomeWeatherTarget,
        val current: LocalCurrentWeather,
        val forecastDays: List<LocalWeatherForecastDay>,
    ) : HomeWeatherState
    data class Offline(
        val target: HomeWeatherTarget,
    ) : HomeWeatherState
}

internal fun resolveHomeWeatherTarget(
    candidates: List<LocalWeatherCoordinateCandidate>,
): HomeWeatherTarget {
    val matched = candidates.firstOrNull { candidate ->
        val lat = candidate.latitude
        val lng = candidate.longitude
        lat != null && lng != null &&
            lat.isFinite() && lng.isFinite() &&
            lat in -90.0..90.0 && lng in -180.0..180.0
    }
    return if (matched != null) {
        HomeWeatherTarget(
            latitude = matched.latitude!!,
            longitude = matched.longitude!!,
            adcode = matched.adcode?.trim()?.takeIf { it.isNotEmpty() },
            label = matched.name.trim().ifEmpty { "最近地点" },
            isDefaultReference = false,
        )
    } else {
        HomeWeatherTarget(
            latitude = DEFAULT_WEATHER_LATITUDE,
            longitude = DEFAULT_WEATHER_LONGITUDE,
            adcode = null,
            label = DEFAULT_WEATHER_CITY_LABEL,
            isDefaultReference = true,
        )
    }
}

internal fun Flow<HomeWeatherRequest>.homeWeatherStates(
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    resolveTarget: suspend () -> HomeWeatherTarget,
    fetchCurrent: suspend (HomeWeatherTarget, Boolean) -> Result<LocalCurrentWeather>,
    fetchForecast: suspend (HomeWeatherTarget, Boolean) -> Result<LocalWeatherForecast>,
): Flow<HomeWeatherState> = transform { request ->
    emit(HomeWeatherState.Loading)
    val target = try {
        withContext(ioDispatcher) { resolveTarget() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        resolveHomeWeatherTarget(emptyList())
    }
    val currentResult = try {
        withContext(ioDispatcher) { fetchCurrent(target, request.forceRefresh) }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (e: Exception) {
        Result.failure(e)
    }
    val current = currentResult.getOrNull()
    if (current == null) {
        emit(HomeWeatherState.Offline(target))
        return@transform
    }
    val forecastDays = try {
        withContext(ioDispatcher) {
            fetchForecast(target, request.forceRefresh).getOrNull()?.days.orEmpty()
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        emptyList()
    }
    emit(
        HomeWeatherState.Content(
            target = target,
            current = current,
            forecastDays = forecastDays.take(3),
        ),
    )
}

internal fun weatherSourceLabel(source: WeatherSource): String = when (source) {
    WeatherSource.OPEN_METEO -> "Open-Meteo 免配置"
    WeatherSource.AMAP -> "高德增强"
}

internal fun formatWeatherLocationHeader(
    target: HomeWeatherTarget,
    resolvedCity: String? = null,
): String = if (target.isDefaultReference) {
    "${target.label} · $DEFAULT_WEATHER_REFERENCE_TAG"
} else {
    resolvedCity?.trim()?.takeIf { it.isNotEmpty() && it != target.label }
        ?.let { "${target.label} · $it" }
        ?: target.label
}

internal fun formatTemperatureC(temperatureC: Double): String =
    "${temperatureC.roundToInt()}°C"

internal fun formatForecastDaySummary(day: LocalWeatherForecastDay): String {
    val dateShort = if (day.date.length >= 10) day.date.substring(5, 10) else day.date
    val min = day.tempMinC?.roundToInt()
    val max = day.tempMaxC?.roundToInt()
    val tempRange = when {
        min != null && max != null -> "${min}° / ${max}°"
        max != null -> "${max}°"
        min != null -> "${min}°"
        else -> ""
    }
    return listOf(dateShort, day.conditionText, tempRange)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
}
