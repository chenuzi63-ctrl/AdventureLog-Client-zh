package com.desarrollodroide.adventurelog.feature.locations.local

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaAttachmentRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaStorage
import com.desarrollodroide.adventurelog.core.data.LocalVisitRepository
import com.desarrollodroide.adventurelog.core.data.local.ChinaRegionSeed
import com.desarrollodroide.adventurelog.core.data.local.ChinaScenicSpot
import com.desarrollodroide.adventurelog.core.data.local.ChinaStaticCatalogLoader
import com.desarrollodroide.adventurelog.core.data.local.GeocodingSource
import com.desarrollodroide.adventurelog.core.data.local.LocalAmapConfigRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalChinaExtRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintCheckinRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintService
import com.desarrollodroide.adventurelog.core.data.local.LocalGeocodingRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalPoiResult
import com.desarrollodroide.adventurelog.core.data.local.LocalReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.database.Categories
import com.desarrollodroide.adventurelog.core.database.Locations
import com.desarrollodroide.adventurelog.core.database.Media_attachments
import com.desarrollodroide.adventurelog.core.database.Visits
import com.desarrollodroide.adventurelog.core.model.Location
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs

private const val MAX_LOCAL_QUERY_LIMIT = 5_000L
private const val MEDIA_OWNER_LOCATION = "location"
private const val MEDIA_TYPE_IMAGE = "image"
private const val FOOTPRINT_SOURCE_PLACE_VISITED = "place_visited"
private const val MAX_POI_RESULTS_LIMIT = 15
private const val COORD_DUPLICATE_EPSILON = 0.003
private const val NEARBY_SAME_NAME_EPSILON = 0.05

private val CHINA_PROVINCE_TOKEN_TO_PREFIX: List<Pair<String, String>> = listOf(
    "黑龙江" to "23",
    "内蒙古" to "15",
    "北京" to "11",
    "天津" to "12",
    "河北" to "13",
    "山西" to "14",
    "辽宁" to "21",
    "吉林" to "22",
    "上海" to "31",
    "江苏" to "32",
    "浙江" to "33",
    "安徽" to "34",
    "福建" to "35",
    "江西" to "36",
    "山东" to "37",
    "河南" to "41",
    "湖北" to "42",
    "湖南" to "43",
    "广东" to "44",
    "广西" to "45",
    "海南" to "46",
    "重庆" to "50",
    "四川" to "51",
    "贵州" to "52",
    "云南" to "53",
    "西藏" to "54",
    "陕西" to "61",
    "甘肃" to "62",
    "青海" to "63",
    "宁夏" to "64",
    "新疆" to "65",
    "台湾" to "71",
    "香港" to "81",
    "澳门" to "82",
)

internal fun resolvePoiProvincePrefix(candidate: LocalPoiCandidate): String? {
    val fromAdcode = candidate.adcode?.trim()?.takeIf(::isValidSixDigitAdcode)?.take(2)
    if (fromAdcode != null) return fromAdcode
    val haystack = listOfNotNull(candidate.address, candidate.displayName, candidate.name)
        .joinToString(" ")
    if (haystack.isBlank()) return null
    return CHINA_PROVINCE_TOKEN_TO_PREFIX.firstOrNull { (token, _) ->
        haystack.contains(token)
    }?.second
}

const val OSM_TIMEOUT_LOCAL_FALLBACK_MESSAGE =
    "默认海外源（OSM）在国内直连易超时；已启用本地省市/景区目录兜底，配置个人高德 Key 可解锁全量国内秒级联想"

enum class LocalPoiCandidateSource(val badgeLabel: String) {
    AMAP("高德"),
    OSM("OSM"),
    LOCAL("本地"),
}

data class LocalPoiCandidate(
    val id: String? = null,
    val name: String,
    val address: String? = null,
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val adcode: String? = null,
    val source: LocalPoiCandidateSource,
)

data class LocalPoiSearchState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<LocalPoiCandidate> = emptyList(),
    val errorMessage: String? = null,
    val hasSearched: Boolean = false,
    val isReverseGeocoding: Boolean = false,
    val hasAmapKey: Boolean = false,
    val usedLocalFallback: Boolean = false,
    val showAmapKeyGuide: Boolean = false,
)

data class LocalAmapKeySheetState(
    val show: Boolean = false,
    val hasKey: Boolean = false,
    val savedKey: String = "",
    val isTesting: Boolean = false,
    val isSaving: Boolean = false,
    val validationMessage: String? = null,
    val validationSuccess: Boolean? = null,
)

internal data class PoiSearchResolution(
    val results: List<LocalPoiCandidate>,
    val errorMessage: String?,
    val usedLocalFallback: Boolean,
    val showAmapKeyGuide: Boolean,
)

fun LocalPoiResult.toCandidate(): LocalPoiCandidate = LocalPoiCandidate(
    id = id,
    name = name,
    address = address,
    displayName = displayName,
    latitude = latitude,
    longitude = longitude,
    adcode = adcode?.trim()?.takeIf(::isValidSixDigitAdcode),
    source = when (source) {
        GeocodingSource.AMAP -> LocalPoiCandidateSource.AMAP
        GeocodingSource.OSM_NOMINATIM -> LocalPoiCandidateSource.OSM
    },
)

/**
 * Searches bundled China static catalog (provinces/cities + 5A/4A scenic spots) by fuzzy name,
 * region hierarchy, or 6-digit adcode. All coordinates are already WGS-84.
 */
