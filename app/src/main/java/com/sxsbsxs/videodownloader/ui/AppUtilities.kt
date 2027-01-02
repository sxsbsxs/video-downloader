package com.sxsbsxs.videodownloader.ui

import android.webkit.CookieManager
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import android.webkit.MimeTypeMap
import java.io.File
import com.sxsbsxs.videodownloader.security.BiliQrLoginService
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.sxsbsxs.videodownloader.data.model.DownloadStatus
import com.sxsbsxs.videodownloader.data.model.DownloadTask
import com.sxsbsxs.videodownloader.data.settings.AppSettingsStore
import com.sxsbsxs.videodownloader.data.settings.ThemePreference
import com.sxsbsxs.videodownloader.domain.DownloadRepository
import com.sxsbsxs.videodownloader.engine.DownloadManager
import com.sxsbsxs.videodownloader.engine.LinkInputParser
import com.sxsbsxs.videodownloader.diagnostics.DownloadLogStore
import com.sxsbsxs.videodownloader.engine.bilibili.BiliLinkParser
import com.sxsbsxs.videodownloader.engine.bilibili.BiliMediaProbe
import com.sxsbsxs.videodownloader.engine.bilibili.BiliCollectionProbe
import com.sxsbsxs.videodownloader.security.CookieAccount
import com.sxsbsxs.videodownloader.security.CookieVault
import com.sxsbsxs.videodownloader.security.YoutubeCookieProfileStore
import com.sxsbsxs.videodownloader.security.YoutubeAccountProfileService
import com.sxsbsxs.videodownloader.security.NetscapeCookieCodec
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpMetadataProbe
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpPlaylistProbe
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpRuntimeUpdater
import com.sxsbsxs.videodownloader.ui.screens.*
import com.sxsbsxs.videodownloader.ui.theme.AppThemeMode
import com.sxsbsxs.videodownloader.ui.theme.AccentIndigo
import com.sxsbsxs.videodownloader.ui.theme.BilibiliBlue
import com.sxsbsxs.videodownloader.ui.theme.BilibiliPink
import com.sxsbsxs.videodownloader.ui.theme.BiliAndYtTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun String?.toAccentColor(): Color? = when (this) {
    "sakura" -> com.sxsbsxs.videodownloader.ui.theme.AccentSakura
    "coral" -> com.sxsbsxs.videodownloader.ui.theme.AccentCoral
    "amber" -> com.sxsbsxs.videodownloader.ui.theme.AccentAmber
    "forest" -> com.sxsbsxs.videodownloader.ui.theme.AccentForest
    "teal" -> com.sxsbsxs.videodownloader.ui.theme.AccentTeal
    "sky" -> com.sxsbsxs.videodownloader.ui.theme.AccentSky
    "indigo" -> AccentIndigo
    "violet" -> com.sxsbsxs.videodownloader.ui.theme.AccentViolet
    // Legacy preference keys kept readable after the palette unification.
    "bilibili-pink" -> BilibiliPink
    "bilibili-blue" -> BilibiliBlue
    else -> null
}

internal fun Color?.toAccentKey(): String? = when (this) {
    com.sxsbsxs.videodownloader.ui.theme.AccentSakura -> "sakura"
    com.sxsbsxs.videodownloader.ui.theme.AccentCoral -> "coral"
    com.sxsbsxs.videodownloader.ui.theme.AccentAmber -> "amber"
    com.sxsbsxs.videodownloader.ui.theme.AccentForest -> "forest"
    com.sxsbsxs.videodownloader.ui.theme.AccentTeal -> "teal"
    com.sxsbsxs.videodownloader.ui.theme.AccentSky -> "sky"
    AccentIndigo -> "indigo"
    com.sxsbsxs.videodownloader.ui.theme.AccentViolet -> "violet"
    else -> null
}

internal fun ThemePreference.toAppThemeMode() = when (this) {
    ThemePreference.SYSTEM -> AppThemeMode.SYSTEM
    ThemePreference.LIGHT -> AppThemeMode.LIGHT
    ThemePreference.DARK -> AppThemeMode.DARK
    ThemePreference.OLED -> AppThemeMode.OLED
}

internal fun AppThemeMode.toThemePreference() = when (this) {
    AppThemeMode.SYSTEM -> ThemePreference.SYSTEM
    AppThemeMode.LIGHT -> ThemePreference.LIGHT
    AppThemeMode.DARK -> ThemePreference.DARK
    AppThemeMode.OLED -> ThemePreference.OLED
}

internal data class ResolvedMediaUri(val uri: Uri, val displayName: String, val mimeType: String)

