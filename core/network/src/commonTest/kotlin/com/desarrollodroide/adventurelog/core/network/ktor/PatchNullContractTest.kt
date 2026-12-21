package com.desarrollodroide.adventurelog.core.network.ktor

import com.desarrollodroide.adventurelog.core.model.VisitFormData
import com.desarrollodroide.adventurelog.core.network.di.apiJson
import com.desarrollodroide.adventurelog.core.network.ktor.api.KtorChecklistApi
import com.desarrollodroide.adventurelog.core.network.ktor.api.KtorLodgingApi
import com.desarrollodroide.adventurelog.core.network.ktor.api.KtorNoteApi
import com.desarrollodroide.adventurelog.core.network.ktor.api.KtorTransportationApi
import com.desarrollodroide.adventurelog.core.network.ktor.api.KtorVisitApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Verifies the actual request bodies emitted by every clearable nested edit API. */
class PatchNullContractTest {

    private class Harness(responseBody: String) {
        var sent = ""
        val client = HttpClient(MockEngine { request ->
            sent = request.body.toByteArray().decodeToString()
            respond(
                content = responseBody,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }) {
            install(ContentNegotiation) { json(apiJson) }
        }
        val sessionProvider: () -> SessionInfo = {
            SessionInfo("https://qa.test", "session-token")
        }

        fun body(): JsonObject = apiJson.parseToJsonElement(sent).jsonObject
    }

    @Test
    fun `lodging PATCH explicitly clears nullable booking fields`() = runTest {
        val harness = Harness(lodgingResponse)
        KtorLodgingApi(harness.client, harness.sessionProvider).updateLodging(
            lodgingId = "l1",
            name = "Hotel",
            type = "hotel",
            description = "",
            checkIn = null,
            checkOut = " ",
            timezone = null,
            reservationNumber = "",
            price = null,
            priceCurrency = null,
            link = "",
            location = "",
            isPublic = false,
        )

        harness.body().assertCleared(
            "check_in",
            "check_out",
            "timezone",
            "price",
            "price_currency",
        )
    }

    @Test
    fun `lodging POST keeps unset optional fields sparse`() = runTest {
        val harness = Harness(lodgingResponse)
        KtorLodgingApi(harness.client, harness.sessionProvider).createLodging(
            name = "Hotel",
            type = "hotel",
            description = "",
            checkIn = null,
            checkOut = null,
            timezone = null,
            reservationNumber = "",
            price = null,
            priceCurrency = null,
            link = "",
            location = "",
            isPublic = false,
            collectionId = "c1",
        )

        val body = harness.body()
        listOf("check_in", "check_out", "timezone", "price", "price_currency").forEach {
            assertFalse(it in body, "POST must omit unset $it: $body")
        }
    }

    @Test
    fun `transportation PATCH explicitly clears route dates coordinates rating and distance`() = runTest {
        val harness = Harness(transportationResponse)
        KtorTransportationApi(harness.client, harness.sessionProvider).updateTransportation(
            transportationId = "t1",
            name = "Train",
            type = "train",
            description = "",
            rating = 0.0,
            link = "",
            fromLocation = "",
            toLocation = "",
            departureDate = "",
            arrivalDate = "",
            departureTimezone = "",
            arrivalTimezone = "",
            flightNumber = "",
            distance = "",
            originLatitude = null,
            originLongitude = null,
            destinationLatitude = null,
            destinationLongitude = null,
            isPublic = false,
            images = emptyList(),
            attachments = emptyList(),
            collectionId = null,
        )

        harness.body().assertCleared(
            "rating",
            "date",
            "end_date",
            "start_timezone",
            "end_timezone",
            "origin_latitude",
            "origin_longitude",
            "destination_latitude",
            "destination_longitude",
            "distance",
        )
    }

    @Test
    fun `note PATCH explicitly clears its date`() = runTest {
        val harness = Harness(noteResponse)
        KtorNoteApi(harness.client, harness.sessionProvider).updateNote(
            noteId = "n1",
            name = "Note",
            content = "",
            date = null,
            isPublic = false,
        )

        harness.body().assertCleared("date")
    }

    @Test
    fun `checklist PATCH explicitly clears its date`() = runTest {
        val harness = Harness(checklistResponse)
        KtorChecklistApi(harness.client, harness.sessionProvider).updateChecklist(
            checklistId = "c1",
            name = "Packing",
            items = emptyList(),
            date = null,
            isPublic = false,
        )

        harness.body().assertCleared("date")
    }

    @Test
    fun `visit PATCH explicitly clears blank schedule and notes`() = runTest {
        val harness = Harness(visitResponse)
        KtorVisitApi(harness.client, harness.sessionProvider, apiJson).updateVisit(
            visitId = "v1",
            locationId = "p1",
            visit = VisitFormData(
                startDate = "",
                endDate = null,
                timezone = "",
                notes = "",
            ),
        )

        harness.body().assertCleared("start_date", "end_date", "timezone", "notes")
    }

    private fun JsonObject.assertCleared(vararg fields: String) {
        fields.forEach { field ->
            assertEquals(JsonNull, this[field], "$field was not explicitly cleared: $this")
        }
    }

    private companion object {
        const val lodgingResponse = """{"id":"l1","user":"u1","name":"Hotel","created_at":"2026-01-01T00:00:00Z","updated_at":"2026-01-01T00:00:00Z"}"""
        const val transportationResponse = """{"id":"t1","user":"u1","type":"train","name":"Train","created_at":"2026-01-01T00:00:00Z","updated_at":"2026-01-01T00:00:00Z"}"""
        const val noteResponse = """{"id":"n1","user":"u1","name":"Note","created_at":"2026-01-01T00:00:00Z","updated_at":"2026-01-01T00:00:00Z"}"""
        const val checklistResponse = """{"id":"c1","user":"u1","name":"Packing","created_at":"2026-01-01T00:00:00Z","updated_at":"2026-01-01T00:00:00Z","items":[]}"""
        const val visitResponse = """{"id":"v1","location":"p1","created_at":"2026-01-01T00:00:00Z","updated_at":"2026-01-01T00:00:00Z"}"""
    }
}
