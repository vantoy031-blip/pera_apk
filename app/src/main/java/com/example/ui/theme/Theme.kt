package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class ParaExtendedColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottomLeft: Color,
    val bgBottomRight: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val glassBorderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val receivable: Color,
    val payable: Color,
    val received: Color,
    val repaid: Color,
    val warning: Color,
    val orbAqua: Color,
    val orbPurple: Color,
    val orbLime: Color,
    val orbYellow: Color
)

private val LightExtendedColors = ParaExtendedColors(
    isDark = false,
    bgTop = LightSkyTop,
    bgMid = LightSkyMid,
    bgBottomLeft = LightLavender,
    bgBottomRight = LightMint,
    glassSurface = LightGlassSurface,
    glassSurfaceStrong = LightGlassSurfaceStrong,
    glassBorder = LightGlassBorder,
    glassBorderSubtle = LightGlassBorderSubtle,
    textPrimary = DeepNavy,
    textSecondary = SlateMuted,
    receivable = ReceivableColor,
    payable = PayableColor,
    received = ReceivedColor,
    repaid = RepaidColor,
    warning = WarningAmber,
    orbAqua = Color(0x5500D4FF),
    orbPurple = Color(0x407C5CFF),
    orbLime = Color(0x4016B856),
    orbYellow = Color(0x44FFB800)
)

private val DarkExtendedColors = ParaExtendedColors(
    isDark = true,
    bgTop = DarkOceanTop,
    bgMid = DarkOceanMid,
    bgBottomLeft = DarkIndigo,
    bgBottomRight = DarkTeal,
    glassSurface = DarkGlassSurface,
    glassSurfaceStrong = DarkGlassSurfaceStrong,
    glassBorder = DarkGlassBorder,
    glassBorderSubtle = DarkGlassBorderSubtle,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    receivable = ReceivableColorDark,
    payable = PayableColorDark,
    received = ReceivedColorDark,
    repaid = RepaidColorDark,
    warning = WarningAmberDark,
    orbAqua = Color(0x3800D4FF),
    orbPurple = Color(0x387C5CFF),
    orbLime = Color(0x2E16B856),
    orbYellow = Color(0x2EFFB800)
)

val LocalParaColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = CrystalAquaDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF4FF),
    onPrimaryContainer = DeepNavy,
    secondary = LimeGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6FFE3),
    onSecondaryContainer = Color(0xFF05381A),
    tertiary = SoftPurple,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFECE6FF),
    onTertiaryContainer = Color(0xFF281663),
    background = LightSkyMid,
    onBackground = DeepNavy,
    surface = LightGlassSurfaceStrong,
    onSurface = DeepNavy,
    surfaceVariant = Color(0xFFE5F3FB),
    onSurfaceVariant = SlateMuted,
    error = PayableColor,
    onError = Color.White,
    outline = Color(0xFF9ACAE0),
    outlineVariant = Color(0xFFD3ECFA)
)

private val DarkColorScheme = darkColorScheme(
    primary = CrystalCyan,
    onPrimary = Color(0xFF042233),
    primaryContainer = Color(0xFF09425E),
    onPrimaryContainer = Color(0xFFBDF1FF),
    secondary = LimeGreenLight,
    onSecondary = Color(0xFF032D14),
    secondaryContainer = Color(0xFF0D4725),
    onSecondaryContainer = Color(0xFFB9FFD1),
    tertiary = SoftPurpleLight,
    onTertiary = Color(0xFF1F0C5C),
    tertiaryContainer = Color(0xFF37247E),
    onTertiaryContainer = Color(0xFFE7DFFF),
    background = DarkOceanTop,
    onBackground = DarkTextPrimary,
    surface = DarkGlassSurfaceStrong,
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF123254),
    onSurfaceVariant = DarkTextSecondary,
    error = PayableColorDark,
    onError = Color(0xFF3D0614),
    outline = Color(0xFF336285),
    outlineVariant = Color(0xFF1D415E)
)

val ParaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

object ParaTheme {
    val colors: ParaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalParaColors.current
}

@Composable
fun PARATheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalParaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ParaShapes,
            content = content
        )
    }
}
