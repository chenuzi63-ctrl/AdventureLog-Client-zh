package com.desarrollodroide.adventurelog.core.network.ktor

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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchLocationsPagingTest {

    private fun searchResponseJson(ids: List<String>, total: Int? = null): String {
        val hits = ids.joinToString(",") { id ->
            """{"id":"$id","type":"location","title":"Place $id"}"""
        }
        val totalField = if (total != null) """"count":$total,""" else ""
        return """{"query":"place",$totalField"results":[$hits]}"""
    }

    private fun locationJson(id: String): String =
        """{"id":"$id","name":"Place $id","created_at":"2026-12-09T00:00:00Z","updated_at":"2026-12-09T00:00:00Z","user":{"uuid":"u1","username":"jdoe"}}"""

    private fun network(
        searchPayload: (pageOffset: Int) -> String,
        failingDetailIds: Set<String> = emptySet(),
    ): KtorAdventureLogNetwork = KtorAdventureLogNetwork(
        HttpClient(MockEngine { request ->
            val path = request.url.encodedPath
            when {
                path == "/api/server-info/" -> respond(
                    """{"version":"v0.14.0","capabilities":["mobile_auth_v1"]}""",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
                path == "/api/search/" -> {
                    val offset = request.url.parameters["offset"]?.toIntOrNull() ?: 0
                    respond(
                        searchPayload(offset),
                        HttpStatusCode.OK,
                        headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
                path.startsWith("/api/locations/") -> {
                    val id = path.removePrefix("/api/locations/").trimEnd('/')
                    if (id in failingDetailIds) {
                        respond(
                            """{"detail":"Not found."}""",
                            HttpStatusCode.NotFound,
                            headersOf(HttpHeaders.ContentType, "application/json"),
                        )
                    } else {
                        respond(
                            locationJson(id),
                            HttpStatusCode.OK,
                            headersOf(HttpHeaders.ContentType, "application/json"),
                        )
                    }
                }
                else -> error("Unexpected request: $path")
            }
        }) {
            install(ContentNegotiation) { json(defaultJson) }
        }
    ).apply {
        initializeFromSession(serverUrl = "https://qa.test", sessionToken = "session-token")
    }

    @Test
    fun `search preserves raw hit count and hasMore when a detail request fails`() = runTest {
        val allIds = (0 until 16).map { "p$it" }
        val api = network(
            searchPayload = { offset -> searchResponseJson(allIds.drop(offset).take(15), total = 16) },
            failingDetailIds = setOf("p3"),
        )

        val firstPage = api.getAdventuresFiltered(page = 1, pageSize = 15, searchQuery = "place")
        assertEquals(14, firstPage.items.size)
        assertEquals(15, firstPage.rawHitCount)
        assertEquals(true, firstPage.hasMore)

        val secondPage = api.getAdventuresFiltered(page = 2, pageSize = 15, searchQuery = "place")
        assertEquals(listOf("p15"), secondPage.items.map { it.id })
        assertEquals(1, secondPage.rawHitCount)
        assertEquals(false, secondPage.hasMore)
    }

    @Test
    fun `search reports hasMore false at exact total boundary even when a detail fails`() = runTest {
        val ids = (0 until 15).map { "p$it" }
        val api = network(
            searchPayload = { searchResponseJson(ids, total = 15) },
            failingDetailIds = setOf("p4"),
        )

        val page = api.getAdventuresFiltered(page = 1, pageSize = 15, searchQuery = "place")
        assertEquals(14, page.items.size)
        assertEquals(15, page.rawHitCount)
        assertFalse(page.hasMore == true)
    }

    @Test
    fun `search falls back to raw ids size when server omits total`() = runTest {
        val ids = (0 until 15).map { "p$it" }
        val api = network(
            searchPayload = { searchResponseJson(ids, total = null) },
            failingDetailIds = setOf("p1", "p2"),
        )

        val page = api.getAdventuresFiltered(page = 1, pageSize = 15, searchQuery = "place")
        assertEquals(13, page.items.size)
        assertEquals(15, page.rawHitCount)
        assertTrue(page.hasMore == true)
    }

    @Test
    fun `search reports hasMore false when page has no hits even if total is positive`() = runTest {
        val api = network(
            searchPayload = { searchResponseJson(emptyList(), total = 20) },
        )

        val page = api.getAdventuresFiltered(page = 2, pageSize = 15, searchQuery = "place")
        assertTrue(page.items.isEmpty())
        assertEquals(0, page.rawHitCount)
        assertEquals(false, page.hasMore)
    }
}
