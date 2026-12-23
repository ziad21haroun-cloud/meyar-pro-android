package com.meyarpro.app.data

import androidx.room.TypeConverter
import java.math.BigDecimal

class MoneyConverters {
    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? {
        val cleaned = value?.trim()?.takeIf { it.isNotEmpty() } ?: return BigDecimal.ZERO
        return runCatching { BigDecimal(cleaned) }.getOrDefault(BigDecimal.ZERO)
    }
}
