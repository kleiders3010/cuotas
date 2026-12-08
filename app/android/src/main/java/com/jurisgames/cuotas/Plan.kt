package com.jurisgames.cuotas

import java.io.File
import java.time.YearMonth
import java.util.Base64

/**
 * "My cuotas": the purchases someone is paying in installments, on this phone only. From them: what is due each month,
 * which cuota each purchase is on, and what is still left to pay. Months are counted as year * 12 + (month - 1).
 */
data class Purchase(
    val id: Long,
    val name: String,
    /** One cuota, in cents. */
    val cuotaCents: Long,
    val count: Int,
    /** The month of the first cuota. */
    val firstMonth: Int,
) {
    val lastMonth: Int get() = firstMonth + count - 1

    /** Which cuota falls in [month] (1 = the first), or null when none does. */
    fun numberIn(month: Int): Int? = if (month in firstMonth..lastMonth) month - firstMonth + 1 else null

    /** Cuotas still to pay from [month] on, that month's included. */
    fun leftFrom(month: Int): Int = when {
        month <= firstMonth -> count
        month > lastMonth -> 0
        else -> lastMonth - month + 1
    }

    fun finishedBefore(month: Int): Boolean = lastMonth < month
}

object Months {
    fun of(y: Int, m: Int): Int = y * 12 + (m - 1)
    fun of(ym: YearMonth): Int = of(ym.year, ym.monthValue)
    fun toYearMonth(month: Int): YearMonth = YearMonth.of(Math.floorDiv(month, 12), Math.floorMod(month, 12) + 1)
    fun now(): Int = of(YearMonth.now())
    /** Months a purchase may start in: well around today, so a typo can't make a year 9999. */
    val RANGE = of(2000, 1)..of(2100, 12)
}

object Plan {
    /** What is due in [month], in cents. */
    fun dueIn(list: List<Purchase>, month: Int): Long = list.sumOf { if (it.numberIn(month) != null) it.cuotaCents else 0L }

    /** What is left to pay from [month] on, that month included, in cents. */
    fun leftFrom(list: List<Purchase>, month: Int): Long = list.sumOf { it.cuotaCents * it.leftFrom(month) }

    /** The month after which nothing is due any more, or null when nothing is due from [month] on. */
    fun freeFrom(list: List<Purchase>, month: Int): Int? = list.filter { !it.finishedBefore(month) }.maxOfOrNull { it.lastMonth + 1 }

    /** Running ones first (the one ending soonest on top), then those not started, then finished ones (latest first). */
    fun sorted(list: List<Purchase>, month: Int): List<Purchase> = list.sortedWith(
        compareBy<Purchase>({ if (it.numberIn(month) != null) 0 else if (it.firstMonth > month) 1 else 2 },
            { if (it.finishedBefore(month)) -it.lastMonth else it.lastMonth }, { it.name.lowercase() }, { it.id })
    )
}

/**
 * Text someone typed, made safe to show and store (APP-RULES 15): control, direction-changing and zero-width
 * characters go (emoji joiners stay), runs of spaces become one, and it is cut to [max] characters.
 */
fun cleanName(s: String, max: Int = 80): String {
    val b = StringBuilder()
    s.codePoints().forEach { cp ->
        val keep = cp == 0x200D || when (Character.getType(cp).toByte()) {
            Character.FORMAT, Character.CONTROL, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR,
            Character.UNASSIGNED, Character.PRIVATE_USE, Character.SURROGATE -> false
            else -> true
        }
        if (keep) b.appendCodePoint(cp) else if (cp == '\n'.code || cp == '\t'.code) b.append(' ')
    }
    val one = b.toString().replace(Regex("\\s+"), " ").trim()
    if (one.codePointCount(0, one.length) <= max) return one
    return one.substring(0, one.offsetByCodePoints(0, max)).trim()
}

/**
 * The purchases, one line each in [file], written whole to a temporary file and moved into place so a full phone or a
 * crash never leaves half a list.
 */
class Purchases(private val file: File) {
    /** One store per process: two activities must not overwrite each other. */
    object Shared {
        @Volatile private var p: Purchases? = null
        @Synchronized fun of(filesDir: File): Purchases = p ?: Purchases(File(filesDir, "purchases")).also { p = it }
    }

