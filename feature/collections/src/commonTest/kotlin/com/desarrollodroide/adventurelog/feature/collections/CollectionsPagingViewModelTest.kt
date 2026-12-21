package com.desarrollodroide.adventurelog.feature.collections

import app.cash.paging.PagingData
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.usecase.ArchiveCollectionUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteCollectionUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DuplicateCollectionUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ExportCollectionUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetAllCollectionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetArchivedCollectionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionInvitesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionsPagingUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetSharedCollectionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ObserveCollectionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.RespondToCollectionInviteUseCase
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionSortOptions
import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.core.model.TripStatus
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.core.testing.CollectionsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.SharingRepositoryStub
import com.desarrollodroide.adventurelog.feature.collections.model.CollectionSortField
import com.desarrollodroide.adventurelog.feature.collections.model.sortedWith
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.CollectionsViewModel
import com.desarrollodroide.adventurelog.feature.ui.util.PlatformFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CollectionsPagingViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private class Repo : CollectionsRepositoryStub() {
        var pagingCalls = 0
        override fun getCollectionsPagingData(
            sortField: String?,
            sortDirection: String?,
        ): Flow<PagingData<UltraSlimCollection>> {
            pagingCalls++
            return flowOf(PagingData.from(emptyList()))
        }

        override suspend fun getAllCollections(forceRefresh: Boolean): Either<ApiResponse, List<UltraSlimCollection>> =
            Either.Right(emptyList())

        override suspend fun getInvites() = Either.Right(emptyList<com.desarrollodroide.adventurelog.core.model.CollectionInvite>())
    }

    private object NoFiles : PlatformFiles {
        override suspend fun open(bytes: ByteArray, fileName: String) = false
        override suspend fun share(bytes: ByteArray, fileName: String) = false
        override suspend fun delete() = Unit
    }

    private fun viewModel(repo: Repo) = CollectionsViewModel(
        getCollectionsPagingUseCase = GetCollectionsPagingUseCase(repo),
        getAllCollectionsUseCase = GetAllCollectionsUseCase(repo),
        deleteCollectionUseCase = DeleteCollectionUseCase(repo),
        observeCollectionsUseCase = ObserveCollectionsUseCase(repo),
        duplicateCollectionUseCase = DuplicateCollectionUseCase(repo),
        archiveCollectionUseCase = ArchiveCollectionUseCase(repo),
        exportCollectionUseCase = ExportCollectionUseCase(repo),
        platformFiles = NoFiles,
        getArchivedCollectionsUseCase = GetArchivedCollectionsUseCase(repo),
        getSharedCollectionsUseCase = GetSharedCollectionsUseCase(repo),
        getCollectionInvitesUseCase = GetCollectionInvitesUseCase(repo),
        respondToCollectionInviteUseCase = RespondToCollectionInviteUseCase(repo),
        sharingRepository = object : SharingRepositoryStub() {},
    )

    @Test
    fun searchStatusAndSortChangesReuseTheSamePager() = runTest(dispatcher) {
        val repo = Repo()
        val vm = viewModel(repo)
        backgroundScope.launch { vm.collectionsPagingData.collect {} }
        advanceUntilIdle()
        assertEquals(1, repo.pagingCalls)

        vm.onSearchQueryChange("玉")
        vm.onSearchQueryChange("玉溪")
        vm.onStatusFilterChanged(TripStatus.UPCOMING)
        vm.onSortOptionsChanged(
            CollectionSortOptions(
                sortField = CollectionSortField.NAME,
                sortDirection = SortDirection.ASCENDING,
            )
        )
        advanceUntilIdle()

        assertEquals(1, repo.pagingCalls, "local filters created another Pager")
    }

    @Test
    fun loadedCollectionsAreSortedLocally() {
        val collections = listOf(trip("b", "Beta", "2026-12-02"), trip("a", "alpha", "2026-12-01"))

        assertEquals(
            listOf("alpha", "Beta"),
            collections.sortedWith(
                CollectionSortOptions(
                    sortField = CollectionSortField.NAME,
                    sortDirection = SortDirection.ASCENDING,
                )
            ).map { it.name },
        )
        assertEquals(
            listOf("Beta", "alpha"),
            collections.sortedWith(
                CollectionSortOptions(
                    sortField = CollectionSortField.UPDATED_AT,
                    sortDirection = SortDirection.DESCENDING,
                )
            ).map { it.name },
        )
    }

    private fun trip(id: String, name: String, updatedAt: String) = UltraSlimCollection(
        id = id,
        name = name,
        description = "",
        isPublic = false,
        isArchived = false,
        createdAt = "",
        updatedAt = updatedAt,
        startDate = null,
        endDate = null,
        adventureCount = 0,
        featuredImage = null,
        link = null,
    )
}
