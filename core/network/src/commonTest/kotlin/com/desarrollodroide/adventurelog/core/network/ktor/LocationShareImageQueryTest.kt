package com.desarrollodroide.adventurelog.core.network.ktor

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LocationShareImageQueryTest {

    @Test
    fun `getShareImage maps qr flag to query parameter`() = runTest {
        val capturedUrls = mutableListOf<String>()
        val network = KtorAdventureLogNetwork(
            HttpClient(
                MockEngine { request ->
                    if (!request.url.encodedPath.contains("/share-image/")) {
                        return@MockEngine respond(
                            content = "",
                            status = HttpStatusCode.NotFound,
                        )
                    }
                    capturedUrls += request.url.toString()
                    respond(
                        content = byteArrayOf(1, 2, 3),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Image.PNG.toString()),
                    )
                }
            )
        ).apply {
            initializeFromSession(serverUrl = "https://qa.test", sessionToken = "session-token")
        }

        network.getShareImage(locationId = "loc-1", aspect = "square", qr = null)
        network.getShareImage(locationId = "loc-1", aspect = "square", qr = false)
        network.getShareImage(locationId = "loc-1", aspect = "square", qr = true)

        assertEquals(
            listOf(
                "https://qa.test/api/locations/loc-1/share-image/square/",
                "https://qa.test/api/locations/loc-1/share-image/square/?qr=0",
                "https://qa.test/api/locations/loc-1/share-image/square/?qr=1",
            ),
            capturedUrls,
        )
    }
}
