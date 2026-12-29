package com.desarrollodroide.adventurelog.feature.collections

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateTransportationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionDetailUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionItemUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetTransportationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SaveLodgingUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SearchLocationsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UpdateTransportationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UploadImageUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaTransportModeOption
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.ContentImage
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.core.testing.AdventureLogNetworkStub
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.CollectionsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.GeocodeRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.ImagesRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.TransportationRepositoryStub
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportationFormData
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditLodgingViewModel
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditTransportationViewModel
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.PendingTransportationFile
import com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData
import com.desarrollodroide.adventurelog.feature.ui.data.ImageType
import com.desarrollodroide.adventurelog.feature.ui.util.ImageBytesProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChinaTripExtViewModelsTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeChinaExtRepo : ChinaRepositoryStub() {
        val stored = mutableMapOf<Pair<ChinaTripExtKind, String>, ChinaTripExtData>()
        var failGet = false
        var failPatch = false
        val patchCalls = mutableListOf<Triple<ChinaTripExtKind, String, ChinaTripExtData>>()

        override suspend fun getTripExt(
            kind: ChinaTripExtKind,
            id: String,
        ): Either<ApiResponse, ChinaTripExt> {
            if (failGet) return Either.Left(ApiResponse.HttpError)
            val data = stored[kind to id] ?: when (kind) {
                ChinaTripExtKind.TRANSPORTATION -> ChinaTripExtData.Transportation()
                ChinaTripExtKind.LODGING -> ChinaTripExtData.Lodging()
                ChinaTripExtKind.LOCATION -> ChinaTripExtData.Location()
            }
            return Either.Right(ChinaTripExt(id = id, kind = kind, data = data))
        }

        override suspend fun patchTripExt(
            kind: ChinaTripExtKind,
            id: String,
            data: ChinaTripExtData,
        ): Either<ApiResponse, ChinaTripExt> {
            patchCalls += Triple(kind, id, data)
            if (failPatch) return Either.Left(ApiResponse.HttpError)
            stored[kind to id] = data
            return Either.Right(ChinaTripExt(id = id, kind = kind, data = data))
        }
    }

    private class FakeTransportRepo : TransportationRepositoryStub() {
        var existing = Transportation(
            id = "tr-1",
            user = "u1",
            type = "train",
            name = "北京南 → 上海虹桥",
            date = "2026-12-25T00:30:00Z",
            endDate = "2026-12-25T05:00:00Z",
            flightNumber = "G79",
            fromLocation = "北京南站",
            toLocation = "上海虹桥站",
            startTimezone = "Asia/Shanghai",
            endTimezone = "Asia/Shanghai",
            createdAt = "",
            updatedAt = "",
        )
        var lastSavedType: String? = null
        var lastSavedCode: String? = null
        var createCalls = 0
        var updateCalls = 0

        override suspend fun getTransportation(transportationId: String): Either<String, Transportation> =
            Either.Right(existing.copy(id = transportationId))

        override suspend fun createTransportation(
            name: String,
            type: String,
            description: String,
            rating: Double,
            link: String,
            fromLocation: String,
            toLocation: String,
            departureDate: String,
            arrivalDate: String,
            departureTimezone: String,
            arrivalTimezone: String,
            flightNumber: String,
            distance: String,
            originLatitude: String?,
            originLongitude: String?,
            destinationLatitude: String?,
            destinationLongitude: String?,
            isPublic: Boolean,
            images: List<String>,
            attachments: List<String>,
            collectionId: String?,
        ): Either<String, Transportation> {
            createCalls++
            lastSavedType = type
            lastSavedCode = flightNumber
            return Either.Right(existing.copy(id = "tr-created", name = name, type = type, flightNumber = flightNumber))
        }

        override suspend fun updateTransportation(
            transportationId: String,
            name: String,
            type: String,
            description: String,
            rating: Double,
            link: String,
            fromLocation: String,
            toLocation: String,
            departureDate: String,
            arrivalDate: String,
            departureTimezone: String,
            arrivalTimezone: String,
            flightNumber: String,
            distance: String,
            originLatitude: String?,
            originLongitude: String?,
            destinationLatitude: String?,
            destinationLongitude: String?,
            isPublic: Boolean,
            images: List<String>,
            attachments: List<String>,
            collectionId: String?,
        ): Either<String, Transportation> {
            updateCalls++
            lastSavedType = type
            lastSavedCode = flightNumber
            return Either.Right(existing.copy(id = transportationId, name = name, type = type, flightNumber = flightNumber))
        }
    }

    private class FakeCollectionsForExt(
        var stays: List<Lodging> = emptyList(),
    ) : CollectionsRepositoryStub() {
        override suspend fun getCollection(collectionId: String): Either<ApiResponse, Collection> =
            Either.Right(
                Collection(
                    id = collectionId,
                    description = "",
                    userId = "u1",
                    name = "江南行",
                    isPublic = false,
                    locations = emptyList(),
                    createdAt = "",
                    startDate = "2026-12-25",
                    endDate = "2026-12-28",
                    transportations = emptyList(),
                    notes = emptyList(),
                    updatedAt = "",
                    checklists = emptyList(),
                    isArchived = false,
                    sharedWith = emptyList(),
                    link = "",
                    lodging = stays,
                )
            )

        override suspend fun createLodging(
            collectionId: String,
            name: String,
            type: String,
            description: String,
            checkIn: String?,
            checkOut: String?,
            timezone: String?,
            reservationNumber: String,
            price: String?,
            priceCurrency: String?,
            link: String,
            location: String,
            isPublic: Boolean,
        ): Either<ApiResponse, Lodging> = Either.Right(
            Lodging(
                id = "lod-new",
                user = "u1",
                name = name,
                type = type,
                checkIn = checkIn,
                checkOut = checkOut,
                createdAt = "",
                updatedAt = "",
            )
        )

        override suspend fun updateLodging(
            lodgingId: String,
            name: String,
            type: String,
            description: String,
            checkIn: String?,
            checkOut: String?,
            timezone: String?,
            reservationNumber: String,
            price: String?,
            priceCurrency: String?,
            link: String,
            location: String,
            isPublic: Boolean,
        ): Either<ApiResponse, Lodging> = Either.Right(
            Lodging(
                id = lodgingId,
                user = "u1",
                name = name,
                type = type,
                checkIn = checkIn,
                checkOut = checkOut,
                createdAt = "",
                updatedAt = "",
            )
        )
    }

    @Test
    fun `transportation loads high speed rail china_ext and progressively switches to self drive on save`() = runTest(dispatcher) {
        val transportRepo = FakeTransportRepo()
        val chinaRepo = FakeChinaExtRepo()
        chinaRepo.stored[ChinaTripExtKind.TRANSPORTATION to "tr-1"] = ChinaTripExtData.Transportation(
            transportMode = "high_speed_rail",
            terminalOrWaitingArea = "北京南站 二楼候车厅",
            gate = "12A",
            seat = "05车 12F",
            boardingTime = "2026-12-25T08:15:00+08:00",
            bookingNote = "12306 已出票",
        )

        val vm = AddEditTransportationViewModel(
            createTransportationUseCase = CreateTransportationUseCase(transportRepo),
            updateTransportationUseCase = UpdateTransportationUseCase(transportRepo),
            getTransportationUseCase = GetTransportationUseCase(transportRepo),
            searchLocationsUseCase = SearchLocationsUseCase(object : GeocodeRepositoryStub() {}),
            getCollectionDetailUseCase = GetCollectionDetailUseCase(FakeCollectionsForExt()),
            transportationId = "tr-1",
            collectionId = "c1",
            chinaRepository = chinaRepo,
        )
        advanceUntilIdle()

        val loadedForm = TransportationFormData.fromTransportation(
            vm.uiState.value.existingTransportation!!,
            vm.uiState.value.existingChinaExt,
        )
        assertEquals(ChinaTransportModeOption.HIGH_SPEED_RAIL, loadedForm.chinaMode)
        assertEquals("北京南站 二楼候车厅", loadedForm.waitingArea)
        assertEquals("12A", loadedForm.gate)
        assertEquals("05车 12F", loadedForm.seat)
        assertEquals("2026-12-25T08:15", loadedForm.boardingTime)

        // 切换为「自驾」：检票口/座位号/检票时间应自动按渐进规则清空，里程与高速备注写入
        val selfDriveForm = loadedForm
            .withChinaMode(ChinaTransportModeOption.SELF_DRIVE)
            .copy(
                highwayOrDistanceNote = "全程约1200km，经京沪高速",
                bookingNote = "中途服务区充电",
            )
        vm.saveTransportation(selfDriveForm)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isSaved)
        assertEquals("car", transportRepo.lastSavedType)
        assertEquals("", transportRepo.lastSavedCode)
        assertEquals(1, chinaRepo.patchCalls.size)
        val (kind, patchedId, payload) = chinaRepo.patchCalls.single()
        assertEquals(ChinaTripExtKind.TRANSPORTATION, kind)
        assertEquals("tr-1", patchedId)
        val ext = assertIs<ChinaTripExtData.Transportation>(payload)
        assertEquals("self_drive", ext.transportMode)
        assertEquals("", ext.gate)
        assertEquals("", ext.seat)
        assertNull(ext.boardingTime)
        assertEquals("全程约1200km，经京沪高速", ext.highwayOrDistanceNote)
        assertEquals("中途服务区充电", ext.bookingNote)
    }

    @Test
    fun `transportation degrades cleanly when legacy record has no trip_ext`() = runTest(dispatcher) {
        val transportRepo = FakeTransportRepo()
        val chinaRepo = FakeChinaExtRepo().apply { failGet = true }

        val vm = AddEditTransportationViewModel(
            createTransportationUseCase = CreateTransportationUseCase(transportRepo),
            updateTransportationUseCase = UpdateTransportationUseCase(transportRepo),
            getTransportationUseCase = GetTransportationUseCase(transportRepo),
            searchLocationsUseCase = SearchLocationsUseCase(object : GeocodeRepositoryStub() {}),
            getCollectionDetailUseCase = GetCollectionDetailUseCase(FakeCollectionsForExt()),
            transportationId = "tr-1",
            collectionId = "c1",
            chinaRepository = chinaRepo,
        )
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
        assertNull(vm.uiState.value.existingChinaExt)
        val fallbackForm = TransportationFormData.fromTransportation(vm.uiState.value.existingTransportation!!, null)
        // G79 + train 自动推断为高铁
        assertEquals(ChinaTransportModeOption.HIGH_SPEED_RAIL, fallbackForm.chinaMode)
    }

    @Test
    fun `lodging reads and patches china_ext and tracks changes accurately`() = runTest(dispatcher) {
        val chinaRepo = FakeChinaExtRepo()
        chinaRepo.stored[ChinaTripExtKind.LODGING to "l1"] = ChinaTripExtData.Lodging(
            roomType = "大床房（含双早）",
            phone = "0877-8888888",
            nearbyTransit = "距地铁1号线步行5分钟",
            bookingChannelNote = "携程预订，14:00后入住",
        )
        val colRepo = FakeCollectionsForExt(
            stays = listOf(
                Lodging(
                    id = "l1",
                    user = "u1",
                    name = "抚仙湖希尔顿",
                    type = "resort",
                    createdAt = "",
                    updatedAt = "",
                )
            )
        )
        val vm = AddEditLodgingViewModel(
            saveLodgingUseCase = SaveLodgingUseCase(colRepo),
            getCollectionItemUseCase = GetCollectionItemUseCase(GetCollectionDetailUseCase(colRepo)),
            chinaRepository = chinaRepo,
        )

        vm.load("c1", "l1")
        advanceUntilIdle()

        assertEquals("大床房（含双早）", vm.state.value.roomType)
        assertEquals("0877-8888888", vm.state.value.phone)
        assertEquals("距地铁1号线步行5分钟", vm.state.value.nearbyTransit)
        assertFalse(vm.hasChanges())

        vm.onRoomTypeChange("湖景双床房")
        assertTrue(vm.hasChanges())

        vm.save("c1")
        advanceUntilIdle()

        assertTrue(vm.state.value.saved)
        val (kind, id, data) = chinaRepo.patchCalls.single()
        assertEquals(ChinaTripExtKind.LODGING, kind)
        assertEquals("l1", id)
        val ext = assertIs<ChinaTripExtData.Lodging>(data)
        assertEquals("湖景双床房", ext.roomType)
        assertEquals("0877-8888888", ext.phone)
    }

    @Test
    fun `transportation continues uploading images and attachments when trip_ext patch fails`() = runTest(dispatcher) {
        val transportRepo = FakeTransportRepo()
        val chinaRepo = FakeChinaExtRepo().apply { failPatch = true }
        val uploadedImages = mutableListOf<Triple<String, String, String>>()
        val uploadedAttachments = mutableListOf<Triple<String, String, String>>()
        val imagesRepo = object : ImagesRepositoryStub() {
            override suspend fun uploadImage(
                contentType: String,
                objectId: String,
                imageBytes: ByteArray,
                fileName: String,
            ): Either<ApiResponse, ContentImage?> {
                uploadedImages += Triple(contentType, objectId, fileName)
                return Either.Right(ContentImage(id = "img-1", image = "https://example.test/$fileName", user = "u1"))
            }
        }
        val fakeNetwork = object : AdventureLogNetworkStub() {
            override suspend fun uploadAttachment(
                contentType: String,
                objectId: String,
                bytes: ByteArray,
                fileName: String,
            ) {
                uploadedAttachments += Triple(contentType, objectId, fileName)
            }
        }
        val fakeBytesProvider = object : ImageBytesProvider {
            override suspend fun getImageBytes(uri: String): ByteArray? = byteArrayOf(1, 2, 3)
            override fun getFileName(uri: String): String = "ticket-photo.jpg"
            override suspend fun downloadImageFromUrl(url: String): ByteArray? = null
        }

        val vm = AddEditTransportationViewModel(
            createTransportationUseCase = CreateTransportationUseCase(transportRepo),
            updateTransportationUseCase = UpdateTransportationUseCase(transportRepo),
            getTransportationUseCase = GetTransportationUseCase(transportRepo),
            searchLocationsUseCase = SearchLocationsUseCase(object : GeocodeRepositoryStub() {}),
            getCollectionDetailUseCase = GetCollectionDetailUseCase(FakeCollectionsForExt()),
            collectionId = "c1",
            chinaRepository = chinaRepo,
            networkOverride = fakeNetwork,
            uploadImageUseCaseOverride = UploadImageUseCase(imagesRepo),
            imageBytesProviderOverride = fakeBytesProvider,
        )
        advanceUntilIdle()

        vm.changeFiles(
            listOf(
                PendingTransportationFile(
                    uri = "content://doc/boarding.pdf",
                    name = "boarding.pdf",
                    read = { byteArrayOf(9, 8, 7) },
                )
            )
        )
        val form = TransportationFormData(
            name = "北京南 → 上海虹桥",
            type = "train",
            flightNumber = "G79",
            images = listOf(ImageFormData(uri = "content://img/ticket.jpg", type = ImageType.LOCAL_FILE)),
        ).withChinaMode(ChinaTransportModeOption.HIGH_SPEED_RAIL)

        vm.saveTransportation(form)
        advanceUntilIdle()

        assertEquals(1, transportRepo.createCalls)
        assertEquals(0, transportRepo.updateCalls)
        assertEquals(1, chinaRepo.patchCalls.size)
        assertEquals(listOf(Triple("transportation", "tr-created", "ticket-photo.jpg")), uploadedImages)
        assertEquals(listOf(Triple("transportation", "tr-created", "boarding.pdf")), uploadedAttachments)
        assertTrue(vm.uiState.value.files.isEmpty())
        assertFalse(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.isSaved)
        assertEquals(
            "交通主体与媒体已保存，但国内扩展信息未同步，请重试。",
            vm.uiState.value.errorMessage,
        )

        // Retry after server recovers: updates existing savedId without re-creating or re-uploading media.
        chinaRepo.failPatch = false
        vm.saveTransportation(form)
        advanceUntilIdle()

        assertEquals(1, transportRepo.createCalls)
        assertEquals(1, transportRepo.updateCalls)
        assertEquals(1, uploadedImages.size)
        assertEquals(1, uploadedAttachments.size)
        assertTrue(vm.uiState.value.isSaved)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `transportation merges ext and media failure messages when both fail`() = runTest(dispatcher) {
        val transportRepo = FakeTransportRepo()
        val chinaRepo = FakeChinaExtRepo().apply { failPatch = true }
        var imageUploadAttempts = 0
        var attachmentUploadAttempts = 0
        val imagesRepo = object : ImagesRepositoryStub() {
            override suspend fun uploadImage(
                contentType: String,
                objectId: String,
                imageBytes: ByteArray,
                fileName: String,
            ): Either<ApiResponse, ContentImage?> {
                imageUploadAttempts++
                return Either.Left(ApiResponse.IOException)
            }
        }
        val fakeNetwork = object : AdventureLogNetworkStub() {
            override suspend fun uploadAttachment(
                contentType: String,
                objectId: String,
                bytes: ByteArray,
                fileName: String,
            ) {
                attachmentUploadAttempts++
                throw RuntimeException("network timeout")
            }
        }
        val fakeBytesProvider = object : ImageBytesProvider {
            override suspend fun getImageBytes(uri: String): ByteArray? = byteArrayOf(1, 2, 3)
            override fun getFileName(uri: String): String = "ticket-photo.jpg"
            override suspend fun downloadImageFromUrl(url: String): ByteArray? = null
        }

        val vm = AddEditTransportationViewModel(
            createTransportationUseCase = CreateTransportationUseCase(transportRepo),
            updateTransportationUseCase = UpdateTransportationUseCase(transportRepo),
            getTransportationUseCase = GetTransportationUseCase(transportRepo),
            searchLocationsUseCase = SearchLocationsUseCase(object : GeocodeRepositoryStub() {}),
            getCollectionDetailUseCase = GetCollectionDetailUseCase(FakeCollectionsForExt()),
            collectionId = "c1",
            chinaRepository = chinaRepo,
            networkOverride = fakeNetwork,
            uploadImageUseCaseOverride = UploadImageUseCase(imagesRepo),
            imageBytesProviderOverride = fakeBytesProvider,
        )
        advanceUntilIdle()

        vm.changeFiles(
            listOf(
                PendingTransportationFile(
                    uri = "content://doc/boarding.pdf",
                    name = "boarding.pdf",
                    read = { byteArrayOf(9, 8, 7) },
                )
            )
        )
        val form = TransportationFormData(
            name = "北京南 → 上海虹桥",
            type = "train",
            flightNumber = "G79",
            images = listOf(ImageFormData(uri = "content://img/ticket.jpg", type = ImageType.LOCAL_FILE)),
        ).withChinaMode(ChinaTransportModeOption.HIGH_SPEED_RAIL)

        vm.saveTransportation(form)
        advanceUntilIdle()

        assertEquals(1, imageUploadAttempts)
        assertEquals(1, attachmentUploadAttempts)
        assertEquals(1, vm.uiState.value.files.size)
        assertFalse(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.isSaved)
        assertEquals(
            "交通主体已保存，但国内扩展信息未同步，且有 1 张图片、1 个附件 上传失败。请检查文件和网络后重试。",
            vm.uiState.value.errorMessage,
        )
    }
}
