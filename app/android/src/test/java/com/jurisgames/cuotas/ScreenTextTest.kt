package com.jurisgames.cuotas

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** What the Compare screen reads from its fields and says about the result. */
class ScreenTextTest {
    private val ar = Locale.forLanguageTag("es-AR")
    private val was = Lang.spanish
    @After fun back() { Lang.spanish = was }

    @Test fun fieldsReadTheArgentineWay() {
        val r = CompareFields("100.000", false, "6", "20.000", false, "3", false).read(true, ar)
        val i = r.input!!
        assertEquals(100_000.0, i.cash, 0.0)
        assertEquals(20_000.0, i.cuota, 0.0)
        assertEquals(0.03, i.monthlyRate, 1e-12)
        // the total split over the installments
        assertEquals(20_000.0, CompareFields("100.000", false, "6", "120.000", true, "3", false).read(true, ar).input!!.cuota, 1e-9)
        // 20 % off the installment price
        assertEquals(96_000.0, CompareFields("20", true, "6", "120.000", true, "3", false).read(true, ar).input!!.cash, 1e-9)
    }

    @Test fun eachBadFieldSaysWhatIsAllowed() {
        Lang.spanish = true
        val r = CompareFields("abc", false, "0", "-", false, "200", false).read(true, ar)
        assertNull(r.input)
        assertEquals("Escribí un monto, por ejemplo $ 150.000", r.cashError)
        assertEquals("Escribí cuántas cuotas, de 1 a 120", r.countError)
        assertNotNull(r.cuotaError)
        assertEquals("Escribí una tasa mensual de 0 a 100 %", r.rateError)
        assertEquals("Escribí un descuento de 0 a 99 %", CompareFields("100", true, "6", "1000", false, "3", false).read(true, ar).cashError)
        // empty fields are not errors yet
        val empty = CompareFields("", false, "", "", false, "", false).read(true, ar)
        assertNull(empty.input)
        assertTrue(listOf(empty.cashError, empty.countError, empty.cuotaError, empty.rateError).all { it == null })
    }

    @Test fun resultInSpanish() {
        Lang.spanish = true
        val i = Calc.Input(100_000.0, 20_000.0, 6, 0.03)
        val lines = resultLines(i, Calc.compare(i), ar)
        assertEquals("Conviene pagar contado", lines[0])
        assertEquals("Pagando contado te ahorrás $ 8.344 en plata de hoy.", lines[1])
        assertTrue(lines.toString(), lines.contains("6 cuotas de $ 20.000: $ 120.000 en total."))
        assertTrue(lines.toString(), lines.contains("Es un 20 % más que el contado."))
        assertTrue(lines.toString(), lines.contains("Las cuotas convienen si los precios suben más de 5,5 % por mes."))
        val one = Calc.Input(1_000.0, 1_000.0, 1, 0.0)
        assertTrue(resultLines(one, Calc.compare(one), ar).contains("1 cuota de $ 1.000."))
    }

    @Test fun resultInEnglish() {
        Lang.spanish = false
        val i = Calc.Input(120_000.0, 10_000.0, 12, 0.03)
        val lines = resultLines(i, Calc.compare(i), Locale.US)
        assertEquals("Installments are cheaper", lines[0])
        assertTrue(lines.toString(), lines.contains("The same as cash: no interest."))
        assertTrue(lines.toString(), lines.contains("Installments are cheaper at any inflation: they add up to no more than cash."))
    }

    @Test fun restoreWordsReadRightAtOne() {
        Lang.spanish = true
        assertEquals("Recuperado: se agregó 1 compra", restoredText(1))
        assertEquals("Recuperado: se agregaron 2 compras", restoredText(2))
        assertEquals("Ese archivo no es una copia de Cuotas.", restoredText(null))
    }
}
