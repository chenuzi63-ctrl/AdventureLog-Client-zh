package com.desarrollodroide.adventurelog.core.data

import com.desarrollodroide.adventurelog.core.testing.AdventureLogNetworkStub
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFailsWith

class CancellationPropagationTest {

    private class CancelledServer : AdventureLogNetworkStub() {
        override suspend fun deleteAdventure(adventureId: String) = throw CancellationException("cancel location")
        override suspend fun deleteCollection(collectionId: String) = throw CancellationException("cancel collection")
        override suspend fun deleteCategory(categoryId: String) = throw CancellationException("cancel category")
        override suspend fun deleteTransportation(transportationId: String) =
            throw CancellationException("cancel transportation")
    }

    @Test
    fun `crud repositories rethrow cancellation instead of converting it to a failure`() = runTest {
        val server = CancelledServer()

        assertFailsWith<CancellationException> { AdventuresRepositoryImpl(server).deleteLocation("p1") }
        assertFailsWith<CancellationException> { CollectionsRepositoryImpl(server).deleteCollection("c1") }
        assertFailsWith<CancellationException> { CategoriesRepositoryImpl(server).deleteCategory("cat1") }
        assertFailsWith<CancellationException> { TransportationRepositoryImpl(server).deleteTransportation("t1") }
    }
}
