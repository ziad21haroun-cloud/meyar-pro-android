package com.meyarpro.app

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure JVM helper for staff PIN hashing/verification (PBKDF2-HMAC-SHA256)
 * and role-based permission checks.
 */
internal object StaffPinCrypto {
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256

    fun hashPin(pin: String): String {
        val clean = pin.trim()
        require(clean.matches(Regex("[0-9]{4,8}"))) { "رمز PIN يجب أن يكون من 4 إلى 8 أرقام" }
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val derived = derive(clean, salt)
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val hashHex = derived.joinToString("") { "%02x".format(it) }
        salt.fill(0)
        derived.fill(0)
        return "v1:$ITERATIONS:$saltHex:$hashHex"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        val parts = storedHash.split(":")
        if (parts.size != 4 || parts[0] != "v1") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = hexToBytes(parts[2]) ?: return false
        val expected = hexToBytes(parts[3]) ?: return false
        val actual = derive(pin.trim(), salt, iterations)
        return try {
            MessageDigest.isEqual(expected, actual)
        } finally {
            salt.fill(0)
            expected.fill(0)
            actual.fill(0)
        }
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int = ITERATIONS): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return runCatching {
            ByteArray(hex.length / 2) { idx ->
                hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}

internal enum class StaffRoleType(val arabicName: String) {
    MANAGER("مدير"),
    ACCOUNTANT("محاسب"),
    CASHIER("كاشير"),
    WAREHOUSE("مخزن");

    companion object {
        fun fromArabic(name: String): StaffRoleType =
            entries.firstOrNull { it.arabicName == name.trim() } ?: MANAGER
    }
}

internal object RolePermissions {
    private val cashierAllowed = setOf(
        "الرئيسية", "الفواتير والكاشير", "فاتورة جديدة", "الكاشير",
        "الأصناف", "العملاء", "إضافة عميل", "البحث السريع",
        "سند جديد", "سند قبض", "الحركة اليومية", "الإشعارات",
        "محلات الهواتف والصيانة", "تواصل معنا", "مقترحات",
        "شروط الخدمة", "سياسة الخصوصية", "تحديث التطبيق"
    )
    private val warehouseAllowed = setOf(
        "الرئيسية", "الأصناف", "إضافة صنف", "المخازن", "البحث السريع",
        "الحركة اليومية", "تصدير واستيراد Excel", "الإشعارات",
        "محلات الهواتف والصيانة", "تواصل معنا", "مقترحات",
        "شروط الخدمة", "سياسة الخصوصية"
    )
    private val accountantAllowed = cashierAllowed + setOf(
        "لوحة المعلومات", "تقارير الربح", "الميزانية العمومية", "أعمار الديون",
        "الموردون", "الموظفون", "الديون", "دليل الحسابات", "كشف حساب",
        "قيود يومية", "صناديق النقدية", "صندوق نقدي", "حوالة جديدة", "صرف عملات",
        "سند صرف", "المصروفات والرواتب", "تصدير واستيراد Excel", "العملات",
        "سجل التعديلات", "المخازن"
    )

    fun canAccess(role: String, screen: String): Boolean {
        return when (StaffRoleType.fromArabic(role)) {
            StaffRoleType.MANAGER -> true
            StaffRoleType.ACCOUNTANT -> screen in accountantAllowed
            StaffRoleType.CASHIER -> screen in cashierAllowed
            StaffRoleType.WAREHOUSE -> screen in warehouseAllowed
        }
    }

    fun canDelete(role: String): Boolean =
        StaffRoleType.fromArabic(role) == StaffRoleType.MANAGER

    fun canManageSettings(role: String): Boolean =
        StaffRoleType.fromArabic(role) == StaffRoleType.MANAGER

    fun canCloseYear(role: String): Boolean =
        StaffRoleType.fromArabic(role) in setOf(StaffRoleType.MANAGER, StaffRoleType.ACCOUNTANT)
}

internal object ActiveBranchAndStaffPrefs {
    private const val PREFS = "meyar_org_session"
    private const val KEY_BRANCH_ID = "active_branch_sync_id"
    private const val KEY_BRANCH_NAME = "active_branch_name"
    private const val KEY_STAFF_NAME = "active_staff_name"
    private const val KEY_STAFF_ROLE = "active_staff_role"

    fun activeBranchId(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_BRANCH_ID, "") ?: ""

    fun activeBranchName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_BRANCH_NAME, "الفرع الرئيسي") ?: "الفرع الرئيسي"

    fun setActiveBranch(context: Context, syncId: String, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_BRANCH_ID, syncId)
            .putString(KEY_BRANCH_NAME, name)
            .apply()
    }

    fun activeStaffName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_STAFF_NAME, "المدير العام") ?: "المدير العام"

    fun activeStaffRole(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_STAFF_ROLE, "مدير") ?: "مدير"

    fun setActiveStaff(context: Context, name: String, role: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_STAFF_NAME, name)
            .putString(KEY_STAFF_ROLE, role)
            .apply()
    }
}
