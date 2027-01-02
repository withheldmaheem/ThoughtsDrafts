package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ReminderDateTimeTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")

    @Test fun pickerDateRepresentsTheLocalCalendarDayAtUtcMidnight() {
        val reminder = LocalDate.of(2027, 1, 2).atTime(23, 45).atZone(dhaka).toInstant().toEpochMilli()
        val picker = ReminderDateTime.toPickerUtcMillis(reminder, 0L, dhaka)
        assertEquals(LocalDate.of(2027, 1, 2), Instant.ofEpochMilli(picker).atZone(ZoneOffset.UTC).toLocalDate())
    }

    @Test fun changingDatePreservesTheSelectedLocalTime() {
        val selected = LocalDate.of(2027, 1, 5).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val result = ReminderDateTime.fromPickerUtcMillis(selected, 0L, 21, 35, dhaka)
        val local = Instant.ofEpochMilli(result).atZone(dhaka)
        assertEquals(LocalDate.of(2027, 1, 5), local.toLocalDate())
        assertEquals(21, local.hour)
        assertEquals(35, local.minute)
    }

    @Test fun nullPickerDateFallsBackToLocalDate() {
        val fallback = LocalDate.of(2027, 1, 2).atTime(8, 10).atZone(dhaka).toInstant().toEpochMilli()
        val result = ReminderDateTime.fromPickerUtcMillis(null, fallback, 8, 10, dhaka)
        assertEquals(LocalDate.of(2027, 1, 2), Instant.ofEpochMilli(result).atZone(dhaka).toLocalDate())
    }

    @Test fun existingReminderLocalTimeIsPreservedByThePicker() {
        val reminder = LocalDate.of(2027, 1, 2).atTime(22, 47).atZone(dhaka).toInstant().toEpochMilli()
        assertEquals(22 to 47, ReminderDateTime.localTime(reminder, 0L, dhaka))
    }

    @Test fun legacyStoredValuesKeepTheEpochMillisContract() {
        val epochMillis = 1_700_000_000L
        assertEquals(epochMillis, ReminderDateTime.normalizeStoredMillis(epochMillis))
        assertNull(ReminderDateTime.normalizeStoredMillis(0L))
        assertNull(ReminderDateTime.normalizeStoredMillis(-1L))
        assertNull(ReminderDateTime.normalizeStoredMillis(null))
    }

    @Test fun invalidStoredReminderUsesCurrentDateRatherThanEpochZero() {
        val now = LocalDate.of(2027, 1, 2).atTime(12, 0).atZone(dhaka).toInstant().toEpochMilli()
        val picker = ReminderDateTime.toPickerUtcMillis(0L, now, dhaka)
        assertEquals(LocalDate.of(2027, 1, 2), Instant.ofEpochMilli(picker).atZone(ZoneOffset.UTC).toLocalDate())
    }
}
