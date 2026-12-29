package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.MediaOverlayText
import com.sxsbsxs.biliandyt.ui.theme.MediaOverlay
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.sxsbsxs.biliandyt.data.model.DownloadStatus
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.data.model.SourceType
import com.sxsbsxs.biliandyt.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)

@Composable
internal fun DockAction(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = Dimens.d48),
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = Dimens.d14, vertical = Dimens.d10),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun LibraryTabPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        label = "library-tab-bg"
    )
    val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        modifier = Modifier.height(Dimens.d48),
        shape = PillShape,
        color = container,
        contentColor = content
    ) {
        Row(
            Modifier.padding(horizontal = Dimens.d15),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.d7)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.78f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CompletedBannerCard(
    task: DownloadTask,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onExternal: () -> Unit,
    onManage: () -> Unit,
    onLog: () -> Unit
) {
    var menu by remember(task.id) { mutableStateOf(false) }
    val canOpen = !task.outputPath.isNullOrBlank()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(Dimens.d2, MaterialTheme.colorScheme.primary) else null
    ) {
        Box(
            Modifier.fillMaxWidth().height(Dimens.d156)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            if (!task.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = task.coverUrl, contentDescription = task.title,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                )
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(MediaOverlay.copy(alpha = 0.55f), MediaOverlay.copy(alpha = 0.2f), MediaOverlay.copy(alpha = 0.78f))
                    )
                )
            )
            Text(
                task.title?.takeIf(String::isNotBlank) ?: task.sourceUrl,
                modifier = Modifier.align(Alignment.TopStart).padding(start = Dimens.d14, top = Dimens.d12, end = Dimens.d46),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MediaOverlayText, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Box(Modifier.align(Alignment.TopEnd).padding(Dimens.d4)) {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(Dimens.d48)) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "更多操作", tint = MediaOverlayText)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("任务详情") }, onClick = { menu = false; onDetails() })
                    DropdownMenuItem(text = { Text("下载日志") }, onClick = { menu = false; onLog() })
                    if (canOpen) {
                        DropdownMenuItem(text = { Text("外部播放") }, onClick = { menu = false; onExternal() })
                        DropdownMenuItem(text = { Text("分享文件") }, onClick = { menu = false; onShare() })
                    }
                    DropdownMenuItem(text = { Text("文件管理") }, onClick = { menu = false; onManage() })
                }
            }
            Column(
                Modifier.align(Alignment.BottomStart).padding(horizontal = Dimens.d14, vertical = Dimens.d12),
                verticalArrangement = Arrangement.spacedBy(Dimens.d3)
            ) {
                val sourceLabel = when (task.sourceType) {
                    SourceType.BILIBILI -> "Bilibili"
                    SourceType.YOUTUBE -> "YouTube"
                    SourceType.OTHER -> "网页媒体"
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d6)) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MediaOverlay.copy(alpha = 0.28f)
                    ) {
                        Text(
                            sourceLabel,
                            modifier = Modifier.padding(horizontal = Dimens.d8, vertical = Dimens.d3),
                            style = MaterialTheme.typography.labelSmall,
                            color = MediaOverlayText
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MediaOverlayText.copy(alpha = 0.18f)
                    ) {
                        Text(
                            "已完成",
                            modifier = Modifier.padding(horizontal = Dimens.d8, vertical = Dimens.d3),
                            style = MaterialTheme.typography.labelSmall,
                            color = MediaOverlayText
                        )
                    }
                }
                Text(
                    listOfNotNull(task.uploader?.takeIf(String::isNotBlank), task.quality).joinToString("  ·  ")
                        .ifBlank { task.format.orEmpty() },
                    style = MaterialTheme.typography.labelMedium, color = MediaOverlayText.copy(alpha = 0.92f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    detailTime(task.completedAt ?: task.updatedAt),
                    style = MaterialTheme.typography.labelSmall, color = MediaOverlayText.copy(alpha = 0.78f)
                )
            }
            if (canOpen) {
                Surface(
                    onClick = onPlay,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(Dimens.d12).size(Dimens.d48)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "播放",
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
            if (selectionMode) {
                Checkbox(
                    checked = selected, onCheckedChange = null,
                    modifier = Modifier.align(Alignment.Center).size(Dimens.d30)
                )
            }
        }
    }
}

@Composable
internal fun TaskDetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.d3)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectionContainer { Text(value, style = MaterialTheme.typography.bodyMedium) }
    }
}

internal fun detailTime(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))

internal fun detailStatusLabel(status: DownloadStatus): String = when (status) {
    DownloadStatus.PENDING -> "等待处理"
    DownloadStatus.FETCHING_INFO -> "正在解析"
    DownloadStatus.READY -> "已就绪"
    DownloadStatus.QUEUED -> "队列中"
    DownloadStatus.DOWNLOADING -> "下载中"
    DownloadStatus.PAUSED -> "已暂停"
    DownloadStatus.MERGING -> "正在封装"
    DownloadStatus.COMPLETED -> "已完成"
    DownloadStatus.FAILED -> "下载失败"
    DownloadStatus.CANCELLED -> "已取消"
}

internal fun detailBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
