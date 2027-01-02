package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** App-wide corner radii: small controls, medium fields, large cards, hero surfaces. */
object AppRadii {
    val small = 12.dp
    val medium = 16.dp
    val large = 20.dp
    val hero = 28.dp
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppRadii.small),
    small = RoundedCornerShape(AppRadii.small),
    medium = RoundedCornerShape(AppRadii.medium),
    large = RoundedCornerShape(AppRadii.large),
    extraLarge = RoundedCornerShape(AppRadii.hero)
)

val PillShape = RoundedCornerShape(percent = 50)
