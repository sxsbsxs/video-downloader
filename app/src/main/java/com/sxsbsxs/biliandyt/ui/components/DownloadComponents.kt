package com.sxsbsxs.biliandyt.ui.components

import com.sxsbsxs.biliandyt.ui.screens.MediaThumbnail
import com.sxsbsxs.biliandyt.ui.theme.TransparentColor
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sxsbsxs.biliandyt.data.model.DownloadStatus
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.data.model.EngineType
import com.sxsbsxs.biliandyt.data.model.SourceType
import com.sxsbsxs.biliandyt.ui.theme.LocalDownloadColors
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import com.sxsbsxs.biliandyt.ui.theme.aurora
import com.sxsbsxs.biliandyt.ui.theme.ProgressNumberStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ActionButtonState { DEFAULT, PRESSED, DISABLED, LOADING, FOCUSED }

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: (@Composable () -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "primary-button-scale"
    )
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        interactionSource = interaction,
        modifier = modifier.height(Dimens.d48).graphicsLayer { scaleX = scale; scaleY = scale },
        shape = PillShape,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = Dimens.d0, pressedElevation = Dimens.d0, disabledElevation = Dimens.d0
        ),
        contentPadding = PaddingValues(horizontal = Dimens.d24),
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .10f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .38f)
        )
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(Dimens.d17), strokeWidth = Dimens.d2)
            Spacer(Modifier.width(Dimens.d8))
        } else if (icon != null) {
            icon()
            Spacer(Modifier.width(Dimens.d8))
        }
        Text(if (loading) "处理中…" else text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(Dimens.d48),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = Dimens.d18),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .38f)
        )
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun TonalButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(Dimens.d48),
        enabled = enabled,
        shape = AppShapes.medium,
        contentPadding = PaddingValues(horizontal = Dimens.d18)
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.height(Dimens.d48),
        enabled = enabled,
        shape = AppShapes.medium,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = Dimens.d0, pressedElevation = Dimens.d0),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun AppTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(onClick, modifier.heightIn(min = Dimens.d48), enabled = enabled) { Text(text) }
}

@Composable
fun AppIconButton(
    symbol: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val icon = when (symbol) {
        "Ⅱ" -> Icons.Outlined.Pause
        "▶" -> Icons.Outlined.PlayArrow
        "↻" -> Icons.Outlined.Refresh
        "⋯" -> Icons.Outlined.MoreVert
        "‹" -> Icons.AutoMirrored.Outlined.ArrowBack
        else -> null
    }
    IconButton(
        onClick,
        modifier.size(Dimens.d48)
            .semantics { contentDescription = description }
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        } else {
            Text(symbol, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun AppFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick,
        modifier = modifier.size(Dimens.d56),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = Dimens.d4, pressedElevation = Dimens.d2)
    ) { Icon(Icons.Outlined.Add, contentDescription = "添加") }
}

@Composable
fun QualityChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(label, maxLines = 1) },
        modifier = modifier.heightIn(min = Dimens.d48),
        shape = PillShape,
        border = if (selected) BorderStroke(Dimens.d1, MaterialTheme.colorScheme.primary) else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}

