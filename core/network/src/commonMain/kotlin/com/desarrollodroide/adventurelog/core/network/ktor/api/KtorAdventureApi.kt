package com.desarrollodroide.adventurelog.core.network.ktor.api

import com.desarrollodroide.adventurelog.core.network.ktor.runNetworkCatching
import com.desarrollodroide.adventurelog.core.network.datasource.FilteredLocationsPage
import com.desarrollodroide.adventurelog.core.network.datasource.SEARCH_LOCATION_PAGE_LIMIT
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.network.api.AdventureApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.ktor.SessionInfo
import com.desarrollodroide.adventurelog.core.network.ktor.commonHeaders
import com.desarrollodroide.adventurelog.core.network.ktor.defaultJson
import com.desarrollodroide.adventurelog.core.network.ktor.decodeJsonOrThrow
import com.desarrollodroide.adventurelog.core.network.ktor.jsonParseError
import com.desarrollodroide.adventurelog.core.network.ktor.safeErrorDetail
import com.desarrollodroide.adventurelog.core.network.ktor.errorBodyForLog
import com.desarrollodroide.adventurelog.core.network.model.mappers.createAdventureRequest
import com.desarrollodroide.adventurelog.core.network.model.mappers.toVisitRequest
import com.desarrollodroide.adventurelog.core.network.model.request.LocationCollectionsRequest
import com.desarrollodroide.adventurelog.core.network.model.request.UpdateLocationRequest
import com.desarrollodroide.adventurelog.core.network.model.request.CategoryRequest
import com.desarrollodroide.adventurelog.core.network.model.response.LocationDTO
import com.desarrollodroide.adventurelog.core.network.model.response.LocationsDTO
import com.desarrollodroide.adventurelog.core.network.model.response.SearchResultsDTO
import com.desarrollodroide.adventurelog.core.network.utils.toCoordinateString
import com.desarrollodroide.adventurelog.core.model.VisitFormData
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.request.headers
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

import com.desarrollodroide.adventurelog.core.network.model.request.encodePatch
import com.desarrollodroide.adventurelog.core.network.model.request.patchDouble
import com.desarrollodroide.adventurelog.core.network.model.request.patchString
import kotlinx.serialization.json.encodeToJsonElement

