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
internal fun SettingsNetworkPage(youtubeSettings: YoutubeDownloadSettings, saveSettings: (YoutubeDownloadSettings) -> Unit, onConfirmDisableCertificateCheck: () -> Unit) {
        var proxyDraft by remember(youtubeSettings.proxy) { mutableStateOf(youtubeSettings.proxy) }
        var proxyError by remember { mutableStateOf<String?>(null) }
        var requestValidationError by remember { mutableStateOf<String?>(null) }
        var userAgentError by remember { mutableStateOf<String?>(null) }
        var rateError by remember { mutableStateOf<String?>(null) }
        var bufferError by remember { mutableStateOf<String?>(null) }
        var downloadDelayDraft by remember(youtubeSettings.downloadDelaySeconds) {
            mutableFloatStateOf(youtubeSettings.downloadDelaySeconds.toFloat())
        }
        var retriesDraft by remember(youtubeSettings.retries) {
            mutableFloatStateOf(youtubeSettings.retries.toFloat())
        }
        var fragmentRetriesDraft by remember(youtubeSettings.fragmentRetries) {
            mutableFloatStateOf(youtubeSettings.fragmentRetries.toFloat())
        }
        var timeoutDraft by remember(youtubeSettings.socketTimeoutSeconds) {
            mutableFloatStateOf(youtubeSettings.socketTimeoutSeconds.toFloat())
        }
        SettingsGroup("请求身份与请求头", sectionId = "network.headers") {
            var customUserAgent by remember(youtubeSettings.customUserAgent) {
                mutableStateOf(youtubeSettings.customUserAgent)
            }
            OutlinedTextField(
                value = customUserAgent,
                onValueChange = {
                    customUserAgent = it
                    runCatching { YoutubeSettingsValidation.normalizeUserAgent(it) }
                        .onSuccess { normalized ->
                            userAgentError = null
                            saveSettings(youtubeSettings.copy(customUserAgent = normalized))
                        }
                        .onFailure { userAgentError = it.message ?: "User-Agent 格式无效" }
                },
                modifier = Modifier.fillMaxWidth(),
                isError = userAgentError != null,
                label = { Text("自定义 User-Agent") },
                placeholder = { Text("留空使用 yt-dlp 默认值") },
                supportingText = {
                    Text(userAgentError ?: "最多 256 个字符；不允许换行或控制字符。")
                },
                singleLine = true
            )
            var refererDraft by remember(youtubeSettings.customReferer) {
                mutableStateOf(youtubeSettings.customReferer)
            }
            OutlinedTextField(
                value = refererDraft,
                onValueChange = { refererDraft = it; requestValidationError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Referer") },
                placeholder = { Text("https://example.com/") },
                supportingText = { Text("仅允许 HTTP(S) 地址；留空时不额外发送 Referer。") },
                singleLine = true
            )
            var headersDraft by remember(youtubeSettings.customRequestHeaders) {
                mutableStateOf(youtubeSettings.customRequestHeaders)
            }
            OutlinedTextField(
                value = headersDraft,
                onValueChange = { headersDraft = it; requestValidationError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("附加请求头") },
                placeholder = { Text("X-Requested-With: XMLHttpRequest\nAccept-Language: zh-CN") },
                supportingText = {
                    Text("每行一个 Header: Value。Cookie、Authorization 等凭证字段请使用 Cookie 管理。")
                },
                minLines = 2,
                maxLines = 5
            )
            Button(
                onClick = {
                    runCatching {
                        val normalizedReferer = YoutubeSettingsValidation.validateRefererForEditor(refererDraft)
                        val normalizedHeaders = YoutubeSettingsValidation.validateRequestHeadersForEditor(headersDraft)
                        normalizedReferer to normalizedHeaders
                    }.onSuccess { (normalizedReferer, normalizedHeaders) ->
                        requestValidationError = null
                        saveSettings(
                            youtubeSettings.copy(
                                customReferer = normalizedReferer,
                                customRequestHeaders = normalizedHeaders
                            )
                        )
                    }.onFailure {
                        requestValidationError = it.message ?: "请求头格式无效"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("保存请求头") }
            requestValidationError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            SettingsSwitchRow(
                "启用 Geo-bypass",
                "向 yt-dlp 请求绕过网站基于 IP 的地区限制；不保证目标网站接受。",
                youtubeSettings.geoBypass
            ) {
                saveSettings(youtubeSettings.copy(geoBypass = it))
            }
        }
                                SettingsGroup("网络连接", sectionId = "network.proxy") {
            OutlinedTextField(
                value = proxyDraft,
                onValueChange = {
                    proxyDraft = it
                    proxyError = null
                    runCatching { YoutubeSettingsValidation.normalizeProxy(it) }
                        .onSuccess { normalized ->
                            saveSettings(youtubeSettings.copy(proxy = normalized))
                        }
                        .onFailure { proxyError = it.message ?: "代理地址格式无效" }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("代理地址") },
                placeholder = { Text("http://主机:端口 或 socks5://主机:端口") },
                supportingText = { Text("支持 HTTP(S) 和 SOCKS5，留空为直连。") },
                singleLine = true
            )
            if (proxyError != null) Text(proxyError.orEmpty(), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
            Text(if (youtubeSettings.proxy.isBlank()) "当前为直连模式" else "应用内代理已配置（凭证不会在此处显示）",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
                                SettingsGroup("传输与重试", sectionId = "network.retries") {
                                    Text(
                                        "控制网络解析与下载连接的重试行为。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
            Text("下载间隔：${downloadDelayDraft.toInt()} 秒", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = downloadDelayDraft,
                onValueChange = { downloadDelayDraft = it },
                onValueChangeFinished = {
                    saveSettings(youtubeSettings.copy(downloadDelaySeconds = downloadDelayDraft.toInt().coerceIn(0, 300)))
                },
                valueRange = 0f..300f,
                steps = 0
            )
            Text(
                "限制新任务的启动频率；对单个视频任务无效。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("请求重试：${retriesDraft.toInt()} 次", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = retriesDraft,
                onValueChange = { retriesDraft = it },
                onValueChangeFinished = {
                    saveSettings(youtubeSettings.copy(retries = retriesDraft.toInt().coerceIn(0, 100)))
                },
                valueRange = 0f..100f,
                steps = 0
            )
            Text("HLS/DASH 分片重试：${fragmentRetriesDraft.toInt()} 次", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = fragmentRetriesDraft,
                onValueChange = { fragmentRetriesDraft = it },
                onValueChangeFinished = {
                    saveSettings(youtubeSettings.copy(fragmentRetries = fragmentRetriesDraft.toInt().coerceIn(0, 100)))
                },
                valueRange = 0f..100f,
                steps = 0
            )
            Text("连接超时：${timeoutDraft.toInt()} 秒", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = timeoutDraft,
                onValueChange = { timeoutDraft = it },
                onValueChangeFinished = {
                    saveSettings(youtubeSettings.copy(socketTimeoutSeconds = timeoutDraft.toInt().coerceIn(5, 300)))
                },
                valueRange = 5f..300f,
                steps = 0
            )
            SettingsSwitchRow("优先使用 IPv4", "解析和下载时不尝试 IPv6；部分网络环境下可能更稳定。", youtubeSettings.forceIpv4) {
                saveSettings(youtubeSettings.copy(forceIpv4 = it))
            }
            SettingsSwitchRow("跳过证书校验", "会降低 HTTPS 连接安全性；开启前需要再次确认。", youtubeSettings.noCheckCertificates) {
                if (it) onConfirmDisableCertificateCheck()
                else saveSettings(youtubeSettings.copy(noCheckCertificates = false))
            }
            var rate by remember(youtubeSettings.rateLimit) { mutableStateOf(youtubeSettings.rateLimit) }
            var buffer by remember(youtubeSettings.bufferSize) { mutableStateOf(youtubeSettings.bufferSize) }
            OutlinedTextField(
                value = rate,
                onValueChange = { value ->
                    rate = value
                    runCatching { YoutubeSettingsValidation.normalizeRate(value) }
                        .onSuccess { normalized ->
                            rateError = null
                            saveSettings(youtubeSettings.copy(rateLimit = normalized))
                        }
                        .onFailure { rateError = it.message ?: "限速格式无效" }
                },
                modifier = Modifier.fillMaxWidth(),
                isError = rateError != null,
                label = { Text("全局下载速度上限") },
                placeholder = { Text("例如 2M；留空表示不限速") },
                supportingText = { Text(rateError ?: "支持 K、M、G 单位；留空表示不限速。") },
                singleLine = true
            )
            OutlinedTextField(
                value = buffer,
                onValueChange = { value ->
                    buffer = value
                    runCatching { YoutubeSettingsValidation.normalizeBuffer(value) }
                        .onSuccess { normalized ->
                            bufferError = null
                            saveSettings(youtubeSettings.copy(bufferSize = normalized))
                        }
                        .onFailure { bufferError = it.message ?: "缓冲区格式无效" }
                },
                modifier = Modifier.fillMaxWidth(),
                isError = bufferError != null,
                label = { Text("接收缓冲区大小") },
                placeholder = { Text("例如 16M，留空使用默认值") },
                supportingText = { Text(bufferError ?: "支持 K、M、G 单位；留空使用 yt-dlp 默认值。") },
                singleLine = true
            )
        }
}
