package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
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
internal fun SettingsOptionRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun BiliMediaSummary(info: BiliMediaInfo) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            if (!info.coverUrl.isNullOrBlank()) {
                coil.compose.AsyncImage(
                    model = info.coverUrl,
                    contentDescription = info.title,
                    modifier = Modifier.fillMaxWidth().height(Dimens.d184),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
            Column(Modifier.padding(Dimens.d16), verticalArrangement = Arrangement.spacedBy(Dimens.d7)) {
                Text(info.title, style = MaterialTheme.typography.titleLarge, maxLines = 3,
                    overflow = TextOverflow.Ellipsis)
                info.uploader?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d7)) {
                    MediaMetaTag("${info.pages.size} 个分P")
                    MediaMetaTag("${info.qualities.size} 种画质")
                }
            }
        }
    }
}

@Composable
internal fun BiliCollectionSummary(info: BiliCollectionInfo) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(Dimens.d16), verticalArrangement = Arrangement.spacedBy(Dimens.d5)) {
            Text(info.title, style = MaterialTheme.typography.titleMedium)
            info.uploader?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text("${info.totalEntries} 条视频 · 已展开 ${info.entries.size} 条",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun BiliCollectionEntryRow(
    entry: com.sxsbsxs.biliandyt.engine.bilibili.model.BiliCollectionEntry,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(onClick = { onCheckedChange(!checked) }, modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,) {
        Row(Modifier.padding(horizontal = Dimens.d10, vertical = Dimens.d9), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Spacer(Modifier.width(Dimens.d8))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d3)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${entry.bvid ?: "av${entry.aid}"} · ${durationLabel(entry.durationSeconds)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

internal fun isBilibiliUrl(value: String): Boolean {
    val uri = runCatching { URI(value) }.getOrNull() ?: return false
    val host = uri.host.orEmpty().lowercase()
    return host == "bilibili.com" || host.endsWith(".bilibili.com") ||
        host == "b23.tv" || host.endsWith(".b23.tv") ||
        host == "bili2233.cn" || host.endsWith(".bili2233.cn") ||
        host == "bili2233.ch" || host.endsWith(".bili2233.ch")
}

internal fun isBiliCollectionUrl(value: String): Boolean {
    val uri = runCatching { URI(value) }.getOrNull() ?: return false
    val path = uri.path.orEmpty().lowercase()
    val query = uri.rawQuery.orEmpty()
    return path.contains("/lists/") || path.contains("collectiondetail") ||
        path.contains("seriesdetail") || path.contains("/medialist/detail/") ||
        query.contains("season_id=") || query.contains("series_id=") ||
        query.contains("media_id=") || query.contains("fid=")
}

internal fun buildBiliPageUrl(base: String, page: Int): String {
    val uri = URI(base)
    val query = uri.rawQuery.orEmpty().split("&").filter { it.isNotBlank() && it.substringBefore("=") != "p" }
        .toMutableList()
    query.add("p=$page")
    return buildString {
        append(uri.scheme).append("://").append(uri.rawAuthority).append(uri.rawPath.orEmpty())
        append("?").append(query.joinToString("&"))
        uri.rawFragment?.let { append("#").append(it) }
    }
}

@Composable
internal fun ProbeLoadingCard(title: String, detail: String? = null) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            Modifier.padding(horizontal = Dimens.d16, vertical = Dimens.d14),
            verticalArrangement = Arrangement.spacedBy(Dimens.d8)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(Dimens.d20), strokeWidth = Dimens.d2)
                Spacer(Modifier.width(Dimens.d10))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            LinearProgressIndicator(Modifier.fillMaxWidth())
            detail?.takeIf(String::isNotBlank)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun ProbeErrorCard(title: String, message: String, onRetry: () -> Unit) {
    var showTechnicalDetails by remember(message) { mutableStateOf(false) }
    val friendlyMessage = friendlyProbeErrorMessage(message)
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Column(Modifier.padding(Dimens.d16), verticalArrangement = Arrangement.spacedBy(Dimens.d8)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(friendlyMessage, style = MaterialTheme.typography.bodySmall)
            if (friendlyMessage != message) {
                TextButton(
                    onClick = { showTechnicalDetails = !showTechnicalDetails },
                    contentPadding = PaddingValues(Dimens.d0)
                ) {
                    Text(if (showTechnicalDetails) "收起错误详情" else "查看错误详情")
                }
                if (showTechnicalDetails) {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(onClick = onRetry) { Text("重新解析") }
        }
    }
}

internal fun friendlyProbeErrorMessage(message: String): String = when {
    message.contains("QuickJS-NG 运行时缺失", ignoreCase = true) ||
        message.contains("内置的 QuickJS-NG 运行时", ignoreCase = true) ->
        "当前安装包缺少可运行的 JavaScript 环境。请下载包含设备对应 CPU 架构的完整 APK 后重新安装。"
    message.contains("Requested format is not available", ignoreCase = true) ||
        message.contains("Only images are available", ignoreCase = true) ->
        "当前返回的播放器格式与解析器选择不匹配。先保持播放器客户端为“自动”并重新解析；仍失败时，可在“设置 → 高级解析”切换客户端后再试。"
    message.contains("No supported JavaScript runtime", ignoreCase = true) ||
        message.contains("JavaScript challenge", ignoreCase = true) ||
        message.contains("n challenge", ignoreCase = true) ->
        "来源网站要求完成 JavaScript 验证，但当前内置解析组件没有成功完成验证。重新解析通常无法解决，需要更新解析组件或修复运行环境。"
    message.contains("Sign in to confirm", ignoreCase = true) ||
        message.contains("not a bot", ignoreCase = true) ->
        "来源网站要求验证账号或访问环境。请确认授权凭证已保存，再重新解析；部分媒体还可能受年龄、地区或会员权限限制。"
    message.contains("HTTP Error 429", ignoreCase = true) ->
        "来源网站暂时限制了请求频率。请暂停重复解析，稍后再试。"
    message.contains("HTTP Error 403", ignoreCase = true) ->
        "来源网站拒绝了当前请求。可能是登录凭证、访问环境或媒体权限不匹配，请检查授权状态后重新解析。"
    else -> message
}

@Composable
internal fun PlaylistSummary(playlist: YtDlpPlaylistInfo) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(Dimens.d16), verticalArrangement = Arrangement.spacedBy(Dimens.d5)) {
            Text(playlist.title, style = MaterialTheme.typography.titleMedium)
            playlist.uploader?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "${playlist.entries.size} 个可识别视频 · 列表共 ${playlist.totalEntries} 条",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun PlaylistEntryRow(
    entry: YtDlpPlaylistEntry,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onFormatChange: (String, String) -> Unit
) {
    var formatMenuExpanded by remember(entry.id) { mutableStateOf(false) }
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            Modifier.padding(horizontal = Dimens.d10, vertical = Dimens.d9),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Spacer(Modifier.width(Dimens.d8))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d3)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val duration = entry.durationSeconds?.let(::durationLabel) ?: "时长未知"
                val detail = listOfNotNull(entry.uploader, duration).joinToString(" · ")
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (entry.formatOptions.isNotEmpty()) {
                    Box {
                        TextButton(onClick = { formatMenuExpanded = true }) {
                            Text("格式：${entry.formatSummary ?: entry.formatOptions.first().label}")
                        }
                        DropdownMenu(
                            expanded = formatMenuExpanded,
                            onDismissRequest = { formatMenuExpanded = false }
                        ) {
                            entry.formatOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(option.label)
                                            Text(option.detail, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        onFormatChange(option.selector, option.label)
                                        formatMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text("格式：下载时自动选择", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun BatchYtDlpResultRow(
    result: YtDlpBatchProbeResult,
    selected: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val media = result.media
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            Modifier.padding(Dimens.d12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.d10)
        ) {
            Checkbox(checked = selected, onCheckedChange = onCheckedChange, enabled = media != null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d3)) {
                Text(media?.title ?: result.sourceUrl, style = MaterialTheme.typography.titleSmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (media != null) {
                    Text(
                        "${media.extractorKey ?: media.extractor} · ${media.durationSeconds?.let(::durationLabel) ?: "时长未知"} · ${media.formats.size} 个格式",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    media.uploader?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Text(result.error ?: "解析失败", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
internal fun BatchNativeLinkRow(
    sourceUrl: String,
    selected: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            Modifier.padding(Dimens.d12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.d10)
        ) {
            Checkbox(checked = selected, onCheckedChange = onCheckedChange)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d3)) {
                Text("媒体解析队列", style = MaterialTheme.typography.titleSmall)
                Text(sourceUrl, style = MaterialTheme.typography.bodySmall, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun YoutubeMediaSummary(media: MediaMetadata) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            if (!media.thumbnailUrl.isNullOrBlank()) {
                coil.compose.AsyncImage(
                    model = media.thumbnailUrl,
                    contentDescription = media.title,
                    modifier = Modifier.fillMaxWidth().height(Dimens.d184),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
            Column(Modifier.padding(Dimens.d16), verticalArrangement = Arrangement.spacedBy(Dimens.d7)) {
                Text(media.title, style = MaterialTheme.typography.titleLarge, maxLines = 3,
                    overflow = TextOverflow.Ellipsis)
                media.uploader?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                val duration = media.durationSeconds?.let(::durationLabel) ?: "时长未知"
                val extractor = media.extractorKey ?: media.extractor
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d7)) {
                    MediaMetaTag(extractor)
                    MediaMetaTag(duration)
                    MediaMetaTag("${media.formats.size} 种格式")
                }
                if (media.subtitles.isNotEmpty()) {
                    Text("检测到 ${media.subtitles.size} 种字幕语言",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun MediaMetaTag(label: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(label, Modifier.padding(horizontal = Dimens.d9, vertical = Dimens.d5),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun YoutubeDownloadModeTabs(
    selectedMode: String,
    onModeChange: (String) -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Dimens.d16, vertical = Dimens.d6),
            horizontalArrangement = Arrangement.spacedBy(Dimens.d8)
        ) {
            listOf(
                YoutubeDownloadSettings.VIDEO to "视频",
                YoutubeDownloadSettings.AUDIO_ONLY to "音频"
            ).forEach { (mode, label) ->
                val selected = selectedMode == mode
                Surface(
                    onClick = { onModeChange(mode) },
                    modifier = Modifier.weight(1f).height(Dimens.buttonHeight),
                    shape = AppShapes.medium,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        if (selected) Dimens.d1_5 else Dimens.d1,
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdjustToggleChip(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = AppShapes.medium,
        color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth().height(Dimens.buttonHeight).clickable { onChange(!checked) }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Dimens.d5),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(Dimens.d16), contentAlignment = Alignment.Center) {
                if (checked) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(Dimens.d15),
                        tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.width(Dimens.d4))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                color = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AdjustActionChip(
    label: String,
    highlighted: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = AppShapes.medium,
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth().height(Dimens.buttonHeight).clickable(onClick = onClick)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Dimens.d5),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(Dimens.d15), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(Dimens.d4))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun CutRangeDialog(
    initialStart: String,
    initialEnd: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var start by remember { mutableStateOf(initialStart) }
    var end by remember { mutableStateOf(initialEnd) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("裁剪视频片段") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.d10)) {
                Text("支持秒数、MM:SS 或 HH:MM:SS",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = start, onValueChange = { start = it; error = null },
                    label = { Text("开始时间（留空为 0）") }, placeholder = { Text("00:01:30") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = end, onValueChange = { end = it; error = null },
                    label = { Text("结束时间（留空到片尾）") }, placeholder = { Text("00:03:00") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching { YoutubeSettingsValidation.normalizeClipRange(start, end) }
                    .onSuccess { (s, e) -> onConfirm(s, e) }
                    .onFailure { error = it.message ?: "时间范围无效" }
            }) { Text("应用裁剪") }
        },
        dismissButton = {
            Row {
                if (initialStart.isNotBlank() || initialEnd.isNotBlank()) {
                    TextButton(onClick = { onConfirm("", "") }) { Text("清除") }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

@Composable
internal fun YoutubeFormatRow(
    choice: YtDlpFormatChoice,
    selected: Boolean,
    onClick: () -> Unit
) {
    val format = choice.primaryFormat
    val isAudio = choice.kind == MediaKind.AUDIO_ONLY
    val container = format.extension.uppercase()
    val mainLabel = if (isAudio) "音频" else format.height?.let { "${it}P" } ?: format.qualityLabel
    val codecs = buildList {
        (format.videoCodec ?: format.audioCodec)?.takeIf(String::isNotBlank)?.let { add(shortCodec(it)) }
        format.fps?.takeIf { !isAudio && it > 0 }?.let { add("${it.toInt()}FPS") }
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
        else MaterialTheme.colorScheme.surface
    ) {
        Row(
            Modifier.padding(horizontal = Dimens.d10, vertical = Dimens.d10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.d12)
        ) {
            Surface(
                shape = AppShapes.small,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(Dimens.d58)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        container,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d5)) {
                Text(mainLabel, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d6), verticalAlignment = Alignment.CenterVertically) {
                    codecs.forEach { chip ->
                        Surface(shape = AppShapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(chip, Modifier.padding(horizontal = Dimens.d6, vertical = Dimens.d2),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    format.fileSize?.takeIf { it > 0L }?.let { size ->
                        Surface(shape = AppShapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(formatFormatSize(size), Modifier.padding(horizontal = Dimens.d6, vertical = Dimens.d2),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Dimens.d4)) {
                Text("id: ${format.id}", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = "已选", tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Dimens.d18))
                } else if (format.bitrate != null && format.bitrate > 0) {
                    Text("${format.bitrate / 1000}k", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

internal fun shortCodec(codec: String): String {
    val lower = codec.lowercase()
    return when {
        lower.startsWith("avc1") -> "AVC"
        lower.startsWith("hev1") || lower.startsWith("hvc1") -> "HEVC"
        lower.startsWith("vp9") -> "VP9"
        lower.startsWith("av01") -> "AV1"
        lower.startsWith("mp4a") -> "AAC"
        else -> codec.take(10).uppercase()
    }
}

internal fun formatFormatSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) "%.1f GB".format(mb / 1024.0) else "%.1f MB".format(mb)
}
