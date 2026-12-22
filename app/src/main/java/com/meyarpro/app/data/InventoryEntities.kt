package com.meyarpro.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal
import java.util.UUID

@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = "'YER'") val currency: String = "YER",
    val barcode: String = "",
    val purchasePrice: BigDecimal = BigDecimal.ZERO,
    val retailPrice: BigDecimal = BigDecimal.ZERO,
    val wholesalePrice: BigDecimal = BigDecimal.ZERO,
    val baseUnit: String = "حبة",
    val expiryMillis: Long? = null,
    val imagePath: String = "",
    val minStock: Double = 0.0,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "'كرتون'") val secondaryUnit: String = "كرتون",
    @ColumnInfo(defaultValue = "1.0") val unitsPerSecondary: Double = 1.0,
    @ColumnInfo(defaultValue = "'0'") val secondaryRetailPrice: BigDecimal = BigDecimal.ZERO,
    @ColumnInfo(defaultValue = "'0'") val secondaryWholesalePrice: BigDecimal = BigDecimal.ZERO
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
    val unitCost: BigDecimal,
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
    val subtotal: BigDecimal,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val taxAmount: BigDecimal = BigDecimal.ZERO,
    val total: BigDecimal,
    val paidAmount: BigDecimal = BigDecimal.ZERO,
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
    val unitPrice: BigDecimal,
    val costPrice: BigDecimal,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val taxAmount: BigDecimal = BigDecimal.ZERO,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)
