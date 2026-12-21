package com.meyarpro.app.cloud

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meyarpro.app.DeveloperContact
import com.meyarpro.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val ActivationGreen = Color(0xFF176B57)
private val ActivationRed = Color(0xFFB54735)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActivationScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit
) {
    val context = LocalContext.current
    val sessionStore = remember { SupabaseSessionStore(context) }
    val session = remember { mutableStateOf(sessionStore.load()) }
    val deviceId = remember { runCatching { DeviceIdentity.get(context) }.getOrNull() }
    var license by remember { mutableStateOf(LicenseVerifier.snapshot(context)) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val hasValidTrial = license?.let {
        it.status == "trial" && it.trialUsed < it.trialLimit && it.canWrite &&
            (it.localTrial || it.signatureValid && it.deviceMatches)
    } == true
    val isActivated = license?.let {
        it.signatureValid && it.deviceMatches && it.status == "active" && it.canWrite
    } == true
    val used = license?.trialUsed ?: 0
    val limit = license?.trialLimit ?: 250
    val licenseExpired = license?.let { current ->
        current.status == "expired" || runCatching {
            current.validUntil.isNotBlank() &&
                java.time.Instant.parse(current.validUntil).toEpochMilli() <= System.currentTimeMillis()
        }.getOrDefault(false)
    } == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تفعيل التطبيق", color = ActivationGreen, fontWeight = FontWeight.Bold) },
                navigationIcon = { TextButton(onClick = onBack) { Text("→", color = ActivationGreen) } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_meyar_logo),
                contentDescription = "شعار معيار برو",
                modifier = Modifier.size(72.dp)
            )
            Text("معيار برو", color = ActivationGreen, fontWeight = FontWeight.Bold, fontSize = 23.sp)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isActivated) {
                        Text("✓ مفعل", color = ActivationGreen, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        if (license?.validUntil?.isNotBlank() == true) {
                            Text("صالح حتى: ${license?.validUntil}", color = Color.Gray)
                        }
                    } else if (hasValidTrial) {
                        Text("✓ الفترة التجريبية فعالة", color = ActivationGreen, fontWeight = FontWeight.Bold)
                    } else if (used >= limit) {
                        Text("انتهت الفترة التجريبية", color = ActivationRed, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    } else {
                        Text("غير مفعل", color = ActivationRed, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                    Text("العمليات المستخدمة: $used من $limit")
                    Text("العمليات المتبقية: ${(limit - used).coerceAtLeast(0)}")
                    if (!hasValidTrial && !isActivated && (used >= limit || licenseExpired)) {
                        Text(
                            "تجاوز الحد، يرجى تفعيل التطبيق",
                            color = ActivationRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text("رقم الجهاز الفعلي (Android ID)", modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = deviceId ?: "تعذر قراءة معرّف Android",
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(
                enabled = deviceId != null,
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText("Android ID", deviceId.orEmpty()))
                    message = "تم نسخ معرّف الجهاز"
                }
            ) { Text("نسخ معرّف الجهاز", color = ActivationGreen) }

            Button(
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (deviceId == null) {
                        message = "تعذر قراءة معرّف Android على هذا الجهاز"
                    } else if (!SupabaseApi.configured) {
                        message = "اتصال Supabase غير مُهيأ؛ أضف SUPABASE_URL وSUPABASE_PUBLISHABLE_KEY أو SUPABASE_ANON_KEY."
                    } else if (!SupabaseApi.licenseConfigured) {
                        message = "تم إعداد Supabase، لكن التحقق من الترخيص يحتاج LICENSE_PUBLIC_JWK."
                    } else if (session.value == null) {
                        onLogin()
                    } else {
                        busy = true
                        scope.launch {
                            try {
                                val verified = withContext(Dispatchers.IO) {
                                    val validSession = SupabaseApi.validSession(sessionStore)
                                    JSONObject(
                                        SupabaseApi.request(
                                            path = "/functions/v1/activation",
                                            method = "POST",
                                            body = JSONObject().put("device_id", deviceId).toString(),
                                            bearer = validSession.accessToken
                                        )
                                    ).also { LicenseVerifier.verifyAndCache(context, it) }
                                }
                                license = LicenseVerifier.snapshot(context)
                                message = when (verified.optString("status")) {
                                    "active" -> "تم التحقق من التفعيل بنجاح."
                                    "trial" -> "الفترة التجريبية: ${verified.optInt("trial_used")} من ${verified.optInt("trial_limit", 250)} عملية."
                                    else -> "تجاوز الحد، يرجى تفعيل التطبيق"
                                }
                            } catch (error: Exception) {
                                message = SupabaseApi.userFacingError(error, "تعذر التحقق من التفعيل")
                            } finally {
                                busy = false
                            }
                        }
                    }
                }
            ) {
                if (busy) CircularProgressIndicator(color = Color.White)
                else Text(if (session.value == null) "تسجيل الدخول للتحقق" else "تحقق الآن")
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val id = deviceId
                    if (id == null) {
                        message = "تعذر قراءة معرّف Android على هذا الجهاز"
                    } else {
                        val model = android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL
                        val text = Uri.encode(
                            "مرحباً، أحتاج تفعيل تطبيق معيار برو.\nرقم الجهاز الفعلي (Android ID): $id\nالجهاز: $model"
                        )
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://wa.me/${DeveloperContact.PHONE}?text=$text")
                        )
                        runCatching { context.startActivity(intent) }
                            .onFailure { message = "تعذر فتح واتساب: ${it.message.orEmpty()}" }
                    }
                }
            ) { Text("طلب اشتراك أو تفعيل عبر واتساب", color = Color.White) }

            if (session.value == null && SupabaseApi.configured) {
                TextButton(onClick = onLogin) { Text("تسجيل الدخول إلى الحساب السحابي", color = ActivationGreen) }
            }
            if (message.isNotBlank()) {
                Text(message, modifier = Modifier.fillMaxWidth(), color = ActivationGreen, textAlign = TextAlign.Center)
            }
            Text(
                "للتفعيل اليدوي، أرسل معرّف الجهاز إلى ${DeveloperContact.NAME}.",
                color = Color.Gray,
                textAlign = TextAlign.Center,
                fontSize = 12.sp
            )
        }
    }
}
