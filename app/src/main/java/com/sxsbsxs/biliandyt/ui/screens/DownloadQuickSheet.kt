package com.sxsbsxs.biliandyt.ui.screens

import android.os.StatFs
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VisibilityOff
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
import com.sxsbsxs.biliandyt.data.settings.AppSettingsStore
import com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.sxsbsxs.biliandyt.domain.media.MediaKind
import com.sxsbsxs.biliandyt.domain.media.MediaMetadata
import com.sxsbsxs.biliandyt.engine.LinkInputParser
import com.sxsbsxs.biliandyt.engine.bilibili.BiliLinkParser
import com.sxsbsxs.biliandyt.engine.bilibili.BiliMediaInfo
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpFormatChoices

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
    val sheetSettings by settingsStore.youtubeSettings.collectAsState(initial = null)
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current

    fun updateYoutubeSettings(update: (YoutubeDownloadSettings) -> YoutubeDownloadSettings) {
        scope.launch {
            runCatching {
                settingsStore.setYoutubeSettings(update(settingsStore.youtubeSettings.first()))
            }.onFailure {
                Toast.makeText(context, it.message ?: "设置保存失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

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

    var titleInput by remember(input) { mutableStateOf("") }
    var authorInput by remember(input) { mutableStateOf("") }
    var container by remember(input) { mutableStateOf(if (initialTab == 0) "m4a" else "mp4") }
    var commandInput by remember(input) { mutableStateOf("") }

    var selectedFormatKey by remember(input) { mutableStateOf<String?>(null) }
    var selectedBiliQn by remember(input) { mutableStateOf<Int?>(null) }
    var scheduleDelay by remember { mutableStateOf<Long?>(null) }
    var scheduleLabel by remember { mutableStateOf<String?>(null) }
    var scheduleMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(singleUrl, sheetSettings) {
        val settings = sheetSettings ?: return@LaunchedEffect
        if (singleUrl != null && !settings.dontFetchData) {
            probing = true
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
                badge = f.extension.uppercase(),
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
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            Box(
                Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("下载", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        scheduleLabel?.let { "定时 · $it" } ?: "调整下载",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    Surface(
                        onClick = { scheduleMenuExpanded = true },
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = "定时下载",
                                modifier = Modifier.size(21.dp)
                            )
                        }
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
                Button(
                    onClick = { triggerDownload() },
                    enabled = !(selectedTab == customTabIndex && singleUrl == null),
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedTab == customTabIndex && singleUrl != null) "运行" else "下载", maxLines = 1)
                }
            }

            if (links.size > 1 || singleUrl == null) {
                Text(
                    probeError ?: "将按默认画质与当前设置把链接加入下载队列。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tabs.forEachIndexed { index, title ->
                            SheetSegmentedTab(
                                label = title,
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }

                Column(
                    Modifier.fillMaxWidth().heightIn(max = 390.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedTab == customTabIndex) {
                        OutlinedTextField(
                            value = commandInput,
                            onValueChange = { commandInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("自定义 yt-dlp 命令参数") },
                            placeholder = { Text("--embed-subs --embed-thumbnail --write-info-json") },
                            minLines = 3,
                            shape = RoundedCornerShape(16.dp)
                        )
                        Text("常用模板", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "嵌入字幕" to "--embed-subs --write-subs --sub-langs all",
                                "内嵌封面" to "--embed-thumbnail",
                                "仅提取音频" to "-x --audio-format mp3",
                                "最高画质合并" to "-f bv*+ba/b --merge-output-format mp4"
                            ).forEach { (label, cmd) ->
                                AssistChip(onClick = { commandInput = listOf(commandInput.trim(), cmd).filter { it.isNotBlank() }.joinToString(" ") },
                                    label = { Text(label, fontSize = 12.sp) })
                            }
                        }
                        Text("仅追加下载参数，不能覆盖输出路径。",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        TextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("标题") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedIndicatorColor = MaterialTheme.colorScheme.outline,
                                unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant,
                                disabledIndicatorColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextField(
                                value = authorInput,
                                onValueChange = { authorInput = it },
                                modifier = Modifier.weight(0.55f),
                                label = { Text("作者") },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedIndicatorColor = MaterialTheme.colorScheme.outline,
                                unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant,
                                disabledIndicatorColor = MaterialTheme.colorScheme.outlineVariant
                            )
                            )
                            var containerMenu by remember { mutableStateOf(false) }
                            Box(Modifier.weight(0.45f)) {
                                TextField(
                                    value = if (isBili) "原生" else container,
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("容器") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(6.dp),
                                    colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedIndicatorColor = MaterialTheme.colorScheme.outline,
                                unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant,
                                disabledIndicatorColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                                    trailingIcon = if (isBili) null else {
                                        {
                                            TextButton(onClick = { containerMenu = true }, contentPadding = PaddingValues(0.dp)) { Text("▾") }
                                        }
                                    }
                                )
                                DropdownMenu(expanded = containerMenu && !isBili, onDismissRequest = { containerMenu = false }) {
                                    containerOptions.forEach { ext ->
                                        DropdownMenuItem(text = { Text(ext.uppercase()) }, onClick = {
                                            container = ext
                                            containerMenu = false
                                        })
                                    }
                                }
                            }
                        }

                        Text(if (selectedTab == 0 && !isBili) "音频质量" else "视频画质",
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))

                        if (isBili) {
                            if (biliInfo == null) {
                                if (probing) LinearProgressIndicator(Modifier.fillMaxWidth())
                                probeError?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.error) }
                            } else {
                                biliInfo!!.qualities.forEach { q ->
                                    FormatOptionCard(
                                        item = SheetFormatItem(
                                            key = q.qn.toString(),
                                            badge = q.label,
                                            note = q.label,
                                            formatId = q.qn.toString(),
                                            audioTag = "原生合并",
                                            codecTag = "B站",
                                            sizeText = if (q.needLogin) "需登录" else "可用",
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
                        } else if (formatItems.isNotEmpty()) {
                            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 230.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(formatItems, key = { it.key }) { item ->
                                    val isSelected = item.key == effectiveItem?.key
                                    FormatOptionCard(
                                        item = item,
                                        selected = isSelected,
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
                        } else {
                            if (probing) LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(
                                if (probeError != null) "$probeError（点击右上角下载仍可按默认配置入队）" else "暂无细分格式数据，点右上角下载将自动选择最佳格式。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        TextField(
                            value = saveDir,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("保存目录") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedIndicatorColor = MaterialTheme.colorScheme.outline,
                                unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant,
                                disabledIndicatorColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                        freeSpace?.let {
                            Text("剩余可用空间：$it", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp))
                        }
                        if (selectedTab != customTabIndex && sheetSettings != null) {
                            Text(
                                when {
                                    isBili -> "默认附加内容"
                                    selectedTab == 0 -> "默认音频处理"
                                    else -> "默认视频处理"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                "更改会立即保存为后续下载的默认选项。",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRowCompat {
                                if (isBili) {
                                    FilterChip(
                                        selected = sheetSettings!!.biliDownloadCover,
                                        onClick = { updateYoutubeSettings { it.copy(biliDownloadCover = !it.biliDownloadCover) } },
                                        label = { Text("封面") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.biliDownloadDanmaku,
                                        onClick = { updateYoutubeSettings { it.copy(biliDownloadDanmaku = !it.biliDownloadDanmaku) } },
                                        label = { Text("弹幕") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.biliDownloadSubtitles,
                                        onClick = { updateYoutubeSettings { it.copy(biliDownloadSubtitles = !it.biliDownloadSubtitles) } },
                                        label = { Text("字幕") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.biliBurnDanmaku,
                                        onClick = { updateYoutubeSettings { it.copy(biliBurnDanmaku = !it.biliBurnDanmaku) } },
                                        label = { Text("烧录弹幕") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                } else if (selectedTab == 0) {
                                    FilterChip(
                                        selected = sheetSettings!!.embedMetadata,
                                        onClick = { updateYoutubeSettings { it.copy(embedMetadata = !it.embedMetadata) } },
                                        label = { Text("嵌入元数据") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.lyricsEnabled,
                                        onClick = { updateYoutubeSettings { it.copy(lyricsEnabled = !it.lyricsEnabled) } },
                                        label = { Text("下载歌词") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.embedThumbnail,
                                        onClick = { updateYoutubeSettings { it.copy(embedThumbnail = !it.embedThumbnail) } },
                                        label = { Text("嵌入封面") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                } else {
                                    FilterChip(
                                        selected = sheetSettings!!.embedSubtitles,
                                        onClick = { updateYoutubeSettings { it.copy(embedSubtitles = !it.embedSubtitles) } },
                                        label = { Text("嵌入字幕") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.embedChapters,
                                        onClick = { updateYoutubeSettings { it.copy(embedChapters = !it.embedChapters) } },
                                        label = { Text("添加章节") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.writeThumbnail,
                                        onClick = { updateYoutubeSettings { it.copy(writeThumbnail = !it.writeThumbnail) } },
                                        label = { Text("保存封面") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.sponsorBlock,
                                        onClick = { updateYoutubeSettings { it.copy(sponsorBlock = !it.sponsorBlock) } },
                                        label = { Text("SponsorBlock") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                    FilterChip(
                                        selected = sheetSettings!!.splitByChapters,
                                        onClick = { updateYoutubeSettings { it.copy(splitByChapters = !it.splitByChapters) } },
                                        label = { Text("按章节拆分") },
                                        shape = RoundedCornerShape(10.dp),
                                        border = null
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { onOpenAdvanced(input) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("分P / 更多封装与后期设置", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(6.dp))
                            Text("→")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f).clickable {
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(singleUrl ?: input))
                            Toast.makeText(context, "已复制链接", Toast.LENGTH_SHORT).show()
                        }.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            singleUrl ?: input,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    IconButton(
                        onClick = {
                            updateYoutubeSettings { it.copy(incognito = !it.incognito) }
                            Toast.makeText(
                                context,
                                if (sheetSettings?.incognito == true) "无痕下载已关闭" else "无痕下载已开启",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Outlined.VisibilityOff,
                            contentDescription = "切换默认无痕下载",
                            modifier = Modifier.size(18.dp),
                            tint = if (sheetSettings?.incognito == true) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { runCatching { (singleUrl ?: input).let { uriHandler.openUri(it) } } },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = "浏览器打开链接",
                            modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
