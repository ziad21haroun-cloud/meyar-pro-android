package com.meyarpro.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val MeyarFontFamily = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.SemiBold),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold)
)

internal val MeyarTypography = Typography(
    displaySmall = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = MeyarFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

internal val MeyarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

internal fun meyarColorScheme(themeMode: String, systemDark: Boolean): ColorScheme {
    val isDark = themeMode == "داكن" || (themeMode == "تلقائي" && systemDark)
    if (isDark) {
        return darkColorScheme(
            primary = Color(0xFF4CE0B3),
            onPrimary = Color(0xFF032319),
            primaryContainer = Color(0xFF0F3D2F),
            onPrimaryContainer = Color(0xFFBCFAE4),
            secondary = Color(0xFF7CD4BE),
            onSecondary = Color(0xFF08271F),
            secondaryContainer = Color(0xFF19352D),
            onSecondaryContainer = Color(0xFFCDEEE5),
            tertiary = Color(0xFFF5B546),
            background = Color(0xFF0A110F),
            onBackground = Color(0xFFEBF3F0),
            surface = Color(0xFF131D1A),
            onSurface = Color(0xFFEBF3F0),
            surfaceVariant = Color(0xFF1B2925),
            onSurfaceVariant = Color(0xFF9EB5AE),
            outline = Color(0xFF364D46),
            outlineVariant = Color(0xFF21312C),
            error = Color(0xFFFF7A70),
            onError = Color(0xFF420A07),
            errorContainer = Color(0xFF561814),
            onErrorContainer = Color(0xFFFFDAD6)
        )
    }

    val (primary, primaryContainer, onPrimaryContainer, secondary, background) = when (themeMode) {
        "أزرق" -> ColorTuple(
            Color(0xFF1B4F8C), Color(0xFFD6E6FA), Color(0xFF082342), Color(0xFF3874B8), Color(0xFFF2F5FA)
        )
        "بنفسجي" -> ColorTuple(
            Color(0xFF54389C), Color(0xFFE8DFFC), Color(0xFF1E0D4A), Color(0xFF7356BD), Color(0xFFF5F3FA)
        )
        else -> ColorTuple(
            Color(0xFF0E624E), Color(0xFFD1EFE6), Color(0xFF052E23), Color(0xFF1B8A6E), Color(0xFFF2F6F5)
        )
    }

    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = primaryContainer,
        onSecondaryContainer = onPrimaryContainer,
        tertiary = Color(0xFFE0961F),
        background = background,
        onBackground = Color(0xFF101C19),
        surface = Color.White,
        onSurface = Color(0xFF101C19),
        surfaceVariant = Color(0xFFE7EFEC),
        onSurfaceVariant = Color(0xFF4B615B),
        outline = Color(0xFF768E87),
        outlineVariant = Color(0xFFD0DDD9),
        error = Color(0xFFC0392B),
        onError = Color.White,
        errorContainer = Color(0xFFFCE6E4),
        onErrorContainer = Color(0xFF5E140E)
    )
}

private data class ColorTuple(
    val primary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val background: Color
)

@Composable
internal fun MeyarTheme(themeMode: String, content: @Composable () -> Unit) {
    val scheme = meyarColorScheme(themeMode, isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = scheme,
        typography = MeyarTypography,
        shapes = MeyarShapes,
        content = content
    )
}

@Composable
internal fun warningBannerColors(): Pair<Color, Color> {
    val dark = MaterialTheme.colorScheme.background.red < 0.25f
    return if (dark) Color(0xFF423113) to Color(0xFFFFD89A)
    else Color(0xFFFFF0D8) to Color(0xFF754600)
}
