package com.meyarpro.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.util.UUID

@Dao
interface AccountingDao {
    @Query("UPDATE accounts SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateAccountDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE cash_boxes SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateCashBoxDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE ledger_entries SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateLedgerDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE journal_headers SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateJournalHeaderDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE journal_lines SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateJournalLineDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE items SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateItemDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE warehouses SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateWarehouseDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE stock_movements SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateStockMovementDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE invoices SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateInvoiceDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE invoice_lines SET deviceId = :newDeviceId, updatedAt = :updatedAt, operationId = :operationId WHERE deviceId = :oldDeviceId")
    suspend fun migrateInvoiceLineDeviceId(oldDeviceId: String, newDeviceId: String, updatedAt: Long, operationId: String)

    @Transaction
    suspend fun migrateLegacyDeviceIdentity(oldDeviceId: String, newDeviceId: String) {
        val now = System.currentTimeMillis()
        val operationId = UUID.randomUUID().toString()
        migrateAccountDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateCashBoxDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateLedgerDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateJournalHeaderDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateJournalLineDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateItemDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateWarehouseDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateStockMovementDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateInvoiceDeviceId(oldDeviceId, newDeviceId, now, operationId)
        migrateInvoiceLineDeviceId(oldDeviceId, newDeviceId, now, operationId)
    }

