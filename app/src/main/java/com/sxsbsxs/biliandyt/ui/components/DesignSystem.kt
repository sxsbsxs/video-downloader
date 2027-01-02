package com.sxsbsxs.biliandyt.ui.components

import com.sxsbsxs.biliandyt.ui.theme.TransparentColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.sxsbsxs.biliandyt.ui.theme.AppRadii
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.theme.LocalDownloadColors
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.Spacing
import com.sxsbsxs.biliandyt.ui.theme.aurora

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    supportingText: String? = null,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimens.cardPadding),
            verticalArrangement = Arrangement.spacedBy(Spacing.regular)
        ) {
            if (!title.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (!supportingText.isNullOrBlank()) {
                        Text(supportingText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            content()
        }
    }
}

enum class StatusTone { SUCCESS, WARNING, ERROR, INFO, NEUTRAL }

@Composable
fun StatusBadge(label: String, tone: StatusTone = StatusTone.NEUTRAL) {
    val semantic = LocalDownloadColors.current
    val pair = when (tone) {
        StatusTone.SUCCESS -> semantic.successContainer to semantic.success
        StatusTone.WARNING -> semantic.warningContainer to semantic.warning
        StatusTone.ERROR -> semantic.errorContainer to semantic.error
        StatusTone.INFO -> semantic.infoContainer to semantic.info
        StatusTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = PillShape, color = pair.first) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = pair.second,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val background by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else containerColor,
        label = "shared-task-card"
    )
    Surface(
        modifier = modifier.then(
            if (onClick != null || onLongClick != null) {
                Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
            } else Modifier
        ),
        shape = MaterialTheme.shapes.medium,
        color = background,
        tonalElevation = Dimens.d0
    ) {
        content()
    }
}

data class AppNavigationItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent
    ),
    modifier: Modifier = Modifier
) {
    TopAppBar(title = title, navigationIcon = navigationIcon, actions = actions, colors = colors, modifier = modifier)
}

/** Floating frosted-glass dock with custom aurora icons and restrained selected glow. */
@Composable
fun BottomNavBar(
    items: List<AppNavigationItem>,
    selectedKey: String,
    pendingCounts: Map<String, Int> = emptyMap(),
    bottomInset: androidx.compose.ui.unit.Dp,
    onSelect: (String) -> Unit
) {
    val colors = MaterialTheme.aurora
    val dockShape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier.fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = bottomInset + 12.dp, top = 6.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = dockShape,
                    clip = false,
                    ambientColor = colors.accent.copy(alpha = 0.16f),
                    spotColor = colors.accent.copy(alpha = 0.12f)
                )
                .clip(dockShape)
                .background(colors.backgroundAlt.copy(alpha = 0.92f))
                .background(colors.glassFill)
                .border(1.dp, colors.cardBorderGradient, dockShape)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.key == selectedKey
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) colors.accent else colors.textMuted,
                        label = "dock-icon-tint"
                    )
                    val surfaceTint by animateColorAsState(
                        targetValue = if (selected) colors.accent.copy(alpha = 0.12f) else TransparentColor,
                        label = "dock-icon-surface"
                    )
                    val iconScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (selected) 1.06f else 1f,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                        ),
                        label = "dock-icon-scale"
                    )
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onSelect(item.key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(surfaceTint),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                    if (selected) {
                                        drawCircle(
                                            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                                colors = listOf(
                                                    colors.accent.copy(alpha = 0.22f),
                                                    Color.Transparent
                                                ),
                                                center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f),
                                                radius = size.minDimension * 0.72f
                                            ),
                                            radius = size.minDimension * 0.72f
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                val count = pendingCounts[item.key] ?: 0
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 1.dp, end = 2.dp)
                                            .heightIn(min = 15.dp)
                                            .clip(PillShape)
                                            .background(colors.accent)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = count.coerceAtMost(99).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                item.label,
                                modifier = Modifier.padding(top = 1.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (selected) colors.accent else colors.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
