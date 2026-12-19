package com.desarrollodroide.adventurelog.feature.detail

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.usecase.GetLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetShareImageUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ObserveCollectionsUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaTripExt
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.CollectionsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.LocationsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.testLocation
import com.desarrollodroide.adventurelog.feature.detail.domain.FileHandoff
import com.desarrollodroide.adventurelog.feature.detail.domain.Handoff
import com.desarrollodroide.adventurelog.feature.detail.viewmodel.AdventureDetailViewModel
import com.desarrollodroide.adventurelog.feature.detail.viewmodel.LocationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ChinaAdventureDetailExtTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private object NoopHandoff : FileHandoff {
        override suspend fun open(url: String, fileName: String): Handoff = Handoff.DONE
        override suspend fun share(bytes: ByteArray, fileName: String): Handoff = Handoff.DONE
    }

    private class EmptyCollections : CollectionsRepositoryStub() {
        override val collectionsFlow: StateFlow<List<UltraSlimCollection>> = MutableStateFlow(emptyList())
    }

    private class SingleLocationRepo(private val place: Location) : LocationsRepositoryStub() {
        override suspend fun fetchLocation(objectId: String): Either<ApiResponse, Location> = Either.Right(place)
    }

    @Test
    fun `detail viewModel loads scenic locationExt and degrades cleanly when empty or failing`() = runTest(dispatcher) {
        val place = testLocation("颐和园", id = "loc-summer")
        var extResult: Either<ApiResponse, ChinaTripExt> = Either.Right(
            ChinaTripExt(
                id = "loc-summer",
                kind = ChinaTripExtKind.LOCATION,
                data = ChinaTripExtData.Location(
                    reservationRequired = true,
                    reservationPlatform = "畅游公园小程序",
                    openingHours = "06:00-20:00",
                ),
            )
        )
        val chinaRepo = object : ChinaRepositoryStub() {
            override suspend fun getTripExt(kind: ChinaTripExtKind, id: String): Either<ApiResponse, ChinaTripExt> =
                extResult
        }

        val vm = AdventureDetailViewModel(
            getLocationUseCase = GetLocationUseCase(SingleLocationRepo(place)),
            fileHandoff = NoopHandoff,
            getShareImageUseCase = GetShareImageUseCase(SingleLocationRepo(place)),
            observeCollectionsUseCase = ObserveCollectionsUseCase(EmptyCollections()),
            chinaRepository = chinaRepo,
        )

        vm.loadLocation("loc-summer")
        advanceUntilIdle()

        assertIs<LocationState.Success>(vm.locationState.value)
        assertNotNull(vm.locationExt.value)
        assertEquals("畅游公园小程序", vm.locationExt.value?.reservationPlatform)

        // 历史地点无扩展或接口失败时独立降级，不影响主页面
        extResult = Either.Left(ApiResponse.HttpError)
        vm.loadLocation("loc-summer")
        advanceUntilIdle()

        assertIs<LocationState.Success>(vm.locationState.value)
        assertNull(vm.locationExt.value)
    }
}
