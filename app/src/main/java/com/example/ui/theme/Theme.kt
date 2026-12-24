package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

@Immutable
data class WadeExtendedColors(
    val cyberBlue: Color,
    val neonCyan: Color,
    val dataYellow: Color,
    val successGreen: Color,
    val errorRed: Color,
    val pythPurple: Color,
    val wallPink: Color,
    val simOrange: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val inputSurface: Color
)

private val DarkExtended = WadeExtendedColors(
    cyberBlue = CyberBlue,
    neonCyan = NeonCyan,
    dataYellow = DataYellow,
    successGreen = SuccessGreen,
    errorRed = ErrorRed,
    pythPurple = PythPurple,
    wallPink = WallPink,
    simOrange = SimOrange,
    glassSurface = Color(0xEE181C22),
    glassBorder = Color(0x1CF1EFEA),
    inputSurface = Color(0xFF111419)
)

private val SunExtended = WadeExtendedColors(
    cyberBlue = Color(0xFF1D56B8),
    neonCyan = Color(0xFF0E7490),
    dataYellow = DataYellowDark,
    successGreen = SuccessGreenDark,
    errorRed = ErrorRedDark,
    pythPurple = Color(0xFF4338CA),
    wallPink = Color(0xFF9A5038),
    simOrange = Color(0xFFB45309),
    glassSurface = Color(0xFFFFFFFF),
    glassBorder = Color(0xFFD4CFC3),
    inputSurface = Color(0xFFF2EFE8)
)

val LocalWadeColors = staticCompositionLocalOf { DarkExtended }

private val WadeDarkColorScheme = darkColorScheme(
    primary = DataYellow,
    onPrimary = Color(0xFF1A160B),
    primaryContainer = Color(0xFF3A311D),
    onPrimaryContainer = Color(0xFFF3DFB2),
    secondary = NeonCyan,
    onSecondary = Color(0xFF06252B),
    secondaryContainer = Color(0xFF0E3942),
    onSecondaryContainer = NeonCyanLight,
    tertiary = CyberBlue,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkBackground,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHighest,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRed,
    onError = Color(0xFF280909),
    errorContainer = Color(0xFF431618),
    onErrorContainer = Color(0xFFFFD6D6)
)

private val WadeSunColorScheme = lightColorScheme(
    primary = DataYellowDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E6C8),
    onPrimaryContainer = Color(0xFF3E2D0A),
    secondary = Color(0xFF0E7490),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F1F7),
    onSecondaryContainer = Color(0xFF0B3F4F),
    tertiary = Color(0xFF1D56B8),
    onTertiary = Color.White,
    background = SunBackground,
    onBackground = SunOnSurface,
    surface = SunBackground,
    onSurface = SunOnSurface,
    surfaceVariant = SunSurfaceHighest,
    onSurfaceVariant = SunOnSurfaceVariant,
    surfaceContainerLowest = SunSurfaceLowest,
    surfaceContainerLow = SunSurfaceLow,
    surfaceContainer = SunSurfaceContainer,
    surfaceContainerHigh = SunSurfaceHigh,
    surfaceContainerHighest = SunSurfaceHighest,
    outline = SunOutline,
    outlineVariant = SunOutlineVariant,
    error = ErrorRedDark,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val WadeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WadeProTheme(
    isSunMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isSunMode) WadeSunColorScheme else WadeDarkColorScheme
    val extendedColors = if (isSunMode) SunExtended else DarkExtended

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalWadeColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WadeTypography,
            shapes = WadeShapes,
            content = content
        )
    }
}
