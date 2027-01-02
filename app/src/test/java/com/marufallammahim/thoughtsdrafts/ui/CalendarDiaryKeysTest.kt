package com.marufallammahim.thoughtsdrafts.ui

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarDiaryKeysTest {
    @Test
    fun everyMonthOf2027ProducesUniqueNonNullCellKeys() {
        var monthsWithMultipleLeadingBlanks = 0

        (1..12).forEach { monthNumber ->
            val month = YearMonth.of(2027, monthNumber)
            val offset = month.atDay(1).dayOfWeek.value - 1
            val days: List<LocalDate?> =
                List(offset) { null } + (1..month.lengthOfMonth()).map(month::atDay)
            val keys = days.mapIndexed { index, date ->
                calendarDayCellKey(month, index, date)
            }

            if (offset >= 2) monthsWithMultipleLeadingBlanks++
            assertEquals("Duplicate keys in $month", keys.size, keys.toSet().size)
            assertFalse("Literal null key in $month", "null" in keys)
            assertTrue("Blank keys must be month/index-specific", keys.take(offset).all {
                it.startsWith("blank-$month-")
            })
        }

        assertTrue("2027 must cover months with multiple leading blanks", monthsWithMultipleLeadingBlanks > 0)
        assertEquals("January 2027 starts on Friday", 4, YearMonth.of(2027, 1).atDay(1).dayOfWeek.value - 1)
    }
}
