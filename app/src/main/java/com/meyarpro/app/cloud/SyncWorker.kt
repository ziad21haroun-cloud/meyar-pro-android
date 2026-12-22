package com.meyarpro.app.cloud

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.room.withTransaction
import com.meyarpro.app.data.AccountEntity
import com.meyarpro.app.data.BranchEntity
import com.meyarpro.app.data.CashBoxEntity
import com.meyarpro.app.data.InvoiceEntity
import com.meyarpro.app.data.InvoiceLineEntity
import com.meyarpro.app.data.ItemEntity
import com.meyarpro.app.data.JournalHeaderEntity
import com.meyarpro.app.data.JournalLineEntity
import com.meyarpro.app.data.LedgerEntryEntity
import com.meyarpro.app.data.MeyarDatabase
import com.meyarpro.app.data.StockMovementEntity
import com.meyarpro.app.data.StaffRoleEntity
import com.meyarpro.app.data.WarehouseEntity
import java.math.BigDecimal
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

class SupabaseSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        var db: MeyarDatabase? = null
        val statusPreferences = applicationContext.getSharedPreferences("cloud_sync", Context.MODE_PRIVATE)
        statusPreferences.edit().putString("last_sync_status", "جارٍ التحقق والمزامنة").apply()
        return try {
            if (!SupabaseApi.licenseConfigured) {
                statusPreferences.edit().putString("last_sync_status", "الخدمات السحابية غير متاحة حاليًا.").apply()
                return Result.failure()
            }
            val store = SupabaseSessionStore(applicationContext)
            val session = SupabaseApi.validSession(store)
            val syncPreferences = applicationContext.getSharedPreferences("cloud_sync", Context.MODE_PRIVATE)
            val boundOwner = syncPreferences.getString("owner_id", null)
            check(boundOwner == null || boundOwner == session.userId) {
                "بيانات هذا الجهاز مرتبطة بحساب سحابي مختلف"
            }
            syncPreferences.edit().putString("owner_id", session.userId).apply()
            val deviceId = DeviceIdentity.get(applicationContext)
            val activation = JSONObject(
                SupabaseApi.request(
                    path = "/functions/v1/activation",
                    method = "POST",
                    body = JSONObject().put("device_id", deviceId).toString(),
                    bearer = session.accessToken
                )
            )
            LicenseVerifier.verifyAndCache(applicationContext, activation)
            val database = MeyarDatabase.create(applicationContext)
            db = database
            val dao = database.accountingDao()
            val prefs = applicationContext.getSharedPreferences("cloud_sync", Context.MODE_PRIVATE)
            val legacyDeviceId = prefs.getString("legacy_device_id", null)
            if (!legacyDeviceId.isNullOrBlank() && legacyDeviceId != deviceId) {
                dao.migrateLegacyDeviceIdentity(legacyDeviceId, deviceId)
                prefs.edit().remove("legacy_device_id").apply()
            }
            val syncCursorKey = "last_sync_${session.userId}"
            val uploadCursorKey = "last_upload_${session.userId}"
            val lastSync = prefs.getLong(syncCursorKey, 0L)
            val lastUpload = prefs.getLong(uploadCursorKey, 0L)
            val syncBoundary = System.currentTimeMillis()
            val remoteCursor = (lastSync - 1_000L).coerceAtLeast(0L)
            val snapshot = LocalSnapshot.load(dao)
            val records = snapshot.toRecords(deviceId)
                .filter { it.getString("device_id") == deviceId }
                .sortedWith(compareBy<JSONObject> { it.getString("entity_type") }.thenBy { it.getString("record_id") })

            fun licenseAllowsWrites(value: JSONObject): Boolean = when (value.optString("status")) {
                "active" -> true
                "trial" -> value.optInt("trial_used") < value.optInt("trial_limit", 250)
                else -> false
            }
            var uploadsComplete = true
            val trialMode = activation.optString("status") == "trial"
            val uploadBatches = records.groupBy { it.getString("operation_id") }.values
                .filter { operationRecords -> operationRecords.any { it.getLong("updated_at") > lastUpload } }
            if (licenseAllowsWrites(activation)) {
                for ((index, batch) in uploadBatches.withIndex()) {
                    SupabaseApi.request(
                        path = "/rest/v1/rpc/apply_sync_operation",
                        method = "POST",
                        body = JSONObject()
                            .put("p_device", deviceId)
                            .put("p_operation", batch.first().getString("operation_id"))
                            .put("p_records", JSONArray(batch))
                            .toString(),
                        bearer = session.accessToken,
                    )
                    if (trialMode) {
                        val refreshed = JSONObject(
                            SupabaseApi.request(
                                path = "/functions/v1/activation",
                                method = "POST",
                                body = JSONObject()
                                    .put("device_id", deviceId)
                                    .put("operation_id", batch.first().getString("operation_id"))
                                    .toString(),
                                bearer = session.accessToken
                            )
                        )
                        LicenseVerifier.verifyAndCache(applicationContext, refreshed)
                        if (!licenseAllowsWrites(refreshed) && index < uploadBatches.size - 1) {
                            uploadsComplete = false
                            break
                        }
                    }
                }
            } else if (records.isNotEmpty()) {
                uploadsComplete = false
            }

            val rows = JSONArray()
            var offset = 0
            while (true) {
                val page = JSONArray(
                    SupabaseApi.request(
                        path = "/rest/v1/sync_records?select=entity_type,record_id,payload,updated_at,deleted,device_id,operation_id&updated_at=gt.$remoteCursor&order=updated_at.asc&limit=1000&offset=$offset",
                        method = "GET",
                        bearer = session.accessToken
                    )
                )
                for (index in 0 until page.length()) rows.put(page.getJSONObject(index))
                if (page.length() < 1000) break
                offset += page.length()
            }
            database.withTransaction {
                snapshot.applyRemote(dao, rows)
            }
            prefs.edit().apply {
                putLong(syncCursorKey, syncBoundary)
                if (uploadsComplete) putLong(uploadCursorKey, syncBoundary - 1_000L)
                putString(
                    "last_sync_status",
                    if (uploadsComplete) "اكتملت المزامنة"
                    else "تم تنزيل البيانات؛ بقيت عمليات تحتاج إلى تفعيل صالح للرفع"
                )
                putString("last_sync_error", "")
            }.apply()
            Result.success()
        } catch (error: java.io.IOException) {
            statusPreferences.edit().putString(
                "last_sync_status",
                SupabaseApi.userFacingError(error, "لا يوجد اتصال بالإنترنت؛ ستتم إعادة المحاولة")
            ).apply()
            Result.retry()
        } catch (error: IllegalStateException) {
            statusPreferences.edit().putString(
                "last_sync_status",
                SupabaseApi.userFacingError(error, "تعذر التحقق من الخدمة.")
            ).apply()
            if (error.message?.contains("سجّل الدخول") == true ||
                error.message?.contains("حساب سحابي مختلف") == true
            ) Result.failure() else Result.retry()
        } catch (error: Exception) {
            statusPreferences.edit().putString(
                "last_sync_status",
                SupabaseApi.userFacingError(error, "تعذر إكمال المزامنة؛ ستتم إعادة المحاولة")
            ).apply()
            Result.retry()
        } finally {
            db?.close()
        }
    }

}

