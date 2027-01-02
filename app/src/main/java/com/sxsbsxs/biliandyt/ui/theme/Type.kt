package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val InterfaceSans = FontFamily.SansSerif
private val DisplayWeight = FontWeight.SemiBold
private val TitleWeight = FontWeight.SemiBold
private val BodyWeight = FontWeight.Normal
private val LabelWeight = FontWeight.Medium

/** The only app typography scale. Slightly lighter weights and open tracking for an editorial feel. */
val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = DisplayWeight, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    displayMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = DisplayWeight, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp),
    displaySmall = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.2).sp),
    headlineLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.2).sp),
    headlineMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 20.sp, lineHeight = 28.sp, letterSpacing = (-0.1).sp),
    titleLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 20.sp, lineHeight = 28.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = TitleWeight, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = InterfaceSans, fontWeight = LabelWeight, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = BodyWeight, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.1.sp),
    bodyMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = BodyWeight, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodySmall = TextStyle(fontFamily = InterfaceSans, fontWeight = BodyWeight, fontSize = 12.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    labelLarge = TextStyle(fontFamily = InterfaceSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontFamily = InterfaceSans, fontWeight = LabelWeight, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontFamily = InterfaceSans, fontWeight = LabelWeight, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp)
)

val EditorialEyebrowStyle = AppTypography.labelSmall.copy(letterSpacing = 1.2.sp)
val ProgressNumberStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum"
)
