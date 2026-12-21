package com.meyarpro.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
        InvoiceLineEntity::class
    ],
    version = 6,
    exportSchema = false
)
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
                db.execSQL("ALTER TABLE `invoices` ADD COLUMN `currency` TEXT NOT NULL DEFAULT 'JOD'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `items` ADD COLUMN `currency` TEXT NOT NULL DEFAULT 'JOD'")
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
            MIGRATION_5_6
        ).build()
    }
}