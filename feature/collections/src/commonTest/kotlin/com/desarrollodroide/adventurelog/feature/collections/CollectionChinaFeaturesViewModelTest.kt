package com.desarrollodroide.adventurelog.feature.collections

import com.desarrollodroide.adventurelog.core.model.ItineraryPosition
import com.desarrollodroide.adventurelog.core.testing.testItineraryEntry
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.ChinaRepositoryImpl
import com.desarrollodroide.adventurelog.core.data.CollectionsRepositoryImpl
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotStore
import com.desarrollodroide.adventurelog.core.domain.usecase.AddItineraryEntryUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.AutoGenerateItineraryUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteChecklistUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteItineraryEntryUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ReorderItineraryEntriesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteLodgingUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteNoteUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteTransportationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DuplicateLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetAllCollectionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionDetailUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionItemUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetShareImageUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ObserveCollectionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.RemoveLocationFromCollectionUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SaveChecklistUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UpdateLocationCollectionsUseCase
import com.desarrollodroide.adventurelog.core.model.Checklist
import com.desarrollodroide.adventurelog.core.model.ChecklistItem
import com.desarrollodroide.adventurelog.core.model.ChinaBudgetMoney
import com.desarrollodroide.adventurelog.core.model.ChinaExpenseCategory
import com.desarrollodroide.adventurelog.core.model.ChinaPackingTemplate
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.domain.repository.CollectionTripExtensions
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherForecast
import com.desarrollodroide.adventurelog.core.model.ChinaWeatherLive
import com.desarrollodroide.adventurelog.core.model.City
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.TripBudgetCategoryStat
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripBudgetUpdateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.core.model.TripExpenseCreateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpenseUpdateRequest
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.CollectionsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.LocationsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.TransportationRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.testLocation
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionTab
import com.desarrollodroide.adventurelog.feature.collections.ui.state.itineraryLocationPickerEntries
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditChecklistViewModel
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.CollectionDetailViewModel
import com.desarrollodroide.adventurelog.feature.ui.util.PlatformFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CollectionChinaFeaturesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private object NoopPlatformFiles : PlatformFiles {
        override suspend fun open(bytes: ByteArray, fileName: String): Boolean = true
        override suspend fun share(bytes: ByteArray, fileName: String): Boolean = true
        override suspend fun delete() = Unit
    }

    private class MemorySnapshotStore : OfflineSnapshotStore {
        val values = mutableMapOf<String, String>()
        override fun readText(sanitizedKey: String): String? = values[sanitizedKey]
        override fun writeTextAtomically(sanitizedKey: String, content: String) {
            values[sanitizedKey] = content
        }
        override fun delete(sanitizedKey: String): Boolean = values.remove(sanitizedKey) != null
        override fun deleteAll() {
            values.clear()
        }
    }

    private class FakeCollectionsRepo(
        var currentCollection: Collection,
    ) : CollectionsRepositoryStub() {
        override val collectionsFlow: StateFlow<List<UltraSlimCollection>> = MutableStateFlow(emptyList())
        var detailFetchCount = 0
        override var supportsItineraryReorder = true
        val reorders = mutableListOf<List<ItineraryPosition>>()
        var reorderError: ApiResponse? = null

        override suspend fun reorderItineraryEntries(
            collectionId: String,
            items: List<ItineraryPosition>,
        ): Either<ApiResponse, Unit> {
            assertEquals(currentCollection.id, collectionId)
            reorders += items
            return reorderError?.let { Either.Left(it) } ?: Either.Right(Unit)
        }

        var lastUpdatedChecklistId: String? = null
        var lastCreatedChecklistName: String? = null
        var lastSavedChecklistItems: List<Pair<String, Boolean>>? = null

        override suspend fun getAllCollections(forceRefresh: Boolean): Either<ApiResponse, List<UltraSlimCollection>> =
            Either.Right(emptyList())

        override suspend fun getCollection(collectionId: String): Either<ApiResponse, Collection> {
            detailFetchCount++
            return Either.Right(currentCollection)
        }

        override suspend fun updateChecklist(
            checklistId: String,
            name: String,
            items: List<Pair<String, Boolean>>,
            date: String?,
            isPublic: Boolean,
        ): Either<ApiResponse, Checklist> {
            lastUpdatedChecklistId = checklistId
            lastSavedChecklistItems = items
            val updated = Checklist(
                id = checklistId,
                user = "u1",
                name = name,
                date = date,
                isPublic = isPublic,
                collection = currentCollection.id,
                createdAt = "",
                updatedAt = "",
                items = items.mapIndexed { idx, (itemName, checked) ->
                    ChecklistItem(
                        id = "item-$idx",
                        user = "u1",
                        name = itemName,
                        isChecked = checked,
                        checklist = checklistId,
                        createdAt = "",
                        updatedAt = "",
                    )
                },
            )
            currentCollection = currentCollection.copy(
                checklists = currentCollection.checklists.map { if (it.id == checklistId) updated else it }
            )
            return Either.Right(updated)
        }

        override suspend fun createChecklist(
            collectionId: String,
            name: String,
            items: List<Pair<String, Boolean>>,
            date: String?,
            isPublic: Boolean,
        ): Either<ApiResponse, Checklist> {
            lastCreatedChecklistName = name
            lastSavedChecklistItems = items
            val created = Checklist(
                id = "chk-created",
                user = "u1",
                name = name,
                date = date,
                isPublic = isPublic,
                collection = collectionId,
                createdAt = "",
                updatedAt = "",
                items = items.mapIndexed { idx, (itemName, checked) ->
                    ChecklistItem(
                        id = "item-$idx",
                        user = "u1",
                        name = itemName,
                        isChecked = checked,
                        checklist = "chk-created",
                        createdAt = "",
                        updatedAt = "",
                    )
                },
            )
            currentCollection = currentCollection.copy(checklists = currentCollection.checklists + created)
            return Either.Right(created)
        }
    }

    private class FakeChinaCollectionRepo : ChinaRepositoryStub() {
        var totalBudgetCents: Long = 100_000L // ¥1,000.00
        var budgetNote: String = ""
        val expenses = mutableListOf<TripExpense>()
        var nextExpenseId = 1
        var lastPatchedExpenseRequest: TripExpenseUpdateRequest? = null
        var createExpenseError: ApiResponse? = null
        var patchBudgetError: ApiResponse? = null
        var deleteExpenseError: ApiResponse? = null

        var weatherResponse: Either<ApiResponse, ChinaWeather> = Either.Right(
            ChinaWeather(
                provider = "amap",
                resolvedAdcode = "530400",
                city = "玉溪市",
                updatedAt = "2026-12-19T10:00:00+08:00",
                live = ChinaWeatherLive(weather = "晴", temperatureC = 19, humidityPct = 48),
                forecasts = listOf(
                    ChinaWeatherForecast("2026-12-19", "周六", "晴", "多云", 21, 8),
                    ChinaWeatherForecast("2026-12-20", "周日", "多云", "晴", 20, 7),
                    ChinaWeatherForecast("2026-12-21", "周一", "晴", "晴", 22, 9),
                    ChinaWeatherForecast("2026-12-22", "周二", "小雨", "阴", 16, 6),
                ),
            )
        )
        var lastWeatherCity: String? = null
        var lastWeatherAdcode: String? = null
        val weatherCalls = mutableListOf<Pair<String?, String?>>()
        val reverseCalls = mutableListOf<Pair<Double, Double>>()
        var adcodeWeatherResponse: Either<ApiResponse, ChinaWeather>? = null
        var reverseResponse: Either<ApiResponse, ChinaReverseGeocodeResult> = Either.Right(
            ChinaReverseGeocodeResult(
                provider = "amap",
                degraded = false,
                adcode = "532801",
                city = "景洪市",
                lat = 22.0,
                lon = 100.8,
            )
        )

        var templatesResponse: Either<ApiResponse, List<ChinaPackingTemplate>> = Either.Right(
            listOf(
                ChinaPackingTemplate(
                    id = "tpl_docs",
                    name = "证件与基础",
                    category = "general",
                    items = listOf("身份证", "驾照", "学生证"),
                ),
                ChinaPackingTemplate(
                    id = "tpl_drive",
                    name = "自驾必备",
                    category = "self_drive",
                    items = listOf("驾照", "墨镜", "车载充电器"),
                ),
            )
        )

        val batchCalls = mutableListOf<String>()
        val individualCalls = mutableListOf<Pair<ChinaTripExtKind, String>>()
        var batchError: ApiResponse? = null

        override suspend fun getCollectionTripExtensions(
            collectionId: String,
        ): Either<ApiResponse, CollectionTripExtensions> {
            batchCalls += collectionId
            batchError?.let { return Either.Left(it) }
            return Either.Right(
                CollectionTripExtensions(
                    transportation = mapOf("t" to ChinaTripExtData.Transportation(gate = "A1")),
                    lodging = mapOf("h" to ChinaTripExtData.Lodging(roomType = "double")),
                    location = mapOf("loc-1" to ChinaTripExtData.Location(openingHours = "9-5")),
                )
            )
        }

        override suspend fun getTripExt(kind: ChinaTripExtKind, id: String): Either<ApiResponse, ChinaTripExt> {
            individualCalls += kind to id
            return Either.Right(
                ChinaTripExt(
                    id = id,
                    kind = kind,
                    data = when (kind) {
                        ChinaTripExtKind.TRANSPORTATION -> ChinaTripExtData.Transportation()
                        ChinaTripExtKind.LODGING -> ChinaTripExtData.Lodging()
                        ChinaTripExtKind.LOCATION -> ChinaTripExtData.Location(
                            reservationRequired = true,
                            reservationPlatform = "官方小程序",
                            openingHours = "08:30-17:30",
                        )
                    },
                )
            )
        }

        override suspend fun getWeather(adcode: String?, city: String?): Either<ApiResponse, ChinaWeather> {
            lastWeatherAdcode = adcode
            lastWeatherCity = city
            weatherCalls += adcode to city
            return if (adcode == null) weatherResponse else adcodeWeatherResponse ?: weatherResponse
        }

        override suspend fun reverseGeocode(
            lat: Double,
            lon: Double,
        ): Either<ApiResponse, ChinaReverseGeocodeResult> {
            reverseCalls += lat to lon
            return reverseResponse
        }

        override suspend fun getPackingTemplates(): Either<ApiResponse, List<ChinaPackingTemplate>> =
            templatesResponse

        override suspend fun getTripBudget(tripId: String): Either<ApiResponse, TripBudgetSummary> {
            val spent = expenses.sumOf { it.amountCents }
            val byCat = expenses.groupBy { it.category }.map { (cat, items) ->
                TripBudgetCategoryStat(category = cat, spentCents = items.sumOf { it.amountCents })
            }
            return Either.Right(
                TripBudgetSummary(
                    totalBudgetCents = totalBudgetCents,
                    totalSpentCents = spent,
                    remainingCents = totalBudgetCents - spent,
                    isOverBudget = totalBudgetCents > 0L && spent > totalBudgetCents,
                    byCategory = byCat,
                    note = budgetNote,
                )
            )
        }

        override suspend fun patchTripBudget(
            tripId: String,
            request: TripBudgetUpdateRequest,
        ): Either<ApiResponse, TripBudgetSummary> {
            patchBudgetError?.let { return Either.Left(it) }
            request.totalBudgetCents?.let { totalBudgetCents = it }
            request.note?.let { budgetNote = it }
            return getTripBudget(tripId)
        }

        override suspend fun getTripExpenses(tripId: String): Either<ApiResponse, List<TripExpense>> =
            Either.Right(expenses.toList())

        override suspend fun createTripExpense(
            tripId: String,
            request: TripExpenseCreateRequest,
        ): Either<ApiResponse, TripExpense> {
            createExpenseError?.let { return Either.Left(it) }
            val created = TripExpense(
                id = "exp-${nextExpenseId++}",
                title = request.title,
                amountCents = request.amountCents,
                category = request.category,
                spentDate = request.spentDate,
                note = request.note.orEmpty(),
                locationId = request.locationId,
            )
            expenses.add(0, created)
            return Either.Right(created)
        }

        override suspend fun patchTripExpense(
            tripId: String,
            expenseId: String,
            request: TripExpenseUpdateRequest,
        ): Either<ApiResponse, TripExpense> {
            lastPatchedExpenseRequest = request
            val idx = expenses.indexOfFirst { it.id == expenseId }
            val current = expenses[idx]
            val updated = current.copy(
                title = request.title ?: current.title,
                amountCents = request.amountCents ?: current.amountCents,
                category = request.category ?: current.category,
                spentDate = request.spentDate ?: current.spentDate,
                note = request.note ?: current.note,
                locationId = if (request.clearLocation) null else (request.locationId ?: current.locationId),
            )
            expenses[idx] = updated
            return Either.Right(updated)
        }

        override suspend fun deleteTripExpense(tripId: String, expenseId: String): Either<ApiResponse, Unit> {
            deleteExpenseError?.let { return Either.Left(it) }
            expenses.removeAll { it.id == expenseId }
            return Either.Right(Unit)
        }
    }

    private fun buildDetailViewModel(
        collectionsRepo: FakeCollectionsRepo,
        chinaRepo: FakeChinaCollectionRepo,
        today: LocalDate = LocalDate(2026, 12, 19),
        snapshotCache: OfflineSnapshotCache? = null,
        currentTimeMillis: () -> Long = { 0L },
    ): CollectionDetailViewModel {
        val locationsRepo = object : LocationsRepositoryStub() {}
        val transportRepo = object : TransportationRepositoryStub() {}
        return CollectionDetailViewModel(
            getCollectionDetailUseCase = GetCollectionDetailUseCase(collectionsRepo),
            deleteLocationUseCase = DeleteLocationUseCase(locationsRepo),
            deleteTransportationUseCase = DeleteTransportationUseCase(transportRepo),
            updateLocationCollectionsUseCase = UpdateLocationCollectionsUseCase(locationsRepo, collectionsRepo),
            observeCollectionsUseCase = ObserveCollectionsUseCase(collectionsRepo),
            getAllCollectionsUseCase = GetAllCollectionsUseCase(collectionsRepo),
            deleteNoteUseCase = DeleteNoteUseCase(collectionsRepo),
            deleteChecklistUseCase = DeleteChecklistUseCase(collectionsRepo),
            deleteLodgingUseCase = DeleteLodgingUseCase(collectionsRepo),
            autoGenerateItineraryUseCase = AutoGenerateItineraryUseCase(collectionsRepo),
            addItineraryEntryUseCase = AddItineraryEntryUseCase(collectionsRepo),
            deleteItineraryEntryUseCase = DeleteItineraryEntryUseCase(collectionsRepo),
            reorderItineraryEntriesUseCase = ReorderItineraryEntriesUseCase(collectionsRepo),
            duplicateLocationUseCase = DuplicateLocationUseCase(locationsRepo),
            getShareImageUseCase = GetShareImageUseCase(locationsRepo),
            removeLocationFromCollectionUseCase = RemoveLocationFromCollectionUseCase(locationsRepo),
            platformFiles = NoopPlatformFiles,
            chinaRepository = chinaRepo,
            saveChecklistUseCase = SaveChecklistUseCase(collectionsRepo),
            todayProvider = { today },
            snapshotCache = snapshotCache,
            currentTimeMillis = currentTimeMillis,
        )
    }

    private fun scheduledTrip(numbered: Boolean = true) = sampleCollection().copy(
        canEdit = true,
        itinerary = listOf(
            testItineraryEntry("loc-1", "2026-12-20", id = "other-day"),
            testItineraryEntry("loc-1", null, id = "global"),
        ) + listOf("first", "second", "third").mapIndexed { order, id ->
            testItineraryEntry(
                "loc-1",
                date = if (numbered) null else "2026-12-21",
                dayIndex = if (numbered) 2 else null,
                id = id,
                order = order,
            )
        },
    )

    @Test
    fun dayReorderSkipsUnchangedIncompleteOrForeignDrafts() = runTest(dispatcher) {
        val repo = FakeCollectionsRepo(scheduledTrip())
        val vm = buildDetailViewModel(repo, FakeChinaCollectionRepo())
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        var finished = false
        vm.reorderDayItinerary(2, listOf("first", "second", "third")) { finished = true }
        vm.reorderDayItinerary(2, listOf("second", "first"))
        vm.reorderDayItinerary(2, listOf("second", "first", "other-day"))
        vm.reorderDayItinerary(2, listOf("second", "first", "first"))
        repo.supportsItineraryReorder = false
        vm.reorderDayItinerary(2, listOf("third", "first", "second"))
        advanceUntilIdle()
        assertTrue(finished)
        assertTrue(repo.reorders.isEmpty())
        assertEquals(1, repo.detailFetchCount)
    }

    @Test
    fun viewerCannotReorderAndWriteFailureKeepsTheDraft() = runTest(dispatcher) {
        val repo = FakeCollectionsRepo(scheduledTrip().copy(canEdit = false))
        val vm = buildDetailViewModel(repo, FakeChinaCollectionRepo())
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        val ids = listOf("third", "first", "second")
        vm.reorderDayItinerary(2, ids)
        advanceUntilIdle()
        assertTrue(repo.reorders.isEmpty())

        repo.currentCollection = scheduledTrip()
        vm.loadCollection("trip-1", force = true)
        advanceUntilIdle()
        repo.reorderError = ApiResponse.IOException
        var finished = false
        vm.reorderDayItinerary(2, ids) { finished = true }
        advanceUntilIdle()
        assertFalse(finished)
        assertFalse(vm.itineraryWorking.value)
        assertEquals(1, repo.reorders.size)
        assertEquals(2, repo.detailFetchCount)
        assertEquals(CollectionDetailViewModel.OFFLINE_WRITE_BLOCKED_MESSAGE, vm.actionMessage.value)
    }

    @Test
    fun dayReorderSendsOneCompleteBatchAndForcesDetailRefresh() = runTest(dispatcher) {
        val repo = FakeCollectionsRepo(scheduledTrip())
        val vm = buildDetailViewModel(repo, FakeChinaCollectionRepo())
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        val ids = listOf("third", "first", "second")
        repo.currentCollection = repo.currentCollection.copy(name = "已刷新")
        var finished = false
        vm.reorderDayItinerary(2, ids) { finished = true }
        vm.reorderDayItinerary(2, ids)
        assertTrue(vm.itineraryWorking.value)
        advanceUntilIdle()
        assertEquals(ids.mapIndexed { i, id -> ItineraryPosition(id, i, 2, null) }, repo.reorders.single())
        assertTrue(finished)
        assertFalse(vm.itineraryWorking.value)
        assertEquals(2, repo.detailFetchCount)
        assertEquals("已刷新", vm.uiState.value.collection?.name)
    }

    @Test
    fun dateKeyedConflictDiscardsDraftAndReloadsFromServer() = runTest(dispatcher) {
        val repo = FakeCollectionsRepo(scheduledTrip(numbered = false))
        val vm = buildDetailViewModel(repo, FakeChinaCollectionRepo())
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        repo.reorderError = ApiResponse.HttpError.WithDetails(409, "order_conflict")
        repo.currentCollection = sampleCollection()
        var finished = false
        val ids = listOf("third", "second", "first")
        vm.reorderDayItinerary(2, ids) { finished = true }
        advanceUntilIdle()
        assertEquals(ids.mapIndexed { i, id -> ItineraryPosition(id, i, null, "2026-12-21") }, repo.reorders.single())
        assertTrue(finished)
        assertEquals(2, repo.detailFetchCount)
        assertEquals(repo.currentCollection, vm.uiState.value.collection)
        assertEquals("行程已在别处更新，已重新加载", vm.actionMessage.value)
        assertFalse(vm.itineraryWorking.value)
    }

    private fun sampleCollection(
        startDate: String? = "2026-12-20",
        endDate: String? = "2026-12-22",
        checklists: List<Checklist> = emptyList(),
    ): Collection {
        val yuxiPlace = testLocation("抚仙湖", id = "loc-1").copy(
            city = City(
                id = "city-yuxi",
                name = "玉溪市",
                regionName = "云南省",
                countryName = "中国",
                longitude = 102.54,
                latitude = 24.35,
                regionId = "reg-yn",
            )
        )
        return Collection(
            id = "trip-1",
            description = "滇中周末游",
            userId = "u1",
            name = "玉溪周末游",
            isPublic = false,
            locations = listOf(yuxiPlace),
            createdAt = "2026-12-01",
            startDate = startDate,
            endDate = endDate,
            transportations = emptyList(),
            notes = emptyList(),
            updatedAt = "2026-12-01",
            checklists = checklists,
            isArchived = false,
            sharedWith = emptyList(),
            link = "",
            lodging = emptyList(),
        )
    }

    @Test
    fun `one batch populates all groups and fresh extensions survive forced detail refresh`() = runTest(dispatcher) {
        val repo = FakeChinaCollectionRepo()
        var now = 0L
        val vm = buildDetailViewModel(FakeCollectionsRepo(sampleCollection()), repo) { now }
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        vm.loadCollection("trip-1", force = true)
        advanceUntilIdle()
        assertEquals(listOf("trip-1"), repo.batchCalls.toList())
        assertTrue(repo.individualCalls.isEmpty())
        val extensions = vm.chinaExts.value
        assertEquals("A1", extensions.transportations["t"]?.gate)
        assertEquals("double", extensions.lodging["h"]?.roomType)
        assertEquals("9-5", extensions.locations["loc-1"]?.openingHours)

        now += 60_001L
        vm.loadCollection("trip-1", force = true)
        advanceUntilIdle()
        assertEquals(2, repo.batchCalls.size)
    }

    @Test
    fun `batch 404 falls back to individual trip extensions`() = runTest(dispatcher) {
        val repo = FakeChinaCollectionRepo().apply { batchError = ApiResponse.HttpError.WithDetails(404) }
        val vm = buildDetailViewModel(FakeCollectionsRepo(sampleCollection()), repo)
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        assertEquals(1, repo.batchCalls.size)
        assertEquals(listOf(ChinaTripExtKind.LOCATION to "loc-1"), repo.individualCalls.toList())
        assertEquals("08:30-17:30", vm.chinaExts.value.locations["loc-1"]?.openingHours)
    }

    @Test
    fun `batch server error avoids individual requests and permits retry`() = runTest(dispatcher) {
        val repo = FakeChinaCollectionRepo().apply { batchError = ApiResponse.HttpError.WithDetails(500) }
        val vm = buildDetailViewModel(FakeCollectionsRepo(sampleCollection()), repo)
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        assertTrue(repo.individualCalls.isEmpty())
        repo.batchError = null
        vm.loadCollection("trip-1", force = true)
        advanceUntilIdle()
        assertEquals(2, repo.batchCalls.size)
        assertEquals("9-5", vm.chinaExts.value.locations["loc-1"]?.openingHours)
    }

    @Test
    fun `ordinary detail return reuses fresh success while force and expiry reload`() = runTest(dispatcher) {
        val colRepo = FakeCollectionsRepo(sampleCollection())
        val chinaRepo = FakeChinaCollectionRepo()
        var now = 1_000L
        val vm = buildDetailViewModel(colRepo, chinaRepo) { now }

        vm.loadCollection("trip-1")
        advanceUntilIdle()
        assertEquals(1, colRepo.detailFetchCount)

        vm.loadCollection("trip-1")
        advanceUntilIdle()
        assertEquals(1, colRepo.detailFetchCount, "ordinary return requested the detail again")

        vm.loadCollection("trip-1", force = true)
        advanceUntilIdle()
        assertEquals(2, colRepo.detailFetchCount)

        now += CollectionDetailViewModel.DETAIL_CACHE_TTL_MS + 1
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        assertEquals(3, colRepo.detailFetchCount, "expired detail was reused")
    }

    @Test
    fun `a newly bound place invalidates fresh detail and all ten places reach the picker`() = runTest(dispatcher) {
        val initial = sampleCollection().copy(
            locations = (1..5).map { testLocation("Place $it", id = "loc-$it") }
        )
        val colRepo = FakeCollectionsRepo(initial)
        val vm = buildDetailViewModel(colRepo, FakeChinaCollectionRepo()) { 1_000L }

        vm.loadCollection("trip-1")
        advanceUntilIdle()
        assertEquals(5, vm.uiState.value.collection?.locations?.size)
        assertEquals(1, colRepo.detailFetchCount)

        colRepo.currentCollection = initial.copy(
            locations = (1..10).map { testLocation("Place $it", id = "loc-$it") }
        )
        colRepo.invalidateCollectionDetail("trip-1")
        vm.loadCollection("trip-1")
        advanceUntilIdle()

        assertEquals(2, colRepo.detailFetchCount, "the fresh pre-write detail was reused")
        assertEquals(
            (1..10).map { "loc-$it" to "Place $it" },
            vm.uiState.value.collection?.itineraryLocationPickerEntries(),
        )
    }

    @Test
    fun `integer cent money parser avoids floating point drift and rejects invalid input`() {
        assertEquals(0L, ChinaBudgetMoney.parseYuanToCentsOrNull("0"))
        assertEquals(128050L, ChinaBudgetMoney.parseYuanToCentsOrNull("¥1,280.50"))
        assertEquals(1999L, ChinaBudgetMoney.parseYuanToCentsOrNull("19.99"))
        assertEquals(5L, ChinaBudgetMoney.parseYuanToCentsOrNull("0.05"))
        assertEquals(6680L, ChinaBudgetMoney.parseYuanToCentsOrNull("66.8"))
        assertNull(ChinaBudgetMoney.parseYuanToCentsOrNull("-10"))
        assertNull(ChinaBudgetMoney.parseYuanToCentsOrNull("12.345"))
        assertNull(ChinaBudgetMoney.parseYuanToCentsOrNull("abc"))
    }

    @Test
    fun `budget tab supports budget edit and expense CRUD with real-time integer cent summary refresh`() = runTest(dispatcher) {
        val colRepo = FakeCollectionsRepo(sampleCollection())
        val chinaRepo = FakeChinaCollectionRepo()
        val vm = buildDetailViewModel(colRepo, chinaRepo)

        vm.loadCollection("trip-1")
        advanceUntilIdle()
        vm.onTabSelected(CollectionTab.BUDGET)
        advanceUntilIdle()

        assertEquals(100_000L, vm.budgetState.value.effectiveSummary.totalBudgetCents)
        assertEquals(0L, vm.budgetState.value.effectiveSummary.totalSpentCents)

        // 1. 修改总预算为 ¥500.00（50,000 分）与备注
        vm.openBudgetEditor()
        vm.onBudgetYuanChange("500")
        vm.onBudgetNoteChange("含高铁与餐饮")
        vm.saveBudget()
        advanceUntilIdle()

        assertEquals(50_000L, vm.budgetState.value.effectiveSummary.totalBudgetCents)
        assertEquals("含高铁与餐饮", vm.budgetState.value.summary.note)

        // 2. 新增两笔费用：高铁票 ¥320.50 (32050分) + 铜锅鱼 ¥210.00 (21000分) -> 总计 53050 分 > 50000 分（超支！）
        vm.openNewExpense()
        vm.onExpenseTitleChange("往返高铁票")
        vm.onExpenseAmountChange("320.50")
        vm.onExpenseCategoryChange(ChinaExpenseCategory.TRANSPORT)
        vm.onExpenseDateChange("2026-12-20")
        vm.onExpenseLocationChange("loc-1")
        vm.saveExpense()
        advanceUntilIdle()

        vm.openNewExpense()
        vm.onExpenseTitleChange("抚仙湖铜锅鱼")
        vm.onExpenseAmountChange("210")
        vm.onExpenseCategoryChange(ChinaExpenseCategory.FOOD)
        vm.onExpenseDateChange("2026-12-20")
        vm.saveExpense()
        advanceUntilIdle()

        val afterAdd = vm.budgetState.value.effectiveSummary
        assertEquals(2, vm.budgetState.value.expenses.size)
        assertEquals(53_050L, afterAdd.totalSpentCents)
        assertEquals(-3_050L, afterAdd.remainingCents)
        assertTrue(afterAdd.isOverBudget)

        // 3. 编辑第一笔费用：改为 ¥280.00 并解除地点关联（clearLocation = true）
        val railExpense = vm.budgetState.value.expenses.first { it.title == "往返高铁票" }
        vm.openEditExpense(railExpense)
        vm.onExpenseAmountChange("280")
        vm.onExpenseLocationChange(null)
        vm.saveExpense()
        advanceUntilIdle()

        assertEquals(true, chinaRepo.lastPatchedExpenseRequest?.clearLocation)
        assertEquals(49_000L, vm.budgetState.value.effectiveSummary.totalSpentCents)
        assertEquals(1_000L, vm.budgetState.value.effectiveSummary.remainingCents)
        assertFalse(vm.budgetState.value.effectiveSummary.isOverBudget)

        // 4. 删除第二笔费用：实时刷新回 28,000 分
        val foodExpense = vm.budgetState.value.expenses.first { it.title == "抚仙湖铜锅鱼" }
        vm.requestDeleteExpense(foodExpense)
        vm.confirmDeleteExpense()
        advanceUntilIdle()

        assertEquals(1, vm.budgetState.value.expenses.size)
        assertEquals(28_000L, vm.budgetState.value.effectiveSummary.totalSpentCents)
        assertEquals(22_000L, vm.budgetState.value.effectiveSummary.remainingCents)
    }

    @Test
    fun `packing templates append to existing checklist without overwriting existing items or checked states`() = runTest(dispatcher) {
        val existingChecklist = Checklist(
            id = "chk-1",
            user = "u1",
            name = "云南装备",
            createdAt = "",
            updatedAt = "",
            items = listOf(
                ChecklistItem("i1", "u1", "身份证", isChecked = true, checklist = "chk-1", createdAt = "", updatedAt = ""),
                ChecklistItem("i2", "u1", "防晒霜", isChecked = false, checklist = "chk-1", createdAt = "", updatedAt = ""),
            ),
        )
        val colRepo = FakeCollectionsRepo(sampleCollection(checklists = listOf(existingChecklist)))
        val chinaRepo = FakeChinaCollectionRepo()
        val vm = buildDetailViewModel(colRepo, chinaRepo)

        vm.loadCollection("trip-1")
        advanceUntilIdle()

        vm.openPackingTemplatePicker()
        advanceUntilIdle()
        assertEquals(2, vm.templateSheetState.value.templates.size)

        vm.togglePackingTemplate("tpl_docs")
        vm.togglePackingTemplate("tpl_drive")
        vm.confirmAppendPackingTemplates()
        advanceUntilIdle()

        assertEquals("chk-1", colRepo.lastUpdatedChecklistId)
        assertEquals(
            listOf(
                "身份证" to true,
                "防晒霜" to false,
                "驾照" to false,
                "学生证" to false,
                "墨镜" to false,
                "车载充电器" to false,
            ),
            colRepo.lastSavedChecklistItems,
        )
    }

    @Test
    fun `checklist editor template picker also appends without overwriting draft lines`() = runTest(dispatcher) {
        val colRepo = FakeCollectionsRepo(sampleCollection())
        val chinaRepo = FakeChinaCollectionRepo()
        val vm = AddEditChecklistViewModel(
            saveChecklistUseCase = SaveChecklistUseCase(colRepo),
            getCollectionItemUseCase = GetCollectionItemUseCase(GetCollectionDetailUseCase(colRepo)),
            chinaRepository = chinaRepo,
        )

        vm.onNameChange("出发前核对")
        vm.onDraftChange("身份证")
        vm.addLine()
        vm.toggleLine(0) // 勾选「身份证」

        vm.openTemplatePicker()
        advanceUntilIdle()
        vm.togglePackingTemplate("tpl_docs")
        vm.confirmAppendTemplates()

        assertEquals(
            listOf("身份证" to true, "驾照" to false, "学生证" to false),
            vm.state.value.lines.map { it.name to it.checked },
        )
    }

    @Test
    fun `weather shows 4-day forecast, flags trips beyond 4 days with no-forecast tip, and degrades independently on error`() = runTest(dispatcher) {
        // 1. 行程日期超出未来 4 天（今天 12-19，行程 12-26 出发）→ 提示「暂无预报」
        val futureColRepo = FakeCollectionsRepo(
            sampleCollection(startDate = "2026-12-26", endDate = "2026-12-29")
        )
        val chinaRepo = FakeChinaCollectionRepo()
        val vm = buildDetailViewModel(futureColRepo, chinaRepo, today = LocalDate(2026, 12, 19))

        vm.loadCollection("trip-1")
        advanceUntilIdle()

        assertEquals("玉溪市", chinaRepo.lastWeatherCity)
        assertNotNull(vm.weatherState.value.weather)
        assertTrue(vm.weatherState.value.outOfRangeTip?.contains("暂无预报") == true)
        assertNull(vm.uiState.value.errorMessage)

        // 2. 天气接口异常（IOException）→ 独立降级，绝不阻塞行程主数据与预算数据
        chinaRepo.weatherResponse = Either.Left(ApiResponse.IOException)
        vm.refreshWeather()
        advanceUntilIdle()

        assertTrue(vm.weatherState.value.isDegraded)
        assertNotNull(vm.uiState.value.collection)
        assertNull(vm.uiState.value.errorMessage)
        vm.onTabSelected(CollectionTab.BUDGET)
        advanceUntilIdle()
        assertEquals(100_000L, vm.budgetState.value.effectiveSummary.totalBudgetCents)
    }

    @Test
    fun `failed city weather retries with adcode from the first valid trip coordinates`() = runTest(dispatcher) {
        val hotel = testLocation("晴天度假酒店", id = "hotel-1").copy(
            city = null,
            region = null,
            location = "晴天度假酒店(西双版纳景洪告庄店)",
            latitude = "22.0",
            longitude = "100.8",
        )
        val collection = sampleCollection().copy(name = "西双版纳跨年行", locations = listOf(hotel))
        val chinaRepo = FakeChinaCollectionRepo().apply {
            weatherResponse = Either.Left(ApiResponse.HttpError)
            adcodeWeatherResponse = Either.Right(ChinaWeather(provider = "amap", resolvedAdcode = "532801", city = "景洪市"))
        }
        val vm = buildDetailViewModel(FakeCollectionsRepo(collection), chinaRepo)

        vm.loadCollection("trip-1")
        advanceUntilIdle()

        assertEquals(listOf(22.0 to 100.8), chinaRepo.reverseCalls)
        assertEquals(listOf(null to "西双版纳", "532801" to null), chinaRepo.weatherCalls)
        assertEquals("532801", vm.weatherState.value.weather?.resolvedAdcode)
        assertFalse(vm.weatherState.value.isDegraded)
        assertNotNull(vm.uiState.value.collection)
    }

    @Test
    fun `offline snapshot fallback flags offline mode without blocking browsing and blocks expense writes with Chinese tip`() = runTest(dispatcher) {
        val checklist = Checklist(
            id = "chk-1",
            user = "u1",
            name = "行前装备",
            createdAt = "",
            updatedAt = "",
            items = listOf(
                ChecklistItem("i1", "u1", "身份证", isChecked = true, checklist = "chk-1", createdAt = "", updatedAt = ""),
            ),
        )
        val colRepo = FakeCollectionsRepo(sampleCollection(checklists = listOf(checklist)))
        val chinaRepo = FakeChinaCollectionRepo().apply {
            expenses += TripExpense(
                id = "exp-1",
                title = "往返高铁票",
                amountCents = 32_050L,
                category = "transport",
                spentDate = "2026-12-20",
            )
        }
        val cache = OfflineSnapshotCache(
            store = MemorySnapshotStore(),
            clock = { 1000L },
            ioDispatcher = dispatcher,
        )
        // Pre-populate snapshots without writing again inside the fake repos -> simulates offline snapshot fallback
        cache.put(CollectionsRepositoryImpl.tripDetailCacheKey("trip-1")!!, JsonPrimitive("cached-trip"))
        cache.put(ChinaRepositoryImpl.tripBudgetCacheKey("trip-1")!!, JsonPrimitive("cached-budget"))
        cache.put(ChinaRepositoryImpl.tripExpensesCacheKey("trip-1")!!, JsonPrimitive("cached-expenses"))

        val vm = buildDetailViewModel(colRepo, chinaRepo, snapshotCache = cache)
        vm.loadCollection("trip-1")
        advanceUntilIdle()
        vm.onTabSelected(CollectionTab.BUDGET)
        advanceUntilIdle()

        // 1. 离线回退状态已标记，但不阻断行程、清单、预算与费用浏览
        assertTrue(vm.uiState.value.isOfflineFallback)
        assertTrue(vm.budgetState.value.isOfflineFallback)
        assertTrue(vm.isOfflineMode)
        assertNull(vm.uiState.value.errorMessage)
        assertNull(vm.budgetState.value.errorMessage)
        assertEquals("玉溪周末游", vm.uiState.value.collection?.name)
        assertEquals(1, vm.uiState.value.collection?.checklists?.size)
        assertEquals(100_000L, vm.budgetState.value.effectiveSummary.totalBudgetCents)
        assertEquals(listOf("往返高铁票"), vm.budgetState.value.expenses.map { it.title })

        // 2. 离线状态下点击写入操作（新增费用、编辑费用、编辑预算、删除费用）均拦截并提示清晰的简体中文
        vm.reorderDayItinerary(2, listOf("b", "a"))
        assertTrue(colRepo.reorders.isEmpty())
        assertEquals(CollectionDetailViewModel.OFFLINE_WRITE_BLOCKED_MESSAGE, vm.actionMessage.value)
        vm.clearActionMessage()

        val existingExpense = vm.budgetState.value.expenses.single()

        vm.openNewExpense()
        assertFalse(vm.budgetState.value.showExpenseEditor)
        assertEquals(CollectionDetailViewModel.OFFLINE_WRITE_BLOCKED_MESSAGE, vm.actionMessage.value)
        vm.clearActionMessage()

        vm.openEditExpense(existingExpense)
        assertFalse(vm.budgetState.value.showExpenseEditor)
        assertEquals(CollectionDetailViewModel.OFFLINE_WRITE_BLOCKED_MESSAGE, vm.actionMessage.value)
        vm.clearActionMessage()

        vm.openBudgetEditor()
        assertFalse(vm.budgetState.value.showBudgetEditor)
        assertEquals(CollectionDetailViewModel.OFFLINE_WRITE_BLOCKED_MESSAGE, vm.actionMessage.value)
        vm.clearActionMessage()

        vm.requestDeleteExpense(existingExpense)
        assertNull(vm.budgetState.value.deletingExpense)
        assertEquals(CollectionDetailViewModel.OFFLINE_WRITE_BLOCKED_MESSAGE, vm.actionMessage.value)
    }

    @Test
    fun `mid-edit network failure on expense or budget save surfaces clear offline Chinese message`() = runTest(dispatcher) {
        val colRepo = FakeCollectionsRepo(sampleCollection())
        val chinaRepo = FakeChinaCollectionRepo()
        val vm = buildDetailViewModel(colRepo, chinaRepo)

        vm.loadCollection("trip-1")
        advanceUntilIdle()
        assertFalse(vm.isOfflineMode)

        // 用户在线时打开新增费用弹层，但点击保存时遭遇断网（IOException）
        vm.openNewExpense()
        assertTrue(vm.budgetState.value.showExpenseEditor)
        vm.onExpenseTitleChange("抚仙湖午餐")
        vm.onExpenseAmountChange("128.50")
        chinaRepo.createExpenseError = ApiResponse.IOException

        vm.saveExpense()
        advanceUntilIdle()

        assertFalse(vm.budgetState.value.isSaving)
        assertTrue(vm.budgetState.value.isOfflineFallback)
        assertTrue(vm.isOfflineMode)
        assertEquals(CollectionDetailViewModel.OFFLINE_WRITE_BLOCKED_MESSAGE, vm.actionMessage.value)
    }
}
