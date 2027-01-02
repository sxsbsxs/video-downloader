package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.components.TaskCard
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.Dimens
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
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import com.sxsbsxs.biliandyt.ui.theme.aurora
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.sxsbsxs.biliandyt.data.model.DownloadStatus
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.data.model.SourceType

@OptIn(ExperimentalMaterial3Api::class)

@Composable
internal fun DockAction(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.aurora
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(PillShape)
            .background(colors.glassFill)
            .border(1.dp, colors.glassBorder, PillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.d14, vertical = Dimens.d10),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary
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
    val colors = MaterialTheme.aurora
    val container by animateColorAsState(
        if (selected) colors.accent.copy(alpha = 0.15f) else colors.glassFill,
        label = "library-tab-bg"
    )
    val border by animateColorAsState(
        if (selected) colors.accent.copy(alpha = 0.42f) else colors.glassBorderSoft,
        label = "library-tab-border"
    )
    val content = if (selected) colors.accent else colors.textSecondary
    Row(
        modifier = Modifier
            .height(42.dp)
            .clip(PillShape)
            .background(container)
            .border(1.dp, border, PillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.d15),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.d7)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = content)
        Text(
            count.toString(),
            style = com.sxsbsxs.biliandyt.ui.theme.ProgressNumberStyle,
            color = content.copy(alpha = 0.78f)
        )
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
    val colors = MaterialTheme.aurora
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
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MediaThumbnail(
                    coverUrl = task.coverUrl,
                    title = task.title?.takeIf(String::isNotBlank) ?: task.sourceUrl,
                    size = Modifier.size(width = 76.dp, height = 58.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.success.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                "已完成",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.success,
                                maxLines = 1
                            )
                        }
                        Text(
                            sourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1
                        )
                    }
                    Text(
                        task.title?.takeIf(String::isNotBlank) ?: task.sourceUrl,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onClick() },
                        modifier = Modifier.size(44.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(PillShape)
                            .background(
                                if (canOpen) colors.accent.copy(alpha = 0.16f) else colors.glassFill
                            )
                            .border(
                                1.dp,
                                if (canOpen) colors.accent.copy(alpha = 0.42f) else colors.glassBorderSoft,
                                PillShape
                            )
                            .clickable(enabled = canOpen, onClick = onPlay),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AuroraIcons.Play,
                            contentDescription = "播放",
                            tint = if (canOpen) colors.accent else colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Spacer(Modifier.weight(1f))
                Text(
                    "详情",
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable(onClick = onDetails)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Box {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.glassFill)
                            .border(1.dp, colors.glassBorderSoft, CircleShape)
                            .clickable { menu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AuroraIcons.MoreFilled,
                            contentDescription = "更多操作",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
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
