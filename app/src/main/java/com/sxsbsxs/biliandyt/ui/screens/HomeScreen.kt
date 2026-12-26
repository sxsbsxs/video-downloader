package com.sxsbsxs.biliandyt.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.engine.LinkInputParser
import com.sxsbsxs.biliandyt.engine.bilibili.BiliLinkParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    url: String,
    onUrlChange: (String) -> Unit,
    onAdd: () -> Unit,
    recentTasks: List<DownloadTask>,
    onShowDownloads: () -> Unit,
    quickDownload: Boolean = false,
    onQuickDownloadChange: (Boolean) -> Unit = {},
    recentQueries: List<String> = emptyList(),
    onQuickVideo: (String) -> Unit = {},
    onQuickAudio: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenMore: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }

    val pasteFromClipboard = {
        val latest = runCatching { clipboard.getText()?.text }.getOrNull().orEmpty()
        if (latest.isBlank()) {
            Toast.makeText(context, "剪贴板没有可粘贴的文本", Toast.LENGTH_SHORT).show()
        } else {
            onUrlChange(latest)
        }
    }
    val clipboardText = remember { runCatching { clipboard.getText()?.text }.getOrNull().orEmpty() }
    val checkClipboardPref = remember {
        context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE)
            .getBoolean("check_clipboard", true)
    }
    val clipboardUrl = remember(clipboardText, url, checkClipboardPref) {
        if (!checkClipboardPref) null else clipboardText
            .takeIf { it.isNotBlank() && it.trim() != url.trim() }
            ?.let { text -> runCatching { LinkInputParser.extractUrls(text).firstOrNull() }.getOrNull() }
    }
    val importTextLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText().take(200_000)
                        }
                    }.getOrNull()
                }
                if (!text.isNullOrBlank()) onUrlChange(text)
            }
        }
    }

    val links = remember(url) { runCatching { LinkInputParser.extractUrls(url) }.getOrDefault(emptyList()) }
    val singleLink = links.singleOrNull()
    val singleIsBili = remember(singleLink) {
        singleLink != null && runCatching { BiliLinkParser.isBilibiliUrl(singleLink) }.getOrDefault(false)
    }
    val recent = remember(recentTasks) { recentTasks.sortedByDescending { it.updatedAt }.take(6) }
    val matchedTask = remember(singleLink, recentTasks) {
        singleLink?.let { link ->
            recentTasks.firstOrNull { it.sourceUrl == link || it.normalizedUrl == link }
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = "设置")
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("新建下载", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "粘贴链接、导入文本，或从其他应用分享",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "更多工具")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(if (quickDownload) "关闭快速下载" else "快速下载（跳过格式确认）") },
                                onClick = {
                                    menuExpanded = false
                                    onQuickDownloadChange(!quickDownload)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("更多工具") },
                                onClick = {
                                    menuExpanded = false
                                    onOpenMore()
                                }
                            )
                            if (url.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("清空输入") },
                                    onClick = {
                                        menuExpanded = false
                                        onUrlChange("")
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("链接或文本", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.weight(1f))
                            if (links.isNotEmpty()) {
                                Text(
                                    if (links.size == 1) "已识别 1 条" else "已识别 ${links.size} 条",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = url,
                                onValueChange = onUrlChange,
                                modifier = Modifier.weight(1f).heightIn(min = 82.dp, max = 126.dp),
                                placeholder = { Text("粘贴一个或多个媒体链接…") },
                                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                                trailingIcon = {
                                    if (url.isNotBlank()) {
                                        IconButton(onClick = { onUrlChange("") }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "清空输入")
                                        }
                                    }
                                },
                                minLines = 2,
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                shape = RoundedCornerShape(16.dp),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    cursorColor = MaterialTheme.colorScheme.primary
                                )
                            )
                            FilledTonalButton(
                                onClick = onAdd,
                                enabled = url.isNotBlank(),
                                modifier = Modifier.width(82.dp).heightIn(min = 82.dp),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null)
                                    Text("解析", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = pasteFromClipboard,
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("粘贴")
                            }
                            OutlinedButton(
                                onClick = { importTextLauncher.launch(arrayOf("text/plain", "*/*")) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("导入文本")
                            }
                        }
                        if (clipboardUrl != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentPaste, contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text("剪贴板中有链接", style = MaterialTheme.typography.labelLarge)
                                        Text(hostOf(clipboardUrl), style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    TextButton(onClick = { onUrlChange(clipboardUrl) }) { Text("填入") }
                                }
                            }
                        }
                    }
                }
            }

            if (singleLink != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MediaThumbnail(
                                    coverUrl = matchedTask?.coverUrl,
                                    title = matchedTask?.title ?: singleLink,
                                    size = Modifier.size(88.dp, 62.dp)
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(matchedTask?.title?.takeIf { it.isNotBlank() } ?: "媒体链接已识别",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(listOfNotNull(matchedTask?.uploader?.takeIf { it.isNotBlank() }, hostOf(singleLink)).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onQuickVideo(singleLink) },
                                    modifier = Modifier.weight(1f).height(42.dp), shape = RoundedCornerShape(13.dp)) {
                                    Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text("视频格式")
                                }
                                if (!singleIsBili) {
                                    OutlinedButton(onClick = { onQuickAudio(singleLink) },
                                        modifier = Modifier.weight(1f).height(42.dp), shape = RoundedCornerShape(13.dp)) {
                                        Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Text("仅音频")
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (links.size > 1) {
                item {
                    Text("已检测到 ${links.size} 条链接，解析后可逐项选择格式。",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary)
                }
            }

            if (recentQueries.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("最近输入", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentQueries.take(8)) { query ->
                                Surface(onClick = { onUrlChange(query) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Text(query,
                                        modifier = Modifier.widthIn(max = 220.dp).padding(horizontal = 12.dp, vertical = 10.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            if (recent.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("最近下载", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onShowDownloads, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("查看全部")
                        }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 2.dp)) {
                        items(recent, key = { it.id }) { task -> RecentMediaCard(task = task, onClick = onShowDownloads) }
                    }
                }
            } else if (url.isBlank()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Outlined.Download, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("准备好下载媒体", style = MaterialTheme.typography.titleSmall)
                                Text("支持多个链接批量解析，也可以通过系统分享菜单直接发送到这里。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
