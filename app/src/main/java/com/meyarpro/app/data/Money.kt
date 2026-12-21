package com.meyarpro.app.data

import java.math.BigDecimal
import java.math.RoundingMode

object Money {
    private val scaleCurrencies = mapOf(
        "YER" to 0,
        "SAR" to 2,
        "USD" to 2,
        "JOD" to 3
    )

    fun of(value: Double, currency: String = "YER"): BigDecimal =
        BigDecimal.valueOf(value).setScale(
            scaleCurrencies[currency.uppercase()] ?: 2,
            RoundingMode.HALF_UP
        )

    fun exact(value: Double): BigDecimal = BigDecimal.valueOf(value)

    fun sumExact(values: Iterable<Double>): BigDecimal =
        values.fold(BigDecimal.ZERO) { total, value -> total.add(exact(value)) }

    fun netExact(debits: Iterable<Double>, credits: Iterable<Double>): BigDecimal =
        sumExact(debits).subtract(sumExact(credits))

    fun sum(values: Iterable<Double>, currency: String = "YER"): BigDecimal =
        values.fold(BigDecimal.ZERO) { total, value -> total.add(of(value, currency)) }

    fun balance(debits: Iterable<Double>, credits: Iterable<Double>, currency: String = "YER"): BigDecimal =
        sum(debits, currency).subtract(sum(credits, currency))

    fun isBalanced(debits: Iterable<Double>, credits: Iterable<Double>, currency: String = "YER"): Boolean =
        balance(debits, credits, currency).compareTo(BigDecimal.ZERO) == 0

    fun isExactlyBalanced(debits: Iterable<Double>, credits: Iterable<Double>): Boolean =
        netExact(debits, credits).setScale(8, RoundingMode.HALF_UP)
            .compareTo(BigDecimal.ZERO) == 0
}
