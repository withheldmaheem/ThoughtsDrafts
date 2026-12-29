package com.marufallammahim.thoughtsdrafts.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TransactionEntityTest {
    @Test fun storesCurrencyAsIntegerMinorUnits() {
        val transaction = TransactionEntity(
            id = "tx-1",
            title = "Groceries",
            amountMinor = 5_025L,
            type = TransactionEntity.TYPE_EXPENSE,
            category = "Groceries",
            occurredAt = 1_000L
        )
        assertEquals(5_025L, transaction.amountMinor)
    }

    @Test fun onlyIncomeAndExpenseAreAccepted() {
        assertThrows(IllegalArgumentException::class.java) {
            TransactionEntity("tx-2", "Loan", 1_000L, "LENT", "Other", occurredAt = 1L)
        }
    }

    @Test fun amountMustBePositive() {
        assertThrows(IllegalArgumentException::class.java) {
            TransactionEntity("tx-3", "Invalid", 0L, TransactionEntity.TYPE_INCOME, "Salary", occurredAt = 1L)
        }
    }
}
