package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.PillShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings
import com.sxsbsxs.biliandyt.data.settings.YoutubeSettingsValidation
import com.sxsbsxs.biliandyt.domain.media.MediaKind
import com.sxsbsxs.biliandyt.domain.media.MediaMetadata
import com.sxsbsxs.biliandyt.engine.bilibili.BiliCollectionInfo
import com.sxsbsxs.biliandyt.engine.bilibili.BiliMediaInfo
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpBatchProbeResult
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpFormatChoice
import com.sxsbsxs.biliandyt.engine.ytdlp.model.YtDlpPlaylistEntry
import com.sxsbsxs.biliandyt.engine.ytdlp.model.YtDlpPlaylistInfo
import com.sxsbsxs.biliandyt.ui.components.GoogleLoadingIndicator
import com.sxsbsxs.biliandyt.ui.components.InlineStreamPreviewPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import java.net.URI

@Composable
internal fun SettingsOptionRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (description.isNotBlank()) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun BiliMediaSummary(info: BiliMediaInfo) {
    val durSec = info.pages.firstOrNull { it.page == info.currentPage }?.durationSeconds
    HeroSummaryCard(
        title = info.title,
        subtitle = listOfNotNull(info.uploader, info.bvid).joinToString(" · "),
        coverUrl = info.coverUrl,
        sourceUrl = "https://www.bilibili.com/video/${info.bvid}",
        durationSeconds = durSec
    ) {
        durSec?.let { seconds ->
            MediaMetaTag(durationLabel(seconds))
        }
        MediaMetaTag("${info.pages.size} 个分P")
        MediaMetaTag("${info.qualities.size} 种画质")
    }
}

@Composable
internal fun BiliCollectionSummary(info: BiliCollectionInfo) {
    HeroSummaryCard(
        title = info.title,
        subtitle = info.uploader.orEmpty(),
        coverUrl = null
    ) {
        MediaMetaTag("${info.totalEntries} 条视频")
        MediaMetaTag("已展开 ${info.entries.size} 条")
    }
}

