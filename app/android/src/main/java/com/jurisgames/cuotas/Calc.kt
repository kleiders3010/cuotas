package com.jurisgames.cuotas

import kotlin.math.abs
import kotlin.math.pow

/**
 * Cash or installments ("contado o cuotas"): what the installments are worth in today's money when prices go up by
 * [Input.monthlyRate] every month, and which way is cheaper. Plain arithmetic, no Android, so it is unit tested.
 *
 * Each cuota is discounted by the months until it is paid: with a card the first one comes with next month's
 * statement (month 1), in a shop's own plan it is often paid today (month 0).
 */
object Calc {
    data class Input(
        /** What paying everything now costs. */
        val cash: Double,
        /** One cuota. */
        val cuota: Double,
        val count: Int,
        /** Expected price rise per month as a fraction (2.5 % = 0.025). */
        val monthlyRate: Double,
        val firstToday: Boolean = false,
    )

    enum class Best { CUOTAS, CASH, SAME }

    data class Result(
        /** The cuotas in today's money. */
        val presentValue: Double,
        /** The cuotas added up, as written on the ticket. */
        val total: Double,
        /** How much more the cuotas add up to than cash, as a fraction (0.2 = 20 % more); negative = cuotas cost less. */
        val surcharge: Double,
        /** Cash minus the cuotas' value today: above zero the cuotas save this much. */
        val saving: Double,
        /**
         * The monthly rate at which both ways cost the same: above it the cuotas are cheaper. 0 when the cuotas add up
         * to no more than cash (cheaper at any rate); null when no rate up to [MAX_RATE] makes them cheaper.
         */
        val breakEven: Double?,
        val best: Best,
    )

    /** Rates read beyond this are not prices going up any more: 1000 % a month. */
    const val MAX_RATE = 10.0
    const val MAX_COUNT = 120

    fun presentValue(cuota: Double, count: Int, rate: Double, firstToday: Boolean): Double {
        val shift = if (firstToday) 0 else 1
        var sum = 0.0
        for (k in 0 until count) sum += cuota / (1 + rate).pow(k + shift)
        return sum
    }

    /** Under this difference both ways cost the same: half a peso, or 0.1 % of the price. */
    fun tolerance(cash: Double): Double = maxOf(0.5, cash * 0.001)

    fun compare(i: Input): Result {
        require(i.count in 1..MAX_COUNT && i.cash > 0 && i.cuota > 0 && i.monthlyRate > -1)
        val pv = presentValue(i.cuota, i.count, i.monthlyRate, i.firstToday)
        val total = i.cuota * i.count
        val saving = i.cash - pv
        val best = when {
            abs(saving) < tolerance(i.cash) -> Best.SAME
            saving > 0 -> Best.CUOTAS
            else -> Best.CASH
        }
        return Result(pv, total, total / i.cash - 1, saving, breakEven(i), best)
    }

    /** The rate where the cuotas' value today equals cash (bisection: the value only falls as the rate rises). */
    fun breakEven(i: Input): Double? {
        val f = { r: Double -> presentValue(i.cuota, i.count, r, i.firstToday) - i.cash }
        if (f(0.0) <= 0) return 0.0
        if (f(MAX_RATE) > 0) return null
        var lo = 0.0
        var hi = MAX_RATE
        repeat(200) {
            val mid = (lo + hi) / 2
            if (f(mid) > 0) lo = mid else hi = mid
        }
        return (lo + hi) / 2
    }

    /** A cash price from a list price and a cash discount in percent ("20 % off paying cash"). */
    fun cashFromDiscount(listPrice: Double, discountPercent: Double): Double = listPrice * (1 - discountPercent / 100)
}
