package com.desarrollodroide.adventurelog.core.network.ktor

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class LocationDeleteErrorTest {

    private fun network(body: String, contentType: String = "application/json") = KtorAdventureLogNetwork(
        HttpClient(MockEngine {
            respond(
                content = body,
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, contentType),
            )
        }),
    ).apply {
        initializeFromSession(serverUrl = "https://qa.test", sessionToken = "session-token")
    }

    @Test
    fun `delete keeps the HTTP status and a safe truncated JSON detail`() = runTest {
        val longReason = "地点仍被行程引用。".repeat(40)
        val error = assertFailsWith<HttpException> {
            network("""{"detail":"$longReason"}""").deleteAdventure("p1")
        }

        assertEquals(500, error.code)
        assertEquals(longReason.take(240), error.detail)
        assertEquals(240, error.detail?.length)
        assertFalse(error.message.contains(longReason), "The full response body must not be copied into the exception")
    }

    @Test
    fun `delete discards HTML error pages instead of showing them`() = runTest {
        val html = "<html><body>secret gateway failure</body></html>"
        val error = assertFailsWith<HttpException> {
            network(html, contentType = "text/html").deleteAdventure("p1")
        }

        assertEquals(500, error.code)
        assertNull(error.detail)
        assertFalse(error.message.contains("secret gateway failure"))
        assertEquals("Failed to delete location with HTTP 500", error.message)
    }

    @Test
    fun `delete ignores non-string or markup detail values`() = runTest {
        assertNull(
            assertFailsWith<HttpException> {
                network("""{"detail":["not","text"]}""").deleteAdventure("p1")
            }.detail,
        )
        assertNull(
            assertFailsWith<HttpException> {
                network("""{"detail":"<b>not safe</b>"}""").deleteAdventure("p1")
            }.detail,
        )
    }
}
