package com.meyarpro.app

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val LatinDigitsLocale: Locale = Locale.forLanguageTag("ar-YE-u-nu-latn")

internal fun formatAmountEn(value: BigDecimal): String =
    NumberFormat.getNumberInstance(LatinDigitsLocale).format(value)

internal fun formatShortDate(millis: Long): String =
    SimpleDateFormat("d/M/yyyy", Locale.US).format(Date(millis))

internal fun formatDateTimeEn(millis: Long): String =
    SimpleDateFormat("d/M/yyyy hh:mm a", Locale.US).format(Date(millis))

internal fun currencyArabicName(code: String): String = when (code.uppercase(Locale.US)) {
    "YER" -> "يمني"
    "SAR" -> "سعودي"
    "USD" -> "دولار"
    "EUR" -> "يورو"
    "AED" -> "إماراتي"
    "OMR" -> "عماني"
    "KWD" -> "كويتي"
    "QAR" -> "قطري"
    "EGP" -> "مصري"
    else -> code
}

internal fun currencyShortSuffix(code: String): String = when (code.uppercase(Locale.US)) {
    "YER" -> "ري"
    "SAR" -> "رس"
    "USD" -> "$"
    else -> code
}

internal fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

internal fun endOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
}.timeInMillis

internal fun startOfCurrentYear(): Long = Calendar.getInstance().apply {
    set(Calendar.MONTH, Calendar.JANUARY)
    set(Calendar.DAY_OF_MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

internal fun computeDisplayDateRange(
    period: String,
    offset: Int,
    customFrom: Long?,
    customTo: Long?
): Pair<Long, Long> {
    if (customFrom != null || customTo != null) {
        val from = customFrom?.let(::startOfDay) ?: startOfCurrentYear()
        val to = customTo?.let(::endOfDay) ?: endOfDay(System.currentTimeMillis())
        return from to to
    }
    if (period == "الكل") {
        return startOfCurrentYear() to endOfDay(System.currentTimeMillis())
    }
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    when (period) {
        "يومي" -> c.add(Calendar.DAY_OF_YEAR, offset)
        "شهري" -> {
            c.set(Calendar.DAY_OF_MONTH, 1)
            c.add(Calendar.MONTH, offset)
        }
        else -> {
            c.set(Calendar.DAY_OF_YEAR, 1)
            c.add(Calendar.YEAR, offset)
        }
    }
    val start = c.timeInMillis
    when (period) {
        "يومي" -> c.add(Calendar.DAY_OF_YEAR, 1)
        "شهري" -> c.add(Calendar.MONTH, 1)
        else -> c.add(Calendar.YEAR, 1)
    }
    return start to (c.timeInMillis - 1L)
}

internal fun showDatePicker(
    context: Context,
    initialMillis: Long,
    isEndOfDay: Boolean,
    onPicked: (Long) -> Unit
) {
    val c = Calendar.getInstance().apply { timeInMillis = initialMillis }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            val picked = Calendar.getInstance().apply {
                set(year, month, day, if (isEndOfDay) 23 else 0, if (isEndOfDay) 59 else 0, if (isEndOfDay) 59 else 0)
                set(Calendar.MILLISECOND, if (isEndOfDay) 999 else 0)
            }.timeInMillis
            onPicked(picked)
        },
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH),
        c.get(Calendar.DAY_OF_MONTH)
    ).show()
}

internal object AccountLockPrefs {
    private const val PREF_NAME = "meyar_account_locks"
    private const val KEY_LOCKED_IDS = "locked_sync_ids"

    fun getLockedIds(context: Context): Set<String> =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_LOCKED_IDS, emptySet())
            ?.toSet()
            .orEmpty()

    fun toggleLocks(context: Context, syncIds: Collection<String>): Set<String> {
        val current = getLockedIds(context).toMutableSet()
        val allLocked = syncIds.isNotEmpty() && syncIds.all { it in current }
        if (allLocked) current.removeAll(syncIds.toSet()) else current.addAll(syncIds)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_LOCKED_IDS, current)
            .apply()
        return current
    }
}

