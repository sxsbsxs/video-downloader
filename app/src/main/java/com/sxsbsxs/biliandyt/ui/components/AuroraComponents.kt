package com.sxsbsxs.biliandyt.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sxsbsxs.biliandyt.ui.theme.AppRadii
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import com.sxsbsxs.biliandyt.ui.theme.EditorialEyebrowStyle
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.TransparentColor
import com.sxsbsxs.biliandyt.ui.theme.aurora

/** Full-screen deep-space canvas with restrained aurora light pools. */
@Composable
fun AuroraBackdrop(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.aurora
    Canvas(modifier.fillMaxSize()) {
        drawRect(color = colors.background)
        val w = size.width
        val h = size.height
        val topGlowCenter = Offset(w * 0.18f, h * 0.02f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.ambientCyan, colors.ambientCyan.copy(alpha = 0f)),
                center = topGlowCenter,
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = topGlowCenter
        )
        val violetCenter = Offset(w * 0.98f, h * 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.ambientViolet, colors.ambientViolet.copy(alpha = 0f)),
                center = violetCenter,
                radius = w * 0.7f
            ),
            radius = w * 0.7f,
            center = violetCenter
        )
        val bottomCenter = Offset(w * 0.5f, h * 1.02f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.ambientCyan.copy(alpha = colors.ambientCyan.alpha * 0.45f), Color.Transparent),
                center = bottomCenter,
                radius = w * 0.9f
            ),
            radius = w * 0.9f,
            center = bottomCenter
        )
    }
}

/** Frosted aurora card with a hairline gradient border and optional selected glow. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(AppRadii.large),
    selected: Boolean = false,
    glow: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.aurora
    val borderBrush = if (selected || glow) {
        Brush.linearGradient(
            listOf(
                colors.accent.copy(alpha = 0.75f),
                colors.accent.copy(alpha = 0.25f),
                colors.accentViolet.copy(alpha = 0.45f)
            )
        )
    } else {
        colors.cardBorderGradient
    }
    val base = Modifier
        .then(
            if (selected || glow) {
                Modifier.shadow(
                    elevation = 18.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = colors.accent.copy(alpha = 0.30f),
                    spotColor = colors.accent.copy(alpha = 0.22f)
                )
            } else Modifier
        )
        .clip(shape)
        .background(colors.surfaceLow.copy(alpha = if (colors.isDark) 0.88f else 0.92f))
        .background(colors.glassFill)
        .border(1.dp, borderBrush, shape)
        .then(
            if (onClick != null || onLongClick != null) {
                Modifier.combinedAuroraClick(onClick, onLongClick)
            } else Modifier
        )
    Box(modifier = base, content = content)
}

private fun Modifier.combinedAuroraClick(
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?
): Modifier = this.then(
    Modifier.clickable(
        interactionSource = MutableInteractionSource(),
        indication = null,
        onClick = { onClick?.invoke() }
    )
)

@Composable
fun AuroraEyebrow(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text = text,
        modifier = modifier,
        style = EditorialEyebrowStyle,
        color = color ?: MaterialTheme.aurora.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun AuroraPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null
) {
    val colors = MaterialTheme.aurora
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "aurora-primary-scale"
    )
    val active = enabled && !loading
    val shape = PillShape
    val backgroundBrush = if (active) {
        colors.primaryGradient
    } else {
        Brush.linearGradient(listOf(colors.glassFillStrong, colors.glassFill))
    }
    val contentColor = if (active) MaterialTheme.colorScheme.onPrimary else colors.textMuted
    Box(
        modifier = modifier
            .heightIn(min = 54.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(
                if (active) Modifier.shadow(
                    elevation = 14.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = colors.accent.copy(alpha = 0.45f),
                    spotColor = colors.accent.copy(alpha = 0.35f)
                ) else Modifier
            )
            .clip(shape)
            .background(backgroundBrush)
            .then(
                if (!active) Modifier.border(1.dp, colors.glassBorder, shape) else Modifier
            )
            .clickable(
                enabled = active,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
                Spacer(Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = if (loading) "处理中…" else text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuroraSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.aurora
    val shape = PillShape
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(colors.glassFill)
            .border(1.dp, colors.glassBorder, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (enabled) colors.accent else colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Canvas ring progress: aurora gradient arc, soft outer glow, optional center label.
 * Pass progress == null for an indeterminate rotating arc.
 */
