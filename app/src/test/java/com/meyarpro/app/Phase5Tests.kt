package com.meyarpro.app

import com.meyarpro.app.data.RecurringExpenseEntity
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.math.BigDecimal
import java.util.Calendar

class Phase5Tests {

    @Test
    fun staffPinCryptoVerifiesValidAndRejectsInvalid() {
        val hash = StaffPinCrypto.hashPin("4829")
        assertTrue(StaffPinCrypto.verifyPin("4829", hash))
        assertFalse(StaffPinCrypto.verifyPin("1234", hash))
        assertFalse(StaffPinCrypto.verifyPin("4829", ""))
    }

    @Test
    fun rolePermissionsEnforceLeastPrivilege() {
        assertTrue(RolePermissions.canAccess("مدير", "الإعدادات"))
        assertTrue(RolePermissions.canAccess("كاشير", "الكاشير"))
        assertFalse(RolePermissions.canAccess("كاشير", "الإعدادات"))
        assertFalse(RolePermissions.canAccess("كاشير", "الميزانية العمومية"))
        assertTrue(RolePermissions.canAccess("محاسب", "الميزانية العمومية"))
        assertFalse(RolePermissions.canAccess("محاسب", "الفروع والموظفون"))
        assertTrue(RolePermissions.canAccess("مخزن", "المخازن"))
        assertFalse(RolePermissions.canAccess("مخزن", "تقارير الربح"))
        assertTrue(RolePermissions.canDelete("مدير"))
        assertFalse(RolePermissions.canDelete("كاشير"))
    }

    @Test
    fun backupCryptoRoundTripEncryptAndDecrypt() {
        val payload = "معيار برو — نسخة احتياطية تجريبية 12345".toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(payload, "StrongPass#1")
        val decrypted = BackupCrypto.decrypt(encrypted, "StrongPass#1")
        assertArrayEquals(payload, decrypted)
    }

    @Test(expected = IOException::class)
    fun backupCryptoRejectsWrongPassword() {
        val payload = "secret db bytes".toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(payload, "CorrectPass")
        BackupCrypto.decrypt(encrypted, "WrongPass")
    }

    @Test
    fun recurringExpenseDueChecksPeriodAndDay() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 15, 10, 0, 0)
        }
        val item = RecurringExpenseEntity(
            title = "إيجار المحل",
            amount = BigDecimal("50000"),
            dueDayOfMonth = 10,
            lastPostedPeriod = "2026-11"
        )
        assertTrue(isRecurringExpenseDue(item, cal.timeInMillis))
        assertFalse(isRecurringExpenseDue(item.copy(lastPostedPeriod = "2026-12"), cal.timeInMillis))
        assertFalse(isRecurringExpenseDue(item.copy(dueDayOfMonth = 20), cal.timeInMillis))
    }
}
