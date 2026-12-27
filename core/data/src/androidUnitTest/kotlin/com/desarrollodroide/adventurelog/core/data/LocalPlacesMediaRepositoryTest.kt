package com.desarrollodroide.adventurelog.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.desarrollodroide.adventurelog.core.data.LocalMediaStorage.Folder
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Categories
import com.desarrollodroide.adventurelog.core.database.Locations
import com.desarrollodroide.adventurelog.core.database.Media_attachments
import com.desarrollodroide.adventurelog.core.database.Trails
import com.desarrollodroide.adventurelog.core.database.Visits
import kotlin.io.path.createTempDirectory
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.After
import org.junit.Test

class LocalPlacesMediaRepositoryTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).apply {
        execute(null, "PRAGMA foreign_keys = ON", 0)
        AdventureLogLocalDatabase.Schema.create(this)
    }
    private val db = AdventureLogLocalDatabase(driver)
    private val dir = createTempDirectory().toFile()
    private val storage = LocalMediaStorage(dir)
    private val categories = LocalCategoryRepository(db)
    private val places = LocalLocationRepository(db, storage)
    private val visits = LocalVisitRepository(db, storage)
    private val trails = LocalTrailRepository(db, storage)
    private val media = LocalMediaAttachmentRepository(db, storage)
    private val lake = Locations("a", "Lake", null, null, null, null, "西湖", null, null, null, null, 0, 0, 1, 1)
    private val visit = Visits("v", lake.id, 1, null, null, null, 1, 1)
    private val trail = Trails("t", lake.id, "Loop", null, null, null, null, 1)

    @After
    fun close() {
        driver.close()
        dir.deleteRecursively()
    }

    private fun photo(type: String, owner: String): Media_attachments {
        val path = storage.write(Folder.IMAGES, "img".byteInputStream(), "jpg")
        return Media_attachments(type, type, owner, "image", path, "image/jpeg", 3, 1, 0, 1)
    }

    private fun gpx() = storage.write(Folder.ATTACHMENTS, "track".byteInputStream(), "gpx")

    @Test
    fun defaultsAreIdempotentAndCategoryDeletionDetachesPlaces() {
        categories.initializeDefaults(1)
        val defaults = categories.list()
        assertTrue(defaults.isNotEmpty() && defaults.all { it.is_builtin == 1L })
        val edited = defaults.first().copy(display_name = "自定义")
        categories.update(edited)
        categories.initializeDefaults(2)
        assertEquals(defaults.size, categories.list().size)
        assertEquals(edited, categories.get(edited.id))
        places.insert(lake.copy(category_id = edited.id))
        categories.delete(edited.id)
        assertEquals(lake, places.get(lake.id))
    }

    @Test
    fun literalSearchFiltersAndStablePaging() {
        categories.insert(Categories("c", "park", "公园", "tree", 0, 1))
        places.insert(lake)
        places.insert(lake.copy(id = "b", name = "Park", category_id = "c", description = "50%_Lake"))
        places.insert(lake.copy(id = "z", updated_at = 2))
        assertEquals(listOf("z", "a", "b"), (0L..2L).map { places.search(limit = 1, offset = it).single().id })
        assertEquals("b", places.search("%_").single().id)
        assertEquals(3, places.search("西湖").size)
        places.update(lake.copy(name = "River"))
        assertEquals("River", places.get("a")?.name)
        places.toggleFavorite("b", 3)
        places.toggleVisited("b", 4)
        assertEquals(1L, places.search("LAKE", "c", true).single().is_favorite)
        assertTrue(places.search(categoryId = "c", visited = false).isEmpty())
        assertEquals("z", places.search("lake", visited = false).single().id)
    }

    @Test
    fun deletingPlaceCascadesToChildrenAndTheirFiles() {
        places.insert(lake)
        visits.insert(visit)
        val path = gpx()
        trails.insert(trail.copy(gpx_rel_path = path))
        val rows = listOf(photo("location", lake.id), photo("visit", visit.id), photo("trail", trail.id))
        rows.forEach(media::insert)
        val other = photo("collection", lake.id)
        media.insert(other)
        places.delete(lake.id)
        assertNull(places.get(lake.id))
        assertNull(visits.get(visit.id))
        assertNull(trails.get(trail.id))
        assertFalse(storage.resolve(path).exists())
        rows.forEach {
            assertNull(media.get(it.id))
            assertFalse(storage.resolve(it.rel_path).exists())
        }
        assertEquals(listOf(other), media.list("collection", lake.id))
        assertEquals("img", storage.resolve(other.rel_path).readText())
    }

    @Test
    fun directChildDeletesAndTrackReplacementCleanFiles() {
        places.insert(lake)
        visits.insert(visit)
        visits.update(visit.copy(notes = "walk"))
        assertEquals("walk", visits.list(lake.id).single().notes)
        val image = photo("visit", visit.id)
        media.insert(image)
        visits.delete(visit.id)
        assertFalse(storage.resolve(image.rel_path).exists())
        val old = gpx()
        val next = gpx()
        trails.insert(trail.copy(gpx_rel_path = old))
        trails.update(trail.copy(gpx_rel_path = next))
        assertFalse(storage.resolve(old).exists())
        assertEquals(next, trails.list(lake.id).single().gpx_rel_path)
        trails.delete(trail.id)
        assertFalse(storage.resolve(next).exists())
    }

    @Test
    fun sharedPathsSurviveUntilLastReferenceIsGone() {
        places.insert(lake)
        val row = photo("location", lake.id)
        media.insert(row)
        media.insert(row.copy(id = "copy"))
        val replacement = photo("location", lake.id)
        media.update(replacement)
        assertTrue(storage.resolve(row.rel_path).exists())
        media.delete("copy")
        assertFalse(storage.resolve(row.rel_path).exists())
        media.delete(row.id)
        assertFalse(storage.resolve(replacement.rel_path).exists())
    }

    @Test
    fun rollbackPreservesFilesAndRecords() {
        places.insert(lake)
        val row = photo("location", lake.id)
        media.insert(row)
        db.transaction {
            places.delete(lake.id)
            rollback()
        }
        assertEquals(row, media.get(row.id))
        assertTrue(storage.resolve(row.rel_path).exists())
    }

    @Test
    fun storageRejectsPathsOutsideManagedFolders() {
        for (path in listOf("../x", "media/images/../x", "media/images/..\\x", "/x", "settings.xml")) {
            assertFailsWith<IllegalArgumentException> { storage.delete(path) }
        }
    }
}
