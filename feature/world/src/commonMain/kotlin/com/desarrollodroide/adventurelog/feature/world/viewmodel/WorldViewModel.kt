@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.desarrollodroide.adventurelog.feature.world.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRequest
import com.desarrollodroide.adventurelog.core.model.ScenicSpotRecord
import com.desarrollodroide.adventurelog.core.model.TransportLineRecord
import com.desarrollodroide.adventurelog.feature.world.ui.state.FootprintKind
import com.desarrollodroide.adventurelog.feature.world.ui.state.FootprintSection
import com.desarrollodroide.adventurelog.feature.world.ui.state.ScenicFilter
import com.desarrollodroide.adventurelog.feature.world.ui.state.WorldUiState
import kotlin.time.Clock
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * F3 中国式足迹打卡中心 ViewModel。
 *
 * 足迹总览、景区、交通线路、年度报告与打卡/取消打卡全部通过 [ChinaRepository] 的 F3 接口完成；
 * 总览的离线快照回退由 `ChinaRepositoryImpl.getFootprintSummary()` 内置处理。
 */
class WorldViewModel(
    private val chinaRepository: ChinaRepository,
    private val currentYearProvider: () -> Int = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year
    },
) : ViewModel() {

    private val thisYear: Int = currentYearProvider()

    private val _uiState = MutableStateFlow(
        WorldUiState(
            reportYear = thisYear,
            currentYear = thisYear,
        )
    )
    val uiState: StateFlow<WorldUiState> = _uiState.asStateFlow()

    init {
        loadSummary()
        loadScenic()
        loadTransportLines(FootprintKind.RAIL_LINE)
        loadTransportLines(FootprintKind.NATIONAL_ROAD)
        loadAnnualReport()
    }

    fun onSectionSelected(section: FootprintSection) {
        _uiState.update { it.copy(selectedSection = section) }
    }

    /** 点击顶部总览卡：回到景区「全部」视图。 */
    fun onOpenAllFootprints() {
        _uiState.update {
            it.copy(
                selectedSection = FootprintSection.SCENIC,
                scenicFilter = ScenicFilter.ALL,
            )
        }
        loadScenic()
    }

    fun onScenicFilterSelected(filter: ScenicFilter) {
        if (_uiState.value.scenicFilter == filter) return
        _uiState.update { it.copy(scenicFilter = filter) }
        loadScenic()
    }

    fun onPreviousYear() = shiftYear(-1)

    fun onNextYear() = shiftYear(+1)

    fun onYearSelected(year: Int) {
        val target = year.coerceIn(WorldUiState.MIN_REPORT_YEAR, _uiState.value.currentYear)
        if (target == _uiState.value.reportYear) return
        _uiState.update {
            it.copy(
                reportYear = target,
                annualReport = null,
                annualError = null,
            )
        }
        loadAnnualReport()
    }

    private fun shiftYear(delta: Int) {
        onYearSelected(_uiState.value.reportYear + delta)
    }

    fun onDismissNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun onRetryCurrentSection() {
        when (_uiState.value.selectedSection) {
            FootprintSection.SCENIC -> {
                loadSummary()
                loadScenic()
            }
            FootprintSection.RAIL -> loadTransportLines(FootprintKind.RAIL_LINE)
            FootprintSection.ROAD -> loadTransportLines(FootprintKind.NATIONAL_ROAD)
            FootprintSection.ANNUAL -> loadAnnualReport()
        }
    }

    fun onRefresh() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, notice = null) }
            val filter = _uiState.value.scenicFilter
            val year = _uiState.value.reportYear
            try {
                coroutineScope {
                    val summaryDeferred = async { chinaRepository.getFootprintSummary() }
                    val scenicDeferred = async {
                        chinaRepository.getScenicFootprints(
                            level = filter.level,
                            province = null,
                            checkedIn = filter.checkedIn,
                        )
                    }
                    val railDeferred = async { chinaRepository.getTransportFootprints(FootprintKind.RAIL_LINE) }
                    val roadDeferred = async { chinaRepository.getTransportFootprints(FootprintKind.NATIONAL_ROAD) }
                    val annualDeferred = async { chinaRepository.getAnnualFootprintReport(year) }

                    when (val summary = summaryDeferred.await()) {
                        is Either.Right -> _uiState.update {
                            it.copy(summary = summary.value, summaryLoading = false, summaryError = null)
                        }
                        is Either.Left -> _uiState.update {
                            it.copy(summaryLoading = false, summaryError = summary.value.userMessage())
                        }
                    }
                    when (val scenic = scenicDeferred.await()) {
                        is Either.Right -> if (_uiState.value.scenicFilter == filter) {
                            _uiState.update {
                                it.copy(
                                    scenicSpots = scenic.value.filter { spot -> filter.matches(spot) },
                                    scenicLoading = false,
                                    scenicError = null,
                                )
                            }
                        }
                        is Either.Left -> if (_uiState.value.scenicFilter == filter) {
                            _uiState.update {
                                it.copy(scenicLoading = false, scenicError = scenic.value.userMessage())
                            }
                        }
                    }
                    when (val rail = railDeferred.await()) {
                        is Either.Right -> _uiState.update {
                            it.copy(railLines = rail.value, railLoading = false, railError = null)
                        }
                        is Either.Left -> _uiState.update {
                            it.copy(railLoading = false, railError = rail.value.userMessage())
                        }
                    }
                    when (val road = roadDeferred.await()) {
                        is Either.Right -> _uiState.update {
                            it.copy(
                                nationalRoads = road.value,
                                nationalRoadsLoading = false,
                                nationalRoadsError = null,
                            )
                        }
                        is Either.Left -> _uiState.update {
                            it.copy(nationalRoadsLoading = false, nationalRoadsError = road.value.userMessage())
                        }
                    }
                    when (val annual = annualDeferred.await()) {
                        is Either.Right -> if (_uiState.value.reportYear == year) {
                            _uiState.update {
                                it.copy(annualReport = annual.value, annualLoading = false, annualError = null)
                            }
                        }
                        is Either.Left -> if (_uiState.value.reportYear == year) {
                            _uiState.update {
                                it.copy(annualLoading = false, annualError = annual.value.userMessage())
                            }
                        }
                    }
                }
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    // ── 景区打卡 / 取消打卡 ──

    fun onToggleScenicCheckIn(spot: ScenicSpotRecord) {
        val current = _uiState.value.scenicSpots.firstOrNull { it.id == spot.id } ?: spot
        val pendingKey = FootprintKind.pendingKey(FootprintKind.SCENIC, current.id)
        if (pendingKey in _uiState.value.pendingTargets) return

        viewModelScope.launch {
            _uiState.update { it.copy(pendingTargets = it.pendingTargets + pendingKey, notice = null) }
            if (current.checkedIn) {
                val checkInId = current.checkInId
                if (checkInId.isNullOrBlank()) {
                    _uiState.update { it.copy(pendingTargets = it.pendingTargets - pendingKey) }
                    loadScenic()
                    return@launch
                }
                when (val result = chinaRepository.deleteFootprintCheckIn(checkInId)) {
                    is Either.Right -> {
                        _uiState.update { state ->
                            val updated = state.scenicSpots.mapNotNull { record ->
                                if (record.id != current.id) {
                                    record
                                } else if (state.scenicFilter == ScenicFilter.CHECKED_IN) {
                                    null
                                } else {
                                    record.copy(checkedIn = false, checkInId = null, checkInDate = null)
                                }
                            }
                            state.copy(
                                scenicSpots = updated,
                                pendingTargets = state.pendingTargets - pendingKey,
                            )
                        }
                        adjustSummary(FootprintKind.SCENIC, current.level, -1)
                        refreshSummaryAfterMutation()
                    }
                    is Either.Left -> _uiState.update {
                        it.copy(
                            pendingTargets = it.pendingTargets - pendingKey,
                            notice = result.value.userMessage(),
                        )
                    }
                }
            } else {
                val request = FootprintCheckInRequest(
                    kind = FootprintKind.SCENIC,
                    targetCode = current.id,
                )
                when (val result = chinaRepository.createFootprintCheckIn(request)) {
                    is Either.Right -> {
                        val record = result.value
                        _uiState.update { state ->
                            val updated = state.scenicSpots.map { spotRecord ->
                                if (spotRecord.id != current.id) {
                                    spotRecord
                                } else {
                                    spotRecord.copy(
                                        checkedIn = true,
                                        checkInId = record.id,
                                        checkInDate = record.visitedDate.takeIf { it.isNotBlank() },
                                    )
                                }
                            }
                            state.copy(
                                scenicSpots = updated,
                                pendingTargets = state.pendingTargets - pendingKey,
                            )
                        }
                        adjustSummary(FootprintKind.SCENIC, current.level, +1)
                        refreshSummaryAfterMutation()
                    }
                    is Either.Left -> _uiState.update {
                        it.copy(
                            pendingTargets = it.pendingTargets - pendingKey,
                            notice = result.value.userMessage(),
                        )
                    }
                }
            }
        }
    }

    // ── 高铁线路 / 旅行国道打卡 / 取消打卡 ──

    fun onToggleRailLine(line: TransportLineRecord) =
        toggleTransportLine(line, FootprintKind.RAIL_LINE)

    fun onToggleNationalRoad(line: TransportLineRecord) =
        toggleTransportLine(line, FootprintKind.NATIONAL_ROAD)

    private fun toggleTransportLine(line: TransportLineRecord, kind: String) {
        val state = _uiState.value
        val current = when (kind) {
            FootprintKind.RAIL_LINE -> state.railLines.firstOrNull { it.code == line.code } ?: line
            else -> state.nationalRoads.firstOrNull { it.code == line.code } ?: line
        }
        val pendingKey = FootprintKind.pendingKey(kind, current.code)
        if (pendingKey in state.pendingTargets) return

        viewModelScope.launch {
            _uiState.update { it.copy(pendingTargets = it.pendingTargets + pendingKey, notice = null) }
            if (current.checkedIn) {
                val checkInId = current.checkInId
                if (checkInId.isNullOrBlank()) {
                    _uiState.update { it.copy(pendingTargets = it.pendingTargets - pendingKey) }
                    loadTransportLines(kind)
                    return@launch
                }
                when (val result = chinaRepository.deleteFootprintCheckIn(checkInId)) {
                    is Either.Right -> {
                        updateTransportLine(kind, current.code) {
                            it.copy(checkedIn = false, checkInId = null, checkInDate = null)
                        }
                        _uiState.update { it.copy(pendingTargets = it.pendingTargets - pendingKey) }
                        adjustSummary(kind, null, -1)
                        refreshSummaryAfterMutation()
                    }
                    is Either.Left -> _uiState.update {
                        it.copy(
                            pendingTargets = it.pendingTargets - pendingKey,
                            notice = result.value.userMessage(),
                        )
                    }
                }
            } else {
                val request = FootprintCheckInRequest(kind = kind, targetCode = current.code)
                when (val result = chinaRepository.createFootprintCheckIn(request)) {
                    is Either.Right -> {
                        val record = result.value
                        updateTransportLine(kind, current.code) {
                            it.copy(
                                checkedIn = true,
                                checkInId = record.id,
                                checkInDate = record.visitedDate.takeIf { date -> date.isNotBlank() },
                            )
                        }
                        _uiState.update { it.copy(pendingTargets = it.pendingTargets - pendingKey) }
                        adjustSummary(kind, null, +1)
                        refreshSummaryAfterMutation()
                    }
                    is Either.Left -> _uiState.update {
                        it.copy(
                            pendingTargets = it.pendingTargets - pendingKey,
                            notice = result.value.userMessage(),
                        )
                    }
                }
            }
        }
    }

    private fun updateTransportLine(
        kind: String,
        code: String,
        transform: (TransportLineRecord) -> TransportLineRecord,
    ) {
        _uiState.update { state ->
            if (kind == FootprintKind.RAIL_LINE) {
                state.copy(railLines = state.railLines.map { if (it.code == code) transform(it) else it })
            } else {
                state.copy(nationalRoads = state.nationalRoads.map { if (it.code == code) transform(it) else it })
            }
        }
    }

    // ── 总览计数 ──

    /** 打卡成功后先本地调整总览计数，避免网络抖动把已成功的打卡显示回旧值。 */
    private fun adjustSummary(kind: String, level: String?, delta: Int) {
        _uiState.update { state ->
            val current = state.summary ?: return@update state
            val updated = when (kind) {
                FootprintKind.SCENIC -> when {
                    level?.trim()?.startsWith("5", ignoreCase = true) == true ->
                        current.copy(scenic5aCount = (current.scenic5aCount + delta).coerceAtLeast(0))
                    level?.trim()?.startsWith("4", ignoreCase = true) == true ->
                        current.copy(scenic4aCount = (current.scenic4aCount + delta).coerceAtLeast(0))
                    else -> current
                }
                FootprintKind.RAIL_LINE ->
                    current.copy(railLinesCount = (current.railLinesCount + delta).coerceAtLeast(0))
                FootprintKind.NATIONAL_ROAD ->
                    current.copy(nationalRoadsCount = (current.nationalRoadsCount + delta).coerceAtLeast(0))
                else -> current
            }
            state.copy(summary = updated)
        }
    }

    /** 打卡 / 取消打卡后向服务端刷新总览计数；失败时保留乐观计数。 */
    private suspend fun refreshSummaryAfterMutation() {
        when (val result = chinaRepository.getFootprintSummary()) {
            is Either.Right -> _uiState.update { it.copy(summary = result.value, summaryError = null) }
            is Either.Left -> Unit
        }
    }

    // ── 数据加载 ──

    private fun loadSummary() {
        viewModelScope.launch {
            _uiState.update { it.copy(summaryLoading = true, summaryError = null) }
            when (val result = chinaRepository.getFootprintSummary()) {
                is Either.Right -> _uiState.update {
                    it.copy(summary = result.value, summaryLoading = false, summaryError = null)
                }
                is Either.Left -> _uiState.update {
                    it.copy(summaryLoading = false, summaryError = result.value.userMessage())
                }
            }
        }
    }

    private fun loadScenic() {
        val filter = _uiState.value.scenicFilter
        viewModelScope.launch {
            _uiState.update { it.copy(scenicLoading = true, scenicError = null) }
            when (
                val result = chinaRepository.getScenicFootprints(
                    level = filter.level,
                    province = null,
                    checkedIn = filter.checkedIn,
                )
            ) {
                is Either.Right -> if (_uiState.value.scenicFilter == filter) {
                    _uiState.update {
                        it.copy(
                            scenicSpots = result.value.filter { spot -> filter.matches(spot) },
                            scenicLoading = false,
                            scenicError = null,
                        )
                    }
                }
                is Either.Left -> if (_uiState.value.scenicFilter == filter) {
                    _uiState.update {
                        it.copy(scenicLoading = false, scenicError = result.value.userMessage())
                    }
                }
            }
        }
    }

    private fun loadTransportLines(kind: String) {
        viewModelScope.launch {
            if (kind == FootprintKind.RAIL_LINE) {
                _uiState.update { it.copy(railLoading = true, railError = null) }
            } else {
                _uiState.update { it.copy(nationalRoadsLoading = true, nationalRoadsError = null) }
            }
            when (val result = chinaRepository.getTransportFootprints(kind)) {
                is Either.Right -> if (kind == FootprintKind.RAIL_LINE) {
                    _uiState.update { it.copy(railLines = result.value, railLoading = false, railError = null) }
                } else {
                    _uiState.update {
                        it.copy(nationalRoads = result.value, nationalRoadsLoading = false, nationalRoadsError = null)
                    }
                }
                is Either.Left -> if (kind == FootprintKind.RAIL_LINE) {
                    _uiState.update { it.copy(railLoading = false, railError = result.value.userMessage()) }
                } else {
                    _uiState.update {
                        it.copy(nationalRoadsLoading = false, nationalRoadsError = result.value.userMessage())
                    }
                }
            }
        }
    }

    private fun loadAnnualReport() {
        val year = _uiState.value.reportYear
        viewModelScope.launch {
            _uiState.update { it.copy(annualLoading = true, annualError = null) }
            when (val result = chinaRepository.getAnnualFootprintReport(year)) {
                is Either.Right -> if (_uiState.value.reportYear == year) {
                    _uiState.update {
                        it.copy(annualReport = result.value, annualLoading = false, annualError = null)
                    }
                }
                is Either.Left -> if (_uiState.value.reportYear == year) {
                    _uiState.update {
                        it.copy(annualLoading = false, annualError = result.value.userMessage())
                    }
                }
            }
        }
    }

    private fun ApiResponse.userMessage(): String = when (this) {
        ApiResponse.IOException -> "网络连接失败，请检查网络后重试"
        is ApiResponse.HttpError -> "服务暂时不可用，请稍后重试"
        ApiResponse.InvalidCredentials -> "登录已过期，请重新登录"
        ApiResponse.Forbidden -> "没有权限执行该操作"
    }
}
