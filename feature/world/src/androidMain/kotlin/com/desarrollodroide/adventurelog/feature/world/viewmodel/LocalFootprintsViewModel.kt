package com.desarrollodroide.adventurelog.feature.world.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.data.local.ChinaNationalRoad
import com.desarrollodroide.adventurelog.core.data.local.ChinaRailLine
import com.desarrollodroide.adventurelog.core.data.local.ChinaRegionSeed
import com.desarrollodroide.adventurelog.core.data.local.ChinaScenicSpot
import com.desarrollodroide.adventurelog.core.data.local.ChinaStaticCatalogLoader
import com.desarrollodroide.adventurelog.core.data.local.LocalChinaExtRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintCheckinRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintService
import com.desarrollodroide.adventurelog.core.data.local.ProvincePolygon
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LocalFootprintCategory(val label: String) {
    ALL("全部"),
    REGION("行政区"),
    SCENIC("景区"),
    RAIL("轨道"),
    HIGHWAY("国道"),
}

data class LocalFootprintStatsSummary(
    val provinceCount: Int = 0,
    val totalProvinces: Int = 34,
    val cityCount: Int = 0,
    val districtCount: Int = 0,
    val scenicCount: Int = 0,
    val totalScenicSpots: Int = 0,
    val railCount: Int = 0,
    val totalRailLines: Int = 0,
    val highwayCount: Int = 0,
    val totalNationalRoads: Int = 0,
    val totalCheckins: Int = 0,
)

data class LocalFootprintCheckinItem(
    val id: String,
    val title: String,
    val regionText: String,
    val adcode: String?,
    val category: LocalFootprintCategory,
    val sourceLabel: String,
    val checkedAt: Long,
    val record: LocalFootprintCheckinRecord,
)

data class LocalFootprintsUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val selectedCategory: LocalFootprintCategory = LocalFootprintCategory.ALL,
    val selectedProvinceAdcode: String? = null,
    val stats: LocalFootprintStatsSummary = LocalFootprintStatsSummary(),
    val litProvinceAdcodes: Set<String> = emptySet(),
    val provinceCheckinCounts: Map<String, Int> = emptyMap(),
    val provincePolygons: List<ProvincePolygon> = emptyList(),
    val checkins: List<LocalFootprintCheckinItem> = emptyList(),
    val regions: List<ChinaRegionSeed> = emptyList(),
    val scenicSpots: List<ChinaScenicSpot> = emptyList(),
    val railLines: List<ChinaRailLine> = emptyList(),
    val nationalRoads: List<ChinaNationalRoad> = emptyList(),
    val notice: String? = null,
    val formError: String? = null,
    val observeError: String? = null,
) {
    val filteredCheckins: List<LocalFootprintCheckinItem>
        get() = checkins.filter { item ->
            val matchesCategory = selectedCategory == LocalFootprintCategory.ALL ||
                item.category == selectedCategory
            val matchesProvince = selectedProvinceAdcode == null ||
                LocalFootprintsViewModel.resolveProvinceAdcode(item.record) == selectedProvinceAdcode
            matchesCategory && matchesProvince
        }
}

private data class FootprintSnapshot(
    val stats: LocalFootprintStatsSummary,
    val litProvinceAdcodes: Set<String>,
    val provinceCheckinCounts: Map<String, Int>,
    val items: List<LocalFootprintCheckinItem>,
)

private data class LoadedCatalog(
    val provinces: List<ProvincePolygon> = emptyList(),
    val regions: List<ChinaRegionSeed> = emptyList(),
    val scenicSpots: List<ChinaScenicSpot> = emptyList(),
    val railLines: List<ChinaRailLine> = emptyList(),
    val nationalRoads: List<ChinaNationalRoad> = emptyList(),
) {
    val regionsByCode: Map<String, ChinaRegionSeed> = regions.associateBy { it.adcode }
    val scenicByCode: Map<String, ChinaScenicSpot> = scenicSpots.associateBy { it.code }
    val railByCode: Map<String, ChinaRailLine> = railLines.associateBy { it.code }
    val roadByCode: Map<String, ChinaNationalRoad> = nationalRoads.associateBy { it.code }
}

