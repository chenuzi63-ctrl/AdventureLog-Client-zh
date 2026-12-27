package com.desarrollodroide.adventurelog.core.data

import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Categories
import com.desarrollodroide.adventurelog.core.database.Locations
import com.desarrollodroide.adventurelog.core.database.Media_attachments
import com.desarrollodroide.adventurelog.core.database.Trails
import com.desarrollodroide.adventurelog.core.database.Visits

// Snapshot paths before SQL triggers run. A rollback (including an outer rollback)
// must leave all files intact. GPX files and attachments can share a path.
private fun AdventureLogLocalDatabase.withCleanup(
    storage: LocalMediaStorage,
    change: MutableSet<String>.() -> Unit,
) = transaction {
    val paths = buildSet(change)
    afterCommit {
        storage.deleteOrphans(paths) { mediaQueries.isPathReferenced(it).executeAsOne() }
    }
}

class LocalCategoryRepository(private val db: AdventureLogLocalDatabase) {
    private val q = db.placesQueries

    fun initializeDefaults(now: Long = System.currentTimeMillis()) = db.transaction {
        for ((name, label, icon) in listOf(
            Triple("sight", "景点", "landmark"),
            Triple("food", "美食", "restaurant"),
            Triple("stay", "住宿", "hotel"),
            Triple("other", "其他", "pin"),
        )) {
            q.insertDefaultCategory(Categories("builtin-$name", name, label, icon, 1, now))
        }
    }

    fun insert(row: Categories) { q.insertCategory(row) }
    fun get(id: String) = q.selectCategory(id).executeAsOneOrNull()
    fun list() = q.listCategories().executeAsList()
    fun update(row: Categories) {
        q.updateCategory(row.name, row.display_name, row.icon, row.is_builtin, row.id)
    }
    fun delete(id: String) { q.deleteCategory(id) }
}

class LocalLocationRepository(
    private val db: AdventureLogLocalDatabase,
    private val storage: LocalMediaStorage,
) {
    private val q = db.placesQueries

    fun insert(row: Locations) { q.insertLocation(row) }
    fun get(id: String) = q.selectLocation(id).executeAsOneOrNull()
    fun update(row: Locations) = with(row) {
        q.updateLocation(
            name, description, category_id, latitude, longitude, address, country_code,
            region_code, adcode, rating, is_visited, is_favorite, updated_at, id,
        )
        Unit
    }

    fun toggleFavorite(id: String, now: Long = System.currentTimeMillis()) { q.toggleFavorite(now, id) }
    fun toggleVisited(id: String, now: Long = System.currentTimeMillis()) { q.toggleVisited(now, id) }

    fun search(
        keyword: String = "",
        categoryId: String? = null,
        visited: Boolean? = null,
        limit: Long = 50,
        offset: Long = 0,
    ): List<Locations> {
        require(limit > 0 && offset >= 0)
        val flag = visited?.let { if (it) 1L else 0L }
        return q.searchLocations(categoryId, flag, keyword.trim(), limit, offset).executeAsList()
    }

    fun delete(id: String) = db.withCleanup(storage) {
        addAll(db.mediaQueries.locationMediaPaths(id).executeAsList())
        q.listTrails(id).executeAsList().mapNotNullTo(this) { it.gpx_rel_path }
        q.deleteLocation(id)
    }
}

class LocalVisitRepository(
    private val db: AdventureLogLocalDatabase,
    private val storage: LocalMediaStorage,
) {
    private val q = db.placesQueries

    fun insert(row: Visits) { q.insertVisit(row) }
    fun get(id: String) = q.selectVisit(id).executeAsOneOrNull()
    fun list(locationId: String) = q.listVisits(locationId).executeAsList()
    fun update(row: Visits) {
        q.updateVisit(row.location_id, row.start_date, row.end_date, row.timezone, row.notes, row.updated_at, row.id)
    }
    fun delete(id: String) = db.withCleanup(storage) {
        db.mediaQueries.listMedia("visit", id).executeAsList().mapTo(this) { it.rel_path }
        q.deleteVisit(id)
    }
}

class LocalTrailRepository(
    private val db: AdventureLogLocalDatabase,
    private val storage: LocalMediaStorage,
) {
    private val q = db.placesQueries

    fun insert(row: Trails) {
        row.gpx_rel_path?.let(storage::resolve)
        q.insertTrail(row)
    }
    fun get(id: String) = q.selectTrail(id).executeAsOneOrNull()
    fun list(locationId: String) = q.listTrails(locationId).executeAsList()
    fun update(row: Trails) = db.withCleanup(storage) {
        row.gpx_rel_path?.let(storage::resolve)
        this@LocalTrailRepository.get(row.id)?.gpx_rel_path?.let { add(it) }
        q.updateTrail(
            row.location_id, row.name, row.description, row.distance_meters,
            row.elevation_gain, row.gpx_rel_path, row.id,
        )
    }
    fun delete(id: String) = db.withCleanup(storage) {
        this@LocalTrailRepository.get(id)?.gpx_rel_path?.let { add(it) }
        db.mediaQueries.listMedia("trail", id).executeAsList().mapTo(this) { it.rel_path }
        q.deleteTrail(id)
    }
}

class LocalMediaAttachmentRepository(
    private val db: AdventureLogLocalDatabase,
    private val storage: LocalMediaStorage,
) {
    private val q = db.mediaQueries

    fun insert(row: Media_attachments) {
        storage.resolve(row.rel_path)
        q.insertMedia(row)
    }
    fun get(id: String) = q.selectMedia(id).executeAsOneOrNull()
    fun list(ownerType: String, ownerId: String) = q.listMedia(ownerType, ownerId).executeAsList()
    fun update(row: Media_attachments) = db.withCleanup(storage) {
        storage.resolve(row.rel_path)
        this@LocalMediaAttachmentRepository.get(row.id)?.rel_path?.let { add(it) }
        q.updateMedia(
            row.owner_type, row.owner_id, row.media_type, row.rel_path, row.mime_type,
            row.size_bytes, row.is_primary, row.sort_order, row.id,
        )
    }
    fun delete(id: String) = db.withCleanup(storage) {
        this@LocalMediaAttachmentRepository.get(id)?.rel_path?.let { add(it) }
        q.deleteMedia(id)
    }
}
