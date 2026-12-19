package com.desarrollodroide.adventurelog.feature.collections.viewmodel

import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportDates
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.common.data.TimezoneData
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionItemUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SaveLodgingUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.Currencies
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.core.model.hasDisplayableFields
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the server accepts in `type`, in the order the web offers them. */
val LodgingTypes = listOf(
    "hotel", "hostel", "resort", "bnb", "campground", "cabin", "apartment", "house", "villa",
    "motel", "other"
)

data class LodgingFormState(
    val name: String = "",
    val type: String = "hotel",
    val description: String = "",
    /** `yyyy-MM-dd`, or `yyyy-MM-ddTHH:mm` with the time read in the stay's zone. */
    val checkIn: String = "",
    val checkOut: String = "",
    val reservationNumber: String = "",
    val price: String = "",
    /** Kept as loaded: the form has no currency field, and sending a price without one makes the
     * server rewrite the currency to the account's default (measured). */
    val priceCurrency: String = "",
    val link: String = "",
    val location: String = "",
    val isPublic: Boolean = false,
    // ── F2 国内住宿扩展字段（严禁包含身份证/护照号） ──
    val roomType: String = "",
    val phone: String = "",
    val nearbyTransit: String = "",
    val bookingChannelNote: String = "",
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val error: String? = null,
    val saved: Boolean = false
) {
    val canSave: Boolean get() = name.isNotBlank() && !isSaving

    fun hasChinaExtFields(): Boolean =
        roomType.isNotBlank() ||
            phone.isNotBlank() ||
            nearbyTransit.isNotBlank() ||
            bookingChannelNote.isNotBlank()

    fun toChinaLodgingExtData(previous: ChinaTripExtData.Lodging? = null): ChinaTripExtData.Lodging {
        fun clean(current: String, old: String?): String? {
            val trimmed = current.trim()
            return when {
                trimmed.isNotEmpty() -> trimmed
                !old.isNullOrBlank() -> ""
                else -> null
            }
        }
        return ChinaTripExtData.Lodging(
            roomType = clean(roomType, previous?.roomType),
            phone = clean(phone, previous?.phone),
            nearbyTransit = clean(nearbyTransit, previous?.nearbyTransit),
            bookingChannelNote = clean(bookingChannelNote, previous?.bookingChannelNote),
        )
    }
}

