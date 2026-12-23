package com.meyarpro.app

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meyarpro.app.cloud.LicenseVerifier
import com.meyarpro.app.data.MeyarDatabase
import com.meyarpro.app.data.PhoneDeviceEntity
import com.meyarpro.app.data.RepairOrderEntity
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Calendar

internal object PhoneShopLogic {
    fun isValidImei(raw: String): Boolean {
        val digits = raw.filter { it.isDigit() }
        if (digits.length != 15) return false
        var sum = 0
        for (i in 0 until 15) {
            var n = digits[14 - i] - '0'
            if (i % 2 == 1) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
        }
        return sum % 10 == 0
    }

    fun computeWarrantyExpiry(soldAtMillis: Long, warrantyMonths: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = soldAtMillis
            add(Calendar.MONTH, warrantyMonths.coerceAtLeast(0))
        }
        return cal.timeInMillis
    }

    fun isUnderWarranty(expiresAtMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis != null && expiresAtMillis >= nowMillis

    fun buildRepairReadyWhatsApp(shopName: String, order: RepairOrderEntity): String = buildString {
        append("السلام عليكم ${order.customerName}،\n")
        append("نود إبلاغكم من $shopName بأن جهازكم (${order.deviceModel}) ")
        append("برقم تذكرة (${order.ticketNumber}) أصبح جاهزاً للاستلام.\n")
        val cost = if (order.finalCost.signum() > 0) order.finalCost else order.estimatedCost
        if (cost.signum() > 0) {
            append("التكلفة: ${formatDecimalEn(cost)} ${order.currency}\n")
        }
        append("شكراً لتعاملكم معنا.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhoneShopScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val devices by dao.observePhoneDevices().collectAsState(initial = emptyList())
    val repairs by dao.observeRepairOrders().collectAsState(initial = emptyList())
    val currencies = remember { getConfiguredCurrencies(context) }
    val scope = rememberCoroutineScope()
    val shopName = remember {
        context.getSharedPreferences("meyar_personal", android.content.Context.MODE_PRIVATE)
            .getString("shop_name_ar", "").orEmpty().ifBlank { "معيار برو" }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }
    var scannerTarget by remember { mutableStateOf("search") }

    // Device form state
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var imei by remember { mutableStateOf("") }
    var salePriceText by remember { mutableStateOf("") }
    var warrantyMonthsText by remember { mutableStateOf("12") }
    var deviceCurrency by remember { mutableStateOf(currencies.first()) }
    var sellingDevice by remember { mutableStateOf<PhoneDeviceEntity?>(null) }

    // Repair form state
    var rCustomer by remember { mutableStateOf("") }
    var rPhone by remember { mutableStateOf("") }
    var rModel by remember { mutableStateOf("") }
    var rImei by remember { mutableStateOf("") }
    var rFault by remember { mutableStateOf("") }
    var rCostText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("محلات الهواتف والصيانة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scannerTarget = "search"
                        showScanner = true
                    }) {
                        Icon(MeyarIcons.Barcode, contentDescription = "مسح IMEI")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الأجهزة والضمان (${devices.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("طلبات الصيانة (${repairs.size})") })
            }

            LazyColumn(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("بحث بالـ IMEI أو الموديل أو اسم العميل") },
                        leadingIcon = { Icon(MeyarIcons.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                if (selectedTab == 0) {
                    item {
                        Card(
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("إضافة جهاز جديد (IMEI)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(brand, { brand = it }, label = { Text("الشركة") }, modifier = Modifier.weight(1f), singleLine = true)
                                    OutlinedTextField(model, { model = it }, label = { Text("الموديل") }, modifier = Modifier.weight(1f), singleLine = true)
                                }
                                OutlinedTextField(
                                    value = imei,
                                    onValueChange = { imei = normalizeNumericInput(it).take(15) },
                                    label = { Text("رقم IMEI (15 رقم)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    trailingIcon = {
                                        IconButton(onClick = {
                                            scannerTarget = "device"
                                            showScanner = true
                                        }) {
                                            Icon(MeyarIcons.Barcode, contentDescription = "مسح")
                                        }
                                    },
                                    supportingText = {
                                        if (imei.length == 15) {
                                            Text(
                                                if (PhoneShopLogic.isValidImei(imei)) "IMEI صحيح ✓" else "تحذير: رقم IMEI لا يطابق فحص Luhn",
                                                color = if (PhoneShopLogic.isValidImei(imei)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(salePriceText, { salePriceText = normalizeNumericInput(it) }, label = { Text("سعر البيع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                                    OutlinedTextField(warrantyMonthsText, { warrantyMonthsText = normalizeNumericInput(it) }, label = { Text("الضمان (أشهر)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                                }
                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = brand.isNotBlank() && model.isNotBlank() && imei.isNotBlank(),
                                    onClick = {
                                        if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                                        val price = parseLocalizedDecimal(salePriceText) ?: BigDecimal.ZERO
                                        val months = (parseLocalizedInt(warrantyMonthsText) ?: 12).coerceIn(0, 60)
                                        scope.launch {
                                            dao.insertPhoneDevice(
                                                PhoneDeviceEntity(
                                                    brand = brand.trim(),
                                                    model = model.trim(),
                                                    imei = imei.trim(),
                                                    salePrice = price,
                                                    currency = deviceCurrency,
                                                    warrantyMonths = months
                                                )
                                            )
                                            brand = ""; model = ""; imei = ""; salePriceText = ""
                                            Toast.makeText(context, "تم تسجيل الجهاز بنجاح", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) { Text("حفظ الجهاز في المخزون") }
                            }
                        }
                    }

                    val filteredDevices = devices.filter { d ->
                        val q = search.trim()
                        q.isEmpty() || d.imei.contains(q) || d.model.contains(q, true) ||
                            d.brand.contains(q, true) || d.customerName.contains(q, true)
                    }
                    if (filteredDevices.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("لا توجد أجهزة مسجلة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    items(filteredDevices, key = { it.id }) { d ->
                        val underWarranty = PhoneShopLogic.isUnderWarranty(d.warrantyExpiresMillis)
                        Card(
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${d.brand} ${d.model}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (d.status == "مباع") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(d.status, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                                Text("IMEI: ${d.imei}", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("السعر: ${formatDecimalEn(d.salePrice)} ${d.currency} • ضمان: ${d.warrantyMonths} شهر", fontSize = 12.5.sp)
                                if (d.status == "مباع") {
                                    Text("المشتري: ${d.customerName} (${d.customerPhone})", fontSize = 12.sp)
                                    d.warrantyExpiresMillis?.let { exp ->
                                        Text(
                                            if (underWarranty) "الضمان ساري حتى ${formatShortDate(exp)}" else "الضمان منتهي (${formatShortDate(exp)})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (underWarranty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else {
                                    OutlinedButton(onClick = { sellingDevice = d }) {
                                        Text("تسجيل بيع وتفعيل الضمان")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Card(
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("استلام جهاز للصيانة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(rCustomer, { rCustomer = it }, label = { Text("اسم العميل") }, modifier = Modifier.weight(1f), singleLine = true)
                                    OutlinedTextField(rPhone, { rPhone = normalizeNumericInput(it) }, label = { Text("الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f), singleLine = true)
                                }
                                OutlinedTextField(rModel, { rModel = it }, label = { Text("موديل الجهاز") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(
                                    rImei,
                                    { rImei = normalizeNumericInput(it).take(15) },
                                    label = { Text("IMEI (اختياري)") },
                                    trailingIcon = {
                                        IconButton(onClick = {
                                            scannerTarget = "repair"
                                            showScanner = true
                                        }) {
                                            Icon(MeyarIcons.Barcode, contentDescription = "مسح")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(rFault, { rFault = it }, label = { Text("وصف العطل") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(rCostText, { rCostText = normalizeNumericInput(it) }, label = { Text("التكلفة التقديرية ($deviceCurrency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = rCustomer.isNotBlank() && rModel.isNotBlank() && rFault.isNotBlank(),
                                    onClick = {
                                        if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                                        val est = parseLocalizedDecimal(rCostText) ?: BigDecimal.ZERO
                                        val ticket = "REP-${System.currentTimeMillis() % 100000}"
                                        scope.launch {
                                            dao.insertRepairOrder(
                                                RepairOrderEntity(
                                                    ticketNumber = ticket,
                                                    customerName = rCustomer.trim(),
                                                    customerPhone = rPhone.trim(),
                                                    deviceModel = rModel.trim(),
                                                    imei = rImei.trim(),
                                                    faultDescription = rFault.trim(),
                                                    estimatedCost = est,
                                                    currency = deviceCurrency
                                                )
                                            )
                                            rCustomer = ""; rPhone = ""; rModel = ""; rImei = ""; rFault = ""; rCostText = ""
                                            Toast.makeText(context, "تم فتح تذكرة صيانة: $ticket", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) { Text("حفظ تذكرة الصيانة") }
                            }
                        }
                    }

                    val filteredRepairs = repairs.filter { r ->
                        val q = search.trim()
                        q.isEmpty() || r.ticketNumber.contains(q, true) || r.customerName.contains(q, true) ||
                            r.deviceModel.contains(q, true) || r.imei.contains(q)
                    }
                    if (filteredRepairs.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("لا توجد تذاكر صيانة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    items(filteredRepairs, key = { it.id }) { order ->
                        Card(
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${order.ticketNumber} • ${order.deviceModel}", fontWeight = FontWeight.Bold)
                                    Text(order.status, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Text("العميل: ${order.customerName} (${order.customerPhone})", fontSize = 12.5.sp)
                                Text("العطل: ${order.faultDescription}", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("التكلفة: ${formatDecimalEn(order.estimatedCost)} ${order.currency}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("قيد الفحص", "قيد الإصلاح", "جاهز", "تم التسليم").forEach { st ->
                                        FilterChip(
                                            selected = order.status == st,
                                            onClick = {
                                                scope.launch {
                                                    dao.upsertRepairOrder(
                                                        order.copy(
                                                            status = st,
                                                            deliveredAtMillis = if (st == "تم التسليم") System.currentTimeMillis() else order.deliveredAtMillis,
                                                            updatedAt = System.currentTimeMillis()
                                                        )
                                                    )
                                                }
                                            },
                                            label = { Text(st, fontSize = 11.5.sp) }
                                        )
                                    }
                                }
                                OutlinedButton(onClick = {
                                    val msg = PhoneShopLogic.buildRepairReadyWhatsApp(shopName, order)
                                    val digits = order.customerPhone.filter { it.isDigit() }
                                    val uri = if (digits.isNotBlank()) Uri.parse("https://wa.me/$digits?text=${Uri.encode(msg)}")
                                    else Uri.parse("https://wa.me/?text=${Uri.encode(msg)}")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                        .onFailure { shareText(context, "تحديث الصيانة", msg) }
                                }) {
                                    Icon(MeyarIcons.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("إشعار العميل واتساب")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "مسح رقم IMEI",
            onDismiss = { showScanner = false },
            onScanned = { code ->
                showScanner = false
                val digits = code.filter { it.isDigit() }.take(15)
                when (scannerTarget) {
                    "device" -> imei = digits
                    "repair" -> rImei = digits
                    else -> search = digits.ifBlank { code }
                }
            }
        )
    }

    sellingDevice?.let { device ->
        var buyerName by remember { mutableStateOf("") }
        var buyerPhone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { sellingDevice = null },
            title = { Text("تسجيل بيع: ${device.brand} ${device.model}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("IMEI: ${device.imei}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(buyerName, { buyerName = it }, label = { Text("اسم المشتري") }, singleLine = true)
                    OutlinedTextField(buyerPhone, { buyerPhone = normalizeNumericInput(it) }, label = { Text("رقم هاتف المشتري") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = buyerName.isNotBlank(),
                    onClick = {
                        val now = System.currentTimeMillis()
                        val expires = PhoneShopLogic.computeWarrantyExpiry(now, device.warrantyMonths)
                        scope.launch {
                            dao.upsertPhoneDevice(
                                device.copy(
                                    status = "مباع",
                                    customerName = buyerName.trim(),
                                    customerPhone = buyerPhone.trim(),
                                    soldAtMillis = now,
                                    warrantyExpiresMillis = expires,
                                    updatedAt = now
                                )
                            )
                            sellingDevice = null
                            Toast.makeText(context, "تم البيع وتفعيل الضمان حتى ${formatShortDate(expires)}", Toast.LENGTH_LONG).show()
                        }
                    }
                ) { Text("تأكيد البيع") }
            },
            dismissButton = { TextButton(onClick = { sellingDevice = null }) { Text("إلغاء") } }
        )
    }
}
