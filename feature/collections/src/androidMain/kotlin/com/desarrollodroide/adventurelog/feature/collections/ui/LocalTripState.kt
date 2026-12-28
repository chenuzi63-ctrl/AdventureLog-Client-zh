package com.desarrollodroide.adventurelog.feature.collections.ui

import com.adventurelog.china.ui.share.TripShareCardData
import com.adventurelog.china.ui.share.TripShareStopData
import com.desarrollodroide.adventurelog.core.data.local.LocalChecklistItemRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionSpendSummary
import com.desarrollodroide.adventurelog.core.data.local.LocalItineraryItemRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal sealed interface LocalTripLoadState<out T> {
    data object Loading : LocalTripLoadState<Nothing>
    data class Ready<T>(val value: T) : LocalTripLoadState<T>
    data object Failed : LocalTripLoadState<Nothing>
}

internal fun <T> safeTripLoadFlow(source: () -> Flow<T>): Flow<LocalTripLoadState<T>> =
    flow { emitAll(source()) }
        .map<T, LocalTripLoadState<T>> { LocalTripLoadState.Ready(it) }
        .catch { cause ->
            if (cause is CancellationException) throw cause
            emit(LocalTripLoadState.Failed)
        }

internal data class LocalTripCounts(
    val active: Int,
    val archived: Int,
) {
    val total: Int get() = active + archived
}

internal fun List<LocalCollectionRecord>.visibleTrips(archived: Boolean) =
    filter { it.isArchived == archived }

internal fun List<LocalCollectionRecord>.tripCounts(): LocalTripCounts {
    val archivedCount = count { it.isArchived }
    return LocalTripCounts(
        active = size - archivedCount,
        archived = archivedCount,
    )
}

internal fun LocalTripCounts.subtitleLabel(): String =
    "进行中 $active · 已归档 $archived"

internal fun nextArchivedFilterAfterSave(saved: LocalCollectionRecord): Boolean =
    saved.isArchived

internal fun Long.dateLabel(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate().toString()

internal fun String.tripDate(): Long? = runCatching {
    LocalDate.parse(trim()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}.getOrNull()

internal fun validateTripDateRange(startIso: String, endIso: String): String? {
    val start = startIso.trim()
    val end = endIso.trim()
    val first = if (start.isBlank()) null else start.tripDate()
    val last = if (end.isBlank()) null else end.tripDate()
    return when {
        start.isNotBlank() && first == null -> "请检查开始日期格式"
        end.isNotBlank() && last == null -> "请检查结束日期格式"
        first != null && last != null && first > last -> "结束日期不能早于开始日期"
        else -> null
    }
}

internal fun formatDateRangeLabel(startMillis: Long?, endMillis: Long?): String? =
    listOfNotNull(startMillis?.dateLabel(), endMillis?.dateLabel())
        .distinct()
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" 至 ")

internal fun LocalCollectionRecord.shareModel(
    stops: List<String>,
    items: List<LocalItineraryItemRecord>,
    totalBudgetMinor: Long,
) = TripShareCardData(
    title = name,
    startDate = startDate?.dateLabel(),
    endDate = endDate?.dateLabel(),
    summaryNote = description,
    totalLocationCount = stops.size,
    stops = stops.map { TripShareStopData(title = it) },
    itineraryCount = items.size,
    itinerary = items.mapNotNull { item ->
        item.title?.takeIf { it.isNotBlank() }?.let { title ->
            TripShareStopData(title = title, dateLabel = item.dayDate?.dateLabel())
        }
    },
    budgetLabel = "¥${totalBudgetMinor.yuan()}",
)

internal fun String.minorUnits(): Long? {
    if (!matches(Regex("""[0-9]{1,12}(\.[0-9]{1,2})?"""))) return null
    return BigDecimal(this).movePointRight(2).longValueExact()
}

internal fun Long.yuan() = BigDecimal.valueOf(this, 2).toPlainString()

internal fun LocalCollectionSpendSummary.balanceLabel() =
    if (isOverBudget) "已超支 ¥${(-remainingMinor).yuan()}" else "剩余 ¥${remainingMinor.yuan()}"

internal fun List<LocalChecklistItemRecord>.progressLabel() = "${count { it.isChecked }} / $size"
