package com.meyarpro.app

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.meyarpro.app.cloud.DeviceIdentity
import com.meyarpro.app.cloud.LicenseVerifier
import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.ItemEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.MeyarDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.util.Calendar
import java.util.UUID

@Composable
internal fun MonthlyBarChartCard(
    title: String,
    currency: String,
    points: List<MonthlySalesPoint>,
    modifier: Modifier = Modifier
) {
    val salesColor = MaterialTheme.colorScheme.primary
    val expenseColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.sales, it.expenses) }
            ?.takeIf { it.signum() > 0 }
            ?.toFloat() ?: 1f
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(color = salesColor, label = "مبيعات")
                    LegendDot(color = expenseColor, label = "مصروفات")
                }
            }
            if (points.all { it.sales.signum() == 0 && it.expenses.signum() == 0 }) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Text("لا توجد حركات كافية لعرض المخطط بعملة $currency", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            } else {
                Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                    val slotW = size.width / points.size.coerceAtLeast(1)
                    val barW = (slotW * 0.28f).coerceAtMost(28.dp.toPx())
                    val gap = 4.dp.toPx()
                    val baseLine = size.height - 6.dp.toPx()
                    val maxH = size.height - 16.dp.toPx()

                    for (i in 0..3) {
                        val y = baseLine - (maxH * i / 3f)
                        drawLine(gridColor.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }

                    points.forEachIndexed { idx, pt ->
                        val centerX = slotW * idx + slotW / 2f
                        val sH = ((pt.sales.toFloat() / maxVal) * maxH).coerceAtLeast(if (pt.sales.signum() > 0) 4.dp.toPx() else 0f)
                        val eH = ((pt.expenses.toFloat() / maxVal) * maxH).coerceAtLeast(if (pt.expenses.signum() > 0) 4.dp.toPx() else 0f)

                        drawRoundRect(
                            color = salesColor,
                            topLeft = Offset(centerX - barW - gap / 2f, baseLine - sH),
                            size = Size(barW, sH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = expenseColor.copy(alpha = 0.85f),
                            topLeft = Offset(centerX + gap / 2f, baseLine - eH),
                            size = Size(barW, eH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    points.forEach { pt ->
                        Text(pt.label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BalanceSheetDonutCard(
    summary: BalanceSheetSummary,
    modifier: Modifier = Modifier
) {
    val cashColor = MaterialTheme.colorScheme.primary
    val invColor = MaterialTheme.colorScheme.tertiary
    val recColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val total = summary.cashBalance.coerceAtLeast(BigDecimal.ZERO)
        .add(summary.inventoryValue.coerceAtLeast(BigDecimal.ZERO))
        .add(summary.receivables.coerceAtLeast(BigDecimal.ZERO))
        .toFloat()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                    val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt)
                    if (total <= 0f) {
                        drawArc(trackColor, 0f, 360f, false, style = stroke)
                    } else {
                        val cashSweep = (summary.cashBalance.coerceAtLeast(BigDecimal.ZERO).toFloat() / total) * 360f
                        val invSweep = (summary.inventoryValue.coerceAtLeast(BigDecimal.ZERO).toFloat() / total) * 360f
                        val recSweep = (360f - cashSweep - invSweep).coerceAtLeast(0f)
                        var start = -90f
                        if (cashSweep > 0f) {
                            drawArc(cashColor, start, cashSweep, false, style = stroke)
                            start += cashSweep
                        }
                        if (invSweep > 0f) {
                            drawArc(invColor, start, invSweep, false, style = stroke)
                            start += invSweep
                        }
                        if (recSweep > 0f) {
                            drawArc(recColor, start, recSweep, false, style = stroke)
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الأصول", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        summary.currency,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("توزيع الأصول", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                LegendValueRow(cashColor, "النقدية والصناديق", "${formatDecimalEn(summary.cashBalance)} ${summary.currency}")
                LegendValueRow(invColor, "قيمة المخزون", "${formatDecimalEn(summary.inventoryValue)} ${summary.currency}")
                LegendValueRow(recColor, "الذمم المدينة", "${formatDecimalEn(summary.receivables)} ${summary.currency}")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LegendValueRow(color: Color, label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(9.dp).background(color, CircleShape))
            Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BalanceSheetScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val cashBoxes by dao.observeCashBoxes().collectAsState(initial = emptyList())
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val entries by dao.observeEntries().collectAsState(initial = emptyList())
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val stockMovements by dao.observeStockMovements().collectAsState(initial = emptyList())
    val invoices by dao.observeInvoices().collectAsState(initial = emptyList())
    val invoiceLines by dao.observeAllInvoiceLines().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    val currencies = remember { getConfiguredCurrencies(context) }
    val baseCurrency = currencies.first()
    var selectedCurrency by remember { mutableStateOf(baseCurrency) }
    var showClosingDialog by remember { mutableStateOf(false) }

    val bs = remember(selectedCurrency, baseCurrency, cashBoxes, accounts, entries, items, stockMovements) {
        computeBalanceSheet(selectedCurrency, baseCurrency, cashBoxes, accounts, entries, items, stockMovements)
    }
    val yearProfit = remember(selectedCurrency, invoices, invoiceLines, entries) {
        computeProfitSummaries(invoices, invoiceLines, entries, DateRangeFilter.YEAR.startMillis())
            .firstOrNull { it.currency == selectedCurrency }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الميزانية العمومية") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } },
                actions = {
                    IconButton(onClick = {
                        val rows = listOf(
                            "العملة" to selectedCurrency,
                            "النقدية والصناديق" to "${formatDecimalEn(bs.cashBalance)} $selectedCurrency",
                            "قيمة المخزون" to "${formatDecimalEn(bs.inventoryValue)} $selectedCurrency",
                            "الذمم المدينة (لك)" to "${formatDecimalEn(bs.receivables)} $selectedCurrency",
                            "إجمالي الأصول" to "${formatDecimalEn(bs.totalAssets)} $selectedCurrency",
                            "الالتزامات والذمم الدائنة (عليك)" to "${formatDecimalEn(bs.payables)} $selectedCurrency",
                            "صافي حقوق الملكية" to "${formatDecimalEn(bs.equity)} $selectedCurrency"
                        )
                        printHtmlDocument(context, "الميزانية العمومية $selectedCurrency", documentHtml("الميزانية العمومية — $selectedCurrency", rows))
                    }) { Icon(MeyarIcons.Print, contentDescription = "تصدير PDF") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.forEach { code ->
                        FilterChip(selected = selectedCurrency == code, onClick = { selectedCurrency = code }, label = { Text(code) })
                    }
                }
            }
            item { BalanceSheetDonutCard(bs) }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("الأصول (Assets)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        SummaryRow("النقدية والصناديق", "${formatDecimalEn(bs.cashBalance)} $selectedCurrency")
                        SummaryRow("قيمة المخزون التقديرية", "${formatDecimalEn(bs.inventoryValue)} $selectedCurrency")
                        SummaryRow("الذمم المدينة (مستحقات لك)", "${formatDecimalEn(bs.receivables)} $selectedCurrency")
                        HorizontalDivider()
                        SummaryRow("إجمالي الأصول", "${formatDecimalEn(bs.totalAssets)} $selectedCurrency", bold = true, valueColor = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("الخصوم وحقوق الملكية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        SummaryRow("الالتزامات والذمم الدائنة (عليك)", "${formatDecimalEn(bs.payables)} $selectedCurrency", valueColor = MaterialTheme.colorScheme.error)
                        HorizontalDivider()
                        SummaryRow("صافي حقوق الملكية", "${formatDecimalEn(bs.equity)} $selectedCurrency", bold = true, valueColor = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("إقفال السنة المالية", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        val net = yearProfit?.netProfit ?: BigDecimal.ZERO
                        Text(
                            "صافي ربح/خسارة السنة الحالية ($selectedCurrency): ${formatDecimalEn(net)} $selectedCurrency",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showClosingDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(MeyarIcons.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ترحيل قيد إقفال السنة المالية", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showClosingDialog) {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val net = yearProfit?.netProfit ?: BigDecimal.ZERO
        AlertDialog(
            onDismissRequest = { showClosingDialog = false },
            title = { Text("تأكيد إقفال السنة المالية $currentYear") },
            text = {
                Text(
                    "سيتم تسجيل قيد إقفال متوازن بترحيل صافي نتيجة العام (${formatDecimalEn(net)} $selectedCurrency) إلى حساب الأرباح المحتجزة دون حذف أي بيانات تاريخية."
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                    val now = System.currentTimeMillis()
                    val deviceId = DeviceIdentity.get(context)
                    val opId = UUID.randomUUID().toString()
                    val absAmount = net.abs()
                    val closingRows = if (absAmount.signum() > 0) {
                        listOf(
                            LedgerEntryEntity(
                                kind = "إقفال سنة مالية",
                                accountName = "الأرباح والخسائر",
                                counterpartyName = "YEAR-CLOSE-$currentYear",
                                amount = absAmount,
                                currency = selectedCurrency,
                                description = "قيد إقفال السنة المالية $currentYear",
                                debit = if (net.signum() >= 0) absAmount else BigDecimal.ZERO,
                                credit = if (net.signum() < 0) absAmount else BigDecimal.ZERO,
                                dateMillis = now,
                                updatedAt = now,
                                deviceId = deviceId,
                                operationId = opId
                            ),
                            LedgerEntryEntity(
                                kind = "إقفال سنة مالية",
                                accountName = "الأرباح المحتجزة",
                                counterpartyName = "YEAR-CLOSE-$currentYear",
                                amount = absAmount,
                                currency = selectedCurrency,
                                description = "ترحيل نتيجة السنة المالية $currentYear",
                                debit = if (net.signum() < 0) absAmount else BigDecimal.ZERO,
                                credit = if (net.signum() >= 0) absAmount else BigDecimal.ZERO,
                                dateMillis = now,
                                updatedAt = now,
                                deviceId = deviceId,
                                operationId = opId
                            )
                        )
                    } else emptyList()

                    scope.launch {
                        if (closingRows.isNotEmpty()) {
                            dao.insertBalancedEntries(closingRows)
                        }
                        showClosingDialog = false
                        Toast.makeText(context, "تم ترحيل قيد إقفال السنة المالية $currentYear", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("تأكيد الإقفال") }
            },
            dismissButton = { TextButton(onClick = { showClosingDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontSize = if (bold) 14.sp else 13.sp)
        Text(value, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = if (bold) 14.5.sp else 13.sp, color = valueColor)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtAgingScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val entries by dao.observeEntries().collectAsState(initial = emptyList())
    val currencies = remember { getConfiguredCurrencies(context) }
    val baseCurrency = currencies.first()
    var selectedCurrency by remember { mutableStateOf(baseCurrency) }
    var selectedBucket by remember { mutableStateOf("الكل") }
    val shopName = remember {
        context.getSharedPreferences("meyar_personal", android.content.Context.MODE_PRIVATE)
            .getString("shop_name_ar", "").orEmpty().ifBlank { "معيار برو" }
    }

    val allRows = remember(selectedCurrency, baseCurrency, accounts, entries) {
        computeDebtAging(selectedCurrency, baseCurrency, accounts, entries)
    }
    val visibleRows = allRows.filter { selectedBucket == "الكل" || it.bucket == selectedBucket }
    val buckets = listOf("الكل", "0-30 يوم", "31-60 يوم", "61-90 يوم", "+90 يوم")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("أعمار الديون") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } },
                actions = {
                    IconButton(onClick = {
                        val rows = visibleRows.map {
                            "${it.name} (${it.bucket})" to "${formatDecimalEn(it.totalDebt)} $selectedCurrency — ${it.daysOld} يوم"
                        }
                        printHtmlDocument(context, "تقرير أعمار الديون", documentHtml("تقرير أعمار الديون — $selectedCurrency", rows))
                    }) { Icon(MeyarIcons.Print, contentDescription = "طباعة PDF") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.forEach { code ->
                        FilterChip(selected = selectedCurrency == code, onClick = { selectedCurrency = code }, label = { Text(code) })
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    buckets.forEach { b ->
                        FilterChip(selected = selectedBucket == b, onClick = { selectedBucket = b }, label = { Text(b) })
                    }
                }
            }
            item {
                val (warnBg, warnFg) = warningBannerColors()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("0-30 يوم", "31-60 يوم", "61-90 يوم", "+90 يوم").forEach { bucket ->
                        val sum = allRows.filter { it.bucket == bucket }.fold(BigDecimal.ZERO) { a, r -> a.add(r.totalDebt) }
                        val bg = if (bucket == "+90 يوم") MaterialTheme.colorScheme.errorContainer
                        else if (bucket == "61-90 يوم") warnBg
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        val fg = if (bucket == "+90 يوم") MaterialTheme.colorScheme.onErrorContainer
                        else if (bucket == "61-90 يوم") warnFg
                        else MaterialTheme.colorScheme.onPrimaryContainer
                        Surface(Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = bg) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(bucket, fontSize = 10.sp, color = fg, maxLines = 1)
                                Text(formatDecimalEn(sum), fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            if (visibleRows.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد ديون مستحقة في هذه الفئة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(visibleRows, key = { it.accountId }) { row ->
                val isOverdue = row.daysOld > 60
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(row.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                "${row.type} • ${row.bucket} (${row.daysOld} يوم)",
                                fontSize = 12.sp,
                                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${formatDecimalEn(row.totalDebt)} $selectedCurrency",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            onClick = {
                                val message = CsvTools.buildWhatsAppReminderText(shopName, row.name, row.totalDebt, selectedCurrency, row.daysOld)
                                val digits = row.phone.filter { it.isDigit() }
                                val uri = if (digits.isNotBlank()) {
                                    Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}")
                                } else {
                                    Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
                                }
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                    .onFailure { shareText(context, "تذكير سداد", message) }
                            }
                        ) {
                            Icon(MeyarIcons.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("واتساب", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CsvExchangeScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val entries by dao.observeEntries().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }

    fun shareCsvFile(fileName: String, csvContent: String) {
        scope.launch {
            runCatching {
                val file = withContext(Dispatchers.IO) {
                    val out = File(context.cacheDir, fileName)
                    out.writeText(csvContent, Charsets.UTF_8)
                    out
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "تصدير ملف Excel / CSV"))
                status = "تم إنشاء الملف بنجاح: $fileName"
            }.onFailure {
                status = "تعذر تصدير الملف: ${it.message}"
            }
        }
    }

    val importItemsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!LicenseVerifier.requireWriteAccess(context)) return@rememberLauncherForActivityResult
        scope.launch {
            val imported = withContext(Dispatchers.IO) {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val rows = CsvTools.parseCsv(text)
                if (rows.size <= 1) return@withContext 0
                val deviceId = DeviceIdentity.get(context)
                val now = System.currentTimeMillis()
                var count = 0
                rows.drop(1).forEach { cols ->
                    val name = cols.getOrNull(0).orEmpty().trim()
                    if (name.isBlank()) return@forEach
                    val item = ItemEntity(
                        name = name,
                        currency = cols.getOrNull(1)?.ifBlank { "YER" } ?: "YER",
                        barcode = cols.getOrNull(2).orEmpty(),
                        purchasePrice = parseLocalizedDecimal(cols.getOrNull(3).orEmpty()) ?: BigDecimal.ZERO,
                        retailPrice = parseLocalizedDecimal(cols.getOrNull(4).orEmpty()) ?: BigDecimal.ZERO,
                        wholesalePrice = parseLocalizedDecimal(cols.getOrNull(5).orEmpty()) ?: BigDecimal.ZERO,
                        baseUnit = cols.getOrNull(6)?.ifBlank { "حبة" } ?: "حبة",
                        minStock = parseLocalizedDecimal(cols.getOrNull(7).orEmpty())?.toDouble() ?: 0.0,
                        updatedAt = now,
                        deviceId = deviceId
                    )
                    dao.insertItem(item)
                    count++
                }
                count
            }
            status = "تم استيراد $imported صنف من ملف CSV"
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }
    }

    val importAccountsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!LicenseVerifier.requireWriteAccess(context)) return@rememberLauncherForActivityResult
        scope.launch {
            val imported = withContext(Dispatchers.IO) {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val rows = CsvTools.parseCsv(text)
                if (rows.size <= 1) return@withContext 0
                val deviceId = DeviceIdentity.get(context)
                val now = System.currentTimeMillis()
                var count = 0
                rows.drop(1).forEach { cols ->
                    val name = cols.getOrNull(0).orEmpty().trim()
                    if (name.isBlank()) return@forEach
                    val account = AccountEntity(
                        name = name,
                        type = cols.getOrNull(1)?.ifBlank { "عميل" } ?: "عميل",
                        phone = cols.getOrNull(2).orEmpty(),
                        openingBalance = parseLocalizedDecimal(cols.getOrNull(3).orEmpty()) ?: BigDecimal.ZERO,
                        updatedAt = now,
                        deviceId = deviceId
                    )
                    dao.insertAccount(account)
                    count++
                }
                count
            }
            status = "تم استيراد $imported حساب من ملف CSV"
            Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تصدير واستيراد Excel / CSV") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "تُصدَّر الملفات بصيغة UTF-8 مع BOM لتفتح باللغة العربية مباشرة في Microsoft Excel دون تشويه الأحرف.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp
                )
            }
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("التصدير إلى Excel (CSV)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Button(modifier = Modifier.fillMaxWidth(), onClick = {
                            val csv = CsvTools.toCsvWithBom(
                                listOf("الاسم", "العملة", "الباركود", "سعر الشراء", "سعر المفرق", "سعر الجملة", "الوحدة", "حد التنبيه"),
                                items.filter { !it.deleted }.map {
                                    listOf(it.name, it.currency, it.barcode, it.purchasePrice.toPlainString(), it.retailPrice.toPlainString(), it.wholesalePrice.toPlainString(), it.baseUnit, it.minStock.toString())
                                }
                            )
                            shareCsvFile("meyar_items.csv", csv)
                        }) {
                            Icon(MeyarIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("تصدير الأصناف (${items.count { !it.deleted }})")
                        }
                        Button(modifier = Modifier.fillMaxWidth(), onClick = {
                            val csv = CsvTools.toCsvWithBom(
                                listOf("الاسم", "النوع", "الهاتف", "الرصيد الافتتاحي", "سقف الائتمان"),
                                accounts.filter { !it.deleted }.map {
                                    listOf(it.name, it.type, it.phone, it.openingBalance.toPlainString(), it.creditLimit.toPlainString())
                                }
                            )
                            shareCsvFile("meyar_accounts.csv", csv)
                        }) {
                            Icon(MeyarIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("تصدير الحسابات (${accounts.count { !it.deleted }})")
                        }
                        Button(modifier = Modifier.fillMaxWidth(), onClick = {
                            val csv = CsvTools.toCsvWithBom(
                                listOf("التاريخ", "النوع", "الحساب", "الصندوق", "المبلغ", "مدين", "دائن", "العملة", "البيان"),
                                entries.filter { !it.deleted }.map {
                                    listOf(formatDateTimeEn(it.dateMillis), it.kind, it.accountName, it.cashBoxName, it.amount.toPlainString(), it.debit.toPlainString(), it.credit.toPlainString(), it.currency, it.description)
                                }
                            )
                            shareCsvFile("meyar_ledger.csv", csv)
                        }) {
                            Icon(MeyarIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("تصدير القيود والحركات (${entries.count { !it.deleted }})")
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("الاستيراد من ملف CSV", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                            importItemsLauncher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel"))
                        }) {
                            Icon(MeyarIcons.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("استيراد أصناف من CSV")
                        }
                        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
                            importAccountsLauncher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel"))
                        }) {
                            Icon(MeyarIcons.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("استيراد حسابات من CSV")
                        }
                    }
                }
            }
            if (status.isNotBlank()) {
                item {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(status, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
