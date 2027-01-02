package com.sxsbsxs.biliandyt.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

enum class AppThemeMode { SYSTEM, LIGHT, DARK, OLED }
private val LightColors = lightColorScheme(
    primary = Color(0xFF1C7E8C), onPrimary = OnPrimaryLight,
    primaryContainer = Color(0xFFCFE9ED), onPrimaryContainer = Color(0xFF06343B),
    secondary = SecondaryLight, onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight, onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight, onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight, onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight, onBackground = OnSurfaceLight,
    surface = SurfaceLight, onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight, onSurfaceVariant = OnSurfaceVariantLight,
    surfaceTint = Color(0xFF1C7E8C),
    inverseSurface = InverseSurfaceLight, inverseOnSurface = InverseOnSurfaceLight, inversePrimary = PrimaryDark,
    outline = OutlineLight, outlineVariant = OutlineVariantLight,
    error = ErrorLight, onError = OnErrorLight,
    errorContainer = ErrorContainerLight, onErrorContainer = OnErrorContainerLight,
    scrim = PaletteBlack,
    surfaceDim = SurfaceDimLight, surfaceBright = SurfaceBrightLight,
    surfaceContainerLowest = SurfaceContainerLowestLight, surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight, surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight
)

private val AuroraDarkScheme = darkColorScheme(
    primary = AuroraCyan, onPrimary = AuroraTextOnAccent,
    primaryContainer = Color(0xFF123A41), onPrimaryContainer = Color(0xFFB9F3F0),
    secondary = Color(0xFF86C7D2), onSecondary = Color(0xFF0A2D33),
    secondaryContainer = Color(0xFF16262F), onSecondaryContainer = Color(0xFFC7E6EC),
    tertiary = Color(0xFFA99CF5), onTertiary = Color(0xFF181330),
    tertiaryContainer = Color(0xFF221F3A), onTertiaryContainer = Color(0xFFDDD7FF),
    background = AuroraVoid, onBackground = AuroraTextPrimary,
    surface = AuroraBackgroundAlt, onSurface = AuroraTextPrimary,
    surfaceVariant = AuroraSurfaceHigh, onSurfaceVariant = AuroraTextSecondary,
    surfaceTint = AuroraCyan,
    inverseSurface = Color(0xFFE4ECF5), inverseOnSurface = Color(0xFF141A23), inversePrimary = Color(0xFF1C6875),
    outline = AuroraOutline, outlineVariant = AuroraOutlineVariant,
    error = AuroraError, onError = Color(0xFF3A0A12),
    errorContainer = AuroraErrorContainer, onErrorContainer = Color(0xFFFFD9DE),
    scrim = PaletteBlack,
    surfaceDim = AuroraVoid, surfaceBright = AuroraSurfaceTop,
    surfaceContainerLowest = Color(0xFF0A0D12), surfaceContainerLow = AuroraSurfaceLow,
    surfaceContainer = AuroraSurfaceMid, surfaceContainerHigh = AuroraSurfaceHigh,
    surfaceContainerHighest = AuroraSurfaceTop
)

private val OledDarkScheme = AuroraDarkScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF07090D),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080B10),
    surfaceContainer = Color(0xFF0D1117),
    surfaceContainerHigh = Color(0xFF121821),
    surfaceContainerHighest = Color(0xFF18212C),
    surfaceVariant = Color(0xFF121821),
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFF18212C)
)

@Immutable
data class AuroraColors(
    val background: Color,
    val backgroundAlt: Color,
    val surfaceLow: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val glassBorderSoft: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentBlue: Color,
    val accentViolet: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val glow: Color,
    val glowViolet: Color,
    val ambientCyan: Color,
    val ambientViolet: Color,
    val primaryGradient: Brush,
    val ringGradient: Brush,
    val cardBorderGradient: Brush,
    val success: Color,
    val warning: Color,
    val error: Color,
    val isDark: Boolean
)

private val AuroraDarkPalette = AuroraColors(
    background = AuroraVoid,
    backgroundAlt = AuroraBackground,
    surfaceLow = AuroraSurfaceLow,
    glassFill = GlassFill,
    glassFillStrong = GlassFillStrong,
    glassBorder = GlassBorder,
    glassBorderSoft = GlassBorderSoft,
    accent = AuroraCyan,
    accentSecondary = AuroraTeal,
    accentBlue = AuroraBlue,
    accentViolet = AuroraViolet,
    textPrimary = AuroraTextPrimary,
    textSecondary = AuroraTextSecondary,
    textMuted = AuroraTextMuted,
    glow = AuroraGlowCyan,
    glowViolet = AuroraGlowViolet,
    ambientCyan = AuroraAmbientCyan,
    ambientViolet = AuroraAmbientViolet,
    primaryGradient = Brush.linearGradient(listOf(AuroraGradientStart, AuroraGradientEnd)),
    ringGradient = Brush.sweepGradient(
        listOf(AuroraTeal, AuroraCyan, AuroraBlue, AuroraCyan, AuroraTeal)
    ),
    cardBorderGradient = Brush.linearGradient(
        listOf(GlassBorder, GlassBorderSoft, Color(0x148B7CF6))
    ),
    success = AuroraSuccess,
    warning = AuroraWarning,
    error = AuroraError,
    isDark = true
)

