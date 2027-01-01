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
import androidx.compose.ui.text.style.TextOverflow
import com.sxsbsxs.biliandyt.ui.theme.AppRadii
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.theme.LocalDownloadColors
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.Spacing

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
        shape = AppShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = borderColor?.let { BorderStroke(Dimens.d1, it) }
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
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else containerColor,
        label = "shared-task-card"
    )
    Surface(
        modifier = modifier.then(
            if (onClick != null || onLongClick != null) {
                Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
            } else Modifier
        ),
        shape = AppShapes.large,
        color = background,
        border = if (selected) BorderStroke(Dimens.d1, MaterialTheme.colorScheme.primary) else null,
        tonalElevation = Dimens.d0
    ) {
        content()
    }
}

data class AppNavigationItem(val key: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface, scrolledContainerColor = MaterialTheme.colorScheme.surface),
    modifier: Modifier = Modifier
) {
    TopAppBar(title = title, navigationIcon = navigationIcon, actions = actions, colors = colors, modifier = modifier)
}


@Composable
fun BottomNavBar(
    items: List<AppNavigationItem>,
    selectedKey: String,
    pendingCounts: Map<String, Int> = emptyMap(),
    bottomInset: androidx.compose.ui.unit.Dp,
    onSelect: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = Dimens.d3,
        shadowElevation = Dimens.d0
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .padding(top = Spacing.tight, bottom = bottomInset + Spacing.tight)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.tight),
                horizontalArrangement = Arrangement.spacedBy(Spacing.tight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.key == selectedKey
                    val indicatorColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else TransparentColor,
                        label = "navigation-indicator-background"
                    )
                    val iconTint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    val labelColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    Surface(
                        onClick = { onSelect(item.key) },
                        modifier = Modifier.weight(1f).heightIn(min = Dimens.d56),
                        shape = MaterialTheme.shapes.medium,
                        color = TransparentColor
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                modifier = Modifier.width(Dimens.d64).height(32.dp),
                                shape = PillShape,
                                color = indicatorColor
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    val count = pendingCounts[item.key] ?: 0
                                    if (count > 0) {
                                        BadgedBox(badge = {
                                            Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                                Text(count.coerceAtMost(99).toString())
                                            }
                                        }) {
                                            Icon(item.icon, contentDescription = null, tint = iconTint)
                                        }
                                    } else {
                                        Icon(item.icon, contentDescription = null, tint = iconTint)
                                    }
                                }
                            }
                            Text(
                                item.label,
                                modifier = Modifier.padding(top = Dimens.d2),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                                ),
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
