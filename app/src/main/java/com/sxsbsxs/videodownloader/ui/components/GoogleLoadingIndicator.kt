package com.sxsbsxs.videodownloader.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 谷歌 Material 3 Expressive 形变加载指示器：四色平滑过渡 + 圆角花瓣连续形变 + 旋转。
 */
@Composable
fun GoogleLoadingIndicator(modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val transition = rememberInfiniteTransition(label = "googleMorph")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "rot"
    )
    val morph by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "morph"
    )
    val colorPos by transition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "color"
    )
    val palette = listOf(
        Color(0xFF4285F4), // 谷歌蓝
        Color(0xFFEA4335), // 谷歌红
        Color(0xFFFBBC04), // 谷歌黄
        Color(0xFF34A853), // 谷歌绿
        Color(0xFF4285F4)
    )
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val baseRadius = this.size.minDimension * 0.30f
        val amp = 0.06f + 0.18f * morph
        val lobes = 2f + morph * 2f // 花瓣波数在 2 与 4 之间连续形变
        val phase = rotation * 0.017453292f * 2f
        val path = Path()
        val steps = 180
        for (i in 0..steps) {
            val angle = i.toFloat() / steps * (2f * Math.PI.toFloat())
            val r = baseRadius * (1f + amp * cos(lobes * angle + phase) + 0.04f * sin(3f * angle - phase))
            val x = cx + (r * cos(angle))
            val y = cy + (r * sin(angle))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        val idx = colorPos.toInt().coerceIn(0, 3)
        val frac = (colorPos - idx).coerceIn(0f, 1f)
        val start = palette[idx]
        val end = palette[idx + 1]
        val color = Color(
            red = start.red + (end.red - start.red) * frac,
            green = start.green + (end.green - start.green) * frac,
            blue = start.blue + (end.blue - start.blue) * frac,
            alpha = 1f
        )
        rotate(degrees = rotation, pivot = Offset(cx, cy)) {
            drawPath(path = path, color = color)
        }
    }
}
