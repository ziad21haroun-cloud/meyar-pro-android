package com.meyarpro.app

import android.content.Context
import android.net.Uri
import com.meyarpro.app.data.MeyarDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure JVM password-based AES-256-GCM encryption for backup files.
 * Wire format: MAGIC(8) | ITERATIONS(4) | SALT_LEN(1) | IV_LEN(1) | SALT | IV | CIPHERTEXT+TAG
 */
internal object BackupCrypto {
    private val MAGIC = "MEYARENC".toByteArray(Charsets.US_ASCII)
    private const val ITERATIONS = 120_000
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128

    fun encrypt(plainBytes: ByteArray, password: String): ByteArray {
        require(password.length >= 4) { "كلمة مرور التشفير يجب أن تكون 4 أحرف على الأقل" }
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt, ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        }
        val cipherText = cipher.doFinal(plainBytes)
        val buffer = ByteBuffer.allocate(MAGIC.size + 4 + 1 + 1 + salt.size + iv.size + cipherText.size)
        buffer.put(MAGIC)
        buffer.putInt(ITERATIONS)
        buffer.put(salt.size.toByte())
        buffer.put(iv.size.toByte())
        buffer.put(salt)
        buffer.put(iv)
        buffer.put(cipherText)
        return buffer.array()
    }

    fun decrypt(encryptedBytes: ByteArray, password: String): ByteArray {
        require(encryptedBytes.size > MAGIC.size + 6) { "ملف النسخة المشفّر غير صالح" }
        val buffer = ByteBuffer.wrap(encryptedBytes)
        val magic = ByteArray(MAGIC.size)
        buffer.get(magic)
        require(magic.contentEquals(MAGIC)) { "صيغة ملف النسخة المشفّر غير مدعومة" }
        val iterations = buffer.int
        require(iterations in 10_000..500_000) { "إعدادات التشفير في الملف غير صالحة" }
        val saltLen = buffer.get().toInt() and 0xFF
        val ivLen = buffer.get().toInt() and 0xFF
        require(buffer.remaining() > saltLen + ivLen) { "ملف النسخة المشفّر تالف" }
        val salt = ByteArray(saltLen).also { buffer.get(it) }
        val iv = ByteArray(ivLen).also { buffer.get(it) }
        val cipherText = ByteArray(buffer.remaining()).also { buffer.get(it) }
        val key = deriveKey(password, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        }
        return try {
            cipher.doFinal(cipherText)
        } catch (e: Exception) {
            throw IOException("كلمة المرور غير صحيحة أو الملف تالف", e)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        val bytes = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return SecretKeySpec(bytes, "AES")
    }
}

internal suspend fun createEncryptedBackup(
    context: Context,
    database: MeyarDatabase,
    password: String
): File = withContext(Dispatchers.IO) {
    val zipFile = createLocalBackup(context, database)
    try {
        val plain = zipFile.readBytes()
        val encrypted = BackupCrypto.encrypt(plain, password)
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val outFile = File(zipFile.parentFile, "meyar-pro-$timestamp.meyar")
        outFile.writeBytes(encrypted)
        outFile
    } finally {
        zipFile.delete()
    }
}

internal suspend fun restoreEncryptedBackup(
    context: Context,
    database: MeyarDatabase,
    uri: Uri,
    password: String
) = withContext(Dispatchers.IO) {
    val encryptedBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IOException("تعذر قراءة ملف النسخة المشفّر")
    val decryptedZip = BackupCrypto.decrypt(encryptedBytes, password)
    val tempZip = File(context.cacheDir, "meyar-dec-${System.currentTimeMillis()}.zip")
    try {
        tempZip.writeBytes(decryptedZip)
        restoreLocalBackup(context, database, Uri.fromFile(tempZip))
    } finally {
        tempZip.delete()
    }
}
