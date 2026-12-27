package com.sxsbsxs.biliandyt.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.AudioFile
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
        modifier = modifier.height(56.dp).graphicsLayer { scaleX = scale; scaleY = scale },
        shape = RoundedCornerShape(18.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp, pressedElevation = 0.dp, disabledElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 24.dp),
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .10f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = .38f)
        )
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(17.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            icon()
            Spacer(Modifier.width(8.dp))
        }
        Text(if (loading) "处理中…" else text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        contentPadding = PaddingValues(horizontal = 18.dp),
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
        modifier = modifier.height(48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 18.dp)
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun DangerButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun AppTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(onClick, modifier.heightIn(min = 40.dp), enabled = enabled) { Text(text) }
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
        "‹" -> Icons.Outlined.ArrowBack
        else -> null
    }
    IconButton(
        onClick,
        modifier.size(if (compact) 40.dp else 48.dp)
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
        modifier = modifier.size(56.dp),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp, pressedElevation = 2.dp)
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
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(999.dp),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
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
        shape = RoundedCornerShape(22.dp),
        color = container,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RadioButton(selected, onClick = onClick, enabled = enabled)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!enabled) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        "需登录",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(meta, style = ProgressNumberStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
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
    val isAudio = task.format?.startsWith("audio:", ignoreCase = true) == true
    val isActive = task.status in setOf(
        DownloadStatus.FETCHING_INFO, DownloadStatus.DOWNLOADING, DownloadStatus.MERGING
    )
    val progressMeta = buildString {
        if (task.totalBytes != null && task.totalBytes > 0L) {
            append(formatBytes(task.downloadedBytes))
            append(" / ")
            append(formatBytes(task.totalBytes))
        } else if (task.downloadedBytes > 0L) {
            append(formatBytes(task.downloadedBytes))
        }
        if (task.speed > 0L) {
            if (isNotEmpty()) append(" at ")
            append(formatBytes(task.speed))
            append("/s")
        }
        if (task.totalBytes != null && task.speed > 0L && task.totalBytes > task.downloadedBytes) {
            append(" · ETA ")
            append(formatDuration((task.totalBytes - task.downloadedBytes) / task.speed))
        }
    }
    val progressColor = when (task.status) {
        DownloadStatus.FAILED -> semantic.error
        DownloadStatus.PAUSED -> semantic.warning
        DownloadStatus.MERGING -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    var menuExpanded by remember(task.id) { androidx.compose.runtime.mutableStateOf(false) }
    val title = task.title?.takeIf(String::isNotBlank) ?: task.fileName ?: task.sourceUrl
    val meta = listOfNotNull(
        task.uploader?.takeIf(String::isNotBlank),
        task.quality?.takeIf(String::isNotBlank),
        task.format?.takeIf(String::isNotBlank)?.let {
            if (it.startsWith("audio:")) it.removePrefix("audio:").uppercase() else it.uppercase()
        }
    ).joinToString(" · ")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = { onClick?.invoke() },
                        onLongClick = onLongClick
                    )
                } else Modifier
            ),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 176.dp)) {
                if (!task.coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = task.coverUrl,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isAudio) Icons.Outlined.AudioFile else Icons.Outlined.VideoFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.42f),
                                Color.Black.copy(alpha = 0.16f),
                                Color.Black.copy(alpha = 0.82f)
                            )
                        )
                    )
                )

                Row(
                    Modifier.align(Alignment.TopStart).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.58f)
                    ) {
                        Icon(
                            if (isAudio) Icons.Outlined.AudioFile else Icons.Outlined.VideoFile,
                            contentDescription = if (isAudio) "音频任务" else "视频任务",
                            tint = Color.White,
                            modifier = Modifier.padding(7.dp).size(17.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.Black.copy(alpha = 0.58f)
                    ) {
                        Text(
                            statusText(task.status),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                Row(
                    Modifier.align(Alignment.TopEnd).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!task.quality.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = Color.Black.copy(alpha = 0.62f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.62f))
                        ) {
                            Text(
                                task.quality!!.uppercase(),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "更多任务操作", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (onDetails != null) DropdownMenuItem(
                                text = { Text("任务详情") },
                                onClick = { menuExpanded = false; onDetails() }
                            )
                            if (onPause != null) DropdownMenuItem(
                                text = { Text("暂停") },
                                leadingIcon = { Icon(Icons.Outlined.Pause, contentDescription = null) },
                                onClick = { menuExpanded = false; onPause() }
                            )
                            if (onResume != null) DropdownMenuItem(
                                text = { Text("继续") },
                                leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                                onClick = { menuExpanded = false; onResume() }
                            )
                            if (onRetry != null) DropdownMenuItem(
                                text = { Text("重试") },
                                leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                                onClick = { menuExpanded = false; onRetry() }
                            )
                            if (onViewLog != null) DropdownMenuItem(
                                text = { Text("下载日志") },
                                onClick = { menuExpanded = false; onViewLog() }
                            )
                            if (onDelete != null) DropdownMenuItem(
                                text = { Text("删除任务") },
                                onClick = { menuExpanded = false; onDelete() }
                            )
                            if (onCancel != null) DropdownMenuItem(
                                text = { Text("取消任务") },
                                onClick = { menuExpanded = false; onCancel() }
                            )
                        }
                    }
                }

                Column(
                    Modifier.align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 76.dp, bottom = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (meta.isNotBlank()) {
                        Text(
                            meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isActive || task.progress > 0f) {
                        Text(
                            when {
                                task.status == DownloadStatus.MERGING -> "正在合并媒体"
                                progressMeta.isNotBlank() -> "[download] ${task.progress.toInt()}% · $progressMeta"
                                else -> "${task.progress.toInt()}%"
                            },
                            style = ProgressNumberStyle,
                            color = Color.White.copy(alpha = 0.94f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { (task.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(999.dp)),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.3f)
                        )
                    } else if (!task.errorMessage.isNullOrBlank()) {
                        Text(
                            task.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onCancel != null || onRetry != null || onResume != null || onPause != null) {
                    Surface(
                        onClick = {
                            when {
                                onCancel != null -> onCancel()
                                onRetry != null -> onRetry()
                                onResume != null -> onResume()
                                else -> onPause?.invoke()
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 13.dp).size(52.dp),
                        shape = RoundedCornerShape(15.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        contentColor = Color.White
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                onCancel != null -> Icon(Icons.Outlined.Close, contentDescription = "取消任务", modifier = Modifier.size(28.dp))
                                onRetry != null -> Icon(Icons.Outlined.Refresh, contentDescription = "重试", modifier = Modifier.size(27.dp))
                                onResume != null -> Icon(Icons.Outlined.PlayArrow, contentDescription = "继续", modifier = Modifier.size(27.dp))
                                else -> Icon(Icons.Outlined.Pause, contentDescription = "暂停", modifier = Modifier.size(25.dp))
                            }
                        }
                    }
                }
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onClick?.invoke() },
                        modifier = Modifier.align(Alignment.Center).size(36.dp)
                    )
                }
            }
        }
        if (!task.errorMessage.isNullOrBlank() && task.status == DownloadStatus.FAILED) {
            Surface(
                color = semantic.errorContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    task.errorMessage.orEmpty(),
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                    color = semantic.error,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        footer?.invoke(this)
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.AccountCircle, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(message, Modifier.weight(1f), color = colors.error, style = MaterialTheme.typography.bodySmall)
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
        Modifier.fillMaxWidth().padding(vertical = 30.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.size(76.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.Download, contentDescription = null,
                    modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        if (!description.isNullOrBlank()) {
            Text(
                description, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(2.dp))
            if (primaryAction) {
                PrimaryButton(action, onAction, modifier = Modifier.widthIn(min = 176.dp))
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
        modifier.fillMaxWidth().height(84.dp).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(84.dp, 56.dp).alpha(alpha)
                .background(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.shapes.medium)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                Modifier.fillMaxWidth(.72f).height(14.dp).alpha(alpha)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.shapes.small)
            )
            Box(
                Modifier.fillMaxWidth(.42f).height(10.dp).alpha(alpha)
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
