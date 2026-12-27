package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.China_trip_ext
import com.desarrollodroide.adventurelog.core.database.Footprint_checkins
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class LocalChinaTripExtRecord(
    val collectionId: String,
    val highSpeedRailJson: String? = null,
    val scenicSpotsJson: String? = null,
    val highwayJson: String? = null,
    val extraJson: String? = null,
    val updatedAt: Long,
)

data class LocalFootprintCheckinRecord(
    val id: String,
    val locationId: String? = null,
    val provinceCode: String? = null,
    val cityCode: String? = null,
    val districtCode: String? = null,
    val adcode: String? = null,
    val scenicId: String? = null,
    val railId: String? = null,
    val highwayId: String? = null,
    val checkedAt: Long,
    val source: String,
)

private fun China_trip_ext.toRecord(): LocalChinaTripExtRecord = LocalChinaTripExtRecord(
    collectionId = collection_id,
    highSpeedRailJson = high_speed_rail_json,
    scenicSpotsJson = scenic_spots_json,
    highwayJson = highway_json,
    extraJson = extra_json,
    updatedAt = updated_at,
)

private fun LocalChinaTripExtRecord.toEntity(): China_trip_ext = China_trip_ext(
    collection_id = collectionId,
    high_speed_rail_json = highSpeedRailJson,
    scenic_spots_json = scenicSpotsJson,
    highway_json = highwayJson,
    extra_json = extraJson,
    updated_at = updatedAt,
)

private fun Footprint_checkins.toRecord(): LocalFootprintCheckinRecord = LocalFootprintCheckinRecord(
    id = id,
    locationId = location_id,
    provinceCode = province_code,
    cityCode = city_code,
    districtCode = district_code,
    adcode = adcode,
    scenicId = scenic_id,
    railId = rail_id,
    highwayId = highway_id,
    checkedAt = checked_at,
    source = source,
)

private fun LocalFootprintCheckinRecord.toEntity(): Footprint_checkins = Footprint_checkins(
    id = id,
    location_id = locationId,
    province_code = provinceCode,
    city_code = cityCode,
    district_code = districtCode,
    adcode = adcode,
    scenic_id = scenicId,
    rail_id = railId,
    highway_id = highwayId,
    checked_at = checkedAt,
    source = source,
)

class LocalChinaExtRepository(
    private val database: AdventureLogLocalDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries get() = database.chinaQueries

    suspend fun getTripExt(collectionId: String): LocalChinaTripExtRecord? =
        withContext(ioDispatcher) {
            queries.selectChinaTripExt(collectionId).executeAsOneOrNull()?.toRecord()
        }

    suspend fun upsertTripExt(record: LocalChinaTripExtRecord): LocalChinaTripExtRecord =
        withContext(ioDispatcher) {
            database.transactionWithResult {
                if (queries.selectChinaTripExt(record.collectionId).executeAsOneOrNull() == null) {
                    queries.insertChinaTripExt(record.toEntity())
                } else {
                    queries.updateChinaTripExt(
                        high_speed_rail_json = record.highSpeedRailJson,
                        scenic_spots_json = record.scenicSpotsJson,
                        highway_json = record.highwayJson,
                        extra_json = record.extraJson,
                        updated_at = record.updatedAt,
                        collection_id = record.collectionId,
                    )
                }
                record
            }
        }

    suspend fun deleteTripExt(collectionId: String) = withContext(ioDispatcher) {
        queries.deleteChinaTripExt(collectionId)
    }

    fun observeCheckinsForLocation(locationId: String): Flow<List<LocalFootprintCheckinRecord>> =
        queries.listFootprintCheckins(locationId)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Footprint_checkins::toRecord) }

    fun observeAllCheckins(): Flow<List<LocalFootprintCheckinRecord>> =
        queries.listAllFootprintCheckins()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Footprint_checkins::toRecord) }

    suspend fun listCheckinsForLocation(locationId: String): List<LocalFootprintCheckinRecord> =
        withContext(ioDispatcher) {
            queries.listFootprintCheckins(locationId).executeAsList().map(Footprint_checkins::toRecord)
        }

    suspend fun listAllCheckins(): List<LocalFootprintCheckinRecord> =
        withContext(ioDispatcher) {
            queries.listAllFootprintCheckins().executeAsList().map(Footprint_checkins::toRecord)
        }

    suspend fun getCheckin(id: String): LocalFootprintCheckinRecord? =
        withContext(ioDispatcher) {
            queries.selectFootprintCheckin(id).executeAsOneOrNull()?.toRecord()
        }

    suspend fun createCheckin(record: LocalFootprintCheckinRecord): LocalFootprintCheckinRecord =
        withContext(ioDispatcher) {
            queries.insertFootprintCheckin(record.toEntity())
            record
        }

    suspend fun upsertCheckin(record: LocalFootprintCheckinRecord): LocalFootprintCheckinRecord =
        withContext(ioDispatcher) {
            database.transactionWithResult {
                if (!updateIfPresent(record)) queries.insertFootprintCheckin(record.toEntity())
                record
            }
        }

    suspend fun updateCheckin(record: LocalFootprintCheckinRecord): Boolean =
        withContext(ioDispatcher) {
            database.transactionWithResult { updateIfPresent(record) }
        }

    private fun updateIfPresent(record: LocalFootprintCheckinRecord): Boolean {
        if (queries.selectFootprintCheckin(record.id).executeAsOneOrNull() == null) return false
        queries.updateFootprintCheckin(
            location_id = record.locationId,
            province_code = record.provinceCode,
            city_code = record.cityCode,
            district_code = record.districtCode,
            adcode = record.adcode,
            scenic_id = record.scenicId,
            rail_id = record.railId,
            highway_id = record.highwayId,
            checked_at = record.checkedAt,
            source = record.source,
            id = record.id,
        )
        return true
    }

    suspend fun deleteCheckin(id: String) = withContext(ioDispatcher) {
        queries.deleteFootprintCheckin(id)
    }
}
