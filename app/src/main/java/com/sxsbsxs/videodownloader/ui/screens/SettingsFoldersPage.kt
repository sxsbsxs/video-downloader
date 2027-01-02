package com.sxsbsxs.videodownloader.ui.screens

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
import com.sxsbsxs.videodownloader.data.settings.AppSettingsStore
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import com.sxsbsxs.videodownloader.storage.FileNameContext
import com.sxsbsxs.videodownloader.storage.FileNameTemplate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.sxsbsxs.videodownloader.data.settings.YoutubeCommandTemplate
import com.sxsbsxs.videodownloader.data.settings.YoutubePlayerClientProfile
import com.sxsbsxs.videodownloader.data.settings.YoutubePoTokenEntry
import com.sxsbsxs.videodownloader.data.settings.YoutubeDownloadSettings
import com.sxsbsxs.videodownloader.data.settings.YoutubeSettingsValidation
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpRunnerPatcher
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpRuntimeUpdater
import com.sxsbsxs.videodownloader.ui.AppUpdateAsset
import com.sxsbsxs.videodownloader.ui.AppUpdateInstaller
import com.sxsbsxs.videodownloader.security.YoutubeCookieProfileStore
import java.util.UUID
import com.sxsbsxs.videodownloader.ui.theme.*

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
        SettingsGroup("统一文件名模板", sectionId = "download.filename.template") {
        var sharedTemplate by remember(
            youtubeSettings.biliVideoNameTemplate,
            youtubeSettings.youtubeOutputTemplate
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
                val normalized = com.sxsbsxs.videodownloader.data.settings.YoutubeSettingsValidation
                    .normalizeTemplate(next, "{title}")
                val youtubeTemplate = com.sxsbsxs.videodownloader.data.settings.YoutubeSettingsValidation
                    .normalizeYoutubeOutputTemplate(FileNameTemplate.toYtDlpTemplate(normalized))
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
        Text(
            "点选变量插入模板。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = sharedTemplate,
            onValueChange = ::applySharedTemplate,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("文件名模板") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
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
                        if (!sharedTemplate.contains(token)) applySharedTemplate(if (sharedTemplate.isBlank()) token else "$sharedTemplate-$token")
                    },
                    label = { Text(label) }
                )
            }
        }
        sharedTemplateError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
        val previewName = FileNameTemplate.render(
            sharedTemplate,
            previewContext,
            "mp4",
            maxLength = youtubeSettings.maxFilenameLength
        )
        Text(
            "视频文件预览：$previewName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "音频文件预览：$previewName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
        SettingsGroup("危险操作 · 临时文件管理", sectionId = "download.temporary", danger = true) {
            Text(
                "清理失败任务残留与 7 天以上的无主分片，不影响已完成文件。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onCleanupTemporaryFiles,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.d48),
                border = BorderStroke(Dimens.d1, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("清理临时文件") }
        }
}
