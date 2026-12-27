package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Checklist_items
import com.desarrollodroide.adventurelog.core.database.Checklists
import com.desarrollodroide.adventurelog.core.database.Notes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class LocalChecklistRecord(
    val id: String,
    val collectionId: String? = null,
    val name: String,
    val date: Long? = null,
    val createdAt: Long,
)

data class LocalChecklistItemRecord(
    val id: String,
    val checklistId: String,
    val name: String,
    val isChecked: Boolean = false,
    val sortOrder: Long = 0L,
)

data class LocalNoteRecord(
    val id: String,
    val collectionId: String? = null,
    val name: String,
    val content: String? = null,
    val date: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

private fun Checklists.toRecord(): LocalChecklistRecord = LocalChecklistRecord(
    id = id,
    collectionId = collection_id,
    name = name,
    date = date,
    createdAt = created_at,
)

private fun LocalChecklistRecord.toEntity(): Checklists = Checklists(
    id = id,
    collection_id = collectionId,
    name = name,
    date = date,
    created_at = createdAt,
)

private fun Checklist_items.toRecord(): LocalChecklistItemRecord = LocalChecklistItemRecord(
    id = id,
    checklistId = checklist_id,
    name = name,
    isChecked = is_checked != 0L,
    sortOrder = sort_order,
)

private fun LocalChecklistItemRecord.toEntity(): Checklist_items = Checklist_items(
    id = id,
    checklist_id = checklistId,
    name = name,
    is_checked = if (isChecked) 1L else 0L,
    sort_order = sortOrder,
)

private fun Notes.toRecord(): LocalNoteRecord = LocalNoteRecord(
    id = id,
    collectionId = collection_id,
    name = name,
    content = content,
    date = date,
    createdAt = created_at,
    updatedAt = updated_at,
)

private fun LocalNoteRecord.toEntity(): Notes = Notes(
    id = id,
    collection_id = collectionId,
    name = name,
    content = content,
    date = date,
    created_at = createdAt,
    updated_at = updatedAt,
)

class LocalPlanningRepository(
    private val database: AdventureLogLocalDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries get() = database.planningQueries

    fun observeChecklists(collectionId: String): Flow<List<LocalChecklistRecord>> =
        queries.listChecklists(collectionId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Checklists::toRecord) }

    suspend fun listChecklists(collectionId: String): List<LocalChecklistRecord> =
        withContext(ioDispatcher) {
            queries.listChecklists(collectionId).executeAsList().map(Checklists::toRecord)
        }

    suspend fun getChecklist(id: String): LocalChecklistRecord? = withContext(ioDispatcher) {
        queries.selectChecklist(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createChecklist(record: LocalChecklistRecord): LocalChecklistRecord =
        withContext(ioDispatcher) {
            queries.insertChecklist(record.toEntity())
            record
        }

    suspend fun updateChecklist(record: LocalChecklistRecord): Boolean = withContext(ioDispatcher) {
        database.transactionWithResult {
            if (queries.selectChecklist(record.id).executeAsOneOrNull() == null) {
                false
            } else {
                queries.updateChecklist(
                    collection_id = record.collectionId,
                    name = record.name,
                    date = record.date,
                    id = record.id,
                )
                true
            }
        }
    }

    suspend fun deleteChecklist(id: String) = withContext(ioDispatcher) {
        queries.deleteChecklist(id)
    }

    fun observeChecklistItems(checklistId: String): Flow<List<LocalChecklistItemRecord>> =
        queries.listChecklistItems(checklistId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Checklist_items::toRecord) }

    suspend fun listChecklistItems(checklistId: String): List<LocalChecklistItemRecord> =
        withContext(ioDispatcher) {
            queries.listChecklistItems(checklistId).executeAsList().map(Checklist_items::toRecord)
        }

    suspend fun getChecklistItem(id: String): LocalChecklistItemRecord? = withContext(ioDispatcher) {
        queries.selectChecklistItem(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createChecklistItem(record: LocalChecklistItemRecord): LocalChecklistItemRecord =
        withContext(ioDispatcher) {
            queries.insertChecklistItem(record.toEntity())
            record
        }

    suspend fun updateChecklistItem(record: LocalChecklistItemRecord): Boolean =
        withContext(ioDispatcher) {
            database.transactionWithResult {
                if (queries.selectChecklistItem(record.id).executeAsOneOrNull() == null) {
                    false
                } else {
                    queries.updateChecklistItem(
                        checklist_id = record.checklistId,
                        name = record.name,
                        is_checked = if (record.isChecked) 1L else 0L,
                        sort_order = record.sortOrder,
                        id = record.id,
                    )
                    true
                }
            }
        }

    suspend fun setChecklistItemChecked(
        id: String,
        isChecked: Boolean,
    ): LocalChecklistItemRecord? = withContext(ioDispatcher) {
        database.transactionWithResult {
            val current = queries.selectChecklistItem(id).executeAsOneOrNull() ?: return@transactionWithResult null
            val flag = if (isChecked) 1L else 0L
            queries.updateChecklistItem(
                checklist_id = current.checklist_id,
                name = current.name,
                is_checked = flag,
                sort_order = current.sort_order,
                id = current.id,
            )
            current.copy(is_checked = flag).toRecord()
        }
    }

    suspend fun deleteChecklistItem(id: String) = withContext(ioDispatcher) {
        queries.deleteChecklistItem(id)
    }

    fun observeNotes(collectionId: String): Flow<List<LocalNoteRecord>> =
        queries.listNotes(collectionId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Notes::toRecord) }

    suspend fun listNotes(collectionId: String): List<LocalNoteRecord> =
        withContext(ioDispatcher) {
            queries.listNotes(collectionId).executeAsList().map(Notes::toRecord)
        }

    suspend fun getNote(id: String): LocalNoteRecord? = withContext(ioDispatcher) {
        queries.selectNote(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createNote(record: LocalNoteRecord): LocalNoteRecord = withContext(ioDispatcher) {
        queries.insertNote(record.toEntity())
        record
    }

    suspend fun updateNote(record: LocalNoteRecord): Boolean = withContext(ioDispatcher) {
        database.transactionWithResult {
            if (queries.selectNote(record.id).executeAsOneOrNull() == null) {
                false
            } else {
                queries.updateNote(
                    collection_id = record.collectionId,
                    name = record.name,
                    content = record.content,
                    date = record.date,
                    updated_at = record.updatedAt,
                    id = record.id,
                )
                true
            }
        }
    }

    suspend fun deleteNote(id: String) = withContext(ioDispatcher) {
        queries.deleteNote(id)
    }
}
