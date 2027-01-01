package com.sxsbsxs.biliandyt.ui.components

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
        shape = MaterialTheme.shapes.medium,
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
        shape = AppShapes.medium,
        border = BorderStroke(Dimens.d1, MaterialTheme.colorScheme.outlineVariant),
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
    val semantic = LocalDownloadColors.current
    val (statusContainer, statusContent) = when (task.status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.FETCHING_INFO ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        DownloadStatus.MERGING ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        DownloadStatus.FAILED ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        DownloadStatus.PAUSED -> semantic.warningContainer to semantic.warning
        DownloadStatus.COMPLETED -> semantic.successContainer to semantic.success
        else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    val progressColor = when (task.status) {
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
        DownloadStatus.PAUSED -> semantic.warning
        DownloadStatus.MERGING -> MaterialTheme.colorScheme.secondary
        DownloadStatus.COMPLETED -> semantic.success
        else -> MaterialTheme.colorScheme.primary
    }
    val isActive = task.status in setOf(
        DownloadStatus.FETCHING_INFO, DownloadStatus.DOWNLOADING, DownloadStatus.MERGING
    )
    val showProgress = isActive || task.status in setOf(DownloadStatus.PAUSED, DownloadStatus.QUEUED) ||
        task.progress > 0f
    val showBigPercentage = task.status in setOf(
        DownloadStatus.DOWNLOADING, DownloadStatus.MERGING,
        DownloadStatus.FETCHING_INFO, DownloadStatus.PAUSED
    ) || (task.totalBytes != null && task.totalBytes > 0L)
    val isIndeterminateProgress = task.status == DownloadStatus.FETCHING_INFO ||
        (task.progress <= 0f && task.status in setOf(DownloadStatus.QUEUED, DownloadStatus.MERGING))
    var menuExpanded by remember(task.id) { androidx.compose.runtime.mutableStateOf(false) }
    val formatLabel = task.format?.takeIf(String::isNotBlank)?.let { value ->
        if (value.startsWith("audio:")) "音频 · " + value.removePrefix("audio:") else value.uppercase()
    }
    val sourceLabel = when (task.sourceType) {
        SourceType.BILIBILI -> "Bilibili"
        SourceType.YOUTUBE -> "YouTube"
        SourceType.OTHER -> "网页媒体"
    }
    val animatedProgress by animateFloatAsState(
        targetValue = (task.progress / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280),
        label = "download-task-progress"
    )
    val metaLine = buildString {
        if (task.totalBytes != null && task.totalBytes > 0L) {
            append(formatBytes(task.downloadedBytes)); append(" / "); append(formatBytes(task.totalBytes))
        } else if (task.downloadedBytes > 0L) {
            append(formatBytes(task.downloadedBytes))
        }
        if (task.speed > 0L) {
            if (isNotEmpty()) append(" · ")
            append(formatBytes(task.speed)); append("/s")
            if (task.totalBytes != null && task.totalBytes > task.downloadedBytes) {
                append(" · 剩余 "); append(formatDuration((task.totalBytes - task.downloadedBytes) / task.speed))
            }
        }
        val tags = listOfNotNull(
            task.quality?.takeIf(String::isNotBlank),
            formatLabel,
            task.codec?.takeIf(String::isNotBlank),
            task.uploader?.takeIf(String::isNotBlank)
        )
        if (tags.isNotEmpty()) {
            if (isNotEmpty()) append(" · ")
            append(tags.joinToString(" · "))
        }
    }
    val compactSizeText = when {
        task.totalBytes != null && task.totalBytes > 0L -> formatBytes(task.totalBytes)
        task.downloadedBytes > 0L -> formatBytes(task.downloadedBytes)
        else -> null
    }
    val scheduleLabel = task.scheduledAt?.takeIf { task.status == DownloadStatus.QUEUED }?.let { scheduled ->
        "定时 " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(scheduled))
    }

    val isActiveActionStatus = task.status in setOf(
        DownloadStatus.DOWNLOADING, DownloadStatus.FETCHING_INFO, DownloadStatus.QUEUED
    )
    val otherQuickActions = listOfNotNull(
        onResume?.let { "继续" to it },
        onRetry?.let { "重试" to it },
        onCancel?.let { "取消" to it }
    )
    val menuExtraActions: List<Pair<String, () -> Unit>> = when {
        isActiveActionStatus -> buildList {
            if (onPause != null && onResume != null) add("继续" to onResume)
            if (onRetry != null) add("重试" to onRetry)
        }
        task.status == DownloadStatus.PAUSED -> buildList {
            if (onResume != null && onRetry != null) add("重试" to onRetry)
            if (onPause != null) add("暂停" to onPause)
        }
        task.status == DownloadStatus.FAILED -> buildList {
            if (onResume != null) add("继续" to onResume)
            if (onCancel != null) add("取消" to onCancel)
        }
        else -> buildList {
            addAll(otherQuickActions.drop(2))
            if (onPause != null) add("暂停" to onPause)
        }
    }
    val hasVisibleAction = when {
        isActiveActionStatus -> onPause != null || onResume != null || onCancel != null
        task.status == DownloadStatus.PAUSED -> onResume != null || onRetry != null || onCancel != null
        task.status == DownloadStatus.FAILED -> onRetry != null
        else -> otherQuickActions.isNotEmpty()
    }
    val hasMenuItems = onDetails != null || onViewLog != null || onDelete != null || menuExtraActions.isNotEmpty()

    TaskCard(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        selected = selected,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick ?: onDetails,
        onLongClick = onLongClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = MaterialTheme.shapes.small, color = statusContainer) {
                    Text(
                        statusText(task.status),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    sourceLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.weight(1f))
                if (showBigPercentage) {
                    Text(
                        "${task.progress.coerceIn(0f, 100f).toInt()}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                } else if (compactSizeText != null) {
                    Text(
                        compactSizeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onClick?.invoke() },
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Text(
                task.title?.takeIf(String::isNotBlank) ?: task.sourceUrl,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (showProgress) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    if (isIndeterminateProgress) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                            color = progressColor,
                            trackColor = trackColor
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(trackColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress)
                                    .fillMaxHeight()
                                    .background(progressColor)
                            )
                        }
                    }
                    if (task.status == DownloadStatus.MERGING) {
                        Text(
                            "正在合并音视频…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1
                        )
                    }
                }
            }
            if (metaLine.isNotEmpty()) {
                Text(
                    metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (scheduleLabel != null) {
                Text(
                    scheduleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (task.status == DownloadStatus.FAILED && !task.errorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        task.errorMessage.orEmpty(),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (hasVisibleAction || hasMenuItems) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        isActiveActionStatus -> {
                            if (onPause != null) {
                                FilledTonalButton(
                                    onClick = onPause,
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("暂停", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            } else if (onResume != null) {
                                FilledTonalButton(
                                    onClick = onResume,
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("继续", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                            if (onCancel != null) {
                                OutlinedButton(
                                    onClick = onCancel,
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Text("取消", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }
                        task.status == DownloadStatus.PAUSED -> {
                            if (onResume != null) {
                                Button(
                                    onClick = onResume,
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = Dimens.d0, pressedElevation = Dimens.d0),
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("继续", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            } else if (onRetry != null) {
                                FilledTonalButton(
                                    onClick = onRetry,
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("重试", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                            if (onCancel != null) {
                                OutlinedButton(
                                    onClick = onCancel,
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Text("取消", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }
                        task.status == DownloadStatus.FAILED -> {
                            if (onRetry != null) {
                                Button(
                                    onClick = onRetry,
                                    modifier = Modifier.heightIn(min = 40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = Dimens.d0, pressedElevation = Dimens.d0),
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("重试", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }
                        else -> {
                            otherQuickActions.take(2).forEach { (label, action) ->
                                if (label == "取消") {
                                    OutlinedButton(
                                        onClick = action,
                                        modifier = Modifier.heightIn(min = 40.dp),
                                        shape = MaterialTheme.shapes.medium,
                                        contentPadding = PaddingValues(horizontal = 14.dp)
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    }
                                } else {
                                    FilledTonalButton(
                                        onClick = action,
                                        modifier = Modifier.heightIn(min = 40.dp),
                                        shape = MaterialTheme.shapes.medium,
                                        contentPadding = PaddingValues(horizontal = 14.dp)
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    if (hasMenuItems) {
                        Spacer(Modifier.weight(1f))
                        DownloadQueueOverflowMenu(
                            expanded = menuExpanded,
                            onExpandedChange = { menuExpanded = it },
                            onDetails = onDetails,
                            onViewLog = onViewLog,
                            onDelete = onDelete,
                            extraActions = menuExtraActions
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
    Box {
        IconButton(
            onClick = { onExpandedChange(true) },
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Outlined.MoreVert, contentDescription = "更多操作")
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
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dimens.d1, MaterialTheme.colorScheme.outlineVariant),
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
        color = colors.errorContainer.copy(alpha = 0.72f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(Dimens.d1, colors.error.copy(alpha = 0.18f)),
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
