package com.marufallammahim.thoughtsdrafts.data

import java.math.BigDecimal
import java.math.RoundingMode

/** Integer-minor-unit arithmetic shared by the ledger and its tests. */
object TransactionMath {
    fun parseAmountMinor(text: String): Long? = runCatching {
        BigDecimal(text.trim()).movePointRight(2)
            .setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    }.getOrNull()?.takeIf { it > 0L }

    fun sumByType(
        transactions: Iterable<TransactionEntity>,
        startMillis: Long,
        endMillis: Long,
        type: String
    ): Long = transactions.asSequence()
        .filter { it.occurredAt >= startMillis && it.occurredAt < endMillis && it.type == type }
        .sumOf { it.amountMinor }

    fun balance(incomeMinor: Long, expenseMinor: Long): Long = incomeMinor - expenseMinor
}
