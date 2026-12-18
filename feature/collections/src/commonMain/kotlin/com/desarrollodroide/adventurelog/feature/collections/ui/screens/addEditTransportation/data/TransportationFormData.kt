package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data

import com.desarrollodroide.adventurelog.core.common.data.TimezoneData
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
    val attachments: List<String> = emptyList()
) {
    companion object {
        fun fromTransportation(transportation: Transportation): TransportationFormData {
            return TransportationFormData(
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
                // Read from the value, as the web does. It was always true, which showed a timed
                // departure as a bare date and offered no way to set its time.
                isAllDay = TransportDates.isAllDay(transportation.date.orEmpty()),
                constrainToCollectionDates = false,
                flightNumber = transportation.flightNumber ?: "",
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
                attachments = transportation.attachments?.map { it.file } ?: emptyList()
            )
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
