package com.desarrollodroide.adventurelog.feature.home.ui.screen

import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRecord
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

internal data class LocalHomeTripSummary(
    val id: String,
    val name: String,
    val description: String? = null,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val isArchived: Boolean = false,
)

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
        val recentTrips: List<LocalHomeTripSummary> = emptyList(),
    ) : DashboardState
}

internal fun LocalCollectionRecord.toHomeTripSummary(): LocalHomeTripSummary =
    LocalHomeTripSummary(
        id = id,
        name = name,
        description = description?.trim()?.takeIf { it.isNotEmpty() },
        startDateMillis = startDate,
        endDateMillis = endDate,
        isArchived = isArchived,
    )

internal fun Flow<LocalHomeDashboardSnapshot>.dashboardStates(): Flow<DashboardState> =
    map<LocalHomeDashboardSnapshot, DashboardState> { snapshot ->
        val tripSummaries = snapshot.recentCollections.map(LocalCollectionRecord::toHomeTripSummary)
        DashboardState.Content(
            locations = snapshot.totalLocations,
            visited = snapshot.visitedLocations,
            trips = snapshot.totalCollections,
            provinces = snapshot.footprintStats.provincesCount,
            cities = snapshot.footprintStats.citiesCount,
            recent = tripSummaries.map { trip -> trip.name },
            recentTrips = tripSummaries,
        )
    }.catch { emit(DashboardState.Failed) }

private const val MILLIS_PER_DAY = 86_400_000L
internal const val CHINA_ZONE_OFFSET_MILLIS = 8L * 3_600_000L

private fun epochDayOf(epochMillis: Long, zoneOffsetMillis: Long = CHINA_ZONE_OFFSET_MILLIS): Long =
    (epochMillis + zoneOffsetMillis).floorDiv(MILLIS_PER_DAY)

internal fun selectFeaturedHomeTrip(
    trips: List<LocalHomeTripSummary>,
    nowMillis: Long,
    zoneOffsetMillis: Long = CHINA_ZONE_OFFSET_MILLIS,
): LocalHomeTripSummary? {
    if (trips.isEmpty()) return null
    val active = trips.filterNot { it.isArchived }
    val pool = active.ifEmpty { trips }
    val today = epochDayOf(nowMillis, zoneOffsetMillis)

    val inProgress = pool.filter { trip ->
        val start = trip.startDateMillis?.let { epochDayOf(it, zoneOffsetMillis) } ?: return@filter false
        val end = trip.endDateMillis?.let { epochDayOf(it, zoneOffsetMillis) } ?: start
        today in start..end
    }.minByOrNull { it.startDateMillis ?: Long.MAX_VALUE }
    if (inProgress != null) return inProgress

    val upcoming = pool.filter { trip ->
        val start = trip.startDateMillis?.let { epochDayOf(it, zoneOffsetMillis) } ?: return@filter false
        start > today
    }.minByOrNull { it.startDateMillis ?: Long.MAX_VALUE }
    if (upcoming != null) return upcoming

    return pool.first()
}

internal fun formatLocalTripCountdownPill(
    trip: LocalHomeTripSummary,
    nowMillis: Long,
    zoneOffsetMillis: Long = CHINA_ZONE_OFFSET_MILLIS,
): String {
    val today = epochDayOf(nowMillis, zoneOffsetMillis)
    val startDay = trip.startDateMillis?.let { epochDayOf(it, zoneOffsetMillis) }
    val endDay = trip.endDateMillis?.let { epochDayOf(it, zoneOffsetMillis) }
    return when {
        startDay == null -> "近期行程 · 随时出发"
        startDay > today -> {
            val days = startDay - today
            when (days) {
                1L -> "下一趟行程 · 明天出发"
                else -> "下一趟行程 · ${days}天后出发"
            }
        }
        endDay != null && today <= endDay -> {
            val dayIndex = (today - startDay + 1L).coerceAtLeast(1L)
            if (startDay == today && endDay == today) "下一趟行程 · 今天出发"
            else "旅程进行中 · 第 ${dayIndex} 天"
        }
        startDay == today -> "下一趟行程 · 今天出发"
        else -> "近期行程 · 已完成"
    }
}