internal fun resolveDownloadedMedia(context: android.content.Context, path: String?): ResolvedMediaUri {
    val value = path?.takeIf(String::isNotBlank)
        ?: throw IllegalStateException("下载文件路径不存在。")
    val uri: Uri
    val displayName: String
    if (value.startsWith("content://", ignoreCase = true)) {
        uri = Uri.parse(value)
        displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()?.takeIf(String::isNotBlank) ?: "download"
        check(runCatching { context.contentResolver.openFileDescriptor(uri, "r")?.use { true } }.getOrDefault(false) == true) {
            "无法读取公共目录中的媒体文件，请检查目录授权。"
        }
    } else {
        val file = File(value).canonicalFile
        check(file.isFile && file.canRead()) { "找不到可访问的下载文件。" }
        uri = if (value.startsWith("file://", ignoreCase = true)) {
            Uri.parse(value)
        } else {
            FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        }
        displayName = file.name
    }
    val extension = displayName.substringAfterLast('.', "").lowercase()
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
        ?: if (extension in setOf("mp3", "m4a", "aac", "flac", "wav", "opus")) "audio/*" else "video/*"
    return ResolvedMediaUri(uri, displayName, mime)
}

internal fun openDownloadedFile(context: android.content.Context, path: String?) {
    val media = resolveDownloadedMedia(context, path)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(media.uri, media.mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = android.content.ClipData.newUri(context.contentResolver, media.displayName, media.uri)
    }
    context.startActivity(Intent.createChooser(intent, "打开媒体文件"))
}

internal fun shareDownloadedFile(context: android.content.Context, path: String?) {
    val media = resolveDownloadedMedia(context, path)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = media.mimeType
        putExtra(Intent.EXTRA_STREAM, media.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = android.content.ClipData.newUri(context.contentResolver, media.displayName, media.uri)
    }
    context.startActivity(Intent.createChooser(intent, "分享媒体文件"))
}


internal data class AppRelease(
    val tag: String,
    val url: String,
    val notes: String,
    val apkAsset: AppUpdateAsset?
)

internal fun fetchLatestAppRelease(): AppRelease {
    val connection = (URL("https://api.github.com/repos/sxsbsxs/video-downloader/releases/latest")
        .openConnection() as HttpURLConnection)
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 12_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "BiliAndYtDownload-Android")
        val status = connection.responseCode
        if (status !in 200..299) error("GitHub API HTTP $status")
        val json = JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        val tag = json.optString("tag_name").trim()
        val url = json.optString("html_url").trim()
        require(tag.isNotBlank() && url.startsWith("https://github.com/")) { "Release 信息无效" }
        val assets = json.optJSONArray("assets")
        val apk = (0 until (assets?.length() ?: 0))
            .mapNotNull { assets?.optJSONObject(it) }
            .filter { it.optString("name").endsWith(".apk", true) }
            .sortedBy { if (it.optString("name").contains("universal", true)) 0 else 1 }
            .firstOrNull()
        val verifiedAsset = apk?.let { item ->
            val assetName = item.optString("name")
            val assetUrl = item.optString("browser_download_url")
            var digest = item.optString("digest").removePrefix("sha256:")
            if (!digest.matches(Regex("[a-fA-F0-9]{64}"))) {
                val manifest = (0 until (assets?.length() ?: 0))
                    .mapNotNull { assets?.optJSONObject(it) }
                    .firstOrNull { it.optString("name") == "SHA256SUMS.txt" }
                if (manifest != null) {
                    val manifestUrl = manifest.optString("browser_download_url")
                    digest = fetchHttpsText(manifestUrl).lineSequence()
                        .map { it.trim() }
                        .firstOrNull { line ->
                            val fields = line.split(Regex("\\s+"), limit = 2)
                            fields.size == 2 && fields[1].trimStart('*') == assetName
                        }?.substringBefore(' ')?.trim()?.takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) }.orEmpty()
                }
            }
            if (assetUrl.startsWith("https://github.com/") &&
                digest.matches(Regex("[a-fA-F0-9]{64}"))) {
                AppUpdateAsset(assetUrl, assetName, digest.lowercase())
            } else null
        }
        return AppRelease(tag, url, json.optString("body").trim(), verifiedAsset)
    } finally {
        connection.disconnect()
    }
}

internal fun fetchHttpsText(value: String): String {
    require(value.startsWith("https://github.com/")) { "校验清单地址无效。" }
    val connection = URL(value).openConnection() as HttpURLConnection
    try {
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 12_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("User-Agent", "BiliAndYtDownload-Android")
        check(connection.responseCode in 200..299) { "下载 SHA-256 清单失败：HTTP ${connection.responseCode}" }
        check(connection.url.toString().startsWith("https://")) { "校验清单发生不安全跳转。" }
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

internal fun isNewerAppVersion(candidate: String, current: String): Boolean {
    // Local/default builds use a placeholder version ("0.2.0", with "-debug" in debug builds)
    // that is not comparable with CalVer release tags such as v2027.1.2.4.
    if (current == "0.2.0" || current.endsWith("-debug")) return false
    fun parts(value: String) = Regex("""\d+""").findAll(value).take(4).mapNotNull { it.value.toIntOrNull() }.toList()
    val left = parts(candidate)
    val right = parts(current)
    if (left.isEmpty() || right.isEmpty()) return false
    for (index in 0 until maxOf(left.size, right.size)) {
        val a = left.getOrElse(index) { 0 }
        val b = right.getOrElse(index) { 0 }
        if (a != b) return a > b
    }
    return false
}
