package com.meyarpro.app.cloud

import android.content.Context
import android.util.Base64
import com.meyarpro.app.BuildConfig
import java.math.BigInteger
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.RSAPublicKeySpec
import java.util.Base64 as JavaBase64
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject

data class LicenseSnapshot(
    val status: String,
    val trialUsed: Int,
    val trialLimit: Int,
    val validUntil: String,
    val signatureValid: Boolean,
    val deviceMatches: Boolean,
    val canWrite: Boolean,
    val localTrial: Boolean = false
)

object LicenseVerifier {
    private const val PREFS = "verified_license"
    private const val LICENSE = "signed_license"
    private const val LOCAL_TRIAL_USED = "local_trial_used"
    private const val LOCAL_TRIAL_LIMIT = 250
    private val _accessDeniedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val accessDeniedEvents = _accessDeniedEvents.asSharedFlow()

    fun verifyAndCache(context: Context, response: JSONObject) {
        val publicJwk = BuildConfig.LICENSE_PUBLIC_JWK
        require(publicJwk.isNotBlank()) {
            "أضف المفتاح العام LICENSE_PUBLIC_JWK إلى local.properties"
        }
        val keyJson = JSONObject(publicJwk)
        val decoder = JavaBase64.getUrlDecoder()
        val modulus = BigInteger(1, decoder.decode(keyJson.getString("n")))
        val exponent = BigInteger(1, decoder.decode(keyJson.getString("e")))
        val publicKey = KeyFactory.getInstance("RSA")
            .generatePublic(RSAPublicKeySpec(modulus, exponent))
        val verifier = Signature.getInstance("SHA256withRSA")
        verifier.initVerify(publicKey)
        verifier.update(canonicalLicense(response).toByteArray(Charsets.UTF_8))
        val signature = Base64.decode(response.getString("signature"), Base64.DEFAULT)
        require(verifier.verify(signature)) { "توقيع الترخيص غير صالح" }
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val editor = preferences.edit()
            .putString(LICENSE, response.toString())
        if (response.optString("status") == "trial") {
            editor.putInt(
                LOCAL_TRIAL_USED,
                maxOf(preferences.getInt(LOCAL_TRIAL_USED, 0), response.optInt("trial_used"))
            )
        }
        editor.apply()
    }

    fun canWrite(context: Context): Boolean {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = preferences.getString(LICENSE, null)
            ?: return localTrialAvailable(context)
        return try {
            val license = JSONObject(raw)
            if (license.getString("device_id") != DeviceIdentity.get(context)) return false
            val now = System.currentTimeMillis()
            val offlineUntil = parseIso(license.optString("offline_valid_until"))
            val validUntil = license.optString("valid_until").takeIf(String::isNotBlank)?.let(::parseIso)
            val active = license.optString("status") == "active" &&
                (validUntil == null || validUntil > now)
            val trial = license.optString("status") == "trial" &&
                effectiveTrialUsed(context, license.optInt("trial_used")) <
                license.optInt("trial_limit", 250)
            offlineUntil > now && (active || trial) && isValidSignature(license)
        } catch (_: Exception) {
            false
        }
    }

