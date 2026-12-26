package com.sxsbsxs.biliandyt.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sxsbsxs.biliandyt.data.model.DownloadStatus
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.engine.LinkInputParser
import com.sxsbsxs.biliandyt.engine.bilibili.BiliLinkParser
import com.sxsbsxs.biliandyt.ui.components.EditorialSectionHeader
import com.sxsbsxs.biliandyt.ui.components.InkActionButton
import com.sxsbsxs.biliandyt.ui.components.InkPanel
import com.sxsbsxs.biliandyt.ui.components.InkQuietButton
import com.sxsbsxs.biliandyt.ui.theme.LocalDownloadColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URI

@Composable
internal fun MediaThumbnail(
    coverUrl: String?,
    title: String,
    size: Modifier = Modifier
) {
    if (!coverUrl.isNullOrBlank()) {
        AsyncImage(
            model = coverUrl,
            contentDescription = title,
            modifier = size.clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = size
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun RecentMediaCard(task: DownloadTask, onClick: () -> Unit) {
    val statusColor = recentStatusColor(task.status)
    Surface(
        onClick = onClick,
        modifier = Modifier.width(236.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 1.dp
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(124.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                if (!task.coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = task.coverUrl,
                        contentDescription = task.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Download, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC1F1A1C),
                    contentColor = Color.White
                ) {
                    Row(
                        Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                        Text(
                            recentStatusText(task),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
            Column(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    task.title?.takeIf { it.isNotBlank() } ?: task.sourceUrl,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Text(
                    listOfNotNull(
                        task.uploader?.takeIf { it.isNotBlank() },
                        task.quality?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ").ifBlank { "本地任务" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
internal fun recentStatusColor(status: DownloadStatus) = when (status) {
    DownloadStatus.COMPLETED -> LocalDownloadColors.current.success
    DownloadStatus.FAILED -> LocalDownloadColors.current.error
    DownloadStatus.PAUSED, DownloadStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    else -> MaterialTheme.colorScheme.primary
}

internal fun hostOf(link: String): String = runCatching {
    URI(link).host?.removePrefix("www.") ?: link
}.getOrDefault(link)
