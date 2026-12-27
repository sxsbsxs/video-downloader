package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sxsbsxs.biliandyt.data.model.DownloadTask

@Composable
fun CompletedScreen(
    tasks: List<DownloadTask>,
    onOpen: (DownloadTask) -> Unit,
    onShare: (DownloadTask) -> Unit,
    onDeleteFile: (String) -> Unit,
    onRemoveRecord: (String) -> Unit,
    onGoHome: () -> Unit = {}
) {
    var filter by remember { mutableStateOf("全部") }
    var query by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("time") }
    var sortMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }

    val visible = remember(tasks, filter, query, sortBy) {
        tasks.asSequence()
            .filter { task ->
                val isAudio = task.format?.startsWith("audio:", ignoreCase = true) == true
                when (filter) {
                    "音频" -> isAudio
                    "视频" -> !isAudio
                    else -> true
                } && (query.isBlank() || listOfNotNull(task.title, task.uploader, task.sourceUrl)
                    .any { it.contains(query.trim(), ignoreCase = true) })
            }
            .let { sequence ->
                when (sortBy) {
                    "title" -> sequence.sortedBy { (it.title ?: it.fileName ?: it.sourceUrl).lowercase() }
                    else -> sequence.sortedByDescending { it.completedAt ?: it.updatedAt }
                }
            }
            .toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "下载",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = {
                    searchExpanded = !searchExpanded
                    if (!searchExpanded) query = ""
                }) {
                    Icon(Icons.Outlined.Search, contentDescription = "搜索媒体")
                }
                Box {
                    IconButton(onClick = { sortMenu = true }) {
                        Icon(Icons.Outlined.Sort, contentDescription = "排序")
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (sortBy == "time") "最近下载 ✓" else "最近下载") },
                            onClick = { sortBy = "time"; sortMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text(if (sortBy == "title") "名称 ✓" else "名称") },
                            onClick = { sortBy = "title"; sortMenu = false }
                        )
                    }
                }
                Box {
                    IconButton(onClick = { moreMenu = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "更多媒体操作")
                    }
                    DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("清除筛选") },
                            leadingIcon = { Icon(Icons.Outlined.FilterList, contentDescription = null) },
                            onClick = {
                                filter = "全部"
                                query = ""
                                searchExpanded = false
                                sortBy = "time"
                                moreMenu = false
                            }
                        )
                    }
                }
            }
        }
        if (searchExpanded || query.isNotBlank()) {
            item {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    singleLine = true,
                    placeholder = { Text("搜索已下载媒体") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "清除搜索")
                            }
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedIndicatorColor = MaterialTheme.colorScheme.outline,
                        unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant,
                        disabledIndicatorColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = { sortMenu = true },
                    label = { Text(if (sortBy == "time") "排序 · 最近" else "排序 · 名称") },
                    leadingIcon = { Icon(Icons.Outlined.Sort, contentDescription = null, modifier = Modifier.size(17.dp)) },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(38.dp)
                )
                listOf("全部", "音频", "视频").forEach { label ->
                    FilterChip(
                        selected = filter == label,
                        onClick = { filter = label },
                        label = { Text(label) },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(38.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = null
                    )
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillParentMaxHeight(0.62f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.VideoFile,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            if (query.isBlank()) "还没有下载文件" else "没有找到匹配的文件",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            if (query.isBlank()) "下载完成的媒体会显示在这里。" else "试试其他标题、作者或来源关键词。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (query.isBlank()) {
                            TextButton(onClick = onGoHome) { Text("去粘贴链接") }
                        }
                    }
                }
            }
        } else {
            items(visible, key = { it.id }) { task ->
                LibraryMediaCard(
                    task = task,
                    onOpen = { onOpen(task) },
                    onShare = { onShare(task) },
                    onDeleteFile = { onDeleteFile(task.id) },
                    onRemoveRecord = { onRemoveRecord(task.id) }
                )
            }
        }
    }
}

@Composable
private fun LibraryMediaCard(
    task: DownloadTask,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDeleteFile: () -> Unit,
    onRemoveRecord: () -> Unit
) {
    var menuExpanded by remember(task.id) { mutableStateOf(false) }
    val audio = task.format?.startsWith("audio:", ignoreCase = true) == true
    val source = task.uploader?.takeIf(String::isNotBlank)
        ?: runCatching { java.net.URI(task.sourceUrl).host?.removePrefix("www.") }.getOrNull().orEmpty()

    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().height(164.dp),
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Box(Modifier.fillMaxSize()) {
            if (!task.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = task.coverUrl,
                    contentDescription = task.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (audio) Icons.Outlined.AudioFile else Icons.Outlined.VideoFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.46f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.76f)
                        )
                    )
                )
            )
            Text(
                task.title?.takeIf(String::isNotBlank) ?: task.fileName ?: task.sourceUrl,
                modifier = Modifier.align(Alignment.TopStart).fillMaxWidth(0.84f)
                    .padding(start = 14.dp, top = 13.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "更多操作", tint = Color.White)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("播放") },
                        leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                        onClick = { menuExpanded = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text("分享文件") },
                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                        onClick = { menuExpanded = false; onShare() }
                    )
                    DropdownMenuItem(
                        text = { Text("删除媒体文件") },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        onClick = { menuExpanded = false; onDeleteFile() }
                    )
                    DropdownMenuItem(
                        text = { Text("仅移除记录") },
                        onClick = { menuExpanded = false; onRemoveRecord() }
                    )
                }
            }
            Row(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        listOfNotNull(source.takeIf(String::isNotBlank), task.quality, task.format)
                            .joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        detailTime(task.completedAt ?: task.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
                IconButton(
                    onClick = onOpen,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        Icons.Outlined.PlayArrow,
                        contentDescription = "播放",
                        tint = Color.White,
                        modifier = Modifier.size(27.dp)
                    )
                }
            }
        }
    }
}
