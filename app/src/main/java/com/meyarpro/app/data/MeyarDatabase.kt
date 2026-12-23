package com.meyarpro.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AccountEntity::class,
        CashBoxEntity::class,
        LedgerEntryEntity::class,
        JournalHeaderEntity::class,
        JournalLineEntity::class,
        ItemEntity::class,
        WarehouseEntity::class,
        StockMovementEntity::class,
        InvoiceEntity::class,
        InvoiceLineEntity::class,
        BranchEntity::class,
        StaffRoleEntity::class,
        AuditLogEntity::class,
        RecurringExpenseEntity::class,
        NotificationHistoryEntity::class,
        PhoneDeviceEntity::class,
        RepairOrderEntity::class
    ],
    version = 15,
    exportSchema = false
)
@TypeConverters(MoneyConverters::class)
abstract class MeyarDatabase : RoomDatabase() {
    abstract fun accountingDao(): AccountingDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `barcode` TEXT NOT NULL, `purchasePrice` REAL NOT NULL, `retailPrice` REAL NOT NULL, `wholesalePrice` REAL NOT NULL, `baseUnit` TEXT NOT NULL, `expiryMillis` INTEGER, `imagePath` TEXT NOT NULL, `minStock` REAL NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `warehouses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `deleted` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `stock_movements` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `itemId` INTEGER NOT NULL, `warehouseId` INTEGER NOT NULL, `quantity` REAL NOT NULL, `unitCost` REAL NOT NULL, `kind` TEXT NOT NULL, `referenceId` INTEGER NOT NULL, `dateMillis` INTEGER NOT NULL, `deleted` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `invoices` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `type` TEXT NOT NULL, `partyName` TEXT NOT NULL, `warehouseId` INTEGER NOT NULL, `subtotal` REAL NOT NULL, `discountAmount` REAL NOT NULL, `taxAmount` REAL NOT NULL, `total` REAL NOT NULL, `paidAmount` REAL NOT NULL, `status` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `deletedAt` INTEGER)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `invoice_lines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `invoiceId` INTEGER NOT NULL, `itemId` INTEGER NOT NULL, `quantity` REAL NOT NULL, `unitPrice` REAL NOT NULL, `costPrice` REAL NOT NULL, `discountAmount` REAL NOT NULL, `taxAmount` REAL NOT NULL)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val tables = listOf(
                    "accounts", "cash_boxes", "ledger_entries", "journal_headers",
                    "journal_lines", "items", "warehouses", "stock_movements",
                    "invoices", "invoice_lines"
                )
                tables.forEach { table ->
                    val existing = mutableSetOf<String>()
                    db.query("PRAGMA table_info(`$table`)").use { cursor ->
                        val nameColumn = cursor.getColumnIndexOrThrow("name")
                        while (cursor.moveToNext()) existing += cursor.getString(nameColumn)
                    }
                    if ("updatedAt" !in existing) {
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
                    }
                    if ("deleted" !in existing) {
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN `deleted` INTEGER NOT NULL DEFAULT 0")
                    }
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `deviceId` TEXT NOT NULL DEFAULT ''")
                    db.execSQL(
                        "UPDATE `$table` SET `syncId` = lower(substr(hex(randomblob(16)),1,8) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,12)) WHERE `syncId` = ''"
                    )
                }
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val tables = listOf(
                    "accounts", "cash_boxes", "ledger_entries", "journal_headers",
                    "journal_lines", "items", "warehouses", "stock_movements",
                    "invoices", "invoice_lines"
                )
                tables.forEach { table ->
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `operationId` TEXT NOT NULL DEFAULT ''")
                    db.execSQL(
                        "UPDATE `$table` SET `operationId` = '00000000-0000-0000-0000-000000000000'"
                    )
                }
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `currency` TEXT NOT NULL DEFAULT 'YER'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `items` ADD COLUMN `currency` TEXT NOT NULL DEFAULT 'YER'")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE `items_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `currency` TEXT NOT NULL DEFAULT 'YER', `barcode` TEXT NOT NULL, `purchasePrice` REAL NOT NULL, `retailPrice` REAL NOT NULL, `wholesalePrice` REAL NOT NULL, `baseUnit` TEXT NOT NULL, `expiryMillis` INTEGER, `imagePath` TEXT NOT NULL, `minStock` REAL NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `syncId` TEXT NOT NULL DEFAULT '', `deviceId` TEXT NOT NULL DEFAULT '', `operationId` TEXT NOT NULL DEFAULT '')"
                )
                db.execSQL(
                    "INSERT INTO `items_new` (`id`, `name`, `currency`, `barcode`, `purchasePrice`, `retailPrice`, `wholesalePrice`, `baseUnit`, `expiryMillis`, `imagePath`, `minStock`, `updatedAt`, `deleted`, `syncId`, `deviceId`, `operationId`) SELECT `id`, `name`, `currency`, `barcode`, `purchasePrice`, `retailPrice`, `wholesalePrice`, `baseUnit`, `expiryMillis`, `imagePath`, `minStock`, `updatedAt`, `deleted`, `syncId`, `deviceId`, `operationId` FROM `items`"
                )
                db.execSQL("DROP TABLE `items`")
                db.execSQL("ALTER TABLE `items_new` RENAME TO `items`")

                db.execSQL(
                    "CREATE TABLE `invoices_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `type` TEXT NOT NULL, `currency` TEXT NOT NULL DEFAULT 'YER', `partyName` TEXT NOT NULL, `warehouseId` INTEGER NOT NULL, `subtotal` REAL NOT NULL, `discountAmount` REAL NOT NULL, `taxAmount` REAL NOT NULL, `total` REAL NOT NULL, `paidAmount` REAL NOT NULL, `status` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `deletedAt` INTEGER, `updatedAt` INTEGER NOT NULL DEFAULT 0, `syncId` TEXT NOT NULL DEFAULT '', `deviceId` TEXT NOT NULL DEFAULT '', `operationId` TEXT NOT NULL DEFAULT '')"
                )
                db.execSQL(
                    "INSERT INTO `invoices_new` (`id`, `type`, `currency`, `partyName`, `warehouseId`, `subtotal`, `discountAmount`, `taxAmount`, `total`, `paidAmount`, `status`, `dateMillis`, `deleted`, `deletedAt`, `updatedAt`, `syncId`, `deviceId`, `operationId`) SELECT `id`, `type`, `currency`, `partyName`, `warehouseId`, `subtotal`, `discountAmount`, `taxAmount`, `total`, `paidAmount`, `status`, `dateMillis`, `deleted`, `deletedAt`, `updatedAt`, `syncId`, `deviceId`, `operationId` FROM `invoices`"
                )
                db.execSQL("DROP TABLE `invoices`")
                db.execSQL("ALTER TABLE `invoices_new` RENAME TO `invoices`")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    INSERT INTO `ledger_entries` (
                        `kind`, `accountName`, `counterpartyName`, `cashBoxName`, `amount`,
                        `currency`, `exchangeRate`, `description`, `debit`, `credit`,
                        `dateMillis`, `deleted`, `updatedAt`, `syncId`, `deviceId`, `operationId`
                    )
                    SELECT
                        'قيد يومي', line.`accountName`, '', '', line.`amount`,
                        line.`currency`, 1.0, header.`description`,
                        CASE WHEN line.`side` = 'مدين' THEN line.`amount` ELSE 0.0 END,
                        CASE WHEN line.`side` = 'دائن' THEN line.`amount` ELSE 0.0 END,
                        header.`dateMillis`, line.`deleted`, CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                        lower(substr(hex(randomblob(16)),1,8) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,12)),
                        line.`deviceId`, line.`operationId`
                    FROM `journal_lines` AS line
                    INNER JOIN `journal_headers` AS header ON header.`id` = line.`journalId`
                    WHERE line.`deleted` = 0
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    INSERT INTO `ledger_entries` (
                        `kind`, `accountName`, `counterpartyName`, `cashBoxName`, `amount`,
                        `currency`, `exchangeRate`, `description`, `debit`, `credit`,
                        `dateMillis`, `deleted`, `updatedAt`, `syncId`, `deviceId`, `operationId`
                    )
                    SELECT
                        'إيرادات مبيعات', 'إيرادات المبيعات', i.`syncId`, '', i.`subtotal` - i.`discountAmount`,
                        i.`currency`, 1.0, 'إيراد فاتورة ' || i.`syncId`, 0.0,
                        i.`subtotal` - i.`discountAmount`, i.`dateMillis`, i.`deleted`,
                        CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                        lower(substr(hex(randomblob(16)),1,8) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,12)),
                        i.`deviceId`, i.`operationId`
                    FROM `invoices` AS i
                    WHERE i.`type` = 'مبيعات' AND i.`subtotal` > i.`discountAmount`
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `ledger_entries` (
                        `kind`, `accountName`, `counterpartyName`, `cashBoxName`, `amount`,
                        `currency`, `exchangeRate`, `description`, `debit`, `credit`,
                        `dateMillis`, `deleted`, `updatedAt`, `syncId`, `deviceId`, `operationId`
                    )
                    SELECT
                        'ضريبة مبيعات مستحقة', 'ضريبة مبيعات مستحقة', i.`syncId`, '', i.`taxAmount`,
                        i.`currency`, 1.0, 'ضريبة فاتورة ' || i.`syncId`, 0.0,
                        i.`taxAmount`, i.`dateMillis`, i.`deleted`,
                        CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                        lower(substr(hex(randomblob(16)),1,8) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,12)),
                        i.`deviceId`, i.`operationId`
                    FROM `invoices` AS i
                    WHERE i.`type` = 'مبيعات' AND i.`taxAmount` > 0
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `ledger_entries` (
                        `kind`, `accountName`, `counterpartyName`, `cashBoxName`, `amount`,
                        `currency`, `exchangeRate`, `description`, `debit`, `credit`,
                        `dateMillis`, `deleted`, `updatedAt`, `syncId`, `deviceId`, `operationId`
                    )
                    SELECT
                        'مخزون مشتريات', 'المخزون', i.`syncId`, '', i.`subtotal` - i.`discountAmount`,
                        i.`currency`, 1.0, 'مخزون فاتورة ' || i.`syncId`,
                        i.`subtotal` - i.`discountAmount`, 0.0, i.`dateMillis`, i.`deleted`,
                        CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                        lower(substr(hex(randomblob(16)),1,8) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,12)),
                        i.`deviceId`, i.`operationId`
                    FROM `invoices` AS i
                    WHERE i.`type` = 'مشتريات' AND i.`subtotal` > i.`discountAmount`
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `ledger_entries` (
                        `kind`, `accountName`, `counterpartyName`, `cashBoxName`, `amount`,
                        `currency`, `exchangeRate`, `description`, `debit`, `credit`,
                        `dateMillis`, `deleted`, `updatedAt`, `syncId`, `deviceId`, `operationId`
                    )
                    SELECT
                        'ضريبة مشتريات قابلة للاسترداد', 'ضريبة مشتريات قابلة للاسترداد', i.`syncId`, '', i.`taxAmount`,
                        i.`currency`, 1.0, 'ضريبة فاتورة ' || i.`syncId`,
                        i.`taxAmount`, 0.0, i.`dateMillis`, i.`deleted`,
                        CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                        lower(substr(hex(randomblob(16)),1,8) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,12)),
                        i.`deviceId`, i.`operationId`
                    FROM `invoices` AS i
                    WHERE i.`type` = 'مشتريات' AND i.`taxAmount` > 0
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `ledger_entries` (
                        `kind`, `accountName`, `counterpartyName`, `cashBoxName`, `amount`,
                        `currency`, `exchangeRate`, `description`, `debit`, `credit`,
                        `dateMillis`, `deleted`, `updatedAt`, `syncId`, `deviceId`, `operationId`
                    )
                    SELECT
                        'تكلفة بضاعة مباعة', 'تكلفة البضاعة المباعة', i.`syncId`, '', costs.`amount`,
                        i.`currency`, 1.0, 'تكلفة فاتورة ' || i.`syncId`, costs.`amount`,
                        0.0, i.`dateMillis`, i.`deleted`,
                        CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                        lower(substr(hex(randomblob(16)),1,8) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,12)),
                        i.`deviceId`, i.`operationId`
                    FROM `invoices` AS i
                    INNER JOIN (
                        SELECT `invoiceId`, SUM(`quantity` * `costPrice`) AS `amount`
                        FROM `invoice_lines`
                        GROUP BY `invoiceId`
                    ) AS costs ON costs.`invoiceId` = i.`id`
                    WHERE i.`type` = 'مبيعات' AND costs.`amount` > 0
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `ledger_entries` (
                        `kind`, `accountName`, `counterpartyName`, `cashBoxName`, `amount`,
                        `currency`, `exchangeRate`, `description`, `debit`, `credit`,
                        `dateMillis`, `deleted`, `updatedAt`, `syncId`, `deviceId`, `operationId`
                    )
                    SELECT
                        'إخراج مخزون', 'المخزون', i.`syncId`, '', costs.`amount`,
                        i.`currency`, 1.0, 'تكلفة مخزون فاتورة ' || i.`syncId`, 0.0,
                        costs.`amount`, i.`dateMillis`, i.`deleted`,
                        CAST(strftime('%s', 'now') AS INTEGER) * 1000,
                        lower(substr(hex(randomblob(16)),1,8) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,4) || '-' || substr(hex(randomblob(16)),1,12)),
                        i.`deviceId`, i.`operationId`
                    FROM `invoices` AS i
                    INNER JOIN (
                        SELECT `invoiceId`, SUM(`quantity` * `costPrice`) AS `amount`
                        FROM `invoice_lines`
                        GROUP BY `invoiceId`
                    ) AS costs ON costs.`invoiceId` = i.`id`
                    WHERE i.`type` = 'مبيعات' AND costs.`amount` > 0
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `branches` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `address` TEXT NOT NULL, `phone` TEXT NOT NULL, `active` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `syncId` TEXT NOT NULL DEFAULT '', `deviceId` TEXT NOT NULL DEFAULT '', `operationId` TEXT NOT NULL DEFAULT '')"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `staff_roles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `staffName` TEXT NOT NULL, `role` TEXT NOT NULL, `pinHash` TEXT NOT NULL, `active` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `syncId` TEXT NOT NULL DEFAULT '', `deviceId` TEXT NOT NULL DEFAULT '', `operationId` TEXT NOT NULL DEFAULT '')"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `audit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `action` TEXT NOT NULL, `entityType` TEXT NOT NULL, `entityId` TEXT NOT NULL, `staffName` TEXT NOT NULL, `previousValue` TEXT NOT NULL, `newValue` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `deviceId` TEXT NOT NULL, `operationId` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_branches_syncId` ON `branches` (`syncId`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_staff_roles_syncId` ON `staff_roles` (`syncId`)"
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ledger_entries` ADD COLUMN `accountId` TEXT")
                db.execSQL("ALTER TABLE `journal_lines` ADD COLUMN `accountId` TEXT")
                db.execSQL(
                    """
                    UPDATE `ledger_entries`
                       SET `accountId` = (
                           SELECT MIN(`syncId`) FROM `accounts`
                            WHERE `accounts`.`name` = `ledger_entries`.`accountName`
                            HAVING COUNT(*) = 1
                       )
                     WHERE `accountName` <> ''
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE `journal_lines`
                       SET `accountId` = (
                           SELECT MIN(`syncId`) FROM `accounts`
                            WHERE `accounts`.`name` = `journal_lines`.`accountName`
                            HAVING COUNT(*) = 1
                       )
                     WHERE `accountName` <> ''
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX `index_ledger_entries_accountId` ON `ledger_entries` (`accountId`)"
                )
                db.execSQL(
                    "CREATE INDEX `index_journal_lines_accountId` ON `journal_lines` (`accountId`)"
                )
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val tables = mapOf(
                    "accounts" to listOf("creditLimit", "openingBalance"),
                    "cash_boxes" to listOf("openingBalance"),
                    "ledger_entries" to listOf("amount", "exchangeRate", "debit", "credit"),
                    "journal_lines" to listOf("amount"),
                    "items" to listOf("purchasePrice", "retailPrice", "wholesalePrice"),
                    "stock_movements" to listOf("unitCost"),
                    "invoices" to listOf("subtotal", "discountAmount", "taxAmount", "total", "paidAmount"),
                    "invoice_lines" to listOf("unitPrice", "costPrice", "discountAmount", "taxAmount")
                )
                tables.forEach { (table, columns) ->
                    val createSql = db.query(
                        "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = '$table'"
                    ).use { cursor ->
                        check(cursor.moveToFirst()) { "Missing table $table during money migration" }
                        cursor.getString(0)
                    }
                    val tableColumns = mutableListOf<String>()
                    db.query("PRAGMA table_info(`$table`)").use { cursor ->
                        val nameColumn = cursor.getColumnIndexOrThrow("name")
                        while (cursor.moveToNext()) tableColumns += cursor.getString(nameColumn)
                    }
                    columns.forEach { column ->
                        check(column in tableColumns) { "Missing $table.$column during money migration" }
                    }
                    val newTableSql = createSql
                        .replaceFirst(
                            Regex("CREATE TABLE(?: IF NOT EXISTS)? [`\"]?$table[`\"]?"),
                            "CREATE TABLE `${table}_money_new`"
                        )
                        .let { sql ->
                            columns.fold(sql) { updated, column ->
                                updated.replace(Regex("([`\"]?$column[`\"]?\\s+)REAL\\b", RegexOption.IGNORE_CASE), "\$1TEXT")
                            }
                        }
                    check(newTableSql != createSql) { "Unable to rebuild $table with exact monetary columns" }
                    db.execSQL("ALTER TABLE `$table` RENAME TO `${table}_money_old`")
                    db.execSQL(newTableSql)
                    val insertColumns = tableColumns.joinToString(", ") { "`$it`" }
                    val selectColumns = tableColumns.joinToString(", ") { column ->
                        if (column in columns) "COALESCE(NULLIF(CAST(`$column` AS TEXT), ''), '0')" else "`$column`"
                    }
                    db.execSQL(
                        "INSERT INTO `${table}_money_new` ($insertColumns) SELECT $selectColumns FROM `${table}_money_old`"
                    )
                    db.execSQL("DROP TABLE `${table}_money_old`")
                    db.execSQL("ALTER TABLE `${table}_money_new` RENAME TO `$table`")
                }
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ledger_entries_accountId` ON `ledger_entries` (`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_lines_accountId` ON `journal_lines` (`accountId`)")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `items` ADD COLUMN `secondaryUnit` TEXT NOT NULL DEFAULT 'كرتون'")
                db.execSQL("ALTER TABLE `items` ADD COLUMN `unitsPerSecondary` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `items` ADD COLUMN `secondaryRetailPrice` TEXT NOT NULL DEFAULT '0'")
                db.execSQL("ALTER TABLE `items` ADD COLUMN `secondaryWholesalePrice` TEXT NOT NULL DEFAULT '0'")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recurring_expenses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `amount` TEXT NOT NULL, `currency` TEXT NOT NULL, `cashBoxName` TEXT NOT NULL, `dueDayOfMonth` INTEGER NOT NULL, `lastPostedPeriod` TEXT NOT NULL, `branchId` TEXT NOT NULL, `active` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `syncId` TEXT NOT NULL DEFAULT '')"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notification_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `kind` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `isRead` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `phone_devices` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `brand` TEXT NOT NULL, `model` TEXT NOT NULL, `storageColor` TEXT NOT NULL, `imei` TEXT NOT NULL, `imei2` TEXT NOT NULL, `purchasePrice` TEXT NOT NULL, `salePrice` TEXT NOT NULL, `currency` TEXT NOT NULL, `warrantyMonths` INTEGER NOT NULL, `status` TEXT NOT NULL, `customerName` TEXT NOT NULL, `customerPhone` TEXT NOT NULL, `soldAtMillis` INTEGER, `warrantyExpiresMillis` INTEGER, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `syncId` TEXT NOT NULL DEFAULT '')"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `repair_orders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ticketNumber` TEXT NOT NULL, `customerName` TEXT NOT NULL, `customerPhone` TEXT NOT NULL, `deviceModel` TEXT NOT NULL, `imei` TEXT NOT NULL, `faultDescription` TEXT NOT NULL, `estimatedCost` TEXT NOT NULL, `finalCost` TEXT NOT NULL, `currency` TEXT NOT NULL, `status` TEXT NOT NULL, `receivedAtMillis` INTEGER NOT NULL, `deliveredAtMillis` INTEGER, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, `syncId` TEXT NOT NULL DEFAULT '')"
                )
            }
        }

        fun create(context: Context): MeyarDatabase = Room.databaseBuilder(
            context.applicationContext,
            MeyarDatabase::class.java,
            "meyar-pro.db"
        ).addMigrations(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15
        ).build()
    }
}