    companion object {
        const val MAX = 500
        const val BACKUP_HEAD = "Cuotas backup 1"
        const val MAX_IMPORT_CHARS = 1_000_000
        /** A cuota up to $ 100.000.000.000: far above anything real, far below what a Long holds times 120. */
        const val MAX_CENTS = 10_000_000_000_000L

        private fun line(p: Purchase) = listOf(p.id.toString(), Base64.getEncoder().encodeToString(p.name.toByteArray()),
            p.cuotaCents.toString(), p.count.toString(), p.firstMonth.toString()).joinToString("\t")

        /** A line read back, checked like anything typed (APP-RULES 10): a bad line is skipped, never half-read. */
        fun parse(l: String): Purchase? {
            val f = l.trim().split('\t')
            if (f.size != 5) return null
            val name = runCatching { String(Base64.getDecoder().decode(f[1])) }.getOrNull() ?: return null
            val p = Purchase(f[0].toLongOrNull() ?: return null, cleanName(name), f[2].toLongOrNull() ?: return null,
                f[3].toIntOrNull() ?: return null, f[4].toIntOrNull() ?: return null)
            return if (valid(p)) p else null
        }

        fun valid(p: Purchase): Boolean = p.name.isNotEmpty() && p.cuotaCents in 1..MAX_CENTS &&
            p.count in 1..Calc.MAX_COUNT && p.firstMonth in Months.RANGE
    }

    @Volatile private var cache: List<Purchase>? = null

    fun all(): List<Purchase> = cache ?: runCatching { if (file.exists()) file.readLines().mapNotNull(::parse) else emptyList() }
        .getOrDefault(emptyList()).also { cache = it }

    private fun save(list: List<Purchase>) {
        file.parentFile?.mkdirs()
        val tmp = File(file.path + ".tmp")
        tmp.writeText(list.joinToString("") { line(it) + "\n" })
        if (!tmp.renameTo(file)) { file.delete(); check(tmp.renameTo(file)) { "purchases not saved" } }
        cache = list
    }

    private fun nextId(): Long = maxOf(System.currentTimeMillis(), (all().maxOfOrNull { it.id } ?: 0L) + 1)

    /** Adds it, or replaces the one with the same id. False when it couldn't be written (a full phone) or isn't valid. */
    @Synchronized
    fun put(p: Purchase): Boolean = runCatching {
        val clean = p.copy(name = cleanName(p.name), id = if (p.id == 0L) nextId() else p.id)
        if (!valid(clean)) return false
        val rest = all().filterNot { it.id == clean.id }
        if (rest.size >= MAX) return false
        save(rest + clean)
    }.isSuccess

    @Synchronized
    fun remove(id: Long): Boolean = runCatching { save(all().filterNot { it.id == id }) }.isSuccess

    /** Undo of a remove: the same purchases come back (an id already here is left as it is). */
    @Synchronized
    fun restore(list: List<Purchase>): Boolean = runCatching {
        val have = all().map { it.id }.toSet()
        save((all() + list.filter { it.id !in have }).take(MAX))
    }.isSuccess

    /** The finished ones, removed together (Undo gives them back). */
    @Synchronized
    fun removeFinished(month: Int): List<Purchase> {
        val gone = all().filter { it.finishedBefore(month) }
        if (gone.isEmpty() || runCatching { save(all().filterNot { it.finishedBefore(month) }) }.isFailure) return emptyList()
        return gone
    }

    /** A file this app reads back with [restoreFrom]: plain text, not encrypted. */
    fun backup(): String = BACKUP_HEAD + "\n" + all().joinToString("") { line(it) + "\n" }

    /**
     * Adds the purchases in a backup that aren't here yet (same id = same purchase). How many were added, or null when
     * the text isn't a Cuotas backup.
     */
    @Synchronized
    fun restoreFrom(text: String): Int? {
        if (text.length > MAX_IMPORT_CHARS) return null
        val lines = text.lines()
        if (lines.firstOrNull()?.trim()?.removePrefix("﻿") != BACKUP_HEAD) return null
        val have = all().map { it.id }.toMutableSet()
        val add = lines.drop(1).mapNotNull(::parse).filter { have.add(it.id) }
        val room = (MAX - all().size).coerceAtLeast(0)
        val taken = add.take(room)
        if (taken.isEmpty()) return 0
        return if (runCatching { save(all() + taken) }.isSuccess) taken.size else null
    }
}

/** The one setting the app keeps: the monthly rate last used, so the next comparison starts from it. */
class Settings(private val file: File) {
    var lastRate: String
        get() = runCatching { if (file.exists()) file.readText().trim().take(12) else "" }.getOrDefault("")
        set(v) { runCatching { file.parentFile?.mkdirs(); file.writeText(v.trim().take(12)) } }
}
