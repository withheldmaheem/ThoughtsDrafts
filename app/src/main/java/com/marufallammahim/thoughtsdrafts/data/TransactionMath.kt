package com.marufallammahim.thoughtsdrafts.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat

/** Integer-minor-unit arithmetic shared by the ledger and its tests. */
object TransactionMath {
    fun isValidAmountInput(text: String): Boolean {
        if (text.isEmpty()) return true
        if (text.length > 12 || text.count { it.isDigit() } > 10) return false
        if (text.any { !it.isDigit() && it != '.' }) return false
        if (text.count { it == '.' } > 1) return false
        val decimal = text.substringAfter('.', "")
        return '.' !in text || decimal.length <= 2
    }

    fun parseAmountMinor(text: String): Long? = runCatching {
        require(text.length <= 12 && text.count { it.isDigit() } <= 10)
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

    fun formatMinor(amountMinor: Long): String =
        DecimalFormat("#,##0.##").format(BigDecimal.valueOf(amountMinor, 2))
}
