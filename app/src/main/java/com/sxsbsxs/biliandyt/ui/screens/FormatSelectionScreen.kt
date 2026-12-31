package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.AppRadii
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.theme.Spacing
import com.sxsbsxs.biliandyt.ui.components.QualityChip
import com.sxsbsxs.biliandyt.ui.components.SectionCard
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCut
import com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings
import com.sxsbsxs.biliandyt.data.settings.YoutubeSettingsValidation
import com.sxsbsxs.biliandyt.domain.media.MediaKind
import com.sxsbsxs.biliandyt.domain.media.MediaMetadata
import com.sxsbsxs.biliandyt.engine.bilibili.BiliMediaInfo
import com.sxsbsxs.biliandyt.engine.bilibili.BiliCollectionInfo
import com.sxsbsxs.biliandyt.engine.bilibili.model.BiliQualityCatalog
import com.sxsbsxs.biliandyt.engine.LinkInputParser
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpFormatChoice
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpFormatChoices
import com.sxsbsxs.biliandyt.engine.ytdlp.model.YtDlpPlaylistEntry
import com.sxsbsxs.biliandyt.engine.ytdlp.model.YtDlpPlaylistInfo
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpBatchProbeResult
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpBatchSelection
import com.sxsbsxs.biliandyt.ui.components.PrimaryButton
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
                    Modifier.fillMaxWidth().heightIn(min = Dimens.d62).padding(horizontal = Dimens.d10, vertical = Dimens.d4),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
                    }
                    Spacer(Modifier.width(Dimens.d4))
                    Text(
                        when {
                            searchQuery != null -> "搜索结果"
                            links.size > 1 -> "批量下载"
                            biliCollectionUrl != null -> "选择合集条目"
                            else -> "下载选项"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = Dimens.d14,
                shape = RoundedCornerShape(topStart = AppRadii.large, topEnd = AppRadii.large)
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .padding(start = Dimens.d16, end = Dimens.d16, top = Dimens.d12, bottom = Dimens.d14)
                ) {
                    when {
                        playlist != null -> PrimaryButton(
                            "加入 " + selectedPlaylistEntries.size + " 条任务",
                            { onEnqueueYoutubePlaylist(selectedPlaylistEntries, selectedQuality) },
                            Modifier.fillMaxWidth(),
                            enabled = !probingPlaylist && selectedPlaylistEntries.isNotEmpty()
                        )
                        links.size > 1 -> PrimaryButton(
                            "加入 " + selectedBatchUrls.size + " 条任务",
                            {
                                onEnqueueBatch(
                                    selectedBatchUrls.toList(),
                                    YtDlpBatchSelection.successfulFor(selectedBatchUrls, batchResults)
                                )
                            },
                            Modifier.fillMaxWidth(),
                            enabled = !probingBatch && selectedBatchUrls.isNotEmpty()
                        )
                        biliCollectionUrl != null -> PrimaryButton(
                            "加入 " + selectedBiliCollectionEntries.size + " 条下载任务",
                            {
                                onEnqueueBilibiliCollection(
                                    selectedBiliCollectionEntries,
                                    selectedQuality,
                                    biliCollection?.uploader
                                )
                            },
                            Modifier.fillMaxWidth(),
                            enabled = !probingBiliCollection && selectedBiliCollectionEntries.isNotEmpty()
                        )
                        biliVideoUrl != null -> PrimaryButton(
                            "加入 " + selectedBiliPages.size + " 个分P" +
                                (selectedBiliQuality?.let { " · " + it.label } ?: " · 自动画质"),
                            {
                                val urls = biliMedia?.let { info ->
                                    selectedBiliPages.sorted().map { buildBiliPageUrl(info.webpageUrl, it) }
                                }.orEmpty()
                                onDownloadBilibili(urls, selectedBiliQn.toString(), requireNotNull(biliMedia))
                            },
                            Modifier.fillMaxWidth(),
                            enabled = !probingBiliMedia && selectedBiliPages.isNotEmpty() && selectedBiliQn > 0
                        )
                        (playlistUrl != null || searchQuery != null) && (probingPlaylist || playlistError != null) -> PrimaryButton(
                            when {
                                probingPlaylist && searchQuery != null -> "正在搜索…"
                                probingPlaylist -> "正在解析播放列表…"
                                searchQuery != null -> "搜索失败"
                                else -> "播放列表解析失败"
                            },
                            {},
                            Modifier.fillMaxWidth(),
                            enabled = false
                        )
                        else -> PrimaryButton(
                            if (probeUrl != null || genericVideoUrl != null) {
                                val formatLabel = if (selectedSelector == null) {
                                    "自动最佳画质"
                                } else {
                                    visibleChoices.firstOrNull { it.selector == selectedSelector }?.displayName ?: "手动格式"
                                }
                                "加入下载队列 · " + formatLabel
                            } else if (links.size > 1) {
                                "加入 " + links.size + " 条任务"
                            } else {
                                "请先输入链接或搜索关键词"
                            },
                            { onDownload(defaultQuality, selectedSelector, media) },
                            Modifier.fillMaxWidth(),
                            enabled = links.isNotEmpty() && !probingVideo &&
                                (media != null || (links.size > 1 && probeUrl == null))
                        )
                    }
                }
            }
        }
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            contentPadding = PaddingValues(Dimens.d16),
            verticalArrangement = Arrangement.spacedBy(Dimens.d16)
        ) {
        item {
            Surface(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.padding(Dimens.d16), verticalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                    if (searchQuery != null) {
                        Text("媒体搜索", style = MaterialTheme.typography.titleMedium)
                        Text(searchQuery, style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(if (links.size > 1) "批量来源" else "媒体来源", style = MaterialTheme.typography.titleMedium)
                        Text(links.size.toString() + " 条有效链接", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        links.take(4).forEachIndexed { index, link ->
                            Text("${index + 1}. $link", style = MaterialTheme.typography.bodySmall,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (links.size > 4) Text("另有 ${links.size - 4} 条链接",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (links.size > 1) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("逐条解析结果", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "已选 ${selectedBatchUrls.size} / ${batchQueueableSourceCount} 条可批量处理来源 · 自动最高画质",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            selectedBatchUrls = batchBilibiliVideoUrls.toSet() +
                                YtDlpBatchSelection.successfulFor(
                                    batchResults.map { it.sourceUrl },
                                    batchResults
                                ).map { it.sourceUrl }
                        },
                        enabled = !probingBatch
                    ) { Text("全选成功项") }
                    TextButton(
                        onClick = { selectedBatchUrls = emptySet() },
                        enabled = selectedBatchUrls.isNotEmpty()
                    ) { Text("清空") }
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
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(Modifier.padding(Dimens.d14), verticalArrangement = Arrangement.spacedBy(Dimens.d4)) {
                            Text("媒体合集/列表", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "合集请单独打开解析。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(source, style = MaterialTheme.typography.labelSmall,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                    Text("下载范围", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                        FilterChip(selected = youtubeScope == "VIDEO", onClick = { youtubeScope = "VIDEO" }, label = { Text("仅当前视频") })
                        FilterChip(selected = youtubeScope == "PLAYLIST", onClick = { youtubeScope = "PLAYLIST" }, label = { Text("整个播放列表") })
                    }
                }
            }
        }

        if ((playlistUrl != null || searchQuery != null) &&
            (playlist != null || probingPlaylist || playlistError != null)
        ) {
            item {
                when {
                    probingPlaylist -> ProbeLoadingCard(
                        if (searchQuery != null) "正在搜索媒体" else "正在展开播放列表",
                        if (searchQuery != null) "正在读取结果…" else "正在读取列表…"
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
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("选择视频", style = MaterialTheme.typography.titleLarge)
                            Text("已选 ${selectedPlaylistEntries.size} / ${data.entries.size} 条",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { selectedEntryIds = data.entries.map { it.id }.toSet() }) { Text("全选") }
                        TextButton(onClick = { selectedEntryIds = emptySet() }) { Text("清空") }
                    }
                }
                item {
                    Text(
                        "已预读 ${data.entries.count { !it.formatSelector.isNullOrBlank() }} 条格式",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                    item { Text("共 ${data.totalEntries} 条，当前展示前 ${data.entries.size} 条",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        } else if (biliCollectionUrl != null) {
            item {
                when {
                    probingBiliCollection -> ProbeLoadingCard("正在展开媒体列表", "正在读取列表…")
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
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("选择视频", style = MaterialTheme.typography.titleLarge)
                            Text("已选 ${selectedBiliCollectionEntries.size} / ${data.entries.size} 条",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { selectedBiliCollectionAids = data.entries.map { it.aid }.toSet() }) { Text("全选") }
                        TextButton(onClick = { selectedBiliCollectionAids = emptySet() }) { Text("清空") }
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
                    item { Text("共 ${data.totalEntries} 条，已展开 ${data.entries.size} 条",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        } else if (biliVideoUrl != null) {
            item {
                when {
                    probingBiliMedia -> ProbeLoadingCard("正在读取媒体信息", "正在读取可用清晰度和媒体信息。")
                    biliMediaError != null -> ProbeErrorCard("媒体解析失败", biliMediaError.orEmpty()) {
                        biliMedia = null
                        selectedBiliPages = emptySet()
                        biliMediaAttempt += 1
                    }
                    biliMedia != null -> BiliMediaSummary(biliMedia!!)
                }
            }
            biliMedia?.let { data ->
                item {
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(Modifier.padding(Dimens.d14), verticalArrangement = Arrangement.spacedBy(Dimens.d10)) {
                            Text("本次下载附加内容", style = MaterialTheme.typography.titleMedium)
                            SettingsOptionRow("下载封面", "保存原视频封面图片。", downloadSettings.biliDownloadCover) {
                                onDownloadSettingsChange(downloadSettings.copy(biliDownloadCover = it))
                            }
                            SettingsOptionRow("下载弹幕", "保存原始 XML 弹幕文件。", downloadSettings.biliDownloadDanmaku) {
                                onDownloadSettingsChange(downloadSettings.copy(biliDownloadDanmaku = it))
                            }
                            SettingsOptionRow("下载字幕", "保存源站提供的字幕文件。", downloadSettings.biliDownloadSubtitles) {
                                onDownloadSettingsChange(downloadSettings.copy(biliDownloadSubtitles = it))
                            }
                            Text("编码偏好", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d6)) {
                                listOf("avc" to "H.264", "hevc" to "H.265", "av1" to "AV1", "any" to "自动").forEach { (key, label) ->
                                    FilterChip(selected = downloadSettings.preferredVideoCodec == key,
                                        onClick = { onDownloadSettingsChange(downloadSettings.copy(preferredVideoCodec = key)) },
                                        label = { Text(label) })
                                }
                            }
                        }
                    }
                }
                if (data.pages.size > 1) {
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("视频分P", style = MaterialTheme.typography.titleLarge)
                                Text("已选 ${selectedBiliPages.size} / ${data.pages.size} 段",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { selectedBiliPages = data.pages.map { it.page }.toSet() }) { Text("全选") }
                            TextButton(onClick = { selectedBiliPages = emptySet() }) { Text("清空") }
                        }
                    }
                    data.pages.forEach { page ->
                        item(key = "bili-page-${page.page}") {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = page.page in selectedBiliPages, onCheckedChange = { checked ->
                                    selectedBiliPages = if (checked) selectedBiliPages + page.page else selectedBiliPages - page.page
                                })
                                Column(Modifier.weight(1f)) {
                                    Text("P${page.page} · ${page.part}", style = MaterialTheme.typography.titleSmall)
                                    Text(durationLabel(page.durationSeconds), style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        } else if (probeUrl != null || genericVideoUrl != null) {
            item {
                when {
                    probingVideo -> ProbeLoadingCard("正在读取媒体信息", "正在识别媒体信息…")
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
                    val isVideo = downloadSettings.downloadMode == YoutubeDownloadSettings.VIDEO
                    var showCutDialog by remember { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.d10)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
                                Text("调整下载", style = MaterialTheme.typography.titleMedium)
                                Text("下载设置 · 调整本次输出选项", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d18)) {
                            listOf(
                                YoutubeDownloadSettings.VIDEO to "视频",
                                YoutubeDownloadSettings.AUDIO_ONLY to "音频"
                            ).forEach { (mode, label) ->
                                val selected = downloadSettings.downloadMode == mode
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        onDownloadSettingsChange(downloadSettings.copy(downloadMode = mode))
                                    }.padding(vertical = Dimens.d6)
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(Dimens.d5))
                                    Surface(
                                        modifier = Modifier.width(Dimens.d24).height(Dimens.d3),
                                        shape = AppShapes.small,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else Color.Transparent
                                    ) {}
                                }
                            }
                        }
                        Surface(
                            Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        ) {
                            Column(Modifier.padding(Dimens.d12)) {
                                if (isVideo) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                                        AdjustToggleChip("内嵌字幕", downloadSettings.embedSubtitles, {
                                            onDownloadSettingsChange(downloadSettings.copy(embedSubtitles = it))
                                        }, modifier = Modifier.weight(1f))
                                        AdjustToggleChip("保存字幕", downloadSettings.writeSubtitles, {
                                            onDownloadSettingsChange(downloadSettings.copy(writeSubtitles = it))
                                        }, modifier = Modifier.weight(1f))
                                        AdjustToggleChip("自动字幕", downloadSettings.writeAutoSubtitles, {
                                            onDownloadSettingsChange(downloadSettings.copy(writeAutoSubtitles = it))
                                        }, modifier = Modifier.weight(1f))
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                                        AdjustToggleChip("SponsorBlock", downloadSettings.sponsorBlock, {
                                            onDownloadSettingsChange(downloadSettings.copy(sponsorBlock = it))
                                        }, modifier = Modifier.weight(1f))
                                        AdjustToggleChip("按章节拆分", downloadSettings.splitByChapters, {
                                            onDownloadSettingsChange(downloadSettings.copy(splitByChapters = it))
                                        }, modifier = Modifier.weight(1f))
                                        AdjustToggleChip("内嵌封面", downloadSettings.embedThumbnail, {
                                            onDownloadSettingsChange(downloadSettings.copy(embedThumbnail = it))
                                        }, modifier = Modifier.weight(1f))
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                                        AdjustToggleChip("保存封面图", downloadSettings.writeThumbnail, {
                                            onDownloadSettingsChange(downloadSettings.copy(writeThumbnail = it))
                                        }, modifier = Modifier.weight(1f))
                                        AdjustToggleChip("元数据", downloadSettings.embedMetadata, {
                                            onDownloadSettingsChange(downloadSettings.copy(embedMetadata = it))
                                        }, modifier = Modifier.weight(1f))
                                        val clipActive = downloadSettings.videoClipStart.isNotBlank() || downloadSettings.videoClipEnd.isNotBlank()
                                        AdjustActionChip(
                                            label = if (clipActive) "裁剪 ${downloadSettings.videoClipStart.ifBlank { "0" }}–${downloadSettings.videoClipEnd.ifBlank { "末" }}"
                                            else "裁剪片段",
                                            highlighted = clipActive,
                                            icon = Icons.Outlined.ContentCut,
                                            onClick = { showCutDialog = true },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                                        AdjustToggleChip("内嵌封面", downloadSettings.embedThumbnail, {
                                            onDownloadSettingsChange(downloadSettings.copy(embedThumbnail = it))
                                        }, modifier = Modifier.weight(1f))
                                        AdjustToggleChip("保存封面图", downloadSettings.writeThumbnail, {
                                            onDownloadSettingsChange(downloadSettings.copy(writeThumbnail = it))
                                        }, modifier = Modifier.weight(1f))
                                        AdjustToggleChip("元数据", downloadSettings.embedMetadata, {
                                            onDownloadSettingsChange(downloadSettings.copy(embedMetadata = it))
                                        }, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        if (isVideo) {
                            SectionCard(title = "容器", supportingText = "选择视频与音轨合并后的封装格式") {
                                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d6), verticalAlignment = Alignment.CenterVertically) {
                                    YoutubeDownloadSettings.containers.forEach { container ->
                                        val selected = downloadSettings.container == container
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onDownloadSettingsChange(downloadSettings.copy(container = container)) },
                                            label = { Text(container.uppercase()) },
                                            leadingIcon = if (selected) { { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) } } else null,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            border = BorderStroke(
                                                if (selected) Dimens.d1_5 else Dimens.d1,
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        )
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
            }
            if (media != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.d10)) {
                        Text("画质与格式", style = MaterialTheme.typography.headlineSmall)
                        Surface(
                            onClick = { selectedSelector = null },
                            modifier = Modifier.fillMaxWidth(),
                            shape = AppShapes.large,
                            color = if (selectedSelector == null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = if (selectedSelector == null) {
                                BorderStroke(Dimens.d2, MaterialTheme.colorScheme.primary)
                            } else null
                        ) {
                            Row(
                                Modifier.padding(horizontal = Dimens.d12, vertical = Dimens.d13),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(Dimens.d24),
                                    shape = AppShapes.small,
                                    color = if (selectedSelector == null) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = BorderStroke(
                                        Dimens.d1,
                                        if (selectedSelector == null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    if (selectedSelector == null) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Check, contentDescription = "自动最佳画质已选",
                                                tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(Dimens.d16))
                                        }
                                    }
                                }
                                Spacer(Modifier.width(Dimens.d9))
                                Column(verticalArrangement = Arrangement.spacedBy(Dimens.d3)) {
                                    Text("自动选择最佳画质", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "自动匹配最佳视频与音轨",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (resolutionOptions.size > 1 && downloadSettings.downloadMode == YoutubeDownloadSettings.VIDEO) {
                            SectionCard(title = "分辨率", supportingText = "筛选可用清晰度") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.d7),
                                    contentPadding = PaddingValues(vertical = Dimens.d2)
                                ) {
                                    item {
                                        FilterChip(
                                            selected = selectedHeight == null,
                                            onClick = { selectedHeight = null },
                                            label = { Text("全部") }
                                        )
                                    }
                                    items(resolutionOptions) { height ->
                                        FilterChip(
                                            selected = selectedHeight == height,
                                            onClick = { selectedHeight = height; selectedSelector = null },
                                            label = { Text(height.toString() + "P") }
                                        )
                                    }
                                }
                            }
                        }
                        if (codecOptions.size > 1) {
                            SectionCard(title = "编码", supportingText = "按编码类型筛选可用格式") {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(Dimens.d8)) {
                                    item {
                                        QualityChip("全部", selectedCodec == "all", onClick = { selectedCodec = "all" })
                                    }
                                    items(codecOptions) { codec ->
                                        QualityChip(codec, selectedCodec == codec, onClick = { selectedCodec = codec })
                                    }
                                }
                            }
                        }
                        if (filteredChoices.isNotEmpty()) {
                            SectionCard(title = "可用格式", supportingText = "${filteredChoices.size} 种格式") {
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
                                        contentPadding = PaddingValues(horizontal = Dimens.d8)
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
                            filteredChoices.forEach { choice ->
                                YoutubeFormatRow(
                                    choice = choice,
                                    selected = selectedSelector == choice.selector
                                ) {
                                    selectedSelector = choice.selector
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
            }
        } else {
            item {
                Surface(Modifier.fillMaxWidth(), shape = AppShapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.padding(Dimens.d14), verticalArrangement = Arrangement.spacedBy(Dimens.d4)) {
                        Text("批量输入", style = MaterialTheme.typography.titleSmall)
                        Text("混合链接会分别识别来源并建立独立任务；单条链接会先读取实际可用格式。",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }


        }
    }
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
