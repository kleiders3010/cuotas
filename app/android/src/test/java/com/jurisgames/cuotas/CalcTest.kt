package com.jurisgames.cuotas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalcTest {
    @Test fun noInflationMeansTheTotal() {
        assertEquals(120_000.0, Calc.presentValue(20_000.0, 6, 0.0, false), 1e-6)
        assertEquals(120_000.0, Calc.presentValue(20_000.0, 6, 0.0, true), 1e-6)
    }

    @Test fun eachInstallmentIsDiscountedByItsMonth() {
        // first one next month: 20000 * (1 - 1.03^-6) / 0.03
        assertEquals(108_343.83, Calc.presentValue(20_000.0, 6, 0.03, false), 0.01)
        // first one today: 100 + 100/1.1 + 100/1.21
        assertEquals(273.5537, Calc.presentValue(100.0, 3, 0.1, true), 1e-4)
    }

    @Test fun twentyPercentInterestLosesToThreePercentInflation() {
        val r = Calc.compare(Calc.Input(cash = 100_000.0, cuota = 20_000.0, count = 6, monthlyRate = 0.03))
        assertEquals(Calc.Best.CASH, r.best)
        assertEquals(-8_343.83, r.saving, 0.01)
        assertEquals(0.2, r.surcharge, 1e-9)
        val b = r.breakEven
        assertNotNull(b)
        // at the break-even rate both ways cost the same
        assertEquals(100_000.0, Calc.presentValue(20_000.0, 6, b!!, false), 0.01)
        assertTrue("about 5.47 % a month, was $b", b in 0.054..0.055)
    }

    @Test fun interestFreeInstallmentsWinWithAnyInflation() {
        val r = Calc.compare(Calc.Input(cash = 120_000.0, cuota = 10_000.0, count = 12, monthlyRate = 0.03))
        assertEquals(Calc.Best.CUOTAS, r.best)
        assertEquals(20_459.96, r.saving, 0.01)
        assertEquals(0.0, r.breakEven!!, 0.0)
    }

    @Test fun equalPricesWithNoInflationAreTheSame() {
        val r = Calc.compare(Calc.Input(cash = 1000.0, cuota = 1000.0, count = 1, monthlyRate = 0.0))
        assertEquals(Calc.Best.SAME, r.best)
    }

    @Test fun oneInstallmentTodayAboveCashNeverWins() {
        // paid today, nothing is discounted: no rate helps
        assertNull(Calc.breakEven(Calc.Input(cash = 900.0, cuota = 1000.0, count = 1, monthlyRate = 0.05, firstToday = true)))
    }

    @Test fun cashDiscountComesOffTheInstallmentPrice() {
        assertEquals(96_000.0, Calc.cashFromDiscount(120_000.0, 20.0), 1e-9)
    }
}