internal class KtorAdventureApi(
    private val httpClient: HttpClient,
    private val sessionProvider: () -> SessionInfo,
    private val json: Json = defaultJson
) : AdventureApi {

    private val logger = Logger.withTag("KtorAdventureApi")

    override suspend fun getLocations(page: Int, pageSize: Int): List<LocationDTO> {
        val session = sessionProvider()
        val url = "${session.baseUrl}/api/locations/"

        logger.d { "🌐 API Request - GET $url?page=$page&page_size=$pageSize" }

        val response = httpClient.get(url) {
            parameter("page", page)
            parameter("page_size", pageSize)
            headers {
                commonHeaders(session.sessionToken)
            }
        }

        if (!response.status.isSuccess()) {
            throw HttpException(
                response.status.value,
                "Failed to fetch locations with status: ${response.status}"
            )
        }

        val responseText = response.body<String>()
        
        try {
            val adventuresResponse = json.decodeFromString<LocationsDTO>(responseText)

            logger.d { "📦 API Response - Fetched ${adventuresResponse.results?.size ?: 0} locations for page $page (requested pageSize: $pageSize)" }
            logger.d { "   Total count: ${adventuresResponse.count}" }

            return adventuresResponse.results ?: emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.jsonParseError("Locations JSON parse error", responseText, e)
            throw e
        }
    }

    override suspend fun getLocationsFiltered(
        page: Int,
        pageSize: Int,
        categoryIds: List<String>?,
        sortBy: String?,
        sortOrder: String?,
        isVisited: Boolean?,
        searchQuery: String?,
        includeCollections: Boolean
    ): FilteredLocationsPage {
        val session = sessionProvider()

        // If there's a search query, use the search endpoint
        if (!searchQuery.isNullOrBlank()) {
            return searchLocations(searchQuery, page, pageSize.coerceIn(1, SEARCH_LOCATION_PAGE_LIMIT))
        }

        // Otherwise use the filtered endpoint
        val url = "${session.baseUrl}/api/locations/filtered/"

        logger.d {
            "🌐 API Request - GET $url with filters: " +
                    "page=$page, pageSize=$pageSize, categories=$categoryIds, " +
                    "sortBy=$sortBy, sortOrder=$sortOrder, isVisited=$isVisited"
        }

        val response = httpClient.get(url) {
            parameter("page", page)
            parameter("page_size", pageSize)

            // Map parameters to match backend expectations
            // types parameter: backend expects comma-separated category names or "all"
            if (!categoryIds.isNullOrEmpty()) {
                parameter("types", categoryIds.joinToString(","))
            } else {
                parameter("types", "all")
            }

            // order_by and order_direction
            sortBy?.let { parameter("order_by", it) }
            sortOrder?.let { parameter("order_direction", it) }

            // is_visited parameter: backend expects "true", "false", or "all"
            when (isVisited) {
                true -> parameter("is_visited", "true")
                false -> parameter("is_visited", "false")
                null -> parameter("is_visited", "all")
            }

            // include_collections parameter
            parameter("include_collections", includeCollections.toString())

            headers {
                commonHeaders(session.sessionToken)
            }
        }

        logger.d { "Response status: ${response.status}" }

        if (!response.status.isSuccess()) {
            val errorBody = try {
                response.body<String>()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                "Unable to read error body"
            }
            logger.e {
                "Failed to fetch filtered locations: ${response.status}; ${errorBodyForLog(errorBody)}"
            }
            throw HttpException(
                response.status.value,
                "Failed to fetch filtered locations with status: ${response.status}",
                detail = safeErrorDetail(errorBody, json),
            )
        }

        val responseText = response.body<String>()
        
        try {
            val adventuresResponse = json.decodeFromString<LocationsDTO>(responseText)

            val results = adventuresResponse.results ?: emptyList()
            val hasMore = when {
                results.isEmpty() -> false
                adventuresResponse.next != null -> adventuresResponse.next.isNotBlank()
                adventuresResponse.count != null ->
                    (page - 1).coerceAtLeast(0) * pageSize + results.size < adventuresResponse.count
                else -> results.size >= pageSize
            }

            logger.d {
                "📦 API Response - Fetched ${results.size} filtered locations " +
                        "for page $page (total: ${adventuresResponse.count}, hasMore: $hasMore)"
            }

            return FilteredLocationsPage(
                items = results,
                rawHitCount = results.size,
                hasMore = hasMore,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.jsonParseError("Filtered locations JSON parse error", responseText, e)
            throw e
        }
    }

    /**
     * Search is global and paged server-side, and returns ranked descriptors rather than whole
     * locations, so the ids of this page are hydrated into full records afterwards. Asking for
     * `types=location` keeps cities, collections and users out of the count, which is what makes
     * `limit`/`offset` line up with the page the list is asking for.
     */
    override suspend fun globalSearch(query: String, limit: Int): SearchResultsDTO {
        val session = sessionProvider()
        val url = "${session.baseUrl}/api/search/"

        logger.d { "🔍 API Request - GET $url (everything) with query: '$query'" }

        val response = httpClient.get(url) {
            parameter("query", query)
            parameter("limit", limit)
            headers {
                commonHeaders(session.sessionToken)
            }
        }

        if (!response.status.isSuccess()) {
            throw HttpException(
                response.status.value,
                "Search failed with status: ${response.status}"
            )
        }

        val results = json.decodeFromString<SearchResultsDTO>(response.body<String>())

        logger.d { "📦 API Response - ${results.results.size} hits of ${results.total}" }

        return results
    }

    private suspend fun searchLocations(
        searchQuery: String,
        page: Int,
        pageSize: Int
    ): FilteredLocationsPage {
        val session = sessionProvider()
        val url = "${session.baseUrl}/api/search/"
        val offset = (page - 1).coerceAtLeast(0) * pageSize

        logger.d { "🔍 API Request - GET $url with query: '$searchQuery' (page $page)" }

        val response = httpClient.get(url) {
            parameter("query", searchQuery)
            parameter("types", "location")
            parameter("limit", pageSize)
            parameter("offset", offset)
            headers {
                commonHeaders(session.sessionToken)
            }
        }

        if (!response.status.isSuccess()) {
            val errorBody = try {
                response.body<String>()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                "Unable to read error body"
            }
            logger.e {
                "Failed to search locations: ${response.status}; ${errorBodyForLog(errorBody)}"
            }
            throw HttpException(
                response.status.value,
                "Failed to search locations with status: ${response.status}",
                detail = safeErrorDetail(errorBody, json),
            )
        }

        val responseText = response.body<String>()

        val searchResults = try {
            json.decodeFromString<SearchResultsDTO>(responseText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.jsonParseError("Search locations JSON parse error", responseText, e)
            throw e
        }
        val ids = searchResults.locationIds()
        val pageIds = ids.take(pageSize)

        // A hit whose location cannot be loaded is dropped rather than failing the page: the
        // search index can outlive the record it points at.
        // Filters need tags, collections and visit state absent from the ranked search hits.
        val locations = coroutineScope {
            val permits = Semaphore(4)
            pageIds.map { id ->
                async {
                    permits.withPermit {
                        try {
                            getAdventureDetail(id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            logger.w { "Skipping search hit $id: ${e.message}" }
                            null
                        }
                    }
                }
            }.awaitAll().filterNotNull()
        }

        val hasMore = when {
            pageIds.isEmpty() -> false
            searchResults.total > 0 -> offset + pageIds.size < searchResults.total
            else -> ids.size >= pageSize
        }

        logger.d {
            "📦 Search Response - ${locations.size} of ${ids.size} hits loaded for '$searchQuery' " +
                "(total=${searchResults.total}, hasMore=$hasMore)"
        }

        return FilteredLocationsPage(
            items = locations,
            rawHitCount = ids.size,
            hasMore = hasMore,
        )
    }

    override suspend fun duplicateLocation(locationId: String): LocationDTO {
        val session = sessionProvider()
        val url = "${session.baseUrl}/api/locations/$locationId/duplicate/"

        logger.d { "🌐 API Request - POST $url" }

        val response = httpClient.post(url) {
            contentType(ContentType.Application.Json)
            headers { commonHeaders(session.sessionToken) }
            // The body may carry a collection_id to file the copy somewhere; nothing to say here.
            setBody("{}")
        }

        return response.decodeJsonOrThrow(json, "duplicate location", logger)
    }

    override suspend fun getShareImage(locationId: String, aspect: String, qr: Boolean?): ByteArray {
        val session = sessionProvider()
        val query = qr?.let { "?qr=${if (it) 1 else 0}" }.orEmpty()
        val url = "${session.baseUrl}/api/locations/$locationId/share-image/$aspect/$query"

        logger.d { "🌐 API Request - GET $url" }

        val response = httpClient.get(url) {
            headers { commonHeaders(session.sessionToken) }
        }

        if (!response.status.isSuccess()) {
            throw HttpException(
                response.status.value,
                "Failed to build share image: ${response.status}"
            )
        }

        return response.bodyAsBytes()
    }

    override suspend fun getAdventureDetail(objectId: String): LocationDTO {
        val session = sessionProvider()
        val url = "${session.baseUrl}/api/locations/$objectId/"

        val response = httpClient.get(url) {
            headers {
                commonHeaders(session.sessionToken)
            }
        }

        if (!response.status.isSuccess()) {
            throw HttpException(
                response.status.value,
                "Failed to fetch location detail with status: ${response.status}"
            )
        }

        val responseText = response.body<String>()
        
        try {
            return json.decodeFromString<LocationDTO>(responseText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.jsonParseError("Location detail JSON parse error", responseText, e)
            throw e
        }
    }

    override suspend fun createLocation(
        name: String,
        description: String,
        category: Category,
        rating: Double,
        link: String,
        location: String,
        latitude: String?,
        longitude: String?,
        isPublic: Boolean,
        visits: List<VisitFormData>,
        price: Double?,
        priceCurrency: String?,
        activityTypes: List<String>,
        collectionIds: List<String>
    ): LocationDTO {
        val session = sessionProvider()
        val url = "${session.baseUrl}/api/locations/"

        val requestBody = createAdventureRequest(
            name = name,
            description = description,
            category = category,
            rating = rating,
            link = link,
            location = location,
            latitude = latitude,
            longitude = longitude,
            isPublic = isPublic,
            visits = visits,
            price = price,
            priceCurrency = priceCurrency,
            activityTypes = activityTypes,
            collectionIds = collectionIds
        )

        logger.d { "Creating location with request: name=$name, categoryId=${category.id}, isPublic=$isPublic, visits=${visits.size}" }

        val response = httpClient.post(url) {
            contentType(ContentType.Application.Json)
            headers {
                commonHeaders(session.sessionToken)
            }
            setBody(requestBody)
        }

        if (!response.status.isSuccess()) {
            val errorBody = try {
                response.body<String>()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                "Unable to read error body"
            }
            logger.e {
                "Failed to create location: ${response.status}; ${errorBodyForLog(errorBody)}"
            }
            throw HttpException(
                response.status.value,
                "Failed to create location with status: ${response.status}",
                detail = safeErrorDetail(errorBody, json),
            )
        }

        return response.decodeJsonOrThrow(json, "create location", logger)
    }

    override suspend fun updateAdventure(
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
        priceCurrency: String?
    ): LocationDTO {
        val session = sessionProvider()
        val url = "${session.baseUrl}/api/locations/$adventureId/"

        // TODO: Remove visits=null workaround when backend issue #579 is fixed (visits should not be serialized)
        val updateRequest = UpdateLocationRequest(
            name = name,
            description = description,
            rating = rating,
            link = link,
            location = location.takeIf { it.isNotBlank() }?.let(::JsonPrimitive) ?: JsonNull,
            latitude = latitude.toCoordinateString()?.let(::JsonPrimitive) ?: JsonNull,
            longitude = longitude.toCoordinateString()?.let(::JsonPrimitive) ?: JsonNull,
            isPublic = isPublic,
            tags = tags,  
            collections = collections,
            visits = null,
            category = category?.let { cat ->
                CategoryRequest(
                    name = cat.name,
                    displayName = cat.displayName,
                    icon = cat.icon
                )
            },
            // A cleared price goes out as null for both, as the web sends it.
            price = price?.let(::JsonPrimitive) ?: JsonNull,
            priceCurrency = if (price == null) JsonNull else priceCurrency?.let(::JsonPrimitive) ?: JsonNull
        )

        logger.d { "Updating location $adventureId, collections ${collections?.size ?: "unchanged"}" }

        val response = httpClient.patch(url) {
            contentType(ContentType.Application.Json)
            headers {
                commonHeaders(session.sessionToken)
            }
            setBody(
                json.encodePatch(
                    updateRequest,
                    explicitFields = mapOf(
                        "rating" to patchDouble(rating.takeIf { it > 0.0 }),
                        "category" to (category?.let { cat ->
                            json.encodeToJsonElement(
                                CategoryRequest(
                                    name = cat.name,
                                    displayName = cat.displayName,
                                    icon = cat.icon,
                                )
                            )
                        } ?: JsonNull),
                    ),
                )
            )
        }

        if (!response.status.isSuccess()) {
            val errorBody = try {
                response.body<String>()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                "Unable to read error body"
            }
            logger.e {
                "Failed to update location: ${response.status}; ${errorBodyForLog(errorBody)}"
            }
            throw HttpException(
                response.status.value,
                "Failed to update location with status: ${response.status}",
                detail = safeErrorDetail(errorBody, json),
            )
        }

        return response.decodeJsonOrThrow(json, "update location", logger)
    }

    override suspend fun updateLocationCollections(locationId: String, collections: List<String>): LocationDTO {
        val session = sessionProvider()
        val response = httpClient.patch("${session.baseUrl}/api/locations/$locationId/") {
            contentType(ContentType.Application.Json)
            headers {
                commonHeaders(session.sessionToken)
            }
            setBody(LocationCollectionsRequest(collections = collections))
        }
        return response.decodeJsonOrThrow(json, "update location collections", logger)
    }

    override suspend fun deleteLocation(adventureId: String) {
        val session = sessionProvider()
        val url = "${session.baseUrl}/api/locations/$adventureId/"

        val response = httpClient.delete(url) {
            headers {
                commonHeaders(session.sessionToken)
            }
        }

        if (!response.status.isSuccess()) {
            val errorBody = try {
                response.body<String>()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ""
            }
            throw HttpException(
                code = response.status.value,
                message = "Failed to delete location with HTTP ${response.status.value}",
                detail = safeErrorDetail(errorBody, json),
            )
        }
    }
}
