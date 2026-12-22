package com.meyarpro.app

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.CashBoxEntity
import com.meyarpro.app.data.MeyarDatabase
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * 3-step first-run onboarding wizard:
 * 1) Shop identity (name, country, phone)
 * 2) Base currency & initial cash box
 * 3) Optional first customer/supplier
 */
@Composable
internal fun OnboardingScreen(
    db: MeyarDatabase,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val personalPrefs = remember { context.getSharedPreferences("meyar_personal", Context.MODE_PRIVATE) }
    val currencyPrefs = remember { context.getSharedPreferences("meyar_currencies", Context.MODE_PRIVATE) }
    val settingsPrefs = remember { context.getSharedPreferences("meyar_settings", Context.MODE_PRIVATE) }

    var step by remember { mutableIntStateOf(0) }
    var shopName by remember { mutableStateOf(personalPrefs.getString("shop_name_ar", "").orEmpty()) }
    var country by remember { mutableStateOf(personalPrefs.getString("country", "اليمن") ?: "اليمن") }
    var phone by remember { mutableStateOf(personalPrefs.getString("phone", "").orEmpty()) }

    var baseCurrency by remember { mutableStateOf(currencyPrefs.getString("base", "YER") ?: "YER") }
    var cashBoxName by remember { mutableStateOf("الصندوق الرئيسي") }
    var cashBoxOpening by remember { mutableStateOf("0") }

    var firstAccountName by remember { mutableStateOf("") }
    var firstAccountType by remember { mutableStateOf("عميل") }
    var firstAccountPhone by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun completeOnboarding(saveOptionalData: Boolean) {
        if (saving) return
        saving = true
        scope.launch {
            personalPrefs.edit()
                .putString("shop_name_ar", shopName.trim())
                .putString("country", country.trim().ifBlank { "اليمن" })
                .putString("phone", phone.trim())
                .apply()

            val currentCurrencies = getConfiguredCurrencies(context).toMutableList()
            currentCurrencies.remove(baseCurrency)
            currentCurrencies.add(0, baseCurrency)
            currencyPrefs.edit()
                .putString("base", baseCurrency)
                .putString("list", currentCurrencies.joinToString(","))
                .apply()
            settingsPrefs.edit().putString("default_currency", baseCurrency).apply()

            if (saveOptionalData) {
                val dao = db.accountingDao()
                if (cashBoxName.isNotBlank()) {
                    dao.insertCashBox(
                        CashBoxEntity(
                            name = cashBoxName.trim(),
                            currency = baseCurrency,
                            openingBalance = parseLocalizedDecimal(cashBoxOpening) ?: BigDecimal.ZERO
                        )
                    )
                }
                if (firstAccountName.isNotBlank()) {
                    dao.insertAccount(
                        AccountEntity(
                            name = firstAccountName.trim(),
                            type = firstAccountType,
                            phone = firstAccountPhone.trim()
                        )
                    )
                }
            }
            saving = false
            onFinish()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painterResource(R.drawable.ic_meyar_logo),
                        contentDescription = "شعار معيار برو",
                        modifier = Modifier.size(44.dp)
                    )
                    Column {
                        Text("معيار برو", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                        Text("إعداد سريع خلال دقيقة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(enabled = !saving, onClick = { completeOnboarding(saveOptionalData = false) }) {
                    Text("تخطي")
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("1. بيانات المحل", "2. العملة والصندوق", "3. أول حساب").forEachIndexed { idx, label ->
                    Text(
                        label,
                        fontSize = 11.sp,
                        fontWeight = if (idx == step) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                    }
                },
                label = "onboarding_step"
            ) { currentStep ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (currentStep) {
                            0 -> {
                                Text("أهلاً بك في معيار برو", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "أدخل اسم متجرك ليظهر في الفواتير وكشوف الحساب والإيصالات الحرارية.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = shopName,
                                    onValueChange = { shopName = it },
                                    label = { Text("اسم المحل أو النشاط") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = country,
                                    onValueChange = { country = it },
                                    label = { Text("الدولة") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = normalizeNumericInput(it) },
                                    label = { Text("رقم التواصل (اختياري)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            1 -> {
                                Text("العملة الأساسية وأول صندوق", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "اختر العملة الرئيسية للتقارير، وأنشئ صندوقك النقدي الأول لبدء التسجيل.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("YER", "SAR", "USD", "AED").forEach { code ->
                                        FilterChip(
                                            selected = baseCurrency == code,
                                            onClick = { baseCurrency = code },
                                            label = { Text(code) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = cashBoxName,
                                    onValueChange = { cashBoxName = it },
                                    label = { Text("اسم الصندوق النقدي") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = cashBoxOpening,
                                    onValueChange = { cashBoxOpening = normalizeNumericInput(it) },
                                    label = { Text("الرصيد الافتتاحي ($baseCurrency)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            else -> {
                                Text("إضافة أول عميل أو مورد (اختياري)", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "يمكنك إضافة أول حساب الآن أو تركه فارغاً والبدء مباشرة.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("عميل", "مورد").forEach { type ->
                                        FilterChip(
                                            selected = firstAccountType == type,
                                            onClick = { firstAccountType = type },
                                            label = { Text(type) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = firstAccountName,
                                    onValueChange = { firstAccountName = it },
                                    label = { Text("اسم الحساب") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = firstAccountPhone,
                                    onValueChange = { firstAccountPhone = normalizeNumericInput(it) },
                                    label = { Text("رقم الهاتف (اختياري)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    OutlinedButton(
                        enabled = !saving,
                        onClick = { step -= 1 },
                        modifier = Modifier.weight(1f)
                    ) { Text("السابق") }
                }
                Button(
                    enabled = !saving,
                    onClick = {
                        if (step < 2) step += 1
                        else completeOnboarding(saveOptionalData = true)
                    },
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text(if (step < 2) "التالي" else if (saving) "جارٍ الحفظ..." else "ابدأ استخدام معيار برو")
                }
            }

            Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                    "بياناتك محفوظة محلياً على جهازك وتعمل بدون إنترنت.\nتطوير ${DeveloperContact.NAME}",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
