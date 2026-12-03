package com.example.cyclingterminal.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Native Material 3 surfaces with a consistent teal accent in both themes. */
private val DayColors = lightColorScheme(
    primary = Color(0xFF006B59), onPrimary = Color.White,
    primaryContainer = Color(0xFFB5F3DB), onPrimaryContainer = Color(0xFF00382D),
    secondary = Color(0xFF4B635A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1E8DC), onSecondaryContainer = Color(0xFF142D24),
    tertiary = Color(0xFF356477), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC2E9FA), onTertiaryContainer = Color(0xFF003546),
    background = Color(0xFFF2F5F1), onBackground = Color(0xFF17221D),
    surface = Color(0xFFFCFDF9), onSurface = Color(0xFF17221D),
    surfaceVariant = Color(0xFFE1EAE3), onSurfaceVariant = Color(0xFF4A5A52),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF6F9F4),
    surfaceContainer = Color(0xFFECF2EC), surfaceContainerHigh = Color(0xFFE5EDE5),
    surfaceContainerHighest = Color(0xFFDDE6DE),
    outline = Color(0xFF718279), outlineVariant = Color(0xFFCFDBD2),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFFFDAD5), onErrorContainer = Color(0xFF690005),
)

private val NightColors = darkColorScheme(
    primary = Color(0xFF84D8BC), onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF00513F), onPrimaryContainer = Color(0xFFADF1D6),
    secondary = Color(0xFFB5CCBF), onSecondary = Color(0xFF21382E),
    secondaryContainer = Color(0xFF374E43), onSecondaryContainer = Color(0xFFD1E8DA),
    tertiary = Color(0xFFA0CDDF), onTertiary = Color(0xFF003546),
    tertiaryContainer = Color(0xFF1B4C5E), onTertiaryContainer = Color(0xFFC2E9FA),
    background = Color(0xFF101713), onBackground = Color(0xFFE0EAE1),
    surface = Color(0xFF151E19), onSurface = Color(0xFFE0EAE1),
    surfaceVariant = Color(0xFF324139), onSurfaceVariant = Color(0xFFB6C8BC),
    surfaceContainerLowest = Color(0xFF0C130F), surfaceContainerLow = Color(0xFF19231D),
    surfaceContainer = Color(0xFF1E2A22), surfaceContainerHigh = Color(0xFF28352C),
    surfaceContainerHighest = Color(0xFF324036),
    outline = Color(0xFF83998A), outlineVariant = Color(0xFF384C3E),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF87241F), onErrorContainer = Color(0xFFFFDAD5),
)

private val RideTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun CyclingTerminalTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) NightColors else DayColors,
        typography = RideTypography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(30.dp),
        ),
        content = content,
    )
}
