package com.cartman.scanner.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceParserTest {

    @Test
    fun parsesStandardPesoAndForeignCurrencyTags() {
        assertEquals(4500L, PriceParser.parseBestPrice(listOf(OcrLine("₱45.00", 80))))
        assertEquals(124550L, PriceParser.parseBestPrice(listOf(OcrLine("₱1,245.50", 80))))
        assertEquals(12900L, PriceParser.parseBestPrice(listOf(OcrLine("Php 129.00", 72))))
        assertEquals(4500L, PriceParser.parseBestPrice(listOf(OcrLine("P45", 80))))
        assertEquals(6875L, PriceParser.parseBestPrice(listOf(OcrLine("P 68.75", 76))))
        assertEquals(999L, PriceParser.parseBestPrice(listOf(OcrLine("$9.99", 70))))
        assertEquals(1250L, PriceParser.parseBestPrice(listOf(OcrLine("€12.50", 70))))
        assertEquals(420L, PriceParser.parseBestPrice(listOf(OcrLine("£4.20", 70))))
    }

    @Test
    fun largestFontHeuristicWinsOverUnitPriceAndSubtitle() {
        val clutteredTag = listOf(
            OcrLine("OISHI PRAWN CRACKERS 90g", 24),
            OcrLine("₱50.00 / 100g", 22),
            OcrLine("4800194156233", 20),
            OcrLine("₱45.00", 96),
            OcrLine("SAVE ₱5.00", 30),
        )
        assertEquals(4500L, PriceParser.parseBestPrice(clutteredTag))
    }

    @Test
    fun filtersBarcodesUnitNoiseAndPromoText() {
        val noiseOnly = listOf(
            OcrLine("4800194156233", 60),
            OcrLine("250g", 80),
            OcrLine("1.5L", 80),
            OcrLine("500ml", 80),
            OcrLine("20% OFF", 90),
            OcrLine("SAVE ₱15.00", 70),
            OcrLine("₱50.00 / 100g", 75),
            OcrLine("$1.20 per oz", 75),
            OcrLine("WAS ₱120.00", 75),
            OcrLine("REG ₱99.00", 75),
            OcrLine("12 pcs", 75),
        )
        assertNull(PriceParser.parseBestPrice(noiseOnly))
    }

    @Test
    fun digitGatedCleanupFixesMisreadsWithoutCorruptingWords() {
        assertEquals(4500L, PriceParser.parseBestPrice(listOf(OcrLine("₱4S.O0", 84))))
        assertEquals(12850L, PriceParser.parseBestPrice(listOf(OcrLine("P12B.5O", 84))))
        assertEquals(1400L, PriceParser.parseBestPrice(listOf(OcrLine("₱I4.00", 84))))

        // Words with no digits must never become prices
        assertNull(PriceParser.parseBestPrice(listOf(OcrLine("BOSS", 90))))
        assertNull(PriceParser.parseBestPrice(listOf(OcrLine("SO GOOD", 90))))
    }

    @Test
    fun parsesSuperscriptCentavosSplitAcrossElements() {
        val line = OcrLine(
            text = "45 50",
            heightPx = 92,
            elements = listOf(
                OcrElement("45", heightPx = 92, topPx = 10),
                OcrElement("50", heightPx = 42, topPx = 12),
            ),
        )
        assertEquals(4550L, PriceParser.parseBestPrice(listOf(line)))

        val prefixedSuperscript = OcrLine(text = "₱129 75", heightPx = 88)
        assertEquals(12975L, PriceParser.parseBestPrice(listOf(prefixedSuperscript)))
    }

    @Test
    fun rejectsZeroAndOutOfBoundsPrices() {
        assertNull(PriceParser.parseBestPrice(listOf(OcrLine("₱0.00", 80))))
        assertNull(PriceParser.parseBestPrice(listOf(OcrLine("₱9,999,999.99", 80))))
    }
}
