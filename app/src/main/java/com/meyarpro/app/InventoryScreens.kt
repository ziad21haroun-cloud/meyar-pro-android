package com.meyarpro.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meyarpro.app.data.InvoiceEntity
import com.meyarpro.app.data.InvoiceLineEntity
import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.CashBoxEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.ItemEntity
import com.meyarpro.app.data.MeyarDatabase
import com.meyarpro.app.data.StockMovementEntity
import com.meyarpro.app.data.WarehouseEntity
import com.meyarpro.app.cloud.DeviceIdentity
import com.meyarpro.app.cloud.LicenseVerifier
import kotlinx.coroutines.launch
import java.math.BigDecimal
import com.meyarpro.app.data.Money

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ItemsScreen(db: MeyarDatabase, onBack: () -> Unit, openAddItem: Boolean = false) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val movements by dao.observeStockMovements().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(openAddItem) }
    var editingItem by remember { mutableStateOf<ItemEntity?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val scope = rememberCoroutineScope()
    val visibleItems = items.filter {
        search.isBlank() || it.name.contains(search.trim(), true) || it.barcode.contains(search.trim(), true)
    }
    val allSelected = visibleItems.isNotEmpty() && visibleItems.all { it.id in selectedIds }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = "الأصناف",
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    val rows = visibleItems.map { item ->
                        val available = movements.filter { it.itemId == item.id && !it.deleted }.sumOf { it.quantity }
                        item.name to "مفرق: ${item.retailPrice} • المتوفر: $available ${item.baseUnit}"
                    }
                    printHtmlDocument(context, "الأصناف", documentHtml("قائمة الأصناف", rows))
                }
            )
        },
        bottomBar = {
            BottomSummaryBar(
                owed = BigDecimal.ZERO,
                due = BigDecimal.ZERO,
                customSummaryText = "عدد الأصناف : ${visibleItems.size}",
                trailingActionIcon = AppIcons.Add,
                trailingActionDescription = "إضافة صنف",
                onTrailingActionClick = { editingItem = null; showAdd = true },
                menuContent = { expanded, onDismiss ->
                    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                        DropdownMenuItem(text = { Text("إضافة صنف") }, onClick = { onDismiss(); editingItem = null; showAdd = true })
                        DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                            onDismiss()
                            selectedIds = visibleItems.map { it.id }.toSet()
                        })
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingItem = null; showAdd = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = AppIcons.Add, contentDescription = "إضافة صنف", modifier = Modifier.size(28.dp))
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            if (showSearch) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث بالاسم أو الباركود") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    singleLine = true
                )
            }
            if (selectedIds.isNotEmpty()) {
                SelectionActionBar(
                    selectedCount = selectedIds.size,
                    allSelected = allSelected,
                    onToggleSelectAll = {
                        selectedIds = if (allSelected) {
                            selectedIds - visibleItems.map { it.id }.toSet()
                        } else {
                            selectedIds + visibleItems.map { it.id }.toSet()
                        }
                    },
                    onMessageOrShare = {
                        val chosen = visibleItems.filter { it.id in selectedIds }
                        shareText(context, "الأصناف المحددة", chosen.joinToString("\n") { "${it.name} — مفرق: ${it.retailPrice} ${it.currency}" })
                    },
                    onPrint = {
                        val rows = visibleItems.filter { it.id in selectedIds }.map { item ->
                            item.name to "مفرق: ${item.retailPrice} • جملة: ${item.wholesalePrice} ${item.currency}"
                        }
                        printHtmlDocument(context, "الأصناف المحددة", documentHtml("الأصناف المحددة", rows))
                    },
                    onClose = { selectedIds = emptySet() }
                )
            }
            if (visibleItems.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (search.isBlank()) "لا توجد أصناف بعد" else "لا توجد أصناف مطابقة",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp)
                ) {
                    items(visibleItems, key = { it.id }) { item ->
                        val available = movements.filter { it.itemId == item.id && !it.deleted }.sumOf { it.quantity }
                        val isSelected = item.id in selectedIds
                        val isLowStock = item.minStock > 0 && available <= item.minStock
                        val isOutOfStock = available <= 0.0
                        val (warnBg, warnFg) = warningBannerColors()
                        val badgeColor = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                            isOutOfStock -> MaterialTheme.colorScheme.errorContainer
                            isLowStock -> warnBg
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                        val badgeTint = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isOutOfStock -> MaterialTheme.colorScheme.error
                            isLowStock -> warnFg
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val statusText = when {
                            isOutOfStock -> "نافذ"
                            isLowStock -> "منخفض"
                            else -> "${formatQuantityEn(available)} ${item.baseUnit}"
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (selectedIds.isNotEmpty()) {
                                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                        } else {
                                            editingItem = item
                                            showAdd = true
                                        }
                                    },
                                    onLongClick = {
                                        selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                    }
                                ),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            ),
                            border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = badgeColor,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = MeyarIcons.Inventory,
                                            contentDescription = null,
                                            tint = badgeTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            item.name,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = badgeColor
                                        ) {
                                            Text(
                                                statusText,
                                                color = badgeTint,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (item.barcode.isNotBlank()) {
                                        Text(
                                            "باركود: ${item.barcode}",
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "مفرق: ${formatAmountEn(item.retailPrice)} ${item.currency}",
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                        Text(
                                            "جملة: ${formatAmountEn(item.wholesalePrice)}",
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    if (item.unitsPerSecondary > 1.0 && item.secondaryUnit.isNotBlank()) {
                                        Text(
                                            "1 ${item.secondaryUnit} = ${formatQuantityEn(item.unitsPerSecondary)} ${item.baseUnit}",
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.secondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = AppIcons.Edit,
                                    contentDescription = "تعديل",
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddItemDialog(
            existingItem = editingItem,
            onDismiss = { showAdd = false; editingItem = null },
            onSave = { item ->
                if (LicenseVerifier.requireWriteAccess(context)) {
                    scope.launch {
                        val now = System.currentTimeMillis()
                        val saved = editingItem?.let { existing ->
                            item.copy(
                                id = existing.id,
                                updatedAt = now,
                                syncId = existing.syncId,
                                deviceId = DeviceIdentity.get(context),
                                operationId = java.util.UUID.randomUUID().toString()
                            )
                        } ?: item.copy(
                            updatedAt = now,
                            deviceId = DeviceIdentity.get(context)
                        )
                        val isNew = editingItem == null
                        if (isNew) dao.insertItem(saved) else dao.upsertItem(saved)
                        android.widget.Toast.makeText(
                            context,
                            if (isNew) "تم حفظ الصنف بنجاح" else "تم تحديث الصنف بنجاح",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        showAdd = false
                        editingItem = null
                    }
                }
            }
        )
    }
}

@Composable
private fun AddItemDialog(
    existingItem: ItemEntity? = null,
    onDismiss: () -> Unit,
    onSave: (ItemEntity) -> Unit
) {
    val context = LocalContext.current
    val configuredCurrencies = remember { getConfiguredCurrencies(context) }
    var name by remember(existingItem) { mutableStateOf(existingItem?.name ?: "") }
    var currency by remember(existingItem) { mutableStateOf(existingItem?.currency ?: configuredCurrencies.first()) }
    var barcode by remember(existingItem) { mutableStateOf(existingItem?.barcode ?: "") }
    var purchase by remember(existingItem) {
        mutableStateOf(
            existingItem?.purchasePrice?.takeIf { it.signum() != 0 }?.let { formatDecimalEn(it).replace(",", "") }.orEmpty()
        )
    }
    var retail by remember(existingItem) {
        mutableStateOf(
            existingItem?.retailPrice?.takeIf { it.signum() != 0 }?.let { formatDecimalEn(it).replace(",", "") }.orEmpty()
        )
    }
    var wholesale by remember(existingItem) {
        mutableStateOf(
            existingItem?.wholesalePrice?.takeIf { it.signum() != 0 }?.let { formatDecimalEn(it).replace(",", "") }.orEmpty()
        )
    }
    var unit by remember(existingItem) { mutableStateOf(existingItem?.baseUnit ?: "حبة") }
    var minStock by remember(existingItem) {
        mutableStateOf(
            existingItem?.minStock?.takeIf { it > 0.0 }?.let { formatQuantityEn(it).replace(",", "") }.orEmpty()
        )
    }
    var showSecondaryUnit by remember(existingItem) {
        mutableStateOf((existingItem?.unitsPerSecondary ?: 1.0) > 1.0)
    }
    var secondaryUnit by remember(existingItem) { mutableStateOf(existingItem?.secondaryUnit ?: "كرتون") }
    var unitsPerSecondary by remember(existingItem) {
        mutableStateOf(
            existingItem?.unitsPerSecondary?.takeIf { it > 1.0 }?.let { formatQuantityEn(it).replace(",", "") }.orEmpty()
        )
    }
    var secondaryRetail by remember(existingItem) {
        mutableStateOf(
            existingItem?.secondaryRetailPrice?.takeIf { it.signum() != 0 }?.let { formatDecimalEn(it).replace(",", "") }.orEmpty()
        )
    }
    var secondaryWholesale by remember(existingItem) {
        mutableStateOf(
            existingItem?.secondaryWholesalePrice?.takeIf { it.signum() != 0 }?.let { formatDecimalEn(it).replace(",", "") }.orEmpty()
        )
    }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    val canSave = name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MeyarIcons.Inventory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        if (existingItem == null) "إضافة صنف جديد" else "تعديل الصنف",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "أدخل بيانات الصنف والأسعار ثم اضغط حفظ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الصنف *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "عملة التسعير",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        configuredCurrencies.forEach { code ->
                            FilterChip(
                                selected = currency == code,
                                onClick = { currency = code },
                                label = { Text(code, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text("الباركود (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        IconButton(onClick = { showBarcodeScanner = true }) {
                            Icon(
                                imageVector = MeyarIcons.Barcode,
                                contentDescription = "مسح الباركود بالكاميرا",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchase,
                        onValueChange = { purchase = normalizeNumericInput(it) },
                        label = { Text("سعر الشراء") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = retail,
                        onValueChange = { retail = normalizeNumericInput(it) },
                        label = { Text("سعر المفرق") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wholesale,
                        onValueChange = { wholesale = normalizeNumericInput(it) },
                        label = { Text("سعر الجملة") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStock,
                        onValueChange = { minStock = normalizeNumericInput(it) },
                        label = { Text("حد التنبيه") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("الوحدة الأساسية (مثال: حبة)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilterChip(
                    selected = showSecondaryUnit,
                    onClick = { showSecondaryUnit = !showSecondaryUnit },
                    label = { Text("إضافة وحدة كرتون / عبوة (اختياري)") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (showSecondaryUnit) MeyarIcons.Check else MeyarIcons.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                AnimatedVisibility(visible = showSecondaryUnit) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = secondaryUnit,
                                onValueChange = { secondaryUnit = it },
                                label = { Text("اسم العبوة") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = unitsPerSecondary,
                                onValueChange = { unitsPerSecondary = normalizeNumericInput(it) },
                                label = { Text("العدد بالعبوة") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = secondaryRetail,
                                onValueChange = { secondaryRetail = normalizeNumericInput(it) },
                                label = { Text("مفرق العبوة") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = secondaryWholesale,
                                onValueChange = { secondaryWholesale = normalizeNumericInput(it) },
                                label = { Text("جملة العبوة") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                shape = RoundedCornerShape(12.dp),
                onClick = {
                    val countPerPack = if (showSecondaryUnit) {
                        (parseLocalizedDecimal(unitsPerSecondary)?.toDouble() ?: 1.0).coerceAtLeast(1.0)
                    } else 1.0
                    onSave(
                        ItemEntity(
                            name = name.trim(),
                            currency = currency,
                            barcode = barcode.trim(),
                            purchasePrice = parseLocalizedDecimal(purchase) ?: BigDecimal.ZERO,
                            retailPrice = parseLocalizedDecimal(retail) ?: BigDecimal.ZERO,
                            wholesalePrice = parseLocalizedDecimal(wholesale) ?: BigDecimal.ZERO,
                            baseUnit = unit.trim().ifBlank { "حبة" },
                            minStock = parseLocalizedDecimal(minStock)?.toDouble() ?: 0.0,
                            secondaryUnit = secondaryUnit.trim().ifBlank { "كرتون" },
                            unitsPerSecondary = countPerPack,
                            secondaryRetailPrice = if (showSecondaryUnit) parseLocalizedDecimal(secondaryRetail) ?: BigDecimal.ZERO else BigDecimal.ZERO,
                            secondaryWholesalePrice = if (showSecondaryUnit) parseLocalizedDecimal(secondaryWholesale) ?: BigDecimal.ZERO else BigDecimal.ZERO
                        )
                    )
                }
            ) {
                Icon(MeyarIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (existingItem == null) "حفظ الصنف" else "حفظ التعديلات", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود الصنف",
            onDismiss = { showBarcodeScanner = false },
            onScanned = { code ->
                barcode = code.trim()
                showBarcodeScanner = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WarehousesScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val warehouses by dao.observeWarehouses().collectAsState(initial = emptyList())
    val movements by dao.observeStockMovements().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val scope = rememberCoroutineScope()

    val visibleWarehouses = warehouses.filter {
        search.isBlank() || it.name.contains(search.trim(), true)
    }
    val allSelected = visibleWarehouses.isNotEmpty() && visibleWarehouses.all { it.id in selectedIds }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = "المخازن والجرد",
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    val rows = visibleWarehouses.map { w -> w.name to "مخزن" }
                    printHtmlDocument(context, "المخازن", documentHtml("قائمة المخازن", rows))
                }
            )
        },
        bottomBar = {
            BottomSummaryBar(
                owed = BigDecimal.ZERO,
                due = BigDecimal.ZERO,
                customSummaryText = "المخازن : ${visibleWarehouses.size}   •   الحركات : ${movements.size}",
                trailingActionIcon = AppIcons.Add,
                trailingActionDescription = "إضافة مخزن",
                onTrailingActionClick = { showAdd = true },
                menuContent = { expanded, onDismiss ->
                    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                        DropdownMenuItem(text = { Text("إضافة مخزن") }, onClick = { onDismiss(); showAdd = true })
                        DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                            onDismiss()
                            selectedIds = visibleWarehouses.map { it.id }.toSet()
                        })
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = AppIcons.Add, contentDescription = "إضافة مخزن", modifier = Modifier.size(28.dp))
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            if (showSearch) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث باسم المخزن") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    singleLine = true
                )
            }
            if (selectedIds.isNotEmpty()) {
                SelectionActionBar(
                    selectedCount = selectedIds.size,
                    allSelected = allSelected,
                    onToggleSelectAll = {
                        selectedIds = if (allSelected) {
                            selectedIds - visibleWarehouses.map { it.id }.toSet()
                        } else {
                            selectedIds + visibleWarehouses.map { it.id }.toSet()
                        }
                    },
                    onMessageOrShare = {
                        val chosen = visibleWarehouses.filter { it.id in selectedIds }
                        shareText(context, "المخازن المحددة", chosen.joinToString("\n") { it.name })
                    },
                    onPrint = {
                        val rows = visibleWarehouses.filter { it.id in selectedIds }.map { it.name to "مخزن" }
                        printHtmlDocument(context, "المخازن المحددة", documentHtml("المخازن المحددة", rows))
                    },
                    onClose = { selectedIds = emptySet() }
                )
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp)
            ) {
                item { Text("المخازن", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                if (visibleWarehouses.isEmpty()) item { Text("لا توجد مخازن بعد", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(visibleWarehouses, key = { it.id }) { warehouse ->
                    val isSelected = warehouse.id in selectedIds
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (selectedIds.isNotEmpty()) {
                                        selectedIds = if (isSelected) selectedIds - warehouse.id else selectedIds + warehouse.id
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isSelected) selectedIds - warehouse.id else selectedIds + warehouse.id
                                }
                            ),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        ),
                        border = if (isSelected) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                    ) {
                        Text(
                            warehouse.name,
                            Modifier.padding(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                item { Text("الحركات المخزنية", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                if (movements.isEmpty()) item { Text("لا توجد حركة مخزنية", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(movements) { movement ->
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(movement.kind, fontWeight = FontWeight.Bold)
                            Text("الكمية: ${movement.quantity}  •  التكلفة: ${movement.unitCost}")
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة مخزن") },
            text = { OutlinedTextField(name, { name = it }, label = { Text("اسم المخزن") }) },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        if (LicenseVerifier.requireWriteAccess(context)) {
                            scope.launch {
                                dao.insertWarehouse(WarehouseEntity(name = name.trim()))
                                name = ""
                                showAdd = false
                            }
                        }
                    }
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("إلغاء") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun InvoicesScreen(db: MeyarDatabase, onBack: () -> Unit, openNewInvoice: Boolean = false) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val invoices by dao.observeInvoices().collectAsState(initial = emptyList())
    val deleted by dao.observeDeletedInvoices().collectAsState(initial = emptyList())
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val warehouses by dao.observeWarehouses().collectAsState(initial = emptyList())
    val stockMovements by dao.observeStockMovements().collectAsState(initial = emptyList())
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val cashBoxes by dao.observeCashBoxes().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var showAdd by remember { mutableStateOf(openNewInvoice) }
    var selectedInvoiceId by remember { mutableStateOf<Long?>(null) }
    var period by remember { mutableStateOf("الكل") }
    var offset by remember { mutableStateOf(0) }
    var customFrom by remember { mutableStateOf<Long?>(null) }
    var customTo by remember { mutableStateOf<Long?>(null) }
    var showFilters by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val selectedInvoice = invoices.firstOrNull { it.id == selectedInvoiceId }
    if (selectedInvoice != null) {
        InvoiceDetailsScreen(db, selectedInvoice, onBack = { selectedInvoiceId = null })
        return
    }

    val displayRange = computeDisplayDateRange(period, offset, customFrom, customTo)
    val filterByDate = period != "الكل" || customFrom != null || customTo != null
    val visibleInvoices = invoices.filter { inv ->
        val matchesDate = !filterByDate || inv.dateMillis in displayRange.first..displayRange.second
        val term = search.trim()
        val matchesSearch = term.isBlank() ||
            inv.partyName.contains(term, true) ||
            inv.type.contains(term, true) ||
            inv.id.toString().contains(term)
        matchesDate && matchesSearch
    }
    val allSelected = visibleInvoices.isNotEmpty() && visibleInvoices.all { it.id in selectedIds }
    val totalAmount = visibleInvoices.fold(BigDecimal.ZERO) { sum, inv -> sum + inv.total }
    val totalPaid = visibleInvoices.fold(BigDecimal.ZERO) { sum, inv -> sum + inv.paidAmount }

    @Composable
    fun InvoicesSelectionBar() {
        SelectionActionBar(
            selectedCount = selectedIds.size,
            allSelected = allSelected,
            onToggleSelectAll = {
                selectedIds = if (allSelected) {
                    selectedIds - visibleInvoices.map { it.id }.toSet()
                } else {
                    selectedIds + visibleInvoices.map { it.id }.toSet()
                }
            },
            onDelete = {
                if (LicenseVerifier.requireWriteAccess(context)) {
                    scope.launch {
                        visibleInvoices.filter { it.id in selectedIds }.forEach { inv ->
                            dao.moveInvoiceToTrash(inv.id, DeviceIdentity.get(context))
                        }
                        selectedIds = emptySet()
                    }
                }
            },
            onMessageOrShare = {
                val chosen = visibleInvoices.filter { it.id in selectedIds }
                shareText(context, "الفواتير المحددة", chosen.joinToString("\n") { "${it.type} #${it.id} — ${it.partyName}: ${formatAmountEn(it.total)} ${it.currency}" })
            },
            onPrint = {
                val rows = visibleInvoices.filter { it.id in selectedIds }.map {
                    "${it.type} #${it.id} • ${it.partyName.ifBlank { "عميل نقدي" }}" to "${formatAmountEn(it.total)} ${it.currency}"
                }
                printHtmlDocument(context, "الفواتير المحددة", documentHtml("الفواتير المحددة", rows))
            },
            onClose = { selectedIds = emptySet() }
        )
    }

    Scaffold(
        topBar = {
            MeyarScreenTopBar(
                title = "الفواتير والكاشير",
                onBack = onBack,
                onSearchClick = { showSearch = !showSearch },
                onPrintClick = {
                    val rows = visibleInvoices.map {
                        "${it.type} #${it.id} • ${it.partyName.ifBlank { "عميل نقدي" }}" to "${formatAmountEn(it.total)} ${it.currency}"
                    }
                    printHtmlDocument(context, "الفواتير", documentHtml("قائمة الفواتير", rows))
                },
                onFilterClick = { showFilters = !showFilters }
            )
        },
        bottomBar = {
            if (tab == 0) {
                BottomSummaryBar(
                    owed = totalAmount,
                    due = totalPaid,
                    customSummaryText = "الإجمالي : ${formatAmountEn(totalAmount)}   المدفوع : ${formatAmountEn(totalPaid)}   المتبقي : ${formatAmountEn(totalAmount - totalPaid)}",
                    trailingActionIcon = AppIcons.Add,
                    trailingActionDescription = "فاتورة جديدة",
                    onTrailingActionClick = { showAdd = true },
                    menuContent = { expanded, onDismiss ->
                        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                            DropdownMenuItem(text = { Text("فاتورة جديدة") }, onClick = { onDismiss(); showAdd = true })
                            DropdownMenuItem(text = { Text("تحديد الكل") }, onClick = {
                                onDismiss()
                                selectedIds = visibleInvoices.map { it.id }.toSet()
                            })
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الفواتير") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الكاشير") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("السلة") })
            }
            if (tab == 0) {
                if (showSearch) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("ابحث برقم الفاتورة أو الاسم أو النوع") },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        singleLine = true
                    )
                }
                if (showFilters) {
                    Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                        Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PeriodRadioRow(
                                selectedPeriod = period,
                                onSelect = { period = it; offset = 0; customFrom = null; customTo = null }
                            )
                            if (selectedIds.isNotEmpty()) InvoicesSelectionBar()
                            DateRangeBar(
                                fromMillis = displayRange.first,
                                toMillis = displayRange.second,
                                onPickFrom = { showDatePicker(context, displayRange.first, false) { customFrom = it } },
                                onPickTo = { showDatePicker(context, displayRange.second, true) { customTo = it } },
                                onPrevPeriod = { if (period == "الكل") period = "شهري"; customFrom = null; customTo = null; offset -= 1 },
                                onNextPeriod = { if (period == "الكل") period = "شهري"; customFrom = null; customTo = null; offset += 1 }
                            )
                        }
                    }
                } else if (selectedIds.isNotEmpty()) {
                    InvoicesSelectionBar()
                }
                if (visibleInvoices.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("لا توجد فواتير بعد", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
                    ) {
                        items(visibleInvoices, key = { it.id }) { invoice ->
                            val isSelected = invoice.id in selectedIds
                            InvoiceCard(
                                invoice = invoice,
                                isSelected = isSelected,
                                onClick = {
                                    if (selectedIds.isNotEmpty()) {
                                        selectedIds = if (isSelected) selectedIds - invoice.id else selectedIds + invoice.id
                                    } else {
                                        selectedInvoiceId = invoice.id
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isSelected) selectedIds - invoice.id else selectedIds + invoice.id
                                },
                                onTrash = {
                                    if (LicenseVerifier.requireWriteAccess(context)) {
                                        scope.launch { dao.moveInvoiceToTrash(invoice.id, DeviceIdentity.get(context)) }
                                    }
                                }
                            )
                        }
                    }
                }
            } else if (tab == 1) {
                CashierView(db)
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (deleted.isEmpty()) item { Text("السلة فارغة", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(deleted) { invoice ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(invoice.type, fontWeight = FontWeight.Bold)
                                    Text("الإجمالي: ${invoice.total}")
                                }
                                TextButton(onClick = {
                                    if (LicenseVerifier.requireWriteAccess(context)) {
                                        scope.launch { dao.restoreInvoice(invoice.id, DeviceIdentity.get(context)) }
                                    }
                                }) { Text("استرجاع") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        NewInvoiceDialog(
            items = items,
            warehouses = warehouses,
            stockMovements = stockMovements,
            accounts = accounts,
            cashBoxes = cashBoxes,
            onDismiss = { showAdd = false },
            onSave = { draft ->
                if (LicenseVerifier.requireWriteAccess(context)) {
                    scope.launch {
                        dao.insertInvoiceWithDetails(
                            invoice = draft.invoice,
                            lines = draft.lines,
                            movements = draft.movements,
                            ledgerEntries = draft.ledgerEntries
                        )
                        showAdd = false
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InvoiceCard(
    invoice: InvoiceEntity,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onTrash: () -> Unit
) {
    val context = LocalContext.current
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val mainText = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subText = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    val iconTint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = if (isSelected) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${invoice.type} #${invoice.id}",
                    color = mainText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    "${formatAmountEn(invoice.total)} ${currencyShortSuffix(invoice.currency)}",
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else DebitColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Text(
                "${invoice.partyName.ifBlank { "عميل نقدي" }}  •  المدفوع: ${formatAmountEn(invoice.paidAmount)}",
                color = subText,
                fontSize = 11.sp
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDateTimeEn(invoice.dateMillis), color = subText, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        printHtmlDocument(
                            context,
                            "فاتورة ${invoice.id}",
                            documentHtml(
                                invoice.type,
                                listOf(
                                    "رقم الفاتورة" to invoice.id.toString(),
                                    "الطرف" to invoice.partyName.ifBlank { "عميل نقدي" },
                                    "التاريخ" to formatDateTimeEn(invoice.dateMillis),
                                    "الإجمالي قبل الخصم" to invoice.subtotal.toString(),
                                    "الخصم" to invoice.discountAmount.toString(),
                                    "الضريبة" to invoice.taxAmount.toString(),
                                    "الإجمالي" to invoice.total.toString(),
                                    "المدفوع" to invoice.paidAmount.toString()
                                )
                            )
                        )
                    }) { Text("PDF", color = iconTint, fontSize = 11.sp) }
                    TextButton(onClick = {
                        shareText(
                            context,
                            "فاتورة ${invoice.id}",
                            "${invoice.type}\nالطرف: ${invoice.partyName}\nالإجمالي: ${invoice.total}\nالمدفوع: ${invoice.paidAmount}"
                        )
                    }) { Text("مشاركة", color = iconTint, fontSize = 11.sp) }
                    TextButton(onClick = onTrash) {
                        Text("حذف", color = if (isSelected) MaterialTheme.colorScheme.onPrimary else DebitColor, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoiceDetailsScreen(
    db: MeyarDatabase,
    invoice: InvoiceEntity,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val lines by dao.observeInvoiceLines(invoice.id).collectAsState(initial = emptyList())
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val itemNames = items.associate { it.id to it.name }
    val lineRows = lines.map { line ->
        val name = itemNames[line.itemId] ?: "صنف محذوف"
        val lineTotal = line.quantity * line.unitPrice - line.discountAmount + line.taxAmount
        Triple(name, line, lineTotal)
    }
    var returnTarget by remember { mutableStateOf<Pair<String, InvoiceLineEntity>?>(null) }
    var returnQtyInput by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }
    var editParty by remember(invoice) { mutableStateOf(invoice.partyName) }
    var editPaid by remember(invoice) { mutableStateOf(invoice.paidAmount.stripTrailingZeros().toPlainString()) }
    var currentInvoice by remember(invoice) { mutableStateOf(invoice) }
    val isReturnInvoice = currentInvoice.type.contains("مرتجع")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل ${currentInvoice.type}") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } },
                actions = {
                    if (!isReturnInvoice) {
                        IconButton(onClick = {
                            editParty = currentInvoice.partyName
                            editPaid = currentInvoice.paidAmount.stripTrailingZeros().toPlainString()
                            showEditDialog = true
                        }) {
                            Icon(MeyarIcons.Edit, contentDescription = "تعديل الفاتورة")
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("رقم الفاتورة: ${currentInvoice.syncId.take(8)}", fontWeight = FontWeight.Bold)
                        Text("العميل / المورد: ${currentInvoice.partyName}")
                        Text("التاريخ: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(currentInvoice.dateMillis))}")
                        Text("الحالة: ${currentInvoice.status}")
                        Text("العملة: ${currentInvoice.currency}")
                    }
                }
            }
            item { Text("الأصناف", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            if (lines.isEmpty()) {
                item { Text("لا توجد تفاصيل أصناف مرتبطة بهذه الفاتورة.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(lineRows) { (name, line, lineTotal) ->
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(name, fontWeight = FontWeight.Bold)
                                Text("${formatQuantityEn(line.quantity)} × ${formatAmountEn(line.unitPrice)} ${currentInvoice.currency}")
                                if (line.discountAmount > 0) Text("الخصم: ${formatAmountEn(line.discountAmount)} ${currentInvoice.currency}")
                                if (line.taxAmount > 0) Text("الضريبة: ${formatAmountEn(line.taxAmount)} ${currentInvoice.currency}")
                                Text("الإجمالي: ${formatAmountEn(lineTotal)} ${currentInvoice.currency}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                            if (!isReturnInvoice) {
                                OutlinedButton(
                                    onClick = {
                                        returnTarget = name to line
                                        returnQtyInput = formatQuantityEn(line.quantity).replace(",", "")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("مرتجع جزئي", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("الإجمالي قبل الخصم: ${formatAmountEn(currentInvoice.subtotal)} ${currentInvoice.currency}")
                        Text("الخصم: ${formatAmountEn(currentInvoice.discountAmount)} ${currentInvoice.currency}")
                        Text("الضريبة: ${formatAmountEn(currentInvoice.taxAmount)} ${currentInvoice.currency}")
                        Text("الإجمالي: ${formatAmountEn(currentInvoice.total)} ${currentInvoice.currency}", fontWeight = FontWeight.Bold)
                        Text("المدفوع: ${formatAmountEn(currentInvoice.paidAmount)} ${currentInvoice.currency}")
                        Text("المتبقي: ${formatAmountEn((currentInvoice.total - currentInvoice.paidAmount).coerceAtLeast(BigDecimal.ZERO))} ${currentInvoice.currency}")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val rows = listOf(
                            "رقم الفاتورة" to currentInvoice.syncId.take(8),
                            "الحساب" to currentInvoice.partyName,
                            "التاريخ" to java.text.DateFormat.getDateTimeInstance().format(java.util.Date(currentInvoice.dateMillis))
                        ) + lineRows.map { (name, line, total) ->
                            name to "${formatQuantityEn(line.quantity)} × ${formatAmountEn(line.unitPrice)} = ${formatAmountEn(total)} ${currentInvoice.currency}"
                        } + listOf(
                            "الإجمالي" to "${formatAmountEn(currentInvoice.total)} ${currentInvoice.currency}",
                            "المدفوع" to "${formatAmountEn(currentInvoice.paidAmount)} ${currentInvoice.currency}",
                            "المتبقي" to "${formatAmountEn((currentInvoice.total - currentInvoice.paidAmount).coerceAtLeast(BigDecimal.ZERO))} ${currentInvoice.currency}"
                        )
                        printHtmlDocument(context, "فاتورة ${currentInvoice.syncId.take(8)}", documentHtml(currentInvoice.type, rows))
                    }) {
                        Icon(MeyarIcons.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تصدير PDF")
                    }
                    OutlinedButton(onClick = {
                        val rows = lineRows.joinToString("\n") { (name, line, total) ->
                            "$name: ${formatQuantityEn(line.quantity)} × ${formatAmountEn(line.unitPrice)} = ${formatAmountEn(total)} ${currentInvoice.currency}"
                        }
                        shareText(
                            context,
                            "فاتورة ${currentInvoice.syncId.take(8)}",
                            "${currentInvoice.type}\n${currentInvoice.partyName}\n$rows\nالإجمالي: ${formatAmountEn(currentInvoice.total)} ${currentInvoice.currency}\nالمدفوع: ${formatAmountEn(currentInvoice.paidAmount)} ${currentInvoice.currency}"
                        )
                    }) {
                        Icon(MeyarIcons.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة")
                    }
                }
            }
        }
    }

    returnTarget?.let { (itemName, line) ->
        val qty = parseLocalizedDecimal(returnQtyInput)?.toDouble() ?: 0.0
        val qtyValid = qty > 0.0 && qty <= line.quantity
        AlertDialog(
            onDismissRequest = { returnTarget = null },
            title = { Text("مرتجع جزئي — $itemName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الكمية الأصلية: ${formatQuantityEn(line.quantity)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = returnQtyInput,
                        onValueChange = { returnQtyInput = normalizeNumericInput(it) },
                        label = { Text("الكمية المرتجعة") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (qtyValid) {
                        val returnAmt = line.unitPrice.multiply(BigDecimal.valueOf(qty))
                        Text("قيمة المرتجع: ${formatAmountEn(returnAmt)} ${currentInvoice.currency}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = qtyValid,
                    onClick = {
                        if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                        val now = System.currentTimeMillis()
                        val deviceId = DeviceIdentity.get(context)
                        val isSale = currentInvoice.type.contains("مبيعات")
                        val returnType = if (isSale) "مرتجع مبيعات" else "مرتجع مشتريات"
                        val returnAmount = line.unitPrice.multiply(BigDecimal.valueOf(qty))
                        val returnCost = line.costPrice.multiply(BigDecimal.valueOf(qty))
                        val retInvoice = InvoiceEntity(
                            type = returnType,
                            currency = currentInvoice.currency,
                            partyName = currentInvoice.partyName,
                            warehouseId = currentInvoice.warehouseId,
                            subtotal = returnAmount,
                            total = returnAmount,
                            paidAmount = BigDecimal.ZERO,
                            status = "مرتجع",
                            dateMillis = now,
                            updatedAt = now,
                            deviceId = deviceId
                        )
                        val retLine = InvoiceLineEntity(
                            invoiceId = 0,
                            itemId = line.itemId,
                            quantity = qty,
                            unitPrice = line.unitPrice,
                            costPrice = line.costPrice
                        )
                        val stockMovement = StockMovementEntity(
                            itemId = line.itemId,
                            warehouseId = currentInvoice.warehouseId,
                            quantity = if (isSale) qty else -qty,
                            unitCost = line.costPrice,
                            kind = returnType,
                            dateMillis = now,
                            updatedAt = now,
                            deviceId = deviceId,
                            operationId = retInvoice.operationId
                        )
                        val ledgerEntries = buildList {
                            add(
                                LedgerEntryEntity(
                                    kind = returnType,
                                    accountName = if (isSale) "مرتجعات المبيعات" else currentInvoice.partyName,
                                    counterpartyName = retInvoice.syncId,
                                    amount = returnAmount,
                                    currency = currentInvoice.currency,
                                    description = "$returnType من الفاتورة ${currentInvoice.syncId.take(8)} — $itemName",
                                    debit = returnAmount,
                                    dateMillis = now,
                                    updatedAt = now,
                                    deviceId = deviceId,
                                    operationId = retInvoice.operationId
                                )
                            )
                            add(
                                LedgerEntryEntity(
                                    kind = returnType,
                                    accountName = if (isSale) currentInvoice.partyName else "مرتجعات المشتريات",
                                    counterpartyName = retInvoice.syncId,
                                    amount = returnAmount,
                                    currency = currentInvoice.currency,
                                    description = "$returnType من الفاتورة ${currentInvoice.syncId.take(8)} — $itemName",
                                    credit = returnAmount,
                                    dateMillis = now,
                                    updatedAt = now,
                                    deviceId = deviceId,
                                    operationId = retInvoice.operationId
                                )
                            )
                            if (isSale && returnCost.signum() > 0) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "استعادة مخزون",
                                        accountName = "المخزون",
                                        counterpartyName = retInvoice.syncId,
                                        amount = returnCost,
                                        currency = currentInvoice.currency,
                                        description = "استعادة تكلفة $itemName",
                                        debit = returnCost,
                                        dateMillis = now,
                                        updatedAt = now,
                                        deviceId = deviceId,
                                        operationId = retInvoice.operationId
                                    )
                                )
                                add(
                                    LedgerEntryEntity(
                                        kind = "عكس تكلفة بضاعة",
                                        accountName = "تكلفة البضاعة المباعة",
                                        counterpartyName = retInvoice.syncId,
                                        amount = returnCost,
                                        currency = currentInvoice.currency,
                                        description = "عكس تكلفة $itemName",
                                        credit = returnCost,
                                        dateMillis = now,
                                        updatedAt = now,
                                        deviceId = deviceId,
                                        operationId = retInvoice.operationId
                                    )
                                )
                            }
                        }
                        scope.launch {
                            dao.insertInvoiceWithDetails(retInvoice, listOf(retLine), listOf(stockMovement), ledgerEntries)
                            returnTarget = null
                            android.widget.Toast.makeText(context, "تم تسجيل $returnType بنجاح", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                ) { Text("تسجيل المرتجع") }
            },
            dismissButton = { TextButton(onClick = { returnTarget = null }) { Text("إلغاء") } }
        )
    }

    if (showEditDialog) {
        val parsedPaid = parseLocalizedDecimal(editPaid) ?: BigDecimal.ZERO
        val paidValid = parsedPaid >= BigDecimal.ZERO && parsedPaid <= currentInvoice.total
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("تعديل بيانات الفاتورة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editParty,
                        onValueChange = { editParty = it },
                        label = { Text("العميل / المورد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editPaid,
                        onValueChange = { editPaid = normalizeNumericInput(it) },
                        label = { Text("المبلغ المدفوع (${currentInvoice.currency})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!paidValid) {
                        Text("المبلغ المدفوع يجب أن يكون بين 0 وإجمالي الفاتورة.", color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = paidValid,
                    onClick = {
                        if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                        val newStatus = when {
                            parsedPaid.compareTo(currentInvoice.total) >= 0 -> "مدفوعة"
                            parsedPaid.signum() > 0 -> "مدفوعة جزئياً"
                            else -> "آجلة"
                        }
                        val updated = currentInvoice.copy(
                            partyName = editParty.trim(),
                            paidAmount = parsedPaid,
                            status = newStatus,
                            updatedAt = System.currentTimeMillis(),
                            deviceId = DeviceIdentity.get(context),
                            operationId = java.util.UUID.randomUUID().toString()
                        )
                        scope.launch {
                            dao.upsertSyncedInvoice(updated)
                            currentInvoice = updated
                            showEditDialog = false
                            android.widget.Toast.makeText(context, "تم تحديث بيانات الفاتورة", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                ) { Text("حفظ التعديلات") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("إلغاء") } }
        )
    }
}

private data class InvoiceDraft(
    val invoice: InvoiceEntity,
    val lines: List<InvoiceLineEntity>,
    val movements: List<StockMovementEntity>,
    val ledgerEntries: List<LedgerEntryEntity>
)

@Composable
private fun NewInvoiceDialog(
    items: List<ItemEntity>,
    warehouses: List<WarehouseEntity>,
    stockMovements: List<StockMovementEntity>,
    accounts: List<AccountEntity>,
    cashBoxes: List<CashBoxEntity>,
    onDismiss: () -> Unit,
    onSave: (InvoiceDraft) -> Unit
) {
    val context = LocalContext.current
    val settings = context.getSharedPreferences("meyar_settings", android.content.Context.MODE_PRIVATE)
    val showDiscount = settings.getBoolean("invoice_discount", true)
    val showTax = settings.getBoolean("invoice_tax", true)
    var type by remember { mutableStateOf("مبيعات") }
    var party by remember { mutableStateOf("") }
    var selectedParty by remember { mutableStateOf<AccountEntity?>(null) }
    var itemSearch by remember { mutableStateOf("") }
    var selectedItem by remember { mutableStateOf<ItemEntity?>(null) }
    var quantity by remember { mutableStateOf("1") }
    var unitPrice by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("") }
    var taxPercent by remember { mutableStateOf("0") }
    var paid by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(getConfiguredCurrencies(context).first()) }
    var warehouseId by remember { mutableStateOf(warehouses.firstOrNull()?.id ?: 0L) }
    var cashBoxName by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var error by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf<List<InvoiceLineEntity>>(emptyList()) }
    val subtotal = lines.sumOf { it.quantity * it.unitPrice }
    val discountValue = parseLocalizedDecimal(discount) ?: BigDecimal.ZERO
    val taxRate = parseLocalizedDecimal(taxPercent) ?: BigDecimal.ZERO
    val taxBase = (subtotal - discountValue).coerceAtLeast(BigDecimal.ZERO)
    val tax = taxBase.multiply(taxRate).divide(BigDecimal("100"), java.math.MathContext.DECIMAL128)
    val total = subtotal - discountValue + tax
    val paidValue = parseLocalizedDecimal(paid) ?: BigDecimal.ZERO
    val selectedCashBox = cashBoxes.firstOrNull { it.name == cashBoxName && it.currency == currency }
    val accountType = if (type == "مبيعات") "عميل" else "مورد"
    val matchingAccounts = accounts.filter {
        it.type == accountType && party.isNotBlank() && it.name.contains(party, ignoreCase = true)
    }.take(5)
    val matchingItems = items.filter {
        it.currency == currency &&
            (itemSearch.isBlank() || it.name.contains(itemSearch, ignoreCase = true) || it.barcode.contains(itemSearch))
    }
    val discountValid = discountValue >= BigDecimal.ZERO && discountValue <= subtotal
    val taxValid = taxRate >= BigDecimal.ZERO
    val paidValid = paidValue >= BigDecimal.ZERO && paidValue <= total
    val needsParty = total - paidValue > BigDecimal.ZERO && selectedParty == null
    val needsCashBox = paidValue > BigDecimal.ZERO && selectedCashBox == null
    val hasWarehouse = warehouses.any { it.id == warehouseId }
    val saleOutOfStock = type == "مبيعات" && lines.groupBy { it.itemId }.any { (itemId, invoiceLines) ->
        val available = stockMovements
            .filter { it.itemId == itemId && it.warehouseId == warehouseId && !it.deleted }
            .sumOf { it.quantity }
        invoiceLines.sumOf { it.quantity } > available
    }
    val canSave = lines.isNotEmpty() && hasWarehouse && discountValid && taxValid &&
        total > BigDecimal.ZERO && paidValid && !needsParty && !needsCashBox && !saleOutOfStock

    LaunchedEffect(warehouses) {
        if (warehouses.none { it.id == warehouseId }) warehouseId = warehouses.firstOrNull()?.id ?: 0L
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (type == "مبيعات") "فاتورة بيع" else "فاتورة شراء") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("مبيعات", "مشتريات").forEach { option ->
                            FilterChip(
                                selected = type == option,
                                onClick = {
                                    type = option
                                    selectedParty = null
                                    cashBoxName = ""
                                    lines = emptyList()
                                    selectedItem?.let {
                                        unitPrice = if (option == "مبيعات") it.retailPrice.toString()
                                        else it.purchasePrice.toString()
                                    }
                                },
                                label = { Text(option) }
                            )
                        }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        getConfiguredCurrencies(context).forEach { code ->
                            FilterChip(
                                selected = currency == code,
                                enabled = lines.isEmpty(),
                                onClick = {
                                    currency = code
                                    cashBoxName = ""
                                    selectedItem = null
                                    itemSearch = ""
                                    unitPrice = ""
                                },
                                label = { Text(code) }
                            )
                        }
                    }
                }
                item {
                    Text("المخزن")
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        warehouses.forEach { warehouse ->
                            FilterChip(
                                selected = warehouseId == warehouse.id,
                                onClick = {
                                    warehouseId = warehouse.id
                                    lines = emptyList()
                                    selectedItem = null
                                    itemSearch = ""
                                    unitPrice = ""
                                },
                                label = { Text(warehouse.name) }
                            )
                        }
                    }
                    if (warehouses.isEmpty()) Text("أنشئ مخزناً أولاً لإضافة فاتورة مخزنية.", color = MaterialTheme.colorScheme.error)
                }
                item {
                    OutlinedTextField(
                        party,
                        { party = it; selectedParty = null },
                        label = { Text(if (type == "مبيعات") "حساب العميل" else "حساب المورد") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    matchingAccounts.forEach { account ->
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { selectedParty = account; party = account.name }
                        ) { Text("${account.name} • ${account.phone}", modifier = Modifier.fillMaxWidth()) }
                    }
                    selectedParty?.let { Text("الحساب المحدد: ${it.name}", color = MaterialTheme.colorScheme.primary) }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        cashBoxes.filter { it.currency == currency }.forEach { box ->
                            FilterChip(
                                selected = cashBoxName == box.name,
                                onClick = { cashBoxName = box.name },
                                label = { Text(box.name) }
                            )
                        }
                    }
                    if (cashBoxes.none { it.currency == currency }) {
                        Text("أضف صندوقاً بعملة $currency لتسجيل الدفعة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item {
                    TextButton(onClick = {
                        val calendar = java.util.Calendar.getInstance().apply { timeInMillis = dateMillis }
                        android.app.DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                dateMillis = java.util.Calendar.getInstance().apply {
                                    set(year, month, day, 12, 0, 0)
                                    set(java.util.Calendar.MILLISECOND, 0)
                                }.timeInMillis
                            },
                            calendar.get(java.util.Calendar.YEAR),
                            calendar.get(java.util.Calendar.MONTH),
                            calendar.get(java.util.Calendar.DAY_OF_MONTH)
                        ).show()
                    }) {
                        Text("التاريخ: ${java.text.DateFormat.getDateInstance().format(java.util.Date(dateMillis))}")
                    }
                }
                item { OutlinedTextField(itemSearch, { itemSearch = it }, label = { Text("البحث عن الصنف") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    LazyColumn(Modifier.fillMaxWidth().height(100.dp)) {
                        items(matchingItems.take(6)) { item ->
                            TextButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    selectedItem = item
                                    itemSearch = item.name
                                    unitPrice = if (type == "مبيعات") item.retailPrice.toString()
                                    else item.purchasePrice.toString()
                                }
                            ) {
                                val available = stockMovements
                                    .filter { it.itemId == item.id && it.warehouseId == warehouseId && !it.deleted }
                                    .sumOf { it.quantity }
                                Text(
                                    "${item.name} • المتوفر $available • ${item.baseUnit}",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
                item { OutlinedTextField(quantity, { quantity = normalizeNumericInput(it) }, label = { Text("الكمية") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(unitPrice, { unitPrice = normalizeNumericInput(it) }, label = { Text("سعر الوحدة") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    TextButton(
                        enabled = selectedItem != null &&
                            (parseLocalizedDouble(quantity) ?: 0.0) > 0 &&
                            (parseLocalizedDecimal(unitPrice) ?: BigDecimal.valueOf(-1)) >= BigDecimal.ZERO,
                        onClick = {
                            val item = selectedItem
                            val qty = parseLocalizedDouble(quantity) ?: 0.0
                            val price = parseLocalizedDecimal(unitPrice) ?: BigDecimal.ZERO
                            if (item != null && qty > 0) {
                                val alreadyAdded = lines.filter { it.itemId == item.id }.sumOf { it.quantity }
                                val available = stockMovements
                                    .filter { it.itemId == item.id && it.warehouseId == warehouseId && !it.deleted }
                                    .sumOf { it.quantity }
                                if (type == "مبيعات" && alreadyAdded + qty > available) {
                                    error = "الكمية المطلوبة أكبر من المخزون المتوفر (${formatQuantityEn(available)})"
                                } else {
                                    val purchases = stockMovements.filter {
                                        it.itemId == item.id && it.warehouseId == warehouseId && !it.deleted && it.quantity > 0
                                    }
                                    val totalPurchased = purchases.sumOf { it.quantity }
                                    val averageCost = if (totalPurchased > 0) {
                                        purchases.sumOf { it.quantity * it.unitCost } / totalPurchased
                                    } else {
                                        item.purchasePrice
                                    }
                                    lines = lines + InvoiceLineEntity(
                                        invoiceId = 0,
                                        itemId = item.id,
                                        quantity = qty,
                                        unitPrice = price,
                                        costPrice = if (type == "مبيعات") averageCost else price
                                    )
                                    selectedItem = null
                                    itemSearch = ""
                                    quantity = "1"
                                    unitPrice = ""
                                    error = ""
                                }
                            }
                        }
                    ) { Text("إضافة") }
                }
                if (lines.isNotEmpty()) {
                    item { Text("أصناف الفاتورة", fontWeight = FontWeight.Bold) }
                    items(lines) { line ->
                        val itemName = items.firstOrNull { it.id == line.itemId }?.name ?: "صنف"
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(itemName, fontWeight = FontWeight.Bold)
                                Text("${line.quantity} × ${line.unitPrice}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { lines = lines.filterNot { it === line } }) { Text("حذف") }
                        }
                    }
                }
                if (showDiscount) item { OutlinedTextField(discount, { discount = normalizeNumericInput(it) }, label = { Text("الخصم") }, modifier = Modifier.fillMaxWidth()) }
                if (showTax) item { OutlinedTextField(taxPercent, { taxPercent = normalizeNumericInput(it) }, label = { Text("نسبة الضريبة %") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(paid, { paid = normalizeNumericInput(it) }, label = { Text("المبلغ المدفوع") }, modifier = Modifier.fillMaxWidth()) }
                item { Text("الإجمالي قبل الضريبة: ${subtotal - discountValue} $currency") }
                item { Text("الضريبة: $tax $currency") }
                item { Text("إجمالي الفاتورة: $total $currency", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                item { Text("المتبقي: ${(total - paidValue).coerceAtLeast(0.0)} $currency") }
                if (!discountValid) item { Text("الخصم يجب أن يكون بين صفر وإجمالي الأصناف.", color = MaterialTheme.colorScheme.error) }
                if (!taxValid) item { Text("نسبة الضريبة لا يمكن أن تكون سالبة.", color = MaterialTheme.colorScheme.error) }
                if (!paidValid) item { Text("المبلغ المدفوع يجب أن يكون بين صفر وإجمالي الفاتورة.", color = MaterialTheme.colorScheme.error) }
                if (needsParty) item { Text("اختر حساباً مسجلاً للمبلغ الآجل.", color = MaterialTheme.colorScheme.error) }
                if (needsCashBox) item { Text("اختر صندوقاً مطابقاً للعملة لتسجيل الدفعة.", color = MaterialTheme.colorScheme.error) }
                if (saleOutOfStock) item { Text("المخزون لا يكفي لإكمال هذه الفاتورة.", color = MaterialTheme.colorScheme.error) }
                if (error.isNotBlank()) item { Text(error, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val movementKind = if (type == "مشتريات") "شراء" else "بيع"
                    val invoice = InvoiceEntity(
                        type = type,
                        currency = currency,
                        partyName = selectedParty?.name ?: party.trim().ifBlank {
                            if (type == "مبيعات") "عميل نقدي" else "مورد نقدي"
                        },
                        warehouseId = warehouseId,
                        subtotal = subtotal,
                        discountAmount = discountValue,
                        taxAmount = tax,
                        total = total,
                        paidAmount = paidValue,
                        status = when {
                            paidValue >= total -> "مدفوعة"
                            paidValue > 0.0 -> "مدفوعة جزئياً"
                            else -> "آجلة"
                        },
                        dateMillis = dateMillis,
                        deviceId = DeviceIdentity.get(context)
                    )
                    val discountedLines = lines.map { line ->
                        val lineSubtotal = line.quantity * line.unitPrice
                        val lineDiscount = if (subtotal > BigDecimal.ZERO) discountValue * lineSubtotal / subtotal else BigDecimal.ZERO
                        val lineTaxBase = (lineSubtotal - lineDiscount).coerceAtLeast(0.0)
                        val totalTaxBase = (subtotal - discountValue).coerceAtLeast(0.0)
                        val lineTax = if (totalTaxBase > BigDecimal.ZERO) tax * lineTaxBase / totalTaxBase else BigDecimal.ZERO
                        line.copy(discountAmount = lineDiscount, taxAmount = lineTax)
                    }
                    val movements = discountedLines.map { line ->
                        StockMovementEntity(
                            itemId = line.itemId,
                            warehouseId = warehouseId,
                            quantity = if (movementKind == "شراء") line.quantity else -line.quantity,
                            unitCost = if (movementKind == "شراء") {
                                (line.quantity * line.unitPrice - line.discountAmount) / line.quantity
                            } else {
                                line.costPrice
                            },
                            kind = movementKind,
                            dateMillis = dateMillis,
                            deviceId = invoice.deviceId,
                            operationId = invoice.operationId
                        )
                    }
                    val ledgerEntries = buildList {
                        selectedParty?.let { account ->
                            add(
                                LedgerEntryEntity(
                                    kind = if (type == "مبيعات") "فاتورة مبيعات" else "فاتورة مشتريات",
                                    accountName = account.name,
                                    accountId = account.syncId,
                                    counterpartyName = invoice.syncId,
                                    amount = total,
                                    currency = currency,
                                    description = "فاتورة ${invoice.syncId}",
                                    debit = if (type == "مبيعات") total else BigDecimal.ZERO,
                                    credit = if (type == "مشتريات") total else BigDecimal.ZERO,
                                    dateMillis = dateMillis,
                                    deviceId = invoice.deviceId,
                                    operationId = invoice.operationId
                                )
                            )
                            if (paidValue > BigDecimal.ZERO) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "تسديد فاتورة",
                                        accountName = account.name,
                                        accountId = account.syncId,
                                        counterpartyName = invoice.syncId,
                                        amount = paidValue,
                                        currency = currency,
                                        description = "دفعة فاتورة ${invoice.syncId}",
                                        debit = if (type == "مشتريات") paidValue else BigDecimal.ZERO,
                                        credit = if (type == "مبيعات") paidValue else BigDecimal.ZERO,
                                        dateMillis = dateMillis,
                                        deviceId = invoice.deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                        }
                        if (paidValue > BigDecimal.ZERO) {
                            add(
                                LedgerEntryEntity(
                                    kind = if (type == "مبيعات") "قبض فاتورة" else "صرف فاتورة",
                                    cashBoxName = selectedCashBox?.name.orEmpty(),
                                    counterpartyName = invoice.syncId,
                                    amount = paidValue,
                                    currency = currency,
                                    description = "دفعة فاتورة ${invoice.syncId}",
                                    debit = if (type == "مبيعات") paidValue else BigDecimal.ZERO,
                                    credit = if (type == "مشتريات") paidValue else BigDecimal.ZERO,
                                    dateMillis = dateMillis,
                                    deviceId = invoice.deviceId,
                                    operationId = invoice.operationId
                                )
                            )
                        }
                        val netSubtotal = subtotal - discountValue
                        val inventoryCost = discountedLines.sumOf { it.quantity * it.costPrice }
                        if (type == "مبيعات") {
                            if (netSubtotal > BigDecimal.ZERO) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "إيرادات مبيعات",
                                        accountName = "إيرادات المبيعات",
                                        counterpartyName = invoice.syncId,
                                        amount = netSubtotal,
                                        currency = currency,
                                        description = "إيراد فاتورة ${invoice.syncId}",
                                        credit = netSubtotal,
                                        dateMillis = dateMillis,
                                        deviceId = invoice.deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                            if (tax > BigDecimal.ZERO) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "ضريبة مبيعات مستحقة",
                                        accountName = "ضريبة مبيعات مستحقة",
                                        counterpartyName = invoice.syncId,
                                        amount = tax,
                                        currency = currency,
                                        description = "ضريبة فاتورة ${invoice.syncId}",
                                        credit = tax,
                                        dateMillis = dateMillis,
                                        deviceId = invoice.deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                            if (inventoryCost > BigDecimal.ZERO) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "تكلفة بضاعة مباعة",
                                        accountName = "تكلفة البضاعة المباعة",
                                        counterpartyName = invoice.syncId,
                                        amount = inventoryCost,
                                        currency = currency,
                                        description = "تكلفة فاتورة ${invoice.syncId}",
                                        debit = inventoryCost,
                                        dateMillis = dateMillis,
                                        deviceId = invoice.deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                                add(
                                    LedgerEntryEntity(
                                        kind = "إخراج مخزون",
                                        accountName = "المخزون",
                                        counterpartyName = invoice.syncId,
                                        amount = inventoryCost,
                                        currency = currency,
                                        description = "تكلفة مخزون فاتورة ${invoice.syncId}",
                                        credit = inventoryCost,
                                        dateMillis = dateMillis,
                                        deviceId = invoice.deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                        } else {
                            if (netSubtotal > BigDecimal.ZERO) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "مخزون مشتريات",
                                        accountName = "المخزون",
                                        counterpartyName = invoice.syncId,
                                        amount = netSubtotal,
                                        currency = currency,
                                        description = "مخزون فاتورة ${invoice.syncId}",
                                        debit = netSubtotal,
                                        dateMillis = dateMillis,
                                        deviceId = invoice.deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                            if (tax > BigDecimal.ZERO) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "ضريبة مشتريات قابلة للاسترداد",
                                        accountName = "ضريبة مشتريات قابلة للاسترداد",
                                        counterpartyName = invoice.syncId,
                                        amount = tax,
                                        currency = currency,
                                        description = "ضريبة فاتورة ${invoice.syncId}",
                                        debit = tax,
                                        dateMillis = dateMillis,
                                        deviceId = invoice.deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                        }
                    }
                    onSave(InvoiceDraft(invoice, discountedLines, movements, ledgerEntries))
                }
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun CashierView(db: MeyarDatabase) {
    val context = LocalContext.current
    val dao = db.accountingDao()
    val items by dao.observeItems().collectAsState(initial = emptyList())
    val warehouses by dao.observeWarehouses().collectAsState(initial = emptyList())
    val movements by dao.observeStockMovements().collectAsState(initial = emptyList())
    val cashBoxes by dao.observeCashBoxes().collectAsState(initial = emptyList())
    val accounts by dao.observeAccounts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val currencies = remember { getConfiguredCurrencies(context) }

    var currency by remember { mutableStateOf(currencies.first()) }
    var warehouseId by remember { mutableStateOf(warehouses.firstOrNull()?.id ?: 0L) }
    var cashBoxName by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var pricingMode by remember { mutableStateOf(PricingMode.RETAIL) }
    var paymentMode by remember { mutableStateOf(PosPaymentMode.CASH) }
    var selectedCustomerId by remember { mutableStateOf<String?>(null) }
    var discountInput by remember { mutableStateOf("") }
    var discountIsPercent by remember { mutableStateOf(false) }
    var paidInput by remember { mutableStateOf("") }
    var cart by remember { mutableStateOf<Map<Long, PosCartLine>>(emptyMap()) }
    var showScanner by remember { mutableStateOf(false) }
    var showCheckoutOptions by remember { mutableStateOf(false) }
    var completedReceipt by remember { mutableStateOf<Pair<ReceiptData, String>?>(null) }
    var status by remember { mutableStateOf("") }

    val customers = remember(accounts) { accounts.filter { !it.deleted && it.type == "عميل" } }
    val selectedCustomer = customers.firstOrNull { it.syncId == selectedCustomerId }
    val matchingBoxes = cashBoxes.filter { it.currency == currency }
    val selectedCashBox = matchingBoxes.firstOrNull { it.name == cashBoxName }

    LaunchedEffect(warehouses) {
        if (warehouses.none { it.id == warehouseId }) warehouseId = warehouses.firstOrNull()?.id ?: 0L
    }
    LaunchedEffect(currency, matchingBoxes) {
        if (matchingBoxes.none { it.name == cashBoxName }) cashBoxName = matchingBoxes.firstOrNull()?.name.orEmpty()
    }

    val stockByItem = remember(movements, warehouseId) {
        movements.filter { it.warehouseId == warehouseId && !it.deleted }
            .groupBy { it.itemId }
            .mapValues { (_, rows) -> rows.sumOf { it.quantity } }
    }
    val saleItems = remember(items, currency, search) {
        val q = search.trim()
        items.filter { !it.deleted && it.currency == currency }.filter {
            q.isBlank() || it.name.contains(q, ignoreCase = true) || it.barcode.contains(q, ignoreCase = true)
        }
    }
    val itemsById = remember(items) { items.associateBy { it.id } }
    val cartEntries = cart.values.mapNotNull { line ->
        itemsById[line.itemId]?.let { it to line }
    }
    val subtotal = Money.sumExact(cartEntries.map { (item, line) -> line.lineTotal(item, pricingMode) })
    val discountValue = parseLocalizedDecimal(discountInput) ?: BigDecimal.ZERO
    val paidValue = parseLocalizedDecimal(paidInput) ?: BigDecimal.ZERO
    val totals = computePosTotals(subtotal, discountValue, discountIsPercent, paidValue, paymentMode)
    val hasEnoughStock = cartEntries.all { (item, line) ->
        line.baseQuantity(item) <= (stockByItem[item.id] ?: 0.0)
    }
    val requiresCashBox = totals.paidAmount.signum() > 0
    val requiresCustomer = totals.remainingCredit.signum() > 0
    val canCheckout = cartEntries.isNotEmpty() && warehouseId > 0L && hasEnoughStock &&
        (!requiresCashBox || selectedCashBox != null) &&
        (!requiresCustomer || selectedCustomer != null)

    fun addItemToCart(item: ItemEntity, unitMode: PosUnitMode? = null) {
        val available = stockByItem[item.id] ?: 0.0
        val current = cart[item.id]
        val nextMode = unitMode ?: current?.unitMode ?: PosUnitMode.BASE
        val nextQty = if (current == null || current.unitMode != nextMode) 1.0 else current.quantity + 1.0
        val nextLine = PosCartLine(item.id, nextQty, nextMode)
        if (nextLine.baseQuantity(item) <= available) {
            cart = cart + (item.id to nextLine)
            status = ""
        } else {
            status = "الكمية غير كافية من ${item.name} (المتوفر: ${formatQuantityEn(available)} ${item.baseUnit})"
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Search + Camera barcode scan row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث باسم الصنف أو الباركود...") },
                leadingIcon = { Icon(MeyarIcons.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (search.isNotBlank()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(MeyarIcons.Close, contentDescription = "مسح", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = { showScanner = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(MeyarIcons.Barcode, contentDescription = "مسح باركود بالكاميرا", modifier = Modifier.size(26.dp))
                }
            }
        }

        // Compact selectors: Pricing mode + currency + warehouse + cashbox
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PricingMode.entries.forEach { mode ->
                FilterChip(
                    selected = pricingMode == mode,
                    onClick = { pricingMode = mode },
                    label = { Text(mode.label, fontWeight = FontWeight.SemiBold) }
                )
            }
            currencies.forEach { code ->
                FilterChip(
                    selected = currency == code,
                    onClick = { currency = code; cashBoxName = ""; cart = emptyMap() },
                    label = { Text(code) }
                )
            }
            warehouses.forEach { warehouse ->
                FilterChip(
                    selected = warehouseId == warehouse.id,
                    onClick = { warehouseId = warehouse.id; cart = emptyMap() },
                    label = { Text(warehouse.name) }
                )
            }
        }

        if (warehouses.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "أنشئ مخزناً وأضف رصيداً عبر فاتورة شراء أولاً.",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            if (cartEntries.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("سلة البيع (${cartEntries.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                TextButton(onClick = { cart = emptyMap(); discountInput = ""; paidInput = "" }) {
                                    Text("إفراغ", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            }
                            cartEntries.forEach { (item, line) ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${formatAmountEn(line.unitPrice(item, pricingMode))} × ${formatQuantityEn(line.quantity)} ${line.unitLabel(item)} = ${formatAmountEn(line.lineTotal(item, pricingMode))}",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.unitsPerSecondary > 1.0 && item.secondaryUnit.isNotBlank()) {
                                        FilterChip(
                                            selected = line.unitMode == PosUnitMode.SECONDARY,
                                            onClick = {
                                                val toggled = if (line.unitMode == PosUnitMode.BASE) PosUnitMode.SECONDARY else PosUnitMode.BASE
                                                val updated = line.copy(unitMode = toggled, quantity = 1.0)
                                                val available = stockByItem[item.id] ?: 0.0
                                                if (updated.baseQuantity(item) <= available) {
                                                    cart = cart + (item.id to updated)
                                                    status = ""
                                                } else {
                                                    status = "الكمية غير كافية بوحدة ${item.secondaryUnit}"
                                                }
                                            },
                                            label = { Text(if (line.unitMode == PosUnitMode.SECONDARY) item.secondaryUnit else item.baseUnit, fontSize = 10.sp) }
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            cart = if (line.quantity <= 1.0) cart - item.id
                                            else cart + (item.id to line.copy(quantity = line.quantity - 1.0))
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) { Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                                    IconButton(
                                        onClick = { addItemToCart(item, line.unitMode) },
                                        modifier = Modifier.size(32.dp)
                                    ) { Icon(MeyarIcons.Add, contentDescription = "زيادة", modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
            }

            item { Text("الأصناف المتوفرة (${saleItems.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (saleItems.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد أصناف مطابقة بهذه العملة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(saleItems, key = { it.id }) { item ->
                val available = stockByItem[item.id] ?: 0.0
                val activePrice = if (pricingMode == PricingMode.WHOLESALE && item.wholesalePrice.signum() > 0) item.wholesalePrice else item.retailPrice
                val inCartQty = cart[item.id]?.quantity ?: 0.0
                Card(
                    onClick = { addItemToCart(item) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (inCartQty > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (available > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (inCartQty > 0) MeyarIcons.Check else MeyarIcons.Cart,
                                    contentDescription = null,
                                    tint = if (available > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "المتوفر: ${formatQuantityEn(available)} ${item.baseUnit} • ${formatAmountEn(activePrice)} $currency",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Icon(
                                MeyarIcons.Add,
                                contentDescription = "إضافة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Expandable Checkout Options (Discount, Payment Mode, Cash Box, Customer)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("الإجمالي الصافي", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${formatAmountEn(totals.netTotal)} $currency",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(onClick = { showCheckoutOptions = !showCheckoutOptions }) {
                        Text(if (showCheckoutOptions) "إخفاء الخيارات" else "خصم / دفع آجل")
                    }
                }

                AnimatedVisibility(visible = showCheckoutOptions) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PosPaymentMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = paymentMode == mode,
                                    onClick = { paymentMode = mode },
                                    label = { Text(mode.label, fontSize = 12.sp) }
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = discountInput,
                                onValueChange = { discountInput = normalizeNumericInput(it) },
                                label = { Text(if (discountIsPercent) "الخصم (%)" else "الخصم ($currency)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = discountIsPercent,
                                onClick = { discountIsPercent = !discountIsPercent },
                                label = { Text(if (discountIsPercent) "%" else currency) }
                            )
                        }
                        if (paymentMode == PosPaymentMode.MIXED) {
                            OutlinedTextField(
                                value = paidInput,
                                onValueChange = { paidInput = normalizeNumericInput(it) },
                                label = { Text("المدفوع نقداً الآن ($currency)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (requiresCashBox && matchingBoxes.isNotEmpty()) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                matchingBoxes.forEach { box ->
                                    FilterChip(
                                        selected = cashBoxName == box.name,
                                        onClick = { cashBoxName = box.name },
                                        label = { Text(box.name) }
                                    )
                                }
                            }
                        }
                        if (requiresCustomer) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (customers.isEmpty()) {
                                    Text("أضف عميلاً أولاً للبيع الآجل أو المختلط.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                } else {
                                    customers.forEach { customer ->
                                        FilterChip(
                                            selected = selectedCustomerId == customer.syncId,
                                            onClick = { selectedCustomerId = customer.syncId },
                                            label = { Text(customer.name) }
                                        )
                                    }
                                }
                            }
                        }
                        if (totals.discountAmount.signum() > 0 || totals.remainingCredit.signum() > 0) {
                            Text(
                                "المبلغ: ${formatAmountEn(subtotal)} • الخصم: ${formatAmountEn(totals.discountAmount)} • مدفوع: ${formatAmountEn(totals.paidAmount)} • متبقي: ${formatAmountEn(totals.remainingCredit)}",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (status.isNotBlank()) {
                    Text(status, color = if (status.startsWith("تم")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Button(
                    enabled = canCheckout,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    onClick = {
                        if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                        val now = System.currentTimeMillis()
                        val deviceId = DeviceIdentity.get(context)
                        val partyLabel = selectedCustomer?.name ?: "عميل نقدي"
                        val invoice = InvoiceEntity(
                            type = "مبيعات",
                            currency = currency,
                            partyName = partyLabel,
                            warehouseId = warehouseId,
                            subtotal = subtotal,
                            discountAmount = totals.discountAmount,
                            total = totals.netTotal,
                            paidAmount = totals.paidAmount,
                            status = totals.status,
                            dateMillis = now,
                            updatedAt = now,
                            deviceId = deviceId
                        )
                        val lines = cartEntries.map { (item, line) ->
                            val purchases = movements.filter {
                                it.itemId == item.id && it.warehouseId == warehouseId &&
                                    !it.deleted && it.quantity > 0
                            }
                            val purchasedQty = purchases.sumOf { it.quantity }
                            val avgCost = if (purchasedQty > 0) {
                                Money.sumExact(purchases.map { it.unitCost.multiply(BigDecimal.valueOf(it.quantity)) })
                                    .divide(BigDecimal.valueOf(purchasedQty), java.math.MathContext.DECIMAL128)
                            } else {
                                item.purchasePrice
                            }
                            val baseQty = line.baseQuantity(item)
                            val effectiveUnitPrice = line.lineTotal(item, pricingMode)
                                .divide(BigDecimal.valueOf(baseQty), java.math.MathContext.DECIMAL128)
                            InvoiceLineEntity(
                                invoiceId = 0,
                                itemId = item.id,
                                quantity = baseQty,
                                unitPrice = effectiveUnitPrice,
                                costPrice = avgCost
                            )
                        }
                        val stockRows = lines.map { line ->
                            StockMovementEntity(
                                itemId = line.itemId,
                                warehouseId = warehouseId,
                                quantity = -line.quantity,
                                unitCost = line.costPrice,
                                kind = "بيع",
                                dateMillis = now,
                                updatedAt = now,
                                deviceId = deviceId,
                                operationId = invoice.operationId
                            )
                        }
                        val inventoryCost = Money.sumExact(lines.map { it.costPrice.multiply(BigDecimal.valueOf(it.quantity)) })
                        val ledgerRows = buildList {
                            if (totals.paidAmount.signum() > 0 && selectedCashBox != null) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "قبض فاتورة",
                                        cashBoxName = selectedCashBox.name,
                                        counterpartyName = invoice.syncId,
                                        amount = totals.paidAmount,
                                        currency = currency,
                                        description = "بيع كاشير ${invoice.syncId.take(8)}",
                                        debit = totals.paidAmount,
                                        dateMillis = now,
                                        updatedAt = now,
                                        deviceId = deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                            if (totals.remainingCredit.signum() > 0 && selectedCustomer != null) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "بيع آجل",
                                        accountId = selectedCustomer.syncId,
                                        accountName = selectedCustomer.name,
                                        counterpartyName = invoice.syncId,
                                        amount = totals.remainingCredit,
                                        currency = currency,
                                        description = "متبقي بيع كاشير ${invoice.syncId.take(8)}",
                                        debit = totals.remainingCredit,
                                        dateMillis = now,
                                        updatedAt = now,
                                        deviceId = deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                            if (totals.netTotal.signum() > 0) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "إيرادات مبيعات",
                                        accountName = "إيرادات المبيعات",
                                        counterpartyName = invoice.syncId,
                                        amount = totals.netTotal,
                                        currency = currency,
                                        description = "إيراد بيع كاشير ${invoice.syncId.take(8)}",
                                        credit = totals.netTotal,
                                        dateMillis = now,
                                        updatedAt = now,
                                        deviceId = deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                            if (inventoryCost.signum() > 0) {
                                add(
                                    LedgerEntryEntity(
                                        kind = "تكلفة بضاعة مباعة",
                                        accountName = "تكلفة البضاعة المباعة",
                                        counterpartyName = invoice.syncId,
                                        amount = inventoryCost,
                                        currency = currency,
                                        description = "تكلفة بيع كاشير ${invoice.syncId.take(8)}",
                                        debit = inventoryCost,
                                        dateMillis = now,
                                        updatedAt = now,
                                        deviceId = deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                                add(
                                    LedgerEntryEntity(
                                        kind = "إخراج مخزون",
                                        accountName = "المخزون",
                                        counterpartyName = invoice.syncId,
                                        amount = inventoryCost,
                                        currency = currency,
                                        description = "تكلفة مخزون بيع كاشير ${invoice.syncId.take(8)}",
                                        credit = inventoryCost,
                                        dateMillis = now,
                                        updatedAt = now,
                                        deviceId = deviceId,
                                        operationId = invoice.operationId
                                    )
                                )
                            }
                        }
                        val prefs = context.getSharedPreferences("meyar_personal", android.content.Context.MODE_PRIVATE)
                        val receiptLines = cartEntries.map { (item, line) ->
                            ReceiptLinePrint(
                                name = item.name,
                                qty = formatQuantityEn(line.quantity),
                                unit = line.unitLabel(item),
                                unitPrice = formatAmountEn(line.unitPrice(item, pricingMode)),
                                total = formatAmountEn(line.lineTotal(item, pricingMode))
                            )
                        }
                        val receipt = ReceiptData(
                            invoiceRef = invoice.syncId,
                            dateMillis = now,
                            currency = currency,
                            partyName = partyLabel,
                            paymentLabel = paymentMode.label,
                            lines = receiptLines,
                            subtotal = subtotal,
                            discount = totals.discountAmount,
                            total = totals.netTotal,
                            paid = totals.paidAmount,
                            remaining = totals.remainingCredit,
                            shopName = prefs.getString("shop_name_ar", "")?.ifBlank { "معيار برو" } ?: "معيار برو",
                            shopPhone = prefs.getString("phone", "").orEmpty(),
                            shopAddress = prefs.getString("shop_address", "").orEmpty()
                        )
                        val customerPhone = selectedCustomer?.phone.orEmpty()
                        scope.launch {
                            try {
                                dao.insertInvoiceWithDetails(invoice, lines, stockRows, ledgerRows)
                                cart = emptyMap()
                                discountInput = ""
                                paidInput = ""
                                status = "تم حفظ البيع بنجاح"
                                completedReceipt = receipt to customerPhone
                            } catch (error: Exception) {
                                status = error.message ?: "تعذر حفظ البيع"
                            }
                        }
                    }
                ) {
                    Icon(MeyarIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("اعتماد البيع وإصدار الإيصال", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "مسح باركود للبيع السريع",
            onDismiss = { showScanner = false },
            onScanned = { code ->
                showScanner = false
                val trimmed = code.trim()
                val match = items.firstOrNull { !it.deleted && it.barcode == trimmed && it.currency == currency }
                    ?: items.firstOrNull { !it.deleted && it.barcode == trimmed }
                if (match != null) {
                    if (match.currency != currency) currency = match.currency
                    addItemToCart(match)
                } else {
                    search = trimmed
                    status = "لم يُعثر على صنف بالباركود: $trimmed"
                }
            }
        )
    }

    completedReceipt?.let { (receipt, phone) ->
        PosReceiptDialog(
            receipt = receipt,
            customerPhone = phone,
            onDismiss = { completedReceipt = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfitReportsScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(db) { db.accountingDao() }
    val invoices by dao.observeInvoices().collectAsState(initial = emptyList())
    val invoiceLines by dao.observeAllInvoiceLines().collectAsState(initial = emptyList())
    val entries by dao.observeEntries().collectAsState(initial = emptyList())
    var selectedRange by remember { mutableStateOf(DateRangeFilter.MONTH) }
    val fromMillis = remember(selectedRange) { selectedRange.startMillis() }
    val summaries = remember(invoices, invoiceLines, entries, fromMillis) {
        computeProfitSummaries(invoices, invoiceLines, entries, fromMillis)
    }
    val filteredSales = remember(invoices, fromMillis) {
        invoices.filter { !it.deleted && it.dateMillis >= fromMillis && it.type.contains("مبيعات") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تقارير صافي الربح") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } },
                actions = {
                    IconButton(onClick = {
                        val rows = summaries.flatMap { s ->
                            listOf(
                                "${s.currency} — المبيعات الصافية" to "${formatDecimalEn(s.revenue)} ${s.currency}",
                                "${s.currency} — المرتجعات" to "${formatDecimalEn(s.returns)} ${s.currency}",
                                "${s.currency} — تكلفة البضاعة المباعة" to "${formatDecimalEn(s.cogs)} ${s.currency}",
                                "${s.currency} — مجمل الربح" to "${formatDecimalEn(s.grossProfit)} ${s.currency}",
                                "${s.currency} — المصروفات المسجلة" to "${formatDecimalEn(s.expenses)} ${s.currency}",
                                "${s.currency} — صافي الربح" to "${formatDecimalEn(s.netProfit)} ${s.currency}"
                            )
                        }
                        printHtmlDocument(
                            context,
                            "تقرير صافي الربح — ${selectedRange.label}",
                            documentHtml("تقرير صافي الربح (${selectedRange.label})", rows)
                        )
                    }) { Icon(MeyarIcons.Print, contentDescription = "تصدير PDF") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DateRangeFilter.entries.forEach { range ->
                        FilterChip(
                            selected = selectedRange == range,
                            onClick = { selectedRange = range },
                            label = { Text(range.label, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }
            if (summaries.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("لا توجد مبيعات أو مصروفات في هذه الفترة.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(summaries) { s ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("ملخص ${selectedRange.label} — ${s.currency}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text("${s.invoiceCount} فاتورة", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        Text("المبيعات قبل الضريبة: ${formatDecimalEn(s.revenue)} ${s.currency}", fontSize = 13.sp)
                        if (s.returns.signum() > 0) {
                            Text("مرتجعات المبيعات: −${formatDecimalEn(s.returns)} ${s.currency}", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                        }
                        Text("تكلفة البضاعة المباعة: ${formatDecimalEn(s.cogs)} ${s.currency}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("مجمل الربح: ${formatDecimalEn(s.grossProfit)} ${s.currency}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("المصروفات المسجلة: −${formatDecimalEn(s.expenses)} ${s.currency}", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("صافي الربح", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                "${formatDecimalEn(s.netProfit)} ${s.currency}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = if (s.netProfit.signum() >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        if (s.hasMissingCost) {
                            Text("توجد أصناف بتكلفة غير مسجلة؛ النتيجة تقديرية.", color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp)
                        }
                    }
                }
            }
            if (filteredSales.isNotEmpty()) {
                item { Text("الفواتير ضمن الفترة (${filteredSales.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(filteredSales, key = { it.id }) { invoice ->
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(invoice.partyName.ifBlank { "فاتورة نقدية" }, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${invoice.type} • ${formatShortDate(invoice.dateMillis)}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${formatAmountEn(invoice.total)} ${invoice.currency}",
                                fontWeight = FontWeight.Bold,
                                color = if (invoice.type.contains("مرتجع")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
