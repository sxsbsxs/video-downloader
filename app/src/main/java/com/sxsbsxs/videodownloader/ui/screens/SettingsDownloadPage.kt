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
internal fun SettingsDownloadPage(youtubeSettings: YoutubeDownloadSettings, saveSettings: (YoutubeDownloadSettings) -> Unit) {
        var fragmentDraft by remember(youtubeSettings.maxConcurrentConnections) {
            mutableFloatStateOf(youtubeSettings.maxConcurrentConnections.toFloat())
        }
        SettingsGroup("分片并发", sectionId = "download.connections") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("并发分段数", style = MaterialTheme.typography.bodyMedium)
                    Text("同时请求视频分段；过高可能触发源站限流。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(fragmentDraft.toInt().toString(), style = MaterialTheme.typography.titleLarge)
            }
            Slider(
                value = fragmentDraft,
                onValueChange = {
                    fragmentDraft = it
                    val value = it.toInt().coerceIn(1, 256)
                    if (value != youtubeSettings.maxConcurrentConnections) {
                        saveSettings(youtubeSettings.copy(maxConcurrentConnections = value))
                    }
                },
                valueRange = 1f..256f,
                steps = 0
            )
        }
        SettingsGroup("通用下载行为", sectionId = "download.behavior") {
            Text("B站原生下载重试次数", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = Dimens.d4))
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.d6)) {
                listOf(0, 1, 3, 5).forEach { times ->
                    FilterChip(selected = youtubeSettings.biliRetryCount == times,
                        onClick = { saveSettings(youtubeSettings.copy(biliRetryCount = times)) },
                        label = { Text("${times}次", style = MaterialTheme.typography.labelSmall) })
                }
            }
    
            SettingsSwitchRow("失败时清理临时文件", "失败时删除临时分片，暂停保留断点。", youtubeSettings.cleanupPartialFiles) {
                saveSettings(youtubeSettings.copy(cleanupPartialFiles = it))
            }
            SettingsSwitchRow("无痕模式", "不保留任务记录与日志。", youtubeSettings.incognito) {
                saveSettings(youtubeSettings.copy(incognito = it))
            }
            SettingsSwitchRow("打开下载弹窗时不自动抓取数据", "跳过标题与格式列表的预解析，直接按默认画质下载。", youtubeSettings.dontFetchData) {
                saveSettings(youtubeSettings.copy(dontFetchData = it))
            }
        }
        SettingsGroup("下载归档与重复任务", sectionId = "download.archive") {
            SettingsSwitchRow("下载归档", "记录已下载媒体，用于跳过重复项目。", youtubeSettings.downloadArchive) {
                saveSettings(youtubeSettings.copy(downloadArchive = it))
            }
    
            var archiveName by remember(youtubeSettings.downloadArchiveFileName) {
                mutableStateOf(youtubeSettings.downloadArchiveFileName)
            }
            OutlinedTextField(
                value = archiveName,
                onValueChange = {
                    archiveName = it
                    runCatching { YoutubeSettingsValidation.normalizeArchiveFileName(it) }
                        .onSuccess { normalized ->
                            if (normalized == it) saveSettings(
                                youtubeSettings.copy(downloadArchiveFileName = normalized)
                            )
                        }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("归档文件名") },
                supportingText = {
                    Text("默认 yt-dlp-download-archive.txt")
                },
                singleLine = true
            )
            Text("重复任务策略", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("overwrite" to "覆盖", "skip" to "跳过").forEach { (value, label) ->
                    FilterChip(selected = youtubeSettings.duplicatePolicy == value,
                        onClick = { saveSettings(youtubeSettings.copy(duplicatePolicy = value)) },
                        label = { Text(label) })
                }
            }
        }
    
    
    
    
    
    
    
    
}
