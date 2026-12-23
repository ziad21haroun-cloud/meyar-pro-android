package com.meyarpro.app

import com.meyarpro.app.data.ItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PosCalculationsTest {

    private val sampleItem = ItemEntity(
        id = 1,
        name = "عصير",
        retailPrice = BigDecimal("100"),
        wholesalePrice = BigDecimal("85"),
        baseUnit = "حبة",
        secondaryUnit = "كرتون",
        unitsPerSecondary = 12.0,
        secondaryRetailPrice = BigDecimal("1100"),
        secondaryWholesalePrice = BigDecimal.ZERO
    )

    @Test
    fun unitPriceAndBaseQuantityRespectWholesaleAndCartonConversion() {
        val pieceRetail = PosCartLine(1, 3.0, PosUnitMode.BASE)
        assertEquals(0, BigDecimal("100").compareTo(pieceRetail.unitPrice(sampleItem, PricingMode.RETAIL)))
        assertEquals(0, BigDecimal("300").compareTo(pieceRetail.lineTotal(sampleItem, PricingMode.RETAIL)))
        assertEquals(3.0, pieceRetail.baseQuantity(sampleItem), 0.0001)

        val cartonRetail = PosCartLine(1, 2.0, PosUnitMode.SECONDARY)
        assertEquals(0, BigDecimal("1100").compareTo(cartonRetail.unitPrice(sampleItem, PricingMode.RETAIL)))
        assertEquals(0, BigDecimal("2200").compareTo(cartonRetail.lineTotal(sampleItem, PricingMode.RETAIL)))
        assertEquals(24.0, cartonRetail.baseQuantity(sampleItem), 0.0001)

        // When secondary wholesale price is 0, fall back to wholesale base price * unitsPerSecondary
        assertEquals(0, BigDecimal("1020").compareTo(cartonRetail.unitPrice(sampleItem, PricingMode.WHOLESALE)))
    }

    @Test
    fun computePosTotalsHandlesDiscountsAndPaymentModes() {
        val cashPercent = computePosTotals(
            subtotal = BigDecimal("1000"),
            discountInput = BigDecimal("10"),
            discountIsPercent = true,
            paidInput = BigDecimal.ZERO,
            paymentMode = PosPaymentMode.CASH
        )
        assertEquals(0, BigDecimal("100").compareTo(cashPercent.discountAmount))
        assertEquals(0, BigDecimal("900").compareTo(cashPercent.netTotal))
        assertEquals(0, BigDecimal("900").compareTo(cashPercent.paidAmount))
        assertEquals(0, BigDecimal.ZERO.compareTo(cashPercent.remainingCredit))
        assertEquals("مدفوعة", cashPercent.status)

        val credit = computePosTotals(
            subtotal = BigDecimal("500"),
            discountInput = BigDecimal("600"),
            discountIsPercent = false,
            paidInput = BigDecimal("200"),
            paymentMode = PosPaymentMode.CREDIT
        )
        assertEquals(0, BigDecimal("500").compareTo(credit.discountAmount))
        assertEquals(0, BigDecimal.ZERO.compareTo(credit.netTotal))

        val mixed = computePosTotals(
            subtotal = BigDecimal("1000"),
            discountInput = BigDecimal("50"),
            discountIsPercent = false,
            paidInput = BigDecimal("400"),
            paymentMode = PosPaymentMode.MIXED
        )
        assertEquals(0, BigDecimal("950").compareTo(mixed.netTotal))
        assertEquals(0, BigDecimal("400").compareTo(mixed.paidAmount))
        assertEquals(0, BigDecimal("550").compareTo(mixed.remainingCredit))
        assertEquals("مدفوعة جزئياً", mixed.status)
    }

    @Test
    fun encodeRasterEscPosBuildsValidGsV0HeaderAndPixels() {
        val bytes = ThermalPrinter.encodeRasterEscPos(width = 8, height = 2) { x, y ->
            (x == 0 && y == 0) || (x == 7 && y == 1)
        }
        // ESC @ (2) + ESC a 1 (3) + GS v 0 0 xL xH yL yH (8) + 2 bytes pixels + feed/cut (7) = 22
        assertEquals(22, bytes.size)
        assertEquals(0x1B.toByte(), bytes[0])
        assertEquals(0x40.toByte(), bytes[1])
        assertEquals(0x1D.toByte(), bytes[5]) // GS
        assertEquals(0x76.toByte(), bytes[6]) // v
        assertEquals(0x30.toByte(), bytes[7]) // 0
        assertEquals(1.toByte(), bytes[9])    // xL = 1 byte wide
        assertEquals(2.toByte(), bytes[11])   // yL = 2 rows tall
        assertEquals(0x80.toByte(), bytes[13]) // row 0: leftmost pixel
        assertEquals(0x01.toByte(), bytes[14]) // row 1: rightmost pixel
        assertTrue(bytes.last() == 0x00.toByte())
    }
}
