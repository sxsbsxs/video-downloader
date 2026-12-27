package com.sxsbsxs.biliandyt.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import com.sxsbsxs.biliandyt.data.settings.AppSettingsStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import com.sxsbsxs.biliandyt.storage.FileNameContext
import com.sxsbsxs.biliandyt.storage.FileNameTemplate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.sxsbsxs.biliandyt.data.settings.YoutubeCommandTemplate
import com.sxsbsxs.biliandyt.data.settings.YoutubePlayerClientProfile
import com.sxsbsxs.biliandyt.data.settings.YoutubePoTokenEntry
import com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings
import com.sxsbsxs.biliandyt.data.settings.YoutubeSettingsValidation
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpRunnerPatcher
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpRuntimeUpdater
import com.sxsbsxs.biliandyt.ui.AppUpdateAsset
import com.sxsbsxs.biliandyt.ui.AppUpdateInstaller
import com.sxsbsxs.biliandyt.security.YoutubeCookieProfileStore
import java.util.UUID
import com.sxsbsxs.biliandyt.ui.theme.*

@Composable
internal fun SettingsProcessingPage(
    youtubeSettings: YoutubeDownloadSettings,
    defaultQuality: String,
    onDefaultQualityChange: (String) -> Unit,
    saveSettings: (YoutubeDownloadSettings) -> Unit
) {
    var advancedFormatOptions by remember { mutableStateOf(false) }
    var advancedSubtitleOptions by remember { mutableStateOf(true) }
    var moreMediaOptions by remember { mutableStateOf(true) }
    val searchTarget = LocalSettingsSearchTarget.current
    LaunchedEffect(searchTarget) {
        when (searchTarget) {
            "processing.preferences" -> advancedFormatOptions = true
            "processing.subtitles" -> advancedSubtitleOptions = true
            "processing.metadata" -> moreMediaOptions = true
        }
    }
    SettingsGroup("默认画质", sectionId = "processing.quality") {
        Text(
            "新任务默认偏好；在任务格式选择器中仍可单独覆盖。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRowCompat {
            listOf(
                "BEST" to "最佳",
                "2160P" to "2160p",
                "1440P" to "1440p",
                "1080P" to "1080p",
                "720P" to "720p",
                "480P" to "480p"
            ).forEach { (value, label) ->
                FilterChip(
                    selected = defaultQuality == value,
                    onClick = { onDefaultQualityChange(value) },
                    label = { Text(label) }
                )
            }
        }
    }

    SettingsGroup("下载模式", sectionId = "processing.mode") {
        FlowRowCompat {
            FilterChip(
                selected = youtubeSettings.downloadMode == YoutubeDownloadSettings.VIDEO,
                onClick = { saveSettings(youtubeSettings.copy(downloadMode = YoutubeDownloadSettings.VIDEO)) },
                label = { Text("视频 + 音频") }
            )
            FilterChip(
                selected = youtubeSettings.downloadMode == YoutubeDownloadSettings.AUDIO_ONLY,
                onClick = { saveSettings(youtubeSettings.copy(downloadMode = YoutubeDownloadSettings.AUDIO_ONLY)) },
                label = { Text("仅音频") }
            )
        }
    }
                                SettingsGroup("SponsorBlock 片段处理", sectionId = "processing.sponsor") {
            SettingsSwitchRow("SponsorBlock 章节处理", "标记社区识别的广告、自我推广和片头片尾片段。",
                youtubeSettings.sponsorBlock) {
                saveSettings(youtubeSettings.copy(sponsorBlock = it))
            }
            val sponsorCategories = listOf(
                "sponsor" to "广告",
                "selfpromo" to "自我推广",
                "interaction" to "关注引导",
                "intro" to "片头",
                "outro" to "片尾",
                "preview" to "预览",
                "music_offtopic" to "非主题音乐",
                "filler" to "填充内容",
                "poi_highlight" to "重点片段"
            )
            val selectedSponsorCategories = remember(youtubeSettings.sponsorBlockCategories) {
                youtubeSettings.sponsorBlockCategories.split(',').map(String::trim)
                    .filter(String::isNotBlank).toSet()
            }
            Text("自动跳过类别", style = MaterialTheme.typography.labelLarge)
            FlowRowCompat {
                sponsorCategories.forEach { (category, label) ->
                    FilterChip(
                        selected = category in selectedSponsorCategories,
                        onClick = {
                            val updated = if (category in selectedSponsorCategories) {
                                selectedSponsorCategories - category
                            } else {
                                selectedSponsorCategories + category
                            }
                            saveSettings(
                                youtubeSettings.copy(
                                    sponsorBlockCategories = sponsorCategories.map { it.first }
                                        .filter { it in updated }.joinToString(",")
                                )
                            )
                        },
                        enabled = youtubeSettings.sponsorBlock,
                        label = { Text(label) }
                    )
                }
            }
            Text(
                "选择后立即保存。仅对视频已提交 SponsorBlock 标记的片段生效。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            var sponsorApiDraft by remember(youtubeSettings.sponsorBlockApiUrl) {
                mutableStateOf(youtubeSettings.sponsorBlockApiUrl)
            }
            OutlinedTextField(
                value = sponsorApiDraft,
                onValueChange = { sponsorApiDraft = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = youtubeSettings.sponsorBlock,
                label = { Text("SponsorBlock API 地址（可选）") },
                supportingText = { Text("留空使用官方 sponsor.ajay.app；仅支持 http/https 地址。") },
                singleLine = true
            )
            Button(
                onClick = { saveSettings(youtubeSettings.copy(sponsorBlockApiUrl = sponsorApiDraft.trim())) },
                enabled = youtubeSettings.sponsorBlock,
                modifier = Modifier.fillMaxWidth()
            ) { Text("保存 API 地址") }
    }

    SettingsGroup("媒体附加文件", sectionId = "processing.attachments") {
            Text("以下选项保存为新的默认值。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            SettingsSwitchRow("自动刷新过期播放地址", "播放地址失效时重新请求源站信息。", youtubeSettings.autoRefreshExpiredUrls) {
                saveSettings(youtubeSettings.copy(autoRefreshExpiredUrls = it))
            }
            SettingsSwitchRow("默认下载封面", "为新任务保存视频封面。", youtubeSettings.biliDownloadCover) {
                saveSettings(youtubeSettings.copy(biliDownloadCover = it))
            }
            SettingsSwitchRow("默认下载弹幕", "下载视频弹幕，可保存原始 XML 或转换为 ASS 字幕。", youtubeSettings.biliDownloadDanmaku) {
                saveSettings(youtubeSettings.copy(biliDownloadDanmaku = it))
            }
            Text("弹幕文件格式", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("xml" to "原始 XML", "ass" to "ASS 字幕").forEach { (value, label) ->
                    FilterChip(
                        selected = youtubeSettings.biliDanmakuFormat == value,
                        onClick = { saveSettings(youtubeSettings.copy(biliDanmakuFormat = value)) },
                        enabled = youtubeSettings.biliDownloadDanmaku,
                        label = { Text(label) }
                    )
                }
            }
            SettingsSwitchRow(
                "将弹幕烧录进视频",
                "需要启用弹幕下载并选择 ASS 格式；重新编码会增加处理时间。",
                youtubeSettings.biliBurnDanmaku,
                enabled = youtubeSettings.biliDownloadDanmaku && youtubeSettings.biliDanmakuFormat == "ass"
            ) {
                saveSettings(youtubeSettings.copy(biliBurnDanmaku = it))
            }
            SettingsSwitchRow("默认下载字幕", "下载源站提供的字幕，可保留 JSON 或转换为 SRT / ASS。", youtubeSettings.biliDownloadSubtitles) {
                saveSettings(youtubeSettings.copy(biliDownloadSubtitles = it))
            }
            Text("字幕文件格式", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("json" to "原始 JSON", "srt" to "SRT", "ass" to "ASS").forEach { (value, label) ->
                    FilterChip(
                        selected = youtubeSettings.biliSubtitleFormat == value,
                        onClick = { saveSettings(youtubeSettings.copy(biliSubtitleFormat = value)) },
                        enabled = youtubeSettings.biliDownloadSubtitles,
                        label = { Text(label) }
                    )
                }
            }

        }
                                SettingsGroup("容器与重编码", sectionId = "processing.recode") {
            Text("无损重封装容器（--remux-video，不转码）", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("" to "默认", "mp4" to "MP4", "mkv" to "MKV", "mov" to "MOV").forEach { (v, label) ->
                    FilterChip(selected = youtubeSettings.remuxVideoFormat == v,
                        onClick = { saveSettings(youtubeSettings.copy(remuxVideoFormat = v, recodeVideoFormat = if (v.isNotBlank()) "" else youtubeSettings.recodeVideoFormat)) },
                        label = { Text(label) })
                }
            }
            Text("转码重编码容器（--recode-video）", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("" to "不转码", "mp4" to "MP4", "mkv" to "MKV", "webm" to "WebM").forEach { (v, label) ->
                    FilterChip(selected = youtubeSettings.recodeVideoFormat == v,
                        onClick = { saveSettings(youtubeSettings.copy(recodeVideoFormat = v, remuxVideoFormat = "")) },
                        label = { Text(label) })
                }
            }
            Text("封面格式转换（--convert-thumbnails）", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("" to "原格式", "jpg" to "JPG", "png" to "PNG", "webp" to "WebP").forEach { (v, label) ->
                    FilterChip(selected = youtubeSettings.thumbnailFormat == v,
                        onClick = { saveSettings(youtubeSettings.copy(thumbnailFormat = v)) },
                        label = { Text(label) })
                }
            }
        }
        SettingsGroup("媒体格式", sectionId = "processing.container") {
            Text("YouTube / 通用合并容器", style = MaterialTheme.typography.titleSmall)
            Text("yt-dlp 下载与封装使用的容器；不确定时建议选择 MP4。", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRowCompat {
                YoutubeDownloadSettings.containers.forEach { value ->
                    FilterChip(
                        selected = youtubeSettings.container == value,
                        onClick = { saveSettings(youtubeSettings.copy(container = value)) },
                        label = { Text(value.uppercase()) }
                    )
                }
            }
            Text("哔哩哔哩输出容器", style = MaterialTheme.typography.titleSmall)
            Text("原生引擎封装 DASH / DURL 时使用的容器，与上面的通用容器独立保存。", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRowCompat {
                listOf("mp4", "mkv", "flv", "ts", "mov", "avi", "m4v", "webm", "wmv", "mpg").forEach { value ->
                    FilterChip(
                        selected = youtubeSettings.biliOutputContainer == value,
                        onClick = { saveSettings(youtubeSettings.copy(biliOutputContainer = value)) },
                        label = { Text(value.uppercase()) }
                    )
                }
            }
            val audioOnlyMode = youtubeSettings.downloadMode == YoutubeDownloadSettings.AUDIO_ONLY
            Text("音频格式", style = MaterialTheme.typography.titleSmall)
            Text(
                "仅音频模式时生效；切换下载模式不会清除已保存的音频偏好。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRowCompat {
                YoutubeDownloadSettings.audioFormats.forEach { value ->
                    FilterChip(
                        selected = youtubeSettings.audioFormat == value,
                        onClick = { saveSettings(youtubeSettings.copy(audioFormat = value)) },
                        enabled = audioOnlyMode,
                        label = { Text(value.uppercase()) }
                    )
                }
            }
            Text("音频码率", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                YoutubeDownloadSettings.audioQualities.forEach { value ->
                    FilterChip(
                        selected = youtubeSettings.audioQuality == value,
                        onClick = { saveSettings(youtubeSettings.copy(audioQuality = value)) },
                        enabled = audioOnlyMode,
                        label = { Text("${value}k") }
                    )
                }
            }
        }
        SettingsGroup("格式偏好", sectionId = "processing.preferences") {
            Text("视频编码偏好", style = MaterialTheme.typography.titleSmall)
            Text("AVC 兼容性最好。", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRowCompat {
                listOf("avc" to "AVC / H.264", "hevc" to "HEVC / H.265", "av1" to "AV1", "any" to "不限制").forEach { (key, label) ->
                    FilterChip(selected = youtubeSettings.preferredVideoCodec == key,
                        onClick = {
                            saveSettings(youtubeSettings.copy(
                                preferredVideoCodec = key,
                                preferredYoutubeVideoCodec = key
                            ))
                        },
                        label = { Text(label) })
                }
            }
            TextButton(onClick = { advancedFormatOptions = !advancedFormatOptions },
                modifier = Modifier.fillMaxWidth()) {
                Text(if (advancedFormatOptions) "收起高级格式选项" else "高级格式选项")
            }
            if (advancedFormatOptions) {
            SettingsSwitchRow(
                "仅在音频模式转换格式",
                "开启后按上方所选格式转换。",
                youtubeSettings.convertAudioFormat
            ) {
                saveSettings(youtubeSettings.copy(convertAudioFormat = it))
            }
            Text("音频编码偏好", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("any" to "不限", "aac" to "AAC", "opus" to "Opus", "vorbis" to "Vorbis", "mp3" to "MP3", "flac" to "FLAC")
                    .forEach { (key, label) ->
                        FilterChip(
                            selected = youtubeSettings.preferredYoutubeAudioCodec == key,
                            onClick = { saveSettings(youtubeSettings.copy(preferredYoutubeAudioCodec = key)) },
                            label = { Text(label) }
                        )
                    }
            }
            var preferredVideoId by remember(youtubeSettings.preferredVideoFormatId) {
                mutableStateOf(youtubeSettings.preferredVideoFormatId)
            }
            OutlinedTextField(
                value = preferredVideoId,
                onValueChange = { value ->
                    preferredVideoId = value
                    runCatching { YoutubeSettingsValidation.normalizeFormatId(value) }
                        .onSuccess { saveSettings(youtubeSettings.copy(preferredVideoFormatId = it)) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = advancedFormatOptions,
                label = { Text("首选视频格式 ID / 选择器") },
                supportingText = { Text("留空自动选择；可填 137，也可填 yt-dlp 格式选择器。") },
                singleLine = true
            )
            var preferredAudioId by remember(youtubeSettings.preferredAudioFormatId) {
                mutableStateOf(youtubeSettings.preferredAudioFormatId)
            }
            OutlinedTextField(
                value = preferredAudioId,
                onValueChange = { value ->
                    preferredAudioId = value
                    runCatching { YoutubeSettingsValidation.normalizeFormatId(value) }
                        .onSuccess { saveSettings(youtubeSettings.copy(preferredAudioFormatId = it)) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = advancedFormatOptions,
                label = { Text("首选音频格式 ID / 选择器") },
                supportingText = { Text("留空自动选择；可填 251 等源站格式 ID。") },
                singleLine = true
            )
            SettingsSwitchRow(
                "按音频 / 视频分别排序",
                "分别设置音频与视频的格式排序。",
                youtubeSettings.formatSortingEnabled
            ) {
                saveSettings(youtubeSettings.copy(formatSortingEnabled = it))
            }
            {
                var videoSort by remember(youtubeSettings.videoFormatSort) {
                    mutableStateOf(youtubeSettings.videoFormatSort)
                }
                OutlinedTextField(
                    value = videoSort,
                    onValueChange = { value ->
                        videoSort = value
                        runCatching { YoutubeSettingsValidation.normalizeFormatSort(value) }
                            .onSuccess { saveSettings(youtubeSettings.copy(videoFormatSort = it)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = youtubeSettings.formatSortingEnabled,
                    label = { Text("视频格式排序") },
                    placeholder = { Text("+res,+fps,+vcodec") },
                    singleLine = true
                )
                var audioSort by remember(youtubeSettings.audioFormatSort) {
                    mutableStateOf(youtubeSettings.audioFormatSort)
                }
                OutlinedTextField(
                    value = audioSort,
                    onValueChange = { value ->
                        audioSort = value
                        runCatching { YoutubeSettingsValidation.normalizeFormatSort(value) }
                            .onSuccess { saveSettings(youtubeSettings.copy(audioFormatSort = it)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = youtubeSettings.formatSortingEnabled,
                    label = { Text("音频格式排序") },
                    placeholder = { Text("+abr,+asr,+acodec") },
                    singleLine = true
                )
            }
            }
        }
        SettingsGroup("字幕", sectionId = "processing.subtitles") {
            SettingsSwitchRow(
                "保存手动字幕",
                "保存视频源站提供的字幕文件；有些视频没有字幕，或只提供特定语言。",
                youtubeSettings.writeSubtitles
            ) {
                saveSettings(
                    youtubeSettings.copy(
                        writeSubtitles = it,
                        burnSubtitles = if (it) youtubeSettings.burnSubtitles else false
                    )
                )
            }
            var manualSubtitleLanguages by remember(youtubeSettings.subtitleLanguages) {
                mutableStateOf(youtubeSettings.subtitleLanguages)
            }
            OutlinedTextField(
                value = manualSubtitleLanguages,
                onValueChange = { value ->
                    manualSubtitleLanguages = value
                    runCatching { YoutubeSettingsValidation.normalizeSubtitleLanguages(value) }
                        .onSuccess { saveSettings(youtubeSettings.copy(subtitleLanguages = it)) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = youtubeSettings.writeSubtitles,
                label = { Text("手动字幕语言") },
                supportingText = {
                    Text("all 或逗号分隔，如 zh-Hans,en")
                },
                singleLine = true
            )
            TextButton(onClick = { advancedSubtitleOptions = !advancedSubtitleOptions },
                modifier = Modifier.fillMaxWidth()) {
                Text(if (advancedSubtitleOptions) "收起字幕高级选项" else "字幕高级选项")
            }
            if (advancedSubtitleOptions) {
            Text("字幕转换格式", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("" to "保留源格式", "srt" to "SRT", "ass" to "ASS", "vtt" to "VTT").forEach { (value, label) ->
                    FilterChip(
                        selected = youtubeSettings.subtitleFormat == value,
                        onClick = { saveSettings(youtubeSettings.copy(subtitleFormat = value)) },
                        enabled = youtubeSettings.writeSubtitles || youtubeSettings.writeAutoSubtitles,
                        label = { Text(label) }
                    )
                }
            }
            SettingsSwitchRow(
                "嵌入后保留外部字幕文件",
                "同时保留下载的字幕文件并嵌入媒体。",
                youtubeSettings.keepSubtitleFiles,
                enabled = youtubeSettings.writeSubtitles || youtubeSettings.writeAutoSubtitles
            ) {
                saveSettings(youtubeSettings.copy(keepSubtitleFiles = it))
            }
            }
        }
                                SettingsGroup("媒体处理", sectionId = "processing.metadata") {
            SettingsSwitchRow("嵌入媒体元数据", "将标题、上传者等信息写入媒体文件。", youtubeSettings.embedMetadata) {
                saveSettings(youtubeSettings.copy(embedMetadata = it))
            }
            TextButton(onClick = { moreMediaOptions = !moreMediaOptions },
                modifier = Modifier.fillMaxWidth()) {
                Text(if (moreMediaOptions) "收起更多媒体选项" else "更多媒体选项")
            }
            if (moreMediaOptions) {
                SettingsSwitchRow("保存视频描述", "额外保存描述文本文件。", youtubeSettings.writeDescription) {
                    saveSettings(youtubeSettings.copy(writeDescription = it))
                }
                SettingsSwitchRow("保存 info.json", "保留 yt-dlp 元数据 JSON。", youtubeSettings.writeInfoJson) {
                    saveSettings(youtubeSettings.copy(writeInfoJson = it))
                }
            }
            SettingsSwitchRow("嵌入封面", "将缩略图嵌入支持的音频容器。", youtubeSettings.embedThumbnail) {
                saveSettings(youtubeSettings.copy(embedThumbnail = it))
            }
            SettingsSwitchRow("下载封面图片", "额外保存独立缩略图文件。", youtubeSettings.writeThumbnail) {
                saveSettings(youtubeSettings.copy(writeThumbnail = it))
            }
            SettingsSwitchRow(
                "嵌入字幕",
                "将已下载字幕封装进支持的媒体容器。",
                youtubeSettings.embedSubtitles,
                enabled = youtubeSettings.writeSubtitles || youtubeSettings.writeAutoSubtitles
            ) {
                saveSettings(youtubeSettings.copy(embedSubtitles = it))
            }
            SettingsSwitchRow("嵌入章节", "保留视频章节标记并写入媒体文件。", youtubeSettings.embedChapters) {
                saveSettings(youtubeSettings.copy(embedChapters = it))
            }
            if (moreMediaOptions) {
            SettingsSwitchRow("按章节拆分文件", "按视频章节分别输出文件；源视频需要提供章节信息。", youtubeSettings.splitByChapters) {
                saveSettings(youtubeSettings.copy(splitByChapters = it))
            }
            SettingsSwitchRow("保留多个音轨", "当源视频提供多个音轨时允许合并多个音轨。", youtubeSettings.audioMultiStreams) {
                saveSettings(youtubeSettings.copy(audioMultiStreams = it))
            }
            var clipStart by remember(youtubeSettings.videoClipStart) { mutableStateOf(youtubeSettings.videoClipStart) }
            var clipEnd by remember(youtubeSettings.videoClipEnd) { mutableStateOf(youtubeSettings.videoClipEnd) }
            var clipError by remember { mutableStateOf<String?>(null) }
            Text("视频片段裁剪", style = MaterialTheme.typography.titleSmall)
            Text("支持秒数、MM:SS、HH:MM:SS，留空为完整视频。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = clipStart,
                    onValueChange = { value ->
                        clipStart = value
                        runCatching { YoutubeSettingsValidation.normalizeClipRange(value, clipEnd) }
                            .onSuccess { range ->
                                clipError = null
                                saveSettings(youtubeSettings.copy(videoClipStart = range.first, videoClipEnd = range.second))
                            }
                            .onFailure { clipError = it.message ?: "裁剪起点无效" }
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("开始时间") },
                    placeholder = { Text("00:01:30") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = clipEnd,
                    onValueChange = { value ->
                        clipEnd = value
                        runCatching { YoutubeSettingsValidation.normalizeClipRange(clipStart, value) }
                            .onSuccess { range ->
                                clipError = null
                                saveSettings(youtubeSettings.copy(videoClipStart = range.first, videoClipEnd = range.second))
                            }
                            .onFailure { clipError = it.message ?: "裁剪终点无效" }
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("结束时间") },
                    placeholder = { Text("00:03:00") },
                    singleLine = true
                )
            }
            clipError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            SettingsSwitchRow("剪切时强制关键帧", "为下载片段边界请求关键帧；只在使用视频片段裁剪时有影响。", youtubeSettings.forceKeyframesAtCuts) {
                saveSettings(youtubeSettings.copy(forceKeyframesAtCuts = it))
            }
            SettingsSwitchRow("保留源文件修改时间", "尝试将输出文件时间设置为源站媒体时间。", youtubeSettings.mtime) {
                saveSettings(youtubeSettings.copy(mtime = it))
            }
            SettingsSwitchRow("下载自动生成字幕", "除手动字幕外，也请求自动字幕。", youtubeSettings.writeAutoSubtitles) {
                saveSettings(youtubeSettings.copy(writeAutoSubtitles = it))
            }
            var subtitleLang by remember(youtubeSettings.subtitleAutoLanguages) {
                mutableStateOf(youtubeSettings.subtitleAutoLanguages)
            }
            OutlinedTextField(
                subtitleLang,
                { value ->
                    subtitleLang = value
                    runCatching { YoutubeSettingsValidation.normalizeSubtitleLanguages(value) }
                        .onSuccess { saveSettings(youtubeSettings.copy(subtitleAutoLanguages = it)) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = youtubeSettings.writeAutoSubtitles,
                label = { Text("自动生成字幕语言") },
                supportingText = { Text("all 或逗号分隔的语言代码") }
            )
            }
        }
        SettingsGroup("下载增强", sectionId = "processing.enhancement") {
            SettingsSwitchRow("DeArrow 标题净化", "用社区提交的标题替换原标题。", youtubeSettings.deArrowEnabled) {
                saveSettings(youtubeSettings.copy(deArrowEnabled = it))
            }
            SettingsSwitchRow("自动查找并嵌入歌词", "按曲名与作者匹配歌词，失败不中断下载。", youtubeSettings.lyricsEnabled) {
                saveSettings(youtubeSettings.copy(lyricsEnabled = it))
            }
            Text("歌词同步精度", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("plain" to "纯文本", "line" to "逐行同步", "word" to "逐词同步").forEach { (value, label) ->
                    FilterChip(
                        selected = youtubeSettings.lyricsLevel == value,
                        enabled = youtubeSettings.lyricsEnabled,
                        onClick = { saveSettings(youtubeSettings.copy(lyricsLevel = value)) },
                        label = { Text(label) }
                    )
                }
            }
            SettingsSwitchRow(
                "嵌入歌词标签",
                "写入支持的 MP3、M4A、MP4、Opus、Ogg、FLAC 标签。",
                youtubeSettings.lyricsEmbed,
                enabled = youtubeSettings.lyricsEnabled
            ) {
                saveSettings(youtubeSettings.copy(lyricsEmbed = it))
            }
            SettingsSwitchRow(
                "另存 LRC 文件",
                "有时间轴时在媒体文件旁生成 .lrc 文件。",
                youtubeSettings.lyricsSaveLrc,
                enabled = youtubeSettings.lyricsEnabled
            ) {
                saveSettings(youtubeSettings.copy(lyricsSaveLrc = it))
            }
            var providerOrder by remember(youtubeSettings.lyricsProviderOrder) {
                mutableStateOf(youtubeSettings.lyricsProviderOrder)
            }
            OutlinedTextField(
                value = providerOrder,
                onValueChange = { value ->
                    providerOrder = value
                    val normalized = YoutubeSettingsValidation.normalizeLyricsOrder(value)
                    saveSettings(youtubeSettings.copy(lyricsProviderOrder = normalized))
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = youtubeSettings.lyricsEnabled,
                label = { Text("歌词来源优先顺序") },
                supportingText = { Text("用 | 分隔来源名称") },
                minLines = 2,
                maxLines = 3
            )
            SettingsSwitchRow("字幕烧录进视频", "用 FFmpeg 烧录字幕，需重新编码。", youtubeSettings.burnSubtitles) {
                saveSettings(youtubeSettings.copy(
                    burnSubtitles = it,
                    writeSubtitles = if (it) true else youtubeSettings.writeSubtitles
                ))
            }
            Text("FFmpeg 编码预设", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("ultrafast", "superfast", "veryfast", "faster", "fast", "medium", "slow").forEach { preset ->
                    FilterChip(
                        selected = youtubeSettings.burnSubtitlePreset == preset,
                        enabled = youtubeSettings.burnSubtitles,
                        onClick = { saveSettings(youtubeSettings.copy(burnSubtitlePreset = preset)) },
                        label = { Text(preset) }
                    )
                }
            }
        }
    
}
