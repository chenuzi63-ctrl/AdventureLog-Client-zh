package com.desarrollodroide.adventurelog.feature.collections.ui

import com.desarrollodroide.adventurelog.core.data.local.LocalChecklistItemRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionSpendSummary
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun List<LocalCollectionRecord>.visibleTrips(archived: Boolean) =
    filter { it.isArchived == archived }

internal fun Long.dateLabel(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate().toString()

internal fun String.tripDate(): Long? = runCatching {
    LocalDate.parse(trim()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}.getOrNull()

internal fun LocalCollectionRecord.shareModel(stops: List<String>) = UltraSlimCollection(
    id = id, name = name, isArchived = isArchived, isPublic = false,
    description = listOfNotNull(
        stops.takeIf { it.isNotEmpty() }?.joinToString(" → "),
        description?.takeIf { it.isNotBlank() },
    ).joinToString("\n"),
    createdAt = createdAt.toString(), updatedAt = updatedAt.toString(),
    startDate = startDate?.dateLabel(), endDate = endDate?.dateLabel(),
    adventureCount = stops.size, featuredImage = null, link = null,
)

internal fun String.minorUnits(): Long? {
    if (!matches(Regex("""[0-9]{1,12}(\.[0-9]{1,2})?"""))) return null
    return BigDecimal(this).movePointRight(2).longValueExact()
}

internal fun Long.yuan() = BigDecimal.valueOf(this, 2).toPlainString()

internal fun LocalCollectionSpendSummary.balanceLabel() =
    if (isOverBudget) "已超支 ¥${(-remainingMinor).yuan()}" else "剩余 ¥${remainingMinor.yuan()}"

internal fun List<LocalChecklistItemRecord>.progressLabel() = "${count { it.isChecked }} / $size"
