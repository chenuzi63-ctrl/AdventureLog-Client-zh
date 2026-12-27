package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Itinerary_items
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class LocalItineraryItemRecord(
    val id: String,
    val collectionId: String,
    val dayDate: Long? = null,
    val sortOrder: Long = 0L,
    val itemType: String,
    val objectId: String? = null,
    val title: String? = null,
    val notes: String? = null,
    val startTime: Long? = null,
    val endTime: Long? = null,
)

private fun Itinerary_items.toRecord(): LocalItineraryItemRecord = LocalItineraryItemRecord(
    id = id,
    collectionId = collection_id,
    dayDate = day_date,
    sortOrder = sort_order,
    itemType = item_type,
    objectId = object_id,
    title = title,
    notes = notes,
    startTime = start_time,
    endTime = end_time,
)

private fun LocalItineraryItemRecord.toEntity(): Itinerary_items = Itinerary_items(
    id = id,
    collection_id = collectionId,
    day_date = dayDate,
    sort_order = sortOrder,
    item_type = itemType,
    object_id = objectId,
    title = title,
    notes = notes,
    start_time = startTime,
    end_time = endTime,
)

class LocalItineraryRepository(
    private val database: AdventureLogLocalDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries get() = database.tripsQueries

    fun observeItems(collectionId: String): Flow<List<LocalItineraryItemRecord>> =
        queries.listItineraryItems(collectionId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Itinerary_items::toRecord) }

    suspend fun listItems(collectionId: String): List<LocalItineraryItemRecord> =
        withContext(ioDispatcher) {
            queries.listItineraryItems(collectionId).executeAsList().map(Itinerary_items::toRecord)
        }

    suspend fun getItem(id: String): LocalItineraryItemRecord? = withContext(ioDispatcher) {
        queries.selectItineraryItem(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createItem(item: LocalItineraryItemRecord): LocalItineraryItemRecord =
        withContext(ioDispatcher) {
            queries.insertItineraryItem(item.toEntity())
            item
        }

    suspend fun updateItem(item: LocalItineraryItemRecord): Boolean = withContext(ioDispatcher) {
        database.transactionWithResult {
            if (queries.selectItineraryItem(item.id).executeAsOneOrNull() == null) {
                false
            } else {
                queries.updateItineraryItem(
                    collection_id = item.collectionId,
                    day_date = item.dayDate,
                    sort_order = item.sortOrder,
                    item_type = item.itemType,
                    object_id = item.objectId,
                    title = item.title,
                    notes = item.notes,
                    start_time = item.startTime,
                    end_time = item.endTime,
                    id = item.id,
                )
                true
            }
        }
    }

    suspend fun reorderDay(
        collectionId: String,
        dayDate: Long?,
        orderedItemIds: List<String>,
    ) = withContext(ioDispatcher) {
        database.transaction {
            orderedItemIds.forEachIndexed { index, itemId ->
                val current = queries.selectItineraryItem(itemId).executeAsOneOrNull() ?: return@forEachIndexed
                if (current.collection_id != collectionId) return@forEachIndexed
                queries.updateItineraryItem(
                    collection_id = current.collection_id,
                    day_date = dayDate,
                    sort_order = index.toLong(),
                    item_type = current.item_type,
                    object_id = current.object_id,
                    title = current.title,
                    notes = current.notes,
                    start_time = current.start_time,
                    end_time = current.end_time,
                    id = current.id,
                )
            }
        }
    }

    suspend fun deleteItem(id: String) = withContext(ioDispatcher) {
        queries.deleteItineraryItem(id)
    }
}
