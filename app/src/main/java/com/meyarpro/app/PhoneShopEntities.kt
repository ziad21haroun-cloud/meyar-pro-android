package com.meyarpro.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal
import java.util.UUID

@Entity(tableName = "phone_devices")
data class PhoneDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val brand: String,
    val model: String,
    val storageColor: String = "",
    val imei: String,
    val imei2: String = "",
    val purchasePrice: BigDecimal = BigDecimal.ZERO,
    val salePrice: BigDecimal = BigDecimal.ZERO,
    val currency: String = "YER",
    val warrantyMonths: Int = 12,
    val status: String = "في المخزون", // في المخزون | مباع
    val customerName: String = "",
    val customerPhone: String = "",
    val soldAtMillis: Long? = null,
    val warrantyExpiresMillis: Long? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "repair_orders")
data class RepairOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketNumber: String,
    val customerName: String,
    val customerPhone: String = "",
    val deviceModel: String,
    val imei: String = "",
    val faultDescription: String,
    val estimatedCost: BigDecimal = BigDecimal.ZERO,
    val finalCost: BigDecimal = BigDecimal.ZERO,
    val currency: String = "YER",
    val status: String = "قيد الفحص", // قيد الفحص | قيد الإصلاح | جاهز | تم التسليم | ملغي
    val receivedAtMillis: Long = System.currentTimeMillis(),
    val deliveredAtMillis: Long? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString()
)
