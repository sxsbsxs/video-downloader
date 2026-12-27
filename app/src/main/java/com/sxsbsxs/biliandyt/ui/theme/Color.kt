package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.ui.graphics.Color

// Neutral Material surfaces with the muted rose accent used by the YTDLnis 1.9.2 reference UI.
val PrimaryLight = Color(0xFF9B405B)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFD1E4FF)
val OnPrimaryContainerLight = Color(0xFF001D36)
val SecondaryLight = Color(0xFF535F70)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFD7E3F8)
val OnSecondaryContainerLight = Color(0xFF101C2B)
val TertiaryLight = Color(0xFF6B5778)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFF1DAFF)
val OnTertiaryContainerLight = Color(0xFF25152F)
val BackgroundLight = Color(0xFFF8F9FF)
val SurfaceLight = Color(0xFFF8F9FF)
val SurfaceVariantLight = Color(0xFFE0E3EA)
val OnSurfaceLight = Color(0xFF101418)
val OnSurfaceVariantLight = Color(0xFF41474F)
val OutlineLight = Color(0xFF74777F)
val OutlineVariantLight = Color(0xFFC2C6CE)
val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)
val SurfaceDimLight = Color(0xFFD9DAE0)
val SurfaceBrightLight = Color(0xFFFFFFFF)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF2F4FA)
val SurfaceContainerLight = Color(0xFFECEEF4)
val SurfaceContainerHighLight = Color(0xFFE6E8EF)
val SurfaceContainerHighestLight = Color(0xFFE0E2E9)

val PrimaryDark = Color(0xFFFFB1C1)
val OnPrimaryDark = Color(0xFF003354)
val PrimaryContainerDark = Color(0xFF004A77)
val OnPrimaryContainerDark = Color(0xFFD1E4FF)
val SecondaryDark = Color(0xFFBBC7DB)
val OnSecondaryDark = Color(0xFF253140)
val SecondaryContainerDark = Color(0xFF3B4858)
val OnSecondaryContainerDark = Color(0xFFD7E3F8)
val TertiaryDark = Color(0xFFD7BDE8)
val OnTertiaryDark = Color(0xFF3B294A)
val TertiaryContainerDark = Color(0xFF53405F)
val OnTertiaryContainerDark = Color(0xFFF1DAFF)
val BackgroundDark = Color(0xFF101418)
val SurfaceDark = Color(0xFF101418)
val SurfaceVariantDark = Color(0xFF41474F)
val OnSurfaceDark = Color(0xFFE1E2E8)
val OnSurfaceVariantDark = Color(0xFFC2C6CE)
val OutlineDark = Color(0xFF8B9098)
val OutlineVariantDark = Color(0xFF41474F)
val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)
val SurfaceDimDark = Color(0xFF101418)
val SurfaceBrightDark = Color(0xFF383D43)
val SurfaceContainerLowestDark = Color(0xFF0C1014)
val SurfaceContainerLowDark = Color(0xFF151B20)
val SurfaceContainerDark = Color(0xFF1A2026)
val SurfaceContainerHighDark = Color(0xFF20272D)
val SurfaceContainerHighestDark = Color(0xFF2A3138)

val SuccessLight = Color(0xFF1E7A52)
val SuccessContainerLight = Color(0xFFD3F2E1)
val WarningLight = Color(0xFF935B00)
val WarningContainerLight = Color(0xFFFFE3BA)
val InfoLight = PrimaryLight
val InfoContainerLight = PrimaryContainerLight
val SuccessDark = Color(0xFF7FD8AC)
val SuccessContainerDark = Color(0xFF11402E)
val WarningDark = Color(0xFFFFC278)
val WarningContainerDark = Color(0xFF55370A)
val InfoDark = PrimaryDark
val InfoContainerDark = PrimaryContainerDark

val OledBackground = Color(0xFF000000)
val OledSurface = Color(0xFF050A0E)
val OledSurfaceVariant = Color(0xFF12181E)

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
