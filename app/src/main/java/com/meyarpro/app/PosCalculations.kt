package com.meyarpro.app

import com.meyarpro.app.data.ItemEntity
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

internal enum class PricingMode(val label: String) {
    RETAIL("مفرق"),
    WHOLESALE("جملة")
}

internal enum class PosUnitMode {
    BASE,
    SECONDARY
}

internal enum class PosPaymentMode(val label: String) {
    CASH("نقدي"),
    CREDIT("آجل"),
    MIXED("مختلط")
}

internal data class PosCartLine(
    val itemId: Long,
    val quantity: Double,
    val unitMode: PosUnitMode = PosUnitMode.BASE
) {
    fun baseQuantity(item: ItemEntity): Double =
        if (unitMode == PosUnitMode.SECONDARY && item.unitsPerSecondary > 1.0) {
            quantity * item.unitsPerSecondary
        } else {
            quantity
        }

    fun unitLabel(item: ItemEntity): String =
        if (unitMode == PosUnitMode.SECONDARY && item.unitsPerSecondary > 1.0) {
            item.secondaryUnit.ifBlank { "كرتون" }
        } else {
            item.baseUnit.ifBlank { "حبة" }
        }

    fun unitPrice(item: ItemEntity, pricingMode: PricingMode): BigDecimal {
        val baseUnitPrice = when (pricingMode) {
            PricingMode.WHOLESALE -> if (item.wholesalePrice > BigDecimal.ZERO) item.wholesalePrice else item.retailPrice
            PricingMode.RETAIL -> item.retailPrice
        }
        if (unitMode == PosUnitMode.SECONDARY && item.unitsPerSecondary > 1.0) {
            val explicitSecondary = when (pricingMode) {
                PricingMode.WHOLESALE -> item.secondaryWholesalePrice
                PricingMode.RETAIL -> item.secondaryRetailPrice
            }
            return if (explicitSecondary > BigDecimal.ZERO) {
                explicitSecondary
            } else {
                baseUnitPrice.multiply(BigDecimal.valueOf(item.unitsPerSecondary))
            }
        }
        return baseUnitPrice
    }

    fun lineTotal(item: ItemEntity, pricingMode: PricingMode): BigDecimal =
        unitPrice(item, pricingMode).multiply(BigDecimal.valueOf(quantity))
}

internal data class PosTotals(
    val subtotal: BigDecimal,
    val discountAmount: BigDecimal,
    val netTotal: BigDecimal,
    val paidAmount: BigDecimal,
    val remainingCredit: BigDecimal,
    val status: String
)

internal fun computePosTotals(
    subtotal: BigDecimal,
    discountInput: BigDecimal,
    discountIsPercent: Boolean,
    paidInput: BigDecimal,
    paymentMode: PosPaymentMode
): PosTotals {
    val safeSubtotal = subtotal.coerceAtLeast(BigDecimal.ZERO)
    val rawDiscount = if (discountIsPercent) {
        val pct = discountInput.coerceIn(BigDecimal.ZERO, BigDecimal("100"))
        safeSubtotal.multiply(pct).divide(BigDecimal("100"), MathContext.DECIMAL128)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .let { if (it.scale() < 0) it.setScale(0) else it }
    } else {
        discountInput.coerceAtLeast(BigDecimal.ZERO)
    }
    val discountAmount = rawDiscount.coerceAtMost(safeSubtotal)
    val netTotal = safeSubtotal.subtract(discountAmount).coerceAtLeast(BigDecimal.ZERO)

    val paidAmount = when (paymentMode) {
        PosPaymentMode.CASH -> netTotal
        PosPaymentMode.CREDIT -> BigDecimal.ZERO
        PosPaymentMode.MIXED -> paidInput.coerceIn(BigDecimal.ZERO, netTotal)
    }
    val remaining = netTotal.subtract(paidAmount).coerceAtLeast(BigDecimal.ZERO)
    val status = when {
        remaining.compareTo(BigDecimal.ZERO) == 0 -> "مدفوعة"
        paidAmount.compareTo(BigDecimal.ZERO) == 0 -> "آجلة"
        else -> "مدفوعة جزئياً"
    }
    return PosTotals(
        subtotal = safeSubtotal,
        discountAmount = discountAmount,
        netTotal = netTotal,
        paidAmount = paidAmount,
        remainingCredit = remaining,
        status = status
    )
}

internal fun BigDecimal.coerceIn(min: BigDecimal, max: BigDecimal): BigDecimal = when {
    this < min -> min
    this > max -> max
    else -> this
}

internal fun BigDecimal.coerceAtMost(max: BigDecimal): BigDecimal =
    if (this > max) max else this

internal fun BigDecimal.coerceAtLeast(min: BigDecimal): BigDecimal =
    if (this < min) min else this
