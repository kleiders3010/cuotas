package com.jurisgames.cuotas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class MoneyTest {
    private val ar = Locale.forLanguageTag("es-AR")

    @Test fun readsTheArgentineWay() {
        assertEquals(150_000.0, Money.parse("150.000", true)!!, 0.0)
        assertEquals(1_234_567.0, Money.parse("1.234.567", true)!!, 0.0)
        assertEquals(1_234.5, Money.parse("1.234,50", true)!!, 1e-9)
        assertEquals(2.5, Money.parse("2,5", true)!!, 1e-9)
        assertEquals(150_000.0, Money.parse("$ 150.000", true)!!, 0.0)
        assertEquals(1_500.0, Money.parse("1.500", true)!!, 0.0)
        assertEquals(0.5, Money.parse(",5", true)!!, 1e-9)
        assertEquals(3.0, Money.parse("3 %", true)!!, 0.0)
    }

    @Test fun readsTheEnglishWay() {
        assertEquals(1_234_567.0, Money.parse("1,234,567", false)!!, 0.0)
        assertEquals(1_234.5, Money.parse("1,234.50", false)!!, 1e-9)
        assertEquals(2.5, Money.parse("2.5", false)!!, 1e-9)
        assertEquals(1_500.0, Money.parse("1,500", false)!!, 0.0)
        // a dot that isn't the device's decimal mark, with other than three digits after, is still a decimal
        assertEquals(2.5, Money.parse("2.5", true)!!, 1e-9)
    }

    @Test fun refusesWhatItCantRead() {
        for (s in listOf("", "  ", "abc", "1.23.4", "1,2,3,4.5", "12-3", "1.234,5,6", "١٢٣", "--1"))
            assertNull(s, Money.parse(s, true))
    }

    @Test fun showsTheDevicesMarks() {
        assertEquals("$ 150.000", Money.format(150_000.0, ar))
        assertEquals("$ 234,50", Money.format(234.5, ar))
        assertEquals("$ 234.50", Money.format(234.5, Locale.US))
        assertEquals("$ 1.235", Money.format(1_234.6, ar))
        assertEquals("$ 900", Money.format(900.0, ar))
        assertEquals("-$ 8.344", Money.format(-8_343.83, ar))
        assertEquals("2,5 %", Money.percent(0.025, ar))
        assertEquals("20 %", Money.percent(0.2, ar))
    }

    @Test fun centsAreWhole() {
        assertEquals(30L, Money.cents(0.1 + 0.2))
        assertEquals(1_666_667L, Money.cents(16_666.666))
    }

    @Test fun aFieldValueReadsBack() {
        for (v in listOf(16_666.67, 150_000.0, 0.5, 1_234_567.89)) {
            assertEquals(v, Money.parse(plainAmount(v, ar), true)!!, 1e-6)
            assertEquals(v, Money.parse(plainAmount(v, Locale.US), false)!!, 1e-6)
        }
    }
}
