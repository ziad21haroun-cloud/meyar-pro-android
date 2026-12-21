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

    fun of(value: BigDecimal, currency: String = "YER"): BigDecimal =
        value.setScale(
            scaleCurrencies[currency.uppercase()] ?: 2,
            RoundingMode.HALF_UP
        )

    fun exact(value: BigDecimal): BigDecimal = value
    fun exact(value: Double): BigDecimal = BigDecimal.valueOf(value)

    fun sumExact(values: Iterable<BigDecimal>): BigDecimal =
        values.fold(BigDecimal.ZERO, BigDecimal::add)

    fun netExact(debits: Iterable<BigDecimal>, credits: Iterable<BigDecimal>): BigDecimal =
        sumExact(debits).subtract(sumExact(credits))

    fun sum(values: Iterable<BigDecimal>, currency: String = "YER"): BigDecimal =
        values.fold(BigDecimal.ZERO) { total, value -> total.add(of(value, currency)) }

    fun balance(debits: Iterable<BigDecimal>, credits: Iterable<BigDecimal>, currency: String = "YER"): BigDecimal =
        sum(debits, currency).subtract(sum(credits, currency))

    fun isBalanced(debits: Iterable<BigDecimal>, credits: Iterable<BigDecimal>, currency: String = "YER"): Boolean =
        balance(debits, credits, currency).compareTo(BigDecimal.ZERO) == 0

    fun isExactlyBalanced(debits: Iterable<BigDecimal>, credits: Iterable<BigDecimal>): Boolean =
        netExact(debits, credits).compareTo(BigDecimal.ZERO) == 0
}
