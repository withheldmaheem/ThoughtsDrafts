package com.marufallammahim.thoughtsdrafts.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Bridges Material DatePicker's UTC-midnight values and local reminder dates. */
internal object ReminderDateTime {
    fun toPickerUtcMillis(reminderAt: Long?, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val source = Instant.ofEpochMilli(reminderAt ?: nowMillis).atZone(zone).toLocalDate()
        return source.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    fun fromPickerUtcMillis(
        selectedDateMillis: Long?,
        fallbackMillis: Long,
        hour: Int,
        minute: Int,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val date = selectedDateMillis?.let {
            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
        } ?: Instant.ofEpochMilli(fallbackMillis).atZone(zone).toLocalDate()
        return date.atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            .atZone(zone).toInstant().toEpochMilli()
    }
}
