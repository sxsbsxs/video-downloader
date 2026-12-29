package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.components.TaskCard
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.components.StatusTone
import com.sxsbsxs.biliandyt.ui.components.StatusBadge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sxsbsxs.biliandyt.data.model.DownloadStatus
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.ui.theme.LocalDownloadColors
import java.net.URI

@Composable
internal fun MediaThumbnail(coverUrl: String?, title: String, size: Modifier = Modifier) {
    if (!coverUrl.isNullOrBlank()) {
        AsyncImage(model = coverUrl, contentDescription = title,
            modifier = size.clip(AppShapes.medium).background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop)
    } else {
        Box(modifier = size.clip(AppShapes.medium).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Download, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Dimens.d22))
        }
    }
}

@Composable
internal fun RecentMediaCard(task: DownloadTask, onClick: () -> Unit) {
    TaskCard(
        modifier = Modifier.width(Dimens.d268),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick
    ) {
        Row(modifier = Modifier.padding(Dimens.d12), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.d12)) {
            MediaThumbnail(task.coverUrl, task.title ?: task.sourceUrl, Modifier.size(Dimens.d84, Dimens.d62))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d5)) {
                Text(task.title?.takeIf { it.isNotBlank() } ?: task.sourceUrl,
                    style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(listOfNotNull(task.uploader?.takeIf { it.isNotBlank() },
                    task.quality?.takeIf { it.isNotBlank() }).joinToString(" · ").ifBlank { "本地任务" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                StatusBadge(
                    recentStatusText(task),
                    when (task.status) {
                        DownloadStatus.COMPLETED -> StatusTone.SUCCESS
                        DownloadStatus.FAILED -> StatusTone.ERROR
                        DownloadStatus.PAUSED, DownloadStatus.CANCELLED -> StatusTone.WARNING
                        else -> StatusTone.INFO
                    }
                )
            }
        }
    }
}

internal fun recentStatusText(task: DownloadTask): String = when (task.status) {
    DownloadStatus.COMPLETED -> "已完成"
    DownloadStatus.DOWNLOADING -> "${task.progress.toInt()}%"
    DownloadStatus.MERGING -> "封装 ${task.progress.toInt()}%"
    DownloadStatus.FETCHING_INFO -> "解析中"
    DownloadStatus.QUEUED -> "队列中"
    DownloadStatus.PENDING, DownloadStatus.READY -> "等待中"
    DownloadStatus.PAUSED -> "已暂停"
    DownloadStatus.FAILED -> "失败"
    DownloadStatus.CANCELLED -> "已取消"
}

@Composable
internal fun recentStatusColor(status: DownloadStatus): Color = when (status) {
    DownloadStatus.COMPLETED -> LocalDownloadColors.current.success
    DownloadStatus.FAILED -> LocalDownloadColors.current.error
    DownloadStatus.PAUSED, DownloadStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    else -> MaterialTheme.colorScheme.primary
}

internal fun hostOf(link: String): String = runCatching {
    URI(link).host?.removePrefix("www.") ?: link
}.getOrDefault(link)
