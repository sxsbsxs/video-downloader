package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Three app-wide corner radii: small for controls, medium for fields, large for cards. */
object AppRadii {
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppRadii.small),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(AppRadii.medium),
    large = RoundedCornerShape(AppRadii.large),
    extraLarge = RoundedCornerShape(28.dp)
)

val PillShape = RoundedCornerShape(percent = 50)