@Composable
internal fun BiliCollectionEntryRow(
    entry: com.sxsbsxs.biliandyt.engine.bilibili.model.BiliCollectionEntry,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (checked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            if (checked) 2.dp else 1.dp,
            if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${entry.bvid ?: "av${entry.aid}"} · ${durationLabel(entry.durationSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GoogleLoadingIndicator(modifier = Modifier.size(40.dp), size = 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                detail?.takeIf(String::isNotBlank)?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProbeErrorCard(title: String, message: String, onRetry: () -> Unit) {
    var showTechnicalDetails by remember(message) { mutableStateOf(false) }
    val friendlyMessage = friendlyProbeErrorMessage(message)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            Text(friendlyMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (friendlyMessage != message) {
                TextButton(
                    onClick = { showTechnicalDetails = !showTechnicalDetails },
                    modifier = Modifier.heightIn(min = 48.dp)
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
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = PillShape
            ) {
                Icon(
                    Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("重试", style = MaterialTheme.typography.labelLarge)
            }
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
    HeroSummaryCard(
        title = playlist.title,
        subtitle = playlist.uploader.orEmpty(),
        coverUrl = null
    ) {
        MediaMetaTag(playlist.extractor)
        MediaMetaTag("${playlist.entries.size} 个可识别视频")
        MediaMetaTag("列表共 ${playlist.totalEntries} 条")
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
        color = if (checked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            if (checked) 2.dp else 1.dp,
            if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val duration = entry.durationSeconds?.let(::durationLabel) ?: "时长未知"
                val detail = listOfNotNull(entry.uploader, duration).joinToString(" · ")
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.formatOptions.isNotEmpty()) {
                    Box {
                        TextButton(
                            onClick = { formatMenuExpanded = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                "格式：${entry.formatSummary ?: entry.formatOptions.first().label}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
                                            Text(
                                                option.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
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
                    Text(
                        "格式：下载时自动选择",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (selected && media != null) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected && media != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Checkbox(checked = selected, onCheckedChange = onCheckedChange, enabled = media != null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    media?.title ?: result.sourceUrl,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (media != null) {
                    Text(
                        "${media.extractorKey ?: media.extractor} · ${media.durationSeconds?.let(::durationLabel) ?: "时长未知"} · ${media.formats.size} 个格式",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    media.uploader?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        result.error ?: "解析失败",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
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
        onClick = { onCheckedChange(!selected) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Checkbox(checked = selected, onCheckedChange = onCheckedChange)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("媒体解析队列", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    sourceUrl,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun YoutubeMediaSummary(media: MediaMetadata) {
    val maxHeight = media.formats.mapNotNull { it.height }.maxOrNull()
    HeroSummaryCard(
        title = media.title,
        subtitle = listOfNotNull(media.uploader, media.extractorKey ?: media.extractor).joinToString(" · "),
        coverUrl = media.thumbnailUrl,
        sourceUrl = media.webpageUrl,
        durationSeconds = media.durationSeconds
    ) {
        MediaMetaTag(media.extractorKey ?: media.extractor)
        MediaMetaTag(media.durationSeconds?.let(::durationLabel) ?: "时长未知")
        if (maxHeight != null) {
            MediaMetaTag("${maxHeight}P")
        }
        MediaMetaTag("${media.formats.size} 种格式")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroSummaryCard(
    title: String,
    subtitle: String,
    coverUrl: String?,
    sourceUrl: String? = null,
    durationSeconds: Long? = null,
    tags: @Composable () -> Unit
) {
    var showPreview by remember(sourceUrl) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!coverUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(MaterialTheme.shapes.large),
                    contentAlignment = Alignment.Center
                ) {
                    if (showPreview && !sourceUrl.isNullOrBlank()) {
                        InlineStreamPreviewPlayer(
                            sourceUrl = sourceUrl,
                            title = title,
                            onClose = { showPreview = false },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = coverUrl,
                            contentDescription = title,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(MaterialTheme.shapes.large)
                                .then(
                                    if (!sourceUrl.isNullOrBlank()) Modifier.clickable(onClickLabel = "播放视频预览") { showPreview = true } else Modifier
                                ),
                            contentScale = ContentScale.Crop
                        )
                        // 左下角时长胶囊；封面右下角不放任何音频/视频图标
                        durationSeconds?.let { sec ->
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .background(androidx.compose.ui.graphics.Color(0xAA000000), MaterialTheme.shapes.small)
                            ) {
                                Text(
                                    durationLabel(sec),
                                    color = androidx.compose.ui.graphics.Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        // 居中轻量播放提示，点击封面任意位置即可播放预览
                        if (!sourceUrl.isNullOrBlank()) {
                            Surface(
                                onClick = { showPreview = true },
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = androidx.compose.ui.graphics.Color(0xB3FFFFFF),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.PlayCircle,
                                        contentDescription = "点击封面播放预览",
                                        tint = androidx.compose.ui.graphics.Color(0xFF1F1F1F),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    content = { tags() }
                )
            }
        }
    }
}

@Composable
internal fun MediaMetaTag(label: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun YoutubeDownloadModeTabs(
    selectedMode: String,
    onModeChange: (String) -> Unit
) {
    // YTDLnis 同款下划线文字 Tab：音频 / 视频
    val modes = listOf(
        YoutubeDownloadSettings.AUDIO_ONLY to "音频",
        YoutubeDownloadSettings.VIDEO to "视频"
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        modes.forEach { (mode, label) ->
            val selected = selectedMode == mode
            Column(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onModeChange(mode) }
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.heightIn(min = 6.dp))
                Box(
                    modifier = Modifier
                        .width(if (selected) 28.dp else 0.dp)
                        .heightIn(min = if (selected) 3.dp else 0.dp)
                ) {
                    if (selected) Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxSize()) {}
                }
            }
        }
    }
}

/**
 * YTDLnis 同款画质/音频行：左侧容器色块（MP4/WEBM/M4A），右侧清晰度分辨率 + id + 彩色参数胶囊，扁平无描边。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun YtDlpTonalFormatRow(
    choice: YtDlpFormatChoice,
    selected: Boolean,
    onClick: () -> Unit
) {
    val format = choice.primaryFormat
    val isAudio = choice.kind == MediaKind.AUDIO_ONLY
    val container = format.extension.uppercase().take(5)
    val codecTag = (format.videoCodec ?: format.audioCodec)?.takeIf(String::isNotBlank)?.let(::shortCodec)
    val mainLabel = if (isAudio) {
        choice.detail.ifBlank { format.qualityLabel }
    } else {
        val res = format.height?.let { h -> "${h}P" + (format.fps?.takeIf { it >= 30 }?.let { it.toInt().toString() } ?: "") }
        val dims = if (format.width != null && format.height != null) " (${format.width}X${format.height})" else ""
        (res ?: format.qualityLabel) + dims
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        container,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        mainLabel,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "id: ${format.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    codecTag?.let { YtDlpMiniTag(it, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer) }
                    format.fileSize?.takeIf { it > 0L }?.let {
                        YtDlpMiniTag((if (format.fileSizeApprox) "约" else "") + formatFormatSize(it), MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    format.bitrate?.takeIf { it > 0L }?.let {
                        YtDlpMiniTag(String.format(java.util.Locale.US, "%.0fk", it / 1000.0), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    if (format.audioCodec != null && !isAudio) {
                        YtDlpMiniTag("含音轨", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun YtDlpMiniTag(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Surface(shape = MaterialTheme.shapes.small, color = bg) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), maxLines = 1)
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
        onClick = { onChange(!checked) },
        shape = MaterialTheme.shapes.medium,
        color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (checked) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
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
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "支持秒数、MM:SS 或 HH:MM:SS",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = start, onValueChange = { start = it; error = null },
                    label = { Text("开始时间（留空为 0）") }, placeholder = { Text("00:01:30") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium
                )
                OutlinedTextField(
                    value = end, onValueChange = { end = it; error = null },
                    label = { Text("结束时间（留空到片尾）") }, placeholder = { Text("00:03:00") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching { YoutubeSettingsValidation.normalizeClipRange(start, end) }
                    .onSuccess { (s, e) -> onConfirm(s, e) }
                    .onFailure { error = it.message ?: "时间范围无效" }
            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("应用裁剪") }
        },
        dismissButton = {
            Row {
                if (initialStart.isNotBlank() || initialEnd.isNotBlank()) {
                    TextButton(
                        onClick = { onConfirm("", "") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("清除") }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("取消") }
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
    val codecTag = (format.videoCodec ?: format.audioCodec)
        ?.takeIf(String::isNotBlank)
        ?.let(::shortCodec)
    val metaLine = buildList {
        format.fileSize?.takeIf { it > 0L }?.let { size ->
            add((if (format.fileSizeApprox) "约 " else "") + formatFormatSize(size))
        }
        format.fps?.takeIf { !isAudio && it > 0 }?.let { add("${it.toInt()}fps") }
        add(container)
        codecTag?.let { add(it) }
        format.bitrate?.takeIf { it > 0L }?.let { add("${it / 1000} kbps") }
        add("ID ${format.id}")
    }.joinToString(" · ")

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RadioButton(selected = selected, onClick = null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        mainLabel,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MediaMetaTag(codecTag ?: container)
                }
                Text(
                    metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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
