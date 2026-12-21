package com.desarrollodroide.adventurelog.core.data

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteLocationUseCase
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.testing.AdventureLogNetworkStub
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A 403 is the server refusing one record, not the session.
 *
 * Measured with a collection shared from one account to another: the guest deleting the owner's
 * place got "Session expired. Please log in again." on a perfectly good session, because every
 * repository answered 401 and 403 alike.
 */
class RefusalIsNotASessionTest {

    private class Server(
        private val status: Int,
        private val detail: String? = null,
    ) : AdventureLogNetworkStub() {
        override suspend fun deleteAdventure(adventureId: String) {
            throw HttpException(status, "HTTP $status", detail)
        }
        override suspend fun getAdventures(page: Int, pageSize: Int) = throw HttpException(status, "refused")
    }

    @Test
    fun `deleting a place that belongs to someone else is refused as that and not as a session`() = runTest {
        val repository = AdventuresRepositoryImpl(Server(403))

        assertEquals(Either.Left(ApiResponse.Forbidden), repository.deleteLocation("owner-place"))
        assertEquals(
            Either.Left("该地点属于其他用户，你无法删除。"),
            DeleteLocationUseCase(repository)("owner-place")
        )
    }

    @Test
    fun `a session the server no longer accepts still says so`() = runTest {
        val repository = AdventuresRepositoryImpl(Server(401))

        assertEquals(Either.Left(ApiResponse.InvalidCredentials), repository.deleteLocation("any"))
        assertEquals(Either.Left("登录状态已过期，请重新登录。"), DeleteLocationUseCase(repository)("any"))
    }

    @Test
    fun `delete diagnostics retain the status and server reason in Chinese`() = runTest {
        val repository = AdventuresRepositoryImpl(Server(500, "地点仍被行程引用"))

        assertEquals(
            Either.Left(ApiResponse.HttpError.WithDetails(500, "地点仍被行程引用")),
            repository.deleteLocation("p1"),
        )
        assertEquals(
            Either.Left("删除失败（HTTP 500）：地点仍被行程引用"),
            DeleteLocationUseCase(repository)("p1"),
        )
    }

    @Test
    fun `delete diagnostics retain the HTTP status when no safe detail exists`() = runTest {
        val repository = AdventuresRepositoryImpl(Server(503))

        assertEquals(
            Either.Left(ApiResponse.HttpError.WithDetails(503)),
            repository.deleteLocation("p1"),
        )
        assertEquals(
            Either.Left("删除失败（HTTP 503），请稍后重试。"),
            DeleteLocationUseCase(repository)("p1"),
        )
    }

    @Test
    fun theMapsListOfPlacesTellsARefusalFromAnEndedSession() = runTest {
        // Written as a separate "403 ->" line, this one was missed when 401 and 403 were first
        // told apart (found in the QA 06 round).
        assertEquals(Either.Left(ApiResponse.Forbidden), AdventuresRepositoryImpl(Server(403)).getAllLocations())
        assertEquals(Either.Left(ApiResponse.InvalidCredentials), AdventuresRepositoryImpl(Server(401)).getAllLocations())
    }

}
