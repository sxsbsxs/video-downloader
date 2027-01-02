package com.sxsbsxs.biliandyt.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.engine.LinkInputParser
import com.sxsbsxs.biliandyt.ui.components.AuroraEmptyState
import com.sxsbsxs.biliandyt.ui.components.AuroraEyebrow
import com.sxsbsxs.biliandyt.ui.components.AuroraGlowDot
import com.sxsbsxs.biliandyt.ui.components.AuroraPrimaryButton
import com.sxsbsxs.biliandyt.ui.components.AuroraSecondaryButton
import com.sxsbsxs.biliandyt.ui.components.GlassCard
import com.sxsbsxs.biliandyt.ui.components.StatusTone
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.TransparentColor
import com.sxsbsxs.biliandyt.ui.theme.aurora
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
    recentQueries: List<RecentQueryItem> = emptyList(),
    onDeleteRecentQuery: (String) -> Unit = {},
    clipboardDetectionEnabled: Boolean = true,
    quickDownload: Boolean = false,
    onToggleQuickDownload: () -> Unit = {},
    onClearInput: () -> Unit = {}
) {
    val colors = MaterialTheme.aurora
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var optionsExpanded by remember { mutableStateOf(false) }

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
    val toneColor = when (inputTone) {
        StatusTone.ERROR -> colors.error
        StatusTone.SUCCESS -> colors.success
        StatusTone.INFO -> colors.accent
        else -> colors.textMuted
    }
    val recent = remember(recentTasks) { recentTasks.sortedByDescending { it.updatedAt }.take(6) }
    val visibleQueries = remember(recentQueries, url) {
        recentQueries.filter { it.value.trim() != url.trim() }.take(8)
    }

    val nowCal = java.util.Calendar.getInstance()
    val dayFmt = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.getDefault())
    val todayKey = dayFmt.format(nowCal.time)
    nowCal.add(java.util.Calendar.DAY_OF_YEAR, -1)
    val yesterdayKey = dayFmt.format(nowCal.time)
    val groupedRecent = remember(recent) {
        val map = linkedMapOf<String, MutableList<DownloadTask>>()
        recent.forEach { item ->
            val key = dayFmt.format(java.util.Date(item.updatedAt))
            val label = if (key == todayKey) "今天" else if (key == yesterdayKey) "昨天" else "更早"
            map.getOrPut(label) { mutableListOf() }.add(item)
        }
        map.toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1) Hero — quiet, atmospheric entry workspace
        item(key = "hero") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuroraEyebrow("AURORA WORKSPACE", color = colors.accent.copy(alpha = 0.82f))
                    Text(
                        text = "把喜欢的媒体，\n安静地收进来。",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 33.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        color = colors.textPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AuroraGlowDot(color = colors.accent, size = 6.dp)
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = if (quickDownload) "快速下载已开启 · 跳过格式确认" else "解析后选择画质与格式",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.glassFill)
                            .border(1.dp, colors.glassBorder, CircleShape)
                            .clickable { optionsExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.MoreVert,
                            contentDescription = "首页选项",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = optionsExpanded,
                        onDismissRequest = { optionsExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (quickDownload) "关闭快速下载" else "快速下载（跳过格式确认）") },
                            onClick = {
                                optionsExpanded = false
                                onToggleQuickDownload()
                            }
                        )
                        if (url.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text("清空输入") },
                                onClick = {
                                    optionsExpanded = false
                                    onClearInput()
                                }
                            )
                        }
                    }
                }
            }
        }

        // 2) Link input — glass workspace card
        item(key = "input") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                glow = url.isNotBlank() && links.isNotEmpty()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextField(
                        value = url,
                        onValueChange = onUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text(
                                "粘贴视频或音频链接",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                AuroraIcons.Link,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(21.dp)
                            )
                        },
                        trailingIcon = {
                            val action = if (url.isNotBlank()) {
                                { onUrlChange("") } to "清空链接"
                            } else {
                                { pasteFromClipboard() } to "粘贴剪贴板链接"
                            }
                            Box(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colors.glassFillStrong)
                                    .border(1.dp, colors.glassBorderSoft, CircleShape)
                                    .clickable(onClick = action.first),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (url.isNotBlank()) AuroraIcons.Close else AuroraIcons.Paste,
                                    contentDescription = action.second,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        },
                        isError = inputTone == StatusTone.ERROR,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = { if (links.isNotEmpty()) { submitting = true; onAdd() } }
                        ),
                        shape = RoundedCornerShape(18.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = TransparentColor,
                            unfocusedContainerColor = TransparentColor,
                            disabledContainerColor = TransparentColor,
                            focusedIndicatorColor = TransparentColor,
                            unfocusedIndicatorColor = TransparentColor,
                            disabledIndicatorColor = TransparentColor,
                            cursorColor = colors.accent
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuroraGlowDot(color = toneColor, size = 5.dp)
                        Text(
                            text = inputFeedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (inputTone == StatusTone.ERROR) colors.error else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Clipboard suggestion card
        if (url.isBlank() && clipboardUrl != null) {
            item(key = "clipboard-suggestion") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    selected = true,
                    onClick = { onUrlChange(clipboardUrl) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                AuroraIcons.Spark,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "检测到剪贴板链接",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                hostOf(clipboardUrl),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "填入",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }
                }
            }
        }

        // 3) Primary action + secondary glass buttons
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AuroraPrimaryButton(
                    text = "解析并下载",
                    onClick = { submitting = true; onAdd() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    enabled = links.isNotEmpty(),
                    loading = submitting && links.isNotEmpty(),
                    icon = AuroraIcons.Downloads
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuroraSecondaryButton(
                        text = "从文件导入",
                        onClick = { importTextLauncher.launch(arrayOf("text/plain", "*/*")) },
                        modifier = Modifier.weight(1f),
                        icon = AuroraIcons.Folder
                    )
                    AuroraSecondaryButton(
                        text = if (quickDownload) "快速下载 · 开" else "快速下载",
                        onClick = onToggleQuickDownload,
                        modifier = Modifier.weight(1f),
                        icon = AuroraIcons.Spark
                    )
                }
            }
        }

        // 4) Recent inputs — horizontal glass chips
        if (visibleQueries.isNotEmpty()) {
            item(key = "recent-inputs") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuroraEyebrow("最近输入", modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 0.dp)
                    ) {
                        items(visibleQueries, key = { "q-" + it.value }) { recentQuery ->
                            RecentQueryChip(
                                item = recentQuery,
                                onReuse = { onUrlChange(recentQuery.value) },
                                onDelete = { onDeleteRecentQuery(recentQuery.value) }
                            )
                        }
                    }
                }
            }
        }

        // 5) Recent downloads
        item(key = "recent-downloads-header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AuroraEyebrow("LIBRARY", color = colors.textMuted)
                    Text(
                        "最近下载",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                }
                if (recent.isNotEmpty()) {
                    TextButton(onClick = onShowDownloads, modifier = Modifier.heightIn(min = 44.dp)) {
                        Text("查看全部", color = colors.accent, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (groupedRecent.isEmpty()) {
            item(key = "recent-empty") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    AuroraEmptyState(
                        title = "还没有下载记录",
                        description = "把链接放进上方的工作区，第一段喜欢的媒体会安静地出现在这里。",
                        icon = AuroraIcons.Spark
                    )
                }
            }
        } else {
            groupedRecent.forEach { (label, itemsInGroup) ->
                item(key = "group-" + label) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            letterSpacing = 0.4.sp
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(colors.glassBorderSoft)
                        )
                    }
                }
                items(itemsInGroup, key = { it.id }) { task ->
                    RecentMediaCard(task = task, onClick = onShowDownloads)
                }
            }
        }
    }
}