internal fun formatLocalTripStatusBadge(
    trip: LocalHomeTripSummary,
    nowMillis: Long,
    zoneOffsetMillis: Long = CHINA_ZONE_OFFSET_MILLIS,
): String {
    val today = epochDayOf(nowMillis, zoneOffsetMillis)
    val startDay = trip.startDateMillis?.let { epochDayOf(it, zoneOffsetMillis) }
    val endDay = trip.endDateMillis?.let { epochDayOf(it, zoneOffsetMillis) }
    return when {
        startDay == null -> "规划中"
        startDay > today -> {
            val days = startDay - today
            if (days == 1L) "明天出发" else "还有 ${days} 天"
        }
        endDay != null && today <= endDay -> {
            val dayIndex = (today - startDay + 1L).coerceAtLeast(1L)
            if (startDay == today && endDay == today) "今天出发"
            else "进行中 · 第 ${dayIndex} 天"
        }
        startDay == today -> "今天出发"
        else -> "已完成"
    }
}

internal fun formatLocalTripDateRange(
    startDateMillis: Long?,
    endDateMillis: Long?,
    zoneOffsetMillis: Long = CHINA_ZONE_OFFSET_MILLIS,
): String {
    val start = startDateMillis?.let { formatChineseDate(epochDayOf(it, zoneOffsetMillis)) }
    val end = endDateMillis?.let { formatChineseDate(epochDayOf(it, zoneOffsetMillis)) }
    return when {
        start == null && end == null -> "日期待定"
        start == null -> "至 $end"
        end == null || start == end -> start
        else -> "$start 至 $end"
    }
}

private fun formatChineseDate(epochDay: Long): String {
    val z = epochDay + 719_468L
    val era = (if (z >= 0) z else z - 146_096L) / 146_097L
    val doe = z - era * 146_097L
    val yoe = (doe - doe / 1_460L + doe / 36_524L - doe / 146_096L) / 365L
    val y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val d = doy - (153L * mp + 2L) / 5L + 1L
    val m = mp + (if (mp < 10L) 3L else -9L)
    val year = y + (if (m <= 2L) 1L else 0L)
    return "${year}年${m}月${d}日"
}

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

internal const val INVALID_TEMPERATURE_PLACEHOLDER: String = "--°"

internal fun Double?.roundToFiniteIntOrNull(): Int? =
    if (this != null && isFinite()) roundToInt() else null

internal fun formatTemperatureC(temperatureC: Double): String =
    temperatureC.roundToFiniteIntOrNull()?.let { "${it}°C" } ?: INVALID_TEMPERATURE_PLACEHOLDER

internal fun formatForecastTempRange(tempMinC: Double?, tempMaxC: Double?): String {
    val min = tempMinC.roundToFiniteIntOrNull()
    val max = tempMaxC.roundToFiniteIntOrNull()
    return when {
        min != null && max != null -> "${min}° / ${max}°"
        max != null -> "${max}°"
        min != null -> "${min}°"
        else -> INVALID_TEMPERATURE_PLACEHOLDER
    }
}

internal fun formatForecastDaySummary(day: LocalWeatherForecastDay): String {
    val dateShort = if (day.date.length >= 10) day.date.substring(5, 10) else day.date
    val min = day.tempMinC.roundToFiniteIntOrNull()
    val max = day.tempMaxC.roundToFiniteIntOrNull()
    val hasRawTemp = day.tempMinC != null || day.tempMaxC != null
    val tempRange = when {
        min != null && max != null -> "${min}° / ${max}°"
        max != null -> "${max}°"
        min != null -> "${min}°"
        hasRawTemp -> INVALID_TEMPERATURE_PLACEHOLDER
        else -> ""
    }
    return listOf(dateShort, day.conditionText, tempRange)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
}
