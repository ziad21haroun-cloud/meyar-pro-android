package com.meyarpro.app.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.PrimaryKey
import java.math.BigDecimal
import java.util.UUID

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val type: String,
    val creditLimit: BigDecimal = BigDecimal.ZERO,
    val defaultCashBox: String = "",
    val messageMethod: String = "واتساب",
    val sendTiming: String = "بعد التأكيد",
    val openingBalance: BigDecimal = BigDecimal.ZERO,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "cash_boxes")
data class CashBoxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val currency: String = "YER",
    val openingBalance: BigDecimal = BigDecimal.ZERO,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "ledger_entries", indices = [Index(value = ["accountId"])])
data class LedgerEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val accountName: String = "",
    val counterpartyName: String = "",
    val cashBoxName: String = "",
    val amount: BigDecimal,
    val currency: String = "YER",
    val exchangeRate: BigDecimal = BigDecimal.ONE,
    val description: String = "",
    val debit: BigDecimal = BigDecimal.ZERO,
    val credit: BigDecimal = BigDecimal.ZERO,
    val dateMillis: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString(),
    val accountId: String? = null
)

@Entity(tableName = "journal_headers")
data class JournalHeaderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val dateMillis: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "journal_lines", indices = [Index(value = ["accountId"])])
data class JournalLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journalId: Long,
    val accountName: String,
    val side: String,
    val amount: BigDecimal,
    val currency: String = "YER",
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString(),
    val accountId: String? = null
)
