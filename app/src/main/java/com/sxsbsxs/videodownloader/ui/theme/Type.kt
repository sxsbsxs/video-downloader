package com.sxsbsxs.videodownloader.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val InterfaceSans = FontFamily.SansSerif
private val DisplayWeight = FontWeight.Bold
private val TitleWeight = FontWeight.SemiBold
private val BodyWeight = FontWeight.Normal
private val LabelWeight = FontWeight.Medium

/** The only app typography scale. Screens should choose semantic Material roles. */
val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = DisplayWeight, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = DisplayWeight, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.3).sp),
    displaySmall = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 24.sp, lineHeight = 32.sp),
    headlineLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 24.sp, lineHeight = 32.sp),
    headlineMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 22.sp, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = InterfaceSans, fontWeight = LabelWeight, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = BodyWeight, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = BodyWeight, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = InterfaceSans, fontWeight = BodyWeight, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = LabelWeight, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = InterfaceSans, fontWeight = LabelWeight, fontSize = 11.sp, lineHeight = 16.sp)
)

val EditorialEyebrowStyle = AppTypography.labelSmall.copy(letterSpacing = 0.8.sp)
val ProgressNumberStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum"
)