fun searchLocalStaticCatalog(
    query: String,
    regions: List<ChinaRegionSeed>,
    scenicSpots: List<ChinaScenicSpot>,
    limit: Int = 10,
): List<LocalPoiCandidate> {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || limit <= 0) return emptyList()

    val normalizedQuery = normalizePoiToken(trimmed)
    val tokens = trimmed.lowercase()
        .split(Regex("[\\s,，、·/\\-]+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val regionByAdcode = regions.associateBy { it.adcode }
    val scored = mutableListOf<Pair<Int, LocalPoiCandidate>>()

    for (spot in scenicSpots) {
        val provinceName = regionByAdcode[spot.provinceAdcode]?.name.orEmpty()
        val cityName = spot.cityAdcode?.let { regionByAdcode[it]?.name }.orEmpty()
        val effectiveAdcode = spot.cityAdcode?.takeIf(::isValidSixDigitAdcode)
            ?: spot.provinceAdcode.takeIf(::isValidSixDigitAdcode)
        val searchBlob = listOf(spot.name, spot.regionText, provinceName, cityName, spot.level, effectiveAdcode.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val score = scoreCatalogEntry(
            rawQuery = trimmed,
            normalizedQuery = normalizedQuery,
            tokens = tokens,
            primaryName = spot.name,
            shortName = stripCommonPlaceSuffix(spot.name),
            adcode = effectiveAdcode,
            fullSearchBlob = searchBlob,
            isScenicSpot = true,
        )
        if (score > 0) {
            val address = spot.regionText.trim().takeIf { it.isNotEmpty() }
                ?: listOf(provinceName, cityName).filter { it.isNotBlank() }.distinct().joinToString(" · ")
                    .ifBlank { spot.name }
            val display = if (spot.level.isNotBlank()) {
                "${spot.name}（${spot.level}）· $address"
            } else {
                "${spot.name} · $address"
            }
            scored += score to LocalPoiCandidate(
                id = "local-scenic-${spot.code}",
                name = spot.name,
                address = address,
                displayName = display,
                latitude = spot.lat,
                longitude = spot.lon,
                adcode = effectiveAdcode,
                source = LocalPoiCandidateSource.LOCAL,
            )
        }
    }

    for (region in regions) {
        val parentName = region.parentAdcode?.let { regionByAdcode[it]?.name }.orEmpty()
        val shortName = stripAdminRegionSuffix(region.name)
        val validAdcode = region.adcode.takeIf(::isValidSixDigitAdcode)
        val searchBlob = listOf(parentName, region.name, shortName, region.adcode)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val score = scoreCatalogEntry(
            rawQuery = trimmed,
            normalizedQuery = normalizedQuery,
            tokens = tokens,
            primaryName = region.name,
            shortName = shortName,
            adcode = validAdcode,
            fullSearchBlob = searchBlob,
            isScenicSpot = false,
        )
        if (score > 0) {
            val address = when {
                parentName.isNotBlank() && parentName != region.name -> "$parentName · ${region.name}"
                region.level.equals("province", ignoreCase = true) -> "中国 · ${region.name}"
                else -> region.name
            }
            scored += score to LocalPoiCandidate(
                id = "local-region-${region.adcode}",
                name = region.name,
                address = address,
                displayName = address,
                latitude = region.lat,
                longitude = region.lon,
                adcode = validAdcode,
                source = LocalPoiCandidateSource.LOCAL,
            )
        }
    }

    return scored
        .sortedWith(
            compareByDescending<Pair<Int, LocalPoiCandidate>> { it.first }
                .thenBy { it.second.name.length }
                .thenBy { it.second.id.orEmpty() },
        )
        .map { it.second }
        .take(limit)
}

/**
 * Merges online POI candidates (prioritized first) with deduplicated local static catalog
 * candidates up to [limit].
 */
fun mergePoiCandidates(
    online: List<LocalPoiCandidate>,
    local: List<LocalPoiCandidate>,
    limit: Int = MAX_POI_RESULTS_LIMIT,
): List<LocalPoiCandidate> {
    if (limit <= 0) return emptyList()
    val merged = mutableListOf<LocalPoiCandidate>()
    fun isDuplicate(candidate: LocalPoiCandidate): Boolean {
        val candidateNorm = normalizePoiToken(candidate.name)
        if (candidateNorm.isEmpty()) return false
        val candidateProvince = resolvePoiProvincePrefix(candidate)
        return merged.any { existing ->
            val existingNorm = normalizePoiToken(existing.name)
            if (existingNorm.isEmpty()) return@any false
            val existingProvince = resolvePoiProvincePrefix(existing)
            if (existingProvince != null && candidateProvince != null && existingProvince != candidateProvince) {
                return@any false
            }
            val sameName = candidateNorm == existingNorm
            val closeCoords = abs(existing.latitude - candidate.latitude) < COORD_DUPLICATE_EPSILON &&
                abs(existing.longitude - candidate.longitude) < COORD_DUPLICATE_EPSILON
            val nearbyCoords = abs(existing.latitude - candidate.latitude) < NEARBY_SAME_NAME_EPSILON &&
                abs(existing.longitude - candidate.longitude) < NEARBY_SAME_NAME_EPSILON
            val sameProvince = existingProvince != null && existingProvince == candidateProvince
            val overlappingName = candidateNorm.contains(existingNorm) || existingNorm.contains(candidateNorm)
            (sameName && (sameProvince || nearbyCoords)) || (closeCoords && overlappingName)
        }
    }
    for (item in online) {
        if (merged.size >= limit) break
        if (!isDuplicate(item)) merged += item
    }
    for (item in local) {
        if (merged.size >= limit) break
        if (!isDuplicate(item)) merged += item
    }
    return merged
}

internal fun resolvePoiSearchOutcome(
    onlineResult: Result<List<LocalPoiResult>>?,
    localCandidates: List<LocalPoiCandidate>,
    hasAmapKey: Boolean,
    limit: Int = MAX_POI_RESULTS_LIMIT,
): PoiSearchResolution {
    if (onlineResult == null) {
        return if (localCandidates.isNotEmpty()) {
            PoiSearchResolution(
                results = localCandidates.take(limit),
                errorMessage = if (!hasAmapKey) {
                    OSM_TIMEOUT_LOCAL_FALLBACK_MESSAGE
                } else {
                    "在线搜点服务暂不可用，已启用本地省市/景区目录兜底"
                },
                usedLocalFallback = true,
                showAmapKeyGuide = !hasAmapKey,
            )
        } else {
            PoiSearchResolution(
                results = emptyList(),
                errorMessage = if (!hasAmapKey) {
                    OSM_TIMEOUT_LOCAL_FALLBACK_MESSAGE
                } else {
                    "搜点服务暂不可用，可继续手动填写保存"
                },
                usedLocalFallback = false,
                showAmapKeyGuide = !hasAmapKey,
            )
        }
    }

    return onlineResult.fold(
        onSuccess = { onlinePois ->
            val onlineCandidates = onlinePois.map { it.toCandidate() }
            val merged = mergePoiCandidates(online = onlineCandidates, local = localCandidates, limit = limit)
            when {
                onlineCandidates.isNotEmpty() -> PoiSearchResolution(
                    results = merged,
                    errorMessage = null,
                    usedLocalFallback = false,
                    showAmapKeyGuide = false,
                )
                localCandidates.isNotEmpty() -> PoiSearchResolution(
                    results = merged,
                    errorMessage = if (!hasAmapKey) {
                        "在线源未命中结果，已启用本地省市/景区目录兜底；配置个人高德 Key 可解锁全量国内秒级联想"
                    } else {
                        "在线源未命中结果，已为你展示本地省市/景区目录候选"
                    },
                    usedLocalFallback = true,
                    showAmapKeyGuide = !hasAmapKey,
                )
                else -> PoiSearchResolution(
                    results = emptyList(),
                    errorMessage = if (!hasAmapKey) {
                        "未找到相关地点；可尝试更具体的关键词、手动填写，或配置个人高德 Key 解锁全量国内秒级联想"
                    } else {
                        "未找到相关地点，可尝试更具体的关键词或手动填写"
                    },
                    usedLocalFallback = false,
                    showAmapKeyGuide = !hasAmapKey,
                )
            }
        },
        onFailure = {
            if (!hasAmapKey) {
                PoiSearchResolution(
                    results = localCandidates.take(limit),
                    errorMessage = OSM_TIMEOUT_LOCAL_FALLBACK_MESSAGE,
                    usedLocalFallback = localCandidates.isNotEmpty(),
                    showAmapKeyGuide = true,
                )
            } else if (localCandidates.isNotEmpty()) {
                PoiSearchResolution(
                    results = localCandidates.take(limit),
                    errorMessage = "在线搜点请求失败，已启用本地省市/景区目录兜底",
                    usedLocalFallback = true,
                    showAmapKeyGuide = false,
                )
            } else {
                PoiSearchResolution(
                    results = emptyList(),
                    errorMessage = "在线搜点失败且本地目录未命中，仍可手动填写保存",
                    usedLocalFallback = false,
                    showAmapKeyGuide = false,
                )
            }
        },
    )
}

private fun scoreCatalogEntry(
    rawQuery: String,
    normalizedQuery: String,
    tokens: List<String>,
    primaryName: String,
    shortName: String,
    adcode: String?,
    fullSearchBlob: String,
    isScenicSpot: Boolean,
): Int {
    val normName = normalizePoiToken(primaryName)
    val normShort = normalizePoiToken(shortName)
    val normBlob = fullSearchBlob.lowercase()
    val scenicBonus = if (isScenicSpot) 15 else 0

    if (adcode != null && adcode == rawQuery) return 960 + scenicBonus
    if (normalizedQuery.isNotEmpty()) {
        if (normName == normalizedQuery || normShort == normalizedQuery) return 1000 + scenicBonus
        if (normName.startsWith(normalizedQuery) || normShort.startsWith(normalizedQuery)) return 860 + scenicBonus
        if (normName.contains(normalizedQuery) || normShort.contains(normalizedQuery)) return 760 + scenicBonus
    }
    if (tokens.isNotEmpty() && tokens.all { normBlob.contains(it) }) {
        val allInName = tokens.all { primaryName.lowercase().contains(it) }
        return (if (allInName) 700 else 580) + scenicBonus
    }
    if (normalizedQuery.length >= 2 && isSubsequence(normalizedQuery, normName)) {
        return 460 + scenicBonus
    }
    return 0
}

private fun normalizePoiToken(value: String): String = value
    .trim()
    .lowercase()
    .replace(Regex("[\\s·・,，。()（）\\[\\]【】\\-_]+"), "")

private fun stripAdminRegionSuffix(name: String): String {
    val suffixes = listOf(
        "维吾尔自治区",
        "壮族自治区",
        "回族自治区",
        "特别行政区",
        "自治区",
        "省",
        "市",
    )
    for (suffix in suffixes) {
        if (name.length > suffix.length && name.endsWith(suffix)) {
            return name.removeSuffix(suffix)
        }
    }
    return name
}

private fun stripCommonPlaceSuffix(name: String): String {
    val suffixes = listOf("风景名胜区", "旅游景区", "旅游区", "风景区", "景区")
    for (suffix in suffixes) {
        if (name.length > suffix.length && name.endsWith(suffix)) {
            return name.removeSuffix(suffix)
        }
    }
    return name
}

private fun isSubsequence(needle: String, haystack: String): Boolean {
    if (needle.isEmpty()) return false
    var i = 0
    for (ch in haystack) {
        if (ch == needle[i]) {
            i++
            if (i == needle.length) return true
        }
    }
    return false
}

class LocalPlacesViewModel(
    private val locationRepository: LocalLocationRepository,
    private val categoryRepository: LocalCategoryRepository,
    private val visitRepository: LocalVisitRepository,
    private val mediaAttachmentRepository: LocalMediaAttachmentRepository,
    private val mediaStorage: LocalMediaStorage,
    private val geocodingRepository: LocalGeocodingRepository? = null,
    private val footprintService: LocalFootprintService? = null,
    private val staticCatalogLoader: ChinaStaticCatalogLoader? = null,
    private val amapConfigRepository: LocalAmapConfigRepository? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val chinaExtRepository: LocalChinaExtRepository? = null,
    private val poiSearcher: (suspend (query: String, limit: Int) -> Result<List<LocalPoiResult>>)? = null,
    private val reverseGeocoder: (suspend (latitude: Double, longitude: Double) -> Result<LocalReverseGeocodeResult>)? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocalPlacesUiState(isLoading = true))
    val uiState: StateFlow<LocalPlacesUiState> = _uiState.asStateFlow()

    private val _poiSearchState = MutableStateFlow(LocalPoiSearchState())
    val poiSearchState: StateFlow<LocalPoiSearchState> = _poiSearchState.asStateFlow()

    private val _amapKeySheetState = MutableStateFlow(LocalAmapKeySheetState())
    val amapKeySheetState: StateFlow<LocalAmapKeySheetState> = _amapKeySheetState.asStateFlow()

    private var poiSearchJob: Job? = null
    private var reverseGeocodeJob: Job? = null
    private var reverseGeocodeGeneration: Long = 0L

    init {
        refresh()
        amapConfigRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeHasKey().collect { hasKey ->
                    _poiSearchState.update { it.copy(hasAmapKey = hasKey) }
                    _amapKeySheetState.update { it.copy(hasKey = hasKey) }
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runLocalIo("加载本地地点失败") {
                categoryRepository.initializeDefaults()
                val snapshot = loadSnapshot(selectedId = _uiState.value.selectedDetail?.place?.id)
                _uiState.update { current ->
                    current.copy(
                        places = snapshot.places,
                        categories = snapshot.categories,
                        coverUris = snapshot.coverUris,
                        selectedDetail = snapshot.selectedDetail,
                        isLoading = false,
                        errorMessage = null,
                    )
                }
            }
        }
    }

    fun updateKeyword(keyword: String) {
        _uiState.update { it.copy(filter = it.filter.copy(keyword = keyword)) }
    }

    fun selectCategory(categoryId: String?) {
        _uiState.update { it.copy(filter = it.filter.copy(categoryId = categoryId)) }
    }

    fun selectVisitedFilter(visitedFilter: LocalVisitedFilter) {
        _uiState.update { it.copy(filter = it.filter.copy(visitedFilter = visitedFilter)) }
    }

    fun toggleFavoritesOnly() {
        _uiState.update { it.copy(filter = it.filter.copy(favoritesOnly = !it.filter.favoritesOnly)) }
    }

    fun clearFilters() {
        _uiState.update { it.copy(filter = LocalPlaceFilter()) }
    }

    fun toggleFavorite(locationId: String) {
        viewModelScope.launch {
            runLocalIo("更新收藏状态失败") {
                locationRepository.toggleFavorite(locationId)
                reloadState(selectedId = _uiState.value.selectedDetail?.place?.id)
            }
        }
    }

    fun toggleVisited(locationId: String) {
        viewModelScope.launch {
            runLocalIo("更新到访状态失败") {
                val now = System.currentTimeMillis()
                locationRepository.toggleVisited(locationId, now)
                val updated = locationRepository.get(locationId)
                if (updated != null) {
                    if (updated.is_visited == 1L) {
                        val preservedCheckedAt = resolveAutoFootprintTimestamp(locationId, now)
                        launchFootprintSync(updated, preservedCheckedAt)
                    } else {
                        cleanupAutoFootprint(locationId)
                    }
                }
                reloadState(selectedId = _uiState.value.selectedDetail?.place?.id)
            }
        }
    }

    fun searchPoi(query: String) {
        val trimmed = query.trim()
        poiSearchJob?.cancel()
        if (trimmed.isEmpty()) {
            _poiSearchState.update {
                it.copy(
                    query = query,
                    isSearching = false,
                    results = emptyList(),
                    errorMessage = "请输入地点关键词",
                    hasSearched = false,
                    usedLocalFallback = false,
                    showAmapKeyGuide = false,
                )
            }
            return
        }
        poiSearchJob = viewModelScope.launch {
            _poiSearchState.update {
                it.copy(
                    query = query,
                    isSearching = true,
                    errorMessage = null,
                    hasSearched = true,
                    usedLocalFallback = false,
                    showAmapKeyGuide = false,
                )
            }
            val hasAmapKey = try {
                amapConfigRepository?.getKey() != null
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                false
            }
            val localCandidates = loadLocalStaticCandidates(trimmed)
            val onlineCall: (suspend () -> Result<List<LocalPoiResult>>)? = when {
                poiSearcher != null -> { { poiSearcher.invoke(trimmed, 10) } }
                geocodingRepository != null -> { { geocodingRepository.searchPoi(trimmed, limit = 10) } }
                else -> null
            }
            if (onlineCall == null) {
                val resolution = resolvePoiSearchOutcome(
                    onlineResult = null,
                    localCandidates = localCandidates,
                    hasAmapKey = hasAmapKey,
                    limit = MAX_POI_RESULTS_LIMIT,
                )
                _poiSearchState.update {
                    it.copy(
                        isSearching = false,
                        results = resolution.results,
                        errorMessage = resolution.errorMessage,
                        hasAmapKey = hasAmapKey,
                        usedLocalFallback = resolution.usedLocalFallback,
                        showAmapKeyGuide = resolution.showAmapKeyGuide,
                    )
                }
                return@launch
            }
            val immediateLocal = mergePoiCandidates(
                online = emptyList(),
                local = localCandidates,
                limit = MAX_POI_RESULTS_LIMIT,
            )
            _poiSearchState.update {
                it.copy(
                    isSearching = true,
                    results = immediateLocal,
                    errorMessage = null,
                    hasAmapKey = hasAmapKey,
                    usedLocalFallback = immediateLocal.isNotEmpty(),
                    showAmapKeyGuide = false,
                )
            }
            val onlineResult = try {
                onlineCall()
            } catch (ce: CancellationException) {
                throw ce
            } catch (error: Throwable) {
                Result.failure(error)
            }
            val resolution = resolvePoiSearchOutcome(
                onlineResult = onlineResult,
                localCandidates = localCandidates,
                hasAmapKey = hasAmapKey,
                limit = MAX_POI_RESULTS_LIMIT,
            )
            _poiSearchState.update {
                it.copy(
                    isSearching = false,
                    results = resolution.results,
                    errorMessage = resolution.errorMessage,
                    hasAmapKey = hasAmapKey,
                    usedLocalFallback = resolution.usedLocalFallback,
                    showAmapKeyGuide = resolution.showAmapKeyGuide,
                )
            }
        }
    }

    fun clearPoiSearch() {
        poiSearchJob?.cancel()
        invalidateReverseGeocode()
        _poiSearchState.update { current ->
            LocalPoiSearchState(hasAmapKey = current.hasAmapKey)
        }
    }

    fun invalidateReverseGeocode(): Long {
        reverseGeocodeGeneration += 1L
        reverseGeocodeJob?.cancel()
        _poiSearchState.update { it.copy(isReverseGeocoding = false) }
        return reverseGeocodeGeneration
    }

    fun openAmapKeyConfig() {
        viewModelScope.launch {
            val saved = runCatching { amapConfigRepository?.getKey().orEmpty() }.getOrDefault("")
            _amapKeySheetState.update {
                it.copy(
                    show = true,
                    hasKey = saved.isNotBlank(),
                    savedKey = saved,
                    isTesting = false,
                    isSaving = false,
                    validationMessage = null,
                    validationSuccess = null,
                )
            }
        }
    }

    fun dismissAmapKeyConfig() {
        _amapKeySheetState.update { it.copy(show = false) }
    }

    fun clearAmapKeyValidation() {
        _amapKeySheetState.update {
            it.copy(validationMessage = null, validationSuccess = null)
        }
    }

    fun testAmapKey(key: String) {
        val repo = amapConfigRepository
        if (repo == null) {
            _amapKeySheetState.update {
                it.copy(
                    validationSuccess = false,
                    validationMessage = "当前环境未启用高德 Key 配置仓储",
                )
            }
            return
        }
        viewModelScope.launch {
            _amapKeySheetState.update {
                it.copy(isTesting = true, validationMessage = null, validationSuccess = null)
            }
            val result = repo.testKeyValidity(key)
            _amapKeySheetState.update {
                it.copy(
                    isTesting = false,
                    validationSuccess = result.isValid,
                    validationMessage = if (result.isValid) {
                        "高德 Key 验证通过，可用于国内 POI 与逆地理增强"
                    } else {
                        result.errorMessage ?: "高德 Key 验证失败"
                    },
                )
            }
        }
    }

    fun saveAmapKey(
        key: String,
        autoRetryQuery: String? = null,
    ) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            _amapKeySheetState.update {
                it.copy(
                    validationSuccess = false,
                    validationMessage = "高德 WebService Key 不能为空",
                )
            }
            return
        }
        val repo = amapConfigRepository
        if (repo == null) {
            _amapKeySheetState.update {
                it.copy(
                    validationSuccess = false,
                    validationMessage = "当前环境未启用高德 Key 配置仓储",
                )
            }
            return
        }
        viewModelScope.launch {
            _amapKeySheetState.update { it.copy(isSaving = true) }
            runCatching { repo.saveKey(trimmed) }
                .onSuccess {
                    _amapKeySheetState.update {
                        it.copy(
                            show = false,
                            hasKey = true,
                            savedKey = trimmed,
                            isSaving = false,
                            validationMessage = null,
                            validationSuccess = null,
                        )
                    }
                    _poiSearchState.update { it.copy(hasAmapKey = true) }
                    val effectiveQuery = (autoRetryQuery ?: _poiSearchState.value.query).trim()
                    _uiState.update {
                        it.copy(
                            statusMessage = if (effectiveQuery.isNotEmpty()) {
                                "已保存高德 Key，正在重新搜索「$effectiveQuery」"
                            } else {
                                "已保存高德 WebService Key"
                            },
                        )
                    }
                    if (effectiveQuery.isNotEmpty()) {
                        searchPoi(effectiveQuery)
                    }
                }
                .onFailure { error ->
                    _amapKeySheetState.update {
                        it.copy(
                            isSaving = false,
                            validationSuccess = false,
                            validationMessage = error.message?.takeIf { msg -> msg.isNotBlank() } ?: "保存高德 Key 失败",
                        )
                    }
                }
        }
    }

    fun clearAmapKey() {
        val repo = amapConfigRepository ?: return
        viewModelScope.launch {
            _amapKeySheetState.update { it.copy(isSaving = true) }
            runCatching { repo.clearKey() }
                .onSuccess {
                    _amapKeySheetState.update {
                        it.copy(
                            show = false,
                            hasKey = false,
                            savedKey = "",
                            isSaving = false,
                            validationMessage = null,
                            validationSuccess = null,
                        )
                    }
                    _poiSearchState.update { it.copy(hasAmapKey = false) }
                    _uiState.update { it.copy(statusMessage = "已清除高德 WebService Key") }
                }
                .onFailure { error ->
                    _amapKeySheetState.update {
                        it.copy(
                            isSaving = false,
                            validationSuccess = false,
                            validationMessage = error.message?.takeIf { msg -> msg.isNotBlank() } ?: "清除高德 Key 失败",
                        )
                    }
                }
        }
    }

    private suspend fun loadLocalStaticCandidates(query: String): List<LocalPoiCandidate> {
        val loader = staticCatalogLoader ?: return emptyList()
        return withContext(ioDispatcher) {
            runCatching {
                searchLocalStaticCatalog(
                    query = query,
                    regions = loader.regions,
                    scenicSpots = loader.scenicSpots,
                    limit = 10,
                )
            }.getOrDefault(emptyList())
        }
    }

    fun reverseGeocode(
        latitude: Double,
        longitude: Double,
        shouldApply: (Double, Double) -> Boolean = { _, _ -> true },
        onResult: (LocalReverseGeocodeResult) -> Unit,
    ) {
        if (!latitude.isFinite() || !longitude.isFinite() || latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            _uiState.update { it.copy(statusMessage = "经纬度格式无效，无法解析地址") }
            return
        }
        val resolver: (suspend () -> Result<LocalReverseGeocodeResult>)? = when {
            reverseGeocoder != null -> { { reverseGeocoder.invoke(latitude, longitude) } }
            geocodingRepository != null -> { { geocodingRepository.reverseGeocode(latitude, longitude) } }
            else -> null
        }
        if (resolver == null) {
            _uiState.update { it.copy(statusMessage = "逆地理服务暂不可用，仍可手动填写保存") }
            return
        }
        reverseGeocodeJob?.cancel()
        val requestGeneration = ++reverseGeocodeGeneration
        reverseGeocodeJob = viewModelScope.launch {
            _poiSearchState.update { it.copy(isReverseGeocoding = true) }
            val result = try {
                resolver()
            } catch (ce: CancellationException) {
                throw ce
            } catch (error: Throwable) {
                Result.failure(error)
            }
            if (requestGeneration != reverseGeocodeGeneration) return@launch
            _poiSearchState.update { it.copy(isReverseGeocoding = false) }
            result.fold(
                onSuccess = { resolved ->
                    var applied = false
                    withContext(Dispatchers.Main.immediate) {
                        if (requestGeneration == reverseGeocodeGeneration && shouldApply(latitude, longitude)) {
                            onResult(resolved)
                            applied = true
                        }
                    }
                    if (applied) {
                        val suffix = if (isValidSixDigitAdcode(resolved.adcode)) "并获取行政区划" else ""
                        _uiState.update { it.copy(statusMessage = "已解析地址$suffix") }
                    }
                },
                onFailure = {
                    if (requestGeneration == reverseGeocodeGeneration) {
                        _uiState.update { it.copy(statusMessage = "解析地址失败（可能离线），仍可手动保存") }
                    }
                },
            )
        }
    }

    fun openDetail(locationId: String) {
        viewModelScope.launch {
            runLocalIo("读取地点详情失败") {
                val detail = loadDetailSync(locationId)
                _uiState.update { it.copy(selectedDetail = detail, errorMessage = null) }
            }
        }
    }

    fun closeDetail() {
        _uiState.update { it.copy(selectedDetail = null) }
    }

    fun savePlace(
        draft: LocalPlaceEditorDraft,
        onSaved: (LocalPlaceRecord) -> Unit = {},
    ) {
        if (_uiState.value.isSaving) return
        val validation = draft.validate()
        val input = validation.input ?: return
        val stableId = input.id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val writeResult = try {
                withContext(ioDispatcher) {
                    val now = System.currentTimeMillis()
                    val existing = locationRepository.get(stableId)
                    val row = if (existing == null) {
                        Locations(
                            id = stableId,
                            name = input.name,
                            description = input.description,
                            category_id = input.categoryId,
                            latitude = input.latitude,
                            longitude = input.longitude,
                            address = input.address,
                            country_code = null,
                            region_code = null,
                            adcode = input.adcode,
                            rating = input.rating,
                            is_visited = if (input.isVisited) 1L else 0L,
                            is_favorite = if (input.isFavorite) 1L else 0L,
                            created_at = now,
                            updated_at = now,
                        ).also(locationRepository::insert)
                    } else {
                        existing.copy(
                            name = input.name,
                            description = input.description,
                            category_id = input.categoryId,
                            latitude = input.latitude,
                            longitude = input.longitude,
                            address = input.address,
                            adcode = input.adcode,
                            rating = input.rating,
                            is_visited = if (input.isVisited) 1L else 0L,
                            is_favorite = if (input.isFavorite) 1L else 0L,
                            updated_at = now,
                        ).also(locationRepository::update)
                    }
                    if (row.is_visited == 1L) {
                        val preservedCheckedAt = resolveAutoFootprintTimestamp(row.id, now)
                        launchFootprintSync(row, preservedCheckedAt)
                    } else {
                        cleanupAutoFootprint(row.id)
                    }
                    Pair(row.toRecord(), existing == null)
                }
            } catch (ce: CancellationException) {
                _uiState.update { it.copy(isSaving = false) }
                throw ce
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message?.takeIf { msg -> msg.isNotBlank() } ?: "保存地点失败",
                    )
                }
                return@launch
            }

            val (savedRecord, isInserted) = writeResult
            val savedNotice = if (isInserted) "已保存地点「${savedRecord.name}」" else "已更新地点「${savedRecord.name}」"
            val selectedId = if (_uiState.value.selectedDetail?.place?.id == savedRecord.id) savedRecord.id else null

            try {
                withContext(ioDispatcher) {
                    reloadState(
                        selectedId = selectedId,
                        statusMessage = savedNotice,
                    )
                }
                _uiState.update { it.copy(isSaving = false) }
            } catch (ce: CancellationException) {
                _uiState.update { it.copy(isSaving = false) }
                throw ce
            } catch (refreshError: Throwable) {
                val detailReason = refreshError.message?.takeIf { it.isNotBlank() } ?: "请稍后重试"
                _uiState.update { current ->
                    val updatedDetail = current.selectedDetail
                        ?.takeIf { it.place.id == savedRecord.id }
                        ?.copy(place = savedRecord)
                        ?: current.selectedDetail
                    current.copy(
                        places = applyPlaceUpsert(current.places, savedRecord),
                        selectedDetail = updatedDetail,
                        isLoading = false,
                        isSaving = false,
                        statusMessage = savedNotice,
                        errorMessage = "地点已保存，但刷新列表失败：$detailReason",
                    )
                }
            }

            withContext(Dispatchers.Main.immediate) {
                onSaved(savedRecord)
            }
        }
    }

    fun deletePlace(
        locationId: String,
        onDeleted: () -> Unit = {},
    ) {
        viewModelScope.launch {
            runLocalIo("删除地点失败") {
                val name = locationRepository.get(locationId)?.name
                locationRepository.delete(locationId)
                cleanupAutoFootprint(locationId)
                val nextSelected = _uiState.value.selectedDetail?.place?.id?.takeUnless { it == locationId }
                reloadState(
                    selectedId = nextSelected,
                    statusMessage = if (name != null) "已删除「$name」并清理本地媒体" else "已删除地点",
                )
                withContext(Dispatchers.Main.immediate) {
                    onDeleted()
                }
            }
        }
    }

    fun addVisit(
        locationId: String,
        isoDate: String,
        notes: String,
    ) {
        val dateMillis = parseIsoDateToEpochMillis(isoDate)
        if (dateMillis == null) {
            _uiState.update { it.copy(statusMessage = "日期格式需为 YYYY-MM-DD") }
            return
        }
        viewModelScope.launch {
            runLocalIo("添加到访记录失败") {
                val now = System.currentTimeMillis()
                visitRepository.insert(
                    Visits(
                        id = UUID.randomUUID().toString(),
                        location_id = locationId,
                        start_date = dateMillis,
                        end_date = dateMillis,
                        timezone = TimeZone.getDefault().id,
                        notes = notes.trim().takeIf { it.isNotEmpty() },
                        created_at = now,
                        updated_at = now,
                    ),
                )
                val place = locationRepository.get(locationId)
                if (place != null) {
                    if (place.is_visited == 0L) {
                        locationRepository.toggleVisited(locationId, now)
                    }
                    val latestVisitMillis = visitRepository.list(locationId)
                        .mapNotNull { it.start_date }
                        .maxOrNull()
                        ?: dateMillis
                    launchFootprintSync(place.copy(is_visited = 1L), latestVisitMillis)
                }
                reloadState(selectedId = locationId, statusMessage = "已添加到访记录")
            }
        }
    }

    fun deleteVisit(locationId: String, visitId: String) {
        viewModelScope.launch {
            runLocalIo("删除到访记录失败") {
                val now = System.currentTimeMillis()
                visitRepository.delete(visitId)
                val remainingVisits = visitRepository.list(locationId)
                val place = locationRepository.get(locationId)
                if (remainingVisits.isEmpty()) {
                    cleanupAutoFootprint(locationId)
                    if (place != null && place.is_visited == 1L) {
                        locationRepository.toggleVisited(locationId, now)
                    }
                } else if (place != null && place.is_visited == 1L) {
                    val latestVisitMillis = remainingVisits.mapNotNull { it.start_date }.maxOrNull() ?: now
                    launchFootprintSync(place, latestVisitMillis)
                }
                reloadState(selectedId = locationId, statusMessage = "已删除到访记录")
            }
        }
    }

    fun importLocalPhoto(
        locationId: String,
        openStream: () -> InputStream?,
        mimeType: String? = null,
        extension: String = "jpg",
        resolveMimeType: (() -> String?)? = null,
        resolveExtension: ((String?) -> String?)? = null,
    ) {
        viewModelScope.launch {
            runLocalIo("保存本地照片失败") {
                val resolvedMimeType = resolveMimeType?.let { resolver ->
                    try {
                        resolver()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        null
                    }
                } ?: mimeType
                val rawExt = resolveExtension?.let { resolver ->
                    try {
                        resolver(resolvedMimeType)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        null
                    }
                } ?: extension
                val safeExt = rawExt.filter { it.isLetterOrDigit() }.lowercase().take(12).ifEmpty { "jpg" }
                val stream = openStream() ?: throw IllegalStateException("无法读取所选图片")
                val relPath = stream.use { input ->
                    mediaStorage.write(LocalMediaStorage.Folder.IMAGES, input, safeExt)
                }
                val file = mediaStorage.resolve(relPath)
                val existingMedia = mediaAttachmentRepository.list(MEDIA_OWNER_LOCATION, locationId)
                val now = System.currentTimeMillis()
                mediaAttachmentRepository.insert(
                    Media_attachments(
                        id = UUID.randomUUID().toString(),
                        owner_type = MEDIA_OWNER_LOCATION,
                        owner_id = locationId,
                        media_type = MEDIA_TYPE_IMAGE,
                        rel_path = relPath,
                        mime_type = resolvedMimeType ?: "image/jpeg",
                        size_bytes = file.length(),
                        is_primary = if (existingMedia.isEmpty()) 1L else 0L,
                        sort_order = existingMedia.size.toLong(),
                        created_at = now,
                    ),
                )
                reloadState(selectedId = locationId, statusMessage = "已保存照片到本地目录")
            }
        }
    }

    fun setPrimaryMedia(locationId: String, mediaId: String) {
        viewModelScope.launch {
            runLocalIo("设置封面失败") {
                val items = mediaAttachmentRepository.list(MEDIA_OWNER_LOCATION, locationId)
                items.forEach { item ->
                    val shouldBePrimary = if (item.id == mediaId) 1L else 0L
                    if (item.is_primary != shouldBePrimary) {
                        mediaAttachmentRepository.update(item.copy(is_primary = shouldBePrimary))
                    }
                }
                reloadState(selectedId = locationId, statusMessage = "已更新地点封面")
            }
        }
    }

    fun deleteMedia(locationId: String, mediaId: String) {
        viewModelScope.launch {
            runLocalIo("删除本地照片失败") {
                mediaAttachmentRepository.delete(mediaId)
                val remaining = mediaAttachmentRepository.list(MEDIA_OWNER_LOCATION, locationId)
                if (remaining.isNotEmpty() && remaining.none { it.is_primary == 1L }) {
                    mediaAttachmentRepository.update(remaining.first().copy(is_primary = 1L))
                }
                reloadState(selectedId = locationId, statusMessage = "已删除照片并清理本地文件")
            }
        }
    }

    fun prepareShareLocation(
        locationId: String,
        onReady: (Location) -> Unit,
    ) {
        viewModelScope.launch {
            runLocalIo("准备分享卡数据失败") {
                val detail = loadDetailSync(locationId) ?: return@runLocalIo
                val shareable = detail.toShareableLocation()
                withContext(Dispatchers.Main.immediate) {
                    onReady(shareable)
                }
            }
        }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun autoFootprintId(locationId: String): String = "place-$locationId"

    private suspend fun resolveAutoFootprintTimestamp(locationId: String, fallbackNow: Long): Long {
        val latestVisitMillis = visitRepository.list(locationId)
            .mapNotNull { it.start_date }
            .maxOrNull()
        if (latestVisitMillis != null) return latestVisitMillis
        val existingCheckin = chinaExtRepository?.let { repo ->
            try {
                repo.getCheckin(autoFootprintId(locationId))
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                null
            }
        }
        return existingCheckin
            ?.takeIf { it.source == FOOTPRINT_SOURCE_PLACE_VISITED }
            ?.checkedAt
            ?: fallbackNow
    }

    private suspend fun cleanupAutoFootprint(locationId: String) {
        val repo = chinaExtRepository ?: return
        val autoId = autoFootprintId(locationId)
        try {
            val existing = repo.getCheckin(autoId)
            if (existing != null && existing.source == FOOTPRINT_SOURCE_PLACE_VISITED) {
                repo.deleteCheckin(autoId)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Keep primary place mutation resilient if footprint cleanup fails
        }
    }

    private fun launchFootprintSync(row: Locations, checkedAt: Long) {
        val service = footprintService ?: return
        val validAdcode = row.adcode?.takeIf(::isValidSixDigitAdcode)
        val lat = row.latitude?.takeIf { it.isFinite() }
        val lng = row.longitude?.takeIf { it.isFinite() }
        if (validAdcode == null && (lat == null || lng == null)) return
        viewModelScope.launch(ioDispatcher) {
            try {
                service.upsertCheckin(
                    record = LocalFootprintCheckinRecord(
                        id = autoFootprintId(row.id),
                        locationId = row.id,
                        adcode = validAdcode,
                        checkedAt = checkedAt,
                        source = FOOTPRINT_SOURCE_PLACE_VISITED,
                    ),
                    lat = lat,
                    lng = lng,
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Non-blocking best-effort footprint sync
            }
        }
    }

    private suspend fun runLocalIo(
        fallbackMessage: String,
        block: suspend () -> Unit,
    ) {
        try {
            withContext(ioDispatcher) { block() }
        } catch (ce: CancellationException) {
            throw ce
        } catch (error: Throwable) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = error.message?.takeIf { msg -> msg.isNotBlank() } ?: fallbackMessage,
                )
            }
        }
    }

    private fun reloadState(
        selectedId: String?,
        statusMessage: String? = null,
    ) {
        val snapshot = loadSnapshot(selectedId = selectedId)
        _uiState.update { current ->
            current.copy(
                places = snapshot.places,
                categories = snapshot.categories,
                coverUris = snapshot.coverUris,
                selectedDetail = snapshot.selectedDetail,
                isLoading = false,
                errorMessage = null,
                statusMessage = statusMessage ?: current.statusMessage,
            )
        }
    }

    private data class LocalSnapshot(
        val places: List<LocalPlaceRecord>,
        val categories: List<LocalCategoryRecord>,
        val coverUris: Map<String, String>,
        val selectedDetail: LocalPlaceDetail?,
    )

    private fun loadSnapshot(selectedId: String?): LocalSnapshot {
        val categories = categoryRepository.list().map { it.toRecord() }
        val places = locationRepository.search(limit = MAX_LOCAL_QUERY_LIMIT, offset = 0L).map { it.toRecord() }
        val coverUris = buildMap {
            for (place in places) {
                val media = mediaAttachmentRepository.list(MEDIA_OWNER_LOCATION, place.id)
                val primary = media.firstOrNull { it.is_primary == 1L } ?: media.firstOrNull()
                val uri = primary?.let { resolveMediaUri(it.rel_path) }
                if (uri != null) put(place.id, uri)
            }
        }
        val detail = selectedId?.let { loadDetailSync(it, categories) }
        return LocalSnapshot(
            places = places,
            categories = categories,
            coverUris = coverUris,
            selectedDetail = detail,
        )
    }

    private fun loadDetailSync(
        locationId: String,
        cachedCategories: List<LocalCategoryRecord>? = null,
    ): LocalPlaceDetail? {
        val row = locationRepository.get(locationId) ?: return null
        val categories = cachedCategories ?: categoryRepository.list().map { it.toRecord() }
        val category = row.category_id?.let { cid -> categories.firstOrNull { it.id == cid } }
        val visits = visitRepository.list(locationId).map { it.toRecord() }
        val media = mediaAttachmentRepository.list(MEDIA_OWNER_LOCATION, locationId).map { item ->
            item.toRecord(resolvedUri = resolveMediaUri(item.rel_path))
        }
        return LocalPlaceDetail(
            place = row.toRecord(),
            category = category,
            visits = visits,
            media = media,
        )
    }

    private fun resolveMediaUri(relPath: String): String? = runCatching {
        val file = mediaStorage.resolve(relPath)
        if (file.exists()) Uri.fromFile(file).toString() else null
    }.getOrNull()
}

