package com.meyarpro.app

import java.math.BigDecimal
import java.math.MathContext

internal operator fun BigDecimal.compareTo(other: Double): Int =
    compareTo(BigDecimal.valueOf(other))

internal operator fun BigDecimal.compareTo(other: Int): Int =
    compareTo(BigDecimal.valueOf(other.toLong()))

internal operator fun BigDecimal.plus(other: BigDecimal): BigDecimal =
    add(other)

internal operator fun BigDecimal.minus(other: BigDecimal): BigDecimal =
    subtract(other)

internal operator fun BigDecimal.times(other: BigDecimal): BigDecimal =
    multiply(other)

internal operator fun BigDecimal.div(other: BigDecimal): BigDecimal =
    divide(other, MathContext.DECIMAL128)

internal operator fun BigDecimal.plus(other: Double): BigDecimal =
    add(BigDecimal.valueOf(other))

internal operator fun BigDecimal.minus(other: Double): BigDecimal =
    subtract(BigDecimal.valueOf(other))

internal operator fun BigDecimal.times(other: Double): BigDecimal =
    multiply(BigDecimal.valueOf(other))

internal operator fun BigDecimal.div(other: Double): BigDecimal =
    divide(BigDecimal.valueOf(other), MathContext.DECIMAL128)

internal operator fun Double.times(other: BigDecimal): BigDecimal =
    other.multiply(BigDecimal.valueOf(this))

internal fun BigDecimal.coerceAtLeast(minimum: Double): BigDecimal =
    if (compareTo(minimum) < 0) BigDecimal.valueOf(minimum) else this

internal fun BigDecimal.coerceAtLeast(minimum: Int): BigDecimal =
    if (compareTo(minimum) < 0) BigDecimal.valueOf(minimum.toLong()) else this

internal fun BigDecimal.isFinite(): Boolean = true
