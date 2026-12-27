package com.desarrollodroide.adventurelog.feature.locations.local

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaAttachmentRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaStorage
import com.desarrollodroide.adventurelog.core.data.LocalVisitRepository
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

class LocalPlacesViewModel(
    private val locationRepository: LocalLocationRepository,
    private val categoryRepository: LocalCategoryRepository,
    private val visitRepository: LocalVisitRepository,
    private val mediaAttachmentRepository: LocalMediaAttachmentRepository,
    private val mediaStorage: LocalMediaStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocalPlacesUiState(isLoading = true))
    val uiState: StateFlow<LocalPlacesUiState> = _uiState.asStateFlow()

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
                locationRepository.toggleVisited(locationId)
                reloadState(selectedId = _uiState.value.selectedDetail?.place?.id)
            }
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
                        adcode = null,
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
                        rating = input.rating,
                        is_visited = if (input.isVisited) 1L else 0L,
                        is_favorite = if (input.isFavorite) 1L else 0L,
                        updated_at = now,
                    ).also(locationRepository::update)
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
                if (place != null && place.is_visited == 0L) {
                    locationRepository.toggleVisited(locationId, now)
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
