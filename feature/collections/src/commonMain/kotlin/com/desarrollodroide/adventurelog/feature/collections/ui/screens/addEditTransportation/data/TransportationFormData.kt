package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data

import com.desarrollodroide.adventurelog.core.common.data.TimezoneData
import com.desarrollodroide.adventurelog.core.common.utils.chinaIsoToFormDateTime
import com.desarrollodroide.adventurelog.core.common.utils.toChinaIsoDateTimeOrNull
import com.desarrollodroide.adventurelog.core.model.ChinaTransportModeOption
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData
import com.desarrollodroide.adventurelog.feature.ui.data.ImageType

private const val defaultTimezone: String = TimezoneData.DEFAULT_TIMEZONE

data class TransportationFormData(
    val name: String = "",
    val type: String = "car",
    val description: String = "",
    val rating: Int = 0,
    val link: String = "",
    val fromLocation: String = "",
    val toLocation: String = "",
    val departureDate: String = "",
    val arrivalDate: String = "",
    val departureTimezone: String = defaultTimezone,
    val arrivalTimezone: String = defaultTimezone,
    val isAllDay: Boolean = true,
    val constrainToCollectionDates: Boolean = false,
    val flightNumber: String = "",
    val distance: String = "",
    val originLatitude: String? = null,
    val originLongitude: String? = null,
    val destinationLatitude: String? = null,
    val destinationLongitude: String? = null,
    val isPublic: Boolean = false,
    val images: List<ImageFormData> = emptyList(),
    val attachments: List<String> = emptyList(),
    // ── F2 行程交通中国化扩展字段（严禁包含身份证/护照号） ──
    val chinaMode: ChinaTransportModeOption = ChinaTransportModeOption.fromWireOrOfficial(
        wireMode = null,
        officialType = type,
        codeOrName = flightNumber.ifBlank { name },
    ),
    val waitingArea: String = "",
    val gate: String = "",
    val seat: String = "",
    val boardingTime: String = "",
    val highwayOrDistanceNote: String = "",
    val bookingNote: String = "",
) {
    /**
     * 切换国内 8 种交通方式枚举，同时同步官方 `type` 字段以兼容原有接口。
     */
    fun withChinaMode(mode: ChinaTransportModeOption): TransportationFormData = copy(
        chinaMode = mode,
        type = mode.officialType,
    )

    /**
     * 合入服务端返回的 `china_ext` 交通扩展数据；无扩展字段的历史记录保持默认推断。
     */
    fun withChinaExt(ext: ChinaTripExtData.Transportation?): TransportationFormData {
        if (ext == null) return this
        val resolvedMode = ChinaTransportModeOption.fromWireOrOfficial(
            wireMode = ext.transportMode,
            officialType = type,
            codeOrName = flightNumber.ifBlank { name },
        )
        return copy(
            chinaMode = resolvedMode,
            waitingArea = ext.terminalOrWaitingArea.orEmpty(),
            gate = ext.gate.orEmpty(),
            seat = ext.seat.orEmpty(),
            boardingTime = chinaIsoToFormDateTime(ext.boardingTime),
            highwayOrDistanceNote = ext.highwayOrDistanceNote.orEmpty(),
            bookingNote = ext.bookingNote.orEmpty(),
        )
    }

    /**
     * 组装写回 `/api/china/trip-ext/transportation/<id>/` 的扩展载荷。
     * 按当前 `chinaMode` 的渐进展开规则处理字段：隐藏或已清空的历史字段置空，时间统一转为 `+08:00` ISO-8601。
     */
    fun toChinaTransportationExtData(
        previous: ChinaTripExtData.Transportation? = null,
    ): ChinaTripExtData.Transportation {
        fun cleanField(visible: Boolean, current: String, old: String?): String? {
            val trimmed = if (visible) current.trim() else ""
            return when {
                trimmed.isNotEmpty() -> trimmed
                !old.isNullOrBlank() -> ""
                else -> null
            }
        }
        val fallbackDay = departureDate.take(10).takeIf { it.length == 10 }
        return ChinaTripExtData.Transportation(
            transportMode = chinaMode.wireValue,
            terminalOrWaitingArea = cleanField(
                visible = chinaMode.showsWaitingArea,
                current = waitingArea,
                old = previous?.terminalOrWaitingArea,
            ),
            gate = cleanField(
                visible = chinaMode.showsGate,
                current = gate,
                old = previous?.gate,
            ),
            seat = cleanField(
                visible = chinaMode.showsSeat,
                current = seat,
                old = previous?.seat,
            ),
            boardingTime = if (chinaMode.showsBoardingTime) {
                toChinaIsoDateTimeOrNull(boardingTime, fallbackDay)
            } else {
                null
            },
            highwayOrDistanceNote = cleanField(
                visible = chinaMode.showsHighwayDistanceNote,
                current = highwayOrDistanceNote,
                old = previous?.highwayOrDistanceNote,
            ),
            bookingNote = cleanField(
                visible = true,
                current = bookingNote,
                old = previous?.bookingNote,
            ),
        )
    }

    companion object {
        fun fromTransportation(
            transportation: Transportation,
            chinaExt: ChinaTripExtData.Transportation? = null,
        ): TransportationFormData {
            val code = transportation.flightNumber.orEmpty()
            val base = TransportationFormData(
                name = transportation.name,
                type = transportation.type,
                description = transportation.description ?: "",
                rating = transportation.rating?.toInt() ?: 0,
                link = transportation.link ?: "",
                fromLocation = transportation.fromLocation ?: "",
                toLocation = transportation.toLocation ?: "",
                departureDate = transportation.date ?: "",
                arrivalDate = transportation.endDate ?: transportation.date ?: "",
                departureTimezone = transportation.startTimezone ?: defaultTimezone,
                arrivalTimezone = transportation.endTimezone ?: defaultTimezone,
                isAllDay = TransportDates.isAllDay(transportation.date.orEmpty()),
                constrainToCollectionDates = false,
                flightNumber = code,
                distance = transportation.distance ?: "",
                originLatitude = transportation.originLatitude,
                originLongitude = transportation.originLongitude,
                destinationLatitude = transportation.destinationLatitude,
                destinationLongitude = transportation.destinationLongitude,
                isPublic = transportation.isPublic,
                images = transportation.images?.map { image ->
                    ImageFormData(
                        uri = image.image,
                        type = ImageType.URL,
                        isPrimary = false
                    )
                } ?: emptyList(),
                attachments = transportation.attachments?.map { it.file } ?: emptyList(),
                chinaMode = ChinaTransportModeOption.fromWireOrOfficial(
                    wireMode = chinaExt?.transportMode,
                    officialType = transportation.type,
                    codeOrName = code.ifBlank { transportation.name },
                ),
            )
            return base.withChinaExt(chinaExt)
        }
        
        fun getDefaultTransportationTypes(): List<String> = listOf(
            "car",
            "plane",
            "train",
            "bus",
            "boat",
            "bike",
            "walking",
            "other"
        )
    }
}