    fun status(context: Context): String? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(LICENSE, null) ?: return null
        return runCatching { JSONObject(raw).optString("status") }.getOrNull()
    }

    fun snapshot(context: Context): LicenseSnapshot? {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = preferences.getString(LICENSE, null)
        if (raw == null) {
            val used = preferences.getInt(LOCAL_TRIAL_USED, 0)
            val localTrial = !SupabaseApi.licenseConfigured
            val canWrite = localTrialAvailable(context)
            return LicenseSnapshot(
                status = when {
                    canWrite -> "trial"
                    localTrial && used >= LOCAL_TRIAL_LIMIT -> "expired"
                    else -> "inactive"
                },
                trialUsed = used,
                trialLimit = LOCAL_TRIAL_LIMIT,
                validUntil = "",
                signatureValid = false,
                deviceMatches = true,
                canWrite = canWrite,
                localTrial = localTrial
            )
        }
        return runCatching {
            val license = JSONObject(raw)
            val serverUsed = license.optInt("trial_used")
            LicenseSnapshot(
                status = license.optString("status"),
                trialUsed = if (license.optString("status") == "trial") {
                    effectiveTrialUsed(context, serverUsed)
                } else {
                    serverUsed
                },
                trialLimit = license.optInt("trial_limit", 250),
                validUntil = license.optString("valid_until").takeUnless { it == "null" }.orEmpty(),
                signatureValid = isValidSignature(license),
                deviceMatches = license.optString("device_id") == DeviceIdentity.get(context),
                canWrite = canWrite(context)
            )
        }.getOrNull()
    }

    fun requireWriteAccess(context: Context): Boolean {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = preferences.getString(LICENSE, null)
        if (raw == null) {
            if (recordLocalTrialOperation(context)) return true
        } else if (canWrite(context)) {
            val license = JSONObject(raw)
            if (license.optString("status") == "trial") {
                if (recordTrialOperation(
                        context,
                        license.optInt("trial_used"),
                        license.optInt("trial_limit", LOCAL_TRIAL_LIMIT)
                    )
                ) return true
            } else {
                return true
            }
        }
        val used = snapshot(context)?.trialUsed ?: preferences.getInt(LOCAL_TRIAL_USED, 0)
        val message = if (used >= LOCAL_TRIAL_LIMIT) {
            "تجاوز الحد، يرجى تفعيل التطبيق."
        } else {
            "تحقق من تفعيل التطبيق قبل حفظ البيانات."
        }
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
        _accessDeniedEvents.tryEmit(Unit)
        return false
    }

    private fun recordLocalTrialOperation(context: Context): Boolean {
        if (SupabaseApi.licenseConfigured) return false
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (preferences.getString(LICENSE, null) != null) return false
        return recordTrialOperation(context, 0, LOCAL_TRIAL_LIMIT)
    }

    @Synchronized
    private fun recordTrialOperation(context: Context, serverUsed: Int, limit: Int): Boolean {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val used = maxOf(preferences.getInt(LOCAL_TRIAL_USED, 0), serverUsed)
        if (used >= limit) return false
        return preferences.edit().putInt(LOCAL_TRIAL_USED, used + 1).commit()
    }

    private fun localTrialAvailable(context: Context): Boolean {
        if (SupabaseApi.licenseConfigured) return false
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return preferences.getString(LICENSE, null) == null &&
            preferences.getInt(LOCAL_TRIAL_USED, 0) < LOCAL_TRIAL_LIMIT
    }

    private fun effectiveTrialUsed(context: Context, serverUsed: Int): Int =
        maxOf(
            serverUsed,
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(LOCAL_TRIAL_USED, 0)
        )

    private fun isValidSignature(response: JSONObject): Boolean = try {
        val publicJwk = JSONObject(BuildConfig.LICENSE_PUBLIC_JWK)
        val decoder = JavaBase64.getUrlDecoder()
        val key = KeyFactory.getInstance("RSA").generatePublic(
            RSAPublicKeySpec(
                BigInteger(1, decoder.decode(publicJwk.getString("n"))),
                BigInteger(1, decoder.decode(publicJwk.getString("e")))
            )
        )
        Signature.getInstance("SHA256withRSA").run {
            initVerify(key)
            update(canonicalLicense(response).toByteArray(Charsets.UTF_8))
            verify(Base64.decode(response.getString("signature"), Base64.DEFAULT))
        }
    } catch (_: Exception) {
        false
    }

    private fun canonicalLicense(json: JSONObject): String = listOf(
        json.getString("device_id"),
        json.getString("status"),
        json.getInt("trial_used").toString(),
        json.getInt("trial_limit").toString(),
        json.optString("valid_until").takeUnless { it == "null" }.orEmpty(),
        json.getString("offline_valid_until")
    ).joinToString("|")

    private fun parseIso(value: String): Long = java.time.Instant.parse(value).toEpochMilli()
}
