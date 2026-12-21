package com.desarrollodroide.adventurelog.feature.home.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.domain.repository.UserRepository
import com.desarrollodroide.adventurelog.core.domain.usecase.EndRejectedSessionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetLocationsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.InitializeSessionUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.LogoutUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaNextTripSummary
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.core.model.weatherCoordinatesOrNull
import com.desarrollodroide.adventurelog.feature.home.model.HomeUiState
import com.desarrollodroide.adventurelog.feature.home.model.fullName
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlin.time.Clock

class HomeViewModel(
    private val getLocationsUseCase: GetLocationsUseCase,
    private val chinaRepository: ChinaRepository,
    private val logoutUseCase: LogoutUseCase,
    private val userRepository: UserRepository,
    private val initializeSessionUseCase: InitializeSessionUseCase,
    private val endRejectedSessionsUseCase: EndRejectedSessionsUseCase,
    private val snapshotCache: OfflineSnapshotCache? = null,
    private val currentTimeMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {

    private val logger = co.touchlab.kermit.Logger.withTag("HomeViewModel")

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _userDetails = MutableStateFlow<UserDetails?>(null)
    val userDetails: StateFlow<UserDetails?> = _userDetails.asStateFlow()

    private var dashboardJob: Job? = null
    private var weatherJob: Job? = null
    private var weatherRequest = 0L
    private var lastDashboardSuccessAt: Long? = null
    private var lastWeatherSuccessAt: Long? = null
    private var lastManualDashboardRequestAt: Long? = null
    private var lastManualWeatherRequestAt: Long? = null

    /** 会话一旦失效，由外层导航统一返回登录页。 */
    val signedOut: StateFlow<Boolean> = userRepository.getUserSession()
        .map { it == null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, userRepository.activeSession == null)

    init {
        observeUserSession()
        viewModelScope.launch { endRejectedSessionsUseCase() }
        loadDashboard()
    }

    /** 每次回到前台都重新确认会话，避免页面继续使用已失效凭据。 */
    fun recheckSession() {
        viewModelScope.launch { initializeSessionUseCase() }
    }

    private fun observeUserSession() {
        viewModelScope.launch {
            userRepository.getUserSession().collect { userDetails ->
                _userDetails.value = userDetails
                _uiState.update { current ->
                    if (current is HomeUiState.Success) {
                        current.copy(userName = userDetails?.fullName?.takeIf { it.isNotBlank() } ?: "旅行者")
                    } else {
                        current
                    }
                }
            }
        }
    }

    /** 下拉刷新绕过 15 分钟缓存，但连续手动请求至少有 30 秒间隔。 */
    fun refreshDashboard() {
        if (dashboardJob?.isActive == true) return
        val now = currentTimeMillis()
        if (lastManualDashboardRequestAt.isWithin(now, MANUAL_REFRESH_DEBOUNCE_MS)) return
        lastManualDashboardRequestAt = now
        loadDashboard(force = true)
    }

    /** 回到首页时优先复用 15 分钟内成功加载的数据，避免切 Tab 重复请求高德。 */
    fun loadDashboard() = loadDashboard(force = false)

    /**
     * 首屏和刷新均读取中国旅行聚合接口。刷新失败只结束刷新状态，不丢弃旧内容。
     * 仓储目前不返回数据来源，因此用快照写入时间是否变化保守识别断网回退。
     */
    private fun loadDashboard(force: Boolean) {
        if (dashboardJob?.isActive == true) return

        val previous = _uiState.value as? HomeUiState.Success
        if (
            !force &&
            previous != null &&
            lastDashboardSuccessAt.isWithin(currentTimeMillis(), HOME_CACHE_TTL_MS)
        ) {
            return
        }
        _uiState.value = previous?.copy(isRefreshing = true) ?: HomeUiState.Loading
        dashboardJob = viewModelScope.launch {
            val snapshotBefore = homeSnapshotVersion()
            when (val result = chinaRepository.getHomeDashboard()) {
                is Either.Left -> {
                    logger.w { "无法加载首页：${result.value}" }
                    _uiState.update { current ->
                        if (current is HomeUiState.Success) current.copy(isRefreshing = false)
                        else HomeUiState.Error(dashboardErrorMessage(result.value))
                    }
                }

                is Either.Right -> {
                    val loadedDashboard = result.value
                    val fromOfflineSnapshot = snapshotBefore != null &&
                        homeSnapshotVersion() == snapshotBefore
                    val now = currentTimeMillis()
                    if (!fromOfflineSnapshot) lastDashboardSuccessAt = now
                    val reuseWeather = !force &&
                        previous?.weather != null &&
                        previous.dashboard.nextTrip?.tripId == loadedDashboard.nextTrip?.tripId &&
                        lastWeatherSuccessAt.isWithin(now, HOME_CACHE_TTL_MS)
                    // 先展示主内容，地点全量请求只负责校准统计并为天气提供坐标，不再阻塞首屏。
                    _uiState.value = HomeUiState.Success(
                        userName = _userDetails.value?.fullName?.takeIf { it.isNotBlank() } ?: "旅行者",
                        dashboard = loadedDashboard,
                        weather = if (reuseWeather) previous?.weather else null,
                        isOfflineSnapshot = fromOfflineSnapshot,
                        isLocationCountLoading = loadedDashboard.footprintSummary
                            ?.let { it.totalLocations == null } == true,
                        isWeatherLoading = loadedDashboard.nextTrip != null && !reuseWeather,
                    )
                    val needsLocationCount = loadedDashboard.footprintSummary?.totalLocations == null
                    val needsWeatherCoordinates = !reuseWeather &&
                        loadedDashboard.nextTrip != null &&
                        loadedDashboard.nextTrip.weatherQueryOrNull()?.adcode == null
                    val locations = if (needsLocationCount || needsWeatherCoordinates) {
                        (getLocationsUseCase.getAllLocations() as? Either.Right)?.value
                    } else {
                        null
                    }
                    _uiState.update { current ->
                        if (current is HomeUiState.Success && current.dashboard.nextTrip?.tripId == loadedDashboard.nextTrip?.tripId) {
                            current.copy(
                                dashboard = current.dashboard.withActualLocationCount(locations),
                                isLocationCountLoading = false,
                            )
                        } else current
                    }
                    if (!reuseWeather) {
                        startWeatherLoad(
                            loadedDashboard.nextTrip,
                            if (needsLocationCount || needsWeatherCoordinates) locations.orEmpty() else null,
                        )
                    }
                }
            }
        }
    }

    /** 天气卡可单独强制刷新，不重新请求或替换首页主数据；连续点击在 30 秒内合并。 */
    fun refreshWeather() {
        val current = _uiState.value as? HomeUiState.Success ?: return
        if (weatherJob?.isActive == true) return
        val now = currentTimeMillis()
        if (lastManualWeatherRequestAt.isWithin(now, MANUAL_REFRESH_DEBOUNCE_MS)) return
        lastManualWeatherRequestAt = now
        startWeatherLoad(current.dashboard.nextTrip)
    }

    private fun startWeatherLoad(
        trip: ChinaNextTripSummary?,
        knownLocations: List<Location>? = null,
    ) {
        weatherRequest += 1
        val request = weatherRequest
        weatherJob?.cancel()
        if (trip == null) {
            _uiState.update { current ->
                if (current is HomeUiState.Success) {
                    current.copy(weather = null, isWeatherLoading = false, weatherLoadFailed = false)
                } else current
            }
            return
        }

        _uiState.update { current ->
            if (current is HomeUiState.Success) {
                current.copy(isWeatherLoading = true, weatherLoadFailed = false)
            } else current
        }
        weatherJob = viewModelScope.launch {
            val query = trip.weatherQueryOrNull()
            var attemptedRequest = false
            var weather: ChinaWeather? = null

            if (query != null) {
                attemptedRequest = true
                when (val result = chinaRepository.getWeather(adcode = query.adcode, city = query.city)) {
                    is Either.Right -> weather = result.value
                    is Either.Left -> logger.w { "目的地天气不可用：${result.value}" }
                }
            }

            // 城市名失败或没有有效文本查询时，取当前行程第一个合法坐标逆地理为标准 adcode。
            if (weather == null && query?.adcode == null) {
                val locations = knownLocations
                    ?: (getLocationsUseCase.getAllLocations() as? Either.Right)?.value.orEmpty()
                val coords = locations.asSequence()
                    .filter { trip.tripId in it.collections }
                    .mapNotNull { it.weatherCoordinatesOrNull() }
                    .firstOrNull()
                if (coords != null) {
                    val reverse = chinaRepository.reverseGeocode(coords.first, coords.second)
                    val adcode = (reverse as? Either.Right)?.value?.adcode?.trim()
                        ?.takeIf { it.length == 6 && it.all(Char::isDigit) }
                    if (adcode != null) {
                        attemptedRequest = true
                        when (val result = chinaRepository.getWeather(adcode = adcode, city = null)) {
                            is Either.Right -> weather = result.value
                            is Either.Left -> logger.w { "坐标逆地理天气不可用：${result.value}" }
                        }
                    }
                }
            }

            if (weather != null) lastWeatherSuccessAt = currentTimeMillis()
            updateWeather(request, trip.tripId) {
                it.copy(
                    weather = weather,
                    isWeatherLoading = false,
                    weatherLoadFailed = weather == null && attemptedRequest,
                )
            }
        }
    }

    private fun updateWeather(
        request: Long,
        tripId: String,
        transform: (HomeUiState.Success) -> HomeUiState.Success,
    ) {
        if (request != weatherRequest) return
        _uiState.update { current ->
            if (current is HomeUiState.Success && current.dashboard.nextTrip?.tripId == tripId) {
                transform(current)
            } else current
        }
    }

    private suspend fun homeSnapshotVersion(): Long? = snapshotCache
        ?.getSnapshot<JsonElement>(HOME_DASHBOARD_SNAPSHOT_KEY)
        ?.savedAtEpochMs

    fun logout() {
        viewModelScope.launch {
            try {
                logoutUseCase()
            } catch (e: Exception) {
                logger.e(e) { "退出登录失败" }
            }
        }
    }

    fun selectLocation(location: Location) {
        getLocationsUseCase.selectLocation(location)
    }

    private companion object {
        const val HOME_DASHBOARD_SNAPSHOT_KEY = "home_dashboard"
        const val HOME_CACHE_TTL_MS = 15 * 60 * 1000L
        const val MANUAL_REFRESH_DEBOUNCE_MS = 30 * 1000L
    }
}

/** 时钟回拨时也保持冷却，避免绕过 QPS 限制。 */
private fun Long?.isWithin(now: Long, window: Long): Boolean =
    this != null && now - this < window

internal data class WeatherQuery(val adcode: String? = null, val city: String? = null)

/** 目的地为六位行政区划码时按 adcode 查询，其余非空文本按城市查询。 */
internal fun ChinaNextTripSummary?.weatherQueryOrNull(): WeatherQuery? {
    val destination = this?.destination?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return if (destination.length == 6 && destination.all(Char::isDigit)) {
        WeatherQuery(adcode = destination)
    } else {
        WeatherQuery(city = destination)
    }
}

internal fun ChinaHomeDashboard.withActualLocationCount(locations: List<Location>?): ChinaHomeDashboard {
    if (locations == null) return this
    val footprint = footprintSummary ?: return this
    return copy(footprintSummary = footprint.copy(totalLocations = locations.size))
}

internal fun dashboardErrorMessage(error: ApiResponse): String = when (error) {
    ApiResponse.IOException -> "网络连接不可用，且没有可用的离线快照。"
    ApiResponse.InvalidCredentials -> "登录状态已失效，请重新登录。"
    ApiResponse.Forbidden -> "当前账号没有查看首页的权限。"
    is ApiResponse.HttpError -> "首页暂时无法加载，请稍后重试。"
}
