package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.ui.graphics.Color

// Neutral surfaces with a restrained technical-blue accent.
val PrimaryLight = Color(0xFF0061A4)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFD1E4FF)
val OnPrimaryContainerLight = Color(0xFF001D36)
val SecondaryLight = Color(0xFF526477)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFDCE7F1)
val OnSecondaryContainerLight = Color(0xFF182B3B)
val TertiaryLight = Color(0xFF48657C)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFD9E8F4)
val OnTertiaryContainerLight = Color(0xFF102C40)
val BackgroundLight = Color(0xFFF8F9FF)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFE7ECF3)
val OnSurfaceLight = Color(0xFF1A1C20)
val OnSurfaceVariantLight = Color(0xFF454A52)
val OutlineLight = Color(0xFF727984)
val OutlineVariantLight = Color(0xFFC7CDD6)
val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)
val SurfaceDimLight = Color(0xFFDCE2EA)
val SurfaceBrightLight = Color(0xFFFFFFFF)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF5F7FB)
val SurfaceContainerLight = Color(0xFFEFF3F8)
val SurfaceContainerHighLight = Color(0xFFE8EEF5)
val SurfaceContainerHighestLight = Color(0xFFDEE6EF)

val PrimaryDark = Color(0xFF8FCBFF)
val OnPrimaryDark = Color(0xFF003354)
val PrimaryContainerDark = Color(0xFF004A70)
val OnPrimaryContainerDark = Color(0xFFE0F1FF)
val SecondaryDark = Color(0xFFB9C9D9)
val OnSecondaryDark = Color(0xFF263B4D)
val SecondaryContainerDark = Color(0xFF334B60)
val OnSecondaryContainerDark = Color(0xFFE0EAF4)
val TertiaryDark = Color(0xFFB8D7ED)
val OnTertiaryDark = Color(0xFF17374D)
val TertiaryContainerDark = Color(0xFF29475E)
val OnTertiaryContainerDark = Color(0xFFE0F1FF)
val BackgroundDark = Color(0xFF101418)
val SurfaceDark = Color(0xFF171C22)
val SurfaceVariantDark = Color(0xFF2B333D)
val OnSurfaceDark = Color(0xFFE5EAF0)
val OnSurfaceVariantDark = Color(0xFFC1C9D3)
val OutlineDark = Color(0xFF8B95A1)
val OutlineVariantDark = Color(0xFF3A4652)
val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)
val SurfaceDimDark = Color(0xFF101418)
val SurfaceBrightDark = Color(0xFF303A45)
val SurfaceContainerLowestDark = Color(0xFF070D13)
val SurfaceContainerLowDark = Color(0xFF141B23)
val SurfaceContainerDark = Color(0xFF1C252F)
val SurfaceContainerHighDark = Color(0xFF26323E)
val SurfaceContainerHighestDark = Color(0xFF303D4A)

val SuccessLight = Color(0xFF176B47)
val SuccessContainerLight = Color(0xFFD3F2E1)
val WarningLight = Color(0xFF935B00)
val WarningContainerLight = Color(0xFFFFE3BA)
val InfoLight = PrimaryLight
val InfoContainerLight = PrimaryContainerLight
val SuccessDark = Color(0xFF86DDB3)
val SuccessContainerDark = Color(0xFF11402E)
val WarningDark = Color(0xFFFFC278)
val WarningContainerDark = Color(0xFF55370A)
val InfoDark = PrimaryDark
val InfoContainerDark = PrimaryContainerDark

val OledBackground = Color(0xFF000000)
val OledSurface = Color(0xFF070D13)
val OledSurfaceVariant = Color(0xFF131A22)

val Ink = SurfaceDark
val InkRaised = SurfaceContainerDark
val InkLine = OutlineVariantDark
val InkText = OnSurfaceDark
val InkMuted = OnSurfaceVariantDark
val InkBlue = PrimaryDark
val InkBlueDeep = PrimaryDark

data class DownloadSemanticColors(
    val success: Color, val successContainer: Color,
    val warning: Color, val warningContainer: Color,
    val error: Color, val errorContainer: Color,
    val info: Color, val infoContainer: Color
)

val LightDownloadColors = DownloadSemanticColors(
    SuccessLight, SuccessContainerLight, WarningLight, WarningContainerLight,
    ErrorLight, ErrorContainerLight, InfoLight, InfoContainerLight
)
val DarkDownloadColors = DownloadSemanticColors(
    SuccessDark, SuccessContainerDark, WarningDark, WarningContainerDark,
    ErrorDark, ErrorContainerDark, InfoDark, InfoContainerDark
)

