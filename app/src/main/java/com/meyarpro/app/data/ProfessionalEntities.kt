package com.meyarpro.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "branches")
data class BranchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val phone: String = "",
    val active: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "staff_roles")
data class StaffRoleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val staffName: String,
    val role: String,
    val pinHash: String = "",
    val active: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "''") val deviceId: String = "",
    @ColumnInfo(defaultValue = "''") val operationId: String = UUID.randomUUID().toString()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val entityType: String,
    val entityId: String,
    val staffName: String = "",
    val previousValue: String = "",
    val newValue: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val deviceId: String = "",
    val operationId: String = UUID.randomUUID().toString()
)
