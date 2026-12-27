package com.cartman.scanner.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun formatsIntegerCentsAccurately() {
        assertEquals("₱0.00", MoneyFormatter.formatCents(0L))
        assertEquals("₱0.05", MoneyFormatter.formatCents(5L))
        assertEquals("₱45.00", MoneyFormatter.formatCents(4500L))
        assertEquals("₱1,245.50", MoneyFormatter.formatCents(124550L))
        assertEquals("-₱45.00", MoneyFormatter.formatCents(-4500L))
        assertEquals("$99.95", MoneyFormatter.formatCents(9995L, "$"))
        assertEquals("₱2,000", MoneyFormatter.formatWhole(200_000L))
    }

    @Test
    fun parsesManualKeypadStringsSafely() {
        assertEquals(4500L, MoneyFormatter.parseManualInputToCents("45"))
        assertEquals(4550L, MoneyFormatter.parseManualInputToCents("45.5"))
        assertEquals(12550L, MoneyFormatter.parseManualInputToCents("125.50"))
        assertEquals(75L, MoneyFormatter.parseManualInputToCents(".75"))
        assertEquals(99999999L, MoneyFormatter.parseManualInputToCents("999999.99"))

        assertNull(MoneyFormatter.parseManualInputToCents(""))
        assertNull(MoneyFormatter.parseManualInputToCents("."))
        assertNull(MoneyFormatter.parseManualInputToCents("0"))
        assertNull(MoneyFormatter.parseManualInputToCents("0.00"))
        assertNull(MoneyFormatter.parseManualInputToCents("12.345"))
        assertNull(MoneyFormatter.parseManualInputToCents("12..3"))
        assertNull(MoneyFormatter.parseManualInputToCents("1000000"))
    }
}
