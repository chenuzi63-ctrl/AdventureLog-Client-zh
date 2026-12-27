package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Collection_locations
import com.desarrollodroide.adventurelog.core.database.Collections
import com.desarrollodroide.adventurelog.core.database.Locations
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class LocalCollectionRecord(
    val id: String,
    val name: String,
    val description: String? = null,
    val startDate: Long? = null,
    val endDate: Long? = null,
    val coverRelPath: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

data class LocalCollectionLocationLink(
    val collectionId: String,
    val locationId: String,
    val sortOrder: Long = 0L,
    val addedAt: Long,
)

data class LocalCollectionPlaceSummary(
    val id: String,
    val name: String,
    val description: String?,
    val categoryId: String?,
    val latitude: Double?,
    val longitude: Double?,
    val address: String?,
    val countryCode: String?,
    val regionCode: String?,
    val adcode: String?,
    val rating: Double?,
    val isVisited: Boolean,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

internal fun Collections.toRecord(): LocalCollectionRecord = LocalCollectionRecord(
    id = id,
    name = name,
    description = description,
    startDate = start_date,
    endDate = end_date,
    coverRelPath = cover_rel_path,
    isArchived = is_archived != 0L,
    createdAt = created_at,
    updatedAt = updated_at,
)

private fun LocalCollectionRecord.toEntity(): Collections = Collections(
    id = id,
    name = name,
    description = description,
    start_date = startDate,
    end_date = endDate,
    cover_rel_path = coverRelPath,
    is_archived = if (isArchived) 1L else 0L,
    created_at = createdAt,
    updated_at = updatedAt,
)

private fun Collection_locations.toLink(): LocalCollectionLocationLink = LocalCollectionLocationLink(
    collectionId = collection_id,
    locationId = location_id,
    sortOrder = sort_order,
    addedAt = added_at,
)

private fun Locations.toPlaceSummary(): LocalCollectionPlaceSummary = LocalCollectionPlaceSummary(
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
    isVisited = is_visited != 0L,
    isFavorite = is_favorite != 0L,
    createdAt = created_at,
    updatedAt = updated_at,
)

class LocalCollectionRepository(
    private val database: AdventureLogLocalDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries get() = database.tripsQueries

    fun observeCollections(): Flow<List<LocalCollectionRecord>> =
        queries.listCollections()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Collections::toRecord) }

    fun observeLocationsForCollection(collectionId: String): Flow<List<LocalCollectionPlaceSummary>> =
        queries.locationsForCollection(collectionId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Locations::toPlaceSummary) }

    suspend fun listCollections(): List<LocalCollectionRecord> = withContext(ioDispatcher) {
        queries.listCollections().executeAsList().map(Collections::toRecord)
    }

    suspend fun getCollection(id: String): LocalCollectionRecord? = withContext(ioDispatcher) {
        queries.selectCollection(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createCollection(record: LocalCollectionRecord): LocalCollectionRecord =
        withContext(ioDispatcher) {
            queries.insertCollection(record.toEntity())
            record
        }

    suspend fun updateCollection(record: LocalCollectionRecord): Boolean =
        withContext(ioDispatcher) {
            database.transactionWithResult {
                if (queries.selectCollection(record.id).executeAsOneOrNull() == null) {
                    false
                } else {
                    queries.updateCollection(
                        name = record.name,
                        description = record.description,
                        start_date = record.startDate,
                        end_date = record.endDate,
                        cover_rel_path = record.coverRelPath,
                        is_archived = if (record.isArchived) 1L else 0L,
                        updated_at = record.updatedAt,
                        id = record.id,
                    )
                    true
                }
            }
        }

    suspend fun setArchived(
        id: String,
        isArchived: Boolean,
        updatedAt: Long,
    ): LocalCollectionRecord? = withContext(ioDispatcher) {
        database.transactionWithResult {
            val current = queries.selectCollection(id).executeAsOneOrNull() ?: return@transactionWithResult null
            val archivedFlag = if (isArchived) 1L else 0L
            queries.updateCollection(
                name = current.name,
                description = current.description,
                start_date = current.start_date,
                end_date = current.end_date,
                cover_rel_path = current.cover_rel_path,
                is_archived = archivedFlag,
                updated_at = updatedAt,
                id = id,
            )
            current.copy(is_archived = archivedFlag, updated_at = updatedAt).toRecord()
        }
    }

    suspend fun deleteCollection(id: String) = withContext(ioDispatcher) {
        queries.deleteCollection(id)
    }

    suspend fun addLocation(
        collectionId: String,
        locationId: String,
        sortOrder: Long = 0L,
        addedAt: Long,
    ): LocalCollectionLocationLink = withContext(ioDispatcher) {
        val link = Collection_locations(
            collection_id = collectionId,
            location_id = locationId,
            sort_order = sortOrder,
            added_at = addedAt,
        )
        queries.insertCollectionLocation(link)
        link.toLink()
    }

    suspend fun getLocationLink(
        collectionId: String,
        locationId: String,
    ): LocalCollectionLocationLink? = withContext(ioDispatcher) {
        queries.selectCollectionLocation(collectionId, locationId).executeAsOneOrNull()?.toLink()
    }

    suspend fun listLocationLinks(collectionId: String): List<LocalCollectionLocationLink> =
        withContext(ioDispatcher) {
            queries.listCollectionLocations(collectionId).executeAsList().map(Collection_locations::toLink)
        }

    suspend fun listLocations(collectionId: String): List<LocalCollectionPlaceSummary> =
        withContext(ioDispatcher) {
            queries.locationsForCollection(collectionId).executeAsList().map(Locations::toPlaceSummary)
        }

    suspend fun updateLocationOrder(
        collectionId: String,
        locationId: String,
        sortOrder: Long,
    ) = withContext(ioDispatcher) {
        queries.updateCollectionLocation(
            sort_order = sortOrder,
            collection_id = collectionId,
            location_id = locationId,
        )
    }

    suspend fun reorderLocations(
        collectionId: String,
        orderedLocationIds: List<String>,
    ) = withContext(ioDispatcher) {
        database.transaction {
            orderedLocationIds.forEachIndexed { index, locationId ->
                queries.updateCollectionLocation(
                    sort_order = index.toLong(),
                    collection_id = collectionId,
                    location_id = locationId,
                )
            }
        }
    }

    suspend fun removeLocation(
        collectionId: String,
        locationId: String,
    ) = withContext(ioDispatcher) {
        queries.deleteCollectionLocation(collectionId, locationId)
    }
}
