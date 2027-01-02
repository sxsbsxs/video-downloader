package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.PillShape
import android.net.Uri
import android.os.Build
import android.os.StatFs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Folder
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sxsbsxs.biliandyt.data.settings.AppSettingsStore
import com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings
import com.sxsbsxs.biliandyt.data.settings.YoutubeSettingsValidation
import com.sxsbsxs.biliandyt.domain.media.MediaMetadata
import com.sxsbsxs.biliandyt.engine.LinkInputParser
import com.sxsbsxs.biliandyt.engine.bilibili.BiliCollectionInfo
import com.sxsbsxs.biliandyt.engine.bilibili.BiliMediaInfo
import com.sxsbsxs.biliandyt.engine.bilibili.model.BiliQualityCatalog
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpBatchProbeResult
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpBatchSelection
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpFormatChoices
import com.sxsbsxs.biliandyt.engine.ytdlp.model.YtDlpPlaylistEntry
import com.sxsbsxs.biliandyt.engine.ytdlp.model.YtDlpPlaylistInfo
import com.sxsbsxs.biliandyt.ui.components.SectionCard
import com.sxsbsxs.biliandyt.ui.theme.BiliAndYtTheme
import java.net.URI

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormatSelectionScreen(
    sourceText: String,
    defaultQuality: String,
    downloadSettings: YoutubeDownloadSettings,
    onDownloadSettingsChange: (YoutubeDownloadSettings) -> Unit,
    onBack: () -> Unit,
    onProbeYoutube: suspend (String) -> MediaMetadata,
    onProbeYoutubePlaylist: suspend (String) -> YtDlpPlaylistInfo,
    onSearchYtDlp: suspend (String) -> YtDlpPlaylistInfo,
    onProbeYtDlpBatch: suspend (
        List<String>,
        suspend (YtDlpBatchProbeResult) -> Unit
    ) -> List<YtDlpBatchProbeResult>,
    onEnqueueBatch: (List<String>, List<YtDlpBatchProbeResult>) -> Unit,
    onEnqueueYoutubePlaylist: (List<YtDlpPlaylistEntry>, String) -> Unit,
    onProbeBilibili: suspend (String) -> BiliMediaInfo,
    onProbeBilibiliCollection: suspend (String) -> BiliCollectionInfo,
    onDownloadBilibili: (List<String>, String, BiliMediaInfo) -> Unit,
    onEnqueueBilibiliCollection: (List<com.sxsbsxs.biliandyt.engine.bilibili.model.BiliCollectionEntry>, String, String?) -> Unit,
    onDownload: (String, String?, MediaMetadata?) -> Unit
) {
    var selectedQuality by remember(defaultQuality) { mutableStateOf(defaultQuality) }
    val links = remember(sourceText) {
        runCatching { LinkInputParser.extractUrls(sourceText) }.getOrDefault(emptyList())
    }
    val searchQuery = remember(sourceText, links) {
        sourceText.trim().takeIf { query ->
            links.isEmpty() &&
                query.length in 2..160 &&
                !query.startsWith("http://", ignoreCase = true) &&
                !query.startsWith("https://", ignoreCase = true) &&
                query.none { it.isISOControl() }
        }
    }
    val ytDlpUrl = remember(links) {
        links.singleOrNull()?.takeUnless { isBilibiliUrl(it) || isBiliCollectionUrl(it) }
    }
    val youtubeUrl = remember(ytDlpUrl) { ytDlpUrl?.takeIf(::isYoutubeUrl) }
    val genericYtDlpUrl = remember(ytDlpUrl) { ytDlpUrl?.takeIf { !isYoutubeUrl(it) } }
    val biliCollectionUrl = remember(links) { links.singleOrNull()?.takeIf(::isBiliCollectionUrl) }
    val biliVideoUrl = remember(links) {
        links.singleOrNull()?.takeIf { isBilibiliUrl(it) && !isBiliCollectionUrl(it) }
    }
    val batchYtDlpUrls = remember(links) { links.filterNot(::isBilibiliUrl) }
    val batchBilibiliVideoUrls = remember(links) {
        links.filter { isBilibiliUrl(it) && !isBiliCollectionUrl(it) }
    }
    val batchBilibiliCollectionUrls = remember(links) { links.filter(::isBiliCollectionUrl) }
    val batchQueueableSourceCount = remember(batchYtDlpUrls, batchBilibiliVideoUrls) {
        batchYtDlpUrls.size + batchBilibiliVideoUrls.size
    }

    var youtubeScope by remember(youtubeUrl) {
        mutableStateOf(
            if (youtubeUrl != null && hasPlaylistId(youtubeUrl) && !hasVideoId(youtubeUrl)) "PLAYLIST" else "VIDEO"
        )
    }
    val playlistUrl = remember(youtubeUrl, genericYtDlpUrl, youtubeScope) {
        youtubeUrl?.takeIf { hasPlaylistId(it) && youtubeScope == "PLAYLIST" }
            ?: genericYtDlpUrl
    }
    val probeUrl = remember(youtubeUrl, youtubeScope) {
        youtubeUrl?.takeIf { youtubeScope == "VIDEO" }
    }
    var genericVideoUrl by remember(genericYtDlpUrl) { mutableStateOf<String?>(null) }

    var media by remember(probeUrl, genericYtDlpUrl) { mutableStateOf<MediaMetadata?>(null) }
    var probeError by remember(probeUrl, genericYtDlpUrl) { mutableStateOf<String?>(null) }
    var probingVideo by remember(probeUrl, genericYtDlpUrl) { mutableStateOf(probeUrl != null) }
    var videoProbeAttempt by remember(probeUrl) { mutableIntStateOf(0) }
    var selectedSelector by remember(probeUrl, genericYtDlpUrl) { mutableStateOf<String?>(null) }
    var selectedHeight by remember(probeUrl, genericYtDlpUrl) { mutableStateOf<Int?>(null) }
    var selectedCodec by remember(probeUrl, genericYtDlpUrl) { mutableStateOf("all") }
    var formatSort by remember(probeUrl, genericYtDlpUrl) { mutableStateOf("quality") }
    var formatSortExpanded by remember(probeUrl, genericYtDlpUrl) { mutableStateOf(false) }

    var playlist by remember(playlistUrl, searchQuery) { mutableStateOf<YtDlpPlaylistInfo?>(null) }
    var playlistError by remember(playlistUrl, searchQuery) { mutableStateOf<String?>(null) }
    var probingPlaylist by remember(playlistUrl, searchQuery) {
        mutableStateOf(playlistUrl != null || searchQuery != null)
    }
    var playlistProbeAttempt by remember(playlistUrl, searchQuery) { mutableIntStateOf(0) }
    var selectedEntryIds by remember(playlistUrl, searchQuery) { mutableStateOf<Set<String>>(emptySet()) }

    var biliMedia by remember(biliVideoUrl) { mutableStateOf<BiliMediaInfo?>(null) }
    var biliMediaError by remember(biliVideoUrl) { mutableStateOf<String?>(null) }
    var probingBiliMedia by remember(biliVideoUrl) { mutableStateOf(biliVideoUrl != null) }
    var biliMediaAttempt by remember(biliVideoUrl) { mutableIntStateOf(0) }
    var selectedBiliPages by remember(biliVideoUrl) { mutableStateOf<Set<Int>>(emptySet()) }
    var selectedBiliQn by remember(biliVideoUrl) { mutableIntStateOf(-1) }

    var biliCollection by remember(biliCollectionUrl) { mutableStateOf<BiliCollectionInfo?>(null) }
    var biliCollectionError by remember(biliCollectionUrl) { mutableStateOf<String?>(null) }
    var probingBiliCollection by remember(biliCollectionUrl) { mutableStateOf(biliCollectionUrl != null) }
    var biliCollectionAttempt by remember(biliCollectionUrl) { mutableIntStateOf(0) }
    var selectedBiliCollectionAids by remember(biliCollectionUrl) { mutableStateOf<Set<Long>>(emptySet()) }

    var batchResults by remember(links) { mutableStateOf<List<YtDlpBatchProbeResult>>(emptyList()) }
    var batchError by remember(links) { mutableStateOf<String?>(null) }
    var probingBatch by remember(links) { mutableStateOf(links.size > 1) }
    var batchProbeAttempt by remember(links) { mutableIntStateOf(0) }
    var selectedBatchUrls by remember(links) { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(probeUrl, videoProbeAttempt) {
        if (probeUrl != null) {
            probingVideo = true
            probeError = null
            runCatching { onProbeYoutube(probeUrl) }
                .onSuccess { result ->
                    media = result
                    selectedSelector = null
                }
                .onFailure { probeError = it.message ?: "媒体解析失败" }
            probingVideo = false
        }
    }

    LaunchedEffect(playlistUrl, searchQuery, playlistProbeAttempt) {
        if (playlistUrl != null || searchQuery != null) {
            probingPlaylist = true
            playlistError = null
            runCatching {
                if (searchQuery != null) onSearchYtDlp(searchQuery)
                else onProbeYoutubePlaylist(requireNotNull(playlistUrl))
            }
                .onSuccess { result ->
                    playlist = result
                    selectedEntryIds = result.entries.map { it.id }.toSet()
                }
                .onFailure { failure ->
                    if (searchQuery == null &&
                        playlistUrl != null &&
                        genericYtDlpUrl != null &&
                        failure is com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpNotPlaylistException
                    ) {
                        genericVideoUrl = playlistUrl
                        probingPlaylist = false
                        probingVideo = true
                        probeError = null
                        runCatching { onProbeYoutube(playlistUrl) }
                            .onSuccess { result ->
                                media = result
                                selectedSelector = null
                            }
                            .onFailure { probeError = it.message ?: "媒体解析失败" }
                        probingVideo = false
                    } else {
                        playlistError = failure.message
                            ?: if (searchQuery != null) "媒体搜索失败" else "播放列表解析失败"
                    }
                }
            probingPlaylist = false
        }
    }

    LaunchedEffect(biliVideoUrl, biliMediaAttempt) {
        if (biliVideoUrl != null) {
            probingBiliMedia = true
            biliMediaError = null
            runCatching { onProbeBilibili(biliVideoUrl) }
                .onSuccess { result ->
                    biliMedia = result
                    selectedBiliPages = setOf(
                        result.pages.firstOrNull { it.page == result.currentPage }?.page
                            ?: result.pages.first().page
                    )
                    val preferredQn = BiliQualityCatalog.fromSelection(defaultQuality)?.qn ?: 127
                    selectedBiliQn = result.qualities.firstOrNull { it.qn == preferredQn }?.qn
                        ?: result.qualities
                            .filter { it.qn <= preferredQn }
                            .maxByOrNull { BiliQualityCatalog.fromQn(it.qn)?.minHeight ?: 0 }
                            ?.qn
                        ?: result.qualities.firstOrNull()?.qn
                        ?: -1
                }
                .onFailure { biliMediaError = it.message ?: "媒体解析失败" }
            probingBiliMedia = false
        }
    }

    LaunchedEffect(links, batchProbeAttempt) {
        if (links.size > 1) {
            probingBatch = true
            batchError = null
            batchResults = emptyList()
            selectedBatchUrls = batchBilibiliVideoUrls.toSet()
            runCatching {
                onProbeYtDlpBatch(batchYtDlpUrls) { result ->
                    batchResults = batchResults.filterNot { it.sourceUrl == result.sourceUrl } + result
                    if (result.media != null && result.error.isNullOrBlank()) {
                        selectedBatchUrls = selectedBatchUrls + result.sourceUrl
                    }
                }
            }
                .onSuccess { results ->
                    batchResults = results
                }
                .onFailure { failure ->
                    batchError = failure.message ?: "批量解析失败"
                }
            probingBatch = false
        }
    }

    LaunchedEffect(biliCollectionUrl, biliCollectionAttempt) {
        if (biliCollectionUrl != null) {
            probingBiliCollection = true
            biliCollectionError = null
            runCatching { onProbeBilibiliCollection(biliCollectionUrl) }
                .onSuccess { result ->
                    biliCollection = result
                    selectedBiliCollectionAids = result.entries.map { it.aid }.toSet()
                }
                .onFailure { biliCollectionError = it.message ?: "列表解析失败" }
            probingBiliCollection = false
        }
    }

    val choices = remember(media) { media?.let { YtDlpFormatChoices.from(it.formats) }.orEmpty() }
    val visibleChoices = remember(choices, downloadSettings.downloadMode) {
        choices.filter { choice ->
            if (downloadSettings.downloadMode == YoutubeDownloadSettings.AUDIO_ONLY) {
                choice.kind == com.sxsbsxs.biliandyt.domain.media.MediaKind.AUDIO_ONLY
            } else {
                choice.kind != com.sxsbsxs.biliandyt.domain.media.MediaKind.AUDIO_ONLY
            }
        }
    }
    val resolutionOptions = remember(visibleChoices) {
        visibleChoices.mapNotNull { it.primaryFormat.height }.distinct().sortedDescending()
    }
    val codecOptions = remember(visibleChoices) {
        visibleChoices.mapNotNull { (it.primaryFormat.videoCodec ?: it.primaryFormat.audioCodec)?.let(::shortCodec) }
            .distinct().sorted()
    }
    val filteredChoices = remember(visibleChoices, selectedHeight, selectedCodec, formatSort) {
        val byHeight = if (selectedHeight == null) visibleChoices
        else visibleChoices.filter { it.primaryFormat.height == selectedHeight }
        val filtered = if (selectedCodec == "all") byHeight else byHeight.filter {
            (it.primaryFormat.videoCodec ?: it.primaryFormat.audioCodec)?.let(::shortCodec) == selectedCodec
        }
        when (formatSort) {
            "size" -> filtered.sortedByDescending { it.primaryFormat.fileSize ?: -1L }
            "container" -> filtered.sortedBy { it.primaryFormat.extension.lowercase() }
            "codec" -> filtered.sortedBy {
                (it.primaryFormat.videoCodec.orEmpty() + " " + it.primaryFormat.audioCodec.orEmpty()).lowercase()
            }
            "id" -> filtered.sortedBy { it.primaryFormat.id }
            else -> filtered
        }
    }

    var showInlineFilterDialog by remember { mutableStateOf(false) }
    var inlineHeightFilter by remember { mutableStateOf("all") }
    var expandAllQualities by remember { mutableStateOf(false) }
    val inlineDisplayChoices = remember(filteredChoices, inlineHeightFilter) {
        when (inlineHeightFilter) {
            "high" -> filteredChoices.filter { (it.primaryFormat.height ?: 0) >= 1080 }
            "small" -> filteredChoices.filter { (it.primaryFormat.height ?: 0) <= 720 }
            else -> filteredChoices
        }
    }
    val formatSortLabel = when (formatSort) {
        "size" -> "文件大小"
        "container" -> "容器"
        "codec" -> "编码"
        "id" -> "格式 ID"
        else -> "画质优先"
    }
    LaunchedEffect(downloadSettings.downloadMode) {
        // A format selected for video must never silently survive an audio-only
        // mode switch (or vice versa).
        selectedSelector = null
        selectedHeight = null
    }
    val selectedPlaylistEntries = remember(playlist, selectedEntryIds) {
        playlist?.entries?.filter { it.id in selectedEntryIds }.orEmpty()
    }
    val selectedBiliCollectionEntries = remember(biliCollection, selectedBiliCollectionAids) {
        biliCollection?.entries?.filter { it.aid in selectedBiliCollectionAids }.orEmpty()
    }
    val selectedBiliQuality = biliMedia?.qualities?.firstOrNull { it.qn == selectedBiliQn }

    var showSpeedTestFromFormat by remember(probeUrl, genericYtDlpUrl, biliVideoUrl) { mutableStateOf(false) }
    var speedNoteInFormat by remember(probeUrl, genericYtDlpUrl, biliVideoUrl) { mutableStateOf<String?>(null) }
    var showCutDialog by remember { mutableStateOf(false) }
    var moreOptionsExpanded by remember(probeUrl, genericYtDlpUrl, biliVideoUrl, biliCollectionUrl, playlistUrl) {
        mutableStateOf(false)
    }

    val isAudioMode = downloadSettings.downloadMode == YoutubeDownloadSettings.AUDIO_ONLY
    val isVideoMode = downloadSettings.downloadMode == YoutubeDownloadSettings.VIDEO
    val isBatch = links.size > 1
    val isBiliSource = biliVideoUrl != null || biliCollectionUrl != null
    val chosenChoice = visibleChoices.firstOrNull { it.selector == selectedSelector }
    val biliCodecLabel = biliCodecPreferenceLabel(downloadSettings.preferredVideoCodec)
    val inPlaylistBranch = (playlistUrl != null || searchQuery != null) &&
        (playlist != null || probingPlaylist || playlistError != null)

    val ytFormatTitle = when {
        chosenChoice != null -> chosenChoice.displayName
        isAudioMode -> if (downloadSettings.convertAudioFormat) {
            "最佳音频 · ${downloadSettings.audioFormat.uppercase()}"
        } else {
            "自动最佳音频"
        }
        else -> "最佳画质 + 最佳音频"
    }
    val ytFormatMeta = if (chosenChoice != null) {
        val format = chosenChoice.primaryFormat
        buildList {
            format.note?.takeIf(String::isNotBlank)?.let(::add)
            (format.videoCodec ?: format.audioCodec)?.takeIf(String::isNotBlank)?.let { add(shortCodec(it)) }
            format.audioCodec?.takeIf { it.isNotBlank() && format.videoCodec != null }?.let {
                add("音轨 ${shortCodec(it)}")
            }
            format.fileSize?.takeIf { it > 0L }?.let { size ->
                add((if (format.fileSizeApprox) "预计约 " else "预计 ") + formatFormatSize(size))
            }
            add(format.extension.uppercase())
            format.bitrate?.takeIf { it > 0L }?.let { add("${it / 1000} kbps") }
        }.joinToString(" · ")
    } else if (isAudioMode) {
        listOf(
            if (downloadSettings.convertAudioFormat) {
                "${downloadSettings.audioFormat.uppercase()} · ${downloadSettings.audioQuality}k"
            } else {
                "保留源音频容器"
            },
            "自动匹配最佳音轨"
        ).joinToString(" · ")
    } else {
        "自动合并最佳音轨 · 封装 ${downloadSettings.container.uppercase()}"
    }

    val biliFormatTitle = if (isAudioMode) {
        if (downloadSettings.convertAudioFormat) {
            "纯音频 · ${downloadSettings.audioFormat.uppercase()}"
        } else {
            "纯音频 · 源音轨"
        }
    } else {
        selectedBiliQuality?.label ?: "自动画质"
    }
    val biliFormatMeta = buildList {
        if (!isAudioMode && selectedBiliQn > 0) add("QN $selectedBiliQn")
        if (!isAudioMode) add("编码 $biliCodecLabel")
        add(
            when {
                isAudioMode && downloadSettings.convertAudioFormat ->
                    "${downloadSettings.audioFormat.uppercase()} · ${downloadSettings.audioQuality}k"
                isAudioMode -> "源音轨容器"
                else -> "容器 ${downloadSettings.biliOutputContainer.uppercase()}"
            }
        )
    }.joinToString(" · ")

    val sourceHostLabel = remember(sourceText, links, searchQuery) {
        links.firstOrNull()?.let { runCatching { URI(it).host.orEmpty() }.getOrDefault("") }
            ?.takeIf(String::isNotBlank)
            ?: searchQuery?.let { "搜索：$it" }
            ?: "解析与下载选项"
    }

    if (showSpeedTestFromFormat) {
        DownloadSpeedTestScreen(
            sourceUrl = sourceText,
            quality = selectedQuality,
            useDialog = false,
            onSelectDownloader = { action ->
                val parts = action.split("|")
                val mode = parts.getOrElse(0) { "builtin" }
                val conn = parts.getOrNull(1)?.toIntOrNull()
                val next = downloadSettings.copy(
                    useAria2c = mode == "aria2c",
                    useGoDownloader = mode == "go",
                    maxConcurrentConnections = conn?.coerceIn(1, 256) ?: downloadSettings.maxConcurrentConnections
                )
                onDownloadSettingsChange(next)
                val label = when (mode) { "aria2c" -> "Aria2c 多线程"; "go" -> "Go 加速"; else -> "内置下载" }
                speedNoteInFormat = "已按测速结果选好：$label" + (conn?.let { " · $it 个连接并发" } ?: "")
                showSpeedTestFromFormat = false
            },
            onClose = { showSpeedTestFromFormat = false }
        )
        return
    }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "下载设置",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            sourceHostLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
            }
        },
        bottomBar = {
            val barModel: FormatBottomBarModel = when {
                playlist != null -> FormatBottomBarModel(
                    primary = "已选 ${selectedPlaylistEntries.size} 项",
                    secondary = "播放列表 · 默认画质 $selectedQuality",
                    buttonText = if (probingPlaylist) "正在解析媒体信息…" else "加入 ${selectedPlaylistEntries.size} 条任务",
                    enabled = !probingPlaylist && selectedPlaylistEntries.isNotEmpty(),
                    onConfirm = { onEnqueueYoutubePlaylist(selectedPlaylistEntries, selectedQuality) }
                )
                links.size > 1 -> FormatBottomBarModel(
                    primary = "批量任务 · 已选 ${selectedBatchUrls.size} 项",
                    secondary = "自动最高画质 · 可批量来源 $batchQueueableSourceCount 条",
                    buttonText = if (probingBatch) "正在解析媒体信息…" else "加入 ${selectedBatchUrls.size} 条任务",
                    enabled = !probingBatch && selectedBatchUrls.isNotEmpty(),
                    onConfirm = {
                        onEnqueueBatch(
                            selectedBatchUrls.toList(),
                            YtDlpBatchSelection.successfulFor(selectedBatchUrls, batchResults)
                        )
                    }
                )
                biliCollectionUrl != null -> FormatBottomBarModel(
                    primary = "合集 · 已选 ${selectedBiliCollectionEntries.size} 项",
                    secondary = "画质 $selectedQuality",
                    buttonText = if (probingBiliCollection) "正在解析媒体信息…"
                    else "加入 ${selectedBiliCollectionEntries.size} 条下载任务",
                    enabled = !probingBiliCollection && selectedBiliCollectionEntries.isNotEmpty(),
                    onConfirm = {
                        onEnqueueBilibiliCollection(
                            selectedBiliCollectionEntries,
                            selectedQuality,
                            biliCollection?.uploader
                        )
                    }
                )
                biliVideoUrl != null -> FormatBottomBarModel(
                    primary = biliFormatTitle,
                    secondary = if (isAudioMode) "已选 ${selectedBiliPages.size} 个分P · 仅音频"
                    else "已选 ${selectedBiliPages.size} 个分P · 编码 $biliCodecLabel",
                    buttonText = if (probingBiliMedia) "正在解析媒体信息…" else "加入 ${selectedBiliPages.size} 个分P",
                    enabled = !probingBiliMedia && selectedBiliPages.isNotEmpty() && selectedBiliQn > 0,
                    onConfirm = {
                        val urls = biliMedia?.let { info ->
                            selectedBiliPages.sorted().map { buildBiliPageUrl(info.webpageUrl, it) }
                        }.orEmpty()
                        onDownloadBilibili(urls, selectedBiliQn.toString(), requireNotNull(biliMedia))
                    }
                )
                (playlistUrl != null || searchQuery != null) && (probingPlaylist || playlistError != null) -> FormatBottomBarModel(
                    primary = when {
                        probingPlaylist -> "正在解析媒体信息"
                        searchQuery != null -> "媒体搜索失败"
                        else -> "播放列表解析失败"
                    },
                    secondary = if (probingPlaylist) {
                        if (searchQuery != null) "正在搜索媒体…" else "正在展开播放列表…"
                    } else {
                        friendlyProbeErrorMessage(playlistError.orEmpty())
                    },
                    buttonText = when {
                        probingPlaylist -> "正在解析媒体信息…"
                        searchQuery != null -> "搜索失败"
                        else -> "播放列表解析失败"
                    },
                    enabled = false,
                    onConfirm = {}
                )
                else -> FormatBottomBarModel(
                    primary = when {
                        probingVideo -> "正在解析媒体信息"
                        probeUrl != null || genericVideoUrl != null -> ytFormatTitle
                        links.size > 1 -> "批量任务 · ${links.size} 条链接"
                        else -> "等待输入链接或搜索关键词"
                    },
                    secondary = when {
                        probeUrl != null || genericVideoUrl != null -> {
                            val chosenSize = chosenChoice?.primaryFormat?.fileSize?.takeIf { it > 0L }
                            when {
                                isAudioMode -> if (downloadSettings.convertAudioFormat) {
                                    "音频格式 ${downloadSettings.audioFormat.uppercase()}"
                                } else {
                                    "保留源音频容器"
                                }
                                chosenChoice != null && chosenSize != null ->
                                    (if (chosenChoice.primaryFormat.fileSizeApprox) "预计约 " else "预计 ") +
                                        formatFormatSize(chosenSize) + " · " + chosenChoice.primaryFormat.extension.uppercase()
                                else -> "封装格式 ${downloadSettings.container.uppercase()}"
                            }
                        }
                        else -> "确认后按当前设置加入下载队列"
                    },
                    buttonText = when {
                        probingVideo -> "正在解析媒体信息…"
                        probeUrl != null || genericVideoUrl != null -> "加入下载队列"
                        links.size > 1 -> "加入 " + links.size + " 条任务"
                        else -> "请先输入链接或搜索关键词"
                    },
                    enabled = links.isNotEmpty() && !probingVideo &&
                        (media != null || (links.size > 1 && probeUrl == null)),
                    onConfirm = { onDownload(defaultQuality, selectedSelector, media) }
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            barModel.primary,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            barModel.secondary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = barModel.onConfirm,
                        enabled = barModel.enabled,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = PillShape,
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Text(
                            barModel.buttonText,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (youtubeUrl != null && hasPlaylistId(youtubeUrl) && hasVideoId(youtubeUrl)) {
                item(key = "scope_selector") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("下载范围", style = MaterialTheme.typography.titleSmall)
                            val scopes = listOf("VIDEO" to "仅当前视频", "PLAYLIST" to "整个播放列表")
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                scopes.forEachIndexed { index, (scope, label) ->
                                    SegmentedButton(
                                        selected = youtubeScope == scope,
                                        onClick = { youtubeScope = scope },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = scopes.size),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        label = {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. 媒体信息区
            when {
                isBatch -> {
                    item(key = "batch_summary") {
                        SectionCard(
                            title = "媒体信息",
                            supportingText = "批量来源 · 共 ${links.size} 条链接 · 已选 ${selectedBatchUrls.size} / $batchQueueableSourceCount 可批量",
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ) {
                            links.take(4).forEachIndexed { index, link ->
                                Text(
                                    "${index + 1}. $link",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (probingBatch) {
                        item(key = "batch_loading") {
                            ProbeLoadingCard(
                                "正在解析媒体信息…",
                                "已完成 ${batchResults.size} / ${batchYtDlpUrls.size} 条"
                            )
                        }
                    }
                    batchError?.let { message ->
                        item(key = "batch_error") {
                            ProbeErrorCard("批量解析失败", message) { batchProbeAttempt += 1 }
                        }
                    }
                    item(key = "batch_list") {
                        var expanded by remember { mutableStateOf(links.size <= 5) }
                        CollapsibleCard(
                            title = "批量明细（共 ${links.size} 项 · 已选 ${selectedBatchUrls.size} 项）",
                            expanded = expanded,
                            onExpandedChange = { expanded = it },
                            alwaysVisible = {
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "已选 ${selectedBatchUrls.size} / $batchQueueableSourceCount 可批量",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    TextButton(
                                        onClick = {
                                            selectedBatchUrls = batchBilibiliVideoUrls.toSet() +
                                                YtDlpBatchSelection.successfulFor(
                                                    batchResults.map { it.sourceUrl },
                                                    batchResults
                                                ).map { it.sourceUrl }
                                        },
                                        enabled = !probingBatch,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("全选成功项", maxLines = 1) }
                                    TextButton(
                                        onClick = { selectedBatchUrls = emptySet() },
                                        enabled = selectedBatchUrls.isNotEmpty(),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("清空", maxLines = 1) }
                                }
                            }
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(batchBilibiliVideoUrls, key = { "batch-bili-$it" }) { source ->
                                    BatchNativeLinkRow(
                                        sourceUrl = source,
                                        selected = source in selectedBatchUrls,
                                        onCheckedChange = { checked ->
                                            selectedBatchUrls = if (checked) selectedBatchUrls + source
                                            else selectedBatchUrls - source
                                        }
                                    )
                                }
                                items(batchBilibiliCollectionUrls, key = { "batch-col-$it" }) { source ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(
                                            Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text("媒体合集/列表", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "合集请单独打开解析。",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                source,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                items(batchResults, key = { "batch-ytdlp-${it.sourceUrl}" }) { result ->
                                    BatchYtDlpResultRow(
                                        result = result,
                                        selected = result.sourceUrl in selectedBatchUrls,
                                        onCheckedChange = { checked ->
                                            selectedBatchUrls = if (checked) {
                                                selectedBatchUrls + result.sourceUrl
                                            } else {
                                                selectedBatchUrls - result.sourceUrl
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                inPlaylistBranch -> {
                    item(key = "playlist_info") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (searchQuery != null) {
                                Text(
                                    "搜索关键词：$searchQuery",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            when {
                                probingPlaylist -> ProbeLoadingCard(
                                    "正在解析媒体信息…",
                                    if (searchQuery != null) "正在搜索媒体，请稍候" else "正在展开播放列表，请稍候"
                                )
                                playlistError != null -> ProbeErrorCard(
                                    if (searchQuery != null) "媒体搜索失败" else "播放列表解析失败",
                                    playlistError.orEmpty()
                                ) {
                                    playlist = null
                                    selectedEntryIds = emptySet()
                                    playlistProbeAttempt += 1
                                }
                                playlist != null -> PlaylistSummary(playlist!!)
                            }
                        }
                    }
                    playlist?.let { data ->
                        item(key = "playlist_entries_card") {
                            var listExpanded by remember(playlistUrl, searchQuery) {
                                mutableStateOf(data
                                    .entries.size <= 5)
                            }
                            CollapsibleCard(
                                title = "播放列表（共 ${data.entries.size} 项 · 已选 ${selectedPlaylistEntries.size} 项）",
                                expanded = listExpanded,
                                onExpandedChange = { listExpanded = it },
                                alwaysVisible = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "已选 ${selectedPlaylistEntries.size} / ${data.entries.size}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        TextButton(
                                            onClick = {
                                                selectedEntryIds = data.entries.map { it.id }.toSet()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("全选") }
                                        TextButton(
                                            onClick = { selectedEntryIds = emptySet() },
                                            enabled = selectedEntryIds.isNotEmpty(),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("清空") }
                                    }
                                }
                            ) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(data.entries, key = { it.id }) { entry ->
                                        PlaylistEntryRow(
                                            entry = entry,
                                            checked = entry.id in selectedEntryIds,
                                            onCheckedChange = { checked ->
                                                selectedEntryIds = if (checked) selectedEntryIds + entry.id
                                                else selectedEntryIds - entry.id
                                            },
                                            onFormatChange = { selector, label ->
                                                playlist = playlist?.let { current ->
                                                    current.copy(entries = current.entries.map { item ->
                                                        if (item.id == entry.id) item.copy(
                                                            formatSelector = selector,
                                                            formatSummary = label
                                                        ) else item
                                                    })
                                                }
                                            }
                                        )
                                    }
                                }
                                if (data.totalEntries > data.entries.size) {
                                    Text(
                                        "共 ${data.totalEntries} 条，当前展示前 ${data.entries.size} 条",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                biliCollectionUrl != null -> {
                    item(key = "bili_collection_info") {
                        when {
                            probingBiliCollection -> ProbeLoadingCard(
                                "正在解析媒体信息…",
                                "正在展开合集/收藏夹列表"
                            )
                            biliCollectionError != null -> ProbeErrorCard(
                                "列表解析失败",
                                biliCollectionError.orEmpty()
                            ) {
                                biliCollection = null
                                selectedBiliCollectionAids = emptySet()
                                biliCollectionAttempt += 1
                            }
                            biliCollection != null -> BiliCollectionSummary(biliCollection!!)
                        }
                    }
                    biliCollection?.let { data ->
                        item(key = "bili_collection_entries_card") {
                            var listExpanded by remember(biliCollectionUrl) {
                                mutableStateOf(data.entries.size <= 5)
                            }
                            CollapsibleCard(
                                title = "合集列表（共 ${data.entries.size} 项 · 已选 ${selectedBiliCollectionEntries.size} 项）",
                                expanded = listExpanded,
                                onExpandedChange = { listExpanded = it },
                                alwaysVisible = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "已选 ${selectedBiliCollectionEntries.size} / ${data.entries.size}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        TextButton(
                                            onClick = {
                                                selectedBiliCollectionAids = data.entries.map { it.aid }.toSet()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("全选") }
                                        TextButton(
                                            onClick = { selectedBiliCollectionAids = emptySet() },
                                            enabled = selectedBiliCollectionAids.isNotEmpty(),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("清空") }
                                    }
                                }
                            ) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(data.entries, key = { it.aid }) { entry ->
                                        BiliCollectionEntryRow(
                                            entry = entry,
                                            checked = entry.aid in selectedBiliCollectionAids,
                                            onCheckedChange = { checked ->
                                                selectedBiliCollectionAids = if (checked) {
                                                    selectedBiliCollectionAids + entry.aid
                                                } else {
                                                    selectedBiliCollectionAids - entry.aid
                                                }
                                            }
                                        )
                                    }
                                }
                                if (data.totalEntries > data.entries.size) {
                                    Text(
                                        "共 ${data.totalEntries} 条，已展开 ${data.entries.size} 条",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                biliVideoUrl != null -> {
                    item(key = "bili_video_info") {
                        when {
                            probingBiliMedia -> ProbeLoadingCard(
                                "正在解析媒体信息…",
                                "正在读取清晰度与分 P 列表"
                            )
                            biliMediaError != null -> ProbeErrorCard(
                                "媒体解析失败",
                                biliMediaError.orEmpty()
                            ) {
                                biliMedia = null
                                selectedBiliPages = emptySet()
                                biliMediaAttempt += 1
                            }
                            biliMedia != null -> BiliMediaSummary(biliMedia!!)
                        }
                    }
                    biliMedia?.let { data ->
                        if (data.pages.size > 1) {
                            item(key = "bili_pages_card") {
                                var pagesExpanded by remember(biliVideoUrl) {
                                    mutableStateOf(data.pages.size <= 5)
                                }
                                CollapsibleCard(
                                    title = "视频分P（共 ${data.pages.size} 段 · 已选 ${selectedBiliPages.size} 段）",
                                    expanded = pagesExpanded,
                                    onExpandedChange = { pagesExpanded = it },
                                    alwaysVisible = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "已选 ${selectedBiliPages.size} / ${data.pages.size}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            TextButton(
                                                onClick = {
                                                    selectedBiliPages = data.pages.map { it.page }.toSet()
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("全选") }
                                            TextButton(
                                                onClick = { selectedBiliPages = emptySet() },
                                                enabled = selectedBiliPages.isNotEmpty(),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("清空") }
                                        }
                                    }
                                ) {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(data.pages, key = { "bili-page-${it.page}" }) { page ->
                                            val checked = page.page in selectedBiliPages
                                            Surface(
                                                onClick = {
                                                    selectedBiliPages = if (checked) {
                                                        selectedBiliPages - page.page
                                                    } else {
                                                        selectedBiliPages + page.page
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = MaterialTheme.shapes.medium,
                                                color = if (checked) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(
                                                    if (checked) 1.5.dp else 1.dp,
                                                    if (checked) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant
                                                )
                                            ) {
                                                Row(
                                                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(checked = checked, onCheckedChange = null)
                                                    Spacer(Modifier.width(8.dp))
                                                    Column(
                                                        Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            "P${page.page} · ${page.part}",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            durationLabel(page.durationSeconds),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                probeUrl != null || genericVideoUrl != null -> {
                    item(key = "yt_video_info") {
                        when {
                            probingVideo -> ProbeLoadingCard(
                                "正在解析媒体信息…",
                                "正在读取视频与可用音轨格式"
                            )
                            probeError != null -> ProbeErrorCard(
                                "视频信息读取失败",
                                probeError.orEmpty()
                            ) {
                                media = null
                                selectedSelector = null
                                if (genericVideoUrl != null) {
                                    genericVideoUrl = null
                                    playlistProbeAttempt += 1
                                } else {
                                    videoProbeAttempt += 1
                                }
                            }
                            media != null -> YoutubeMediaSummary(media!!)
                        }
                    }
                }
                else -> {
                    item(key = "empty_input_hint") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("批量输入", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "混合链接会分别识别来源并建立独立任务；单条链接会先读取实际可用格式。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (links.isNotEmpty() || searchQuery != null) {
                // 2. 下载类型页签
                item(key = "mode_tabs") {
                    YoutubeDownloadModeTabs(
                        selectedMode = downloadSettings.downloadMode,
                        onModeChange = { mode ->
                            onDownloadSettingsChange(downloadSettings.copy(downloadMode = mode))
                        }
                    )
                }
                item(key = "info_boxes_compact") {
                    val infoTitle = media?.title ?: biliMedia?.title
                    if (!infoTitle.isNullOrBlank()) {
                        val infoAuthor = media?.uploader ?: biliMedia?.uploader.orEmpty()
                        val containerLabel = if (isAudioMode) {
                            if (downloadSettings.convertAudioFormat) downloadSettings.audioFormat.uppercase() else "默认"
                        } else if (isBiliSource) downloadSettings.biliOutputContainer.uppercase()
                        else downloadSettings.container.uppercase()
                        var formatMenuOpen by remember { mutableStateOf(false) }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                Column {
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text("标题", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(infoTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.5.dp).background(MaterialTheme.colorScheme.onSurface))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(modifier = Modifier.weight(1.2f), shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Column {
                                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text("作者", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(infoAuthor.ifBlank { "未知作者" }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Box(Modifier.fillMaxWidth().height(1.5.dp).background(MaterialTheme.colorScheme.onSurface))
                                    }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    Surface(onClick = { formatMenuOpen = true }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                        Column {
                                            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                Text("格式", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(containerLabel, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), maxLines = 1)
                                                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Box(Modifier.fillMaxWidth().height(1.5.dp).background(MaterialTheme.colorScheme.onSurface))
                                        }
                                    }
                                    DropdownMenu(expanded = formatMenuOpen, onDismissRequest = { formatMenuOpen = false }) {
                                        if (isAudioMode) {
                                            DropdownMenuItem(text = { Text("默认") }, onClick = {
                                                onDownloadSettingsChange(downloadSettings.copy(convertAudioFormat = false)); formatMenuOpen = false
                                            })
                                            YoutubeDownloadSettings.audioFormats.forEach { fmt ->
                                                DropdownMenuItem(text = { Text(fmt.uppercase()) }, onClick = {
                                                    onDownloadSettingsChange(downloadSettings.copy(convertAudioFormat = true, audioFormat = fmt)); formatMenuOpen = false
                                                })
                                            }
                                        } else {
                                            val opts = if (isBiliSource) YoutubeDownloadSettings.biliOutputContainers else YoutubeDownloadSettings.containers
                                            opts.forEach { c ->
                                                DropdownMenuItem(text = { Text(c.uppercase()) }, onClick = {
                                                    if (isBiliSource) onDownloadSettingsChange(downloadSettings.copy(biliOutputContainer = c))
                                                    else onDownloadSettingsChange(downloadSettings.copy(container = c))
                                                    formatMenuOpen = false
                                                })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }


                // 3. 格式与容器卡
                val dialogBiliQualitiesInline = biliMedia?.qualities
                val biliQualitiesForList = if (biliVideoUrl != null) dialogBiliQualitiesInline.orEmpty() else emptyList()
                val canOpenPicker = if (biliVideoUrl != null) biliQualitiesForList.isNotEmpty() else visibleChoices.isNotEmpty()
                item(key = "quality_header") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isAudioMode) "音频质量" else "视频质量", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (canOpenPicker) {
                            TextButton(onClick = { expandAllQualities = !expandAllQualities }, modifier = Modifier.heightIn(min = 40.dp)) {
                                Text(if (expandAllQualities) "收起" else "全部 ${if (biliQualitiesForList.isNotEmpty()) biliQualitiesForList.size else inlineDisplayChoices.size} 种")
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            onClick = { showInlineFilterDialog = true },
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("筛选", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }


                if (!canOpenPicker && !expandAllQualities) {
                    item(key = "quality_auto_only") {
                        Text(if (isAudioMode) "自动匹配最佳音轨（与画质设置同步）" else "当前链接未返回可单独选择的流，将自动匹配最佳流", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (!expandAllQualities) {
                    if (biliQualitiesForList.isNotEmpty()) {
                        val currentBili = biliQualitiesForList.firstOrNull { it.qn == selectedBiliQn } ?: biliQualitiesForList.first()
                        item(key = "bili_current_quality") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    onClick = { expandAllQualities = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(56.dp)) {
                                            Box(contentAlignment = Alignment.Center) { Text("B站", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer) }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(currentBili.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            MediaMetaTag("id ${currentBili.qn}")
                                        }
                                    }
                                }
                                Text(if (selectedBiliQn == -1) "自动匹配最佳画质 · 点卡片手动指定清晰度" else "已指定清晰度 · 点卡片更换", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        val currentChoice = inlineDisplayChoices.firstOrNull { it.selector == selectedSelector } ?: inlineDisplayChoices.firstOrNull()
                        if (currentChoice != null) {
                            item(key = "yt_current_quality") {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    YtDlpTonalFormatRow(
                                        choice = currentChoice,
                                        selected = selectedSelector == currentChoice.selector,
                                        onClick = { expandAllQualities = true }
                                    )
                                    Text(if (selectedSelector == null) "自动匹配最佳流 · 点上方格式卡手动指定" else "已手动指定格式 · 点上方卡片更换", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                } else {
                    if (biliQualitiesForList.isNotEmpty()) {
                        items(biliQualitiesForList, key = { "biliq_" + it.qn }) { quality ->
                            Surface(
                                onClick = { selectedBiliQn = quality.qn; expandAllQualities = false },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = if (selectedBiliQn == quality.qn) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(56.dp)) {
                                        Box(contentAlignment = Alignment.Center) { Text("B站", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer) }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(quality.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        MediaMetaTag("id ${quality.qn}")
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "auto_reset_option") {
                            Surface(
                                onClick = { selectedSelector = null; selectedBiliQn = -1; expandAllQualities = false },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = if (selectedSelector == null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (isAudioMode) "恢复自动匹配最佳音轨" else "恢复自动选择最佳画质", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    MediaMetaTag("自动")
                                }
                            }
                        }
                        items(inlineDisplayChoices, key = { "ytdlpq_" + it.selector }) { choice ->
                            YtDlpTonalFormatRow(
                                choice = choice,
                                selected = selectedSelector == choice.selector,
                                onClick = { selectedSelector = choice.selector; expandAllQualities = false }
                            )
                        }
                    }
                }

                item(key = "quality_filter_menu_dialog") {
                    if (showInlineFilterDialog) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showInlineFilterDialog = false },
                            confirmButton = {
                                TextButton(onClick = { showInlineFilterDialog = false }) { Text("确定") }
                            },
                            title = { Text("格式筛选器") },
                            text = {
                                Column {
                                    Text("清晰度", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                                    val heightOpts = listOf("all" to "全部", "high" to "高画质（1080P 及以上）", "small" to "小体积（720P 及以下）")
                                    heightOpts.forEach { (v, lbl) ->
                                        Surface(onClick = { inlineHeightFilter = v }, color = androidx.compose.ui.graphics.Color.Transparent) {
                                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (inlineHeightFilter == v) Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp)) else Spacer(Modifier.width(20.dp))
                                                Spacer(Modifier.width(18.dp))
                                                Text(lbl, color = if (inlineHeightFilter == v) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                    Text("编码", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                                    listOf("all" to "全部编码") + codecOptions.map { it to it }.distinctBy { it.first }.let { cList ->
                                        (listOf("all" to "全部编码") + codecOptions.distinct().map { it to it })
                                    }.forEach { (v, lbl) ->
                                        Surface(onClick = { selectedCodec = v }, color = androidx.compose.ui.graphics.Color.Transparent) {
                                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (selectedCodec == v) Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp)) else Spacer(Modifier.width(20.dp))
                                                Spacer(Modifier.width(18.dp))
                                                Text(lbl, color = if (selectedCodec == v) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                item(key = "save_location_compact") {
                    SaveLocationRow()
                }

                item(key = "adjust_download_card") {
                    val chips: List<ToggleChipItem> = when {
                        isBiliSource -> if (isAudioMode) {
                            listOf(
                                ToggleChipItem("保存封面", downloadSettings.biliDownloadCover) {
                                    onDownloadSettingsChange(downloadSettings.copy(biliDownloadCover = it))
                                },
                                ToggleChipItem("保存字幕", downloadSettings.biliDownloadSubtitles) {
                                    onDownloadSettingsChange(downloadSettings.copy(biliDownloadSubtitles = it))
                                }
                            )
                        } else {
                            listOf(
                                ToggleChipItem("保存封面", downloadSettings.biliDownloadCover) {
                                    onDownloadSettingsChange(downloadSettings.copy(biliDownloadCover = it))
                                },
                                ToggleChipItem("下载弹幕", downloadSettings.biliDownloadDanmaku) {
                                    onDownloadSettingsChange(downloadSettings.copy(biliDownloadDanmaku = it))
                                },
                                ToggleChipItem("保存字幕", downloadSettings.biliDownloadSubtitles) {
                                    onDownloadSettingsChange(downloadSettings.copy(biliDownloadSubtitles = it))
                                }
                            )
                        }
                        isAudioMode -> listOf(
                            ToggleChipItem("内嵌封面", downloadSettings.embedThumbnail) {
                                onDownloadSettingsChange(downloadSettings.copy(embedThumbnail = it))
                            },
                            ToggleChipItem("保存封面", downloadSettings.writeThumbnail) {
                                onDownloadSettingsChange(downloadSettings.copy(writeThumbnail = it))
                            },
                            ToggleChipItem("元数据", downloadSettings.embedMetadata) {
                                onDownloadSettingsChange(downloadSettings.copy(embedMetadata = it))
                            }
                        )
                        else -> listOf(
                            ToggleChipItem("内嵌字幕", downloadSettings.embedSubtitles) {
                                onDownloadSettingsChange(downloadSettings.copy(embedSubtitles = it))
                            },
                            ToggleChipItem("保存字幕", downloadSettings.writeSubtitles) {
                                onDownloadSettingsChange(downloadSettings.copy(writeSubtitles = it))
                            },
                            ToggleChipItem("自动字幕", downloadSettings.writeAutoSubtitles) {
                                onDownloadSettingsChange(downloadSettings.copy(writeAutoSubtitles = it))
                            },
                            ToggleChipItem("内嵌封面", downloadSettings.embedThumbnail) {
                                onDownloadSettingsChange(downloadSettings.copy(embedThumbnail = it))
                            },
                            ToggleChipItem("保存封面", downloadSettings.writeThumbnail) {
                                onDownloadSettingsChange(downloadSettings.copy(writeThumbnail = it))
                            },
                            ToggleChipItem("SponsorBlock", downloadSettings.sponsorBlock) {
                                onDownloadSettingsChange(downloadSettings.copy(sponsorBlock = it))
                            },
                            ToggleChipItem("章节拆分", downloadSettings.splitByChapters) {
                                onDownloadSettingsChange(downloadSettings.copy(splitByChapters = it))
                            },
                            ToggleChipItem("元数据", downloadSettings.embedMetadata) {
                                onDownloadSettingsChange(downloadSettings.copy(embedMetadata = it))
                            }
                        )
                    }
                    SectionCard(
                        title = if (isAudioMode) "调整音频" else "调整视频",
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    ) {
                        ToggleChipGrid(chips = chips)
                    }
                }

                item(key = "downloader_compact_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("下载器与分段并发", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { showSpeedTestFromFormat = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(if (speedNoteInFormat == null) "测速对比" else "重新测速")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceChip(
                                        label = "内置下载",
                                        selected = !downloadSettings.useAria2c && !downloadSettings.useGoDownloader,
                                        onClick = { onDownloadSettingsChange(downloadSettings.copy(useAria2c = false, useGoDownloader = false)) }
                                    )
                                    ChoiceChip(
                                        label = "Aria2c",
                                        selected = downloadSettings.useAria2c,
                                        onClick = { onDownloadSettingsChange(downloadSettings.copy(useAria2c = true, useGoDownloader = false)) }
                                    )
                                    ChoiceChip(
                                        label = "Go 加速",
                                        selected = downloadSettings.useGoDownloader,
                                        onClick = { onDownloadSettingsChange(downloadSettings.copy(useAria2c = false, useGoDownloader = true)) }
                                    )
                                }
                                Text(
                                    "分段并发：${downloadSettings.maxConcurrentConnections} 个连接",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                speedNoteInFormat?.let { note ->
                                    Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("上面选好的画质格式没有动，直接点底部「加入下载队列」即可，不会重新解析格式", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                item(key = "more_options_card") {
                    val clipActive = downloadSettings.videoClipStart.isNotBlank() ||
                        downloadSettings.videoClipEnd.isNotBlank()
                    val moreHints = buildList {
                        if (clipActive && !isBiliSource && !isAudioMode) add("已设片段裁剪")
                        if (downloadSettings.preferredVideoCodec != "avc") add("编码 $biliCodecLabel")
                        if (downloadSettings.biliVideoNameTemplate != "{title}" ||
                            downloadSettings.youtubeOutputTemplate != "{title}"
                        ) {
                            add("自定义模板")
                        }
                    }
                    CollapsibleCard(
                        title = "更多选项",
                        subtitle = if (moreHints.isEmpty()) "编码偏好 · 音频转码 · 文件名模板"
                        else moreHints.joinToString(" · "),
                        expanded = moreOptionsExpanded,
                        onExpandedChange = { moreOptionsExpanded = it }
                    ) {
                        if (!isAudioMode) {
                            Text("视频编码偏好", style = MaterialTheme.typography.titleSmall)
                            val codecOptionsList = if (isBiliSource) {
                                listOf("avc" to "H.264", "hevc" to "H.265", "av1" to "AV1", "any" to "自动")
                            } else {
                                listOf("any" to "自动", "avc" to "H.264", "hevc" to "H.265", "vp9" to "VP9", "av1" to "AV1")
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                codecOptionsList.forEach { (key, label) ->
                                    ChoiceChip(
                                        label = label,
                                        selected = downloadSettings.preferredVideoCodec == key,
                                        onClick = {
                                            onDownloadSettingsChange(
                                                downloadSettings.copy(preferredVideoCodec = key)
                                            )
                                        }
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        SettingsOptionRow(
                            "转换音频格式",
                            "关闭时保留源音频容器",
                            downloadSettings.convertAudioFormat
                        ) {
                            onDownloadSettingsChange(downloadSettings.copy(convertAudioFormat = it))
                        }
                        if (downloadSettings.convertAudioFormat) {
                            Text("音频格式", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                YoutubeDownloadSettings.audioFormats.forEach { value ->
                                    ChoiceChip(
                                        label = value.uppercase(),
                                        selected = downloadSettings.audioFormat == value,
                                        onClick = {
                                            onDownloadSettingsChange(downloadSettings.copy(audioFormat = value))
                                        }
                                    )
                                }
                            }
                            Text("音频码率", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                YoutubeDownloadSettings.audioQualities.forEach { value ->
                                    ChoiceChip(
                                        label = "${value}k",
                                        selected = downloadSettings.audioQuality == value,
                                        onClick = {
                                            onDownloadSettingsChange(downloadSettings.copy(audioQuality = value))
                                        }
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        if (isBiliSource) {
                            if (downloadSettings.biliDownloadDanmaku) {
                                Text("弹幕文件格式", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("xml" to "原始 XML", "ass" to "ASS 字幕").forEach { (value, label) ->
                                        ChoiceChip(
                                            label = label,
                                            selected = downloadSettings.biliDanmakuFormat == value,
                                            onClick = {
                                                onDownloadSettingsChange(
                                                    downloadSettings.copy(biliDanmakuFormat = value)
                                                )
                                            }
                                        )
                                    }
                                }
                                if (downloadSettings.biliDanmakuFormat == "ass" && !isAudioMode) {
                                    SettingsOptionRow(
                                        "弹幕烧录进视频",
                                        "将 ASS 弹幕压制进画面（需转码）",
                                        downloadSettings.biliBurnDanmaku
                                    ) {
                                        onDownloadSettingsChange(downloadSettings.copy(biliBurnDanmaku = it))
                                    }
                                }
                            }
                            if (downloadSettings.biliDownloadSubtitles) {
                                Text("字幕文件格式", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("json" to "原始 JSON", "srt" to "SRT", "ass" to "ASS").forEach { (value, label) ->
                                        ChoiceChip(
                                            label = label,
                                            selected = downloadSettings.biliSubtitleFormat == value,
                                            onClick = {
                                                onDownloadSettingsChange(
                                                    downloadSettings.copy(biliSubtitleFormat = value)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        if (!isAudioMode && !isBiliSource) {
                            Text("片段裁剪", style = MaterialTheme.typography.titleSmall)
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AdjustActionChip(
                                    label = if (clipActive) {
                                        "裁剪 ${downloadSettings.videoClipStart.ifBlank { "0" }}–${downloadSettings.videoClipEnd.ifBlank { "末" }}"
                                    } else {
                                        "设置裁剪区间"
                                    },
                                    highlighted = clipActive,
                                    icon = Icons.Outlined.ContentCut,
                                    onClick = { showCutDialog = true },
                                    modifier = Modifier.weight(1f)
                                )
                                if (clipActive) {
                                    TextButton(
                                        onClick = {
                                            onDownloadSettingsChange(
                                                downloadSettings.copy(videoClipStart = "", videoClipEnd = "")
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("清除") }
                                }
                            }
                            if (downloadSettings.sponsorBlock) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                var sponsorDraft by remember(downloadSettings.sponsorBlockCategories) {
                                    mutableStateOf(downloadSettings.sponsorBlockCategories)
                                }
                                Text("SponsorBlock 分类", style = MaterialTheme.typography.titleSmall)
                                OutlinedTextField(
                                    value = sponsorDraft,
                                    onValueChange = { sponsorDraft = it },
                                    label = { Text("分类（逗号分隔）") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            val cleaned = sponsorDraft.trim()
                                            if (cleaned.isNotBlank()) {
                                                onDownloadSettingsChange(
                                                    downloadSettings.copy(sponsorBlockCategories = cleaned)
                                                )
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("保存分类") }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        val currentTemplate = when {
                            isBiliSource && isAudioMode -> downloadSettings.biliAudioNameTemplate
                            isBiliSource -> downloadSettings.biliVideoNameTemplate
                            else -> downloadSettings.youtubeOutputTemplate
                        }
                        var templateDraft by remember(currentTemplate) { mutableStateOf(currentTemplate) }
                        var templateError by remember(currentTemplate) { mutableStateOf<String?>(null) }
                        Text("文件名模板", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = templateDraft,
                            onValueChange = {
                                templateDraft = it
                                templateError = null
                            },
                            label = { Text(if (isBiliSource) "B站文件名模板" else "文件名模板") },
                            supportingText = {
                                val err = templateError
                                if (err != null) {
                                    Text(
                                        err,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                } else {
                                    Text(
                                        "默认 {title}，可包含标题/作者等变量",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            },
                            isError = templateError != null,
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        if (isBiliSource) {
                                            val normalized = YoutubeSettingsValidation.normalizeTemplate(
                                                templateDraft,
                                                "{title}"
                                            )
                                            downloadSettings.copy(
                                                biliVideoNameTemplate = normalized,
                                                biliAudioNameTemplate = normalized,
                                                biliMixedNameTemplate = normalized
                                            )
                                        } else {
                                            val normalized =
                                                YoutubeSettingsValidation.normalizeYoutubeOutputTemplate(
                                                    templateDraft
                                                )
                                            downloadSettings.copy(
                                                youtubeOutputTemplate = normalized,
                                                youtubeAudioOutputTemplate = normalized
                                            )
                                        }
                                    }.onSuccess { updated ->
                                        templateError = null
                                        onDownloadSettingsChange(updated)
                                    }.onFailure { failure ->
                                        templateError = failure.message ?: "文件名模板无效"
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("保存模板")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCutDialog) {
        CutRangeDialog(
            initialStart = downloadSettings.videoClipStart,
            initialEnd = downloadSettings.videoClipEnd,
            onDismiss = { showCutDialog = false },
            onConfirm = { start, end ->
                onDownloadSettingsChange(downloadSettings.copy(videoClipStart = start, videoClipEnd = end))
                showCutDialog = false
            }
        )
    }


}

private data class FormatBottomBarModel(
    val primary: String,
    val secondary: String,
    val buttonText: String,
    val enabled: Boolean,
    val onConfirm: () -> Unit
)

private data class ToggleChipItem(
    val label: String,
    val checked: Boolean,
    val onChange: (Boolean) -> Unit
)

@Composable
private fun ToggleChipGrid(chips: List<ToggleChipItem>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowItems.forEach { item ->
                    FilterChip(
                        selected = item.checked,
                        onClick = { item.onChange(!item.checked) },
                        label = {
                            Text(
                                item.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = if (item.checked) {
                            {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            null
                        },
                        shape = MaterialTheme.shapes.small,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        border = null,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = null,
        shape = androidx.compose.foundation.shape.CircleShape,
        modifier = Modifier.heightIn(min = 32.dp)
    )
}

@Composable
private fun SaveLocationRow() {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val settingsStore = remember(context) { AppSettingsStore(context) }
    val downloadTreeUri by settingsStore.downloadTreeUri.collectAsState(initial = null)
    val freeSpace = remember(context) {
        runCatching {
            val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
            humanSize(StatFs(baseDir.absolutePath).availableBytes)
        }.getOrNull()
    }
    val treeLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            scope.launch { settingsStore.setDownloadTreeUri(uri.toString()) }
        }
    }
    val dirLabel = when {
        !downloadTreeUri.isNullOrBlank() -> Uri.parse(downloadTreeUri).lastPathSegment?.substringAfterLast(':')?.let { "Download / $it" } ?: "已授权目录"
        android.os.Build.VERSION.SDK_INT >= 29 -> "/storage/emulated/0/Download/BiliAndYtDownload"
        else -> "应用专属下载目录"
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            onClick = { treeLauncher.launch(null) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("保存目录（点击更换）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(dirLabel, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (freeSpace != null) {
            Text("可用空间：$freeSpace", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp))
        }
    }
}

@Composable
private fun CollapsibleCard(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    alwaysVisible: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                onClick = { onExpandedChange(!expanded) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = if (expanded) "收起" else "展开",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (alwaysVisible != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    content = alwaysVisible
                )
            }
            if (expanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

private fun biliCodecPreferenceLabel(codec: String): String = when (codec) {
    "avc" -> "H.264"
    "hevc" -> "H.265"
    "av1" -> "AV1"
    else -> "自动"
}

private fun isYoutubeUrl(value: String): Boolean {
    val uri = runCatching { URI(value) }.getOrNull() ?: return false
    val host = uri.host.orEmpty().lowercase()
    val scheme = uri.scheme?.lowercase()
    return (scheme == "http" || scheme == "https") &&
        (host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com"))
}

private fun hasPlaylistId(value: String): Boolean =
    runCatching {
        URI(value).rawQuery.orEmpty().split("&").any { part ->
            part.substringBefore("=") == "list" && part.substringAfter("=", "").isNotBlank()
        }
    }.getOrDefault(false)

private fun hasVideoId(value: String): Boolean =
    runCatching {
        val uri = URI(value)
        val host = uri.host.orEmpty().lowercase()
        if (host == "youtu.be") {
            uri.path.orEmpty().substringAfterLast('/').matches(Regex("[A-Za-z0-9_-]{6,64}"))
        } else {
            uri.rawQuery.orEmpty().split("&").any { part ->
                part.substringBefore("=") == "v" &&
                    part.substringAfter("=", "").matches(Regex("[A-Za-z0-9_-]{6,64}"))
            }
        }
    }.getOrDefault(false)

internal fun durationLabel(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remaining = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remaining)
    else "%d:%02d".format(minutes, remaining)
}

@Preview(showBackground = true)
@Composable
private fun FormatSelectionPreview() {
    BiliAndYtTheme {
        FormatSelectionScreen(
            sourceText = "https://www.bilibili.com/video/BV1xx411c7mD",
            defaultQuality = "1080P",
            downloadSettings = YoutubeDownloadSettings(),
            onDownloadSettingsChange = {},
            onBack = {},
            onProbeYoutube = { error("Preview does not probe network") },
            onProbeYoutubePlaylist = { error("Preview does not probe network") },
            onSearchYtDlp = { error("Preview does not search") },
            onProbeYtDlpBatch = { _, _ -> emptyList() },
            onEnqueueBatch = { _, _ -> },
            onEnqueueYoutubePlaylist = { _, _ -> },
            onProbeBilibili = { error("Preview does not probe network") },
            onProbeBilibiliCollection = { error("Preview does not probe network") },
            onDownloadBilibili = { _, _, _ -> },
            onEnqueueBilibiliCollection = { _, _, _ -> },
            onDownload = { _, _, _ -> }
        )
    }
}
