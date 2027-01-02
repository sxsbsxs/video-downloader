package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.sxsbsxs.biliandyt.ui.components.AuroraGlowIcon
import com.sxsbsxs.biliandyt.ui.components.AuroraRingProgress
import com.sxsbsxs.biliandyt.ui.components.GlassCard
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.aurora
import java.net.URI

data class RecentQueryItem(
    val value: String,
    val updatedAtMillis: Long
)

/** Compact glass chip for recent link input. */
@Composable
internal fun RecentQueryChip(
    item: RecentQueryItem,
    onReuse: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.aurora
    Row(
        modifier = Modifier
            .heightIn(42.dp)
            .clip(PillShape)
            .background(colors.glassFill)
            .border(1.dp, colors.glassBorderSoft, PillShape)
            .clickable(onClick = onReuse)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            AuroraIcons.Link,
            contentDescription = null,
            tint = colors.accent.copy(alpha = 0.85f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = item.value,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 168.dp)
        )
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                AuroraIcons.Close,
                contentDescription = "删除这条输入记录",
                tint = colors.textMuted,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

/** Backwards-compatible row wrapper used by older references. */
@Composable
internal fun RecentQueryCard(
    item: RecentQueryItem,
    onReuse: () -> Unit,
    onDelete: () -> Unit
) {
    RecentQueryChip(item = item, onReuse = onReuse, onDelete = onDelete)
}

@Composable
internal fun MediaThumbnail(coverUrl: String?, title: String, size: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    if (!coverUrl.isNullOrBlank()) {
        AsyncImage(
            model = coverUrl,
            contentDescription = title,
            modifier = size.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = size.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                AuroraIcons.Spark,
                contentDescription = null,
                tint = MaterialTheme.aurora.accent.copy(alpha = 0.72f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun RecentMediaCard(task: DownloadTask, onClick: () -> Unit) {
    val colors = MaterialTheme.aurora
    val displayTitle = task.title?.takeIf { it.isNotBlank() } ?: task.sourceUrl
    val inProgress = task.status in setOf(
        DownloadStatus.DOWNLOADING, DownloadStatus.MERGING,
        DownloadStatus.FETCHING_INFO, DownloadStatus.QUEUED,
        DownloadStatus.PENDING, DownloadStatus.READY, DownloadStatus.PAUSED
    )
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MediaThumbnail(
                coverUrl = task.coverUrl,
                title = displayTitle,
                size = Modifier.size(width = 76.dp, height = 58.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = recentStatusText(task),
                        style = MaterialTheme.typography.bodySmall,
                        color = recentStatusColor(task.status),
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier.size(3.dp).clip(CircleShape).background(colors.textMuted)
                    )
                    Text(
                        text = hostOf(task.sourceUrl),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            when (task.status) {
                DownloadStatus.COMPLETED -> {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.success.copy(alpha = 0.12f))
                            .border(1.dp, colors.success.copy(alpha = 0.28f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AuroraIcons.Check,
                            contentDescription = "已完成",
                            tint = colors.success,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                DownloadStatus.FAILED -> {
                    AuroraGlowIcon(
                        icon = AuroraIcons.Close,
                        contentDescription = "失败",
                        tint = colors.error,
                        size = 18.dp
                    )
                }
                DownloadStatus.FETCHING_INFO -> {
                    AuroraRingProgress(
                        progress = null,
                        size = 42.dp,
                        strokeWidth = 3.5.dp
                    )
                }
                else -> {
                    val determinate = task.status == DownloadStatus.DOWNLOADING ||
                        task.status == DownloadStatus.MERGING ||
                        task.status == DownloadStatus.PAUSED
                    AuroraRingProgress(
                        progress = if (determinate) (task.progress / 100f).coerceIn(0f, 1f) else null,
                        size = 42.dp,
                        strokeWidth = 3.5.dp,
                        label = if (determinate) "${task.progress.coerceIn(0f, 100f).toInt()}%" else null
                    )
                }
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
internal fun recentStatusColor(status: DownloadStatus): Color {
    val colors = MaterialTheme.aurora
    return when (status) {
        DownloadStatus.COMPLETED -> colors.success
        DownloadStatus.FAILED -> colors.error
        DownloadStatus.PAUSED, DownloadStatus.CANCELLED -> colors.textMuted
        else -> colors.accent
    }
}

internal fun hostOf(link: String): String = runCatching {
    URI(link).host?.removePrefix("www.") ?: link
}.getOrDefault(link)
