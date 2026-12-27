package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Locations
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.sql.SQLException

class LocalTripsHomeRepositoryTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).apply {
        execute(null, "PRAGMA foreign_keys = ON;", 0)
        AdventureLogLocalDatabase.Schema.create(this)
    }
    private val db = AdventureLogLocalDatabase(driver)
    private val dispatcher = StandardTestDispatcher()

    private val collections = LocalCollectionRepository(db, dispatcher)
    private val itinerary = LocalItineraryRepository(db, dispatcher)
    private val travel = LocalTravelRepository(db, dispatcher)
    private val planning = LocalPlanningRepository(db, dispatcher)
    private val finance = LocalFinanceRepository(db, dispatcher)
    private val chinaExt = LocalChinaExtRepository(db, dispatcher)
    private val dashboard = LocalHomeDashboardRepository(db, dispatcher)

    @After
    fun tearDown() = driver.close()

    private fun seedLocation(id: String, name: String, isVisited: Boolean, updatedAt: Long = 10L) {
        db.placesQueries.insertLocation(
            Locations(
                id = id,
                name = name,
                description = null,
                category_id = null,
                latitude = 30.25,
                longitude = 120.16,
                address = null,
                country_code = "CN",
                region_code = "330000",
                adcode = "330100",
                rating = 4.5,
                is_visited = if (isVisited) 1L else 0L,
                is_favorite = 0L,
                created_at = 1L,
                updated_at = updatedAt,
            ),
        )
    }

    @Test
    fun collectionCrudArchiveAndOrderedLocationLinks() = runTest(dispatcher) {
        seedLocation("loc-1", "西湖", isVisited = true, updatedAt = 10L)
        seedLocation("loc-2", "灵隐寺", isVisited = false, updatedAt = 20L)

        val created = collections.createCollection(
            LocalCollectionRecord(
                id = "trip-1",
                name = "杭州周末",
                description = "两天一晚",
                startDate = 1_700_000_000L,
                endDate = 1_700_086_400L,
                coverRelPath = "covers/hz.jpg",
                isArchived = false,
                createdAt = 100L,
                updatedAt = 100L,
            ),
        )
        assertEquals(created, collections.getCollection("trip-1"))

        assertTrue(collections.updateCollection(created.copy(name = "杭州两日游", updatedAt = 120L)))
        assertEquals("杭州两日游", collections.getCollection("trip-1")?.name)
        assertFalse(collections.updateCollection(created.copy(id = "missing")))

        val archived = collections.setArchived("trip-1", isArchived = true, updatedAt = 150L)
        assertNotNull(archived)
        assertTrue(archived!!.isArchived)
        assertEquals(150L, collections.getCollection("trip-1")?.updatedAt)

        collections.addLocation("trip-1", "loc-1", sortOrder = 0L, addedAt = 160L)
        collections.addLocation("trip-1", "loc-2", sortOrder = 1L, addedAt = 161L)
        assertEquals(listOf("loc-1", "loc-2"), collections.listLocations("trip-1").map { it.id })

        collections.reorderLocations("trip-1", listOf("loc-2", "loc-1"))
        assertEquals(listOf("loc-2", "loc-1"), collections.listLocations("trip-1").map { it.id })
        assertEquals(0L, collections.getLocationLink("trip-1", "loc-2")?.sortOrder)

        collections.removeLocation("trip-1", "loc-2")
        assertEquals(listOf("loc-1"), collections.listLocationLinks("trip-1").map { it.locationId })
        assertNotNull(db.placesQueries.selectLocation("loc-2").executeAsOneOrNull())
    }

    @Test
    fun itineraryTravelPlanningAndChinaExtCrudWorkEndToEnd() = runTest(dispatcher) {
        seedLocation("loc-hz", "西湖", isVisited = true)
        collections.createCollection(
            LocalCollectionRecord(id = "trip-1", name = "杭州", createdAt = 1L, updatedAt = 1L),
        )

        // Itinerary
        itinerary.createItem(
            LocalItineraryItemRecord(
                id = "it-1", collectionId = "trip-1", dayDate = 2L, sortOrder = 0L,
                itemType = "location", objectId = "loc-hz", title = "断桥",
            ),
        )
        itinerary.createItem(
            LocalItineraryItemRecord(
                id = "it-2", collectionId = "trip-1", dayDate = 1L, sortOrder = 1L,
                itemType = "note", title = "出发",
            ),
        )
        itinerary.createItem(
            LocalItineraryItemRecord(
                id = "it-3", collectionId = "trip-1", dayDate = 1L, sortOrder = 0L,
                itemType = "transport", title = "高铁",
            ),
        )
        assertEquals(listOf("it-3", "it-2", "it-1"), itinerary.listItems("trip-1").map { it.id })
        itinerary.reorderDay("trip-1", dayDate = 1L, orderedItemIds = listOf("it-2", "it-3"))
        assertEquals(listOf("it-2", "it-3", "it-1"), itinerary.listItems("trip-1").map { it.id })
        assertTrue(itinerary.updateItem(itinerary.getItem("it-1")!!.copy(title = "断桥残雪")))
        assertEquals("断桥残雪", itinerary.getItem("it-1")?.title)
        itinerary.deleteItem("it-3")
        assertNull(itinerary.getItem("it-3"))

        // Travel: Lodging & Transportation
        val hotel = travel.createLodging(
            LocalLodgingRecord(
                id = "lodg-1", collectionId = "trip-1", name = "湖畔酒店", type = "hotel",
                checkIn = 10L, checkOut = 20L, priceMinor = 58_000L, currency = "CNY", createdAt = 1L,
            ),
        )
        assertEquals(58_000L, travel.getLodging("lodg-1")?.priceMinor)
        assertTrue(travel.updateLodging(hotel.copy(priceMinor = 62_000L, reservationNumber = "RES-9")))
        assertEquals("RES-9", travel.listLodging("trip-1").single().reservationNumber)
        travel.deleteLodging("lodg-1")
        assertTrue(travel.listLodging("trip-1").isEmpty())

        val train = travel.createTransport(
            LocalTransportRecord(
                id = "tr-1", collectionId = "trip-1", type = "train", name = "G7501",
                fromLocation = "上海虹桥", toLocation = "杭州东", departureTime = 5L,
                flightOrTrainNo = "G7501", priceMinor = 7_300L, currency = "CNY", createdAt = 1L,
            ),
        )
        assertEquals("G7501", travel.getTransport("tr-1")?.flightOrTrainNo)
        assertTrue(travel.updateTransport(train.copy(priceMinor = 7_800L)))
        assertEquals(7_800L, travel.listTransports("trip-1").single().priceMinor)
        travel.deleteTransport("tr-1")
        assertTrue(travel.listTransports("trip-1").isEmpty())

        // Planning: Checklists, Checklist Items, Notes
        val checklist = planning.createChecklist(
            LocalChecklistRecord(id = "cl-1", collectionId = "trip-1", name = "行前清单", date = 1L, createdAt = 1L),
        )
        assertTrue(planning.updateChecklist(checklist.copy(name = "必带清单")))
        assertEquals("必带清单", planning.listChecklists("trip-1").single().name)

        planning.createChecklistItem(
            LocalChecklistItemRecord(id = "ci-1", checklistId = "cl-1", name = "身份证", sortOrder = 0L),
        )
        val checked = planning.setChecklistItemChecked("ci-1", isChecked = true)
        assertTrue(checked!!.isChecked)
        assertEquals(true, planning.listChecklistItems("cl-1").single().isChecked)
        planning.deleteChecklistItem("ci-1")
        assertTrue(planning.listChecklistItems("cl-1").isEmpty())

        val note = planning.createNote(
            LocalNoteRecord(
                id = "note-1", collectionId = "trip-1", name = "美食", content = "西湖醋鱼",
                date = 1L, createdAt = 1L, updatedAt = 1L,
            ),
        )
        assertTrue(planning.updateNote(note.copy(content = "西湖醋鱼、龙井虾仁", updatedAt = 2L)))
        assertEquals("西湖醋鱼、龙井虾仁", planning.listNotes("trip-1").single().content)
        planning.deleteNote("note-1")
        assertTrue(planning.listNotes("trip-1").isEmpty())

        // China trip extension & footprint check-ins
        val ext = chinaExt.upsertTripExt(
            LocalChinaTripExtRecord(
                collectionId = "trip-1",
                highSpeedRailJson = """["G7501"]""",
                scenicSpotsJson = """["5A_XIHU"]""",
                updatedAt = 10L,
            ),
        )
        assertEquals(ext, chinaExt.getTripExt("trip-1"))
        val extUpdated = chinaExt.upsertTripExt(ext.copy(highwayJson = """["G60"]""", updatedAt = 20L))
        assertEquals(extUpdated, chinaExt.getTripExt("trip-1"))

        val checkin = chinaExt.createCheckin(
            LocalFootprintCheckinRecord(
                id = "ck-1", locationId = "loc-hz", provinceCode = "330000", cityCode = "330100",
                districtCode = "330106", adcode = "330106", scenicId = "5A_XIHU",
                checkedAt = 100L, source = "manual",
            ),
        )
        assertEquals(listOf(checkin), chinaExt.listCheckinsForLocation("loc-hz"))
        assertTrue(chinaExt.updateCheckin(checkin.copy(railId = "HSR_HUHANG")))
        assertEquals("HSR_HUHANG", chinaExt.getCheckin("ck-1")?.railId)
        assertEquals(1, chinaExt.listAllCheckins().size)
        chinaExt.deleteCheckin("ck-1")
        assertTrue(chinaExt.listAllCheckins().isEmpty())
    }

    @Test
    fun financeAggregatesExpensesAndCascadeDeletesWithCollection() = runTest(dispatcher) {
        seedLocation("loc-1", "大理古城", isVisited = true)
        collections.createCollection(
            LocalCollectionRecord(id = "trip-fin", name = "大理", createdAt = 1L, updatedAt = 1L),
        )
        collections.createCollection(
            LocalCollectionRecord(id = "trip-other", name = "丽江", createdAt = 1L, updatedAt = 2L),
        )
        collections.addLocation("trip-fin", "loc-1", sortOrder = 0L, addedAt = 1L)

        val budget = finance.createBudget(
            LocalBudgetRecord(
                id = "b-1", collectionId = "trip-fin", totalAmountMinor = 100_000L,
                currency = "CNY", notes = "总预算", updatedAt = 10L,
            ),
        )
        finance.createExpense(
            LocalExpenseRecord(
                id = "e-1", budgetId = "b-1", collectionId = "trip-fin",
                category = "food", title = "米线", amountMinor = 2_500L, currency = "CNY", spentAt = 10L,
            ),
        )
        finance.createExpense(
            LocalExpenseRecord(
                id = "e-2", budgetId = "b-1", collectionId = "trip-fin",
                category = "food", title = "晚餐", amountMinor = 12_500L, currency = "CNY", spentAt = 20L,
            ),
        )
        finance.createExpense(
            LocalExpenseRecord(
                id = "e-3", budgetId = "b-1", collectionId = "trip-fin",
                category = "transport", title = "高铁", amountMinor = 90_000L, currency = "CNY", spentAt = 30L,
            ),
        )

        val mismatchedRejected = try {
            finance.createExpense(
                LocalExpenseRecord(
                    id = "e-bad", budgetId = "b-1", collectionId = "trip-other",
                    category = "food", title = "错配", amountMinor = 100L, currency = "CNY", spentAt = 40L,
                ),
            )
            false
        } catch (_: SQLException) {
            true
        }
        assertTrue(mismatchedRejected)

        assertEquals(105_000L, finance.getTotalSpentForCollection("trip-fin"))
        assertEquals(105_000L, finance.getTotalSpentForBudget("b-1", "trip-fin"))

        val summary = finance.getCollectionSpendSummary("trip-fin")
        assertEquals(100_000L, summary.totalBudgetMinor)
        assertEquals(105_000L, summary.totalSpentMinor)
        assertEquals(-5_000L, summary.remainingMinor)
        assertTrue(summary.isOverBudget)
        assertEquals(
            listOf(
                LocalCategorySpend("transport", 90_000L),
                LocalCategorySpend("food", 15_000L),
            ),
            summary.byCategory,
        )

        assertTrue(finance.updateBudget(budget.copy(totalAmountMinor = 120_000L, updatedAt = 50L)))
        assertFalse(finance.getCollectionSpendSummary("trip-fin").isOverBudget)

        // Seed child rows across B-line tables and verify cascade on collection deletion.
        itinerary.createItem(
            LocalItineraryItemRecord(id = "it-c", collectionId = "trip-fin", itemType = "note", title = "Day1"),
        )
        travel.createLodging(
            LocalLodgingRecord(id = "lg-c", collectionId = "trip-fin", name = "民宿", type = "bnb", createdAt = 1L),
        )
        travel.createTransport(
            LocalTransportRecord(id = "tr-c", collectionId = "trip-fin", type = "train", name = "动车", createdAt = 1L),
        )
        planning.createChecklist(
            LocalChecklistRecord(id = "cl-c", collectionId = "trip-fin", name = "清单", createdAt = 1L),
        )
        planning.createChecklistItem(
            LocalChecklistItemRecord(id = "ci-c", checklistId = "cl-c", name = "雨伞"),
        )
        planning.createNote(
            LocalNoteRecord(id = "nt-c", collectionId = "trip-fin", name = "备注", createdAt = 1L, updatedAt = 1L),
        )
        chinaExt.upsertTripExt(
            LocalChinaTripExtRecord(collectionId = "trip-fin", scenicSpotsJson = "[]", updatedAt = 1L),
        )

        collections.deleteCollection("trip-fin")

        assertNull(collections.getCollection("trip-fin"))
        assertTrue(collections.listLocationLinks("trip-fin").isEmpty())
        assertTrue(itinerary.listItems("trip-fin").isEmpty())
        assertTrue(travel.listLodging("trip-fin").isEmpty())
        assertTrue(travel.listTransports("trip-fin").isEmpty())
        assertTrue(planning.listChecklists("trip-fin").isEmpty())
        assertNull(planning.getChecklistItem("ci-c"))
        assertTrue(planning.listNotes("trip-fin").isEmpty())
        assertNull(finance.getBudget("b-1"))
        assertTrue(finance.listExpenses("trip-fin").isEmpty())
        assertEquals(0L, finance.getTotalSpentForCollection("trip-fin"))
        assertNull(chinaExt.getTripExt("trip-fin"))
        // Linked location itself must survive collection deletion.
        assertNotNull(db.placesQueries.selectLocation("loc-1").executeAsOneOrNull())
    }

    @Test
    fun homeDashboardAggregatesCountsRecentTripsAndDistinctFootprints() = runTest(dispatcher) {
        val empty = dashboard.getDashboard()
        assertEquals(0L, empty.totalLocations)
        assertEquals(0L, empty.visitedLocations)
        assertEquals(0L, empty.totalCollections)
        assertTrue(empty.recentCollections.isEmpty())
        assertEquals(0L, empty.footprintStats.totalCheckins)

        seedLocation("l1", "北京", isVisited = true)
        seedLocation("l2", "上海", isVisited = true)
        seedLocation("l3", "成都", isVisited = false)

        collections.createCollection(LocalCollectionRecord(id = "c1", name = "华北", isArchived = false, createdAt = 1L, updatedAt = 100L))
        collections.createCollection(LocalCollectionRecord(id = "c2", name = "华东", isArchived = true, createdAt = 1L, updatedAt = 300L))
        collections.createCollection(LocalCollectionRecord(id = "c3", name = "西南", isArchived = false, createdAt = 1L, updatedAt = 200L))

        chinaExt.createCheckin(
            LocalFootprintCheckinRecord(
                id = "f1", locationId = "l1", provinceCode = "110000", cityCode = "110100",
                districtCode = "110101", scenicId = "SC_GUGONG", railId = "HSR_JINGHU",
                highwayId = "G101", checkedAt = 10L, source = "manual",
            ),
        )
        chinaExt.createCheckin(
            LocalFootprintCheckinRecord(
                id = "f2", locationId = "l1", provinceCode = "110000", cityCode = "110100",
                districtCode = "110108", scenicId = "SC_YUANMINGYUAN", railId = "HSR_JINGHU",
                highwayId = "", checkedAt = 20L, source = "manual",
            ),
        )
        chinaExt.createCheckin(
            LocalFootprintCheckinRecord(
                id = "f3", locationId = null, provinceCode = "310000", cityCode = "310100",
                districtCode = "310101", scenicId = "SC_WAITAN", railId = "HSR_JINGHU",
                highwayId = "G318", checkedAt = 30L, source = "manual",
            ),
        )

        val snap = dashboard.getDashboard(recentLimit = 2L)
        assertEquals(3L, snap.totalLocations)
        assertEquals(2L, snap.visitedLocations)
        assertEquals(3L, snap.totalCollections)
        assertEquals(2L, snap.activeCollections)
        assertEquals(1L, snap.archivedCollections)
        assertEquals(listOf("c2", "c3"), snap.recentCollections.map { it.id })

        val stats = snap.footprintStats
        assertEquals(3L, stats.totalCheckins)
        assertEquals(2L, stats.provincesCount)
        assertEquals(2L, stats.citiesCount)
        assertEquals(3L, stats.districtsCount)
        assertEquals(3L, stats.scenicSpotsCount)
        assertEquals(1L, stats.railLinesCount)
        assertEquals(2L, stats.highwaysCount)
    }
}