@Composable
fun FormatSelectCard(
    title: String,
    subtitle: String,
    detail: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "format-card-color"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.large,
        color = container,
        border = BorderStroke(if (selected) Dimens.d1_5 else Dimens.d1,
            if (selected) MaterialTheme.colorScheme.primary else TransparentColor)
    ) {
        Row(
            Modifier.padding(Dimens.d14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.d12)
        ) {
            RadioButton(selected, onClick = onClick, enabled = enabled)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d3)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!enabled) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        "需登录",
                        modifier = Modifier.padding(horizontal = Dimens.d8, vertical = Dimens.d4),
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalDownloadColors.current.warning
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressBarWithMeta(
    progress: Float,
    meta: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.d6)) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(Dimens.d6).clip(PillShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(meta, style = ProgressNumberStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DownloadQueueItem(
    task: DownloadTask,
    onPause: (() -> Unit)? = null,
    onResume: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDetails: (() -> Unit)? = null,
    onViewLog: (() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val aurora = MaterialTheme.aurora
    val displayTitle = task.title?.takeIf(String::isNotBlank) ?: task.sourceUrl
    val isIndeterminate = task.status == DownloadStatus.FETCHING_INFO ||
        (task.progress <= 0f && task.status in setOf(DownloadStatus.QUEUED, DownloadStatus.MERGING))
    val showProgress = task.status in setOf(
        DownloadStatus.FETCHING_INFO, DownloadStatus.DOWNLOADING,
        DownloadStatus.MERGING, DownloadStatus.PAUSED, DownloadStatus.QUEUED
    )
    val animatedProgress by animateFloatAsState(
        targetValue = (task.progress / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280),
        label = "queue-item-progress"
    )

    val statusColor = when (task.status) {
        DownloadStatus.FAILED -> aurora.error
        DownloadStatus.DOWNLOADING, DownloadStatus.MERGING, DownloadStatus.FETCHING_INFO -> aurora.accent
        else -> aurora.textSecondary
    }
    val statusLine = buildString {
        when (task.status) {
            DownloadStatus.DOWNLOADING, DownloadStatus.MERGING, DownloadStatus.FETCHING_INFO -> {
                append(statusText(task.status))
                if (task.progress > 0f) append(" ").append(task.progress.toInt()).append('%')
            }
            DownloadStatus.PAUSED -> {
                append("已暂停 · ").append(task.progress.coerceIn(0f, 100f).toInt()).append('%')
            }
            DownloadStatus.QUEUED -> append(statusText(task.status))
            DownloadStatus.COMPLETED -> append("已完成")
            DownloadStatus.FAILED -> append("下载失败，点详情查看原因")
            else -> append(statusText(task.status))
        }
        if (task.status != DownloadStatus.FETCHING_INFO) {
            if (task.totalBytes != null && task.totalBytes > 0L) {
                append(" · ").append(formatBytes(task.downloadedBytes)).append('/').append(formatBytes(task.totalBytes))
            } else if (task.downloadedBytes > 0L) {
                append(" · ").append(formatBytes(task.downloadedBytes))
            }
            if (task.speed > 0L && task.status == DownloadStatus.DOWNLOADING) {
                append(" · ").append(formatBytes(task.speed)).append("/s")
            }
        }
    }

    val primaryAction: Triple<androidx.compose.ui.graphics.vector.ImageVector, String, () -> Unit>? = when (task.status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.FETCHING_INFO, DownloadStatus.QUEUED ->
            onPause?.let { Triple(AuroraIcons.Pause, "暂停", it) }
        DownloadStatus.PAUSED ->
            onResume?.let { Triple(AuroraIcons.Play, "继续", it) }
        DownloadStatus.FAILED, DownloadStatus.CANCELLED ->
            onRetry?.let { Triple(Icons.Outlined.Refresh, "重试", it) }
        else -> null
    }
    val primaryLabel = primaryAction?.second
    val menuExtraActions = buildList {
        if (onPause != null && primaryLabel != "暂停") add("暂停" to onPause)
        if (onResume != null && primaryLabel != "继续") add("继续" to onResume)
        if (onRetry != null && primaryLabel != "重试") add("重试" to onRetry)
        if (onCancel != null) add("取消" to onCancel)
    }
    var menuExpanded by remember(task.id) { androidx.compose.runtime.mutableStateOf(false) }
    val showMenu = onDetails != null || onViewLog != null || onDelete != null ||
        menuExtraActions.isNotEmpty() || onCancel != null

    TaskCard(
        modifier = Modifier.fillMaxWidth(),
        selected = selected,
        onClick = onClick ?: onDetails,
        onLongClick = onLongClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MediaThumbnail(
                    coverUrl = task.coverUrl,
                    title = displayTitle,
                    size = Modifier.size(width = 84.dp, height = 60.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = aurora.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onClick?.invoke() },
                        modifier = Modifier.size(44.dp)
                    )
                } else if (showProgress) {
                    AuroraRingProgress(
                        progress = if (isIndeterminate) null else animatedProgress,
                        size = 52.dp,
                        strokeWidth = 5.dp,
                        label = if (isIndeterminate) null else "${task.progress.coerceIn(0f, 100f).toInt()}%",
                        accent = if (task.status == DownloadStatus.PAUSED) aurora.textMuted else aurora.accent
                    )
                }
            }
            if (!selectionMode && (primaryAction != null || showMenu || onCancel != null)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Spacer(Modifier.weight(1f))
                    if (primaryAction != null) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(PillShape)
                                .background(aurora.accent.copy(alpha = 0.12f))
                                .border(1.dp, aurora.accent.copy(alpha = 0.32f), PillShape)
                                .clickable(onClick = primaryAction.third)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                primaryAction.first,
                                contentDescription = primaryAction.second,
                                tint = aurora.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                primaryAction.second,
                                style = MaterialTheme.typography.labelMedium,
                                color = aurora.accent
                            )
                        }
                    }
                    if (showMenu || onCancel != null) {
                        DownloadQueueOverflowMenu(
                            expanded = menuExpanded,
                            onExpandedChange = { menuExpanded = it },
                            onDetails = onDetails,
                            onViewLog = onViewLog,
                            onDelete = onDelete,
                            extraActions = if (onCancel != null && menuExtraActions.none { it.first == "取消" }) {
                                menuExtraActions + ("取消" to onCancel)
                            } else menuExtraActions
                        )
                    }
                }
            }
            footer?.invoke(this)
        }
    }
}

