package com.meyarpro.app

import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onThemeChanged: (String) -> Unit = {},
    onLockSettingsChanged: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_settings", Context.MODE_PRIVATE) }
    var accountStatement by remember { mutableStateOf(prefs.getBoolean("account_statement", true)) }
    var openingBalance by remember { mutableStateOf(prefs.getBoolean("opening_balance", true)) }
    var voucherDescription by remember { mutableStateOf(prefs.getBoolean("voucher_description", true)) }
    var invoiceDiscount by remember { mutableStateOf(prefs.getBoolean("invoice_discount", true)) }
    var invoiceTax by remember { mutableStateOf(prefs.getBoolean("invoice_tax", true)) }
    var printHeader by remember { mutableStateOf(prefs.getBoolean("print_header", true)) }
    var voucherDate by remember { mutableStateOf(prefs.getBoolean("voucher_show_date", true)) }
    var voucherCurrency by remember { mutableStateOf(prefs.getBoolean("voucher_show_currency", true)) }
    var voucherSides by remember { mutableStateOf(prefs.getBoolean("voucher_show_sides", true)) }
    var defaultSide by remember { mutableStateOf(prefs.getString("voucher_default_side", "عليه") ?: "عليه") }
    var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "أخضر") ?: "أخضر") }
    var defaultCurrency by remember {
        mutableStateOf(prefs.getString("default_currency", "YER")?.takeIf { it in getConfiguredCurrencies(context) } ?: "YER")
    }
    var appLockEnabled by remember { mutableStateOf(AppLockSettings.isEnabled(context)) }
    var biometricEnabled by remember { mutableStateOf(AppLockSettings.isBiometricEnabled(context)) }
    var showPinSetup by remember { mutableStateOf(false) }

    fun saveSetting(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("الإعدادات") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text("المظهر والألوان", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("أخضر", "أزرق", "بنفسجي", "داكن", "تلقائي").forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = {
                                themeMode = mode
                                prefs.edit().putString("theme_mode", mode).apply()
                                onThemeChanged(mode)
                            },
                            label = { Text(mode) }
                        )
                    }
                }
            }
            item { Text("العملة الافتراضية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    getConfiguredCurrencies(context).forEach { currency ->
                        FilterChip(
                            selected = defaultCurrency == currency,
                            onClick = {
                                defaultCurrency = currency
                                prefs.edit().putString("default_currency", currency).apply()
                            },
                            label = { Text(currency) }
                        )
                    }
                }
            }
            item { Text("الأمان والخصوصية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("قفل التطبيق برمز")
                        Text("يُطلب الرمز عند فتح التطبيق أو العودة إليه", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Switch(
                        checked = appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !AppLockSettings.hasPin(context)) {
                                showPinSetup = true
                            } else {
                                appLockEnabled = enabled
                                AppLockSettings.setEnabled(context, enabled)
                                if (!enabled) {
                                    biometricEnabled = false
                                    AppLockSettings.setBiometricEnabled(context, false)
                                }
                                onLockSettingsChanged()
                            }
                        }
                    )
                }
            }
            if (AppLockSettings.hasPin(context)) {
                item { TextButton(onClick = { showPinSetup = true }) { Text("تغيير رمز القفل") } }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("السماح بالبصمة أو القياسات الحيوية")
                        Text("يتطلب جهازاً مدعوماً مع بصمة مسجلة", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Switch(
                        checked = biometricEnabled,
                        enabled = appLockEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
                        onCheckedChange = {
                            biometricEnabled = it
                            AppLockSettings.setBiometricEnabled(context, it)
                            onLockSettingsChanged()
                        }
                    )
                }
            }
            item { Text("إعدادات الحسابات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("كشف مديونية الحساب", Modifier.weight(1f))
                    Switch(checked = accountStatement, onCheckedChange = { accountStatement = it; saveSetting("account_statement", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("عرض الرصيد الافتتاحي", Modifier.weight(1f))
                    Switch(checked = openingBalance, onCheckedChange = { openingBalance = it; saveSetting("opening_balance", it) })
                }
            }
            item { Text("إعدادات السندات والفواتير", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("حقل البيان في السند", Modifier.weight(1f))
                    Switch(checked = voucherDescription, onCheckedChange = { voucherDescription = it; saveSetting("voucher_description", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("إظهار التاريخ في السندات والحركات", Modifier.weight(1f))
                    Switch(checked = voucherDate, onCheckedChange = { voucherDate = it; saveSetting("voucher_show_date", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("اختيار العملة في السندات والحركات", Modifier.weight(1f))
                    Switch(checked = voucherCurrency, onCheckedChange = { voucherCurrency = it; saveSetting("voucher_show_currency", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("إظهار زري عليه وله", Modifier.weight(1f))
                    Switch(checked = voucherSides, onCheckedChange = { voucherSides = it; saveSetting("voucher_show_sides", it) })
                }
            }
            item { Text("العملية الافتراضية عند إخفاء الزرين", fontWeight = FontWeight.Bold) }
            item {
                Row {
                    listOf("عليه", "له").forEach { side ->
                        FilterChip(
                            selected = defaultSide == side,
                            onClick = {
                                defaultSide = side
                                prefs.edit().putString("voucher_default_side", side).apply()
                            },
                            label = { Text(side) },
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("الخصم في الفاتورة", Modifier.weight(1f))
                    Switch(checked = invoiceDiscount, onCheckedChange = { invoiceDiscount = it; saveSetting("invoice_discount", it) })
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("الضريبة في الفاتورة", Modifier.weight(1f))
                    Switch(checked = invoiceTax, onCheckedChange = { invoiceTax = it; saveSetting("invoice_tax", it) })
                }
            }
            item { Text("إعدادات الطباعة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("عرض ترويسة المستند", Modifier.weight(1f))
                    Switch(checked = printHeader, onCheckedChange = { printHeader = it; saveSetting("print_header", it) })
                }
            }
            item { Text("إعدادات وأدوات إضافية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("العملات", "الفروع والموظفون", "سجل التعديلات", "النسخ الاحتياطي", "البيانات الشخصية", "تصميم المستندات والمعاينة", "خادم الويب المحلي")
                        .forEach { destination ->
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onNavigate(destination) }
                            ) { Text(destination, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start) }
                        }
                }
            }
        }
    }
    if (showPinSetup) {
        AppPinSetupDialog(
            onDismiss = {
                showPinSetup = false
                appLockEnabled = AppLockSettings.isEnabled(context)
                biometricEnabled = AppLockSettings.isBiometricEnabled(context)
                onLockSettingsChanged()
            },
            onSave = { pin -> AppLockSettings.setPin(context, pin) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonalDataScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_personal", Context.MODE_PRIVATE) }
    var country by remember { mutableStateOf(prefs.getString("country", "اليمن") ?: "اليمن") }
    var shopNameArabic by remember { mutableStateOf(prefs.getString("shop_name_ar", "") ?: "") }
    var shopNameEnglish by remember { mutableStateOf(prefs.getString("shop_name_en", "") ?: "") }
    var address by remember { mutableStateOf(prefs.getString("shop_address", "") ?: "") }
    var phone by remember { mutableStateOf(prefs.getString("phone", "") ?: "") }
    var headerFont by remember { mutableStateOf(prefs.getString("header_font", "Sans") ?: "Sans") }
    var logoSize by remember { mutableStateOf(prefs.getString("logo_size", "متوسط") ?: "متوسط") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("البيانات الشخصية") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("بيانات المحل التي ستظهر في المستندات المطبوعة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            item { OutlinedTextField(shopNameArabic, { shopNameArabic = it }, label = { Text("اسم المحل بالعربية") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
            item { OutlinedTextField(shopNameEnglish, { shopNameEnglish = it }, label = { Text("اسم المحل بالإنجليزية") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
            item { OutlinedTextField(address, { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth(), minLines = 2) }
            item { OutlinedTextField(country, { country = it }, label = { Text("الدولة") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(phone, { phone = normalizeNumericInput(it) }, label = { Text("أرقام التواصل") }, modifier = Modifier.fillMaxWidth()) }
            item { Text("حجم الشعار عند الطباعة", fontWeight = FontWeight.Bold) }
            item { Row { listOf("صغير", "متوسط", "كبير").forEach { option -> FilterChip(selected = logoSize == option, onClick = { logoSize = option }, label = { Text(option) }, modifier = Modifier.padding(horizontal = 2.dp)) } } }
            item { Text("نوع خط رأس الصفحة", fontWeight = FontWeight.Bold) }
            item { Row { listOf("Sans", "Serif", "Monospace").forEach { option -> FilterChip(selected = headerFont == option, onClick = { headerFont = option }, label = { Text(option) }, modifier = Modifier.padding(horizontal = 2.dp)) } } }
            item {
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        prefs.edit()
                            .putString("shop_name_ar", shopNameArabic.trim())
                            .putString("shop_name_en", shopNameEnglish.trim())
                            .putString("shop_address", address.trim())
                            .putString("country", country.trim())
                            .putString("phone", phone.trim())
                            .putString("header_font", headerFont)
                            .putString("logo_size", logoSize)
                            .apply()
                        Toast.makeText(context, "تم حفظ البيانات الشخصية", Toast.LENGTH_SHORT).show()
                    }
                ) { Text("حفظ") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CurrenciesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_currencies", Context.MODE_PRIVATE) }
    var baseCurrency by remember { mutableStateOf(prefs.getString("base", "YER") ?: "YER") }
    var currencies by remember { mutableStateOf(getConfiguredCurrencies(context)) }
    var newCurrency by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("العملات") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("العملة الأساسية", fontWeight = FontWeight.Bold) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newCurrency, { newCurrency = it.uppercase() }, label = { Text("أضف عملة") }, modifier = Modifier.weight(1f))
                    TextButton(
                        enabled = newCurrency.isNotBlank(),
                        onClick = {
                            val code = newCurrency.trim()
                            currencies = (currencies + code).distinct()
                            prefs.edit().putStringSet("list", currencies.toSet()).apply()
                            newCurrency = ""
                        }
                    ) { Text("إضافة") }
                }
            }
            items(currencies) { currency ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (baseCurrency == currency) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = baseCurrency == currency, onClick = {
                            baseCurrency = currency
                            prefs.edit().putString("base", currency).apply()
                            context.getSharedPreferences("meyar_settings", Context.MODE_PRIVATE)
                                .edit().putString("default_currency", currency).apply()
                        })
                        TextButton(onClick = {
                            baseCurrency = currency
                            prefs.edit().putString("base", currency).apply()
                            context.getSharedPreferences("meyar_settings", Context.MODE_PRIVATE)
                                .edit().putString("default_currency", currency).apply()
                        }) { Text("العملة الأساسية") }
                        Text(currency, Modifier.weight(1f), fontWeight = if (baseCurrency == currency) FontWeight.Bold else FontWeight.Normal)
                        if (currency !in setOf("YER", "USD", "SAR")) {
                            TextButton(onClick = {
                                currencies = currencies - currency
                                prefs.edit().putStringSet("list", currencies.toSet()).apply()
                                if (baseCurrency == currency) {
                                    baseCurrency = currencies.firstOrNull() ?: "YER"
                                    prefs.edit().putString("base", baseCurrency).apply()
                                }
                            }) { Text("حذف") }
                        }
                    }
                }
            }
        }
    }
}

internal fun getConfiguredCurrencies(context: Context): List<String> {
    val prefs = context.getSharedPreferences("meyar_currencies", Context.MODE_PRIVATE)
    val values = prefs.getStringSet("list", null)?.toList().orEmpty()
    val base = prefs.getString("base", "YER") ?: "YER"
    return (listOf(base, "YER", "USD", "SAR") + values).distinct()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocalWebServerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_local_server", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(LocalWebServer.isRunning()) }
    var portText by remember { mutableStateOf(prefs.getString("port", "8080") ?: "8080") }
    var requireAuth by remember { mutableStateOf(prefs.getBoolean("auth", true)) }
    var username by remember { mutableStateOf(prefs.getString("username", "admin") ?: "admin") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf(if (enabled) "الخادم يعمل" else "الخادم متوقف") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("خادم الويب المحلي (الكمبيوتر)") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("تشغيل الخادم", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Switch(checked = enabled, onCheckedChange = { checked ->
                        val port = parseLocalizedInt(portText) ?: 8080
                        try {
                            if (checked) {
                                if (requireAuth && password.isBlank()) {
                                    message = "أدخل كلمة مرور للمصادقة قبل تشغيل الخادم"
                                } else {
                                    LocalWebServer.start(context, port, requireAuth, username.trim(), password)
                                    prefs.edit()
                                        .putString("port", port.toString())
                                        .putBoolean("auth", requireAuth)
                                        .putString("username", username.trim())
                                        .remove("password")
                                        .apply()
                                    enabled = true
                                    message = "الخادم يعمل على المنفذ $port"
                                }
                            } else {
                                LocalWebServer.stop()
                                enabled = false
                                message = "الخادم متوقف"
                            }
                        } catch (error: Exception) {
                            enabled = false
                            message = error.message ?: "تعذر تشغيل الخادم"
                        }
                    })
                }
            }
            item { Text("حالة الخادم: $message", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
            item { OutlinedTextField(portText, { portText = normalizeNumericInput(it) }, label = { Text("المنفذ") }, modifier = Modifier.fillMaxWidth()) }
            item {
                val address = if (enabled) LocalWebServer.localAddress(context) else "غير متصل"
                val port = LocalWebServer.portOrNull() ?: portText
                OutlinedTextField("$address:$port", {}, label = { Text("عنوان الخادم") }, readOnly = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("إعدادات المصادقة", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Switch(checked = requireAuth, onCheckedChange = { requireAuth = it })
                }
            }
            item { OutlinedTextField(username, { username = it }, label = { Text("اسم مستخدم الويب") }, modifier = Modifier.fillMaxWidth(), enabled = requireAuth) }
            item { OutlinedTextField(password, { password = it }, label = { Text("كلمة المرور") }, modifier = Modifier.fillMaxWidth(), enabled = requireAuth) }
            item { Text("الوضع: قراءة فقط وطباعة آمنة", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item { Text("تنبيه: اتصال الخادم المحلي غير مشفر؛ استخدم شبكة موثوقة وكلمة مرور مخصصة.", color = MaterialTheme.colorScheme.error) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentDesignScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("meyar_document", Context.MODE_PRIVATE) }
    var documentType by remember { mutableStateOf(prefs.getString("document_type", "فاتورة") ?: "فاتورة") }
    var template by remember { mutableStateOf(prefs.getString("template", "كلاسيكي") ?: "كلاسيكي") }

    fun saveTemplate() {
        prefs.edit().putString("document_type", documentType).putString("template", template).apply()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("تصميم المستندات والمعاينة") }, navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }) }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("نوع المستند", fontWeight = FontWeight.Bold) }
            item {
                LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.fillMaxWidth().height(116.dp), userScrollEnabled = false, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("سند", "حوالة", "إشعار", "فاتورة", "عرض / طلب", "مستند آخر")) { type ->
                        FilterChip(selected = documentType == type, onClick = { documentType = type }, label = { Text(type) })
                    }
                }
            }
            item { Text("القالب", fontWeight = FontWeight.Bold) }
            item { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("كلاسيكي", "مخطط", "حديث").forEach { option -> FilterChip(selected = template == option, onClick = { template = option }, label = { Text(option) }) } } }
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (template == "حديث") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("معيار برو", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        HorizontalDivider()
                        Text(documentType, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Text("اسم العميل: __________________")
                        Text("البيان: ______________________")
                        Text("الإجمالي: __________", fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onBack) { Text("إلغاء") }
                    TextButton(onClick = {
                        saveTemplate()
                        printHtmlDocument(context, "معاينة $documentType", documentHtml(documentType, listOf("القالب" to template, "العميل" to "________________", "الإجمالي" to "0")))
                    }) { Text("فتح PDF") }
                    TextButton(onClick = { saveTemplate(); onBack() }) { Text("حفظ") }
                }
            }
        }
    }
}
