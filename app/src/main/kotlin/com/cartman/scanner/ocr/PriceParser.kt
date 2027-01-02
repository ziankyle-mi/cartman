package com.cartman.scanner.ocr

import com.cartman.scanner.data.MoneyFormatter

data class OcrElement(
    val text: String,
    val heightPx: Int,
    val topPx: Int = 0,
)

data class OcrLine(
    val text: String,
    val heightPx: Int,
    val elements: List<OcrElement> = emptyList(),
)

data class ParsedPrice(
    val cents: Long,
    val heightPx: Int,
    val hasCurrencyPrefix: Boolean,
    val hasDecimal: Boolean,
)

object PriceParser {
    private val NOISE_WORD_REGEX = Regex(
        pattern = """(?i)\b(kg|mg|ml|oz|lb|lbs|pcs|pc|pack|packs|off|save|buy|free|exp|sku|each|per|promo|less|net|wt|vat|reg|was)\b|[%/]|\d+\s*[glGL]\b""",
    )
    private val CURRENCY_NOISE_REGEX = Regex(
        """(?i)\b(save|off|less|was|reg|per|each)\b|[%/]"""
    )
    private val BARCODE_REGEX = Regex("""\d{6,}""")
    private val CURRENCY_PRICE_REGEX = Regex(
        """(?<![A-Za-z])(?:₱|Php\.?|PHP\.?|P(?=\s*\d)|[$€£])\s*(\d{1,3}(?:,\d{3})*|\d{1,6})(?:[.,](\d{2}))?(?!\d)"""
    )
    private val DECIMAL_PRICE_REGEX = Regex(
        """(?<!\d)(\d{1,3}(?:,\d{3})*|\d{1,6})\.(\d{2})(?!\d)"""
    )
    private val SUPERSCRIPT_PAIR_REGEX = Regex(
        """^(?:₱|Php\.?|PHP\.?|P)?\s*(\d{1,5})\s+(\d{2})$"""
    )

    fun parseBestPrice(lines: List<OcrLine>): Long? {
        if (lines.isEmpty()) return null
        val candidates = mutableListOf<ParsedPrice>()

        for (line in lines) {
            val rawLine = line.text.trim()
            if (rawLine.isEmpty()) continue
            if (BARCODE_REGEX.containsMatchIn(rawLine.replace(" ", ""))) continue

            val cleanedLine = cleanNumericTokens(rawLine)
            val hasLineNoise = NOISE_WORD_REGEX.containsMatchIn(rawLine)

            // 1. Explicit currency-prefixed prices (e.g. ₱45.00, Php 129.00, P45, $9.99)
            for (m in CURRENCY_PRICE_REGEX.findAll(cleanedLine)) {
                val whole = m.groupValues[1].replace(",", "").toLongOrNull() ?: continue
                val fracStr = m.groupValues[2]
                val frac = if (fracStr.isEmpty()) 0L else fracStr.toLongOrNull() ?: continue
                val cents = whole * 100L + frac
                if (cents in 1L..MoneyFormatter.MAX_PRICE_CENTS) {
                    // Reject unit prices (₱50.00 / 100g) and promo/strikethrough lines (SAVE ₱10, WAS ₱99)
                    if (CURRENCY_NOISE_REGEX.containsMatchIn(rawLine)) continue
                    candidates += ParsedPrice(
                        cents = cents,
                        heightPx = line.heightPx,
                        hasCurrencyPrefix = true,
                        hasDecimal = fracStr.isNotEmpty(),
                    )
                }
            }

            if (hasLineNoise) continue

            // 2. Explicit decimal prices without visible currency symbol (e.g. 45.50, 1,245.00)
            for (m in DECIMAL_PRICE_REGEX.findAll(cleanedLine)) {
                val whole = m.groupValues[1].replace(",", "").toLongOrNull() ?: continue
                val frac = m.groupValues[2].toLongOrNull() ?: continue
                val cents = whole * 100L + frac
                if (cents in 1L..MoneyFormatter.MAX_PRICE_CENTS) {
                    candidates += ParsedPrice(
                        cents = cents,
                        heightPx = line.heightPx,
                        hasCurrencyPrefix = false,
                        hasDecimal = true,
                    )
                }
            }

            // 3. Superscript centavos read as space-separated integer + 2 digits (e.g. "45 50" or "₱45 50")
            val supMatch = SUPERSCRIPT_PAIR_REGEX.matchEntire(cleanedLine)
            if (supMatch != null) {
                val whole = supMatch.groupValues[1].toLongOrNull()
                val frac = supMatch.groupValues[2].toLongOrNull()
                if (whole != null && frac != null) {
                    val isLikelySuperscript = isSuperscriptElementPair(line.elements) ||
                        cleanedLine.startsWith("₱") || cleanedLine.startsWith("P")
                    val cents = whole * 100L + frac
                    if (isLikelySuperscript && cents in 1L..MoneyFormatter.MAX_PRICE_CENTS) {
                        candidates += ParsedPrice(
                            cents = cents,
                            heightPx = line.heightPx,
                            hasCurrencyPrefix = cleanedLine.startsWith("₱") || cleanedLine.startsWith("P"),
                            hasDecimal = true,
                        )
                    }
                }
            }
        }

        return candidates
            .sortedWith(
                compareByDescending<ParsedPrice> { it.heightPx }
                    .thenByDescending { it.hasCurrencyPrefix }
                    .thenByDescending { it.hasDecimal }
            )
            .firstOrNull()
            ?.cents
    }

    /**
     * Digit-gated OCR cleanup: normalizes O->0, I/l/|->1, S->5, B->8 only inside
     * tokens that already contain at least one digit and at most 2 letters, so words
     * like SAVE, BOSS, or SO are never turned into fake prices.
     */
    internal fun cleanNumericTokens(line: String): String {
        return line.split(Regex("\\s+")).joinToString(" ") { token ->
            val trimmed = token.trim()
            val hasDigit = trimmed.any { it.isDigit() }
            if (!hasDigit) return@joinToString trimmed

            // Preserve leading currency prefix ("Php", "PHP", "P", "₱", "$", "€", "£")
            val prefixMatch = Regex("^(?:Php\\.?|PHP\\.?|P|₱|[$€£])").find(trimmed)
            val prefix = prefixMatch?.value.orEmpty()
            val body = trimmed.removePrefix(prefix)

            val alphaCount = body.count { it.isLetter() }
            if (alphaCount == 0 || alphaCount > 2) return@joinToString trimmed

            val fixedBody = buildString(body.length) {
                for (ch in body) {
                    append(
                        when (ch) {
                            'O', 'o' -> '0'
                            'I', 'l', '|' -> '1'
                            'S', 's' -> '5'
                            'B' -> '8'
                            else -> ch
                        }
                    )
                }
            }
            prefix + fixedBody
        }
    }

    private fun isSuperscriptElementPair(elements: List<OcrElement>): Boolean {
        val numeric = elements.filter { el -> el.text.any { it.isDigit() } }
        if (numeric.size < 2) return false
        val main = numeric[numeric.size - 2]
        val cents = numeric.last()
        val centsDigits = cents.text.filter { it.isDigit() }
        return centsDigits.length == 2 && cents.heightPx > 0 && cents.heightPx < main.heightPx * 0.85
    }
}
