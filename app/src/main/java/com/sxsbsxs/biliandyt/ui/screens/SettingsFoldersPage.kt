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
internal fun SettingsFoldersPage(downloadTreeUri: String?, legacyDownloadDirectory: String, youtubeSettings: YoutubeDownloadSettings, onChooseFolder: () -> Unit, onResetFolder: () -> Unit, onCleanupTemporaryFiles: () -> Unit, saveSettings: (YoutubeDownloadSettings) -> Unit) {
        SettingsGroup("下载保存位置", sectionId = "download.path") {
            InfoRow(
                "当前保存方式",
                if (downloadTreeUri.isNullOrBlank()) {
                    if (android.os.Build.VERSION.SDK_INT >= 29) "公共下载目录（MediaStore）" else "应用专属目录（Android 9 及更早版本）"
                } else "已授权公共目录（SAF）"
            )
            if (downloadTreeUri.isNullOrBlank()) {
                InfoRow(
                    "默认目录",
                    if (android.os.Build.VERSION.SDK_INT >= 29) "Download/BiliAndYtDownload" else
                        (legacyDownloadDirectory)
                )
            } else {
                InfoRow("所选目录", runCatching {
                    Uri.parse(downloadTreeUri).lastPathSegment.orEmpty().substringAfterLast(':').ifBlank { "已授权目录" }
                }.getOrDefault("已授权目录"))
            }
            OutlinedButton(onClick = { onChooseFolder() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (downloadTreeUri.isNullOrBlank()) "选择其他公共目录" else "更改保存目录")
            }
            if (!downloadTreeUri.isNullOrBlank()) {
                TextButton(onClick = {
                    onResetFolder()
                }, modifier = Modifier.fillMaxWidth()) { Text("恢复默认下载目录") }
            }
            Text("先写入应用临时目录，再发布到所选目录。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
                                SettingsGroup("文件名", sectionId = "download.filename") {
            SettingsSwitchRow("限制不兼容的文件名字符", "将不兼容字符替换为下划线。",
                youtubeSettings.restrictFilenames) {
                saveSettings(youtubeSettings.copy(restrictFilenames = it))
            }
            var filenameLimitDraft by remember(youtubeSettings.maxFilenameLength) {
                mutableFloatStateOf(youtubeSettings.maxFilenameLength.toFloat())
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "文件名最大长度",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    filenameLimitDraft.toInt().toString() + " 字符",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Slider(
                value = filenameLimitDraft,
                onValueChange = { filenameLimitDraft = it },
                onValueChangeFinished = {
                    saveSettings(
                        youtubeSettings.copy(maxFilenameLength = filenameLimitDraft.toInt().coerceIn(64, 240))
                    )
                },
                valueRange = 64f..240f,
                steps = 21
            )
            Text(
                "视频、音频和 B 站原生文件名均应用此长度上限；扩展名不计入上限。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val previewContext = FileNameContext(
            title = "猫和老鼠名场面",
            uploader = "官方频道",
            part = "第1P",
            quality = "1080P",
            date = "2026-12-20",
            id = "170001",
            index = "01"
        )
        val youtubeVideoUserTemplate = FileNameTemplate.fromYtDlpTemplate(youtubeSettings.youtubeOutputTemplate)
        val youtubeAudioUserTemplate = FileNameTemplate.fromYtDlpTemplate(youtubeSettings.youtubeAudioOutputTemplate)
        val templatesDiffer = remember(
            youtubeSettings.youtubeOutputTemplate,
            youtubeSettings.youtubeAudioOutputTemplate,
            youtubeSettings.biliVideoNameTemplate,
            youtubeSettings.biliAudioNameTemplate,
            youtubeSettings.biliMixedNameTemplate
        ) {
            listOf(
                youtubeVideoUserTemplate,
                youtubeAudioUserTemplate,
                youtubeSettings.biliVideoNameTemplate,
                youtubeSettings.biliAudioNameTemplate,
                youtubeSettings.biliMixedNameTemplate
            ).distinct().size > 1
        }
        var separateTemplates by remember(templatesDiffer) {
            mutableStateOf(templatesDiffer)
        }
        val searchTarget = LocalSettingsSearchTarget.current
        LaunchedEffect(searchTarget) {
            if (searchTarget in setOf(
                "download.filename.youtube.video",
                "download.filename.youtube.audio",
                "download.filename.bili.video",
                "download.filename.bili.audio",
                "download.filename.bili.mixed"
            )) {
                separateTemplates = true
            }
        }
        SettingsGroup("文件名模板", sectionId = "download.filename.template") {
            Text(
                "视频标题、UP 主、分集、序号、画质、日期和媒体 ID 都可以作为变量。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRowCompat {
                FilterChip(
                    selected = !separateTemplates,
                    onClick = {
                        val unified = FileNameTemplate.unifiedUserTemplate(
                            youtubeSettings.biliVideoNameTemplate,
                            youtubeSettings.youtubeOutputTemplate,
                            youtubeSettings.biliMixedNameTemplate
                        ).ifBlank { "{title}" }
                        val biliTemplate = runCatching {
                            YoutubeSettingsValidation.normalizeTemplate(unified, "{title}")
                        }.getOrDefault("{title}")
                        val ytTemplate = runCatching {
                            YoutubeSettingsValidation.normalizeYoutubeOutputTemplate(
                                FileNameTemplate.toYtDlpTemplate(biliTemplate)
                            )
                        }.getOrDefault("%(title).150B")
                        saveSettings(
                            youtubeSettings.copy(
                                youtubeOutputTemplate = ytTemplate,
                                youtubeAudioOutputTemplate = ytTemplate,
                                biliVideoNameTemplate = biliTemplate,
                                biliAudioNameTemplate = biliTemplate,
                                biliMixedNameTemplate = biliTemplate
                            )
                        )
                        separateTemplates = false
                    },
                    label = { Text("统一模板") }
                )
                FilterChip(
                    selected = separateTemplates,
                    onClick = { separateTemplates = true },
                    label = { Text("分别配置") }
                )
            }
            if (separateTemplates) {
                FilenameTemplateEditor(
                    label = "YouTube / 通用视频",
                    searchAnchorId = "download.filename.youtube.video",
                    template = youtubeSettings.youtubeOutputTemplate,
                    youtubeSyntax = true,
                    extension = youtubeSettings.container,
                    maxLength = youtubeSettings.maxFilenameLength,
                    context = previewContext,
                    onSave = { saveSettings(youtubeSettings.copy(youtubeOutputTemplate = it)) }
                )
                FilenameTemplateEditor(
                    label = "YouTube / 通用音频",
                    searchAnchorId = "download.filename.youtube.audio",
                    template = youtubeSettings.youtubeAudioOutputTemplate,
                    youtubeSyntax = true,
                    extension = youtubeSettings.audioFormat,
                    maxLength = youtubeSettings.maxFilenameLength,
                    context = previewContext,
                    onSave = { saveSettings(youtubeSettings.copy(youtubeAudioOutputTemplate = it)) }
                )
                FilenameTemplateEditor(
                    label = "Bilibili / 视频",
                    searchAnchorId = "download.filename.bili.video",
                    template = youtubeSettings.biliVideoNameTemplate,
                    youtubeSyntax = false,
                    extension = youtubeSettings.biliOutputContainer,
                    maxLength = youtubeSettings.maxFilenameLength,
                    context = previewContext,
                    onSave = { saveSettings(youtubeSettings.copy(biliVideoNameTemplate = it)) }
                )
                FilenameTemplateEditor(
                    label = "Bilibili / 音频",
                    searchAnchorId = "download.filename.bili.audio",
                    template = youtubeSettings.biliAudioNameTemplate,
                    youtubeSyntax = false,
                    extension = youtubeSettings.biliOutputContainer,
                    maxLength = youtubeSettings.maxFilenameLength,
                    context = previewContext,
                    onSave = { saveSettings(youtubeSettings.copy(biliAudioNameTemplate = it)) }
                )
                FilenameTemplateEditor(
                    label = "Bilibili / 视频与音频合并",
                    searchAnchorId = "download.filename.bili.mixed",
                    template = youtubeSettings.biliMixedNameTemplate,
                    youtubeSyntax = false,
                    extension = youtubeSettings.biliOutputContainer,
                    maxLength = youtubeSettings.maxFilenameLength,
                    context = previewContext,
                    onSave = { saveSettings(youtubeSettings.copy(biliMixedNameTemplate = it)) }
                )
            } else {
                var sharedTemplate by remember(
                    youtubeSettings.biliVideoNameTemplate,
                    youtubeSettings.youtubeOutputTemplate,
                    youtubeSettings.biliMixedNameTemplate
                ) {
                    mutableStateOf(
                        FileNameTemplate.unifiedUserTemplate(
                            youtubeSettings.biliVideoNameTemplate,
                            youtubeSettings.youtubeOutputTemplate,
                            youtubeSettings.biliMixedNameTemplate
                        )
                    )
                }
                var sharedTemplateError by remember { mutableStateOf<String?>(null) }
                fun applySharedTemplate(next: String) {
                    sharedTemplate = next
                    runCatching {
                        val normalized = YoutubeSettingsValidation.normalizeTemplate(next, "{title}")
                        val youtubeTemplate = YoutubeSettingsValidation.normalizeYoutubeOutputTemplate(
                            FileNameTemplate.toYtDlpTemplate(normalized)
                        )
                        normalized to youtubeTemplate
                    }.onSuccess { (normalized, youtubeTemplate) ->
                        sharedTemplateError = null
                        saveSettings(
                            youtubeSettings.copy(
                                biliVideoNameTemplate = normalized,
                                biliAudioNameTemplate = normalized,
                                biliMixedNameTemplate = normalized,
                                youtubeOutputTemplate = youtubeTemplate,
                                youtubeAudioOutputTemplate = youtubeTemplate
                            )
                        )
                    }.onFailure { failure ->
                        sharedTemplateError = failure.message ?: "文件名模板无效"
                    }
                }
                OutlinedTextField(
                    value = sharedTemplate,
                    onValueChange = ::applySharedTemplate,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("统一文件名模板") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    isError = sharedTemplateError != null,
                    supportingText = {
                        Text(sharedTemplateError ?: "支持 {title}、{uploader}、{part}、{index}、{quality}、{date}、{id}")
                    },
                    shape = MaterialTheme.shapes.medium
                )
                FlowRowCompat {
                    listOf(
                        "{title}" to "标题",
                        "{uploader}" to "UP主",
                        "{part}" to "分P",
                        "{index}" to "序号",
                        "{quality}" to "画质",
                        "{date}" to "日期",
                        "{id}" to "ID"
                    ).forEach { (token, label) ->
                        FilterChip(
                            selected = sharedTemplate.contains(token),
                            onClick = {
                                if (!sharedTemplate.contains(token)) {
                                    applySharedTemplate(if (sharedTemplate.isBlank()) token else "$sharedTemplate-$token")
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                sharedTemplateError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "视频：${FileNameTemplate.render(sharedTemplate, previewContext, youtubeSettings.container, youtubeSettings.maxFilenameLength)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "音频：${FileNameTemplate.render(sharedTemplate, previewContext, youtubeSettings.audioFormat, youtubeSettings.maxFilenameLength)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Bilibili 视频：${FileNameTemplate.render(sharedTemplate, previewContext, youtubeSettings.biliOutputContainer, youtubeSettings.maxFilenameLength)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Bilibili 音频：${FileNameTemplate.render(sharedTemplate, previewContext, youtubeSettings.biliOutputContainer, youtubeSettings.maxFilenameLength)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Bilibili 混合输出：${FileNameTemplate.render(sharedTemplate, previewContext, youtubeSettings.biliOutputContainer, youtubeSettings.maxFilenameLength)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
                        SettingsGroup("子目录", sectionId = "download.subfolders") {
        SettingsSwitchRow(
            "按站点建立子目录",
            "将不同站点的下载分别归档。",
            youtubeSettings.splitOutputByExtractor
        ) { saveSettings(youtubeSettings.copy(splitOutputByExtractor = it)) }
        SettingsSwitchRow(
            "按播放列表标题建立子目录",
            "播放列表任务按列表名称归档。",
            youtubeSettings.splitOutputByPlaylist
        ) { saveSettings(youtubeSettings.copy(splitOutputByPlaylist = it)) }
        SettingsSwitchRow(
            "按媒体类型建立子目录",
            "根据当前默认下载模式分到 Video 或 Audio 文件夹。",
            youtubeSettings.splitOutputByMediaType
        ) { saveSettings(youtubeSettings.copy(splitOutputByMediaType = it)) }
                        }
        SettingsGroup("临时文件管理", sectionId = "download.temporary") {
            Text(
                "清理失败任务残留与 7 天以上的无主分片，不影响已完成文件。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onCleanupTemporaryFiles,
                modifier = Modifier.fillMaxWidth()
            ) { Text("清理临时文件") }
        }
}

@Composable
private fun FilenameTemplateEditor(
    label: String,
    searchAnchorId: String,
    template: String,
    youtubeSyntax: Boolean,
    extension: String,
    maxLength: Int,
    context: FileNameContext,
    onSave: (String) -> Unit
) {
    var draft by remember(template, youtubeSyntax) {
        mutableStateOf(if (youtubeSyntax) FileNameTemplate.fromYtDlpTemplate(template) else template)
    }
    var error by remember { mutableStateOf<String?>(null) }
    SettingsSearchAnchor(searchAnchorId) {
        OutlinedTextField(
            value = draft,
            onValueChange = { value ->
                draft = value
                runCatching {
                    val normalized = YoutubeSettingsValidation.normalizeTemplate(value, "{title}")
                    if (youtubeSyntax) {
                        YoutubeSettingsValidation.normalizeYoutubeOutputTemplate(
                            FileNameTemplate.toYtDlpTemplate(normalized)
                        )
                    } else normalized
                }.onSuccess { stored ->
                    error = null
                    onSave(stored)
                }.onFailure {
                    error = it.message ?: "文件名模板无效"
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            isError = error != null,
            supportingText = {
                Text(error ?: "支持 {title}、{uploader}、{part}、{index}、{quality}、{date}、{id}")
            }
        )
        FlowRowCompat {
            listOf(
                "{title}" to "标题",
                "{uploader}" to "UP主",
                "{part}" to "分P",
                "{index}" to "序号",
                "{quality}" to "画质",
                "{date}" to "日期",
                "{id}" to "ID"
            ).forEach { (token, tokenLabel) ->
                FilterChip(
                    selected = draft.contains(token),
                    onClick = {
                        if (!draft.contains(token)) {
                            val next = if (draft.isBlank()) token else "$draft-$token"
                            draft = next
                            runCatching {
                                val normalized = YoutubeSettingsValidation.normalizeTemplate(next, "{title}")
                                if (youtubeSyntax) {
                                    YoutubeSettingsValidation.normalizeYoutubeOutputTemplate(
                                        FileNameTemplate.toYtDlpTemplate(normalized)
                                    )
                                } else normalized
                            }.onSuccess { stored ->
                                error = null
                                onSave(stored)
                            }.onFailure {
                                error = it.message ?: "文件名模板无效"
                            }
                        }
                    },
                    label = { Text(tokenLabel) }
                )
            }
        }
        Text(
            "预览：${FileNameTemplate.render(draft, context, extension, maxLength)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

