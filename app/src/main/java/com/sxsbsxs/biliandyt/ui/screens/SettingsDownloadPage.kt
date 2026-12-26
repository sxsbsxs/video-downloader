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
internal fun SettingsDownloadPage(youtubeSettings: YoutubeDownloadSettings, defaultQuality: String, onDefaultQualityChange: (String) -> Unit, saveSettings: (YoutubeDownloadSettings) -> Unit) {
        SettingsGroup("下载类型") {
            Text("下载类型", style = MaterialTheme.typography.titleSmall)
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
        var concurrentDraft by remember(youtubeSettings.maxConcurrentDownloads) {
            mutableFloatStateOf(youtubeSettings.maxConcurrentDownloads.toFloat())
        }
        var fragmentDraft by remember(youtubeSettings.maxConcurrentConnections) {
            mutableFloatStateOf(youtubeSettings.maxConcurrentConnections.toFloat())
        }
        SettingsGroup("画质与分段") {
            SettingsSwitchRow(
                "默认最高画质",
                "自动选择最高可用画质。",
                defaultQuality == "BEST"
            ) {
                onDefaultQualityChange(if (it) "BEST" else "1080P")
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
        SettingsGroup("通用下载行为") {
            Text("B站原生下载重试次数", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 1, 3, 5).forEach { times ->
                    FilterChip(selected = youtubeSettings.biliRetryCount == times,
                        onClick = { saveSettings(youtubeSettings.copy(biliRetryCount = times)) },
                        label = { Text("${times}次", fontSize = 12.sp) })
                }
            }
    
            SettingsSwitchRow("仅在 Wi-Fi 下载", "新任务默认仅在 Wi-Fi 下启动。", youtubeSettings.wifiOnly) {
                saveSettings(youtubeSettings.copy(wifiOnly = it))
            }
            SettingsSwitchRow("下载完成通知", "任务成功完成后发送系统通知。", youtubeSettings.notifyOnCompletion) {
                saveSettings(youtubeSettings.copy(notifyOnCompletion = it))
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
        SettingsGroup("下载归档与重复任务") {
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
    
        SettingsGroup("同时运行的下载任务") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("同时运行的任务", style = MaterialTheme.typography.bodyMedium)
                    Text("控制同时运行的下载任务数量。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(concurrentDraft.toInt().toString(), style = MaterialTheme.typography.titleLarge)
            }
            Slider(
                value = concurrentDraft,
                onValueChange = { concurrentDraft = it },
                onValueChangeFinished = {
                    val value = concurrentDraft.toInt().coerceIn(1, 10)
                    if (value != youtubeSettings.maxConcurrentDownloads) {
                        saveSettings(youtubeSettings.copy(maxConcurrentDownloads = value))
                    }
                },
                valueRange = 1f..10f,
                steps = 0
            )
        }
    
    
    
    
    
    
    
}