@Composable
fun AuroraRingProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    strokeWidth: Dp = 5.dp,
    label: String? = null,
    accent: Color? = null,
    trackColor: Color? = null
) {
    val colors = MaterialTheme.aurora
    val target = (progress ?: 0f).coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "aurora-ring-progress"
    )
    val rotation by rememberInfiniteTransition(label = "aurora-ring-spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora-ring-rotation"
    )
    val ringAccent = accent ?: colors.accent
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor ?: colors.glassBorder,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (progress == null) {
                val start = rotation - 90f
                drawArc(
                    color = ringAccent.copy(alpha = 0.22f),
                    startAngle = start,
                    sweepAngle = 108f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke + 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = colors.ringGradient,
                    startAngle = start,
                    sweepAngle = 108f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            } else if (animated > 0f) {
                val sweep = 360f * animated
                drawArc(
                    color = ringAccent.copy(alpha = 0.20f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke + 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ringAccent, colors.accentBlue, colors.accentSecondary, ringAccent),
                        center = Offset(this.size.width / 2f, this.size.height / 2f)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = when {
                        size >= 88.dp -> 18.sp
                        size >= 60.dp -> 13.sp
                        else -> 10.sp
                    },
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AuroraGlowDot(
    color: Color = MaterialTheme.aurora.accent,
    size: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.aurora
    Box(modifier.size(size * 2.4f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(color = color.copy(alpha = 0.18f), radius = this.size.minDimension / 2f)
            drawCircle(color = color, radius = this.size.minDimension / 4.2f)
        }
    }
}

@Composable
fun AuroraIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    size: Dp = 38.dp,
    tint: Color? = null
) {
    val colors = MaterialTheme.aurora
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.glassFill)
            .border(1.dp, if (selected) colors.accent.copy(alpha = 0.36f) else colors.glassBorderSoft, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: if (selected) colors.accent else colors.textSecondary,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun AuroraGlowIcon(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Box(modifier.size(size * 1.5f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tint.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(this.size.width / 2f, this.size.height / 2f),
                    radius = this.size.minDimension / 2f
                ),
                radius = this.size.minDimension / 2f
            )
        }
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
fun AuroraSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.aurora.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (action != null) action()
    }
}

@Composable
fun AuroraEmptyState(
    title: String,
    description: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    primaryAction: Boolean = false,
    icon: ImageVector = AuroraIcons.Spark
) {
    val colors = MaterialTheme.aurora
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 34.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f
                )
            }
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(18.dp))
                    .background(colors.glassFillStrong)
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(28.dp))
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!description.isNullOrBlank()) {
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(2.dp))
            if (primaryAction) {
                AuroraPrimaryButton(
                    text = action,
                    onClick = onAction,
                    modifier = Modifier.widthIn(min = 180.dp),
                    icon = AuroraIcons.Downloads
                )
            } else {
                AuroraSecondaryButton(text = action, onClick = onAction)
            }
        }
    }
}

/** Circular frosted icon button used for compact workspace tools. */
@Composable
fun AuroraRoundIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    tint: Color? = null,
    badge: Int = 0,
    enabled: Boolean = true,
    selected: Boolean = false
) {
    val colors = MaterialTheme.aurora
    val resolvedTint = when {
        !enabled -> colors.textMuted.copy(alpha = 0.5f)
        selected -> colors.accent
        else -> tint ?: colors.textSecondary
    }
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(PillShape)
                .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.glassFill)
                .border(
                    1.dp,
                    if (selected) colors.accent.copy(alpha = 0.40f) else colors.glassBorderSoft,
                    PillShape
                )
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = resolvedTint,
                modifier = Modifier.size(size * 0.43f)
            )
        }
        if (badge > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .heightIn(min = 16.dp)
                    .clip(PillShape)
                    .background(colors.accent)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    badge.coerceAtMost(99).toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1
                )
            }
        }
    }
}
