package com.jurisgames.cuotas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.YearMonth

class PlanTest {
    private val nov = Months.of(2026, 11)
    private val dec = Months.of(2026, 12)
    private val tv = Purchase(1, "TV", 1_000_000, 6, nov) // $10.000 x 6, Nov 2026 - Apr 2027
    private val phone = Purchase(2, "Phone", 500_000, 3, Months.of(2027, 1)) // Jan - Mar 2027
    private val old = Purchase(3, "Fridge", 300_000, 2, Months.of(2026, 5)) // May - Jun 2026

    private fun store(): Purchases = Purchases(File(Files.createTempDirectory("cuotas").toFile(), "purchases"))

    @Test fun monthsRoundTrip() {
        for (ym in listOf(YearMonth.of(2026, 1), YearMonth.of(2026, 12), YearMonth.of(2027, 2)))
            assertEquals(ym, Months.toYearMonth(Months.of(ym)))
        assertEquals(dec + 1, Months.of(2027, 1))
    }

    @Test fun whichInstallmentAndHowManyLeft() {
        assertEquals(2, tv.numberIn(dec))
        assertEquals(6, tv.numberIn(Months.of(2027, 4)))
        assertNull(tv.numberIn(Months.of(2027, 5)))
        assertNull(tv.numberIn(Months.of(2026, 10)))
        assertEquals(5, tv.leftFrom(dec))
        assertEquals(6, tv.leftFrom(Months.of(2026, 1)))
        assertEquals(0, tv.leftFrom(Months.of(2027, 5)))
        assertTrue(tv.finishedBefore(Months.of(2027, 5)))
        assertFalse(tv.finishedBefore(Months.of(2027, 4)))
    }

    @Test fun whatEachMonthBrings() {
        val all = listOf(tv, phone, old)
        assertEquals(1_000_000L, Plan.dueIn(all, dec))
        assertEquals(1_500_000L, Plan.dueIn(all, Months.of(2027, 1)))
        assertEquals(0L, Plan.dueIn(all, Months.of(2027, 5)))
        assertEquals(5 * 1_000_000L + 3 * 500_000L, Plan.leftFrom(all, dec))
        assertEquals(Months.of(2027, 5), Plan.freeFrom(all, dec))
        assertNull(Plan.freeFrom(listOf(old), dec))
        // running first, then not started, then finished
        assertEquals(listOf(tv, phone, old), Plan.sorted(listOf(old, phone, tv), dec))
    }

    @Test fun namesAreCleaned() {
        assertEquals("TV living", cleanName("  TV\u202E \n living\u200B "))
        assertEquals("👨‍👩‍👧 regalo", cleanName("👨‍👩‍👧 regalo")) // emoji joiners stay
        assertEquals(80, cleanName("a".repeat(200)).length)
    }

    @Test fun storeKeepsPurchasesAndRefusesBadOnes() {
        val s = store()
        assertTrue(s.put(tv.copy(id = 0)))
        val saved = s.all().single()
        assertTrue(saved.id > 0)
        assertEquals("TV", saved.name)
        assertFalse(s.put(tv.copy(id = 0, count = 0)))
        assertFalse(s.put(tv.copy(id = 0, name = "\u202E")))
        assertFalse(s.put(tv.copy(id = 0, cuotaCents = 0)))
        assertFalse(s.put(tv.copy(id = 0, firstMonth = Months.of(9999, 1))))
        // edit keeps the id
        assertTrue(s.put(saved.copy(name = "Smart TV")))
        assertEquals(listOf("Smart TV"), s.all().map { it.name })
        // read back from disk by a fresh store
        assertEquals(s.all(), Purchases(File(s.javaClass.getDeclaredField("file").let { it.isAccessible = true; it.get(s) as File }.path)).all())
    }

    @Test fun removeAndUndo() {
        val s = store()
        s.put(tv); s.put(phone); s.put(old)
        s.remove(2)
        assertEquals(setOf(1L, 3L), s.all().map { it.id }.toSet())
        s.restore(listOf(phone))
        s.restore(listOf(phone))
        assertEquals(3, s.all().size)
        val gone = s.removeFinished(dec)
        assertEquals(listOf(old), gone)
        assertEquals(setOf(1L, 2L), s.all().map { it.id }.toSet())
        s.restore(gone)
        assertEquals(3, s.all().size)
    }

    @Test fun backupRestoresOnlyWhatIsNew() {
        val a = store()
        a.put(tv); a.put(phone)
        val text = a.backup()
        assertTrue(text.startsWith(Purchases.BACKUP_HEAD))
        val b = store()
        b.put(old)
        assertEquals(2, b.restoreFrom(text))
        assertEquals(3, b.all().size)
        assertEquals(0, b.restoreFrom(text))
        assertNull(b.restoreFrom("not a backup"))
        assertNull(b.restoreFrom(""))
        // a damaged line is skipped, the good ones still come in
        val c = store()
        assertEquals(1, c.restoreFrom(text.lines().let { listOf(it[0], "9\tbad\t-5\t0\t0", it[1]) }.joinToString("\n")))
    }
}
