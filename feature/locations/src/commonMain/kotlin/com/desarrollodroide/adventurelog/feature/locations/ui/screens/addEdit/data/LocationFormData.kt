package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data

import com.desarrollodroide.adventurelog.core.common.utils.chinaIsoToFormDateTime
import com.desarrollodroide.adventurelog.core.common.utils.toChinaIsoDateTimeOrNull
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.Currencies
import com.desarrollodroide.adventurelog.core.model.TrailFormData
import com.desarrollodroide.adventurelog.core.model.VisitFormData
import com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData
import kotlinx.serialization.Serializable

@Serializable
data class LocationFormData(
    val name: String = "",
    val description: String = "",
    val category: Category? = null,
    val rating: Int = 0,
    /** Kept as typed text so a half-entered amount is not silently rounded or dropped. */
    val price: String = "",
    val priceCurrency: String = Currencies.DEFAULT,
    val link: String = "",
    val location: String = "",
    val latitude: String? = null,
    val longitude: String? = null,
    val isPublic: Boolean = false,
    val tags: List<String> = emptyList(),
    val visits: List<VisitFormData> = emptyList(),
    val trails: List<TrailFormData> = emptyList(),
    val images: List<@Serializable(with = ImageFormDataSerializer::class) ImageFormData> = emptyList(),
    // ── F2 景点/停靠点国内预约与游览扩展字段（严禁包含身份证/护照号） ──
    val reservationRequired: Boolean = false,
    val reservationPlatform: String = "",
    val reservationTime: String = "",
    val openingHours: String = "",
    val ticketPriceNote: String = "",
) {
    fun hasChinaLocationExt(): Boolean =
        reservationRequired ||
            reservationPlatform.isNotBlank() ||
            reservationTime.isNotBlank() ||
            openingHours.isNotBlank() ||
            ticketPriceNote.isNotBlank()

    fun withChinaExt(ext: ChinaTripExtData.Location?): LocationFormData {
        if (ext == null) return this
        return copy(
            reservationRequired = ext.reservationRequired == true,
            reservationPlatform = ext.reservationPlatform.orEmpty(),
            reservationTime = chinaIsoToFormDateTime(ext.reservationTime),
            openingHours = ext.openingHours.orEmpty(),
            ticketPriceNote = ext.ticketPriceNote.orEmpty(),
        )
    }

    fun toChinaLocationExtData(previous: ChinaTripExtData.Location? = null): ChinaTripExtData.Location {
        fun clean(visible: Boolean, current: String, old: String?): String? {
            val trimmed = if (visible) current.trim() else ""
            return when {
                trimmed.isNotEmpty() -> trimmed
                !old.isNullOrBlank() -> ""
                else -> null
            }
        }
        val fallbackDay = visits.firstOrNull()?.startDate?.take(10)?.takeIf { it.length == 10 }
        return ChinaTripExtData.Location(
            reservationRequired = reservationRequired,
            reservationPlatform = clean(
                visible = reservationRequired,
                current = reservationPlatform,
                old = previous?.reservationPlatform,
            ),
            reservationTime = if (reservationRequired) {
                toChinaIsoDateTimeOrNull(reservationTime, fallbackDay)
            } else {
                null
            },
            openingHours = clean(
                visible = true,
                current = openingHours,
                old = previous?.openingHours,
            ),
            ticketPriceNote = clean(
                visible = true,
                current = ticketPriceNote,
                old = previous?.ticketPriceNote,
            ),
        )
    }
}
