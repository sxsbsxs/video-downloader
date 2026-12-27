package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.ui.graphics.Color

// Neutral surfaces with a restrained technical-blue accent.
val PrimaryLight = Color(0xFF6750A4)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFEADDFF)
val OnPrimaryContainerLight = Color(0xFF21005D)
val SecondaryLight = Color(0xFF625B71)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFE8DEF8)
val OnSecondaryContainerLight = Color(0xFF1D192B)
val TertiaryLight = Color(0xFF7D5260)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFFD8E4)
val OnTertiaryContainerLight = Color(0xFF31111D)
val BackgroundLight = Color(0xFFFFFBFE)
val SurfaceLight = Color(0xFFFFFBFE)
val SurfaceVariantLight = Color(0xFFE7E0EC)
val OnSurfaceLight = Color(0xFF1C1B1F)
val OnSurfaceVariantLight = Color(0xFF49454F)
val OutlineLight = Color(0xFF79747E)
val OutlineVariantLight = Color(0xFFCAC4D0)
val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)
val SurfaceDimLight = Color(0xFFDED8E1)
val SurfaceBrightLight = Color(0xFFFFFFFF)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF7F2FA)
val SurfaceContainerLight = Color(0xFFF3EDF7)
val SurfaceContainerHighLight = Color(0xFFECE6F0)
val SurfaceContainerHighestLight = Color(0xFFE6E0E9)

val PrimaryDark = Color(0xFFD0BCFF)
val OnPrimaryDark = Color(0xFF381E72)
val PrimaryContainerDark = Color(0xFF4F378B)
val OnPrimaryContainerDark = Color(0xFFEADDFF)
val SecondaryDark = Color(0xFFCCC2DC)
val OnSecondaryDark = Color(0xFF332D41)
val SecondaryContainerDark = Color(0xFF4A4458)
val OnSecondaryContainerDark = Color(0xFFE8DEF8)
val TertiaryDark = Color(0xFFEFB8C8)
val OnTertiaryDark = Color(0xFF492532)
val TertiaryContainerDark = Color(0xFF633B48)
val OnTertiaryContainerDark = Color(0xFFFFD8E4)
val BackgroundDark = Color(0xFF1C1B1F)
val SurfaceDark = Color(0xFF1C1B1F)
val SurfaceVariantDark = Color(0xFF49454F)
val OnSurfaceDark = Color(0xFFE6E1E5)
val OnSurfaceVariantDark = Color(0xFFCAC4D0)
val OutlineDark = Color(0xFF938F99)
val OutlineVariantDark = Color(0xFF49454F)
val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)
val SurfaceDimDark = Color(0xFF141218)
val SurfaceBrightDark = Color(0xFF3B383E)
val SurfaceContainerLowestDark = Color(0xFF0F0D13)
val SurfaceContainerLowDark = Color(0xFF211F26)
val SurfaceContainerDark = Color(0xFF25232A)
val SurfaceContainerHighDark = Color(0xFF2B292F)
val SurfaceContainerHighestDark = Color(0xFF36343B)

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