private fun Categories.toRecord(): LocalCategoryRecord = LocalCategoryRecord(
    id = id,
    name = name,
    displayName = display_name,
    icon = icon,
    isBuiltin = is_builtin == 1L,
)

private fun Locations.toRecord(): LocalPlaceRecord = LocalPlaceRecord(
    id = id,
    name = name,
    description = description,
    categoryId = category_id,
    latitude = latitude,
    longitude = longitude,
    address = address,
    countryCode = country_code,
    regionCode = region_code,
    adcode = adcode,
    rating = rating,
    isVisited = is_visited == 1L,
    isFavorite = is_favorite == 1L,
    createdAt = created_at,
    updatedAt = updated_at,
)

private fun Visits.toRecord(): LocalVisitRecord = LocalVisitRecord(
    id = id,
    locationId = location_id,
    startDateMillis = start_date,
    endDateMillis = end_date,
    timezone = timezone,
    notes = notes,
    createdAt = created_at,
    updatedAt = updated_at,
)

private fun Media_attachments.toRecord(resolvedUri: String?): LocalMediaRecord = LocalMediaRecord(
    id = id,
    ownerType = owner_type,
    ownerId = owner_id,
    mediaType = media_type,
    relPath = rel_path,
    resolvedUri = resolvedUri,
    mimeType = mime_type,
    sizeBytes = size_bytes,
    isPrimary = is_primary == 1L,
    sortOrder = sort_order.toInt(),
    createdAt = created_at,
)
