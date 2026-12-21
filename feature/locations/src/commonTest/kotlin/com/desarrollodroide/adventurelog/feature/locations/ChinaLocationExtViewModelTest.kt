package com.desarrollodroide.adventurelog.feature.locations

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateCategoryUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCategoriesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ReverseGeocodeUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SearchLocationsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationImagesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationTrailsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationVisitsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UpdateLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UploadImageUseCase
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.VisitFormData
import com.desarrollodroide.adventurelog.core.testing.CategoriesRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.FakeUserRepository
import com.desarrollodroide.adventurelog.core.testing.GeocodeRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.ImagesRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.LocationsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.TrailsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.VisitsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.testCategory
import com.desarrollodroide.adventurelog.core.testing.testLocation
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.locationFormOf
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.AddEditAdventureViewModel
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

class ChinaLocationExtViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeScenicChinaRepo : ChinaRepositoryStub() {
        var storedExt: ChinaTripExtData.Location = ChinaTripExtData.Location(
            reservationRequired = true,
            reservationPlatform = "故宫博物院微信小程序",
            reservationTime = "2026-12-26T09:00:00+08:00",
            openingHours = "08:30-17:00（周一闭馆）",
            ticketPriceNote = "旺季 60 元",
        )
        val patches = mutableListOf<Pair<String, ChinaTripExtData>>()

        override suspend fun getTripExt(kind: ChinaTripExtKind, id: String): Either<ApiResponse, ChinaTripExt> =
            Either.Right(ChinaTripExt(id = id, kind = kind, data = storedExt))

        override suspend fun patchTripExt(
            kind: ChinaTripExtKind,
            id: String,
            data: ChinaTripExtData,
        ): Either<ApiResponse, ChinaTripExt> {
            patches += id to data
            return Either.Right(ChinaTripExt(id = id, kind = kind, data = data))
        }
    }

    private class FakeLocationsRepo : LocationsRepositoryStub() {
        override suspend fun fetchLocation(objectId: String): Either<ApiResponse, Location> =
            Either.Right(testLocation("故宫博物院", id = objectId))

        override suspend fun updateLocation(
            adventureId: String,
            name: String,
            description: String,
            category: Category?,
            rating: Double,
            link: String,
            location: String,
            latitude: String?,
            longitude: String?,
            isPublic: Boolean,
            tags: List<String>,
            collections: List<String>?,
            visits: List<VisitFormData>,
            price: Double?,
            priceCurrency: String?,
        ): Either<ApiResponse, Location> = Either.Right(testLocation(name, id = adventureId))
    }

    @Test
    fun `scenic location loads china_ext and clears progressive reservation fields when reservationRequired turned off`() = runTest(dispatcher) {
        val locRepo = FakeLocationsRepo()
        val chinaRepo = FakeScenicChinaRepo()
        val catsRepo = object : CategoriesRepositoryStub() {
            override suspend fun getCategories(): Either<ApiResponse, List<Category>> =
                Either.Right(listOf(testCategory("景区")))
        }
        val vm = AddEditAdventureViewModel(
            createLocationUseCase = CreateLocationUseCase(locRepo, object : com.desarrollodroide.adventurelog.core.testing.CollectionsRepositoryStub() {}),
            updateLocationUseCase = UpdateLocationUseCase(locRepo),
            getLocationUseCase = GetLocationUseCase(locRepo),
            getCategoriesUseCase = GetCategoriesUseCase(catsRepo),
            searchLocationsUseCase = SearchLocationsUseCase(object : GeocodeRepositoryStub() {}),
            reverseGeocodeUseCase = ReverseGeocodeUseCase(object : GeocodeRepositoryStub() {}),
            createCategoryUseCase = CreateCategoryUseCase(catsRepo),
            uploadImageUseCase = UploadImageUseCase(object : ImagesRepositoryStub() {}),
            syncLocationVisitsUseCase = SyncLocationVisitsUseCase(object : VisitsRepositoryStub() {}),
            syncLocationTrailsUseCase = SyncLocationTrailsUseCase(object : TrailsRepositoryStub() {}),
            syncLocationImagesUseCase = SyncLocationImagesUseCase(object : ImagesRepositoryStub() {}),
            imageBytesProvider = object : ImageBytesProvider {
                override suspend fun getImageBytes(uri: String): ByteArray? = null
                override fun getFileName(uri: String): String = uri
                override suspend fun downloadImageFromUrl(url: String): ByteArray? = null
            },
            userRepository = FakeUserRepository(),
            adventureId = "loc-palace",
            chinaRepository = chinaRepo,
        )
        advanceUntilIdle()

        val form = locationFormOf(
            vm.uiState.value.existingLocation,
            vm.defaultCurrency,
            vm.uiState.value.existingLocationExt,
        )
        assertTrue(form.reservationRequired)
        assertEquals("故宫博物院微信小程序", form.reservationPlatform)
        assertEquals("2026-12-26T09:00", form.reservationTime)
        assertEquals("08:30-17:00（周一闭馆）", form.openingHours)
        assertEquals("旺季 60 元", form.ticketPriceNote)

        // 关闭「需要提前预约」：渐进隐藏的预约平台清空、预约时间置 null，开放时间与门票备注保留
        val updatedForm = form.copy(
            reservationRequired = false,
            ticketPriceNote = "免费开放，无需预约",
        )
        vm.saveLocation(updatedForm)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isSaved)
        val (patchedId, patchedData) = chinaRepo.patches.single()
        assertEquals("loc-palace", patchedId)
        val ext = assertIs<ChinaTripExtData.Location>(patchedData)
        assertFalse(ext.reservationRequired == true)
        assertEquals("", ext.reservationPlatform)
        assertNull(ext.reservationTime)
        assertEquals("08:30-17:00（周一闭馆）", ext.openingHours)
        assertEquals("免费开放，无需预约", ext.ticketPriceNote)
    }
}
