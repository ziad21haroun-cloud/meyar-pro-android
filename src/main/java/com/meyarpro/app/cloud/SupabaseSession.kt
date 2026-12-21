package com.meyarpro.app.cloud

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.provider.Settings
import android.util.Base64
import com.meyarpro.app.BuildConfig
import java.net.HttpURLConnection
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.URL
import java.security.KeyStore
import javax.net.ssl.SSLException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

data class UserSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
    val userId: String
)

object DeviceIdentity {
    fun get(context: Context): String {
        val deviceId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        )?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("تعذر قراءة معرّف Android الآمن لهذا الجهاز")
        val preferences = context.getSharedPreferences("cloud_sync", Context.MODE_PRIVATE)
        val previousId = preferences.getString("device_id", null)
        if (previousId != null && previousId != deviceId) {
            preferences.edit().putString("legacy_device_id", previousId).apply()
        }
        preferences.edit().putString("device_id", deviceId).apply()
        return deviceId
    }
}

class SupabaseSessionStore(context: Context) {
    private val preferences = context.getSharedPreferences("secure_session", Context.MODE_PRIVATE)
    private val alias = "meyar_supabase_session_key"

    @Synchronized
    fun save(session: UserSession) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(
            JSONObject()
                .put("access_token", session.accessToken)
                .put("refresh_token", session.refreshToken)
                .put("expires_at", session.expiresAtMillis)
                .put("user_id", session.userId)
                .toString()
                .toByteArray(Charsets.UTF_8)
        )
        preferences.edit()
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("session", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    @Synchronized
    fun load(): UserSession? = try {
        val iv = preferences.getString("iv", null) ?: return null
        val value = preferences.getString("session", null) ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
        )
        val json = JSONObject(
            String(Base64.decode(value, Base64.NO_WRAP).let(cipher::doFinal), Charsets.UTF_8)
        )
        UserSession(
            accessToken = json.getString("access_token"),
            refreshToken = json.getString("refresh_token"),
            expiresAtMillis = json.getLong("expires_at"),
            userId = json.getString("user_id")
        )
    } catch (error: Exception) {
        clear()
        null
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}

object SupabaseApi {
    val apiKey: String
        get() = BuildConfig.SUPABASE_PUBLISHABLE_KEY.takeIf(String::isNotBlank)
            ?: BuildConfig.SUPABASE_ANON_KEY

    val configuredHost: String?
        get() = runCatching { URL(BuildConfig.SUPABASE_URL).host.takeIf(String::isNotBlank) }.getOrNull()

    val configured: Boolean
        get() = configuredHost != null &&
            BuildConfig.SUPABASE_URL.startsWith("https://") &&
            apiKey.isNotBlank()

    val licenseConfigured: Boolean
        get() = configured && BuildConfig.LICENSE_PUBLIC_JWK.isNotBlank()

    fun userFacingError(error: Throwable, fallback: String): String {
        generateSequence(error) { it.cause }.forEach { cause ->
            when (cause) {
                is UnknownHostException -> return "تعذر العثور على خادم Supabase. تحقق من رابط المشروع واتصال الإنترنت أو DNS."
                is SocketTimeoutException -> return "انتهت مهلة الاتصال بخادم Supabase. تحقق من الإنترنت وحاول مرة أخرى."
                is ConnectException -> return "تعذر الاتصال بخادم Supabase. تحقق من الشبكة وحالة الخدمة."
                is SSLException -> return "تعذر إنشاء اتصال آمن بخادم Supabase. تحقق من إعدادات الشبكة والوقت والتاريخ."
                is java.io.IOException -> return "تعذر تبادل البيانات مع Supabase. تحقق من اتصال الإنترنت وحاول مجدداً."
            }
        }
        val message = error.message.orEmpty()
        return if (message.startsWith("فشل الاتصال بالخادم")) message else fallback
    }

    fun signIn(email: String, password: String): UserSession {
        val response = request(
            path = "/auth/v1/token?grant_type=password",
            method = "POST",
            body = JSONObject().put("email", email).put("password", password).toString(),
            bearer = apiKey
        )
        return sessionFrom(response)
    }

    fun signUp(email: String, password: String, fullName: String, phone: String): UserSession? {
        val response = request(
            path = "/auth/v1/signup",
            method = "POST",
            body = JSONObject()
                .put("email", email)
                .put("password", password)
                .put("data", JSONObject().put("full_name", fullName).put("phone", phone))
                .toString(),
            bearer = apiKey
        )
        val json = JSONObject(response)
        return if (json.optString("access_token").isNotBlank()) sessionFrom(response) else null
    }

    fun refresh(session: UserSession): UserSession {
        val response = request(
            path = "/auth/v1/token?grant_type=refresh_token",
            method = "POST",
            body = JSONObject().put("refresh_token", session.refreshToken).toString(),
            bearer = apiKey
        )
        return sessionFrom(response, session.userId)
    }

    fun validSession(store: SupabaseSessionStore): UserSession {
        val current = store.load() ?: throw IllegalStateException("سجّل الدخول إلى حسابك أولاً")
        if (current.expiresAtMillis > System.currentTimeMillis() + 60_000) return current
        return refresh(current).also(store::save)
    }

    fun request(
        path: String,
        method: String,
        body: String? = null,
        bearer: String,
        prefer: String? = null
    ): String {
        check(configured) {
            "أضف SUPABASE_URL وSUPABASE_PUBLISHABLE_KEY أو SUPABASE_ANON_KEY إلى local.properties ثم أعد مزامنة Gradle"
        }
        try {
            val base = BuildConfig.SUPABASE_URL.trimEnd('/')
            val connection = (URL("$base$path").openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 20_000
                readTimeout = 30_000
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer $bearer")
                setRequestProperty("Accept", "application/json")
                if (prefer != null) setRequestProperty("Prefer", prefer)
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
            }
            try {
                if (body != null) {
                    connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (status !in 200..299) {
                    val detail = runCatching { JSONObject(response).optString("message") }.getOrNull()
                    throw IllegalStateException(detail?.takeIf(String::isNotBlank) ?: "فشل الاتصال بالخادم ($status)")
                }
                return response
            } finally {
                connection.disconnect()
            }
        } catch (error: UnknownHostException) {
            throw IllegalStateException(userFacingError(error, "تعذر الاتصال بخادم Supabase"), error)
        } catch (error: SocketTimeoutException) {
            throw IllegalStateException(userFacingError(error, "تعذر الاتصال بخادم Supabase"), error)
        } catch (error: ConnectException) {
            throw IllegalStateException(userFacingError(error, "تعذر الاتصال بخادم Supabase"), error)
        } catch (error: SSLException) {
            throw IllegalStateException(userFacingError(error, "تعذر الاتصال بخادم Supabase"), error)
        } catch (error: java.io.IOException) {
            throw IllegalStateException(userFacingError(error, "تعذر الاتصال بخادم Supabase"), error)
        }
    }

    private fun sessionFrom(response: String, fallbackUserId: String = ""): UserSession {
        val json = JSONObject(response)
        val expiresAt = json.optLong("expires_at", 0L).let {
            if (it > 0) it * 1000 else System.currentTimeMillis() + json.optLong("expires_in", 3600L) * 1000
        }
        return UserSession(
            accessToken = json.getString("access_token"),
            refreshToken = json.getString("refresh_token"),
            expiresAtMillis = expiresAt,
            userId = json.optJSONObject("user")?.optString("id")?.takeIf(String::isNotBlank)
                ?: fallbackUserId.takeIf(String::isNotBlank)
                ?: throw IllegalStateException("لم يرجع الخادم هوية المستخدم")
        )
    }
}