private val AuroraOledPalette = AuroraDarkPalette.copy(
    background = Color(0xFF000000),
    backgroundAlt = Color(0xFF05070A),
    surfaceLow = Color(0xFF070A0F),
    glassFill = Color(0x0AFFFFFF),
    glassFillStrong = Color(0x10FFFFFF),
    glassBorder = Color(0x168BD8E6),
    glassBorderSoft = Color(0x0DFFFFFF),
    glow = Color(0x2A4DD0E1),
    glowViolet = Color(0x1C8B7CF6),
    ambientCyan = Color(0x124DD0E1),
    ambientViolet = Color(0x0E8B7CF6),
    cardBorderGradient = Brush.linearGradient(
        listOf(Color(0x168BD8E6), Color(0x0DFFFFFF), Color(0x0D8B7CF6))
    )
)

private val AuroraLightPalette = AuroraColors(
    background = BackgroundLight,
    backgroundAlt = SurfaceContainerLowLight,
    surfaceLow = SurfaceLight,
    glassFill = Color(0x99FFFFFF),
    glassFillStrong = Color(0xCCFFFFFF),
    glassBorder = Color(0x331C7E8C),
    glassBorderSoft = Color(0x1A000000),
    accent = Color(0xFF1C7E8C),
    accentSecondary = Color(0xFF2A9D8F),
    accentBlue = Color(0xFF4F75C9),
    accentViolet = Color(0xFF7B6BD6),
    textPrimary = OnSurfaceLight,
    textSecondary = OnSurfaceVariantLight,
    textMuted = Color(0xFF6B7785),
    glow = Color(0x221C7E8C),
    glowViolet = Color(0x147B6BD6),
    ambientCyan = Color(0x141C7E8C),
    ambientViolet = Color(0x0E7B6BD6),
    primaryGradient = Brush.linearGradient(listOf(Color(0xFF1E8C9A), Color(0xFF176A76))),
    ringGradient = Brush.sweepGradient(
        listOf(Color(0xFF2A9D8F), Color(0xFF1C7E8C), Color(0xFF4F75C9), Color(0xFF1C7E8C), Color(0xFF2A9D8F))
    ),
    cardBorderGradient = Brush.linearGradient(
        listOf(Color(0x261C7E8C), Color(0x1A000000), Color(0x147B6BD6))
    ),
    success = SuccessLight,
    warning = WarningLight,
    error = ErrorLight,
    isDark = false
)

val LocalDownloadColors = staticCompositionLocalOf { LightDownloadColors }
val LocalAuroraColors = staticCompositionLocalOf { AuroraDarkPalette }

val MaterialTheme.aurora: AuroraColors
    @Composable @ReadOnlyComposable get() = LocalAuroraColors.current

@Composable
fun BiliAndYtTheme(
    mode: AppThemeMode = AppThemeMode.DARK,
    dynamicColor: Boolean = false,
    accentOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.OLED -> true
    }
    val oled = mode == AppThemeMode.OLED
    val dynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !oled
    val base = when {
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        dark -> if (oled) OledDarkScheme else AuroraDarkScheme
        else -> LightColors
    }
    // Wallpaper-based dynamic color owns the palette, so a saved accent must not override it.
    val accent = accentOverride?.takeUnless { dynamic }?.let { chosen ->
        // Blend user accent toward the aurora cyan so the palette stays cohesive.
        if (dark) lerp(chosen, AuroraCyan, 0.65f) else lerp(chosen, Color(0xFF1C7E8C), 0.35f)
    }
    val primary = accent?.let { readableAccent(it, base.surface, dark) } ?: base.primary
    val onPrimary = accent?.let { bestOnColor(primary) } ?: base.onPrimary
    val primaryContainer = accent?.let { lerp(base.surface, primary, if (dark) .36f else .18f) } ?: base.primaryContainer
    val onPrimaryContainer = accent?.let { if (dark) AccentOnPrimaryContainerDark else AccentOnPrimaryContainerLight } ?: base.onPrimaryContainer
    val scheme = base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer
    )
    val auroraPalette = when {
        !dark -> AuroraLightPalette
        oled -> AuroraOledPalette
        else -> AuroraDarkPalette
    }.let { palette ->
        if (accent != null) palette.copy(
            accent = primary,
            glow = primary.copy(alpha = if (dark) 0.22f else 0.13f)
        ) else palette
    }
    CompositionLocalProvider(
        LocalDownloadColors provides if (dark) DarkDownloadColors else LightDownloadColors,
        LocalAuroraColors provides auroraPalette
    ) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}

private fun readableAccent(accent: Color, surface: Color, dark: Boolean): Color {
    var color = accent
    repeat(8) {
        if (contrastRatio(color, surface) >= 3f) return color
        color = if (dark) lerp(color, PaletteWhite, .2f) else lerp(color, PaletteBlack, .2f)
    }
    return color
}

private fun bestOnColor(background: Color): Color {
    val light = PaletteWhite
    val dark = AuroraTextOnAccent
    return if (contrastRatio(light, background) >= contrastRatio(dark, background)) light else dark
}

private fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance() + .05f
    val b = second.luminance() + .05f
    return if (a > b) a / b else b / a
}
