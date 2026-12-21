package com.meyarpro.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = "'YER'") val currency: String = "YER",
    val barcode: String = "",
    val purchasePrice: Double = 0.0,
    val retailPrice: Double = 0.0,
    val wholesalePrice: Double = 0.0,
    val baseUnit: String = "حبة",
    val expiryMillis: Long? = null,
    val imagePath: String = "",
    val minStock: Double = 0.0,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "warehouses")
data class WarehouseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val warehouseId: Long,
    val quantity: Double,
    val unitCost: Double,
    val kind: String,
    val referenceId: Long = 0,
    val dateMillis: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    @ColumnInfo(defaultValue = "'YER'") val currency: String = "YER",
    val partyName: String = "",
    val warehouseId: Long = 0,
    val subtotal: Double,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val total: Double,
    val paidAmount: Double = 0.0,
    val status: String = "مسودة",
    val dateMillis: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    val deletedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "invoice_lines")
data class InvoiceLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val itemId: Long,
    val quantity: Double,
    val unitPrice: Double,
    val costPrice: Double,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)
