package com.sxsbsxs.videodownloader.ui.screens

import androidx.activity.compose.BackHandler
import com.sxsbsxs.videodownloader.ui.theme.TransparentColor
import com.sxsbsxs.videodownloader.ui.theme.Dimens
import com.sxsbsxs.videodownloader.ui.components.SecondaryButton
import com.sxsbsxs.videodownloader.ui.components.SectionCard
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import com.sxsbsxs.videodownloader.ui.theme.PillShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.sxsbsxs.videodownloader.data.model.DownloadStatus
import com.sxsbsxs.videodownloader.data.model.DownloadTask
import com.sxsbsxs.videodownloader.ui.components.*

private enum class DownloadSection(val label: String) {
    ACTIVE("进行中"), QUEUED("排队"), COMPLETED("已完成"), FAILED("失败"), CANCELLED("取消")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    tasks: List<DownloadTask>,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String) -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onOpen: (DownloadTask) -> Unit,
    onShare: (DownloadTask) -> Unit,
    onDeleteFile: (String) -> Unit,
    onRemoveRecord: (String) -> Unit,
    onGoHome: () -> Unit,
    onOpenUpdateSettings: () -> Unit,
    onSchedule: (String, Long) -> Unit = { _, _ -> },
    onStartNow: (String) -> Unit = {},
    onOpenLog: (DownloadTask) -> Unit = {},
    onOpenExternal: (DownloadTask) -> Unit = {},
    initialSection: String = "ACTIVE",
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryLoad: () -> Unit = {}
) {
    var section by remember(initialSection) {
        mutableStateOf(runCatching { DownloadSection.valueOf(initialSection) }.getOrDefault(DownloadSection.ACTIVE))
    }
    var query by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf("all") }
    var sortBy by remember { mutableStateOf("time") }
    var selectedTaskId by remember { mutableStateOf<String?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var bulkDeleteConfirm by remember { mutableStateOf(false) }
    var scheduleTarget by remember { mutableStateOf<DownloadTask?>(null) }
    var scheduleDate by remember { mutableStateOf("") }
    var scheduleTime by remember { mutableStateOf("") }
    var scheduleError by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val activeStatuses = setOf(
        DownloadStatus.FETCHING_INFO, DownloadStatus.DOWNLOADING,
        DownloadStatus.MERGING, DownloadStatus.PAUSED
    )
    val queuedStatuses = setOf(DownloadStatus.PENDING, DownloadStatus.READY, DownloadStatus.QUEUED)
    val active = tasks.filter { it.status in activeStatuses }.sortedByDescending { it.updatedAt }
    val queued = tasks.filter { it.status in queuedStatuses }.sortedByDescending { it.updatedAt }
    val completed = tasks.filter { it.status == DownloadStatus.COMPLETED }.sortedByDescending { it.updatedAt }
    val failed = tasks.filter { it.status == DownloadStatus.FAILED }.sortedByDescending { it.updatedAt }
    val cancelled = tasks.filter { it.status == DownloadStatus.CANCELLED }.sortedByDescending { it.updatedAt }
    val current = when (section) {
        DownloadSection.ACTIVE -> active
        DownloadSection.QUEUED -> queued
        DownloadSection.COMPLETED -> completed
        DownloadSection.FAILED -> failed
        DownloadSection.CANCELLED -> cancelled
    }.let { list ->
        list.filter { task ->
            when (typeFilter) {
                "audio" -> task.format?.startsWith("audio:") == true
                "video" -> task.format?.startsWith("audio:") != true
                else -> true
            }
        }
    }.let { list ->
        when (sortBy) {
            "title" -> list.sortedBy { (it.title ?: it.sourceUrl).lowercase() }
            "size" -> list.sortedByDescending { it.totalBytes ?: 0L }
            else -> list.sortedByDescending { it.updatedAt }
        }
    }
    val visible = current.filter { task ->
        query.isBlank() || listOfNotNull(task.title, task.uploader, task.sourceUrl, task.errorMessage)
            .any { it.contains(query.trim(), ignoreCase = true) }
    }
    val canPause = active.any { it.status == DownloadStatus.DOWNLOADING } ||
        queued.any { it.status == DownloadStatus.QUEUED }
    val canResume = active.any { it.status == DownloadStatus.PAUSED }
    val selectedTasks = remember(tasks, selectedIds) { tasks.filter { it.id in selectedIds } }
    val canBulkPause = selectedTasks.any { it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING) }
    val canBulkResume = selectedTasks.any { it.status == DownloadStatus.PAUSED }
    val canBulkRetry = selectedTasks.any { it.status in setOf(DownloadStatus.FAILED, DownloadStatus.CANCELLED) }
    val canBulkCancel = selectedTasks.any {
        it.status !in setOf(DownloadStatus.CANCELLED, DownloadStatus.COMPLETED, DownloadStatus.FAILED)
    }

    fun exitSelection() {
        selectionMode = false
        selectedIds = emptySet()
    }

    BackHandler(enabled = selectionMode) { exitSelection() }

    fun toggleSelection(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun openScheduleDialog(task: DownloadTask) {
        val base = Calendar.getInstance().apply {
            add(Calendar.MINUTE, 10)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        scheduleDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(base.time)
        scheduleTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(base.time)
        scheduleError = null
        scheduleTarget = task
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val bulkAction = when {
                canPause -> "全部暂停"
                canResume -> "全部继续"
                else -> null
            }
            val activeFilterCount = (if (sortBy != "time") 1 else 0) + (if (typeFilter != "all") 1 else 0)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectionMode) {
                    IconButton(
                        onClick = { exitSelection() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "退出多选")
                    }
                    Text(
                        "已选 ${selectedIds.size} 项",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = { selectedIds = visible.map { it.id }.toSet() },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) { Text("全选") }
                    TextButton(
                        onClick = { exitSelection() },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) { Text("取消") }
                } else {
                    Text(
                        "${active.size + queued.size} 个待处理 · ${completed.size} 个已完成",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (bulkAction != null && (section == DownloadSection.ACTIVE || section == DownloadSection.QUEUED)) {
                        FilledTonalButton(
                            onClick = { if (canPause) onPauseAll() else onResumeAll() },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                if (canPause) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(bulkAction, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (visible.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { selectionMode = true },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) { Text("选择", style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("搜索任务", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    trailingIcon = {
                        if (query.isNotBlank()) IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "清除搜索")
                        }
                    },
                    shape = PillShape,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = TransparentColor,
                        unfocusedIndicatorColor = TransparentColor,
                        disabledIndicatorColor = TransparentColor,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )
                FilledTonalButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.height(56.dp),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("筛选", style = MaterialTheme.typography.labelLarge)
                    if (activeFilterCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) { Text(activeFilterCount.toString()) }
                    }
                }
            }
            val sections = DownloadSection.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                sections.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = section == tab,
                        onClick = { section = tab },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = sections.size),
                        modifier = Modifier.heightIn(min = 48.dp),
                        icon = {},
                        contentPadding = PaddingValues(horizontal = 0.dp),
                        label = {
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
            when {
                isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                errorMessage != null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SectionCard(title = "无法读取下载记录") {
                        Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        SecondaryButton("重试", onRetryLoad)
                    }
                }
                visible.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when {
                        query.isNotBlank() -> EmptyState("没有匹配的任务", "换个关键词试试。")
                        section == DownloadSection.ACTIVE -> EmptyState("暂无进行中的任务", null, "新建下载", onGoHome, primaryAction = true)
                        section == DownloadSection.QUEUED -> EmptyState("队列为空", null, "新建下载", onGoHome, primaryAction = true)
                        section == DownloadSection.COMPLETED -> EmptyState("暂无已完成任务", null)
                        section == DownloadSection.FAILED -> EmptyState("没有失败任务", null)
                        else -> EmptyState("没有已取消任务", null)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = Dimens.d0, end = Dimens.d0, top = Dimens.d4,
                            bottom = if (selectionMode) Dimens.d104 else Dimens.d24),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                items(visible, key = { it.id }) { task ->
                    var deleteChoice by remember(task.id) { mutableStateOf(false) }
                    val toggleTaskSelection: () -> Unit = {
                        if (!selectionMode) {
                            selectionMode = true
                            selectedIds = setOf(task.id)
                        } else {
                            toggleSelection(task.id)
                        }
                    }
                    if (task.status == DownloadStatus.COMPLETED) {
                        CompletedBannerCard(
                            task = task,
                            selected = task.id in selectedIds,
                            selectionMode = selectionMode,
                            onClick = { if (selectionMode) toggleSelection(task.id) else selectedTaskId = task.id },
                            onLongClick = toggleTaskSelection,
                            onPlay = { onOpen(task) },
                            onDetails = { selectedTaskId = task.id },
                            onShare = { onShare(task) },
                            onExternal = { onOpenExternal(task) },
                            onManage = { deleteChoice = true },
                            onLog = { onOpenLog(task) }
                        )
                    } else {
                        val footer: (@Composable ColumnScope.() -> Unit)? = if (
                            task.status == DownloadStatus.FAILED && task.errorCode == "YOUTUBE_PLAYER_URL"
                        ) ({
                            OutlinedButton(
                                onClick = onOpenUpdateSettings,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = PillShape
                            ) {
                                Text("检查解析组件更新")
                            }
                        }) else null
                        DownloadQueueItem(
                            task = task,
                            onPause = if (task.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)) ({ onPause(task.id) }) else null,
                            onResume = if (task.status == DownloadStatus.PAUSED) ({ onResume(task.id) }) else null,
                            onRetry = if (task.status in setOf(DownloadStatus.FAILED, DownloadStatus.CANCELLED)) ({ onRetry(task.id) }) else null,
                            onCancel = if (task.status !in setOf(DownloadStatus.CANCELLED, DownloadStatus.COMPLETED, DownloadStatus.FAILED)) ({ onCancel(task.id) }) else null,
                            onDelete = { onDelete(task.id) },
                            onDetails = { selectedTaskId = task.id },
                            onViewLog = { onOpenLog(task) },
                            footer = footer,
                            selected = task.id in selectedIds,
                            selectionMode = selectionMode,
                            onClick = if (selectionMode) ({ toggleSelection(task.id) }) else null,
                            onLongClick = toggleTaskSelection
                        )
                    }
                    if (deleteChoice) AlertDialog(
                        onDismissRequest = { deleteChoice = false },
                        title = { Text("管理已完成的文件") },
                        text = { Text("可以只移除任务记录，也可以同时删除设备中的媒体文件。") },
                        confirmButton = {
                            TextButton(onClick = { deleteChoice = false; onDeleteFile(task.id) }) {
                                Text("删除文件", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        dismissButton = {
                            Row {
                                TextButton(onClick = { deleteChoice = false; onRemoveRecord(task.id) }) { Text("仅移除记录") }
                                TextButton(onClick = { deleteChoice = false }) { Text("取消") }
                            }
                        }
                    )
                }
                    }
                }
            }
        }

        if (selectionMode && !showFilterSheet) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.large,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canBulkPause) FilledTonalButton(
                        onClick = {
                            selectedTasks.filter { it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING) }
                                .forEach { onPause(it.id) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) { Text("暂停") }
                    if (canBulkResume) FilledTonalButton(
                        onClick = {
                            selectedTasks.filter { it.status == DownloadStatus.PAUSED }.forEach { onResume(it.id) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) { Text("继续") }
                    if (canBulkRetry) FilledTonalButton(
                        onClick = {
                            selectedTasks.filter { it.status in setOf(DownloadStatus.FAILED, DownloadStatus.CANCELLED) }
                                .forEach { onRetry(it.id) }
                            exitSelection()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) { Text("重试") }
                    if (canBulkCancel) OutlinedButton(
                        onClick = {
                            selectedTasks.filter {
                                it.status !in setOf(DownloadStatus.CANCELLED, DownloadStatus.COMPLETED, DownloadStatus.FAILED)
                            }.forEach { onCancel(it.id) }
                            exitSelection()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) { Text("取消任务") }
                    FilledTonalButton(
                        onClick = { bulkDeleteConfirm = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = PillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) { Text("删除") }
                    TextButton(
                        onClick = { exitSelection() },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) { Text("完成") }
                }
            }
        }
    }


    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = Dimens.d18, vertical = Dimens.d12),
                verticalArrangement = Arrangement.spacedBy(Dimens.d14)
            ) {
                Text("筛选下载任务", style = MaterialTheme.typography.titleLarge)
                Text("排序", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                    listOf("time" to "最近更新", "title" to "标题", "size" to "大小").forEach { (value, label) ->
                        val selected = sortBy == value
                        FilterChip(
                            selected = selected,
                            onClick = { sortBy = value },
                            label = { Text(label) },
                            leadingIcon = if (selected) { { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) } } else null,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = null
                        )
                    }
                }
                Text("类型", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                    listOf("all" to "全部", "video" to "视频", "audio" to "音频").forEach { (value, label) ->
                        val selected = typeFilter == value
                        FilterChip(
                            selected = selected,
                            onClick = { typeFilter = value },
                            label = { Text(label) },
                            leadingIcon = if (selected) { { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) } } else null,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = null
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { sortBy = "time"; typeFilter = "all" }, modifier = Modifier.heightIn(min = 48.dp)) { Text("重置") }
                    Button(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = PillShape
                    ) { Text("完成") }
                }
            }
        }
    }


    if (bulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { bulkDeleteConfirm = false },
            title = { Text("删除 ${selectedIds.size} 个任务？") },
            text = { Text("将移除所选任务的下载记录；已完成的媒体文件仍保留在设备中。") },
            confirmButton = {
                TextButton(onClick = {
                    bulkDeleteConfirm = false
                    selectedTasks.forEach { onDelete(it.id) }
                    exitSelection()
                }) { Text("删除记录", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { bulkDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    scheduleTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { scheduleTarget = null },
            title = { Text("定时开始") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.d10)) {
                    Text(
                        target.title?.takeIf(String::isNotBlank) ?: target.sourceUrl,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRowCompat {
                        listOf(
                            "+10 分钟" to 10,
                            "+30 分钟" to 30,
                            "+1 小时" to 60
                        ).forEach { (label, minutes) ->
                            SuggestionChip(
                                onClick = {
                                    val time = Calendar.getInstance().apply {
                                        add(Calendar.MINUTE, minutes)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }.time
                                    scheduleDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(time)
                                    scheduleTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(time)
                                    scheduleError = null
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                        OutlinedTextField(
                            value = scheduleDate,
                            onValueChange = { scheduleDate = it.take(10); scheduleError = null },
                            modifier = Modifier.weight(1f),
                            label = { Text("日期") },
                            placeholder = { Text("yyyy-MM-dd") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = MaterialTheme.shapes.medium
                        )
                        OutlinedTextField(
                            value = scheduleTime,
                            onValueChange = { scheduleTime = it.take(5); scheduleError = null },
                            modifier = Modifier.weight(1f),
                            label = { Text("时间") },
                            placeholder = { Text("HH:mm") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = MaterialTheme.shapes.medium
                        )
                    }
                    Text(
                        "到点后任务会自动开始；需要网络约束满足（如仅 Wi-Fi）。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    scheduleError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = runCatching {
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).apply {
                            isLenient = false
                        }.parse("${scheduleDate.trim()} ${scheduleTime.trim()}")
                    }.getOrNull()
                    when {
                        parsed == null -> scheduleError = "日期或时间格式无效，请使用 yyyy-MM-dd 和 HH:mm。"
                        parsed.time <= System.currentTimeMillis() -> scheduleError = "定时时间必须晚于当前时间。"
                        else -> {
                            onSchedule(target.id, parsed.time)
                            scheduleTarget = null
                        }
                    }
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { scheduleTarget = null }) { Text("取消") }
            }
        )
    }

    tasks.firstOrNull { it.id == selectedTaskId }?.let { task ->
        ModalBottomSheet(onDismissRequest = { selectedTaskId = null }) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = Dimens.d660).verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.d20, vertical = Dimens.d12),
                verticalArrangement = Arrangement.spacedBy(Dimens.d12)
            ) {
                Text("任务详情", style = MaterialTheme.typography.titleLarge)
                Text(
                    task.title?.takeIf(String::isNotBlank) ?: task.sourceUrl,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                TaskDetailLine("任务状态", detailStatusLabel(task.status))
                task.scheduledAt?.takeIf { task.status == DownloadStatus.QUEUED }?.let {
                    TaskDetailLine("定时开始", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(it)))
                }
                TaskDetailLine("来源链接", task.sourceUrl)
                if (task.normalizedUrl != task.sourceUrl) TaskDetailLine("规范化链接", task.normalizedUrl)
                task.uploader?.takeIf(String::isNotBlank)?.let { TaskDetailLine("发布者", it) }
                task.fileName?.takeIf(String::isNotBlank)?.let { TaskDetailLine("文件名", it) }
                task.outputPath?.takeIf(String::isNotBlank)?.let { TaskDetailLine("保存位置", it) }
                task.quality?.let { TaskDetailLine("画质", it) }
                task.format?.let { TaskDetailLine("格式", it) }
                task.codec?.let { TaskDetailLine("编码", it) }
                TaskDetailLine("已接收", detailBytes(task.downloadedBytes))
                task.totalBytes?.let { TaskDetailLine("总大小", detailBytes(it)) }
                TaskDetailLine("进度", task.progress.toInt().toString() + "%")
                TaskDetailLine("创建时间", detailTime(task.createdAt))
                TaskDetailLine("最近更新", detailTime(task.updatedAt))
                task.errorMessage?.takeIf(String::isNotBlank)?.let {
                    Text("错误信息", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                    SelectionContainer { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.d8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (task.status in setOf(DownloadStatus.QUEUED, DownloadStatus.PAUSED)) {
                        if (task.status == DownloadStatus.QUEUED && task.scheduledAt != null) {
                            OutlinedButton(
                                onClick = { onStartNow(task.id); selectedTaskId = null },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = PillShape
                            ) { Text("立即开始") }
                        }
                        Button(
                            onClick = { openScheduleDialog(task) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = PillShape
                        ) {
                            Text(if (task.scheduledAt == null) "定时开始" else "修改定时")
                        }
                    }
                    if (task.status == DownloadStatus.COMPLETED && !task.outputPath.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onOpenExternal(task) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = PillShape
                        ) { Text("外部播放") }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.d8)
                ) {
                    OutlinedButton(
                        onClick = { onOpenLog(task); selectedTaskId = null },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = PillShape
                    ) { Text("查看下载日志") }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(task.sourceUrl))
                            android.widget.Toast.makeText(context, "链接已复制", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = PillShape
                    ) { Text("复制链接") }
                }
                Spacer(Modifier.height(Dimens.d20))
            }
        }
    }
}

