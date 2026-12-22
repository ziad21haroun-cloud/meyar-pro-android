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
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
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
            primary = Color(0xFF6AD1B2),
            onPrimary = Color(0xFF06271D),
            primaryContainer = Color(0xFF164336),
            onPrimaryContainer = Color(0xFFBDF2DF),
            secondary = Color(0xFF8CC4B4),
            onSecondary = Color(0xFF0E2922),
            secondaryContainer = Color(0xFF1F3932),
            onSecondaryContainer = Color(0xFFCDE9DF),
            tertiary = Color(0xFFF0B44D),
            background = Color(0xFF0E1513),
            onBackground = Color(0xFFE6EFEC),
            surface = Color(0xFF16201D),
            onSurface = Color(0xFFE6EFEC),
            surfaceVariant = Color(0xFF202E2A),
            onSurfaceVariant = Color(0xFFA6BBB4),
            outline = Color(0xFF3E534C),
            outlineVariant = Color(0xFF273732),
            error = Color(0xFFF28B82),
            onError = Color(0xFF420E0A),
            errorContainer = Color(0xFF5A1D18),
            onErrorContainer = Color(0xFFFFDAD6)
        )
    }

    val (primary, primaryContainer, onPrimaryContainer, secondary, background) = when (themeMode) {
        "أزرق" -> ColorTuple(
            Color(0xFF285B8C), Color(0xFFD6E6F7), Color(0xFF0D2B48), Color(0xFF4F7EA8), Color(0xFFF3F6FA)
        )
        "بنفسجي" -> ColorTuple(
            Color(0xFF5E479E), Color(0xFFE6DEFA), Color(0xFF23134F), Color(0xFF7B63B8), Color(0xFFF6F4FA)
        )
        else -> ColorTuple(
            Color(0xFF176B57), Color(0xFFD8EFE8), Color(0xFF08342A), Color(0xFF3B806D), Color(0xFFF4F7F6)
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
        tertiary = Color(0xFFD89726),
        background = background,
        onBackground = Color(0xFF15201D),
        surface = Color.White,
        onSurface = Color(0xFF15201D),
        surfaceVariant = Color(0xFFEAF0EE),
        onSurfaceVariant = Color(0xFF4E615C),
        outline = Color(0xFF7E928C),
        outlineVariant = Color(0xFFD5E0DC),
        error = Color(0xFFB54735),
        onError = Color.White,
        errorContainer = Color(0xFFFBE7E3),
        onErrorContainer = Color(0xFF5A1A10)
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
