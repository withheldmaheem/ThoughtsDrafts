package com.marufallammahim.thoughtsdrafts.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionMathTest {
    private fun tx(id: String, amount: Long, type: String, at: Long) = TransactionEntity(
        id = id,
        title = id,
        amountMinor = amount,
        type = type,
        category = if (type == TransactionEntity.TYPE_INCOME) "Salary" else "Food",
        occurredAt = at
    )

    @Test fun parsesMinorUnitsWithoutFloatingPoint() {
        assertEquals(5_025L, TransactionMath.parseAmountMinor("50.25"))
        assertEquals(5_000L, TransactionMath.parseAmountMinor("50"))
        assertNull(TransactionMath.parseAmountMinor("50.251"))
        assertNull(TransactionMath.parseAmountMinor("0"))
    }

    @Test fun amountInputRejectsMultipleDotsAndMoreThanTwoDecimals() {
        assertEquals(true, TransactionMath.isValidAmountInput("12.34"))
        assertEquals(false, TransactionMath.isValidAmountInput("12.3.4"))
        assertEquals(false, TransactionMath.isValidAmountInput("12.345"))
        assertEquals(false, TransactionMath.isValidAmountInput("12a"))
        assertNull(TransactionMath.parseAmountMinor("12.3.4"))
    }

    @Test fun rejectsExcessiveDigitsAndOverflow() {
        assertEquals(false, TransactionMath.isValidAmountInput("12345678901"))
        assertNull(TransactionMath.parseAmountMinor("999999999999.99"))
    }

    @Test fun sumsOnlyMatchingMonthRangeAndType() {
        val entries = listOf(
            tx("food", 5_025L, TransactionEntity.TYPE_EXPENSE, 100L),
            tx("salary", 500_000L, TransactionEntity.TYPE_INCOME, 200L),
            tx("next-month", 9_000L, TransactionEntity.TYPE_EXPENSE, 1_000L)
        )
        assertEquals(5_025L, TransactionMath.sumByType(entries, 0L, 1_000L, TransactionEntity.TYPE_EXPENSE))
        assertEquals(500_000L, TransactionMath.sumByType(entries, 0L, 1_000L, TransactionEntity.TYPE_INCOME))
        assertEquals(494_975L, TransactionMath.balance(500_000L, 5_025L))
    }
}
