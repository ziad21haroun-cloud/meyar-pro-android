package com.meyarpro.app

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object AppLockSettings {
    private const val PREFERENCES = "app_security"
    private const val ENABLED = "lock_enabled"
    private const val BIOMETRIC_ENABLED = "biometric_enabled"
    private const val PIN_SALT = "pin_salt"
    private const val PIN_HASH = "pin_hash"
    private const val FAILED_ATTEMPTS = "failed_pin_attempts"
    private const val LOCKED_UNTIL = "pin_locked_until"
    private const val HASH_ITERATIONS = 120_000
    private const val SHORT_LOCKOUT_MILLIS = 30_000L
    private const val LONG_LOCKOUT_MILLIS = 300_000L

    sealed class PinVerification {
        object Success : PinVerification()
        object Invalid : PinVerification()
        data class TemporarilyLocked(val remainingSeconds: Long) : PinVerification()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getBoolean(ENABLED, false)

    fun hasPin(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).contains(PIN_HASH)

    fun isBiometricEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getBoolean(BIOMETRIC_ENABLED, false)

    fun resetFailedAttempts(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .remove(FAILED_ATTEMPTS)
            .remove(LOCKED_UNTIL)
            .apply()
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(ENABLED, enabled)
            .apply()
    }

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(BIOMETRIC_ENABLED, enabled)
            .apply()
    }

    fun setPin(context: Context, pin: String): Boolean {
        require(pin.matches(Regex("[0-9]{4,8}"))) { "استخدم رمزاً من 4 إلى 8 أرقام" }
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val hash = hashPin(pin, salt)
        val saved = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putBoolean(ENABLED, true)
            .remove(FAILED_ATTEMPTS)
            .remove(LOCKED_UNTIL)
            .commit()
        salt.fill(0)
        hash.fill(0)
        return saved
    }

    fun verifyPin(context: Context, pin: String): PinVerification {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lockedUntil = preferences.getLong(LOCKED_UNTIL, 0)
        if (lockedUntil > now) {
            return PinVerification.TemporarilyLocked((lockedUntil - now + 999) / 1_000)
        }
        val storedSalt = preferences.getString(PIN_SALT, null) ?: return PinVerification.Invalid
        val storedHash = preferences.getString(PIN_HASH, null) ?: return PinVerification.Invalid
        val salt = Base64.decode(storedSalt, Base64.NO_WRAP)
        val expected = Base64.decode(storedHash, Base64.NO_WRAP)
        val actual = hashPin(pin, salt)
        val valid = try {
            MessageDigest.isEqual(expected, actual)
        } finally {
            salt.fill(0)
            expected.fill(0)
            actual.fill(0)
        }
        if (valid) {
            preferences.edit().remove(FAILED_ATTEMPTS).remove(LOCKED_UNTIL).apply()
            return PinVerification.Success
        }
        val failedAttempts = preferences.getInt(FAILED_ATTEMPTS, 0) + 1
        val lockoutDuration = when {
            failedAttempts >= 10 -> LONG_LOCKOUT_MILLIS
            failedAttempts >= 5 -> SHORT_LOCKOUT_MILLIS
            else -> 0L
        }
        preferences.edit()
            .putInt(FAILED_ATTEMPTS, failedAttempts)
            .putLong(LOCKED_UNTIL, now + lockoutDuration)
            .apply()
        return if (lockoutDuration > 0) {
            PinVerification.TemporarilyLocked(lockoutDuration / 1_000)
        } else {
            PinVerification.Invalid
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, HASH_ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }
}