object SyncScheduler {
    private const val PERIODIC_SYNC = "meyar-periodic-sync"
    private const val MANUAL_SYNC = "meyar-manual-sync"

    fun schedule(context: Context) {
        if (!SupabaseApi.licenseConfigured) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val periodic = PeriodicWorkRequestBuilder<SupabaseSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_SYNC,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic
        )
    }

    fun syncNow(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SupabaseSyncWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            MANUAL_SYNC,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

private data class SyncRecord(
    val type: String,
    val syncId: String,
    val updatedAt: Long,
    val deleted: Boolean,
    val deviceId: String,
    val operationId: String,
    val payload: JSONObject
) {
    fun json(): JSONObject = JSONObject()
        .put("entity_type", type)
        .put("record_id", syncId)
        .put("updated_at", updatedAt)
        .put("deleted", deleted)
        .put("device_id", deviceId)
        .put("operation_id", operationId)
        .put("payload", payload)
}

private class LocalSnapshot private constructor(
    private val accounts: List<AccountEntity>,
    private val boxes: List<CashBoxEntity>,
    private val ledger: List<LedgerEntryEntity>,
    private val journalHeaders: List<JournalHeaderEntity>,
    private val journalLines: List<JournalLineEntity>,
    private val items: List<ItemEntity>,
    private val warehouses: List<WarehouseEntity>,
    private val stock: List<StockMovementEntity>,
    private val invoices: List<InvoiceEntity>,
    private val invoiceLines: List<InvoiceLineEntity>,
    private val branches: List<BranchEntity>,
    private val staffRoles: List<StaffRoleEntity>
) {
    companion object {
        suspend fun load(dao: com.meyarpro.app.data.AccountingDao) = LocalSnapshot(
            accounts = dao.allAccountsForSync(),
            boxes = dao.allCashBoxesForSync(),
            ledger = dao.allLedgerEntriesForSync(),
            journalHeaders = dao.allJournalHeadersForSync(),
            journalLines = dao.allJournalLinesForSync(),
            items = dao.allItemsForSync(),
            warehouses = dao.allWarehousesForSync(),
            stock = dao.allStockMovementsForSync(),
            invoices = dao.allInvoicesForSync(),
            invoiceLines = dao.allInvoiceLinesForSync(),
            branches = dao.allBranchesForSync(),
            staffRoles = dao.allStaffRolesForSync()
        )
    }

    fun toRecords(deviceId: String): List<JSONObject> {
        val journalIds = journalHeaders.associate { it.id to it.syncId }
        val itemIds = items.associate { it.id to it.syncId }
        val warehouseIds = warehouses.associate { it.id to it.syncId }
        val invoiceIds = invoices.associate { it.id to it.syncId }

        return buildList {
            accounts.forEach { add(record("accounts", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, accountJson(it))) }
            boxes.forEach { add(record("cash_boxes", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, boxJson(it))) }
            ledger.forEach { add(record("ledger_entries", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, ledgerJson(it))) }
            journalHeaders.forEach { add(record("journal_headers", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, journalHeaderJson(it))) }
            journalLines.forEach {
                add(record("journal_lines", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, journalLineJson(it, journalIds)))
            }
            items.forEach { add(record("items", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, itemJson(it))) }
            warehouses.forEach { add(record("warehouses", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, warehouseJson(it))) }
            stock.forEach { add(record("stock_movements", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, stockJson(it, itemIds, warehouseIds, invoiceIds))) }
            invoices.forEach { add(record("invoices", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, invoiceJson(it, warehouseIds))) }
            invoiceLines.forEach { add(record("invoice_lines", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, invoiceLineJson(it, itemIds, invoiceIds))) }
            branches.forEach { add(record("branches", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, branchJson(it))) }
            staffRoles.forEach { add(record("staff_roles", it.syncId, it.updatedAt, it.deleted, it.deviceId.ifBlank { deviceId }, it.operationId, staffRoleJson(it))) }
        }
    }

    suspend fun applyRemote(
        dao: com.meyarpro.app.data.AccountingDao,
        incoming: JSONArray
    ) {
        val orderedTypes = listOf(
            "accounts", "cash_boxes", "items", "warehouses", "journal_headers",
            "invoices", "ledger_entries", "journal_lines", "stock_movements", "invoice_lines",
            "branches", "staff_roles"
        )
        val records = (0 until incoming.length()).map { incoming.getJSONObject(it) }
            .sortedBy { orderedTypes.indexOf(it.optString("entity_type")).let { index -> if (index < 0) Int.MAX_VALUE else index } }
        records.forEach { row ->
            val type = row.getString("entity_type")
            val syncId = row.getString("record_id")
            val json = row.getJSONObject("payload")
            val updatedAt = row.getLong("updated_at")
            val deleted = row.getBoolean("deleted")
            val deviceId = row.optString("device_id")
            val operationId = row.getString("operation_id")
            when (type) {
                "accounts" -> {
                    val old = dao.accountBySyncId(syncId)
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedAccount(json.account(old?.id ?: 0L, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "cash_boxes" -> {
                    val old = dao.cashBoxBySyncId(syncId)
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedCashBox(json.cashBox(old?.id ?: 0L, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "ledger_entries" -> {
                    val old = dao.ledgerEntryBySyncId(syncId)
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedLedgerEntry(json.ledger(old?.id ?: 0L, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "journal_headers" -> {
                    val old = dao.journalHeaderBySyncId(syncId)
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedJournalHeader(json.journalHeader(old?.id ?: 0L, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "journal_lines" -> {
                    val old = dao.journalLineBySyncId(syncId)
                    val journalId = dao.journalHeaderBySyncId(json.optString("journal_sync_id"))?.id ?: 0L
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedJournalLine(json.journalLine(old?.id ?: 0L, journalId, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "items" -> {
                    val old = dao.itemBySyncId(syncId)
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedItem(json.item(old?.id ?: 0L, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "warehouses" -> {
                    val old = dao.warehouseBySyncId(syncId)
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedWarehouse(json.warehouse(old?.id ?: 0L, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "invoices" -> {
                    val old = dao.invoiceBySyncId(syncId)
                    val warehouseId = dao.warehouseBySyncId(json.optString("warehouse_sync_id"))?.id ?: 0L
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedInvoice(json.invoice(old?.id ?: 0L, warehouseId, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "stock_movements" -> {
                    val old = dao.stockMovementBySyncId(syncId)
                    val itemId = dao.itemBySyncId(json.optString("item_sync_id"))?.id ?: 0L
                    val warehouseId = dao.warehouseBySyncId(json.optString("warehouse_sync_id"))?.id ?: 0L
                    val referenceId = dao.invoiceBySyncId(json.optString("reference_invoice_sync_id"))?.id ?: 0L
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedStockMovement(json.stockMovement(old?.id ?: 0L, itemId, warehouseId, referenceId, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "invoice_lines" -> {
                    val old = dao.invoiceLineBySyncId(syncId)
                    val invoiceId = dao.invoiceBySyncId(json.optString("invoice_sync_id"))?.id ?: 0L
                    val itemId = dao.itemBySyncId(json.optString("item_sync_id"))?.id ?: 0L
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedInvoiceLine(json.invoiceLine(old?.id ?: 0L, invoiceId, itemId, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "branches" -> {
                    val old = dao.branchBySyncId(syncId)
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedBranch(json.branch(old?.id ?: 0L, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
                "staff_roles" -> {
                    val old = dao.staffRoleBySyncId(syncId)
                    if (old == null || old.updatedAt < updatedAt) {
                        dao.upsertSyncedStaffRole(json.staffRole(old?.id ?: 0L, syncId, updatedAt, deleted, deviceId, operationId))
                    }
                }
            }
        }
    }
}

private fun record(type: String, id: String, updated: Long, deleted: Boolean, device: String, operationId: String, payload: JSONObject) =
    SyncRecord(type, id, updated, deleted, device, operationId, payload).json()

private fun accountJson(a: AccountEntity) = JSONObject()
    .put("name", a.name).put("phone", a.phone).put("type", a.type)
    .put("credit_limit", a.creditLimit).put("default_cash_box", a.defaultCashBox)
    .put("message_method", a.messageMethod).put("send_timing", a.sendTiming)
    .put("opening_balance", a.openingBalance).put("notes", a.notes)

private fun boxJson(a: CashBoxEntity) =
    JSONObject().put("name", a.name).put("currency", a.currency).put("opening_balance", a.openingBalance)

private fun ledgerJson(a: LedgerEntryEntity) = JSONObject()
    .put("kind", a.kind).put("account_name", a.accountName).put("counterparty_name", a.counterpartyName)
    .put("account_sync_id", a.accountId ?: JSONObject.NULL)
    .put("cash_box_name", a.cashBoxName).put("amount", a.amount).put("currency", a.currency)
    .put("exchange_rate", a.exchangeRate).put("description", a.description).put("debit", a.debit)
    .put("credit", a.credit).put("date_millis", a.dateMillis)

private fun journalHeaderJson(a: JournalHeaderEntity) =
    JSONObject().put("description", a.description).put("date_millis", a.dateMillis)

private fun journalLineJson(a: JournalLineEntity, ids: Map<Long, String>) = JSONObject()
    .put("journal_sync_id", ids[a.journalId].orEmpty()).put("account_name", a.accountName)
    .put("account_sync_id", a.accountId ?: JSONObject.NULL)
    .put("side", a.side).put("amount", a.amount).put("currency", a.currency)

private fun itemJson(a: ItemEntity) = JSONObject()
    .put("name", a.name).put("currency", a.currency).put("barcode", a.barcode).put("purchase_price", a.purchasePrice)
    .put("retail_price", a.retailPrice).put("wholesale_price", a.wholesalePrice)
    .put("base_unit", a.baseUnit).put("expiry_millis", a.expiryMillis ?: JSONObject.NULL)
    .put("image_path", a.imagePath).put("min_stock", a.minStock)
    .put("secondary_unit", a.secondaryUnit).put("units_per_secondary", a.unitsPerSecondary)
    .put("secondary_retail_price", a.secondaryRetailPrice).put("secondary_wholesale_price", a.secondaryWholesalePrice)

private fun warehouseJson(a: WarehouseEntity) = JSONObject().put("name", a.name)

private fun stockJson(
    a: StockMovementEntity,
    itemIds: Map<Long, String>,
    warehouseIds: Map<Long, String>,
    invoiceIds: Map<Long, String>
) = JSONObject()
    .put("item_sync_id", itemIds[a.itemId].orEmpty())
    .put("warehouse_sync_id", warehouseIds[a.warehouseId].orEmpty())
    .put("reference_invoice_sync_id", invoiceIds[a.referenceId].orEmpty())
    .put("quantity", a.quantity).put("unit_cost", a.unitCost).put("kind", a.kind).put("date_millis", a.dateMillis)

private fun invoiceJson(a: InvoiceEntity, warehouseIds: Map<Long, String>) = JSONObject()
    .put("type", a.type).put("currency", a.currency).put("party_name", a.partyName)
    .put("warehouse_sync_id", warehouseIds[a.warehouseId].orEmpty())
    .put("subtotal", a.subtotal).put("discount_amount", a.discountAmount).put("tax_amount", a.taxAmount)
    .put("total", a.total).put("paid_amount", a.paidAmount).put("status", a.status)
    .put("date_millis", a.dateMillis).put("deleted_at", a.deletedAt ?: JSONObject.NULL)

private fun invoiceLineJson(a: InvoiceLineEntity, itemIds: Map<Long, String>, invoiceIds: Map<Long, String>) = JSONObject()
    .put("invoice_sync_id", invoiceIds[a.invoiceId].orEmpty())
    .put("item_sync_id", itemIds[a.itemId].orEmpty())
    .put("quantity", a.quantity).put("unit_price", a.unitPrice).put("cost_price", a.costPrice)
    .put("discount_amount", a.discountAmount).put("tax_amount", a.taxAmount)

private fun branchJson(a: BranchEntity) = JSONObject()
    .put("name", a.name).put("address", a.address).put("phone", a.phone).put("active", a.active)

private fun staffRoleJson(a: StaffRoleEntity) = JSONObject()
    .put("staff_name", a.staffName).put("role", a.role).put("pin_hash", a.pinHash).put("active", a.active)

private fun JSONObject.account(id: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String) =
    AccountEntity(id, optString("name"), optString("phone"), optString("type"), optDecimal("credit_limit"),
        optString("default_cash_box"), optString("message_method"), optString("send_timing"),
        optDecimal("opening_balance"), optString("notes"), updated, deleted, syncId, device, operationId)

private fun JSONObject.cashBox(id: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String) =
    CashBoxEntity(id, optString("name"), optString("currency"), optDecimal("opening_balance"), updated, deleted, syncId, device, operationId)

private fun JSONObject.ledger(id: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String) =
    LedgerEntryEntity(id, optString("kind"), optString("account_name"), optString("counterparty_name"),
        optString("cash_box_name"), optDecimal("amount"), optString("currency"), optDecimal("exchange_rate", BigDecimal.ONE),
        optString("description"), optDecimal("debit"), optDecimal("credit"), optLong("date_millis"), deleted,
        updated, syncId, device, operationId, optNullableString("account_sync_id"))

private fun JSONObject.journalHeader(id: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String) =
    JournalHeaderEntity(id, optString("description"), optLong("date_millis"), deleted, updated, syncId, device, operationId)

private fun JSONObject.journalLine(id: Long, journalId: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String) =
    JournalLineEntity(id, journalId, optString("account_name"), optString("side"), optDecimal("amount"),
        optString("currency"), updated, deleted, syncId, device, operationId, optNullableString("account_sync_id"))

private fun JSONObject.item(id: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String) =
    ItemEntity(id, optString("name"), optString("currency", "YER"), optString("barcode"), optDecimal("purchase_price"), optDecimal("retail_price"),
        optDecimal("wholesale_price"), optString("base_unit"), optNullableLong("expiry_millis"),
        optString("image_path"), optDouble("min_stock"), updated, deleted, syncId, device, operationId,
        optString("secondary_unit", "كرتون"), optDouble("units_per_secondary", 1.0).let { if (it > 0) it else 1.0 },
        optDecimal("secondary_retail_price"), optDecimal("secondary_wholesale_price"))

private fun JSONObject.warehouse(id: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String) =
    WarehouseEntity(id, optString("name"), deleted, updated, syncId, device, operationId)

private fun JSONObject.stockMovement(
    id: Long, itemId: Long, warehouseId: Long, referenceId: Long, syncId: String,
    updated: Long, deleted: Boolean, device: String, operationId: String
) = StockMovementEntity(id, itemId, warehouseId, optDouble("quantity"), optDecimal("unit_cost"),
    optString("kind"), referenceId, optLong("date_millis"), deleted, updated, syncId, device, operationId)

private fun JSONObject.invoice(
    id: Long, warehouseId: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String
) = InvoiceEntity(id, optString("type"), optString("currency", "YER"), optString("party_name"), warehouseId, optDecimal("subtotal"),
    optDecimal("discount_amount"), optDecimal("tax_amount"), optDecimal("total"), optDecimal("paid_amount"),
    optString("status"), optLong("date_millis"), deleted, optNullableLong("deleted_at"), updated, syncId, device, operationId)

private fun JSONObject.invoiceLine(
    id: Long, invoiceId: Long, itemId: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String
) = InvoiceLineEntity(id, invoiceId, itemId, optDouble("quantity"), optDecimal("unit_price"), optDecimal("cost_price"),
    optDecimal("discount_amount"), optDecimal("tax_amount"), updated, deleted, syncId, device, operationId)

private fun JSONObject.branch(
    id: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String
) = BranchEntity(
    id, optString("name"), optString("address"), optString("phone"), optBoolean("active", true),
    updated, deleted, syncId, device, operationId
)

private fun JSONObject.staffRole(
    id: Long, syncId: String, updated: Long, deleted: Boolean, device: String, operationId: String
) = StaffRoleEntity(
    id, optString("staff_name"), optString("role"), optString("pin_hash"), optBoolean("active", true),
    updated, deleted, syncId, device, operationId
)

private fun JSONObject.optNullableLong(key: String): Long? =
    if (isNull(key)) null else optLong(key)

private fun JSONObject.optDecimal(key: String, default: BigDecimal = BigDecimal.ZERO): BigDecimal =
    if (isNull(key)) default else BigDecimal(optString(key))

private fun JSONObject.optNullableString(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf(String::isNotBlank)
