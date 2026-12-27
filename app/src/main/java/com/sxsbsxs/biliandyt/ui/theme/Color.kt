package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.ui.graphics.Color

// YTDLnis-inspired Material palette: warm graphite surfaces with a restrained rose accent.
val PrimaryLight = Color(0xFF9B405B)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFFFD9E1)
val OnPrimaryContainerLight = Color(0xFF3E0718)
val SecondaryLight = Color(0xFF62575C)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFEAE0E4)
val OnSecondaryContainerLight = Color(0xFF211A1D)
val TertiaryLight = Color(0xFF805460)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFF2D6DE)
val OnTertiaryContainerLight = Color(0xFF321820)
val BackgroundLight = Color(0xFFFFFBFA)
val SurfaceLight = Color(0xFFFFFBFA)
val SurfaceVariantLight = Color(0xFFE8E0E3)
val OnSurfaceLight = Color(0xFF1C1B1F)
val OnSurfaceVariantLight = Color(0xFF494347)
val OutlineLight = Color(0xFF797176)
val OutlineVariantLight = Color(0xFFCEC3C8)
val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)
val SurfaceDimLight = Color(0xFFDED8DC)
val SurfaceBrightLight = Color(0xFFFFFFFF)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF7F1F3)
val SurfaceContainerLight = Color(0xFFF3EDF0)
val SurfaceContainerHighLight = Color(0xFFECE5E8)
val SurfaceContainerHighestLight = Color(0xFFE6DFE2)

val PrimaryDark = Color(0xFFFFB1C1)
val OnPrimaryDark = Color(0xFF5A1029)
val PrimaryContainerDark = Color(0xFF773348)
val OnPrimaryContainerDark = Color(0xFFFFD9E1)
val SecondaryDark = Color(0xFFD4C3C9)
val OnSecondaryDark = Color(0xFF32262B)
val SecondaryContainerDark = Color(0xFF514047)
val OnSecondaryContainerDark = Color(0xFFF0DCE2)
val TertiaryDark = Color(0xFFE5B8C4)
val OnTertiaryDark = Color(0xFF43232D)
val TertiaryContainerDark = Color(0xFF633B49)
val OnTertiaryContainerDark = Color(0xFFF2D6DE)
val BackgroundDark = Color(0xFF1C1B1F)
val SurfaceDark = Color(0xFF1C1B1F)
val SurfaceVariantDark = Color(0xFF494347)
val OnSurfaceDark = Color(0xFFE6E1E5)
val OnSurfaceVariantDark = Color(0xFFCEC3C8)
val OutlineDark = Color(0xFF938A8F)
val OutlineVariantDark = Color(0xFF494347)
val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)
val SurfaceDimDark = Color(0xFF141218)
val SurfaceBrightDark = Color(0xFF3C383D)
val SurfaceContainerLowestDark = Color(0xFF0F0D13)
val SurfaceContainerLowDark = Color(0xFF211F23)
val SurfaceContainerDark = Color(0xFF252227)
val SurfaceContainerHighDark = Color(0xFF2C292E)
val SurfaceContainerHighestDark = Color(0xFF363238)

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
val OledSurface = Color(0xFF08070B)
val OledSurfaceVariant = Color(0xFF17151B)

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
