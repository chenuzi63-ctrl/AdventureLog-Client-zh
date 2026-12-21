package com.desarrollodroide.adventurelog.core.network.ktor

import com.desarrollodroide.adventurelog.core.network.di.apiJson
import com.desarrollodroide.adventurelog.core.network.ktor.api.KtorCategoryApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SuccessfulWriteDecodeErrorTest {

    @Test
    fun `a successful write with an invalid DTO is marked as possibly persisted`() = runTest {
        val client = HttpClient(MockEngine {
            respond(
                content = """{"unexpected":true}""",
                status = HttpStatusCode.Created,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }) {
            install(ContentNegotiation) { json(apiJson) }
        }
        val api = KtorCategoryApi(
            client,
            sessionProvider = { SessionInfo("https://qa.test", "session-token") },
        )

        val error = assertFailsWith<HttpException> {
            api.createCategory(name = "food", displayName = "Food", icon = null)
        }

        assertEquals(201, error.code)
        assertTrue(error.isDecodeErrorAfterSuccess)
    }
}
