package com.meyarpro.app.cloud

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CloudAccountScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SupabaseSessionStore(context) }
    val session = remember { mutableStateOf(store.load()) }
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember {
        mutableStateOf(
            if (SupabaseApi.licenseConfigured) "المزامنة تعمل عند توفر الإنترنت."
            else if (SupabaseApi.configured) "تم إعداد اتصال Supabase. لإكمال المزامنة والتحقق من الترخيص أضف LICENSE_PUBLIC_JWK."
            else
                "أضف رابط Supabase ومفتاح anon إلى local.properties أولاً."
        )
    }
    LaunchedEffect(session.value != null) {
        while (session.value != null) {
            val status = context.getSharedPreferences("cloud_sync", 0)
                .getString("last_sync_status", null)
            if (status != null) message = status
            delay(1500)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الحساب السحابي والمزامنة") },
                navigationIcon = { TextButton(onClick = onBack) { Text("→") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!SupabaseApi.configured) {
                Text(message)
                Text("الإعداد المطلوب في local.properties:")
                Text("SUPABASE_URL=https://YOUR_PROJECT.supabase.co")
                Text("SUPABASE_PUBLISHABLE_KEY=YOUR_PUBLIC_KEY")
                Text("أو SUPABASE_ANON_KEY إذا كان مشروعك يستخدم المفتاح القديم")
                Text("LICENSE_PUBLIC_JWK={...}")
            } else if (session.value == null) {
                Text("خادم المشروع: ${SupabaseApi.configuredHost}")
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("الاسم للحساب الجديد") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف للحساب الجديد") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("البريد الإلكتروني") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val signedIn = withContext(Dispatchers.IO) {
                                    SupabaseApi.signIn(email.trim(), password)
                                }
                                bindOwner(context, signedIn)
                                store.save(signedIn)
                                session.value = signedIn
                                if (SupabaseApi.licenseConfigured) {
                                    SyncScheduler.schedule(context)
                                    SyncScheduler.syncNow(context)
                                    message = "تم تسجيل الدخول. ستبدأ المزامنة."
                                } else {
                                    message = "تم تسجيل الدخول إلى Supabase. أضف LICENSE_PUBLIC_JWK لبدء مزامنة البيانات."
                                }
                            } catch (error: Exception) {
                                message = SupabaseApi.userFacingError(error, "تعذر تسجيل الدخول")
                            } finally {
                                busy = false
                            }
                        }

                    }
                ) {
                    if (busy) CircularProgressIndicator() else Text("تسجيل الدخول والمزامنة")
                }
                TextButton(
                    enabled = !busy && email.isNotBlank() && password.length >= 6,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val registered = withContext(Dispatchers.IO) {
                                    SupabaseApi.signUp(email.trim(), password, fullName.trim(), phone.trim())
                                }
                                if (registered == null) {
                                    message = "تم إنشاء الحساب. أكّد بريدك الإلكتروني ثم سجّل الدخول."
                                } else {
                                    bindOwner(context, registered)
                                    store.save(registered)
                                    session.value = registered
                                    if (SupabaseApi.licenseConfigured) {
                                        SyncScheduler.schedule(context)
                                        SyncScheduler.syncNow(context)
                                        message = "تم إنشاء الحساب وتسجيل الدخول. بدأت المزامنة."
                                    } else {
                                        message = "تم إنشاء الحساب وتسجيل الدخول إلى Supabase. أضف LICENSE_PUBLIC_JWK لبدء المزامنة."
                                    }
                                }
                            } catch (error: Exception) {
                                message = SupabaseApi.userFacingError(error, "تعذر إنشاء الحساب")
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) { Text("إنشاء حساب جديد") }
            } else {
                Text("تم تسجيل الدخول. تحفظ الجلسة مشفّرة على هذا الجهاز.")
                val deviceId = remember { DeviceIdentity.get(context) }
                Text("معرّف الجهاز: $deviceId")
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard.setPrimaryClip(ClipData.newPlainText("Device ID", deviceId))
                        message = "تم نسخ معرّف الجهاز"
                    }
                ) { Text("نسخ معرّف الجهاز") }
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, deviceId)
                        }
                        context.startActivity(Intent.createChooser(share, "مشاركة معرّف الجهاز"))
                    }
                ) { Text("مشاركة معرّف الجهاز") }
                Button(
                    enabled = !busy && SupabaseApi.licenseConfigured,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        SyncScheduler.syncNow(context)
                        message = "بدأت المزامنة. قد تستغرق وقتاً بحسب كمية البيانات."
                    }
                ) { Text(if (SupabaseApi.licenseConfigured) "مزامنة الآن" else "المزامنة تحتاج إلى إعداد الترخيص") }
                Button(
                    enabled = !busy && SupabaseApi.licenseConfigured,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val activation = withContext(Dispatchers.IO) {
                                    val deviceId = DeviceIdentity.get(context)
                                    val valid = SupabaseApi.validSession(store)
                                    org.json.JSONObject(SupabaseApi.request(
                                        "/functions/v1/activation",
                                        "POST",
                                        org.json.JSONObject().put("device_id", deviceId).toString(),
                                        valid.accessToken
                                    )).also { LicenseVerifier.verifyAndCache(context, it) }
                                }
                                LicenseVerifier.verifyAndCache(context, activation)
                                message = "حالة التفعيل: ${activation.optString("status")}\nاستخدم التطبيق دون إنترنت لمدة تصل إلى 7 أيام بعد التحقق."
                            } catch (error: Exception) {
                                message = SupabaseApi.userFacingError(error, "تعذر التحقق من التفعيل")
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) { Text(if (SupabaseApi.licenseConfigured) "التحقق من حالة التفعيل" else "التحقق يحتاج إلى إعداد مفتاح الترخيص") }
                TextButton(onClick = {
                    store.clear()
                    session.value = null
                    message = "تم تسجيل الخروج"
                }) { Text("تسجيل الخروج") }
            }
            Text(message)
        }
    }
}

private fun bindOwner(context: android.content.Context, session: UserSession) {
    val preferences = context.getSharedPreferences("cloud_sync", 0)
    val boundOwner = preferences.getString("owner_id", null)
    check(boundOwner == null || boundOwner == session.userId) {
        "بيانات هذا الجهاز مرتبطة بحساب سحابي مختلف. امسح بيانات التطبيق قبل ربط حساب آخر."
    }
    preferences.edit().putString("owner_id", session.userId).apply()
}
