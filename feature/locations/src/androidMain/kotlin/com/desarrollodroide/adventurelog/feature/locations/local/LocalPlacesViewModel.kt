package com.desarrollodroide.adventurelog.feature.locations.local

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaAttachmentRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaStorage
import com.desarrollodroide.adventurelog.core.data.LocalVisitRepository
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.TimeZone
import java.util.UUID

private const val MAX_LOCAL_QUERY_LIMIT = 5_000L
private const val MEDIA_OWNER_LOCATION = "location"
private const val MEDIA_TYPE_IMAGE = "image"
private const val FOOTPRINT_SOURCE_PLACE_VISITED = "place_visited"

data class LocalPoiSearchState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<LocalPoiResult> = emptyList(),
    val errorMessage: String? = null,
    val hasSearched: Boolean = false,
    val isReverseGeocoding: Boolean = false,
)

class LocalPlacesViewModel(
    private val locationRepository: LocalLocationRepository,
    private val categoryRepository: LocalCategoryRepository,
    private val visitRepository: LocalVisitRepository,
    private val mediaAttachmentRepository: LocalMediaAttachmentRepository,
    private val mediaStorage: LocalMediaStorage,
    private val geocodingRepository: LocalGeocodingRepository? = null,
    private val footprintService: LocalFootprintService? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocalPlacesUiState(isLoading = true))
    val uiState: StateFlow<LocalPlacesUiState> = _uiState.asStateFlow()

    private val _poiSearchState = MutableStateFlow(LocalPoiSearchState())
    val poiSearchState: StateFlow<LocalPoiSearchState> = _poiSearchState.asStateFlow()

    init {
        refresh()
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
                if (updated != null && updated.is_visited == 1L) {
                    launchFootprintSync(updated, now)
                }
                reloadState(selectedId = _uiState.value.selectedDetail?.place?.id)
            }
        }
    }

    fun searchPoi(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _poiSearchState.update {
                it.copy(
                    query = query,
                    isSearching = false,
                    results = emptyList(),
                    errorMessage = "请输入地点关键词",
                    hasSearched = false,
                )
            }
            return
        }
        val repo = geocodingRepository
        if (repo == null) {
            _poiSearchState.update {
                it.copy(
                    query = query,
                    isSearching = false,
                    results = emptyList(),
                    errorMessage = "搜点服务暂不可用，可继续手动填写保存",
                    hasSearched = true,
                )
            }
            return
        }
        viewModelScope.launch {
            _poiSearchState.update {
                it.copy(
                    query = query,
                    isSearching = true,
                    errorMessage = null,
                    hasSearched = true,
                )
            }
            val result = repo.searchPoi(trimmed, limit = 10)
            result.fold(
                onSuccess = { pois ->
                    _poiSearchState.update {
                        it.copy(
                            isSearching = false,
                            results = pois,
                            errorMessage = if (pois.isEmpty()) "未找到相关地点，可尝试更具体的关键词或手动填写" else null,
                        )
                    }
                },
                onFailure = {
                    _poiSearchState.update {
                        it.copy(
                            isSearching = false,
                            results = emptyList(),
                            errorMessage = "搜点失败（可能处于离线状态），仍可手动填写保存",
                        )
                    }
                },
            )
        }
    }

    fun clearPoiSearch() {
        _poiSearchState.value = LocalPoiSearchState()
    }

    fun reverseGeocode(
        latitude: Double,
        longitude: Double,
        onResult: (LocalReverseGeocodeResult) -> Unit,
    ) {
        val repo = geocodingRepository
        if (repo == null) {
            _uiState.update { it.copy(statusMessage = "逆地理服务暂不可用，仍可手动填写保存") }
            return
        }
        viewModelScope.launch {
            _poiSearchState.update { it.copy(isReverseGeocoding = true) }
            val result = repo.reverseGeocode(latitude, longitude)
            _poiSearchState.update { it.copy(isReverseGeocoding = false) }
            result.fold(
                onSuccess = { resolved ->
                    withContext(Dispatchers.Main.immediate) {
                        onResult(resolved)
                    }
                    val suffix = if (isValidSixDigitAdcode(resolved.adcode)) "并获取行政区划" else ""
                    _uiState.update { it.copy(statusMessage = "已解析地址$suffix") }
                },
                onFailure = {
                    _uiState.update { it.copy(statusMessage = "解析地址失败（可能离线），仍可手动保存") }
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
        val validation = draft.validate()
        val input = validation.input ?: return
        viewModelScope.launch {
            runLocalIo("保存地点失败") {
                val now = System.currentTimeMillis()
                val existing = input.id?.let { locationRepository.get(it) }
                val row = if (existing == null) {
                    val newId = input.id ?: UUID.randomUUID().toString()
                    Locations(
                        id = newId,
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
                    launchFootprintSync(row, now)
                }
                val selectedId = if (_uiState.value.selectedDetail?.place?.id == row.id) row.id else null
                reloadState(
                    selectedId = selectedId,
                    statusMessage = if (existing == null) "已保存地点「${row.name}」" else "已更新地点「${row.name}」",
                )
                withContext(Dispatchers.Main.immediate) {
                    onSaved(row.toRecord())
                }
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
                    launchFootprintSync(place.copy(is_visited = 1L), dateMillis)
                }
                reloadState(selectedId = locationId, statusMessage = "已添加到访记录")
            }
        }
    }

    fun deleteVisit(locationId: String, visitId: String) {
        viewModelScope.launch {
            runLocalIo("删除到访记录失败") {
                visitRepository.delete(visitId)
                reloadState(selectedId = locationId, statusMessage = "已删除到访记录")
            }
        }
    }

    fun importLocalPhoto(
        locationId: String,
        openStream: () -> InputStream?,
        mimeType: String?,
        extension: String = "jpg",
    ) {
        viewModelScope.launch {
            runLocalIo("保存本地照片失败") {
                val safeExt = extension.filter { it.isLetterOrDigit() }.lowercase().take(12).ifEmpty { "jpg" }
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
                        mime_type = mimeType ?: "image/jpeg",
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

    private fun launchFootprintSync(row: Locations, checkedAt: Long) {
        val service = footprintService ?: return
        val validAdcode = row.adcode?.takeIf(::isValidSixDigitAdcode)
        val lat = row.latitude
        val lng = row.longitude
        if (validAdcode == null && (lat == null || lng == null)) return
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                service.upsertCheckin(
                    record = LocalFootprintCheckinRecord(
                        id = "place-${row.id}",
                        locationId = row.id,
                        adcode = validAdcode,
                        checkedAt = checkedAt,
                        source = FOOTPRINT_SOURCE_PLACE_VISITED,
                    ),
                    lat = lat,
                    lng = lng,
                )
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
