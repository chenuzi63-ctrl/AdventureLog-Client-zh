package com.desarrollodroide.adventurelog.core.data.local

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class LocalFootprintService(
    private val repository: LocalChinaExtRepository,
    private val matcher: LocalSpatialMatcher,
    private val ioDispatcher: CoroutineDispatcher,
) {
    /**
     * An explicit adcode takes precedence. Coordinates can only resolve a province.
     * An unmatched point returns null and leaves any existing check-in untouched.
     */
    suspend fun upsertCheckin(
        record: LocalFootprintCheckinRecord,
        lat: Double? = null,
        lng: Double? = null,
    ): LocalFootprintCheckinRecord? = withContext(ioDispatcher) {
        val code = record.adcode ?: run {
            require(lat != null && lng != null) { "Provide an adcode or both WGS-84 coordinates" }
            matcher.matchProvince(lat, lng)?.adcode ?: return@withContext null
        }
        require(code.length == 6 && code.all { it in '0'..'9' }) { "Expected a six-digit adcode" }
        val normalized = record.copy(
            adcode = code,
            provinceCode = code.take(2) + "0000",
            cityCode = if (code.endsWith("0000")) null else code.take(4) + "00",
            districtCode = code.takeUnless { it.endsWith("00") },
        )
        repository.upsertCheckin(normalized)
    }
}
