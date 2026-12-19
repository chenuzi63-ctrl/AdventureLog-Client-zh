package com.desarrollodroide.adventurelog.core.common.utils

/**
 * Formats an ISO date string (`yyyy-MM-dd` or ISO datetime) to Chinese date format (`yyyy年M月d日`).
 */
fun formatDateForDisplay(dateString: String): String {
    val trimmed = dateString.trim()
    if (trimmed.isEmpty()) return ""
    val datePart = trimmed.substringBefore('T').substringBefore(' ')
    val parts = datePart.split("-")
    if (parts.size == 3) {
        val year = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        val day = parts[2].toIntOrNull()
        if (year != null && month != null && day != null && month in 1..12 && day in 1..31) {
            return "${year}年${month}月${day}日"
        }
    }
    return dateString
}

/**
 * Formats an ISO-8601 date/datetime string into 24-hour Chinese format (`yyyy年M月d日 HH:mm` or `yyyy年M月d日`).
 */
fun formatChineseDateTime24(raw: String?): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    val dateText = formatDateForDisplay(trimmed)
    val timeSection = when {
        'T' in trimmed -> trimmed.substringAfter('T')
        ' ' in trimmed -> trimmed.substringAfter(' ')
        else -> ""
    }
    val cleanTime = timeSection
        .substringBefore('+')
        .substringBefore('Z')
        .substringBefore('.')
        .trim()
    val hhMm = extract24HourTimeOrNull(cleanTime)
    return if (hhMm != null) "$dateText $hhMm" else dateText
}

/**
 * Extracts `HH:mm` (24-hour) from a time or ISO-8601 datetime string, or returns null if absent/invalid.
 */
fun extract24HourTimeOrNull(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val candidate = when {
        'T' in trimmed -> trimmed.substringAfter('T')
        ' ' in trimmed -> trimmed.substringAfter(' ')
        else -> trimmed
    }.substringBefore('+').substringBefore('Z').substringBefore('.').trim()
    val parts = candidate.split(':')
    if (parts.size < 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}

/**
 * Converts a form datetime (`yyyy-MM-ddTHH:mm`, `yyyy-MM-dd`, or full ISO-8601) into an ISO-8601
 * string in `Asia/Shanghai` (`+08:00`), returning `null` when blank so server `DateTimeField`s
 * never receive an empty string.
 */
fun toChinaIsoDateTimeOrNull(raw: String?, fallbackDate: String? = null): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (trimmed.endsWith("Z") || (trimmed.length > 19 && ('+' in trimmed.drop(10) || '-' in trimmed.drop(19)))) {
        return trimmed
    }
    val dateCandidate = when {
        trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-' -> trimmed.take(10)
        else -> fallbackDate?.trim()?.take(10).orEmpty()
    }
    if (dateCandidate.length != 10) return null
    val time = extract24HourTimeOrNull(trimmed) ?: "00:00"
    return "${dateCandidate}T${time}:00+08:00"
}

/**
 * Converts an ISO-8601 datetime from `/api/china/` into `yyyy-MM-ddTHH:mm` (or `yyyy-MM-dd` if no time)
 * suitable for `DatePickerField(withTime = true)`.
 */
fun chinaIsoToFormDateTime(raw: String?): String {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    val datePart = trimmed.substringBefore('T').substringBefore(' ').take(10)
    if (datePart.length != 10) return ""
    val timePart = if ('T' in trimmed || ' ' in trimmed) extract24HourTimeOrNull(trimmed) else null
    return if (timePart != null) "${datePart}T$timePart" else datePart
}