    @Query("SELECT * FROM accounts")
    suspend fun allAccountsForSync(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE syncId = :syncId LIMIT 1")
    suspend fun accountBySyncId(syncId: String): AccountEntity?

    @Upsert
    suspend fun upsertSyncedAccount(account: AccountEntity)

    @Query("SELECT * FROM cash_boxes")
    suspend fun allCashBoxesForSync(): List<CashBoxEntity>

    @Query("SELECT * FROM cash_boxes WHERE syncId = :syncId LIMIT 1")
    suspend fun cashBoxBySyncId(syncId: String): CashBoxEntity?

    @Upsert
    suspend fun upsertSyncedCashBox(box: CashBoxEntity)

    @Query("SELECT * FROM ledger_entries")
    suspend fun allLedgerEntriesForSync(): List<LedgerEntryEntity>

    @Query("SELECT * FROM ledger_entries WHERE syncId = :syncId LIMIT 1")
    suspend fun ledgerEntryBySyncId(syncId: String): LedgerEntryEntity?

    @Upsert
    suspend fun upsertSyncedLedgerEntry(entry: LedgerEntryEntity)

    @Query("SELECT * FROM journal_headers")
    suspend fun allJournalHeadersForSync(): List<JournalHeaderEntity>

    @Query("SELECT * FROM journal_headers WHERE syncId = :syncId LIMIT 1")
    suspend fun journalHeaderBySyncId(syncId: String): JournalHeaderEntity?

    @Upsert
    suspend fun upsertSyncedJournalHeader(header: JournalHeaderEntity)

    @Query("SELECT * FROM journal_lines")
    suspend fun allJournalLinesForSync(): List<JournalLineEntity>

    @Query("SELECT * FROM journal_lines WHERE syncId = :syncId LIMIT 1")
    suspend fun journalLineBySyncId(syncId: String): JournalLineEntity?

    @Upsert
    suspend fun upsertSyncedJournalLine(line: JournalLineEntity)

    @Query("SELECT * FROM items")
    suspend fun allItemsForSync(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE syncId = :syncId LIMIT 1")
    suspend fun itemBySyncId(syncId: String): ItemEntity?

    @Upsert
    suspend fun upsertSyncedItem(item: ItemEntity)

    @Query("SELECT * FROM warehouses")
    suspend fun allWarehousesForSync(): List<WarehouseEntity>

    @Query("SELECT * FROM warehouses WHERE syncId = :syncId LIMIT 1")
    suspend fun warehouseBySyncId(syncId: String): WarehouseEntity?

    @Upsert
    suspend fun upsertSyncedWarehouse(warehouse: WarehouseEntity)

    @Query("SELECT * FROM stock_movements")
    suspend fun allStockMovementsForSync(): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements WHERE syncId = :syncId LIMIT 1")
    suspend fun stockMovementBySyncId(syncId: String): StockMovementEntity?

    @Upsert
    suspend fun upsertSyncedStockMovement(movement: StockMovementEntity)

    @Query("SELECT * FROM invoices")
    suspend fun allInvoicesForSync(): List<InvoiceEntity>

    @Query("SELECT * FROM invoices WHERE syncId = :syncId LIMIT 1")
    suspend fun invoiceBySyncId(syncId: String): InvoiceEntity?

    @Upsert
    suspend fun upsertSyncedInvoice(invoice: InvoiceEntity)

    @Query("SELECT * FROM invoice_lines")
    suspend fun allInvoiceLinesForSync(): List<InvoiceLineEntity>

    @Query("SELECT * FROM invoice_lines WHERE syncId = :syncId LIMIT 1")
    suspend fun invoiceLineBySyncId(syncId: String): InvoiceLineEntity?

    @Upsert
    suspend fun upsertSyncedInvoiceLine(line: InvoiceLineEntity)

    @Query("SELECT * FROM items WHERE deleted = 0 ORDER BY name")
    fun observeItems(): Flow<List<ItemEntity>>

    @Insert
    suspend fun insertItem(item: ItemEntity): Long

    @Upsert
    suspend fun upsertItem(item: ItemEntity)

    @Query("SELECT * FROM warehouses WHERE deleted = 0")
    fun observeWarehouses(): Flow<List<WarehouseEntity>>

    @Insert
    suspend fun insertWarehouse(warehouse: WarehouseEntity): Long

    @Query("SELECT * FROM invoices WHERE deleted = 0 ORDER BY dateMillis DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE deleted = 1 AND deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeDeletedInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoice_lines WHERE invoiceId = :invoiceId AND deleted = 0")
    fun observeInvoiceLines(invoiceId: Long): Flow<List<InvoiceLineEntity>>

    @Query("SELECT * FROM invoice_lines WHERE deleted = 0")
    fun observeAllInvoiceLines(): Flow<List<InvoiceLineEntity>>

    @Insert
    suspend fun insertInvoiceRow(invoice: InvoiceEntity): Long

    @Insert
    suspend fun insertStockMovementRow(movement: StockMovementEntity): Long

    @Insert
    suspend fun insertStockMovementRows(movements: List<StockMovementEntity>)

    @Insert
    suspend fun insertLedgerEntries(entries: List<LedgerEntryEntity>)

    @Transaction
    suspend fun insertBalancedEntries(entries: List<LedgerEntryEntity>) {
        require(entries.size >= 2) { "يجب أن يحتوي القيد على طرفين على الأقل" }
        val operationId = entries.first().operationId
        require(entries.all { entry ->
            entry.operationId == operationId &&
                entry.amount > BigDecimal.ZERO &&
                entry.currency.isNotBlank() &&
                entry.debit >= BigDecimal.ZERO &&
                entry.credit >= BigDecimal.ZERO &&
                (entry.debit > BigDecimal.ZERO).xor(entry.credit > BigDecimal.ZERO) &&
                Money.exact(entry.amount).compareTo(
                    if (entry.debit > BigDecimal.ZERO) entry.debit else entry.credit
                ) == 0
        }) {
            "تحقق من مبلغ وجهة كل طرف ورقم العملية"
        }
        val balanced = entries.groupBy { it.currency }.all { (_, currencyEntries) ->
            Money.isExactlyBalanced(currencyEntries.map { it.debit }, currencyEntries.map { it.credit })
        }
        require(balanced) { "القيد غير متوازن لكل عملة" }
        insertLedgerEntries(entries)
    }

    @Transaction
    suspend fun insertTransferEntries(
        sourceEntry: LedgerEntryEntity,
        destinationEntry: LedgerEntryEntity
    ) {
        require(sourceEntry.operationId == destinationEntry.operationId) {
            "يجب أن ينتمي طرفا العملية إلى رقم العملية نفسه"
        }
        require(
            sourceEntry.accountName.isNotBlank() &&
                destinationEntry.accountName.isNotBlank() &&
                sourceEntry.accountName != destinationEntry.accountName
        ) {
            "يجب تحديد مصدر ووجهة مختلفين للعملية"
        }
        require(sourceEntry.credit > BigDecimal.ZERO &&
            sourceEntry.debit.compareTo(BigDecimal.ZERO) == 0 && sourceEntry.amount == sourceEntry.credit
        ) {
            "يجب تسجيل مبلغ المصدر كطرف دائن"
        }
        require(destinationEntry.debit > BigDecimal.ZERO &&
            destinationEntry.credit.compareTo(BigDecimal.ZERO) == 0 && destinationEntry.amount == destinationEntry.debit
        ) {
            "يجب تسجيل مبلغ الوجهة كطرف مدين"
        }
        require(sourceEntry.currency.isNotBlank() && destinationEntry.currency.isNotBlank())
        val expectedDestinationAmount = if (sourceEntry.currency == destinationEntry.currency) {
            require(sourceEntry.exchangeRate.compareTo(BigDecimal.ONE) == 0) {
                "لا يُسمح بسعر صرف مختلف عند استخدام العملة نفسها"
            }
            sourceEntry.credit
        } else {
            require(sourceEntry.exchangeRate > BigDecimal.ZERO) {
                "سعر الصرف يجب أن يكون موجباً وصالحاً"
            }
            sourceEntry.credit * sourceEntry.exchangeRate
        }
        require(
            Money.of(expectedDestinationAmount, destinationEntry.currency).compareTo(
                    Money.of(destinationEntry.debit, destinationEntry.currency)
                ) == 0
        ) {
            "مبلغا طرفي العملية غير متوازنين وفق سعر الصرف"
        }
        val entries = if (sourceEntry.currency == destinationEntry.currency) {
            listOf(sourceEntry, destinationEntry)
        } else {
            listOf(
                sourceEntry,
                destinationEntry,
                sourceEntry.copy(
                    kind = "مقاصة صرف عملات",
                    accountName = "مقاصة الصرف ${sourceEntry.currency}",
                    counterpartyName = sourceEntry.accountName,
                    cashBoxName = "",
                    amount = sourceEntry.credit,
                    debit = sourceEntry.credit,
                    credit = BigDecimal.ZERO,
                    exchangeRate = BigDecimal.ONE
                ),
                destinationEntry.copy(
                    kind = "مقاصة صرف عملات",
                    accountName = "مقاصة الصرف ${destinationEntry.currency}",
                    counterpartyName = destinationEntry.accountName,
                    cashBoxName = "",
                    amount = destinationEntry.debit,
                    debit = BigDecimal.ZERO,
                    credit = destinationEntry.debit,
                    exchangeRate = BigDecimal.ONE
                )
            )
        }
        insertBalancedEntries(entries)
    }

    @Transaction
    suspend fun insertInvoiceWithDetails(
        invoice: InvoiceEntity,
        lines: List<InvoiceLineEntity>,
        movements: List<StockMovementEntity>,
        ledgerEntries: List<LedgerEntryEntity>
    ): Long {
        require(ledgerEntries.isNotEmpty()) { "الفاتورة تحتاج إلى قيود محاسبية" }
        require(ledgerEntries.all { entry ->
            val hasDebit = entry.debit > BigDecimal.ZERO
            val hasCredit = entry.credit > BigDecimal.ZERO
            entry.amount > BigDecimal.ZERO &&
                entry.currency.isNotBlank() &&
                entry.debit >= BigDecimal.ZERO &&
                entry.credit >= BigDecimal.ZERO &&
                hasDebit.xor(hasCredit) &&
                Money.exact(entry.amount).compareTo(
                    if (hasDebit) entry.debit else entry.credit
                ) == 0
        }) {
            "يجب أن يحتوي كل سطر محاسبي على مبلغ صالح في جهة واحدة فقط"
        }
        val balanced = ledgerEntries.groupBy { it.currency }.all { (_, currencyEntries) ->
            Money.isExactlyBalanced(currencyEntries.map { it.debit }, currencyEntries.map { it.credit })
        }
        require(balanced) { "قيود الفاتورة غير متوازنة" }

        val invoiceId = insertInvoiceRow(invoice)
        insertInvoiceLines(lines.map {
            it.copy(
                invoiceId = invoiceId,
                updatedAt = invoice.updatedAt,
                deviceId = invoice.deviceId,
                operationId = invoice.operationId
            )
        })
        if (movements.isNotEmpty()) insertStockMovementRows(movements.map {
            it.copy(
                referenceId = invoiceId,
                updatedAt = invoice.updatedAt,
                deviceId = invoice.deviceId,
                operationId = invoice.operationId
            )
        })
        if (ledgerEntries.isNotEmpty()) insertLedgerEntries(ledgerEntries.map {
            it.copy(updatedAt = invoice.updatedAt, deviceId = invoice.deviceId, operationId = invoice.operationId)
        })
        return invoiceId
    }

    @Insert
    suspend fun insertInvoiceLines(lines: List<InvoiceLineEntity>)

    @Query("UPDATE invoices SET deleted = 1, deletedAt = :deletedAt, updatedAt = :deletedAt, deviceId = :deviceId, operationId = :operationId WHERE id = :invoiceId")
    suspend fun markInvoiceDeleted(
        invoiceId: Long,
        deviceId: String,
        deletedAt: Long,
        operationId: String
    )

    @Query("UPDATE invoices SET deleted = 0, deletedAt = NULL, updatedAt = :updatedAt, deviceId = :deviceId, operationId = :operationId WHERE id = :invoiceId")
    suspend fun markInvoiceRestored(
        invoiceId: Long,
        deviceId: String,
        updatedAt: Long,
        operationId: String
    )

    @Query("UPDATE invoice_lines SET deleted = 1, updatedAt = :updatedAt, deviceId = :deviceId, operationId = :operationId WHERE invoiceId = :invoiceId")
    suspend fun markInvoiceLinesDeleted(invoiceId: Long, deviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE invoice_lines SET deleted = 0, updatedAt = :updatedAt, deviceId = :deviceId, operationId = :operationId WHERE invoiceId = :invoiceId")
    suspend fun markInvoiceLinesRestored(invoiceId: Long, deviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE stock_movements SET deleted = 1, updatedAt = :updatedAt, deviceId = :deviceId, operationId = :operationId WHERE referenceId = :invoiceId")
    suspend fun markInvoiceMovementsDeleted(invoiceId: Long, deviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE stock_movements SET deleted = 0, updatedAt = :updatedAt, deviceId = :deviceId, operationId = :operationId WHERE referenceId = :invoiceId")
    suspend fun markInvoiceMovementsRestored(invoiceId: Long, deviceId: String, updatedAt: Long, operationId: String)

    @Query("SELECT operationId FROM invoices WHERE id = :invoiceId")
    suspend fun invoiceOperationId(invoiceId: Long): String?

    @Query("UPDATE ledger_entries SET deleted = 1, updatedAt = :updatedAt, deviceId = :deviceId, operationId = :operationId WHERE operationId = :previousOperationId")
    suspend fun markInvoiceLedgerDeleted(previousOperationId: String, deviceId: String, updatedAt: Long, operationId: String)

    @Query("UPDATE ledger_entries SET deleted = 0, updatedAt = :updatedAt, deviceId = :deviceId, operationId = :operationId WHERE operationId = :previousOperationId")
    suspend fun markInvoiceLedgerRestored(previousOperationId: String, deviceId: String, updatedAt: Long, operationId: String)

    @Transaction
    suspend fun moveInvoiceToTrash(
        invoiceId: Long,
        deviceId: String,
        deletedAt: Long = System.currentTimeMillis(),
        operationId: String = UUID.randomUUID().toString()
    ) {
        val previousOperationId = invoiceOperationId(invoiceId) ?: return
        markInvoiceDeleted(invoiceId, deviceId, deletedAt, operationId)
        markInvoiceLinesDeleted(invoiceId, deviceId, deletedAt, operationId)
        markInvoiceMovementsDeleted(invoiceId, deviceId, deletedAt, operationId)
        markInvoiceLedgerDeleted(previousOperationId, deviceId, deletedAt, operationId)
    }

    @Transaction
    suspend fun restoreInvoice(
        invoiceId: Long,
        deviceId: String,
        updatedAt: Long = System.currentTimeMillis(),
        operationId: String = UUID.randomUUID().toString()
    ) {
        val previousOperationId = invoiceOperationId(invoiceId) ?: return
        markInvoiceRestored(invoiceId, deviceId, updatedAt, operationId)
        markInvoiceLinesRestored(invoiceId, deviceId, updatedAt, operationId)
        markInvoiceMovementsRestored(invoiceId, deviceId, updatedAt, operationId)
        markInvoiceLedgerRestored(previousOperationId, deviceId, updatedAt, operationId)
    }

    @Query("SELECT * FROM stock_movements WHERE deleted = 0 ORDER BY dateMillis DESC")
    fun observeStockMovements(): Flow<List<StockMovementEntity>>

    @Insert
    suspend fun insertStockMovement(movement: StockMovementEntity): Long

    @Query("SELECT * FROM accounts WHERE deleted = 0 ORDER BY name")
    fun observeAccounts(): Flow<List<AccountEntity>>

    @Insert
    suspend fun insertAccount(account: AccountEntity): Long

    @Upsert
    suspend fun upsertAccount(account: AccountEntity)

    @Query(
        "UPDATE ledger_entries SET " +
            "accountName = CASE WHEN accountName = :oldName THEN :newName ELSE accountName END, " +
            "counterpartyName = CASE WHEN counterpartyName = :oldName THEN :newName ELSE counterpartyName END, " +
            "updatedAt = :updatedAt, deviceId = :deviceId, operationId = :operationId " +
            "WHERE accountName = :oldName OR counterpartyName = :oldName"
    )
    suspend fun renameLedgerAccountReferences(
        oldName: String,
        newName: String,
        updatedAt: Long,
        deviceId: String,
        operationId: String
    )

    @Query(
        "UPDATE journal_lines SET accountName = :newName, updatedAt = :updatedAt, " +
            "deviceId = :deviceId, operationId = :operationId WHERE accountName = :oldName"
    )
    suspend fun renameJournalAccountReferences(
        oldName: String,
        newName: String,
        updatedAt: Long,
        deviceId: String,
        operationId: String
    )

    @Transaction
    suspend fun updateAccountAndReferences(oldName: String, account: AccountEntity) {
        upsertAccount(account)
        if (oldName != account.name) {
            renameLedgerAccountReferences(
                oldName,
                account.name,
                account.updatedAt,
                account.deviceId,
                account.operationId
            )
            renameJournalAccountReferences(
                oldName,
                account.name,
                account.updatedAt,
                account.deviceId,
                account.operationId
            )
        }
    }

    @Query("SELECT * FROM cash_boxes WHERE deleted = 0 ORDER BY name")
    fun observeCashBoxes(): Flow<List<CashBoxEntity>>

    @Insert
    suspend fun insertCashBox(box: CashBoxEntity): Long

    @Query("SELECT * FROM ledger_entries WHERE deleted = 0 ORDER BY dateMillis DESC")
    fun observeEntries(): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE deleted = 0 AND accountName = :accountName ORDER BY dateMillis DESC")
    fun observeEntriesForAccount(accountName: String): Flow<List<LedgerEntryEntity>>

    @Query(
        "SELECT * FROM ledger_entries WHERE deleted = 0 AND " +
            "(accountId = :accountId OR (accountId IS NULL AND accountName = :accountName " +
            "AND (SELECT COUNT(*) FROM accounts WHERE name = :accountName) = 1)) " +
            "ORDER BY dateMillis DESC"
    )
    fun observeEntriesForAccountId(accountId: String, accountName: String): Flow<List<LedgerEntryEntity>>

    @Insert
    suspend fun insertEntry(entry: LedgerEntryEntity): Long

    @Insert
    suspend fun insertJournalHeader(header: JournalHeaderEntity): Long

    @Insert
    suspend fun insertJournalLines(lines: List<JournalLineEntity>)

    @Transaction
    suspend fun insertJournal(header: JournalHeaderEntity, lines: List<JournalLineEntity>) {
        require(lines.size >= 2) { "يجب أن يحتوي القيد على سطرين على الأقل" }
        require(lines.all {
            it.accountName.isNotBlank() &&
                it.side in setOf("مدين", "دائن") &&
                it.amount > BigDecimal.ZERO &&
                it.currency.isNotBlank() &&
                !it.accountId.isNullOrBlank()
        }) {
            "تحقق من الحساب والجهة والمبلغ والعملة في كل سطر"
        }
        val balanced = lines.groupBy { it.currency }.all { (_, currencyLines) ->
            Money.isExactlyBalanced(
                currencyLines.filter { it.side == "مدين" }.map { it.amount },
                currencyLines.filter { it.side == "دائن" }.map { it.amount }
            )
        }
        require(balanced) { "يجب توازن مجموع المدين والدائن لكل عملة" }

        val headerId = insertJournalHeader(header)
        val journalLines = lines.map {
            it.copy(
                journalId = headerId,
                updatedAt = header.updatedAt,
                deviceId = header.deviceId,
                operationId = header.operationId
            )
        }
        insertJournalLines(journalLines)
        insertLedgerEntries(journalLines.map { line ->
            LedgerEntryEntity(
                kind = "قيد يومي",
                accountName = line.accountName,
                accountId = line.accountId,
                amount = line.amount,
                currency = line.currency,
                description = header.description,
                debit = if (line.side == "مدين") line.amount else BigDecimal.ZERO,
                credit = if (line.side == "دائن") line.amount else BigDecimal.ZERO,
                dateMillis = header.dateMillis,
                deleted = line.deleted,
                updatedAt = line.updatedAt,
                deviceId = line.deviceId,
                operationId = header.operationId
            )
        })
    }

    @Query("SELECT * FROM branches WHERE deleted = 0 ORDER BY name")
    fun observeBranches(): Flow<List<BranchEntity>>

    @Insert
    suspend fun insertBranch(branch: BranchEntity): Long

    @Upsert
    suspend fun upsertBranch(branch: BranchEntity)

    @Query("SELECT * FROM staff_roles WHERE deleted = 0 AND active = 1 ORDER BY staffName")
    fun observeStaffRoles(): Flow<List<StaffRoleEntity>>

    @Insert
    suspend fun insertStaffRole(role: StaffRoleEntity): Long

    @Upsert
    suspend fun upsertStaffRole(role: StaffRoleEntity)

    @Query("SELECT * FROM branches")
    suspend fun allBranchesForSync(): List<BranchEntity>

    @Query("SELECT * FROM branches WHERE syncId = :syncId LIMIT 1")
    suspend fun branchBySyncId(syncId: String): BranchEntity?

    @Upsert
    suspend fun upsertSyncedBranch(branch: BranchEntity)

    @Query("SELECT * FROM staff_roles")
    suspend fun allStaffRolesForSync(): List<StaffRoleEntity>

    @Query("SELECT * FROM staff_roles WHERE syncId = :syncId LIMIT 1")
    suspend fun staffRoleBySyncId(syncId: String): StaffRoleEntity?

    @Upsert
    suspend fun upsertSyncedStaffRole(role: StaffRoleEntity)

    @Insert
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    @Query("SELECT * FROM audit_logs ORDER BY dateMillis DESC LIMIT :limit")
    suspend fun recentAuditLogs(limit: Int = 100): List<AuditLogEntity>

    @Query("SELECT * FROM audit_logs ORDER BY dateMillis DESC LIMIT 250")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM recurring_expenses WHERE deleted = 0 ORDER BY category, title")
    fun observeRecurringExpenses(): Flow<List<RecurringExpenseEntity>>

    @Insert
    suspend fun insertRecurringExpense(item: RecurringExpenseEntity): Long

    @Upsert
    suspend fun upsertRecurringExpense(item: RecurringExpenseEntity)

    @Query("SELECT * FROM notification_history ORDER BY dateMillis DESC LIMIT 200")
    fun observeNotifications(): Flow<List<NotificationHistoryEntity>>

    @Insert
    suspend fun insertNotification(item: NotificationHistoryEntity): Long

    @Query("UPDATE notification_history SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllNotificationsRead()

    @Query("SELECT * FROM phone_devices WHERE deleted = 0 ORDER BY updatedAt DESC")
    fun observePhoneDevices(): Flow<List<PhoneDeviceEntity>>

    @Insert
    suspend fun insertPhoneDevice(device: PhoneDeviceEntity): Long

    @Upsert
    suspend fun upsertPhoneDevice(device: PhoneDeviceEntity)

    @Query("SELECT * FROM repair_orders WHERE deleted = 0 ORDER BY receivedAtMillis DESC")
    fun observeRepairOrders(): Flow<List<RepairOrderEntity>>

    @Insert
    suspend fun insertRepairOrder(order: RepairOrderEntity): Long

    @Upsert
    suspend fun upsertRepairOrder(order: RepairOrderEntity)
}
