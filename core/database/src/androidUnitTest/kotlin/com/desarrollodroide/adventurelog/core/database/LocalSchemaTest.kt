package com.desarrollodroide.adventurelog.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.sql.SQLException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

internal fun newTestDriver() = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).apply {
    execute(null, "PRAGMA foreign_keys = ON;", 0)
    AdventureLogLocalDatabase.Schema.create(this)
}

class LocalSchemaTest {
    private val driver = newTestDriver()
    private val db = AdventureLogLocalDatabase(driver)
    private val place = Locations(
        "place", "Lake", null, null, 30.0, 120.0, null, "CN", null, null, null, 1, 0, 1, 1,
    )
    private val trip = Collections("trip", "Weekend", null, null, null, null, 0, 1, 1)
    private val photo = Media_attachments(
        "photo", "location", place.id, "image", "photos/lake.jpg", "image/jpeg", 100, 1, 0, 1,
    )

    @After
    fun close() = driver.close()

    @Test
    fun createsAllTablesWithForeignKeysEnabled() {
        val tables = driver.executeQuery(
            null,
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'",
            { cursor ->
                QueryResult.Value(buildSet {
                    while (cursor.next().value) add(cursor.getString(0))
                })
            },
            0,
        ).value
        assertEquals(
            setOf(
                "local_meta", "categories", "locations", "visits", "trails", "media_attachments",
                "collections", "collection_locations", "itinerary_items", "lodging", "transportation",
                "checklists", "checklist_items", "notes", "budgets", "expenses", "china_trip_ext",
                "footprint_checkins",
            ),
            tables,
        )
        assertThrows(SQLException::class.java) {
            db.placesQueries.insertVisit(Visits("visit", "missing", 1, null, null, null, 1, 1))
        }
    }

    @Test
    fun deletingLocationRemovesVisitsAndOnlyItsOwnMedia() {
        db.placesQueries.insertLocation(place)
        db.tripsQueries.insertCollection(trip.copy(id = place.id))
        val visit = Visits("visit", place.id, 1, null, "Asia/Shanghai", null, 1, 1)
        db.placesQueries.insertVisit(visit)
        db.mediaQueries.insertMedia(photo)
        val cover = photo.copy(id = "cover", owner_type = "collection")
        db.mediaQueries.insertMedia(cover)
        assertEquals(listOf(visit), db.placesQueries.listVisits(place.id).executeAsList())
        assertEquals(listOf(photo), db.mediaQueries.listMedia("location", place.id).executeAsList())

        db.placesQueries.deleteLocation(place.id)
        assertNull(db.placesQueries.selectVisit(visit.id).executeAsOneOrNull())
        assertNull(db.mediaQueries.selectMedia(photo.id).executeAsOneOrNull())
        assertEquals(cover, db.mediaQueries.selectMedia(cover.id).executeAsOne())
    }

    @Test
    fun rejectsAbsolutePathsAndParentTraversal() {
        db.placesQueries.insertLocation(place)
        for (path in listOf("", "/lake.jpg", "C:/lake.jpg", "content://lake", "../lake", "a/../lake", "a\\lake")) {
            assertThrows(SQLException::class.java) {
                db.mediaQueries.insertMedia(photo.copy(rel_path = path))
            }
        }
    }

    @Test
    fun deletingCollectionCascadesThroughFinanceAndPlanningButPreservesLocation() {
        db.placesQueries.insertLocation(place)
        db.tripsQueries.insertCollection(trip)
        db.tripsQueries.insertCollectionLocation(Collection_locations(trip.id, place.id, 0, 1))
        val budget = Budgets("budget", trip.id, 10000, "CNY", null, 1)
        val expense = Expenses("expense", budget.id, trip.id, "food", "Lunch", 2500, "CNY", 1, null)
        db.financeQueries.insertBudget(budget)
        db.financeQueries.insertExpense(expense)
        val checklist = Checklists("list", trip.id, "Packing", null, 1)
        val item = Checklist_items("item", checklist.id, "Hat", 0, 0)
        db.planningQueries.insertChecklist(checklist)
        db.planningQueries.insertChecklistItem(item)
        assertEquals(place, db.tripsQueries.locationsForCollection(trip.id).executeAsOne())
        assertEquals(expense, db.financeQueries.selectExpense(expense.id).executeAsOne())
        assertEquals(item, db.planningQueries.selectChecklistItem(item.id).executeAsOne())

        db.tripsQueries.deleteCollection(trip.id)
        assertTrue(db.tripsQueries.listCollectionLocations(trip.id).executeAsList().isEmpty())
        assertNull(db.financeQueries.selectBudget(budget.id).executeAsOneOrNull())
        assertNull(db.financeQueries.selectExpense(expense.id).executeAsOneOrNull())
        assertNull(db.planningQueries.selectChecklist(checklist.id).executeAsOneOrNull())
        assertNull(db.planningQueries.selectChecklistItem(item.id).executeAsOneOrNull())
        assertEquals(place, db.placesQueries.selectLocation(place.id).executeAsOne())
    }

    @Test
    fun expensesMustMatchTheirBudgetTripAndCascadeOnBudgetDeletion() {
        db.tripsQueries.insertCollection(trip)
        db.tripsQueries.insertCollection(trip.copy(id = "other"))
        val budget = Budgets("budget", trip.id, 10000, "CNY", null, 1)
        val expense = Expenses("expense", budget.id, trip.id, "food", "Lunch", 2500, "CNY", 1, null)
        db.financeQueries.insertBudget(budget)
        assertThrows(SQLException::class.java) {
            db.financeQueries.insertExpense(expense.copy(collection_id = "other"))
        }
        db.financeQueries.insertExpense(expense)
        db.financeQueries.deleteBudget(budget.id)
        assertNull(db.financeQueries.selectExpense(expense.id).executeAsOneOrNull())
        assertEquals(trip, db.tripsQueries.selectCollection(trip.id).executeAsOne())
    }
}