class AddEditLodgingViewModel(
    private val saveLodgingUseCase: SaveLodgingUseCase,
    private val getCollectionItemUseCase: GetCollectionItemUseCase,
    private val chinaRepository: ChinaRepository? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(LodgingFormState())
    val state: StateFlow<LodgingFormState> = _state.asStateFlow()

    private var lodgingId: String? = null
    private var existingTimezone: String? = null
    private var loadedChinaExt: ChinaTripExtData.Lodging? = null

    /** The stay as it was read; null for a new one. */
    private var asLoaded: LodgingFormState? = null

    /** Whether leaving now would lose something typed - see AddEditChecklistViewModel.hasChanges. */
    fun hasChanges(form: LodgingFormState = _state.value): Boolean = form.typed() != (asLoaded ?: LodgingFormState()).typed()

    /** Only what the person typed: the flags that say what the screen is doing are not part of it. */
    private fun LodgingFormState.typed() =
        copy(isSaving = false, isLoading = false, loadError = null, error = null, saved = false)

    /** The stay as the server has it now - see AddEditNoteViewModel.load. */
    fun load(collectionId: String, id: String?) {
        if (id == null || lodgingId == id) return
        lodgingId = id
        _state.value = LodgingFormState(isLoading = true)
        viewModelScope.launch {
            when (val result = getCollectionItemUseCase(collectionId) { c -> c.lodging.firstOrNull { it.id == id } }) {
                is Either.Left -> _state.update { it.copy(isLoading = false, loadError = result.value) }
                is Either.Right -> {
                    val chinaExt = (chinaRepository?.getTripExt(
                        kind = ChinaTripExtKind.LODGING,
                        id = id,
                    ) as? Either.Right)?.value?.data as? ChinaTripExtData.Lodging
                    fill(result.value, chinaExt)
                }
            }
        }
    }

    fun retryLoad(collectionId: String) {
        val id = lodgingId ?: return
        lodgingId = null
        load(collectionId, id)
    }

    private fun fill(lodging: Lodging, chinaExt: ChinaTripExtData.Lodging? = null) {
        existingTimezone = lodging.timezone
        loadedChinaExt = chinaExt?.takeIf { it.hasDisplayableFields() }
        val zone = zone()
        _state.value = LodgingFormState(
            name = lodging.name,
            type = lodging.type,
            description = lodging.description.orEmpty(),
            // With its time, when it has one: cut to the date, saving the form dropped
            // "from 15:00" and "by 12:00".
            checkIn = lodging.checkIn.toForm(zone),
            checkOut = lodging.checkOut.toForm(zone),
            reservationNumber = lodging.reservationNumber.orEmpty(),
            price = lodging.price.orEmpty(),
            priceCurrency = lodging.priceCurrency.orEmpty(),
            link = lodging.link.orEmpty(),
            location = lodging.location.orEmpty(),
            isPublic = lodging.isPublic,
            roomType = chinaExt?.roomType.orEmpty(),
            phone = chinaExt?.phone.orEmpty(),
            nearbyTransit = chinaExt?.nearbyTransit.orEmpty(),
            bookingChannelNote = chinaExt?.bookingChannelNote.orEmpty(),
        ).also { asLoaded = it }
    }

    fun onNameChange(v: String) = _state.update { it.copy(name = v) }
    fun onTypeChange(v: String) = _state.update { it.copy(type = v) }
    fun onDescriptionChange(v: String) = _state.update { it.copy(description = v) }
    fun onCheckInChange(v: String) = _state.update { it.copy(checkIn = v) }
    fun onCheckOutChange(v: String) = _state.update { it.copy(checkOut = v) }
    fun onReservationChange(v: String) = _state.update { it.copy(reservationNumber = v) }
    fun onPriceChange(v: String) = _state.update { it.copy(price = v) }
    fun onLinkChange(v: String) = _state.update { it.copy(link = v) }
    fun onLocationChange(v: String) = _state.update { it.copy(location = v) }
    fun onPublicChange(v: Boolean) = _state.update { it.copy(isPublic = v) }
    fun onRoomTypeChange(v: String) = _state.update { it.copy(roomType = v) }
    fun onPhoneChange(v: String) = _state.update { it.copy(phone = v) }
    fun onNearbyTransitChange(v: String) = _state.update { it.copy(nearbyTransit = v) }
    fun onBookingChannelNoteChange(v: String) = _state.update { it.copy(bookingChannelNote = v) }
    fun clearError() = _state.update { it.copy(error = null) }

    fun save(collectionId: String) {
        val form = _state.value
        if (!form.canSave) return
        _state.update { it.copy(isSaving = true, error = null) }

        val timezone = zone()

        viewModelScope.launch {
            val result = saveLodgingUseCase(
                lodgingId = lodgingId,
                collectionId = collectionId,
                name = form.name.trim(),
                type = form.type,
                description = form.description.trim(),
                checkIn = form.checkIn.toStored(timezone),
                checkOut = form.checkOut.toStored(timezone),
                timezone = timezone.takeIf { form.checkIn.isNotBlank() || form.checkOut.isNotBlank() },
                reservationNumber = form.reservationNumber.trim(),
                price = form.price.takeIf { it.isNotBlank() },
                priceCurrency = form.priceCurrency.takeIf { it.isNotBlank() }
                    ?: Currencies.DEFAULT.takeIf { form.price.isNotBlank() },
                link = form.link.trim(),
                location = form.location.trim(),
                isPublic = form.isPublic
            )
            when (result) {
                is Either.Right -> {
                    val savedLodging = result.value
                    val repo = chinaRepository
                    if (repo != null && (form.hasChinaExtFields() || loadedChinaExt != null)) {
                        val payload = form.toChinaLodgingExtData(loadedChinaExt)
                        when (val extResult = repo.patchTripExt(
                            kind = ChinaTripExtKind.LODGING,
                            id = savedLodging.id,
                            data = payload,
                        )) {
                            is Either.Left -> {
                                _state.update {
                                    it.copy(
                                        isSaving = false,
                                        error = "住宿已保存，但国内扩展信息保存失败，请重试。",
                                    )
                                }
                                return@launch
                            }
                            is Either.Right -> {
                                loadedChinaExt = extResult.value.data as? ChinaTripExtData.Lodging
                            }
                        }
                    }
                    _state.update { it.copy(isSaving = false, saved = true) }
                }
                is Either.Left -> _state.update { it.copy(isSaving = false, error = result.value) }
            }
        }
    }

    /** The stay's own zone, else the device's IANA zone - never the bare "UTC": the server's
     * choices do not include it, which is what made transportation fail with a 400 on its first
     * attempt. */
    private fun zone(): String = existingTimezone?.takeIf { it.isNotBlank() } ?: TimezoneData.DEFAULT_TIMEZONE

    /** What the form shows: the date, and the local time in [zone] when the stored value has one. */
    private fun String?.toForm(zone: String): String {
        val stored = this?.takeIf { it.isNotBlank() } ?: return ""
        val local = TransportDates.toLocal(stored, zone, TransportDates.isAllDay(stored))
        return local.time?.let { "${local.date}T$it" } ?: local.date
    }

    /** What the server gets: a bare date as typed, a date and time as that moment in UTC. */
    private fun String.toStored(zone: String): String? {
        if (isBlank()) return null
        val time = substringAfter('T', "").take(5).takeIf { it.isNotBlank() } ?: return take(10)
        return runCatching { TransportDates.toStored(take(10), time, zone, allDay = false) }.getOrNull() ?: take(10)
    }
}
