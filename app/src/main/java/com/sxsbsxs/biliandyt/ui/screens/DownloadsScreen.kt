package com.sxsbsxs.biliandyt.ui.screens

import androidx.activity.compose.BackHandler
import com.sxsbsxs.biliandyt.ui.theme.TransparentColor
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.components.SecondaryButton
import com.sxsbsxs.biliandyt.ui.components.AuroraEmptyState
import com.sxsbsxs.biliandyt.ui.components.AuroraEyebrow
import com.sxsbsxs.biliandyt.ui.components.AuroraGlowDot
import com.sxsbsxs.biliandyt.ui.components.AuroraPrimaryButton
import com.sxsbsxs.biliandyt.ui.components.AuroraRingProgress
import com.sxsbsxs.biliandyt.ui.components.AuroraRoundIconButton
import com.sxsbsxs.biliandyt.ui.components.GlassCard
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import com.sxsbsxs.biliandyt.ui.theme.aurora
import com.sxsbsxs.biliandyt.ui.components.SectionCard
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.sxsbsxs.biliandyt.data.model.DownloadStatus
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.ui.components.*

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
    val colors = MaterialTheme.aurora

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

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val bulkAction = when {
                canPause -> "全部暂停"
                canResume -> "全部继续"
                else -> null
            }
            val activeFilterCount = (if (sortBy != "time") 1 else 0) + (if (typeFilter != "all") 1 else 0)
            val activeProgress = if (active.isEmpty()) 1f else {
                (active.map { it.progress.coerceIn(0f, 100f) }.average() / 100.0).toFloat().coerceIn(0f, 1f)
            }
            if (selectionMode) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    selected = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuroraRoundIconButton(
                            icon = AuroraIcons.Close,
                            contentDescription = "退出多选",
                            onClick = { exitSelection() },
                            size = 42.dp
                        )
                        Text(
                            "已选 ${selectedIds.size} 项",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = { selectedIds = visible.map { it.id }.toSet() },
                            modifier = Modifier.heightIn(min = 42.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text("全选", color = colors.accent) }
                        TextButton(
                            onClick = { exitSelection() },
                            modifier = Modifier.heightIn(min = 42.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Text("取消", color = colors.textSecondary) }
                    }
                }
            } else {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    glow = active.isNotEmpty()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AuroraRingProgress(
                            progress = if (active.isEmpty()) 1f else activeProgress,
                            size = 86.dp,
                            strokeWidth = 7.dp,
                            label = if (active.isEmpty()) "空闲" else "${(activeProgress * 100).toInt()}%",
                            accent = if (active.isEmpty()) colors.success else colors.accent
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AuroraEyebrow("DOWNLOAD WORKSPACE", color = colors.accent.copy(alpha = 0.80f))
                            Text(
                                "下载工作区",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DownloadStat(label = "进行中", count = active.size, color = colors.accent)
                                DownloadStat(label = "队列", count = queued.size, color = colors.textSecondary)
                                DownloadStat(label = "已完成", count = completed.size, color = colors.success)
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    selected = query.isNotBlank()
                ) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        singleLine = true,
                        placeholder = {
                            Text(
                                "搜索任务",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                AuroraIcons.Search,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                                tint = colors.textMuted
                            )
                        },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(PillShape).clickable { query = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        AuroraIcons.Close,
                                        contentDescription = "清除搜索",
                                        modifier = Modifier.size(16.dp),
                                        tint = colors.textSecondary
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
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
                }
                AuroraRoundIconButton(
                    icon = AuroraIcons.Filter,
                    contentDescription = "筛选",
                    onClick = { showFilterSheet = true },
                    badge = activeFilterCount,
                    selected = activeFilterCount > 0
                )
                if (!selectionMode && visible.isNotEmpty()) {
                    AuroraRoundIconButton(
                        icon = AuroraIcons.Check,
                        contentDescription = "多选",
                        onClick = { selectionMode = true }
                    )
                }
                if (bulkAction != null && (section == DownloadSection.ACTIVE || section == DownloadSection.QUEUED)) {
                    AuroraRoundIconButton(
                        icon = if (canPause) AuroraIcons.Pause else AuroraIcons.Play,
                        contentDescription = bulkAction,
                        onClick = { if (canPause) onPauseAll() else onResumeAll() },
                        tint = colors.accent
                    )
                }
            }
            val sections = DownloadSection.entries
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                sections.forEach { tab ->
                    val count = when (tab) {
                        DownloadSection.ACTIVE -> active.size
                        DownloadSection.QUEUED -> queued.size
                        DownloadSection.COMPLETED -> completed.size
                        DownloadSection.FAILED -> failed.size
                        DownloadSection.CANCELLED -> cancelled.size
                    }
                    LibraryTabPill(
                        label = tab.label,
                        count = count,
                        selected = section == tab,
                        onClick = { section = tab }
                    )
                }
            }
            when {
                isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AuroraRingProgress(progress = null, size = 68.dp, strokeWidth = 6.dp)
                        Text(
                            "正在读取下载记录…",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                errorMessage != null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "无法读取下载记录",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.error
                            )
                            AuroraPrimaryButton(
                                text = "重试",
                                onClick = onRetryLoad,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                visible.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        when {
                            query.isNotBlank() -> AuroraEmptyState("没有匹配的任务", "换个关键词试试。", icon = AuroraIcons.Search)
                            section == DownloadSection.ACTIVE -> AuroraEmptyState("暂无进行中的任务", "新的下载任务会出现在这里。", "新建下载", onGoHome, primaryAction = true)
                            section == DownloadSection.QUEUED -> AuroraEmptyState("队列为空", "添加下载后任务会先在这里排队。", "新建下载", onGoHome, primaryAction = true)
                            section == DownloadSection.COMPLETED -> AuroraEmptyState("暂无已完成任务", "完成的媒体会安静地归档在这里。", icon = AuroraIcons.Check)
                            section == DownloadSection.FAILED -> AuroraEmptyState("没有失败任务", "一切顺利。", icon = AuroraIcons.Spark)
                            else -> AuroraEmptyState("没有已取消任务", null, icon = AuroraIcons.Close)
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = Dimens.d0, end = Dimens.d0, top = Dimens.d4,
                            bottom = if (selectionMode) 120.dp else 32.dp),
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
            GlassCard(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                glow = true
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
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = colors.backgroundAlt,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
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
        ModalBottomSheet(
            onDismissRequest = { selectedTaskId = null },
            containerColor = colors.backgroundAlt,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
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



@Composable
private fun DownloadStat(label: String, count: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier.size(6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(color)
        )
        Text(
            "$label $count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.aurora.textSecondary,
            maxLines = 1
        )
    }
}