@Composable
private fun DownloadQueueOverflowMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onDetails: (() -> Unit)?,
    onViewLog: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    extraActions: List<Pair<String, () -> Unit>>
) {
    val colors = MaterialTheme.aurora
    Box {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.glassFill)
                .border(1.dp, colors.glassBorderSoft, CircleShape)
                .clickable { onExpandedChange(true) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                AuroraIcons.MoreFilled,
                contentDescription = "更多操作",
                tint = colors.textSecondary,
                modifier = Modifier.size(17.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            if (onDetails != null) {
                DropdownMenuItem(
                    text = { Text("详情") },
                    onClick = {
                        onExpandedChange(false)
                        onDetails()
                    }
                )
            }
            if (onViewLog != null) {
                DropdownMenuItem(
                    text = { Text("查看日志") },
                    onClick = {
                        onExpandedChange(false)
                        onViewLog()
                    }
                )
            }
            extraActions.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onExpandedChange(false)
                        action()
                    }
                )
            }
            if (onDelete != null) {
                DropdownMenuItem(
                    text = { Text("删除记录", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        onExpandedChange(false)
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
fun LoginBanner(
    title: String,
    description: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick
    ) {
        Row(
            Modifier.padding(Dimens.d14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.d12)
        ) {
            Surface(
                modifier = Modifier.size(Dimens.d40),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.AccountCircle, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(Dimens.d22)
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun ErrorBanner(message: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val colors = LocalDownloadColors.current
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(Dimens.d12), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(Dimens.d22))
            Spacer(Modifier.width(Dimens.d10))
            Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
            if (action != null && onAction != null) AppTextButton(action, onAction)
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    description: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    primaryAction: Boolean = false
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = Dimens.d30, horizontal = Dimens.d24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.d10)
    ) {
        Surface(
            modifier = Modifier.size(Dimens.d76),
            shape = AppShapes.large,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.Download, contentDescription = null,
                    modifier = Modifier.size(Dimens.d30), tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (!description.isNullOrBlank()) {
            Text(
                description, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(Dimens.d2))
            if (primaryAction) {
                PrimaryButton(action, onAction, modifier = Modifier.widthIn(min = Dimens.d176))
            } else {
                SecondaryButton(action, onAction)
            }
        }
    }
}

@Composable
fun SkeletonItem(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = .10f, targetValue = .22f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "skeleton-alpha"
    )
    Row(
        modifier.fillMaxWidth().height(Dimens.d84).padding(Dimens.d12),
        horizontalArrangement = Arrangement.spacedBy(Dimens.d12)
    ) {
        Box(
            Modifier.size(Dimens.d84, Dimens.d56).alpha(alpha)
                .background(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.shapes.medium)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d9)) {
            Box(
                Modifier.fillMaxWidth(.72f).height(Dimens.d14).alpha(alpha)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.shapes.small)
            )
            Box(
                Modifier.fillMaxWidth(.42f).height(Dimens.d10).alpha(alpha)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.shapes.small)
            )
        }
    }
}

private fun statusText(status: DownloadStatus) = when (status) {
    DownloadStatus.PENDING -> "等待处理"
    DownloadStatus.FETCHING_INFO -> "正在解析"
    DownloadStatus.READY -> "已就绪"
    DownloadStatus.QUEUED -> "队列中"
    DownloadStatus.DOWNLOADING -> "下载中"
    DownloadStatus.PAUSED -> "已暂停"
    DownloadStatus.MERGING -> "正在合并"
    DownloadStatus.COMPLETED -> "已完成"
    DownloadStatus.FAILED -> "下载失败"
    DownloadStatus.CANCELLED -> "已取消"
}

private fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val remainder = safe % 60
    return if (hours > 0L) "%d:%02d:%02d".format(hours, minutes, remainder)
    else "%d:%02d".format(minutes, remainder)
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "${"%.1f".format(bytes / (1L shl 30).toDouble())} GB"
    bytes >= 1L shl 20 -> "${"%.1f".format(bytes / (1L shl 20).toDouble())} MB"
    bytes >= 1L shl 10 -> "${"%.1f".format(bytes / (1L shl 10).toDouble())} KB"
    else -> "$bytes B"
}

@Preview(showBackground = true)
@Composable
private fun EmptyStatePreview() {
    MaterialTheme { EmptyState("暂无下载任务", "粘贴视频链接开始下载。", "返回首页", {}) }
}

@Preview(showBackground = true)
@Composable
private fun PrimaryButtonPreview() {
    MaterialTheme { PrimaryButton("解析链接", {}) }
}

@Preview(showBackground = true)
@Composable
private fun QueueItemPreview() {
    val sample = DownloadTask(
        id = "preview", sourceUrl = "https://example.com/video", normalizedUrl = "https://example.com/video",
        title = "示例视频：高画质下载与音视频封装", sourceType = SourceType.BILIBILI,
        engineType = EngineType.BILIBILI_NATIVE, status = DownloadStatus.DOWNLOADING,
        progress = 45f, downloadedBytes = 22000000, totalBytes = 48000000, createdAt = 0L, updatedAt = 0L
    )
    MaterialTheme { DownloadQueueItem(sample, onPause = {}) }
}