/**
 * 纯本地中国足迹打卡中心 ViewModel（零网络依赖，断网完全可用）。
 *
 * 直接对接 [LocalFootprintService]、[LocalChinaExtRepository] 与 [ChinaStaticCatalogLoader]。
 */
class LocalFootprintsViewModel(
    private val footprintService: LocalFootprintService,
    private val chinaExtRepository: LocalChinaExtRepository,
    private val catalogLoader: ChinaStaticCatalogLoader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val idGenerator: () -> String = { UUID.randomUUID().toString() },
    private val observeCheckinsFlow: () -> Flow<List<LocalFootprintCheckinRecord>> = {
        chinaExtRepository.observeAllCheckins()
    },
) : ViewModel() {

    private val catalogFlow = MutableStateFlow(LoadedCatalog())
    private val observeRetryTrigger = MutableStateFlow(0L)
    private val _uiState = MutableStateFlow(LocalFootprintsUiState())
    val uiState: StateFlow<LocalFootprintsUiState> = _uiState.asStateFlow()

    init {
        loadStaticCatalog()
        observeCheckins()
    }

    fun retryObserveCheckins() {
        _uiState.update { it.copy(isLoading = true, observeError = null) }
        observeRetryTrigger.update { it + 1L }
    }

    private fun loadStaticCatalog() {
        viewModelScope.launch {
            val loaded = withContext(ioDispatcher) {
                try {
                    val provinces = try {
                        catalogLoader.provinces
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        emptyList()
                    }
                    val regions = catalogLoader.regions
                    val scenicSpots = catalogLoader.scenicSpots
                    val transport = catalogLoader.transport
                    LoadedCatalog(
                        provinces = provinces,
                        regions = regions,
                        scenicSpots = scenicSpots,
                        railLines = transport.railLines,
                        nationalRoads = transport.nationalRoads,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    LoadedCatalog()
                }
            }
            catalogFlow.value = loaded
            _uiState.update {
                it.copy(
                    provincePolygons = loaded.provinces,
                    regions = loaded.regions,
                    scenicSpots = loaded.scenicSpots,
                    railLines = loaded.railLines,
                    nationalRoads = loaded.nationalRoads,
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeCheckins() {
        viewModelScope.launch {
            observeRetryTrigger.flatMapLatest {
                combine(
                    observeCheckinsFlow(),
                    catalogFlow,
                ) { records, catalog ->
                    records to catalog
                }
                    .map { (records, catalog) ->
                        withContext(computeDispatcher) {
                            buildSnapshot(records, catalog)
                        }
                    }
                    .catch { error ->
                        if (error is CancellationException) throw error
                        val message = error.message?.takeIf { msg -> msg.isNotBlank() } ?: "读取本地足迹失败"
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                observeError = message,
                                notice = message,
                            )
                        }
                    }
            }.collect { snapshot ->
                _uiState.update { current ->
                    val keptProvince = current.selectedProvinceAdcode
                        ?.takeIf { it in snapshot.litProvinceAdcodes }
                    current.copy(
                        isLoading = false,
                        observeError = null,
                        stats = snapshot.stats,
                        litProvinceAdcodes = snapshot.litProvinceAdcodes,
                        provinceCheckinCounts = snapshot.provinceCheckinCounts,
                        selectedProvinceAdcode = keptProvince,
                        checkins = snapshot.items,
                    )
                }
            }
        }
    }

    fun selectCategory(category: LocalFootprintCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectProvince(adcode: String?) {
        _uiState.update { current ->
            val normalized = adcode?.takeIf { isValidChinaAdcode(it) }?.let { it.take(2) + "0000" }
            val next = when {
                normalized == null -> null
                normalized == current.selectedProvinceAdcode -> null
                normalized in current.litProvinceAdcodes -> normalized
                else -> current.selectedProvinceAdcode
            }
            current.copy(selectedProvinceAdcode = next)
        }
    }

    fun clearNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun clearFormError() {
        _uiState.update { it.copy(formError = null) }
    }

    /**
     * 按省/市/区县名称或 6 位 adcode 离线新增打卡，由 [LocalFootprintService] 完成 adcode 向上归并。
     */
    fun addRegionCheckin(regionInput: String, onSuccess: () -> Unit = {}) {
        val query = regionInput.trim()
        if (query.isEmpty()) {
            _uiState.update { it.copy(formError = "请输入省/市/区县名称或 6 位行政区划代码") }
            return
        }
        if (_uiState.value.isSubmitting) return

        if (isSixDigitAdcode(query) && !isValidChinaAdcode(query)) {
            _uiState.update {
                it.copy(formError = "无效的 6 位行政区划代码「$query」，前两位须为有效的中国省级代码")
            }
            return
        }

        val resolvedCode = resolveAdcodeFromInput(query, catalogFlow.value.regions)
        if (resolvedCode == null) {
            _uiState.update {
                it.copy(formError = "未在本地行政区划目录中匹配到「$query」，请输入准确地名或有效 6 位 adcode")
            }
            return
        }

        submitAdcodeCheckin(
            adcode = resolvedCode,
            source = "manual_region",
            successMessage = "已离线打卡：${displayRegionName(resolvedCode, catalogFlow.value)}",
            onSuccess = onSuccess,
        )
    }

    /**
     * 按 WGS-84 经纬度离线新增打卡，调用 [LocalFootprintService] 进行离线空间匹配并归并省级 adcode。
     */
    fun addCoordinateCheckin(
        latitudeText: String,
        longitudeText: String,
        onSuccess: () -> Unit = {},
    ) {
        val lat = latitudeText.trim().toDoubleOrNull()
        val lng = longitudeText.trim().toDoubleOrNull()
        if (lat == null || lng == null || !lat.isFinite() || !lng.isFinite()) {
            _uiState.update { it.copy(formError = "请输入有效的经纬度数值（WGS-84）") }
            return
        }
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) {
            _uiState.update { it.copy(formError = "纬度范围应为 -90~90，经度范围应为 -180~180") }
            return
        }
        if (_uiState.value.isSubmitting) return

        _uiState.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            try {
                val saved = footprintService.upsertCheckin(
                    record = LocalFootprintCheckinRecord(
                        id = idGenerator(),
                        checkedAt = nowProvider(),
                        source = "manual_coordinate",
                    ),
                    lat = lat,
                    lng = lng,
                )
                if (saved == null) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            formError = "未匹配到中国境内省级行政区，请检查 WGS-84 经纬度坐标",
                        )
                    }
                } else {
                    val regionName = saved.adcode?.let { code ->
                        displayRegionName(code, catalogFlow.value)
                    } ?: "中国足迹"
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            formError = null,
                            notice = "空间匹配成功，已打卡：$regionName",
                        )
                    }
                    onSuccess()
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isSubmitting = false) }
                throw e
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        formError = error.message?.takeIf { msg -> msg.isNotBlank() } ?: "坐标打卡失败",
                    )
                }
            }
        }
    }

    /**
     * 离线打卡景区，自动归并所属市/省 adcode。
     */
    fun addScenicCheckin(spot: ChinaScenicSpot, onSuccess: () -> Unit = {}) {
        val code = spot.cityAdcode?.takeIf(::isSixDigitAdcode)
            ?: spot.provinceAdcode.takeIf(::isSixDigitAdcode)
        if (code == null) {
            _uiState.update { it.copy(formError = "景区「${spot.name}」缺少有效行政区划代码") }
            return
        }
        submitAdcodeCheckin(
            adcode = code,
            scenicId = spot.code,
            source = "manual_scenic",
            successMessage = "已打卡景区：${spot.name}",
            onSuccess = onSuccess,
        )
    }

    /**
     * 离线打卡高铁/轨道线路。
     */
    fun addRailCheckin(line: ChinaRailLine, onSuccess: () -> Unit = {}) {
        if (_uiState.value.isSubmitting) return
        val matchedCode = resolveAdcodeFromInput(line.startCity, catalogFlow.value.regions)
            ?: resolveAdcodeFromInput(line.endCity, catalogFlow.value.regions)
        submitTransportCheckin(
            adcode = matchedCode,
            railId = line.code,
            highwayId = null,
            source = "manual_rail",
            successMessage = "已打卡轨道线路：${line.name}",
            onSuccess = onSuccess,
        )
    }

    /**
     * 离线打卡国道线路。
     */
    fun addHighwayCheckin(road: ChinaNationalRoad, onSuccess: () -> Unit = {}) {
        if (_uiState.value.isSubmitting) return
        val matchedCode = catalogFlow.value.regions.firstOrNull { region ->
            val shortName = stripRegionSuffix(region.name)
            shortName.isNotEmpty() && road.regionHint.contains(shortName)
        }?.adcode
        submitTransportCheckin(
            adcode = matchedCode,
            railId = null,
            highwayId = road.code,
            source = "manual_highway",
            successMessage = "已打卡国道：${road.name}",
            onSuccess = onSuccess,
        )
    }

    fun deleteCheckin(id: String) {
        viewModelScope.launch {
            try {
                chinaExtRepository.deleteCheckin(id)
                _uiState.update { it.copy(notice = "已删除打卡记录") }
            } catch (e: CancellationException) {
                throw e
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(notice = error.message?.takeIf { msg -> msg.isNotBlank() } ?: "删除打卡失败")
                }
            }
        }
    }

    private fun submitAdcodeCheckin(
        adcode: String,
        scenicId: String? = null,
        railId: String? = null,
        highwayId: String? = null,
        source: String,
        successMessage: String,
        onSuccess: () -> Unit,
    ) {
        if (_uiState.value.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            try {
                val saved = footprintService.upsertCheckin(
                    record = LocalFootprintCheckinRecord(
                        id = idGenerator(),
                        adcode = adcode,
                        scenicId = scenicId,
                        railId = railId,
                        highwayId = highwayId,
                        checkedAt = nowProvider(),
                        source = source,
                    ),
                )
                if (saved == null) {
                    _uiState.update {
                        it.copy(isSubmitting = false, formError = "写入打卡失败，请检查行政区划代码")
                    }
                } else {
                    _uiState.update {
                        it.copy(isSubmitting = false, formError = null, notice = successMessage)
                    }
                    onSuccess()
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isSubmitting = false) }
                throw e
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        formError = error.message?.takeIf { msg -> msg.isNotBlank() } ?: "保存打卡失败",
                    )
                }
            }
        }
    }

    private fun submitTransportCheckin(
        adcode: String?,
        railId: String?,
        highwayId: String?,
        source: String,
        successMessage: String,
        onSuccess: () -> Unit,
    ) {
        if (adcode != null) {
            submitAdcodeCheckin(
                adcode = adcode,
                railId = railId,
                highwayId = highwayId,
                source = source,
                successMessage = successMessage,
                onSuccess = onSuccess,
            )
            return
        }
        _uiState.update { it.copy(isSubmitting = true, formError = null) }
        viewModelScope.launch {
            try {
                chinaExtRepository.upsertCheckin(
                    LocalFootprintCheckinRecord(
                        id = idGenerator(),
                        railId = railId,
                        highwayId = highwayId,
                        checkedAt = nowProvider(),
                        source = source,
                    ),
                )
                _uiState.update {
                    it.copy(isSubmitting = false, formError = null, notice = successMessage)
                }
                onSuccess()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isSubmitting = false) }
                throw e
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        formError = error.message?.takeIf { msg -> msg.isNotBlank() } ?: "保存打卡失败",
                    )
                }
            }
        }
    }

    private fun buildSnapshot(
        records: List<LocalFootprintCheckinRecord>,
        catalog: LoadedCatalog,
    ): FootprintSnapshot {
        val provinces = mutableSetOf<String>()
        val provinceCounts = mutableMapOf<String, Int>()
        val cities = mutableSetOf<String>()
        val districts = mutableSetOf<String>()
        val scenics = mutableSetOf<String>()
        val rails = mutableSetOf<String>()
        val highways = mutableSetOf<String>()

        records.forEach { record ->
            val resolvedProvince = resolveProvinceAdcode(record)
            val resolvedCity = record.cityCode?.takeIf { it.isNotBlank() && !it.endsWith("0000") }
                ?: record.adcode?.takeIf { isSixDigitAdcode(it) && !it.endsWith("0000") }
                    ?.let { it.take(4) + "00" }
            val resolvedDistrict = record.districtCode?.takeIf { it.isNotBlank() && !it.endsWith("00") }
                ?: record.adcode?.takeIf { isSixDigitAdcode(it) && !it.endsWith("00") }

            resolvedProvince?.let { code ->
                provinces.add(code)
                provinceCounts[code] = (provinceCounts[code] ?: 0) + 1
            }
            resolvedCity?.let(cities::add)
            resolvedDistrict?.let(districts::add)
            record.scenicId?.takeIf { it.isNotBlank() }?.let(scenics::add)
            record.railId?.takeIf { it.isNotBlank() }?.let(rails::add)
            record.highwayId?.takeIf { it.isNotBlank() }?.let(highways::add)
        }

        val totalProvinces = catalog.regions.count { it.level == "province" }.takeIf { it > 0 } ?: 34
        val stats = LocalFootprintStatsSummary(
            provinceCount = provinces.size,
            totalProvinces = totalProvinces,
            cityCount = cities.size,
            districtCount = districts.size,
            scenicCount = scenics.size,
            totalScenicSpots = catalog.scenicSpots.size,
            railCount = rails.size,
            totalRailLines = catalog.railLines.size,
            highwayCount = highways.size,
            totalNationalRoads = catalog.nationalRoads.size,
            totalCheckins = records.size,
        )

        val items = records.sortedByDescending { it.checkedAt }.map { record ->
            toCheckinItem(record, catalog)
        }
        return FootprintSnapshot(
            stats = stats,
            litProvinceAdcodes = provinces.toSet(),
            provinceCheckinCounts = provinceCounts.toMap(),
            items = items,
        )
    }

    private fun toCheckinItem(
        record: LocalFootprintCheckinRecord,
        catalog: LoadedCatalog,
    ): LocalFootprintCheckinItem {
        val category = when {
            !record.scenicId.isNullOrBlank() -> LocalFootprintCategory.SCENIC
            !record.railId.isNullOrBlank() -> LocalFootprintCategory.RAIL
            !record.highwayId.isNullOrBlank() -> LocalFootprintCategory.HIGHWAY
            else -> LocalFootprintCategory.REGION
        }

        val regionParts = buildList {
            record.provinceCode?.let { code ->
                add(catalog.regionsByCode[code]?.name ?: code)
            }
            record.cityCode?.let { code ->
                val name = catalog.regionsByCode[code]?.name ?: code
                if (lastOrNull() != name) add(name)
            }
            record.districtCode?.let { code ->
                val name = catalog.regionsByCode[code]?.name ?: code
                if (lastOrNull() != name) add(name)
            }
        }
        val regionText = regionParts.joinToString(" · ").ifBlank {
            record.adcode?.let { displayRegionName(it, catalog) }.orEmpty()
        }

        val title = when (category) {
            LocalFootprintCategory.SCENIC -> {
                val spot = record.scenicId?.let(catalog.scenicByCode::get)
                if (spot != null) "${spot.name}（${spot.level}）" else "景区 ${record.scenicId.orEmpty()}"
            }
            LocalFootprintCategory.RAIL -> {
                val line = record.railId?.let(catalog.railByCode::get)
                if (line != null) "${line.name}（${line.startCity}—${line.endCity}）" else "轨道 ${record.railId.orEmpty()}"
            }
            LocalFootprintCategory.HIGHWAY -> {
                val road = record.highwayId?.let(catalog.roadByCode::get)
                if (road != null) "${road.code} ${road.name}" else "国道 ${record.highwayId.orEmpty()}"
            }
            LocalFootprintCategory.REGION,
            LocalFootprintCategory.ALL,
            -> {
                record.districtCode?.let { catalog.regionsByCode[it]?.name }
                    ?: record.cityCode?.let { catalog.regionsByCode[it]?.name }
                    ?: record.provinceCode?.let { catalog.regionsByCode[it]?.name }
                    ?: record.adcode?.let { displayRegionName(it, catalog) }
                    ?: "行政区打卡"
            }
        }

        val sourceLabel = when (record.source) {
            "manual_coordinate" -> "经纬度空间匹配"
            "manual_region" -> "行政区打卡"
            "manual_scenic" -> "景区目录"
            "manual_rail" -> "轨道目录"
            "manual_highway" -> "国道目录"
            else -> "本地记录"
        }

        return LocalFootprintCheckinItem(
            id = record.id,
            title = title,
            regionText = regionText.ifBlank {
                when (category) {
                    LocalFootprintCategory.RAIL -> record.railId?.let { catalog.railByCode[it] }
                        ?.let { "${it.startCity} → ${it.endCity}" } ?: "全国轨道"
                    LocalFootprintCategory.HIGHWAY -> record.highwayId?.let { catalog.roadByCode[it]?.regionHint }
                        ?: "全国国道"
                    else -> "中国境内"
                }
            },
            adcode = record.adcode,
            category = category,
            sourceLabel = sourceLabel,
            checkedAt = record.checkedAt,
            record = record,
        )
    }

    private fun displayRegionName(adcode: String, catalog: LoadedCatalog): String {
        val exact = catalog.regionsByCode[adcode]?.name
        if (exact != null) return exact
        val province = catalog.regionsByCode[adcode.take(2) + "0000"]?.name
        return if (province != null && adcode != adcode.take(2) + "0000") {
            "$province（$adcode）"
        } else {
            province ?: adcode
        }
    }

    companion object {
        internal val VALID_PROVINCE_PREFIXES: Set<String> = setOf(
            "11", "12", "13", "14", "15",
            "21", "22", "23",
            "31", "32", "33", "34", "35", "36", "37",
            "41", "42", "43", "44", "45", "46",
            "50", "51", "52", "53", "54",
            "61", "62", "63", "64", "65",
            "71", "81", "82",
        )

        internal fun isSixDigitAdcode(value: String): Boolean =
            value.length == 6 && value.all { it in '0'..'9' }

        internal fun isValidChinaAdcode(value: String): Boolean =
            isSixDigitAdcode(value) && value.take(2) in VALID_PROVINCE_PREFIXES

        internal fun resolveProvinceAdcode(record: LocalFootprintCheckinRecord): String? {
            val fromProvince = record.provinceCode?.trim()?.takeIf(::isValidChinaAdcode)
                ?.let { it.take(2) + "0000" }
            if (fromProvince != null) return fromProvince
            return record.adcode?.trim()?.takeIf(::isValidChinaAdcode)
                ?.let { it.take(2) + "0000" }
        }

        internal fun resolveAdcodeFromInput(
            rawInput: String,
            regions: List<ChinaRegionSeed>,
        ): String? {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return null
            if (isSixDigitAdcode(trimmed)) return trimmed.takeIf(::isValidChinaAdcode)
            val normalizedQuery = stripRegionSuffix(trimmed)

            regions.firstOrNull { it.name == trimmed }?.let { return it.adcode }
            regions.firstOrNull { stripRegionSuffix(it.name) == normalizedQuery && normalizedQuery.isNotEmpty() }
                ?.let { return it.adcode }
            regions.firstOrNull { it.name.contains(trimmed, ignoreCase = true) }?.let { return it.adcode }
            if (normalizedQuery.isNotEmpty()) {
                regions.firstOrNull { stripRegionSuffix(it.name).contains(normalizedQuery, ignoreCase = true) }
                    ?.let { return it.adcode }
            }
            return null
        }

        private fun stripRegionSuffix(name: String): String {
            var current = name.trim()
            val suffixes = listOf(
                "维吾尔自治区",
                "壮族自治区",
                "回族自治区",
                "特别行政区",
                "自治区",
                "自治州",
                "省",
                "市",
                "区",
                "县",
            )
            for (suffix in suffixes) {
                if (current.length > suffix.length && current.endsWith(suffix)) {
                    current = current.removeSuffix(suffix)
                    break
                }
            }
            return current
        }
    }
}