internal object AppIcons {
    private fun vec(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    val ArrowBackRight: ImageVector by lazy {
        vec("ArrowBackRight") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4f)
                lineTo(10.59f, 5.41f)
                lineTo(16.17f, 11f)
                horizontalLineTo(4f)
                verticalLineTo(13f)
                horizontalLineTo(16.17f)
                lineTo(10.59f, 18.59f)
                lineTo(12f, 20f)
                lineTo(20f, 12f)
                close()
            }
        }
    }

    val Filter: ImageVector by lazy {
        vec("Filter") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 4f)
                horizontalLineTo(21f)
                lineTo(14f, 12.5f)
                verticalLineTo(19f)
                lineTo(10f, 21f)
                verticalLineTo(12.5f)
                close()
            }
        }
    }

    val Print: ImageVector by lazy {
        vec("Print") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 8f)
                horizontalLineTo(5f)
                curveTo(3.34f, 8f, 2f, 9.34f, 2f, 11f)
                verticalLineTo(17f)
                horizontalLineTo(6f)
                verticalLineTo(21f)
                horizontalLineTo(18f)
                verticalLineTo(17f)
                horizontalLineTo(22f)
                verticalLineTo(11f)
                curveTo(22f, 9.34f, 20.66f, 8f, 19f, 8f)
                close()
                moveTo(16f, 19f)
                horizontalLineTo(8f)
                verticalLineTo(14f)
                horizontalLineTo(16f)
                verticalLineTo(19f)
                close()
                moveTo(19f, 12f)
                curveTo(18.45f, 12f, 18f, 11.55f, 18f, 11f)
                reflectiveCurveTo(18.45f, 10f, 19f, 10f)
                reflectiveCurveTo(20f, 10.45f, 20f, 11f)
                reflectiveCurveTo(19.55f, 12f, 19f, 12f)
                close()
                moveTo(18f, 3f)
                horizontalLineTo(6f)
                verticalLineTo(7f)
                horizontalLineTo(18f)
                verticalLineTo(3f)
                close()
            }
        }
    }

    val Search: ImageVector by lazy {
        vec("Search") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 4f)
                arcTo(7f, 7f, 0f, true, false, 11f, 18f)
                arcTo(7f, 7f, 0f, true, false, 11f, 4f)
                moveTo(20f, 20f)
                lineTo(16.2f, 16.2f)
            }
        }
    }

    val Phone: ImageVector by lazy {
        vec("Phone") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.62f, 10.79f)
                curveTo(8.06f, 13.62f, 10.38f, 15.94f, 13.21f, 17.38f)
                lineTo(15.41f, 15.18f)
                curveTo(15.69f, 14.9f, 16.08f, 14.82f, 16.43f, 14.93f)
                curveTo(17.55f, 15.3f, 18.75f, 15.5f, 20f, 15.5f)
                curveTo(20.55f, 15.5f, 21f, 15.95f, 21f, 16.5f)
                verticalLineTo(20f)
                curveTo(21f, 20.55f, 20.55f, 21f, 20f, 21f)
                curveTo(10.61f, 21f, 3f, 13.39f, 3f, 4f)
                curveTo(3f, 3.45f, 3.45f, 3f, 4f, 3f)
                horizontalLineTo(7.5f)
                curveTo(8.05f, 3f, 8.5f, 3.45f, 8.5f, 4f)
                curveTo(8.5f, 5.25f, 8.7f, 6.45f, 9.07f, 7.57f)
                curveTo(9.18f, 7.92f, 9.1f, 8.31f, 8.82f, 8.59f)
                lineTo(6.62f, 10.79f)
                close()
            }
        }
    }

    val Edit: ImageVector by lazy {
        vec("Edit") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 4f)
                horizontalLineTo(5f)
                curveTo(3.9f, 4f, 3f, 4.9f, 3f, 6f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(18f)
                curveTo(19.1f, 21f, 20f, 20.1f, 20f, 19f)
                verticalLineTo(13f)
            }
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.5f, 2.5f)
                lineTo(21.5f, 5.5f)
                lineTo(12f, 15f)
                horizontalLineTo(9f)
                verticalLineTo(12f)
                close()
            }
        }
    }

    val Chat: ImageVector by lazy {
        vec("Chat") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f)
                horizontalLineTo(20f)
                curveTo(21.1f, 4f, 22f, 4.9f, 22f, 6f)
                verticalLineTo(15f)
                curveTo(22f, 16.1f, 21.1f, 17f, 20f, 17f)
                horizontalLineTo(8f)
                lineTo(4f, 21f)
                verticalLineTo(17f)
                curveTo(2.9f, 17f, 2f, 16.1f, 2f, 15f)
                verticalLineTo(6f)
                curveTo(2f, 4.9f, 2.9f, 4f, 4f, 4f)
                close()
                moveTo(7f, 9f)
                horizontalLineTo(17f)
                moveTo(7f, 12.5f)
                horizontalLineTo(14f)
            }
        }
    }

    val Add: ImageVector by lazy {
        vec("Add") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 13f)
                horizontalLineTo(13f)
                verticalLineTo(19f)
                horizontalLineTo(11f)
                verticalLineTo(13f)
                horizontalLineTo(5f)
                verticalLineTo(11f)
                horizontalLineTo(11f)
                verticalLineTo(5f)
                horizontalLineTo(13f)
                verticalLineTo(11f)
                horizontalLineTo(19f)
                close()
            }
        }
    }

    val Delete: ImageVector by lazy {
        vec("Delete") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 19f)
                curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
                horizontalLineTo(16f)
                curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
                verticalLineTo(7f)
                horizontalLineTo(6f)
                verticalLineTo(19f)
                close()
                moveTo(19f, 4f)
                horizontalLineTo(15.5f)
                lineTo(14.5f, 3f)
                horizontalLineTo(9.5f)
                lineTo(8.5f, 4f)
                horizontalLineTo(5f)
                verticalLineTo(6f)
                horizontalLineTo(19f)
                verticalLineTo(4f)
                close()
            }
        }
    }

    val LockPerson: ImageVector by lazy {
        vec("LockPerson") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 4f)
                arcTo(3.5f, 3.5f, 0f, true, false, 11f, 11f)
                arcTo(3.5f, 3.5f, 0f, true, false, 11f, 4f)
                moveTo(4f, 19f)
                curveTo(4f, 15.5f, 7.2f, 13f, 11f, 13f)
                curveTo(12f, 13f, 13f, 13.2f, 13.8f, 13.5f)
                verticalLineTo(19f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 13f)
                curveTo(15.9f, 13f, 15f, 13.9f, 15f, 15f)
                verticalLineTo(16f)
                horizontalLineTo(14.5f)
                curveTo(14.2f, 16f, 14f, 16.2f, 14f, 16.5f)
                verticalLineTo(20.5f)
                curveTo(14f, 20.8f, 14.2f, 21f, 14.5f, 21f)
                horizontalLineTo(19.5f)
                curveTo(19.8f, 21f, 20f, 20.8f, 20f, 20.5f)
                verticalLineTo(16.5f)
                curveTo(20f, 16.2f, 19.8f, 16f, 19.5f, 16f)
                horizontalLineTo(19f)
                verticalLineTo(15f)
                curveTo(19f, 13.9f, 18.1f, 13f, 17f, 13f)
                close()
                moveTo(16f, 15f)
                curveTo(16f, 14.45f, 16.45f, 14f, 17f, 14f)
                reflectiveCurveTo(18f, 14.45f, 18f, 15f)
                verticalLineTo(16f)
                horizontalLineTo(16f)
                close()
            }
        }
    }

    val SwapHoriz: ImageVector by lazy {
        vec("SwapHoriz") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.99f, 11f)
                lineTo(3f, 15f)
                lineTo(6.99f, 19f)
                verticalLineTo(16f)
                horizontalLineTo(14f)
                verticalLineTo(14f)
                horizontalLineTo(6.99f)
                verticalLineTo(11f)
                close()
                moveTo(21f, 9f)
                lineTo(17.01f, 5f)
                verticalLineTo(8f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(17.01f)
                verticalLineTo(13f)
                lineTo(21f, 9f)
                close()
            }
        }
    }

    val CloseCircle: ImageVector by lazy {
        vec("CloseCircle") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveTo(6.47f, 2f, 2f, 6.47f, 2f, 12f)
                reflectiveCurveTo(6.47f, 22f, 12f, 22f)
                reflectiveCurveTo(22f, 17.53f, 22f, 12f)
                reflectiveCurveTo(17.53f, 2f, 12f, 2f)
                close()
                moveTo(17f, 15.59f)
                lineTo(15.59f, 17f)
                lineTo(12f, 13.41f)
                lineTo(8.41f, 17f)
                lineTo(7f, 15.59f)
                lineTo(10.59f, 12f)
                lineTo(7f, 8.41f)
                lineTo(8.41f, 7f)
                lineTo(12f, 10.59f)
                lineTo(15.59f, 7f)
                lineTo(17f, 8.41f)
                lineTo(13.41f, 12f)
                close()
            }
        }
    }

    val Share: ImageVector by lazy {
        vec("Share") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 16.08f)
                curveTo(17.24f, 16.08f, 16.56f, 16.38f, 16.04f, 16.85f)
                lineTo(8.91f, 12.7f)
                curveTo(8.96f, 12.47f, 9f, 12.24f, 9f, 12f)
                reflectiveCurveTo(8.96f, 11.53f, 8.91f, 11.3f)
                lineTo(15.96f, 7.19f)
                curveTo(16.5f, 7.69f, 17.21f, 8f, 18f, 8f)
                curveTo(19.66f, 8f, 21f, 6.66f, 21f, 5f)
                reflectiveCurveTo(19.66f, 2f, 18f, 2f)
                reflectiveCurveTo(15f, 3.34f, 15f, 5f)
                curveTo(15f, 5.24f, 15.04f, 5.47f, 15.09f, 5.7f)
                lineTo(8.04f, 9.81f)
                curveTo(7.5f, 9.31f, 6.79f, 9f, 6f, 9f)
                curveTo(4.34f, 9f, 3f, 10.34f, 3f, 12f)
                reflectiveCurveTo(4.34f, 15f, 6f, 15f)
                curveTo(6.79f, 15f, 7.5f, 14.69f, 8.04f, 14.19f)
                lineTo(15.16f, 18.35f)
                curveTo(15.11f, 18.56f, 15.08f, 18.78f, 15.08f, 19f)
                curveTo(15.08f, 20.61f, 16.39f, 21.92f, 18f, 21.92f)
                reflectiveCurveTo(20.92f, 20.61f, 20.92f, 19f)
                reflectiveCurveTo(19.61f, 16.08f, 18f, 16.08f)
                close()
            }
        }
    }

    val PdfDoc: ImageVector by lazy {
        vec("PdfDoc") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14f, 2f)
                horizontalLineTo(6f)
                curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(8f)
                close()
                moveTo(13f, 9f)
                verticalLineTo(3.5f)
                lineTo(18.5f, 9f)
                close()
                moveTo(8f, 13f)
                horizontalLineTo(16f)
                verticalLineTo(14.6f)
                horizontalLineTo(8f)
                close()
                moveTo(8f, 16.4f)
                horizontalLineTo(14f)
                verticalLineTo(18f)
                horizontalLineTo(8f)
                close()
            }
        }
    }

    val Menu: ImageVector by lazy {
        vec("Menu") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                verticalLineTo(8f)
                horizontalLineTo(3f)
                close()
                moveTo(3f, 11f)
                horizontalLineTo(21f)
                verticalLineTo(13f)
                horizontalLineTo(3f)
                close()
                moveTo(3f, 16f)
                horizontalLineTo(21f)
                verticalLineTo(18f)
                horizontalLineTo(3f)
                close()
            }
        }
    }

    val ArrowDropDown: ImageVector by lazy {
        vec("ArrowDropDown") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
                close()
            }
        }
    }

    val ArrowRightSmall: ImageVector by lazy {
        vec("ArrowRightSmall") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8f, 11f)
                horizontalLineTo(12.2f)
                lineTo(10.6f, 9.4f)
                lineTo(12f, 8f)
                lineTo(16f, 12f)
                lineTo(12f, 16f)
                lineTo(10.6f, 14.6f)
                lineTo(12.2f, 13f)
                horizontalLineTo(8f)
                close()
            }
        }
    }

    val ArrowLeftSmall: ImageVector by lazy {
        vec("ArrowLeftSmall") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 11f)
                horizontalLineTo(11.8f)
                lineTo(13.4f, 9.4f)
                lineTo(12f, 8f)
                lineTo(8f, 12f)
                lineTo(12f, 16f)
                lineTo(13.4f, 14.6f)
                lineTo(11.8f, 13f)
                horizontalLineTo(16f)
                close()
            }
        }
    }

    val LockSmall: ImageVector by lazy {
        vec("LockSmall") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17f, 9f)
                horizontalLineTo(16f)
                verticalLineTo(7f)
                curveTo(16f, 4.79f, 14.21f, 3f, 12f, 3f)
                reflectiveCurveTo(8f, 4.79f, 8f, 7f)
                verticalLineTo(9f)
                horizontalLineTo(7f)
                curveTo(5.9f, 9f, 5f, 9.9f, 5f, 11f)
                verticalLineTo(19f)
                curveTo(5f, 20.1f, 5.9f, 21f, 7f, 21f)
                horizontalLineTo(17f)
                curveTo(18.1f, 21f, 19f, 20.1f, 19f, 19f)
                verticalLineTo(11f)
                curveTo(19f, 9.9f, 18.1f, 9f, 17f, 9f)
                close()
                moveTo(10f, 7f)
                curveTo(10f, 5.9f, 10.9f, 5f, 12f, 5f)
                reflectiveCurveTo(14f, 5.9f, 14f, 7f)
                verticalLineTo(9f)
                horizontalLineTo(10f)
                close()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeyarScreenTopBar(
    title: String,
    onBack: () -> Unit,
    onSearchClick: (() -> Unit)? = null,
    onPrintClick: (() -> Unit)? = null,
    onFilterClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null
) {
    TopAppBar(
        title = {
            Text(
                title,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = AppIcons.ArrowBackRight,
                    contentDescription = "رجوع",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        actions = {
            if (onSearchClick != null) {
                IconButton(onClick = onSearchClick) {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = "بحث",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (onShareClick != null) {
                IconButton(onClick = onShareClick) {
                    Icon(
                        imageVector = AppIcons.Share,
                        contentDescription = "مشاركة",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            if (onPrintClick != null) {
                IconButton(onClick = onPrintClick) {
                    Icon(
                        imageVector = AppIcons.Print,
                        contentDescription = "طباعة",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (onFilterClick != null) {
                IconButton(onClick = onFilterClick) {
                    Icon(
                        imageVector = AppIcons.Filter,
                        contentDescription = "تصفية",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
internal fun PeriodRadioRow(
    selectedPeriod: String,
    options: List<String> = listOf("يومي", "شهري", "الكل", "سنوي"),
    onSelect: (String) -> Unit,
    trailingCheckboxLabel: String? = null,
    trailingChecked: Boolean = false,
    onTrailingCheckedChange: ((Boolean) -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        options.forEach { option ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(option) }
                    .padding(end = 2.dp)
            ) {
                RadioButton(
                    selected = selectedPeriod == option,
                    onClick = { onSelect(option) },
                    modifier = Modifier.size(30.dp),
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    option,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
        if (trailingCheckboxLabel != null && onTrailingCheckedChange != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onTrailingCheckedChange(!trailingChecked) }
            ) {
                Text(
                    trailingCheckboxLabel,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Checkbox(
                    checked = trailingChecked,
                    onCheckedChange = onTrailingCheckedChange,
                    modifier = Modifier.size(30.dp),
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                )
            }
        } else {
            Icon(
                imageVector = AppIcons.Filter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun SortOrderRow(
    sortBy: String,
    sortOptions: List<String>,
    onSortByChange: (String) -> Unit,
    descending: Boolean,
    onDescendingChange: (Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.weight(1.1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "ترتيب حسب $sortBy",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = AppIcons.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                sortOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onSortByChange(option)
                            expanded = false
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .height(34.dp)
                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onDescendingChange(false) }
            ) {
                RadioButton(
                    selected = !descending,
                    onClick = { onDescendingChange(false) },
                    modifier = Modifier.size(26.dp),
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                )
                Text("تصاعدي", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.width(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onDescendingChange(true) }
            ) {
                RadioButton(
                    selected = descending,
                    onClick = { onDescendingChange(true) },
                    modifier = Modifier.size(26.dp),
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                )
                Text("تنازلي", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
internal fun CurrencyFilterRow(
    currencies: List<String>,
    selectedCurrency: String,
    onCurrencySelect: (String) -> Unit,
    filterByCurrency: Boolean? = null,
    onFilterByCurrencyChange: ((Boolean) -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .height(38.dp)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            "العملة",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    currencyArabicName(selectedCurrency),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = AppIcons.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                currencies.forEach { code ->
                    DropdownMenuItem(
                        text = { Text("${currencyArabicName(code)} ($code)") },
                        onClick = {
                            onCurrencySelect(code)
                            expanded = false
                        }
                    )
                }
            }
        }
        if (filterByCurrency != null && onFilterByCurrencyChange != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onFilterByCurrencyChange(!filterByCurrency) }
            ) {
                Checkbox(
                    checked = filterByCurrency,
                    onCheckedChange = onFilterByCurrencyChange,
                    modifier = Modifier.size(28.dp),
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                )
                Text(
                    "حسب العملة",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Multi-selection action bar matching screenshots 4 & 5:
 * RTL order: Select-All checkbox ("الكل"), red count, delete, chat/share, lock person, swap/transfer, print, close (X).
 */
@Composable
internal fun SelectionActionBar(
    selectedCount: Int,
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onMessageOrShare: (() -> Unit)? = null,
    onLock: (() -> Unit)? = null,
    onTransfer: (() -> Unit)? = null,
    onPrint: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = AppIcons.CloseCircle,
                    contentDescription = "إلغاء التحديد",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (onPrint != null) {
                IconButton(onClick = onPrint, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = AppIcons.Print,
                        contentDescription = "طباعة المحدد",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            if (onTransfer != null) {
                IconButton(onClick = onTransfer, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = AppIcons.SwapHoriz,
                        contentDescription = "تحويل / نقل",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            if (onLock != null) {
                IconButton(onClick = onLock, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = AppIcons.LockPerson,
                        contentDescription = "قفل / فتح الحساب",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            if (onMessageOrShare != null) {
                IconButton(onClick = onMessageOrShare, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = AppIcons.Chat,
                        contentDescription = "مراسلة / مشاركة",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = "حذف المحدد",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onToggleSelectAll() }
                    .padding(horizontal = 2.dp)
            ) {
                Text(
                    selectedCount.toString(),
                    color = DebitColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Checkbox(
                    checked = allSelected,
                    onCheckedChange = { onToggleSelectAll() },
                    modifier = Modifier.size(30.dp),
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                )
                Text(
                    "الكل",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
internal fun DateRangeBar(
    fromMillis: Long,
    toMillis: Long,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary)
                    .clickable { onNextPeriod() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.ArrowRightSmall,
                    contentDescription = "الفترة التالية",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                "من",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable { onPickFrom() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    formatShortDate(fromMillis),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Text(
                "الى",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable { onPickTo() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    formatShortDate(toMillis),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary)
                    .clickable { onPrevPeriod() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.ArrowLeftSmall,
                    contentDescription = "الفترة السابقة",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun BottomSummaryBar(
    owed: BigDecimal,
    due: BigDecimal,
    currencySuffix: String = "",
    onMenuClick: (() -> Unit)? = null,
    menuContent: (@Composable (Boolean, () -> Unit) -> Unit)? = null,
    trailingActionIcon: ImageVector? = null,
    trailingActionDescription: String = "",
    trailingActionInCircle: Boolean = true,
    onTrailingActionClick: (() -> Unit)? = null,
    customSummaryText: String? = null
) {
    val balance = owed.subtract(due)
    val balanceLabel = if (balance.signum() >= 0) "الرصيد عليه" else "الرصيد له"
    val suffix = if (currencySuffix.isNotBlank()) " $currencySuffix" else ""
    val summary = customSummaryText ?: (
        "عليه : ${formatAmountEn(owed)}   له : ${formatAmountEn(due)}   $balanceLabel : ${formatAmountEn(balance.abs())}$suffix"
        )
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (trailingActionIcon != null && onTrailingActionClick != null) {
                if (trailingActionInCircle) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimary)
                            .clickable { onTrailingActionClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = trailingActionIcon,
                            contentDescription = trailingActionDescription,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    IconButton(onClick = onTrailingActionClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = trailingActionIcon,
                            contentDescription = trailingActionDescription,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Text(
                summary,
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f)
            )

            Box {
                IconButton(
                    onClick = {
                        if (menuContent != null) menuExpanded = true
                        else onMenuClick?.invoke()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Menu,
                        contentDescription = "القائمة",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (menuContent != null) {
                    menuContent(menuExpanded) { menuExpanded = false }
                }
            }
        }
    }
}

@Composable
internal fun LedgerTableHeader(
    col1: String = "النوع",
    col2: String = "المبلغ",
    col3: String = "التفاصيل",
    col4: String = "الرصيد"
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(col1, color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Start)
            Text(col2, color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.85f), textAlign = TextAlign.Center)
            Text(col3, color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.35f), textAlign = TextAlign.Center)
            Text(col4, color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LedgerTransactionRow(
    entryId: Long,
    kind: String,
    amount: BigDecimal,
    isDebit: Boolean,
    details: String,
    runningBalance: BigDecimal,
    dateMillis: Long,
    showDate: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit,
    onPdf: () -> Unit,
    onShare: () -> Unit
) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val mainText = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val accentText = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
    val amountColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimary
    } else if (isDebit) {
        DebitColor
    } else {
        CreditColor
    }
    val subText = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                kind,
                color = accentText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                modifier = Modifier.weight(0.9f),
                textAlign = TextAlign.Start,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                formatAmountEn(amount),
                color = amountColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.weight(0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                details.ifBlank { "—" },
                color = mainText,
                fontSize = 11.sp,
                modifier = Modifier.weight(1.35f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                formatAmountEn(runningBalance),
                color = accentText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                modifier = Modifier.weight(0.8f),
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                if (showDate) formatDateTimeEn(dateMillis) else (if (isDebit) "عليه" else "له"),
                color = subText,
                fontSize = 10.sp,
                maxLines = 1
            )

            Text(
                entryId.toString(),
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else DebitColor,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onShare() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Share,
                        contentDescription = "مشاركة",
                        tint = accentText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onPdf() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.PdfDoc,
                        contentDescription = "PDF / طباعة",
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else DebitColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onEdit() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = "تعديل",
                        tint = accentText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
}

@Composable
internal fun AccountQuickActionsPopup(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        listOf(
            "سند جديد",
            "فاتورة جديدة",
            "مردود جديد",
            "حوالة جديدة",
            "صرف عملات",
            "عرض سعر",
            "طلبية جديدة",
            "اضافة تنبيه سداد"
        ).forEach { label ->
            DropdownMenuItem(
                text = {
                    Text(
                        label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                onClick = {
                    onDismiss()
                    onSelect(label)
                }
            )
        }
    }
}
