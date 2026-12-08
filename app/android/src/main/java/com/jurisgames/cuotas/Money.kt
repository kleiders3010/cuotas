package com.jurisgames.cuotas

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Typed amounts and percentages, read the way people write them in Argentina ("150.000", "1.234,50", "2,5") and the
 * English way ("150,000", "2.5"), and shown in the device's own marks (APP-RULES 149, 163).
 */
object Money {
    /**
     * A number from what someone typed, or null when it can't be read. [decimalComma] is the device's own decimal mark
     * (true in Argentina): it settles a lone mark followed by exactly three digits ("1.500" is 1500 in Argentina, "1,500"
     * is 1500 in English). Spaces and a leading "$" are ignored; anything else that isn't a digit or a mark is refused.
     */
    fun parse(typed: String, decimalComma: Boolean): Double? {
        var s = typed.trim().removePrefix("$").replace(" ", "").replace(" ", "").replace("%", "")
        if (s.isEmpty() || s.any { !it.isDigit() && it != '.' && it != ',' }) return null
        if (s.any { it.isDigit() && it !in '0'..'9' }) return null // other scripts' digits: not ours to guess
        val dots = s.count { it == '.' }
        val commas = s.count { it == ',' }
        s = when {
            dots > 0 && commas > 0 -> {
                // the last mark is the decimal one; the other only groups thousands
                val dec = if (s.lastIndexOf('.') > s.lastIndexOf(',')) '.' else ','
                val group = if (dec == '.') ',' else '.'
                if (s.count { it == dec } > 1 || !groupsOk(s.substringBefore(dec), group)) return null
                s.replace(group.toString(), "").replace(dec, '.')
            }
            dots + commas == 0 -> s
            else -> {
                val mark = if (dots > 0) '.' else ','
                val n = dots + commas
                val after = s.substringAfterLast(mark)
                val isDecimal = when {
                    n > 1 -> false // "1.234.567": groups
                    after.length != 3 -> true // "2.5", "1234,50"
                    else -> (mark == ',') == decimalComma // "1.500": the device decides
                }
                if (isDecimal) s.replace(mark, '.')
                else { if (!groupsOk(s, mark)) return null; s.replace(mark.toString(), "") }
            }
        }
        if (s.startsWith('.')) s = "0$s"
        return s.toDoubleOrNull()
    }

    /** "1.234.567": a first group of 1-3 digits, then groups of exactly three. */
    private fun groupsOk(s: String, mark: Char): Boolean {
        val parts = s.split(mark)
        return parts.first().length in 1..3 && parts.drop(1).all { it.length == 3 }
    }

    fun decimalComma(locale: Locale = Locale.getDefault()): Boolean = DecimalFormatSymbols.getInstance(locale).decimalSeparator == ','

    /** "$ 150.000" in Argentina: whole pesos from 1.000 up, cents below when there are any. */
    fun format(v: Double, locale: Locale = Locale.getDefault()): String {
        val whole = abs(v) >= 1_000 || abs(v - v.roundToLong()) < 0.005
        val f = DecimalFormat(if (whole) "#,##0" else "#,##0.00", DecimalFormatSymbols.getInstance(locale))
        val s = f.format(abs(v))
        return (if (v < 0 && s.any { it in '1'..'9' }) "-" else "") + "$ " + s
    }

    /** "2,5 %": at most one decimal, none when it is whole. */
    fun percent(fraction: Double, locale: Locale = Locale.getDefault()): String =
        DecimalFormat("#,##0.#", DecimalFormatSymbols.getInstance(locale)).format(fraction * 100) + " %"

    /** Amounts in a file: whole cents, never a float that prints "0.30000000000000004". */
    fun cents(v: Double): Long = (v * 100).roundToLong()
}
