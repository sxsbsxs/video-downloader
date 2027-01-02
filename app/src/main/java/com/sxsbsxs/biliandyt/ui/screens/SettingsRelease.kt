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

internal data class GitHubReleaseInfo(
    val tag: String,
    val url: String,
    val notes: String,
    val apkAsset: AppUpdateAsset? = null
)

internal fun fetchLatestGitHubRelease(owner: String, repository: String): GitHubReleaseInfo {
    val endpoint = URL("https://api.github.com/repos/" + owner + "/" + repository + "/releases/latest")
    val connection = endpoint.openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 12_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "BiliAndYtDownload-Android")
        val status = connection.responseCode
        if (status !in 200..299) throw IllegalStateException("GitHub API HTTP " + status)
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(body)
        val tag = json.optString("tag_name").trim()
        val url = json.optString("html_url").trim()
        require(tag.isNotBlank() && url.startsWith("https://github.com/")) { "GitHub 未返回有效的 Release 信息" }
        val assets = json.optJSONArray("assets")
        var apkAsset: AppUpdateAsset? = null
        if (assets != null) {
            val apk = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
            val manifest = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
                .firstOrNull { it.optString("name").equals("SHA256SUMS.txt", ignoreCase = true) }
            if (apk != null && manifest != null) {
                val manifestUrl = manifest.optString("browser_download_url")
                val manifestConnection = URL(manifestUrl).openConnection() as HttpURLConnection
                try {
                    manifestConnection.connectTimeout = 12_000
                    manifestConnection.readTimeout = 15_000
                    manifestConnection.setRequestProperty("User-Agent", "BiliAndYtDownload-Android")
                    if (manifestConnection.responseCode in 200..299) {
                        val sums = manifestConnection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val apkName = apk.optString("name")
                        val digest = sums.lineSequence().mapNotNull { line ->
                            val match = Regex("^([a-fA-F0-9]{64})\\s+\\*?(.+)$").matchEntire(line.trim())
                            match?.takeIf { it.groupValues[2] == apkName }?.groupValues?.get(1)
                        }.firstOrNull()
                        val downloadUrl = apk.optString("browser_download_url")
                        if (!digest.isNullOrBlank() && downloadUrl.startsWith("https://github.com/")) {
                            apkAsset = AppUpdateAsset(downloadUrl, apkName, digest)
                        }
                    }
                } finally {
                    manifestConnection.disconnect()
                }
            }
        }
        return GitHubReleaseInfo(tag, url, json.optString("body").trim(), apkAsset)
    } finally { connection.disconnect() }
}

internal fun isVersionNewer(candidate: String, current: String): Boolean {
    if (current == "0.2.0" || current.endsWith("-debug")) return false
    fun parts(value: String): List<Int> = Regex("""\d+""").findAll(value).take(4).mapNotNull { it.value.toIntOrNull() }.toList()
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
