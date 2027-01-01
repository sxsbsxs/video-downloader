package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.Spacing
import com.sxsbsxs.biliandyt.ui.components.SectionCard
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCut
import com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings
import com.sxsbsxs.biliandyt.domain.media.MediaMetadata
import com.sxsbsxs.biliandyt.engine.bilibili.BiliMediaInfo
import com.sxsbsxs.biliandyt.engine.bilibili.BiliCollectionInfo
import com.sxsbsxs.biliandyt.engine.bilibili.model.BiliQualityCatalog
import com.sxsbsxs.biliandyt.engine.LinkInputParser
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpFormatChoices
import com.sxsbsxs.biliandyt.engine.ytdlp.model.YtDlpPlaylistEntry
import com.sxsbsxs.biliandyt.engine.ytdlp.model.YtDlpPlaylistInfo
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpBatchProbeResult
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpBatchSelection
import com.sxsbsxs.biliandyt.ui.theme.BiliAndYtTheme
import java.net.URI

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

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        when {
                            searchQuery != null -> "搜索结果"
                            links.size > 1 -> "批量下载"
                            biliCollectionUrl != null -> "选择合集条目"
                            else -> "下载选项"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        bottomBar = {
            val isAudioMode = downloadSettings.downloadMode == YoutubeDownloadSettings.AUDIO_ONLY
            val chosenChoice = visibleChoices.firstOrNull { it.selector == selectedSelector }
            val biliCodecLabel = when (downloadSettings.preferredVideoCodec) {
                "avc" -> "H.264"
                "hevc" -> "H.265"
                "av1" -> "AV1"
                else -> "自动"
            }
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
                    primary = selectedBiliQuality?.label ?: "自动画质",
                    secondary = "已选 ${selectedBiliPages.size} 个分P · 编码 $biliCodecLabel",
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
                        probeUrl != null || genericVideoUrl != null ->
                            chosenChoice?.displayName ?: if (isAudioMode) "自动最佳音频" else "自动最佳画质"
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
                        modifier = Modifier.height(48.dp),
                        shape = MaterialTheme.shapes.medium,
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
            verticalArrangement = Arrangement.spacedBy(Spacing.regular)
        ) {
            if (links.size > 1) {
                item {
                    SectionCard(
                        title = "媒体信息",
                        supportingText = "批量来源 · ${links.size} 条有效链接 · 已选 ${selectedBatchUrls.size} / $batchQueueableSourceCount 条可批量处理来源 · 自动最高画质"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            links.take(4).forEachIndexed { index, link ->
                                Text(
                                    "${index + 1}. $link",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (links.size > 4) {
                                Text(
                                    "另有 ${links.size - 4} 条链接",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Spacer(Modifier.weight(1f))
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
                            ) { Text("全选成功项") }
                            TextButton(
                                onClick = { selectedBatchUrls = emptySet() },
                                enabled = selectedBatchUrls.isNotEmpty(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("清空") }
                        }
                    }
                }
                if (probingBatch) {
                    item {
                        ProbeLoadingCard(
                            "正在逐条读取媒体信息",
                            "已完成 ${batchResults.size} / ${batchYtDlpUrls.size} 条"
                        )
                    }
                }
                batchError?.let { message ->
                    item {
                        ProbeErrorCard("批量解析失败", message) { batchProbeAttempt += 1 }
                    }
                }
                batchBilibiliVideoUrls.forEach { source ->
                    item(key = "batch-bili-$source") {
                        BatchNativeLinkRow(
                            sourceUrl = source,
                            selected = source in selectedBatchUrls,
                            onCheckedChange = { checked ->
                                selectedBatchUrls = if (checked) selectedBatchUrls + source else selectedBatchUrls - source
                            }
                        )
                    }
                }
                batchBilibiliCollectionUrls.forEach { source ->
                    item(key = "batch-bili-collection-$source") {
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
                }
                batchResults.forEach { result ->
                    item(key = "batch-ytdlp-${result.sourceUrl}") {
                        BatchYtDlpResultRow(
                            result = result,
                            selected = result.sourceUrl in selectedBatchUrls,
                            onCheckedChange = { checked ->
                                selectedBatchUrls = if (checked) selectedBatchUrls + result.sourceUrl
                                else selectedBatchUrls - result.sourceUrl
                            }
                        )
                    }
                }
            }

            if (youtubeUrl != null && hasPlaylistId(youtubeUrl) && hasVideoId(youtubeUrl)) {
                item {
                    SectionCard(title = "下载范围") {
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

            if ((playlistUrl != null || searchQuery != null) &&
                (playlist != null || probingPlaylist || playlistError != null)
            ) {
                if (searchQuery != null) {
                    item {
                        Text(
                            "搜索关键词：$searchQuery",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                item {
                    when {
                        probingPlaylist -> ProbeLoadingCard(
                            if (searchQuery != null) "正在搜索媒体…" else "正在展开播放列表…"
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
                playlist?.let { data ->
                    item {
                        SectionCard(
                            title = "选择视频",
                            supportingText = "已选 ${selectedPlaylistEntries.size} / ${data.entries.size} 条 · 已预读 ${data.entries.count { !it.formatSelector.isNullOrBlank() }} 条格式"
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { selectedEntryIds = data.entries.map { it.id }.toSet() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("全选") }
                                TextButton(
                                    onClick = { selectedEntryIds = emptySet() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("清空") }
                            }
                        }
                    }
                    data.entries.forEach { entry ->
                        item(key = entry.id) {
                            PlaylistEntryRow(
                                entry = entry,
                                checked = entry.id in selectedEntryIds,
                                onCheckedChange = { checked ->
                                    selectedEntryIds = if (checked) selectedEntryIds + entry.id else selectedEntryIds - entry.id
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
                        item {
                            Text(
                                "共 ${data.totalEntries} 条，当前展示前 ${data.entries.size} 条",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            } else if (biliCollectionUrl != null) {
                item {
                    when {
                        probingBiliCollection -> ProbeLoadingCard("正在展开媒体列表…")
                        biliCollectionError != null -> ProbeErrorCard("列表解析失败", biliCollectionError.orEmpty()) {
                            biliCollection = null
                            selectedBiliCollectionAids = emptySet()
                            biliCollectionAttempt += 1
                        }
                        biliCollection != null -> BiliCollectionSummary(biliCollection!!)
                    }
                }
                biliCollection?.let { data ->
                    item {
                        SectionCard(
                            title = "选择视频",
                            supportingText = "已选 ${selectedBiliCollectionEntries.size} / ${data.entries.size} 条"
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { selectedBiliCollectionAids = data.entries.map { it.aid }.toSet() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("全选") }
                                TextButton(
                                    onClick = { selectedBiliCollectionAids = emptySet() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("清空") }
                            }
                        }
                    }
                    data.entries.forEach { entry ->
                        item(key = entry.aid) {
                            BiliCollectionEntryRow(entry, entry.aid in selectedBiliCollectionAids) { checked ->
                                selectedBiliCollectionAids = if (checked) selectedBiliCollectionAids + entry.aid
                                else selectedBiliCollectionAids - entry.aid
                            }
                        }
                    }
                    if (data.totalEntries > data.entries.size) {
                        item {
                            Text(
                                "共 ${data.totalEntries} 条，已展开 ${data.entries.size} 条",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            } else if (biliVideoUrl != null) {
                item {
                    when {
                        probingBiliMedia -> ProbeLoadingCard("正在解析媒体信息…")
                        biliMediaError != null -> ProbeErrorCard("媒体解析失败", biliMediaError.orEmpty()) {
                            biliMedia = null
                            selectedBiliPages = emptySet()
                            biliMediaAttempt += 1
                        }
                        biliMedia != null -> BiliMediaSummary(biliMedia!!)
                    }
                }
                biliMedia?.let { data ->
                    if (data.pages.size > 1) {
                        item {
                            SectionCard(
                                title = "视频分P",
                                supportingText = "已选 ${selectedBiliPages.size} / ${data.pages.size} 段"
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Spacer(Modifier.weight(1f))
                                    TextButton(
                                        onClick = { selectedBiliPages = data.pages.map { it.page }.toSet() },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("全选") }
                                    TextButton(
                                        onClick = { selectedBiliPages = emptySet() },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("清空") }
                                }
                            }
                        }
                        data.pages.forEach { page ->
                            item(key = "bili-page-${page.page}") {
                                val checked = page.page in selectedBiliPages
                                Surface(
                                    onClick = {
                                        selectedBiliPages = if (checked) selectedBiliPages - page.page
                                        else selectedBiliPages + page.page
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (checked) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        if (checked) 2.dp else 1.dp,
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
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "P${page.page} · ${page.part}",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                durationLabel(page.durationSeconds),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionCard(
                            title = "画质与格式",
                            supportingText = "选择本次下载使用的 B 站清晰度"
                        ) {
                            if (data.qualities.isEmpty()) {
                                Text(
                                    "未获取到可用画质列表",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            data.qualities.forEach { quality ->
                                val selected = selectedBiliQn == quality.qn
                                Surface(
                                    onClick = { selectedBiliQn = quality.qn },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        RadioButton(selected = selected, onClick = null)
                                        Column(
                                            Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    quality.label,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                MediaMetaTag("QN ${quality.qn}")
                                                if (quality.needLogin) {
                                                    MediaMetaTag("需登录")
                                                }
                                            }
                                            Text(
                                                "轨道编码偏好：${biliCodecPreferenceLabel(downloadSettings.preferredVideoCodec)}",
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

                    item {
                        SectionCard(
                            title = "本次下载设置",
                            supportingText = "仅作用于本次任务，不修改全局默认设置"
                        ) {
                            Text("编码偏好", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "视频编码偏好（下载轨道）",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val codecChoices = listOf(
                                "avc" to "H.264",
                                "hevc" to "H.265",
                                "av1" to "AV1",
                                "any" to "自动"
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                codecChoices.forEachIndexed { index, (key, label) ->
                                    SegmentedButton(
                                        selected = downloadSettings.preferredVideoCodec == key,
                                        onClick = {
                                            onDownloadSettingsChange(downloadSettings.copy(preferredVideoCodec = key))
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = codecChoices.size
                                        ),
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
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("字幕与封面", style = MaterialTheme.typography.titleSmall)
                            SettingsOptionRow(
                                "下载封面",
                                "保存原视频封面图片。",
                                downloadSettings.biliDownloadCover
                            ) {
                                onDownloadSettingsChange(downloadSettings.copy(biliDownloadCover = it))
                            }
                            SettingsOptionRow(
                                "下载弹幕",
                                "保存原始 XML 弹幕文件。",
                                downloadSettings.biliDownloadDanmaku
                            ) {
                                onDownloadSettingsChange(downloadSettings.copy(biliDownloadDanmaku = it))
                            }
                            SettingsOptionRow(
                                "下载字幕",
                                "保存源站提供的字幕文件。",
                                downloadSettings.biliDownloadSubtitles
                            ) {
                                onDownloadSettingsChange(downloadSettings.copy(biliDownloadSubtitles = it))
                            }
                        }
                    }
                }
            } else if (probeUrl != null || genericVideoUrl != null) {
                item {
                    when {
                        probingVideo -> ProbeLoadingCard("正在解析媒体信息…")
                        probeError != null -> ProbeErrorCard("视频信息读取失败", probeError.orEmpty()) {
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

                if (media != null) {
                    item {
                        SectionCard(
                            title = "模式选择",
                            supportingText = "视频模式下载画面与声音（自动合并音轨），音频模式仅提取音轨"
                        ) {
                            YoutubeDownloadModeTabs(
                                selectedMode = downloadSettings.downloadMode,
                                onModeChange = { mode ->
                                    onDownloadSettingsChange(downloadSettings.copy(downloadMode = mode))
                                }
                            )
                        }
                    }

                    item {
                        val isVideo = downloadSettings.downloadMode == YoutubeDownloadSettings.VIDEO
                        SectionCard(
                            title = "画质与格式",
                            supportingText = "选择清晰度与封装格式，或保持自动最佳"
                        ) {
                            Surface(
                                onClick = { selectedSelector = null },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = if (selectedSelector == null) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (selectedSelector == null) 2.dp else 1.dp,
                                    if (selectedSelector == null) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RadioButton(selected = selectedSelector == null, onClick = null)
                                    Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                "自动选择最佳画质",
                                                style = MaterialTheme.typography.titleMedium,
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            MediaMetaTag(if (isVideo) "自动" else "音频")
                                        }
                                        Text(
                                            "自动匹配最佳视频与音轨",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (resolutionOptions.size > 1 && isVideo) {
                                Text("分辨率筛选", style = MaterialTheme.typography.titleSmall)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    item {
                                        FilterChip(
                                            selected = selectedHeight == null,
                                            onClick = { selectedHeight = null },
                                            label = { Text("全部") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                    items(resolutionOptions) { height ->
                                        FilterChip(
                                            selected = selectedHeight == height,
                                            onClick = { selectedHeight = height; selectedSelector = null },
                                            label = { Text(height.toString() + "P") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }

                            if (codecOptions.size > 1) {
                                Text("编码筛选", style = MaterialTheme.typography.titleSmall)
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    item {
                                        FilterChip(
                                            selected = selectedCodec == "all",
                                            onClick = { selectedCodec = "all" },
                                            label = { Text("全部") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                    items(codecOptions) { codec ->
                                        FilterChip(
                                            selected = selectedCodec == codec,
                                            onClick = { selectedCodec = codec },
                                            label = { Text(codec) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (selectedSelector == null) "自动最佳" else "手动选择",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Box {
                                    TextButton(
                                        onClick = { formatSortExpanded = true },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("排序：$formatSortLabel")
                                    }
                                    DropdownMenu(
                                        expanded = formatSortExpanded,
                                        onDismissRequest = { formatSortExpanded = false }
                                    ) {
                                        listOf(
                                            "quality" to "画质优先",
                                            "size" to "文件大小",
                                            "container" to "容器",
                                            "codec" to "编码",
                                            "id" to "格式 ID"
                                        ).forEach { (value, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    formatSort = value
                                                    formatSortExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (filteredChoices.isNotEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        filteredChoices.forEach { choice ->
                                            YoutubeFormatRow(
                                                choice = choice,
                                                selected = selectedSelector == choice.selector
                                            ) {
                                                selectedSelector = choice.selector
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    "没有可选格式，可直接使用自动模式。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        val isVideo = downloadSettings.downloadMode == YoutubeDownloadSettings.VIDEO
                        var showCutDialog by remember { mutableStateOf(false) }
                        SectionCard(
                            title = "本次下载设置",
                            supportingText = "仅作用于本次任务，不修改全局默认设置"
                        ) {
                            if (isVideo) {
                                Text("容器与转码", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    YoutubeDownloadSettings.containers.forEach { container ->
                                        val selected = downloadSettings.container == container
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                onDownloadSettingsChange(downloadSettings.copy(container = container))
                                            },
                                            label = { Text(container.uppercase()) },
                                            leadingIcon = if (selected) {
                                                {
                                                    Icon(
                                                        Icons.Outlined.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                                    )
                                                }
                                            } else null,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            border = BorderStroke(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }

                            Text("字幕与封面", style = MaterialTheme.typography.titleSmall)
                            if (isVideo) {
                                SettingsOptionRow("内嵌字幕", "将字幕轨道封装进视频文件", downloadSettings.embedSubtitles) {
                                    onDownloadSettingsChange(downloadSettings.copy(embedSubtitles = it))
                                }
                                SettingsOptionRow("保存字幕", "额外导出独立字幕文件", downloadSettings.writeSubtitles) {
                                    onDownloadSettingsChange(downloadSettings.copy(writeSubtitles = it))
                                }
                                SettingsOptionRow("自动字幕", "下载平台自动生成的字幕", downloadSettings.writeAutoSubtitles) {
                                    onDownloadSettingsChange(downloadSettings.copy(writeAutoSubtitles = it))
                                }
                            }
                            SettingsOptionRow("内嵌封面", "将封面图片嵌入媒体文件", downloadSettings.embedThumbnail) {
                                onDownloadSettingsChange(downloadSettings.copy(embedThumbnail = it))
                            }
                            SettingsOptionRow("保存封面图", "额外保存独立封面图片文件", downloadSettings.writeThumbnail) {
                                onDownloadSettingsChange(downloadSettings.copy(writeThumbnail = it))
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("剪辑与高级", style = MaterialTheme.typography.titleSmall)
                            if (isVideo) {
                                val clipActive = downloadSettings.videoClipStart.isNotBlank() ||
                                    downloadSettings.videoClipEnd.isNotBlank()
                                AdjustActionChip(
                                    label = if (clipActive) "裁剪 ${downloadSettings.videoClipStart.ifBlank { "0" }}–${downloadSettings.videoClipEnd.ifBlank { "末" }}"
                                    else "裁剪片段",
                                    highlighted = clipActive,
                                    icon = Icons.Outlined.ContentCut,
                                    onClick = { showCutDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                SettingsOptionRow("SponsorBlock", "标记或跳过视频中的赞助片段", downloadSettings.sponsorBlock) {
                                    onDownloadSettingsChange(downloadSettings.copy(sponsorBlock = it))
                                }
                                SettingsOptionRow("按章节拆分", "按视频章节拆分输出文件", downloadSettings.splitByChapters) {
                                    onDownloadSettingsChange(downloadSettings.copy(splitByChapters = it))
                                }
                            }
                            SettingsOptionRow("元数据", "嵌入标题、作者等媒体信息", downloadSettings.embedMetadata) {
                                onDownloadSettingsChange(downloadSettings.copy(embedMetadata = it))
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
                }
            } else {
                item {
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
    }
}

private data class FormatBottomBarModel(
    val primary: String,
    val secondary: String,
    val buttonText: String,
    val enabled: Boolean,
    val onConfirm: () -> Unit
)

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
