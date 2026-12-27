package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.ui.graphics.Color

// The default color roles follow YTDLnis 1.9.2's Theme.Blue palette.
val PrimaryLight = Color(0xFF0058CB)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFD9E2FF)
val OnPrimaryContainerLight = Color(0xFF001945)
val SecondaryLight = Color(0xFF575E71)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFDCE2F9)
val OnSecondaryContainerLight = Color(0xFF141B2C)
val TertiaryLight = Color(0xFF725572)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFDD7FA)
val OnTertiaryContainerLight = Color(0xFF2A132C)
val BackgroundLight = Color(0xFFFEFBFF)
val SurfaceLight = Color(0xFFFEFBFF)
val SurfaceVariantLight = Color(0xFFE1E2EC)
val OnSurfaceLight = Color(0xFF1B1B1F)
val OnSurfaceVariantLight = Color(0xFF44464F)
val OutlineLight = Color(0xFF757780)
val OutlineVariantLight = Color(0xFFC5C6D0)
val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)
val SurfaceDimLight = Color(0xFFDCE5F8)
val SurfaceBrightLight = Color(0xFFFEFBFF)
val SurfaceContainerLowestLight = Color(0xFFFEFBFF)
val SurfaceContainerLowLight = Color(0xFFF1F3FC)
val SurfaceContainerLight = Color(0xFFE9EEFB)
val SurfaceContainerHighLight = Color(0xFFE3E9F9)
val SurfaceContainerHighestLight = Color(0xFFE1E2EC)

val PrimaryDark = Color(0xFFB0C6FF)
val OnPrimaryDark = Color(0xFF002D6F)
val PrimaryContainerDark = Color(0xFF00429B)
val OnPrimaryContainerDark = Color(0xFFD9E2FF)
val SecondaryDark = Color(0xFFC0C6DC)
val OnSecondaryDark = Color(0xFF293042)
val SecondaryContainerDark = Color(0xFF404659)
val OnSecondaryContainerDark = Color(0xFFDCE2F9)
val TertiaryDark = Color(0xFFE0BBDD)
val OnTertiaryDark = Color(0xFF412742)
val TertiaryContainerDark = Color(0xFF593D5A)
val OnTertiaryContainerDark = Color(0xFFFDD7FA)
val BackgroundDark = Color(0xFF1B1B1F)
val SurfaceDark = Color(0xFF1B1B1F)
val SurfaceVariantDark = Color(0xFF44464F)
val OnSurfaceDark = Color(0xFFE3E2E6)
val OnSurfaceVariantDark = Color(0xFFC5C6D0)
val OutlineDark = Color(0xFF8F9099)
val OutlineVariantDark = Color(0xFF44464F)
val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)
val SurfaceDimDark = Color(0xFF1B1B1F)
val SurfaceBrightDark = Color(0xFF2F323D)
val SurfaceContainerLowestDark = Color(0xFF1B1B1F)
val SurfaceContainerLowDark = Color(0xFF23242A)
val SurfaceContainerDark = Color(0xFF272931)
val SurfaceContainerHighDark = Color(0xFF2B2D37)
val SurfaceContainerHighestDark = Color(0xFF44464F)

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
val OledSurface = Color(0xFF090A0D)
val OledSurfaceVariant = Color(0xFF13151B)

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
val AccentSky = Color(0xFF0058CB)
val AccentIndigo = Color(0xFF4F5FA8)
val AccentViolet = Color(0xFF8B5CF6)

val BrandCyan = PrimaryLight
val BilibiliPink = Color(0xFFFB7299)
val BilibiliBlue = Color(0xFF00AEEC)
val YouTubeRed = Color(0xFFFF0033)
