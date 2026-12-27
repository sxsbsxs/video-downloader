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
import java.io.File
import com.sxsbsxs.biliandyt.ui.AppUpdateAsset
import com.sxsbsxs.biliandyt.ui.AppUpdateInstaller
import com.sxsbsxs.biliandyt.security.YoutubeCookieProfileStore
import java.util.UUID
import com.sxsbsxs.biliandyt.ui.theme.*

internal class SettingsUpdateState {
    var checkingAppUpdate by mutableStateOf(false)
    var installingAppUpdate by mutableStateOf(false)
    var checkingYtDlpUpdate by mutableStateOf(false)
    var installingYtDlpUpdate by mutableStateOf(false)
    var appUpdateMessage by mutableStateOf("尚未检查")
    var ytDlpUpdateMessage by mutableStateOf("尚未检查")
    var latestAppRelease by mutableStateOf<GitHubReleaseInfo?>(null)
    var latestYtDlpRelease by mutableStateOf<GitHubReleaseInfo?>(null)
    var showComponentDetails by mutableStateOf(false)
}

@Composable
internal fun SettingsUpdatingPage(state: SettingsUpdateState) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val ffmpegRuntimeStatus = remember(context) {
        val nativeDirectory = File(context.applicationInfo.nativeLibraryDir)
        val ffmpeg = File(nativeDirectory, "libffmpeg.so")
        val ffprobe = File(nativeDirectory, "libffprobe.so")
        when {
            ffmpeg.isFile && ffmpeg.canExecute() && ffprobe.isFile && ffprobe.canExecute() ->
                "当前 ABI 已随 APK 内置，FFmpeg 与 ffprobe 文件均可执行。"
            else ->
                "未检测到完整可执行文件；媒体合并或转码可能失败，请安装对应 ABI 的完整 APK。"
        }
    }
    SettingsGroup("应用更新", sectionId = "updates.app") {
        InfoRow("当前版本", com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME)
        Text("检查只查询版本和发行说明，不会在后台下载或安装。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(
            onClick = {
                val intent = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES")
                        .setData(Uri.parse("package:" + context.packageName))
                } else {
                    Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.parse("package:" + context.packageName))
                }
                runCatching { context.startActivity(intent) }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("安装来源权限设置")
        }
        OutlinedButton(enabled = !state.checkingAppUpdate, onClick = {
            scope.launch {
                state.checkingAppUpdate = true
                state.appUpdateMessage = "正在检查 GitHub Releases…"
                runCatching { withContext(Dispatchers.IO) { fetchLatestGitHubRelease("sxsbsxs", "video-downloader") } }
                    .onSuccess { release ->
                        state.latestAppRelease = release
                        state.appUpdateMessage = if (isVersionNewer(release.tag, com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME)) "发现新版本：" + release.tag else "当前已是最新版本"
                    }.onFailure { state.appUpdateMessage = "检查失败：" + (it.message ?: "网络请求失败") }
                state.checkingAppUpdate = false
            }
        }, modifier = Modifier.fillMaxWidth()) {
            if (state.checkingAppUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("检查应用更新")
        }
        Text(state.appUpdateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.latestAppRelease?.let { release ->
            if (isVersionNewer(release.tag, com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME)) {
                InfoRow("最新版本", release.tag)
                if (release.notes.isNotBlank()) Text(release.notes.take(900), style = MaterialTheme.typography.bodySmall)
                if (release.apkAsset != null) {
                    OutlinedButton(
                        enabled = !state.installingAppUpdate,
                        onClick = {
                            scope.launch {
                                state.installingAppUpdate = true
                                state.appUpdateMessage = "正在下载并校验 APK…"
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        AppUpdateInstaller.downloadVerified(context, release.apkAsset)
                                    }
                                }.onSuccess { apk ->
                                    runCatching { AppUpdateInstaller.launchInstaller(context, apk) }
                                        .onSuccess { launched ->
                                            state.appUpdateMessage = if (launched) "APK 校验通过，已打开 Android 系统安装程序。"
                                                else "请先允许此应用安装未知应用，然后返回并重新点击安装。"
                                        }
                                        .onFailure { state.appUpdateMessage = "无法启动系统安装程序：" + (it.message ?: "未知错误") }
                                }.onFailure { state.appUpdateMessage = "更新失败：" + (it.message ?: "下载或校验失败") }
                                state.installingAppUpdate = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.installingAppUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Text("下载并安装新版本")
                    }
                } else {
                    Text("此 Release 未提供带 SHA-256 校验值的 APK，已禁用自动安装。", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            TextButton(onClick = { uriHandler.openUri(release.url) }, modifier = Modifier.fillMaxWidth()) { Text("查看发行说明") }
        }
    }
    SettingsGroup("yt-dlp 组件", sectionId = "updates.ytdlp") {
        InfoRow("已安装 yt-dlp 版本", YtDlpRuntimeUpdater.currentVersion(context))
        InfoRow("更新方式", "从官方 PyPI 获取更新并校验 SHA-256，重启后生效。")
        OutlinedButton(enabled = !state.checkingYtDlpUpdate, onClick = {
            scope.launch {
                state.checkingYtDlpUpdate = true
                state.ytDlpUpdateMessage = "正在检查 yt-dlp 官方版本…"
                runCatching { withContext(Dispatchers.IO) { fetchLatestGitHubRelease("yt-dlp", "yt-dlp") } }
                    .onSuccess { release ->
                        state.latestYtDlpRelease = release
                        state.ytDlpUpdateMessage = if (isVersionNewer(release.tag, YtDlpRuntimeUpdater.currentVersion(context))) "发现新版本：" + release.tag + "。可使用下方按钮安全更新组件。" else "已安装组件已是最新或上游尚无更新。"
                    }.onFailure { state.ytDlpUpdateMessage = "检查失败：" + (it.message ?: "网络请求失败") }
                state.checkingYtDlpUpdate = false
            }
        }, modifier = Modifier.fillMaxWidth()) {
            if (state.checkingYtDlpUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("检查 yt-dlp 更新")
        }
        OutlinedButton(
            enabled = !state.installingYtDlpUpdate,
            onClick = {
                scope.launch {
                    state.installingYtDlpUpdate = true
                    state.ytDlpUpdateMessage = "正在下载并校验 yt-dlp 与 EJS 运行时…"
                    runCatching {
                        withContext(Dispatchers.IO) { YtDlpRuntimeUpdater.update(context) }
                    }.onSuccess { result ->
                        state.ytDlpUpdateMessage = if (result.changed) {
                            "已安装 yt-dlp ${result.ytDlpVersion} 与 EJS ${result.ejsVersion}。完全关闭并重新打开应用后生效。"
                        } else {
                            "运行时已是最新：yt-dlp ${result.ytDlpVersion} · EJS ${result.ejsVersion}。"
                        }
                    }.onFailure {
                        state.ytDlpUpdateMessage = "组件更新失败：" + (it.message ?: "未知错误")
                    }
                    state.installingYtDlpUpdate = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.installingYtDlpUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            else Text("下载并安装 yt-dlp 更新")
        }
        Text(state.ytDlpUpdateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.latestYtDlpRelease?.let { release -> TextButton(onClick = { uriHandler.openUri(release.url) }, modifier = Modifier.fillMaxWidth()) { Text("查看 yt-dlp 发布记录") } }
        TextButton(onClick = { uriHandler.openUri("https://mirrors.tuna.tsinghua.edu.cn/help/pypi/") }, modifier = Modifier.fillMaxWidth()) {
            Text("查看 PyPI 镜像说明")
        }
    }
    SettingsGroup("组件详情", sectionId = "updates.about") {
        TextButton(onClick = { state.showComponentDetails = !state.showComponentDetails }, modifier = Modifier.fillMaxWidth()) { Text(if (state.showComponentDetails) "收起组件详情" else "展开组件详情") }
        if (state.showComponentDetails) {
            InfoRow("JavaScript 运行时", "QuickJS-NG 0.15.1")
            InfoRow("FFmpeg / ffprobe", ffmpegRuntimeStatus)
            InfoRow("合并并发", "目前没有独立的封装并发设置；任务数量受队列活动任务上限控制。")
            InfoRow("yt-dlp EJS", "yt-dlp-ejs 0.9.0")
            InfoRow("PO Token", "由独立的 Android WebView BotGuard Provider 按需生成。")
            InfoRow("更新安全", "PyPI SHA-256 校验、私有目录暂存、路径穿越防护、原子切换与失败回滚。")
        }
    }
}
