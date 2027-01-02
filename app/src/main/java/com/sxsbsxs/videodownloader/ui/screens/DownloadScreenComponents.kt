package com.sxsbsxs.videodownloader.ui.screens

import com.sxsbsxs.videodownloader.ui.components.TaskCard
import com.sxsbsxs.videodownloader.ui.theme.PillShape
import com.sxsbsxs.videodownloader.ui.theme.Dimens
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.sxsbsxs.videodownloader.data.model.DownloadStatus
import com.sxsbsxs.videodownloader.data.model.DownloadTask
import com.sxsbsxs.videodownloader.data.model.SourceType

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
    val sourceLabel = when (task.sourceType) {
        SourceType.BILIBILI -> "Bilibili"
        SourceType.YOUTUBE -> "YouTube"
        SourceType.OTHER -> "网页媒体"
    }
    val sizeText = task.totalBytes?.takeIf { it > 0L }?.let(::detailBytes)
    val metaLine = listOfNotNull(
        sizeText,
        task.quality?.takeIf(String::isNotBlank),
        task.uploader?.takeIf(String::isNotBlank),
        detailTime(task.completedAt ?: task.updatedAt)
    ).joinToString(" · ")
    TaskCard(
        modifier = Modifier.fillMaxWidth(),
        selected = selected,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        "已完成",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        sourceLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.weight(1f))
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onClick() },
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
            Text(
                metaLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPlay,
                    enabled = canOpen,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("播放", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onDetails,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Text("详情", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "更多操作")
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
