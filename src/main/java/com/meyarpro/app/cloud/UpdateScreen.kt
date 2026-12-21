package com.meyarpro.app.cloud

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpdateScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("تحقق من وجود إصدار أحدث للتطبيق.") }
    var downloadUrl by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تحديث التطبيق") },
                navigationIcon = { TextButton(onClick = onBack) { Text("→") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    loading = true
                    scope.launch {
                        try {
                            val latest = withContext(Dispatchers.IO) {
                                val response = SupabaseApi.request(
                                    path = "/rest/v1/app_releases?select=version_code,version_name,download_url,release_notes&active=eq.true&order=version_code.desc&limit=1",
                                    method = "GET",
                                    bearer = com.meyarpro.app.BuildConfig.SUPABASE_ANON_KEY
                                )
                                JSONArray(response).optJSONObject(0)
                            }
                            if (latest == null) {
                                message = "لا يوجد إصدار منشور حالياً."
                                downloadUrl = null
                            } else {
                                val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                                val installedCode = if (android.os.Build.VERSION.SDK_INT >= 28) {
                                    packageInfo.longVersionCode
                                } else {
                                    @Suppress("DEPRECATION")
                                    packageInfo.versionCode.toLong()
                                }
                                val latestCode = latest.optLong("version_code")
                                downloadUrl = latest.optString("download_url").takeIf { it.startsWith("https://") }
                                message = if (latestCode > installedCode) {
                                    "يتوفر الإصدار ${latest.optString("version_name")}.\n${latest.optString("release_notes")}"
                                } else {
                                    "التطبيق محدّث إلى الإصدار ${latest.optString("version_name")}."
                                }
                            }
                        } catch (error: Exception) {
                            message = SupabaseApi.userFacingError(error, "تعذر التحقق من التحديث")
                        } finally {
                            loading = false
                        }
                    }
                }
            ) {
                if (loading) CircularProgressIndicator() else Text("التحقق الآن")
            }
            Text(message)
            downloadUrl?.let { url ->
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                ) { Text("فتح رابط التنزيل") }
            }
        }
    }
}
