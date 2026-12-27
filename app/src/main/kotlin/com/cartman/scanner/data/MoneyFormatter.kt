package com.cartman.scanner.data

import kotlin.math.abs

object MoneyFormatter {
    const val MAX_PRICE_CENTS: Long = 99_999_999L // 999,999.99

    fun formatCents(cents: Long, symbol: String = "₱"): String {
        val sign = if (cents < 0) "-" else ""
        val absCents = abs(cents)
        val whole = absCents / 100
        val frac = absCents % 100
        val wholeStr = formatWithCommas(whole)
        val fracStr = frac.toString().padStart(2, '0')
        return "$sign$symbol$wholeStr.$fracStr"
    }

    fun formatWhole(cents: Long, symbol: String = "₱"): String {
        val sign = if (cents < 0) "-" else ""
        val whole = abs(cents) / 100
        return "$sign$symbol${formatWithCommas(whole)}"
    }

    /**
     * Parses keypad strings ("45", "45.5", "125.50", ".75") into positive cents.
     * Returns null when empty, zero, malformed, or out of bounds.
     */
    fun parseManualInputToCents(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty() || cleaned == ".") return null
        val dotCount = cleaned.count { it == '.' }
        if (dotCount > 1) return null

        val parts = cleaned.split('.')
        val wholePart = parts[0]
        val fracPart = if (parts.size == 2) parts[1] else ""
        if (wholePart.any { !it.isDigit() } || fracPart.any { !it.isDigit() }) return null
        if (wholePart.length > 6 || fracPart.length > 2) return null

        val whole = if (wholePart.isEmpty()) 0L else wholePart.toLongOrNull() ?: return null
        val frac = when (fracPart.length) {
            0 -> 0L
            1 -> (fracPart.toLongOrNull() ?: return null) * 10L
            2 -> fracPart.toLongOrNull() ?: return null
            else -> return null
        }
        val total = whole * 100L + frac
        return if (total in 1L..MAX_PRICE_CENTS) total else null
    }

    private fun formatWithCommas(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        val rem = digits.length % 3
        for (i in digits.indices) {
            if (i > 0 && (i - rem) % 3 == 0) sb.append(',')
            sb.append(digits[i])
        }
        return sb.toString()
    }
}
