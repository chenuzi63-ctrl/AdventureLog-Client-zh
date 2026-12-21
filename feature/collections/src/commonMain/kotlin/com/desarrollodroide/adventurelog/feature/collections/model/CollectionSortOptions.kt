package com.desarrollodroide.adventurelog.feature.collections.model

import com.desarrollodroide.adventurelog.core.model.SortDirection
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection

data class CollectionSortOptions(
    val sortField: CollectionSortField = CollectionSortField.UPDATED_AT,
    val sortDirection: SortDirection = SortDirection.DESCENDING
)

enum class CollectionSortField {
    NAME,
    START_DATE,
    UPDATED_AT
}

/** Sort the repository's fully loaded page locally instead of creating another Pager. */
fun Iterable<UltraSlimCollection>.sortedWith(options: CollectionSortOptions): List<UltraSlimCollection> {
    val comparator = when (options.sortField) {
        CollectionSortField.NAME -> compareBy<UltraSlimCollection> { it.name.lowercase() }
        CollectionSortField.START_DATE -> compareBy<UltraSlimCollection> { it.startDate ?: "" }
        CollectionSortField.UPDATED_AT -> compareBy<UltraSlimCollection> { it.updatedAt }
    }
    val ordered = sortedWith(comparator)
    return if (options.sortDirection == SortDirection.DESCENDING) ordered.reversed() else ordered
}
