package com.sxsbsxs.videodownloader.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import android.net.Uri
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.sxsbsxs.videodownloader.ui.theme.PillShape
import android.os.StatFs
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.sxsbsxs.videodownloader.data.settings.AppSettingsStore
import com.sxsbsxs.videodownloader.domain.media.MediaKind
import com.sxsbsxs.videodownloader.domain.media.MediaMetadata
import com.sxsbsxs.videodownloader.engine.LinkInputParser
import com.sxsbsxs.videodownloader.engine.bilibili.BiliLinkParser
import com.sxsbsxs.videodownloader.engine.bilibili.BiliMediaInfo
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpFormatChoices
import com.sxsbsxs.videodownloader.ui.components.PrimaryButton

private val SCHEDULE_OPTIONS = listOf(
    "15 分钟后" to 15 * 60_000L,
    "30 分钟后" to 30 * 60_000L,
    "1 小时后" to 60 * 60_000L,
    "3 小时后" to 3 * 60 * 60_000L
)

/**
 * Mirrors the YTDLnis download sheet structure: metadata, media format tabs,
 * schedule action, and a focused download confirmation area.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadQuickSheet(
    input: String,
    defaultQuality: String,
    initialTab: Int = 1,
    onDismiss: () -> Unit,
    onProbeVideo: suspend (String) -> MediaMetadata,
    onProbeBilibili: suspend (String) -> BiliMediaInfo,
    onConfirmGeneric: (input: String, quality: String?, selector: String?, media: MediaMetadata?, delayMillis: Long?) -> Unit,
    onConfirmBilibili: (url: String, quality: String, info: BiliMediaInfo, delayMillis: Long?) -> Unit,
    onRunCustomCommand: (url: String, extraArgs: String) -> Unit,
    onOpenAdvanced: (String) -> Unit,
    onRunCustomDelayedCommand: (url: String, extraArgs: String, delayMillis: Long?) -> Unit = { url, args, _ ->
        onRunCustomCommand(url, args)
    }
) {
    val context = LocalContext.current
    val settingsStore = remember(context) { AppSettingsStore(context) }
    val scope = rememberCoroutineScope()
    val sheetSettings by settingsStore.youtubeSettings.collectAsState(initial = null)
    val uriHandler = LocalUriHandler.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current

    val links = remember(input) { runCatching { LinkInputParser.extractUrls(input) }.getOrDefault(emptyList()) }
    val singleUrl = links.singleOrNull()
    val isBili = singleUrl?.let { runCatching { BiliLinkParser.isBilibiliUrl(it) }.getOrDefault(false) } ?: false
    val tabs = remember(isBili) {
        if (isBili) listOf("视频", "命令") else listOf("音频", "视频", "命令")
    }
    val customTabIndex = tabs.lastIndex
    var selectedTab by remember(input, initialTab) {
        mutableIntStateOf(if (isBili) 0 else initialTab.coerceIn(0, 2))
    }

    var media by remember(input) { mutableStateOf<MediaMetadata?>(null) }
    var biliInfo by remember(input) { mutableStateOf<BiliMediaInfo?>(null) }
    var probing by remember(input) { mutableStateOf(false) }
    var probeError by remember(input) { mutableStateOf<String?>(null) }
    var probeRetryNonce by remember(input) { mutableIntStateOf(0) }

    var titleInput by remember(input) { mutableStateOf("") }
    var authorInput by remember(input) { mutableStateOf("") }
    var container by remember(input) { mutableStateOf(if (initialTab == 0) "m4a" else "mp4") }
    var commandInput by remember(input) { mutableStateOf("") }

    var selectedFormatKey by remember(input) { mutableStateOf<String?>(null) }
    var selectedBiliQn by remember(input) { mutableStateOf<Int?>(null) }
    var scheduleDelay by remember { mutableStateOf<Long?>(null) }
    var scheduleLabel by remember { mutableStateOf<String?>(null) }
    var scheduleMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(singleUrl, sheetSettings?.dontFetchData, probeRetryNonce) {
        val settings = sheetSettings ?: return@LaunchedEffect
        if (singleUrl != null && !settings.dontFetchData) {
            probing = true
            probeError = null
            if (isBili) {
                runCatching { onProbeBilibili(singleUrl) }
                    .onSuccess { info ->
                        biliInfo = info
                        if (titleInput.isBlank()) titleInput = info.title
                        if (authorInput.isBlank()) authorInput = info.uploader.orEmpty()
                        selectedBiliQn = info.qualities.firstOrNull()?.qn
                    }
                    .onFailure { probeError = it.message ?: "解析失败，可按默认画质下载" }
            } else {
                runCatching { onProbeVideo(singleUrl) }
                    .onSuccess { probed ->
                        media = probed
                        if (titleInput.isBlank()) titleInput = probed.title
                        if (authorInput.isBlank()) authorInput = probed.uploader.orEmpty()
                    }
                    .onFailure { probeError = it.message ?: "解析失败，可按默认画质直接下载" }
            }
            probing = false
        }
    }

    val audioChoices = remember(media) {
        media?.let { YtDlpFormatChoices.from(it.formats).filter { c -> c.kind == MediaKind.AUDIO_ONLY } }.orEmpty()
    }
    val videoChoices = remember(media) {
        media?.let { YtDlpFormatChoices.from(it.formats).filter { c -> c.kind != MediaKind.AUDIO_ONLY } }.orEmpty()
    }

    val containerOptions = remember(selectedTab, audioChoices, videoChoices, isBili) {
        if (isBili) listOf("原生")
        else if (selectedTab == 0) (audioChoices.map { it.primaryFormat.extension.lowercase() }.distinct().ifEmpty { listOf("m4a", "mp3", "opus") })
        else (videoChoices.map { it.primaryFormat.extension.lowercase() }.distinct().ifEmpty { listOf("mp4", "mkv", "webm") })
    }

    val formatItems = remember(selectedTab, audioChoices, videoChoices) {
        val source = if (selectedTab == 0 && !isBili) audioChoices else videoChoices
        source.map { choice ->
            val f = choice.primaryFormat
            val isAudio = selectedTab == 0 && !isBili
            SheetFormatItem(
                key = choice.selector,
                badge = if (isAudio) f.extension.uppercase() else (f.height?.let { "${it}P" } ?: f.extension.uppercase()),
                note = if (isAudio) {
                    (f.note?.takeIf { it.isNotBlank() } ?: f.qualityLabel.ifBlank { "音频轨道" }) + " · ${f.extension.uppercase()}"
                } else {
                    (f.height?.let { "${it}P" } ?: f.qualityLabel) + (f.fps?.let { " ${it.toInt()}fps" } ?: "")
                },
                formatId = f.id,
                audioTag = if (isAudio) "最佳音轨" else (f.audioCodec?.takeIf { it.isNotBlank() } ?: "含音轨"),
                codecTag = (f.videoCodec ?: f.audioCodec ?: f.extension).take(16),
                sizeText = f.fileSize?.let(::humanSize) ?: "大小未知",
                bitrateText = f.bitrate?.takeIf { it > 0 }?.let { "${it / 1000}k" },
                quality = f.height?.let { "${it}P" } ?: f.qualityLabel.takeIf { it.isNotBlank() },
                selector = choice.selector,
                containerTag = f.extension.lowercase()
            )
        }
    }

    val effectiveItem: SheetFormatItem? = formatItems.firstOrNull { it.key == selectedFormatKey }
        ?: formatItems.firstOrNull { it.containerTag.equals(container, ignoreCase = true) }
        ?: formatItems.firstOrNull { it.note.contains(container, ignoreCase = true) }
        ?: formatItems.firstOrNull()

    val saveDir = remember(context) {
        FilePathLabel(context.getExternalFilesDir(null)?.absolutePath ?: context.filesDir.absolutePath)
    }
    val freeSpace = remember(context) {
        runCatching {
            val stat = StatFs(context.getExternalFilesDir(null)?.absolutePath ?: context.filesDir.absolutePath)
            humanSize(stat.availableBytes)
        }.getOrNull()
    }

    val selectedTreeUri by settingsStore.downloadTreeUri.collectAsState(initial = null)
    var dirMenuExpanded by remember { mutableStateOf(false) }
    var showSpeedTest by remember(input) { mutableStateOf(false) }
    var speedApplyNote by remember(input) { mutableStateOf<String?>(null) }
    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            scope.launch { settingsStore.setDownloadTreeUri(uri.toString()) }
        }
    }
    val saveDirLabel = selectedTreeUri?.let { uriString ->
        val tail = Uri.parse(uriString).lastPathSegment.orEmpty()
        if (tail.isNotBlank()) "自定义目录 · $tail" else "自定义文件夹（已生效）"
    } ?: saveDir

    fun triggerDownload() {
        val delay = scheduleDelay
        when {
            singleUrl != null && selectedTab == customTabIndex -> {
                onRunCustomDelayedCommand(singleUrl, commandInput, delay)
            }
            links.size != 1 || singleUrl == null -> {
                onConfirmGeneric(input, defaultQuality, null, null, delay)
            }
            isBili -> {
                val info = biliInfo
                if (info != null) {
                    val qn = selectedBiliQn ?: info.qualities.firstOrNull()?.qn ?: 80
                    onConfirmBilibili(singleUrl, qn.toString(), info, delay)
                } else {
                    onConfirmGeneric(input, defaultQuality, null, null, delay)
                }
            }
            selectedTab == 0 -> {
                val chosen = effectiveItem
                val fallbackSel = chosen?.selector ?: "audio:bestaudio"
                val finalMedia = media?.copy(
                    title = titleInput.ifBlank { media!!.title },
                    uploader = authorInput.ifBlank { media!!.uploader }
                )
                onConfirmGeneric(input, defaultQuality, fallbackSel, finalMedia, delay)
            }
            else -> {
                val chosen = effectiveItem
                val finalMedia = media?.copy(
                    title = titleInput.ifBlank { media!!.title },
                    uploader = authorInput.ifBlank { media!!.uploader }
                )
                onConfirmGeneric(input, chosen?.quality ?: defaultQuality, chosen?.selector, finalMedia, delay)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            Box(
                Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 32.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        val coverUrl = media?.thumbnailUrl ?: biliInfo?.coverUrl
        val heroTitle = when {
            media != null -> media!!.title
            biliInfo != null -> biliInfo!!.title
            probing -> "正在解析媒体信息…"
            else -> "视频预览"
        }
        val heroMeta = listOfNotNull(
            media?.uploader ?: biliInfo?.uploader,
            media?.durationSeconds?.let(::durationText)
        ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "解析后显示来源与时长" }

        val selectedQualityText = when {
            selectedTab == customTabIndex -> "自定义 yt-dlp 命令"
            isBili -> biliInfo?.qualities?.firstOrNull { it.qn == selectedBiliQn }?.label ?: defaultQuality
            else -> effectiveItem?.note ?: defaultQuality
        }
        val selectedSizeText = effectiveItem?.sizeText
            ?.takeIf { it.isNotBlank() && it != "大小未知" && !isBili }
        val selectedSummary = buildString {
            append("已选：").append(selectedQualityText)
            if (!isBili && selectedTab != customTabIndex) {
                effectiveItem?.let { append("（").append(it.containerTag.uppercase()).append("）") }
            }
            if (selectedSizeText != null) append(" · ").append(selectedSizeText)
        }

        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 紧凑标题栏 + 定时按钮（48dp 触控热区）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (links.size > 1) "批量下载 · ${links.size} 个链接" else "解析下载",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        heroMeta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    IconButton(onClick = { scheduleMenuExpanded = true }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = "定时下载",
                            tint = if (scheduleDelay != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = scheduleMenuExpanded, onDismissRequest = { scheduleMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("立即下载") }, onClick = {
                            scheduleDelay = null
                            scheduleLabel = null
                            scheduleMenuExpanded = false
                        })
                        SCHEDULE_OPTIONS.forEach { (label, millis) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                scheduleDelay = millis
                                scheduleLabel = label
                                scheduleMenuExpanded = false
                            })
                        }
                    }
                }
            }

            if (probing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (probeError != null && selectedTab != customTabIndex) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            probeError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = { probeRetryNonce++ },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("重试") }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, title ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }

            // 唯一的纵向滚动区：大封面预览 + 下载器/分段并发 + 清晰度单选列表
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedTab == customTabIndex) {
                    item(key = "custom-cmd") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = commandInput,
                                onValueChange = { commandInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("自定义 yt-dlp 命令参数") },
                                placeholder = { Text("--embed-subs --embed-thumbnail --write-info-json") },
                                minLines = 3
                            )
                            Text("常用模板", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "嵌入字幕" to "--embed-subs --write-subs --sub-langs all",
                                    "内嵌封面" to "--embed-thumbnail",
                                    "仅提取音频" to "-x --audio-format mp3",
                                    "最高画质合并" to "-f bv*+ba/b --merge-output-format mp4"
                                ).forEach { (label, cmd) ->
                                    AssistChip(
                                        onClick = { commandInput = listOf(commandInput.trim(), cmd).filter { it.isNotBlank() }.joinToString(" ") },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Text("仅追加下载参数，不能覆盖输出路径。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    // 1) 全宽 16:9 大封面预览（批量链接时改为链接数量卡）
                    item(key = "hero") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (links.size > 1) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "已识别 ${links.size} 个有效链接，将全部加入下载队列",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        links.take(3).forEach { u ->
                                            Text(
                                                u,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (links.size > 3) {
                                            Text("以及其余 ${links.size - 3} 个链接…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!coverUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = coverUrl,
                                            contentDescription = heroTitle,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            Icons.Outlined.Link,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    }
                                }
                                Text(
                                    heroTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 2) 下载器选择与分段并发连接数
                    item(key = "downloader") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("下载器", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                TextButton(
                                    onClick = { showSpeedTest = true },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(if (speedApplyNote == null) "测速对比" else "重新测速", maxLines = 1) }
                            }
                            sheetSettings?.let { cur ->
                                if (isBili) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            "B站原生下载器（多分段并发 · 断点续传 · 音画自动合并）",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                } else {
                                    val dlOptions = listOf(
                                        Triple("内置原生", false, false),
                                        Triple("Aria2c", true, false),
                                        Triple("Go 加速", false, true)
                                    )
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        dlOptions.forEachIndexed { idx, (label, useAria, useGo) ->
                                            val selected = cur.useAria2c == useAria && cur.useGoDownloader == useGo
                                            SegmentedButton(
                                                selected = selected,
                                                onClick = {
                                                    scope.launch {
                                                        settingsStore.setYoutubeSettings(cur.copy(useAria2c = useAria, useGoDownloader = useGo))
                                                    }
                                                },
                                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = dlOptions.size),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text(label, maxLines = 1) }
                                        }
                                    }
                                }
                            }
                            speedApplyNote?.let { note ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                        Text("上面解析好的清晰度信息已保留，直接点下方下载即可，不会重新解析视频信息", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                }
                            }
                            sheetSettings?.let { cur ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("分段并发连接数", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                    Text("当前：${cur.maxConcurrentConnections} 路", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                val baseOptions = listOf(1, 4, 8, 16, 32, 64, 128, 256)
                                val connOptions = (baseOptions + cur.maxConcurrentConnections.coerceIn(1, 256)).distinct().sorted()
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    connOptions.forEach { n ->
                                        FilterChip(
                                            selected = cur.maxConcurrentConnections == n,
                                            onClick = {
                                                scope.launch {
                                                    settingsStore.setYoutubeSettings(cur.copy(maxConcurrentConnections = n))
                                                }
                                            },
                                            label = { Text(if (n == 1) "单线程" else "${n} 路", maxLines = 1) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3) 字幕/封面/弹幕紧凑 FilterChip（全部 48dp 高、读写真实设置）
                    sheetSettings?.let { cur ->
                        item(key = "sidecar-chips") {
                            val chips = buildList {
                                add(Triple(if (isBili) "字幕" else "内嵌字幕", if (isBili) cur.biliDownloadSubtitles else cur.embedSubtitles, 0))
                                add(Triple(if (isBili) "下载封面" else "内嵌封面", if (isBili) cur.biliDownloadCover else cur.embedThumbnail, 1))
                                if (isBili) add(Triple("弹幕", cur.biliDownloadDanmaku, 2))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                chips.forEach { (label, checked, kind) ->
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            scope.launch {
                                                val next = when (kind) {
                                                    0 -> if (isBili) cur.copy(biliDownloadSubtitles = !checked) else cur.copy(embedSubtitles = !checked)
                                                    1 -> if (isBili) cur.copy(biliDownloadCover = !checked) else cur.copy(embedThumbnail = !checked)
                                                    else -> cur.copy(biliDownloadDanmaku = !checked)
                                                }
                                                settingsStore.setYoutubeSettings(next)
                                            }
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 4) 清晰度 / 音轨单选列表（骨架与空态齐全）
                    item(key = "quality-header") {
                        Text(
                            if (selectedTab == 0 && !isBili) "选择音轨" else "选择清晰度",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    when {
                        isBili && biliInfo != null -> {
                            items(biliInfo!!.qualities, key = { "bili-q-${it.qn}" }) { q ->
                                FormatOptionCard(
                                    item = SheetFormatItem(
                                        key = q.qn.toString(),
                                        badge = q.label.substringBefore(' ').take(6),
                                        note = q.label,
                                        formatId = q.qn.toString(),
                                        audioTag = if (q.needLogin) "需登录后解锁" else "当前账号可下",
                                        codecTag = "音视频自动合并",
                                        sizeText = "",
                                        bitrateText = null,
                                        quality = q.qn.toString(),
                                        selector = null,
                                        containerTag = "bili"
                                    ),
                                    selected = selectedBiliQn == q.qn,
                                    onClick = { selectedBiliQn = q.qn }
                                )
                            }
                        }
                        formatItems.isNotEmpty() -> {
                            items(formatItems, key = { "fmt-${it.key}" }) { item ->
                                FormatOptionCard(
                                    item = item,
                                    selected = item.key == effectiveItem?.key,
                                    onClick = {
                                        selectedFormatKey = item.key
                                        item.selector?.let { sel ->
                                            if (!sel.startsWith("audio:")) {
                                                val ext = videoChoices.firstOrNull { it.selector == sel }?.primaryFormat?.extension
                                                if (ext != null) container = ext
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        probing -> {
                            items(3, key = { "skeleton-$it" }) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth().height(64.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {}
                            }
                        }
                        else -> {
                            item(key = "format-empty") {
                                Text(
                                    "将自动选择最佳可用画质，也可点下方「分P / 高级设置」手动挑选。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 5) 低频项下沉折叠：重命名与封装容器（默认收起，不再挤爆首屏）
                    item(key = "rename-collapse") {
                        var advancedOpen by remember(input) { mutableStateOf(false) }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp)).clickable { advancedOpen = !advancedOpen }
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "重命名与封装容器",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    if (advancedOpen) "收起" else "展开",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (advancedOpen) {
                                OutlinedTextField(
                                    value = titleInput,
                                    onValueChange = { titleInput = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("标题") },
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = authorInput,
                                    onValueChange = { authorInput = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("作者 / UP主") },
                                    singleLine = true
                                )
                                if (!isBili && containerOptions.isNotEmpty()) {
                                    Text("封装容器", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        containerOptions.forEach { c ->
                                            FilterChip(
                                                selected = container.equals(c, ignoreCase = true),
                                                onClick = { container = c },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                label = { Text(c.uppercase(), maxLines = 1) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 底部固定区（吸底不随列表滚动）：当前选择摘要 + 真实保存目录选择 + 分P入口 + 主 CTA
            Text(
                selectedSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = { dirMenuExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(Modifier.weight(1f)) {
                            Text("保存目录（点击更改）", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(saveDirLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("更改", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                DropdownMenu(expanded = dirMenuExpanded, onDismissRequest = { dirMenuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("默认下载目录（当前应用标准位置）") },
                        onClick = {
                            scope.launch { settingsStore.setDownloadTreeUri(null) }
                            dirMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("选择自定义文件夹…") },
                        onClick = {
                            dirMenuExpanded = false
                            treeLauncher.launch(null)
                        }
                    )
                }
            }

            scheduleLabel?.let { label ->
                Text("已设置定时：$label", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            }

            PrimaryButton(
                text = when {
                    singleUrl != null && selectedTab == customTabIndex -> "运行自定义命令"
                    links.size > 1 -> "开始批量下载（${links.size} 个链接）"
                    scheduleDelay != null -> "定时下载"
                    else -> "开始下载"
                },
                onClick = { triggerDownload() },
                enabled = input.isNotBlank() && !(selectedTab == customTabIndex && singleUrl == null),
                icon = { Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = { onOpenAdvanced(input) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(if (isBili) "分P多选 / 高级设置" else "分P与高级设置", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(
                    onClick = {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(singleUrl ?: input))
                        Toast.makeText(context, "已复制链接", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("复制链接", maxLines = 1) }
                IconButton(
                    onClick = { runCatching { (singleUrl ?: input).let { uriHandler.openUri(it) } } },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "浏览器打开链接", modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showSpeedTest) {
        DownloadSpeedTestScreen(
            sourceUrl = singleUrl ?: input,
            quality = if (isBili) (biliInfo?.qualities?.firstOrNull { it.qn == selectedBiliQn }?.label ?: defaultQuality)
            else (effectiveItem?.quality ?: defaultQuality),
            onSelectDownloader = { mode ->
                sheetSettings?.let { cur ->
                    val baseMode = mode.substringBefore("|")
                    val connections = mode.substringAfter("|", "").toIntOrNull()
                    val base = when (baseMode) {
                        "aria2c" -> cur.copy(useAria2c = true, useGoDownloader = false)
                        "go" -> cur.copy(useAria2c = false, useGoDownloader = true)
                        else -> cur.copy(useAria2c = false, useGoDownloader = false)
                    }
                    val updated = if (connections != null) base.copy(maxConcurrentConnections = connections) else base
                    scope.launch { settingsStore.setYoutubeSettings(updated) }
                    val modeLabel = when (baseMode) {
                        "aria2c" -> "Aria2c 多线程"
                        "go" -> "Go 下载器"
                        else -> "内置下载"
                    }
                    speedApplyNote = "已按测速结果选好：$modeLabel" + (connections?.let { " · $it 个连接并发" } ?: "")
                }
                showSpeedTest = false
            },
            onClose = { showSpeedTest = false }
        )
    }
}