val AccentRose = Color(0xFFCC3366)
val AccentSakura = Color(0xFFEC5F8E)
val AccentCoral = Color(0xFFE05252)
val AccentAmber = Color(0xFFE68A00)
val AccentForest = Color(0xFF2E7D32)
val AccentTeal = Color(0xFF0F9D8A)
val AccentSky = Color(0xFF0061A4)
val AccentIndigo = Color(0xFF4F5FA8)
val AccentViolet = Color(0xFF8B5CF6)

val BrandCyan = PrimaryLight
val BilibiliPink = Color(0xFFFB7299)
val BilibiliBlue = Color(0xFF00AEEC)
val YouTubeRed = Color(0xFFFF0033)


// Shared non-semantic media and overlay roles. Use these instead of screen-local Color literals.
val TransparentColor = Color.Transparent
val PaletteBlack = Color(0xFF000000)
val PaletteWhite = Color(0xFFFFFFFF)
val MediaOverlay = Color(0xFF000000)
val MediaOverlayText = Color(0xFFFFFFFF)
val InverseSurfaceLight = Color(0xFF2B2D31)
val InverseOnSurfaceLight = Color(0xFFF4F2EC)
val InverseSurfaceDark = Color(0xFFE9E5DC)
val InverseOnSurfaceDark = Color(0xFF1B1C1F)
val AccentOnPrimaryContainerLight = Color(0xFF001D36)
val AccentOnPrimaryContainerDark = Color(0xFFEAF5FF)
val OledSurfaceContainer = Color(0xFF111923)
val OledSurfaceContainerLow = Color(0xFF0A1017)
val OledSurfaceContainerLowest = PaletteBlack
val OledSurfaceContainerHigh = Color(0xFF1B2631)
val OledSurfaceContainerHighest = Color(0xFF253441)

// ============================================================================
// Aurora Dark — Deep-space / low-saturation cyan theme.
// Base surfaces are the canonical dark palette; only the selected theme changes.
// ============================================================================
val AuroraVoid = Color(0xFF0A0C10)
val AuroraBackground = Color(0xFF0C0F15)
val AuroraBackgroundAlt = Color(0xFF0E1219)

val AuroraSurface = Color(0xFF10141B)
val AuroraSurfaceLow = Color(0xFF11161E)
val AuroraSurfaceMid = Color(0xFF141A23)
val AuroraSurfaceHigh = Color(0xFF18202B)
val AuroraSurfaceTop = Color(0xFF1D2733)

// Glass layers
val GlassFill = Color(0x0DFFFFFF)
val GlassFillStrong = Color(0x14FFFFFF)
val GlassBorder = Color(0x1F8BD8E6)
val GlassBorderSoft = Color(0x12FFFFFF)

// Aurora accent
val AuroraCyan = Color(0xFF4DD0E1)
val AuroraTeal = Color(0xFF3FD0C0)
val AuroraBlue = Color(0xFF6F9BFF)
val AuroraViolet = Color(0xFF8B7CF6)
val AuroraCyanDim = Color(0xFF1E4A52)
val AuroraCyanDeep = Color(0xFF0F2E34)

// Text
val AuroraTextPrimary = Color(0xFFE8EEF6)
val AuroraTextSecondary = Color(0xFF9DAAB8)
val AuroraTextMuted = Color(0xFF667586)
val AuroraTextOnAccent = Color(0xFF04171A)

// Outlines
val AuroraOutline = Color(0xFF2A3645)
val AuroraOutlineVariant = Color(0xFF1B2531)

// Semantic
val AuroraSuccess = Color(0xFF6FD6AE)
val AuroraSuccessContainer = Color(0xFF12352B)
val AuroraWarning = Color(0xFFD8B878)
val AuroraWarningContainer = Color(0xFF3A2F18)
val AuroraError = Color(0xFFE28C98)
val AuroraErrorContainer = Color(0xFF3D1A20)
val AuroraInfo = AuroraCyan
val AuroraInfoContainer = Color(0xFF12343A)

// Gradients / glow
val AuroraGradientStart = Color(0xFF3FC8D8)
val AuroraGradientEnd = Color(0xFF2C8EA8)
val AuroraGlowCyan = Color(0x384DD0E1)
val AuroraGlowViolet = Color(0x268B7CF6)
val AuroraGlowBlue = Color(0x1F6F9BFF)
val AuroraAmbientCyan = Color(0x1A4DD0E1)
val AuroraAmbientViolet = Color(0x148B7CF6)
