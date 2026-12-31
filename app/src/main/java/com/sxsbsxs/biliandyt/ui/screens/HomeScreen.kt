package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.TransparentColor
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.components.EmptyState
import com.sxsbsxs.biliandyt.ui.components.StatusTone
import com.sxsbsxs.biliandyt.ui.components.StatusBadge
import com.sxsbsxs.biliandyt.ui.components.SectionCard
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.engine.LinkInputParser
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
    recentQueries: List<String> = emptyList(),
    clipboardDetectionEnabled: Boolean = true,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pasteFromClipboard = {
        val latest = runCatching { clipboard.getText()?.text }.getOrNull().orEmpty()
        if (latest.isBlank()) {
            Toast.makeText(context, "剪贴板没有可粘贴的文本", Toast.LENGTH_SHORT).show()
        } else {
            onUrlChange(latest)
        }
    }
    val clipboardText = remember(clipboardDetectionEnabled) {
        if (clipboardDetectionEnabled) {
            runCatching { clipboard.getText()?.text }.getOrNull().orEmpty()
        } else {
            ""
        }
    }
    val clipboardUrl = remember(clipboardText, url, clipboardDetectionEnabled) {
        if (!clipboardDetectionEnabled) null else clipboardText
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
    var submitting by remember { mutableStateOf(false) }
    LaunchedEffect(url) { submitting = false }
    val inputFeedback = when {
        submitting -> "正在提交解析"
        url.isBlank() -> "等待粘贴媒体链接"
        links.isEmpty() -> "未识别到有效链接"
        else -> "已识别 ${links.size} 条候选链接"
    }
    val inputTone = when {
        submitting -> StatusTone.INFO
        url.isBlank() -> StatusTone.NEUTRAL
        links.isEmpty() -> StatusTone.ERROR
        else -> StatusTone.SUCCESS
    }
    val recent = remember(recentTasks) { recentTasks.sortedByDescending { it.updatedAt }.take(6) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Dimens.d16, end = Dimens.d16, top = Dimens.d12, bottom = Dimens.d28),
            verticalArrangement = Arrangement.spacedBy(Dimens.d18)
        ) {
            item {
                SectionCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Dimens.d12)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(Dimens.d3)
                            ) {
                                Text("粘贴媒体链接", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "支持多条链接，也可以直接粘贴分享文本",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("链接状态", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.weight(1f))
                            StatusBadge(inputFeedback, inputTone)
                        }
                        TextField(
                            value = url,
                            onValueChange = onUrlChange,
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.d116),
                            placeholder = {
                                Text(
                                    "在这里粘贴视频或音频链接。支持多个链接、带文字的分享内容。",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            trailingIcon = {
                                if (url.isNotBlank()) {
                                    Box(
                                        modifier = Modifier.fillMaxHeight().width(Dimens.d48),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        IconButton(
                                            onClick = { onUrlChange("") },
                                            modifier = Modifier.size(Dimens.d48)
                                        ) {
                                            Icon(Icons.Outlined.Close, contentDescription = "清空输入")
                                        }
                                    }
                                }
                            },
                            minLines = 3,
                            maxLines = 5,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            shape = MaterialTheme.shapes.medium,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                focusedIndicatorColor = TransparentColor,
                                unfocusedIndicatorColor = TransparentColor,
                                disabledIndicatorColor = TransparentColor,
                                cursorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.d10),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { submitting = true; onAdd() },
                                enabled = links.isNotEmpty(),
                                modifier = Modifier.weight(1f).height(Dimens.buttonHeight),
                                shape = AppShapes.medium,
                                contentPadding = PaddingValues(horizontal = Dimens.d12)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(Dimens.d18))
                                Spacer(Modifier.width(Dimens.d8))
                                Text("解析链接")
                            }
                            OutlinedButton(
                                onClick = pasteFromClipboard,
                                modifier = Modifier.weight(1f).height(Dimens.buttonHeight),
                                shape = AppShapes.medium,
                                contentPadding = PaddingValues(horizontal = Dimens.d14)
                            ) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(Dimens.d18))
                                Spacer(Modifier.width(Dimens.d7))
                                Text("粘贴")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(
                                onClick = { importTextLauncher.launch(arrayOf("text/plain", "*/*")) },
                                modifier = Modifier.heightIn(min = Dimens.iconTouchTarget),
                                contentPadding = PaddingValues(horizontal = Dimens.d12)
                            ) {
                                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(Dimens.d18))
                                Spacer(Modifier.width(Dimens.d6))
                                Text("从文件导入")
                            }
                        }
                        if (clipboardUrl != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = Dimens.d12, vertical = Dimens.d8),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimens.d10)
                            ) {
                                Icon(
                                    Icons.Outlined.ContentPaste,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Dimens.d18)
                                )
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.d1)
                                ) {
                                    Text("剪贴板中有链接", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        hostOf(clipboardUrl),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = { onUrlChange(clipboardUrl) },
                                    modifier = Modifier.heightIn(min = Dimens.d48)
                                ) { Text("填入") }
                            }
                        }
                    }
                }
            }

            if (recentQueries.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.d10)) {
                        Text("最近输入", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                            items(recentQueries.take(8)) { query ->
                                Surface(onClick = { onUrlChange(query) },
                                    shape = AppShapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Text(query,
                                        modifier = Modifier.widthIn(max = Dimens.d220).padding(horizontal = Dimens.d12, vertical = Dimens.d10),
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
                        TextButton(onClick = onShowDownloads, contentPadding = PaddingValues(horizontal = Dimens.d8)) {
                            Text("查看全部")
                        }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.d10), contentPadding = PaddingValues(end = Dimens.d2)) {
                        items(recent, key = { it.id }) { task -> RecentMediaCard(task = task, onClick = onShowDownloads) }
                    }
                }
            } else if (url.isBlank()) {
                item {
                    Text("最近下载", style = MaterialTheme.typography.titleMedium)
                }
                item {
                    SectionCard {
                        EmptyState(
                            title = "暂无最近下载",
                            description = "完成的媒体会显示在这里，下载记录可随时查看。",
                            action = "查看下载",
                            onAction = onShowDownloads
                        )
                    }
                }
            }
        }
    }
}
