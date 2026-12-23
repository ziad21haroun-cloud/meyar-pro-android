package com.meyarpro.app

import com.meyarpro.app.data.RepairOrderEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PhoneShopTests {

    @Test
    fun imeiLuhnValidationWorks() {
        assertTrue(PhoneShopLogic.isValidImei("490154203237518"))
        assertFalse(PhoneShopLogic.isValidImei("490154203237519"))
        assertFalse(PhoneShopLogic.isValidImei("12345"))
    }

    @Test
    fun warrantyExpiryCalculationWorks() {
        val soldAt = 1_700_000_000_000L
        val exp = PhoneShopLogic.computeWarrantyExpiry(soldAt, 12)
        assertTrue(PhoneShopLogic.isUnderWarranty(exp, soldAt + 1_000L))
        assertFalse(PhoneShopLogic.isUnderWarranty(exp, exp + 86_400_000L))
    }

    @Test
    fun repairReadyWhatsAppIncludesTicketAndCost() {
        val order = RepairOrderEntity(
            ticketNumber = "REP-1024",
            customerName = "أحمد",
            deviceModel = "Samsung A54",
            faultDescription = "تبديل شاشة",
            estimatedCost = BigDecimal("25000"),
            currency = "YER"
        )
        val msg = PhoneShopLogic.buildRepairReadyWhatsApp("معيار برو", order)
        assertTrue(msg.contains("REP-1024"))
        assertTrue(msg.contains("Samsung A54"))
        assertTrue(msg.contains("25,000"))
    }
}
