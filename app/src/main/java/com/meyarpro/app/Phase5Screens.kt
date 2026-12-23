package com.meyarpro.app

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meyarpro.app.cloud.DeviceIdentity
import com.meyarpro.app.cloud.LicenseVerifier
import com.meyarpro.app.cloud.SupabaseApi
import com.meyarpro.app.data.AuditLogEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.MeyarDatabase
import com.meyarpro.app.data.NotificationHistoryEntity
import com.meyarpro.app.data.RecurringExpenseEntity
import com.meyarpro.app.data.StaffRoleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

internal fun currentYearMonthKey(nowMillis: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowMillis))

internal fun isRecurringExpenseDue(item: RecurringExpenseEntity, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (!item.active || item.deleted) return false
    val currentPeriod = currentYearMonthKey(nowMillis)
    if (item.lastPostedPeriod == currentPeriod) return false
    val dayOfMonth = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.DAY_OF_MONTH)
    return dayOfMonth >= item.dueDayOfMonth.coerceIn(1, 31)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuditLogScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val dao = remember(db) { db.accountingDao() }
    val logs by dao.observeAuditLogs().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("الكل") }
    val types = remember(logs) {
        listOf("الكل") + logs.map { it.entityType }.filter { it.isNotBlank() }.distinct()
    }
    val filtered = remember(logs, query, selectedType) {
        logs.filter { log ->
            val typeOk = selectedType == "الكل" || log.entityType == selectedType
            val q = query.trim()
            val qOk = q.isEmpty() ||
                log.action.contains(q, ignoreCase = true) ||
                log.entityId.contains(q, ignoreCase = true) ||
                log.staffName.contains(q, ignoreCase = true) ||
                log.newValue.contains(q, ignoreCase = true)
            typeOk && qOk
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("سجل التعديلات والمراجعة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("بحث في السجل (موظف، عملية، عنصر)") },
                    leadingIcon = { Icon(MeyarIcons.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد سجلات تعديلات مطابقة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(filtered, key = { it.id }) { log ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${log.action} • ${log.entityType}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(formatDateTimeEn(log.dateMillis), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (log.entityId.isNotBlank()) {
                            Text("العنصر: ${log.entityId}", fontSize = 13.sp)
                        }
                        if (log.staffName.isNotBlank()) {
                            Text("الموظف: ${log.staffName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (log.previousValue.isNotBlank()) {
                            Text("السابق: ${log.previousValue}", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                        }
                        if (log.newValue.isNotBlank()) {
                            Text("الجديد: ${log.newValue}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecurringExpensesScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val items by dao.observeRecurringExpenses().collectAsState(initial = emptyList())
    val cashBoxes by dao.observeCashBoxes().collectAsState(initial = emptyList())
    val currencies = remember { getConfiguredCurrencies(context) }
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("مصروف") }
    var amountText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(currencies.first()) }
    var dueDayText by remember { mutableStateOf("1") }
    var selectedBox by remember(cashBoxes, currency) {
        mutableStateOf(cashBoxes.firstOrNull { !it.deleted && it.currency == currency }?.name.orEmpty())
    }
    val currentPeriod = remember { currentYearMonthKey() }
    val staffName = remember { ActiveBranchAndStaffPrefs.activeStaffName(context) }
    val branchId = remember { ActiveBranchAndStaffPrefs.activeBranchId(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("المصروفات والرواتب المتكررة") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إضافة بند شهري متكرر", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("مصروف", "راتب").forEach { cat ->
                                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                            }
                        }
                        OutlinedTextField(title, { title = it }, label = { Text(if (category == "راتب") "اسم الموظف / الراتب" else "اسم المصروف (إيجار، كهرباء...)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = normalizeNumericInput(it) },
                                label = { Text("المبلغ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = dueDayText,
                                onValueChange = { dueDayText = normalizeNumericInput(it) },
                                label = { Text("يوم الاستحقاق (1-31)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            currencies.forEach { code ->
                                FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
                            }
                        }
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = title.isNotBlank() && (parseLocalizedDecimal(amountText) ?: BigDecimal.ZERO) > BigDecimal.ZERO,
                            onClick = {
                                if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                                val amt = parseLocalizedDecimal(amountText) ?: return@Button
                                val day = (parseLocalizedInt(dueDayText) ?: 1).coerceIn(1, 31)
                                scope.launch {
                                    dao.insertRecurringExpense(
                                        RecurringExpenseEntity(
                                            title = title.trim(),
                                            category = category,
                                            amount = amt,
                                            currency = currency,
                                            cashBoxName = selectedBox,
                                            dueDayOfMonth = day,
                                            branchId = branchId
                                        )
                                    )
                                    dao.insertAuditLog(
                                        AuditLogEntity(
                                            action = "إضافة بند متكرر",
                                            entityType = category,
                                            entityId = title.trim(),
                                            staffName = staffName,
                                            newValue = "${formatDecimalEn(amt)} $currency (يوم $day)",
                                            deviceId = runCatching { DeviceIdentity.get(context) }.getOrDefault("")
                                        )
                                    )
                                    title = ""
                                    amountText = ""
                                    Toast.makeText(context, "تم حفظ البند المتكرر", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("حفظ البند المتكرر", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (items.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد رواتب أو مصروفات متكررة مسجلة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(items, key = { it.id }) { row ->
                val isPosted = row.lastPostedPeriod == currentPeriod
                val isDue = isRecurringExpenseDue(row)
                val (warnBg, warnFg) = warningBannerColors()
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isDue) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(row.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "${row.category} • يوم ${row.dueDayOfMonth} من كل شهر",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isPosted -> MaterialTheme.colorScheme.primaryContainer
                                    isDue -> warnBg
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    when {
                                        isPosted -> "مُرحّل ($currentPeriod)"
                                        isDue -> "مستحق الآن"
                                        else -> "قادم"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isPosted -> MaterialTheme.colorScheme.onPrimaryContainer
                                        isDue -> warnFg
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            "${formatDecimalEn(row.amount)} ${row.currency}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                modifier = Modifier.weight(1f),
                                enabled = !isPosted && row.amount.signum() > 0,
                                onClick = {
                                    if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                                    val now = System.currentTimeMillis()
                                    val opId = UUID.randomUUID().toString()
                                    val deviceId = runCatching { DeviceIdentity.get(context) }.getOrDefault("")
                                    val kindLabel = if (row.category == "راتب") "سند صرف راتب" else "سند صرف مصروف"
                                    val entries = listOf(
                                        LedgerEntryEntity(
                                            kind = kindLabel,
                                            accountName = row.title,
                                            counterpartyName = "REC-${row.id}-$currentPeriod",
                                            cashBoxName = row.cashBoxName,
                                            amount = row.amount,
                                            currency = row.currency,
                                            description = "${row.category} شهر $currentPeriod: ${row.title}",
                                            debit = row.amount,
                                            credit = BigDecimal.ZERO,
                                            dateMillis = now,
                                            updatedAt = now,
                                            deviceId = deviceId,
                                            operationId = opId
                                        ),
                                        LedgerEntryEntity(
                                            kind = kindLabel,
                                            accountName = row.cashBoxName.ifBlank { "الصندوق الرئيسي" },
                                            counterpartyName = row.title,
                                            cashBoxName = row.cashBoxName,
                                            amount = row.amount,
                                            currency = row.currency,
                                            description = "${row.category} شهر $currentPeriod: ${row.title}",
                                            debit = BigDecimal.ZERO,
                                            credit = row.amount,
                                            dateMillis = now,
                                            updatedAt = now,
                                            deviceId = deviceId,
                                            operationId = opId
                                        )
                                    )
                                    scope.launch {
                                        dao.insertBalancedEntries(entries)
                                        dao.upsertRecurringExpense(row.copy(lastPostedPeriod = currentPeriod, updatedAt = now))
                                        dao.insertAuditLog(
                                            AuditLogEntity(
                                                action = "ترحيل $kindLabel",
                                                entityType = row.category,
                                                entityId = row.title,
                                                staffName = staffName,
                                                newValue = "${formatDecimalEn(row.amount)} ${row.currency} ($currentPeriod)",
                                                deviceId = deviceId,
                                                operationId = opId
                                            )
                                        )
                                        Toast.makeText(context, "تم ترحيل ${row.title} بنجاح", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Text(if (isPosted) "تم الترحيل هذا الشهر" else "ترحيل الآن")
                            }
                            if (RolePermissions.canDelete(ActiveBranchAndStaffPrefs.activeStaffRole(context))) {
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        dao.upsertRecurringExpense(row.copy(deleted = true, updatedAt = System.currentTimeMillis()))
                                    }
                                }) {
                                    Icon(MeyarIcons.Delete, contentDescription = "حذف", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsHistoryScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val history by dao.observeNotifications().collectAsState(initial = emptyList())
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val movements by dao.observeStockMovements().collectAsState(initial = emptyList())
    val recurring by dao.observeRecurringExpenses().collectAsState(initial = emptyList())
    val lowStock = remember(items, movements) { computeLowStockItems(items, movements) }
    val dueRecurring = remember(recurring) { recurring.filter { isRecurringExpenseDue(it) } }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { dao.markAllNotificationsRead() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإشعارات والتنبيهات") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            dao.insertNotification(
                                NotificationHistoryEntity(
                                    title = "فحص التنبيهات",
                                    body = "نقص مخزون: ${lowStock.size} • مصروفات/رواتب مستحقة: ${dueRecurring.size}",
                                    kind = if (lowStock.isNotEmpty() || dueRecurring.isNotEmpty()) "warning" else "info",
                                    isRead = true
                                )
                            )
                            Toast.makeText(context, "تم تحديث السجل", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(MeyarIcons.Check, contentDescription = "تحديث")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("جاهزية الإشعارات السحابية (FCM & Supabase)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text(
                            if (SupabaseApi.configured) "متصل بـ Supabase — جاهز لجلب الإعلانات والتحديثات من جدول announcements و app_releases."
                            else "وضع العمل المحلي: يتم توليد تنبيهات المخزون والديون والرواتب تلقائياً على الجهاز.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (lowStock.isNotEmpty()) {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("تنبيه نقص مخزون (${lowStock.size} صنف)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(lowStock.take(6).joinToString("، ") { it.name }, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
            if (dueRecurring.isNotEmpty()) {
                item {
                    val (warnBg, warnFg) = warningBannerColors()
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = warnBg)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("رواتب ومصروفات مستحقة هذا الشهر (${dueRecurring.size})", fontWeight = FontWeight.Bold, color = warnFg)
                            Text(dueRecurring.joinToString("، ") { "${it.title} (${formatDecimalEn(it.amount)} ${it.currency})" }, fontSize = 12.5.sp, color = warnFg)
                        }
                    }
                }
            }
            item { Text("سجل الإشعارات المحفوظ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            if (history.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد إشعارات سابقة في السجل.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(history, key = { it.id }) { n ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(n.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(formatDateTimeEn(n.dateMillis), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(n.body, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun StaffLoginDialog(
    roles: List<StaffRoleEntity>,
    onDismiss: () -> Unit,
    onAuthenticated: (StaffRoleEntity) -> Unit
) {
    var selected by remember { mutableStateOf(roles.firstOrNull()) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تبديل الموظف النشط") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (roles.isEmpty()) {
                    Text("لا يوجد موظفون مسجلون برمز PIN بعد.")
                } else {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        roles.forEach { r ->
                            FilterChip(selected = selected?.id == r.id, onClick = { selected = r; error = "" }, label = { Text("${r.staffName} (${r.role})") })
                        }
                    }
                    if (!selected?.pinHash.isNullOrBlank()) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = normalizeNumericInput(it); error = "" },
                            label = { Text("رمز PIN للموظف") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (error.isNotBlank()) {
                        Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selected != null,
                onClick = {
                    val staff = selected ?: return@Button
                    if (staff.pinHash.isBlank() || StaffPinCrypto.verifyPin(pin, staff.pinHash)) {
                        onAuthenticated(staff)
                    } else {
                        error = "رمز PIN غير صحيح"
                    }
                }
            ) { Text("دخول") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
