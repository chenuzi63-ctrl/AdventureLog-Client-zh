package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Lodging
import com.desarrollodroide.adventurelog.core.database.Transportation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Monetary values ([priceMinor]) are integer minor units of [currency]. */
data class LocalLodgingRecord(
    val id: String,
    val collectionId: String? = null,
    val name: String,
    val type: String,
    val checkIn: Long? = null,
    val checkOut: Long? = null,
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val reservationNumber: String? = null,
    val priceMinor: Long? = null,
    val currency: String? = null,
    val notes: String? = null,
    val createdAt: Long,
)

/** Monetary values ([priceMinor]) are integer minor units of [currency]. */
data class LocalTransportRecord(
    val id: String,
    val collectionId: String? = null,
    val type: String,
    val name: String,
    val fromLocation: String? = null,
    val toLocation: String? = null,
    val departureTime: Long? = null,
    val arrivalTime: Long? = null,
    val originLat: Double? = null,
    val originLng: Double? = null,
    val destLat: Double? = null,
    val destLng: Double? = null,
    val flightOrTrainNo: String? = null,
    val priceMinor: Long? = null,
    val currency: String? = null,
    val notes: String? = null,
    val createdAt: Long,
)

private fun Lodging.toRecord(): LocalLodgingRecord = LocalLodgingRecord(
    id = id,
    collectionId = collection_id,
    name = name,
    type = type,
    checkIn = check_in,
    checkOut = check_out,
    address = address,
    latitude = latitude,
    longitude = longitude,
    reservationNumber = reservation_number,
    priceMinor = price,
    currency = currency,
    notes = notes,
    createdAt = created_at,
)

private fun LocalLodgingRecord.toEntity(): Lodging = Lodging(
    id = id,
    collection_id = collectionId,
    name = name,
    type = type,
    check_in = checkIn,
    check_out = checkOut,
    address = address,
    latitude = latitude,
    longitude = longitude,
    reservation_number = reservationNumber,
    price = priceMinor,
    currency = currency,
    notes = notes,
    created_at = createdAt,
)

private fun Transportation.toRecord(): LocalTransportRecord = LocalTransportRecord(
    id = id,
    collectionId = collection_id,
    type = type,
    name = name,
    fromLocation = from_location,
    toLocation = to_location,
    departureTime = departure_time,
    arrivalTime = arrival_time,
    originLat = origin_lat,
    originLng = origin_lng,
    destLat = dest_lat,
    destLng = dest_lng,
    flightOrTrainNo = flight_or_train_no,
    priceMinor = price,
    currency = currency,
    notes = notes,
    createdAt = created_at,
)

private fun LocalTransportRecord.toEntity(): Transportation = Transportation(
    id = id,
    collection_id = collectionId,
    type = type,
    name = name,
    from_location = fromLocation,
    to_location = toLocation,
    departure_time = departureTime,
    arrival_time = arrivalTime,
    origin_lat = originLat,
    origin_lng = originLng,
    dest_lat = destLat,
    dest_lng = destLng,
    flight_or_train_no = flightOrTrainNo,
    price = priceMinor,
    currency = currency,
    notes = notes,
    created_at = createdAt,
)

class LocalTravelRepository(
    private val database: AdventureLogLocalDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries get() = database.travelQueries

    fun observeLodging(collectionId: String): Flow<List<LocalLodgingRecord>> =
        queries.listLodging(collectionId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Lodging::toRecord) }

    suspend fun listLodging(collectionId: String): List<LocalLodgingRecord> =
        withContext(ioDispatcher) {
            queries.listLodging(collectionId).executeAsList().map(Lodging::toRecord)
        }

    suspend fun getLodging(id: String): LocalLodgingRecord? = withContext(ioDispatcher) {
        queries.selectLodging(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createLodging(record: LocalLodgingRecord): LocalLodgingRecord =
        withContext(ioDispatcher) {
            queries.insertLodging(record.toEntity())
            record
        }

    suspend fun updateLodging(record: LocalLodgingRecord): Boolean = withContext(ioDispatcher) {
        database.transactionWithResult {
            if (queries.selectLodging(record.id).executeAsOneOrNull() == null) {
                false
            } else {
                queries.updateLodging(
                    collection_id = record.collectionId,
                    name = record.name,
                    type = record.type,
                    check_in = record.checkIn,
                    check_out = record.checkOut,
                    address = record.address,
                    latitude = record.latitude,
                    longitude = record.longitude,
                    reservation_number = record.reservationNumber,
                    price = record.priceMinor,
                    currency = record.currency,
                    notes = record.notes,
                    id = record.id,
                )
                true
            }
        }
    }

    suspend fun deleteLodging(id: String) = withContext(ioDispatcher) {
        queries.deleteLodging(id)
    }

    fun observeTransports(collectionId: String): Flow<List<LocalTransportRecord>> =
        queries.listTransports(collectionId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Transportation::toRecord) }

    suspend fun listTransports(collectionId: String): List<LocalTransportRecord> =
        withContext(ioDispatcher) {
            queries.listTransports(collectionId).executeAsList().map(Transportation::toRecord)
        }

    suspend fun getTransport(id: String): LocalTransportRecord? = withContext(ioDispatcher) {
        queries.selectTransport(id).executeAsOneOrNull()?.toRecord()
    }

    suspend fun createTransport(record: LocalTransportRecord): LocalTransportRecord =
        withContext(ioDispatcher) {
            queries.insertTransport(record.toEntity())
            record
        }

    suspend fun updateTransport(record: LocalTransportRecord): Boolean = withContext(ioDispatcher) {
        database.transactionWithResult {
            if (queries.selectTransport(record.id).executeAsOneOrNull() == null) {
                false
            } else {
                queries.updateTransport(
                    collection_id = record.collectionId,
                    type = record.type,
                    name = record.name,
                    from_location = record.fromLocation,
                    to_location = record.toLocation,
                    departure_time = record.departureTime,
                    arrival_time = record.arrivalTime,
                    origin_lat = record.originLat,
                    origin_lng = record.originLng,
                    dest_lat = record.destLat,
                    dest_lng = record.destLng,
                    flight_or_train_no = record.flightOrTrainNo,
                    price = record.priceMinor,
                    currency = record.currency,
                    notes = record.notes,
                    id = record.id,
                )
                true
            }
        }
    }

    suspend fun deleteTransport(id: String) = withContext(ioDispatcher) {
        queries.deleteTransport(id)
    }
}
