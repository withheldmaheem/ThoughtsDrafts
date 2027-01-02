package com.marufallammahim.thoughtsdrafts.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Bridges Material DatePicker UTC-midnight values and local reminder dates.
 *
 * Room's historical reminderAt contract is epoch milliseconds. Do not infer
 * seconds from magnitude: positive values are preserved exactly; null and
 * non-positive legacy values are treated as "no reminder".
 */
internal object ReminderDateTime {
    fun normalizeStoredMillis(value: Long?): Long? = value?.takeIf { it > 0L }

    fun toPickerUtcMillis(reminderAt: Long?, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val source = Instant.ofEpochMilli(normalizeStoredMillis(reminderAt) ?: nowMillis).atZone(zone).toLocalDate()
        return source.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    fun localTime(value: Long?, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Pair<Int, Int> {
        val local = Instant.ofEpochMilli(normalizeStoredMillis(value) ?: nowMillis).atZone(zone)
        return local.hour to local.minute
    }

    fun fromPickerUtcMillis(
        selectedDateMillis: Long?,
        fallbackMillis: Long,
        hour: Int,
        minute: Int,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val fallback = normalizeStoredMillis(fallbackMillis) ?: System.currentTimeMillis()
        val date = selectedDateMillis?.let {
            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
        } ?: Instant.ofEpochMilli(fallback).atZone(zone).toLocalDate()
        return date.atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            .atZone(zone).toInstant().toEpochMilli()
    }
}
