package com.sxsbsxs.videodownloader.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Three app-wide corner radii: small for controls, medium for fields, large for cards. */
object AppRadii {
    val small = 12.dp
    val medium = 16.dp
    val large = 16.dp
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppRadii.small),
    small = RoundedCornerShape(AppRadii.small),
    medium = RoundedCornerShape(AppRadii.medium),
    large = RoundedCornerShape(AppRadii.large),
    extraLarge = RoundedCornerShape(28.dp)
)

val PillShape = RoundedCornerShape(percent = 50)
