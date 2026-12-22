package com.meyarpro.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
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
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            ),
                            border = if (isSelected) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        item.name,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        "الباركود: ${item.barcode.ifBlank { "غير محدد" }}",
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        "مفرق: ${item.retailPrice}  •  جملة: ${item.wholesalePrice} ${item.currency}",
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        "المتوفر: $available ${item.baseUnit}",
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (item.minStock > 0 && available <= item.minStock) {
                                        Text(
                                            "وصل المخزون إلى الحد الأدنى (${item.minStock})",
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else DebitColor,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = AppIcons.Edit,
                                    contentDescription = "تعديل",
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(if (editingItem == null) "إضافة صنف" else "تعديل الصنف") },
            text = {
                AddItemFields(existingItem = editingItem) { item ->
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
                            if (editingItem == null) dao.insertItem(saved) else dao.upsertItem(saved)
                            showAdd = false
                            editingItem = null
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAdd = false; editingItem = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun AddItemFields(existingItem: ItemEntity? = null, onSave: (ItemEntity) -> Unit) {
    val context = LocalContext.current
    var name by remember(existingItem) { mutableStateOf(existingItem?.name ?: "") }
    var currency by remember(existingItem) { mutableStateOf(existingItem?.currency ?: getConfiguredCurrencies(context).first()) }
    var barcode by remember(existingItem) { mutableStateOf(existingItem?.barcode ?: "") }
    var purchase by remember(existingItem) { mutableStateOf(existingItem?.purchasePrice?.toString().orEmpty()) }
    var retail by remember(existingItem) { mutableStateOf(existingItem?.retailPrice?.toString().orEmpty()) }
    var wholesale by remember(existingItem) { mutableStateOf(existingItem?.wholesalePrice?.toString().orEmpty()) }
    var unit by remember(existingItem) { mutableStateOf(existingItem?.baseUnit ?: "حبة") }
    var minStock by remember(existingItem) { mutableStateOf(existingItem?.minStock?.toString().orEmpty()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(name, { name = it }, label = { Text("اسم الصنف") }, modifier = Modifier.fillMaxWidth())
        Text("عملة أسعار الصنف")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            getConfiguredCurrencies(context).forEach { code ->
                FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
            }
        }
        OutlinedTextField(barcode, { barcode = it }, label = { Text("الباركود") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(purchase, { purchase = normalizeNumericInput(it) }, label = { Text("سعر الشراء") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(retail, { retail = normalizeNumericInput(it) }, label = { Text("سعر البيع المفرق") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(wholesale, { wholesale = normalizeNumericInput(it) }, label = { Text("سعر البيع بالجملة") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(unit, { unit = it }, label = { Text("الوحدة الأساسية") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(minStock, { minStock = normalizeNumericInput(it) }, label = { Text("حد المخزون الأدنى") }, modifier = Modifier.fillMaxWidth())
        TextButton(
            enabled = name.isNotBlank(),
            onClick = {
                onSave(
                    ItemEntity(
                        name = name.trim(),
                        currency = currency,
                        barcode = barcode.trim(),
                        purchasePrice = parseLocalizedDecimal(purchase) ?: BigDecimal.ZERO,
                        retailPrice = parseLocalizedDecimal(retail) ?: BigDecimal.ZERO,
                        wholesalePrice = parseLocalizedDecimal(wholesale) ?: BigDecimal.ZERO,
                        baseUnit = unit.trim(),
                        minStock = parseLocalizedDouble(minStock) ?: 0.0
                    )
                )
            }
        ) { Text("حفظ الصنف") }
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
    val itemNames = items.associate { it.id to it.name }
    val lineRows = lines.map { line ->
        val name = itemNames[line.itemId] ?: "صنف محذوف"
        val lineTotal = line.quantity * line.unitPrice - line.discountAmount + line.taxAmount
        Triple(name, line, lineTotal)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل ${invoice.type}") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }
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
                        Text("رقم الفاتورة: ${invoice.syncId.take(8)}", fontWeight = FontWeight.Bold)
                        Text("العميل / المورد: ${invoice.partyName}")
                        Text("التاريخ: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(invoice.dateMillis))}")
                        Text("الحالة: ${invoice.status}")
                        Text("العملة: ${invoice.currency}")
                    }
                }
            }
            item { Text("الأصناف", fontWeight = FontWeight.Bold, color = Color(0xFF176B57)) }
            if (lines.isEmpty()) {
                item { Text("لا توجد تفاصيل أصناف مرتبطة بهذه الفاتورة.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(lineRows) { (name, line, lineTotal) ->
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(name, fontWeight = FontWeight.Bold)
                            Text("${line.quantity} × ${line.unitPrice} ${invoice.currency}")
                            if (line.discountAmount > 0) Text("الخصم: ${line.discountAmount} ${invoice.currency}")
                            if (line.taxAmount > 0) Text("الضريبة: ${line.taxAmount} ${invoice.currency}")
                            Text("الإجمالي: $lineTotal ${invoice.currency}", color = Color(0xFF176B57))
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("الإجمالي قبل الخصم: ${invoice.subtotal} ${invoice.currency}")
                        Text("الخصم: ${invoice.discountAmount} ${invoice.currency}")
                        Text("الضريبة: ${invoice.taxAmount} ${invoice.currency}")
                        Text("الإجمالي: ${invoice.total} ${invoice.currency}", fontWeight = FontWeight.Bold)
                        Text("المدفوع: ${invoice.paidAmount} ${invoice.currency}")
                        Text("المتبقي: ${(invoice.total - invoice.paidAmount).coerceAtLeast(0.0)} ${invoice.currency}")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        val rows = listOf(
                            "رقم الفاتورة" to invoice.syncId.take(8),
                            "الحساب" to invoice.partyName,
                            "التاريخ" to java.text.DateFormat.getDateTimeInstance().format(java.util.Date(invoice.dateMillis))
                        ) + lineRows.map { (name, line, total) ->
                            name to "${line.quantity} × ${line.unitPrice} = $total ${invoice.currency}"
                        } + listOf(
                            "الإجمالي" to "${invoice.total} ${invoice.currency}",
                            "المدفوع" to "${invoice.paidAmount} ${invoice.currency}",
                            "المتبقي" to "${(invoice.total - invoice.paidAmount).coerceAtLeast(0.0)} ${invoice.currency}"
                        )
                        printHtmlDocument(context, "فاتورة ${invoice.syncId.take(8)}", documentHtml(invoice.type, rows))
                    }) { Text("فتح PDF / طباعة") }
                    TextButton(onClick = {
                        val rows = lineRows.joinToString("\n") { (name, line, total) ->
                            "$name: ${line.quantity} × ${line.unitPrice} = $total ${invoice.currency}"
                        }
                        shareText(
                            context,
                            "فاتورة ${invoice.syncId.take(8)}",
                            "${invoice.type}\n${invoice.partyName}\n$rows\nالإجمالي: ${invoice.total} ${invoice.currency}\nالمدفوع: ${invoice.paidAmount} ${invoice.currency}"
                        )
                    }) { Text("مشاركة") }
                }
            }
        }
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
                    if (warehouses.isEmpty()) Text("أنشئ مخزناً أولاً لإضافة فاتورة مخزنية.", color = Color(0xFFB54735))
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
                    selectedParty?.let { Text("الحساب المحدد: ${it.name}", color = Color(0xFF176B57)) }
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
                item { Text("إجمالي الفاتورة: $total $currency", fontWeight = FontWeight.Bold, color = Color(0xFF176B57)) }
                item { Text("المتبقي: ${(total - paidValue).coerceAtLeast(0.0)} $currency") }
                if (!discountValid) item { Text("الخصم يجب أن يكون بين صفر وإجمالي الأصناف.", color = Color(0xFFB54735)) }
                if (!taxValid) item { Text("نسبة الضريبة لا يمكن أن تكون سالبة.", color = Color(0xFFB54735)) }
                if (!paidValid) item { Text("المبلغ المدفوع يجب أن يكون بين صفر وإجمالي الفاتورة.", color = Color(0xFFB54735)) }
                if (needsParty) item { Text("اختر حساباً مسجلاً للمبلغ الآجل.", color = Color(0xFFB54735)) }
                if (needsCashBox) item { Text("اختر صندوقاً مطابقاً للعملة لتسجيل الدفعة.", color = Color(0xFFB54735)) }
                if (saleOutOfStock) item { Text("المخزون لا يكفي لإكمال هذه الفاتورة.", color = Color(0xFFB54735)) }
                if (error.isNotBlank()) item { Text(error, color = Color(0xFFB54735)) }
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
    val scope = rememberCoroutineScope()
    val currencies = getConfiguredCurrencies(context)
    var currency by remember { mutableStateOf(currencies.first()) }
    var warehouseId by remember { mutableStateOf(warehouses.firstOrNull()?.id ?: 0L) }
    var cashBoxName by remember { mutableStateOf("") }
    var cart by remember { mutableStateOf<Map<Long, Double>>(emptyMap()) }
    var status by remember { mutableStateOf("") }
    val selectedCashBox = cashBoxes.firstOrNull { it.name == cashBoxName && it.currency == currency }
    val saleItems = items.filter { it.currency == currency }
    val cartItems = saleItems.filter { cart.containsKey(it.id) }
    val total = cartItems.sumOf { it.retailPrice * (cart[it.id] ?: 0.0) }
    val stockByItem = movements.filter { it.warehouseId == warehouseId && !it.deleted }
        .groupBy { it.itemId }.mapValues { (_, rows) -> rows.sumOf { it.quantity } }
    val hasEnoughStock = cartItems.all { (cart[it.id] ?: 0.0) <= (stockByItem[it.id] ?: 0.0) }

    LaunchedEffect(warehouses) {
        if (warehouses.none { it.id == warehouseId }) warehouseId = warehouses.firstOrNull()?.id ?: 0L
    }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("عملة البيع", fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            currencies.forEach { code ->
                FilterChip(
                    selected = currency == code,
                    onClick = { currency = code; cashBoxName = ""; cart = emptyMap() },
                    label = { Text(code) }
                )
            }
        }
        Text("المخزن", fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            warehouses.forEach { warehouse ->
                FilterChip(
                    selected = warehouseId == warehouse.id,
                    onClick = { warehouseId = warehouse.id; cart = emptyMap() },
                    label = { Text(warehouse.name) }
                )
            }
        }
        if (warehouses.isEmpty()) Text("أنشئ مخزناً وأضف رصيداً عبر فاتورة شراء أولاً.", color = Color(0xFFB54735))
        Text("الصندوق", fontWeight = FontWeight.Bold)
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
        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item { Text("الأصناف المتوفرة", fontWeight = FontWeight.Bold) }
            if (saleItems.isEmpty()) {
                item { Text("لا توجد أصناف بهذه العملة.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(saleItems) { item ->
                val available = stockByItem[item.id] ?: 0.0
                val inCart = cart[item.id] ?: 0.0
                Card(
                    onClick = {
                        if (inCart + 1 <= available) {
                            cart = cart + (item.id to inCart + 1)
                            status = ""
                        } else {
                            status = "لا توجد كمية كافية من ${item.name}"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.Bold)
                            Text(
                                "المتوفر: ${formatQuantityEn(available)} ${item.baseUnit} • ${formatAmountEn(item.retailPrice)} $currency",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(MeyarIcons.Add, contentDescription = "إضافة", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (cartItems.isNotEmpty()) {
                item { Text("سلة البيع", fontWeight = FontWeight.Bold) }
                items(cartItems) { item ->
                    val qty = cart[item.id] ?: 0.0
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${item.name} × ${formatQuantityEn(qty)}", Modifier.weight(1f))
                        TextButton(onClick = {
                            cart = if (qty <= 1) cart - item.id else cart + (item.id to qty - 1)
                        }) { Text("−") }
                        TextButton(onClick = {
                            val available = stockByItem[item.id] ?: 0.0
                            if (qty < available) cart = cart + (item.id to qty + 1)
                        }) { Icon(MeyarIcons.Add, contentDescription = "زيادة") }
                    }
                }
            }
        }
        Text("الإجمالي: ${formatAmountEn(total)} $currency", fontWeight = FontWeight.Bold, color = Color(0xFF176B57))
        if (status.isNotBlank()) Text(status, color = Color(0xFFB54735))
        Button(
            enabled = cart.isNotEmpty() && total > 0 && warehouseId > 0 &&
                selectedCashBox != null && hasEnoughStock,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (!LicenseVerifier.requireWriteAccess(context)) return@Button
                val now = System.currentTimeMillis()
                val deviceId = DeviceIdentity.get(context)
                val invoice = InvoiceEntity(
                    type = "مبيعات",
                    currency = currency,
                    partyName = "عميل نقدي",
                    warehouseId = warehouseId,
                    subtotal = total,
                    total = total,
                    paidAmount = total,
                    status = "مدفوعة",
                    dateMillis = now,
                    updatedAt = now,
                    deviceId = deviceId
                )
                val lines = cartItems.map { item ->
                    val purchases = movements.filter {
                        it.itemId == item.id && it.warehouseId == warehouseId &&
                            !it.deleted && it.quantity > 0
                    }
                    val purchasedQuantity = purchases.sumOf { it.quantity }
                    val averageCost = if (purchasedQuantity > 0) {
                        purchases.sumOf { it.quantity * it.unitCost } / purchasedQuantity
                    } else {
                        item.purchasePrice
                    }
                    InvoiceLineEntity(
                        invoiceId = 0,
                        itemId = item.id,
                        quantity = cart[item.id] ?: 0.0,
                        unitPrice = item.retailPrice,
                        costPrice = averageCost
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
                val inventoryCost = lines.sumOf { it.quantity * it.costPrice }
                val ledgerRows = buildList {
                    add(
                        LedgerEntryEntity(
                            kind = "قبض فاتورة",
                            cashBoxName = selectedCashBox!!.name,
                            counterpartyName = invoice.syncId,
                            amount = total,
                            currency = currency,
                            description = "بيع كاشير ${invoice.syncId}",
                            debit = total,
                            dateMillis = now,
                            updatedAt = now,
                            deviceId = deviceId,
                            operationId = invoice.operationId
                        )
                    )
                    add(
                        LedgerEntryEntity(
                            kind = "إيرادات مبيعات",
                            accountName = "إيرادات المبيعات",
                            counterpartyName = invoice.syncId,
                            amount = total,
                            currency = currency,
                            description = "إيراد بيع كاشير ${invoice.syncId}",
                            credit = total,
                            dateMillis = now,
                            updatedAt = now,
                            deviceId = deviceId,
                            operationId = invoice.operationId
                        )
                    )
                    if (inventoryCost > 0.0) {
                        add(
                            LedgerEntryEntity(
                                kind = "تكلفة بضاعة مباعة",
                                accountName = "تكلفة البضاعة المباعة",
                                counterpartyName = invoice.syncId,
                                amount = inventoryCost,
                                currency = currency,
                                description = "تكلفة بيع كاشير ${invoice.syncId}",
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
                                description = "تكلفة مخزون بيع كاشير ${invoice.syncId}",
                                credit = inventoryCost,
                                dateMillis = now,
                                updatedAt = now,
                                deviceId = deviceId,
                                operationId = invoice.operationId
                            )
                        )
                    }
                }
                scope.launch {
                    try {
                        dao.insertInvoiceWithDetails(invoice, lines, stockRows, ledgerRows)
                        cart = emptyMap()
                        status = "تم حفظ البيع"
                    } catch (error: Exception) {
                        status = error.message ?: "تعذر حفظ البيع"
                    }
                }
            }
        ) { Text("اعتماد البيع") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfitReportsScreen(db: MeyarDatabase, onBack: () -> Unit) {
    val invoices by db.accountingDao().observeInvoices().collectAsState(initial = emptyList())
    val invoiceLines by db.accountingDao().observeAllInvoiceLines().collectAsState(initial = emptyList())
    val sales = invoices.filter { it.type.contains("مبيعات") || it.type == "مبيعات" }
    val linesByInvoice = invoiceLines.groupBy { it.invoiceId }
    val summaries = sales.groupBy { it.currency }.map { (currency, currencyInvoices) ->
        val revenue = currencyInvoices.sumOf { it.subtotal - it.discountAmount }
        val cost = currencyInvoices.sumOf { invoice ->
            linesByInvoice[invoice.id].orEmpty().sumOf { it.quantity * it.costPrice }
        }
        Triple(currency, revenue, revenue - cost)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تقارير الربح") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(MeyarIcons.ArrowBackRtl, contentDescription = "رجوع") } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (summaries.isEmpty()) {
                item { Text("لا توجد فواتير مبيعات مسجلة.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(summaries) { (currency, revenue, grossProfit) ->
                val cost = revenue - grossProfit
                val missingCost = sales.filter { it.currency == currency }.any { invoice ->
                    linesByInvoice[invoice.id].orEmpty().any { it.costPrice <= 0.0 }
                }
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ملخص المبيعات — $currency", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("صافي المبيعات قبل الضريبة: ${formatAmountEn(revenue)} $currency")
                        Text("تكلفة الأصناف المسجلة: ${formatAmountEn(cost)} $currency")
                        Text("الربح الإجمالي قبل المصروفات: ${formatAmountEn(grossProfit)} $currency", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        if (missingCost) {
                            Text("توجد أصناف بتكلفة غير مسجلة؛ التقرير غير مكتمل.", color = Color(0xFFB54735))
                        }
                    }
                }
            }
            items(sales) { invoice ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(invoice.partyName.ifBlank { "فاتورة نقدية" }, fontWeight = FontWeight.Bold)
                        Text("الإجمالي: ${formatAmountEn(invoice.total)} ${invoice.currency}")
                    }
                }
            }
        }
    }
}
