package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.first
import androidx.compose.material.icons.outlined.Speed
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
import com.sxsbsxs.biliandyt.data.settings.AppGeneralPreferences
import com.sxsbsxs.biliandyt.data.settings.QueuePreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import com.sxsbsxs.biliandyt.storage.FileNameContext
import com.sxsbsxs.biliandyt.storage.FileNameTemplate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
import com.sxsbsxs.biliandyt.ui.components.AuroraEyebrow
import com.sxsbsxs.biliandyt.ui.components.AuroraIconBadge
import com.sxsbsxs.biliandyt.ui.components.GlassCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    taskCount: Int,
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    accent: Color?,
    onAccentChange: (Color?) -> Unit,
    defaultQuality: String,
    onDefaultQualityChange: (String) -> Unit,
    youtubeSettings: YoutubeDownloadSettings,
    onYoutubeSettingsChange: (YoutubeDownloadSettings) -> Unit,
    youtubeCookieSaved: Boolean,
    youtubeAccountName: String? = null,
    youtubeAccountHandle: String? = null,
    youtubeAccountAvatar: String? = null,
    onYoutubeLogin: () -> Unit,
    onManageYoutubeCookies: () -> Unit,
    onYoutubeCookieImported: () -> Unit,
    onClearYoutubeCookie: () -> Unit,
    biliCookieSaved: Boolean,
    biliAccountName: String? = null,
    biliAccountFace: String? = null,
    onBiliLogin: () -> Unit,
    onClearBiliCookie: () -> Unit,
    onCleanupTemporaryFiles: () -> Unit,
    onClearHistory: () -> Unit = {},
    onQueueConstraintsChanged: () -> Unit = {},
    openUpdateOnStart: Boolean = false,
    openAccountsOnStart: Boolean = false,
    bottomSystemInset: androidx.compose.ui.unit.Dp = Dimens.d0
) {
    var showSpeedTestFromSettings by remember { mutableStateOf(false) }
    var page by remember(openUpdateOnStart, openAccountsOnStart) {
        mutableStateOf<SettingsPage?>(
            when {
                openUpdateOnStart -> SettingsPage.UPDATING
                openAccountsOnStart -> SettingsPage.ACCOUNTS
                else -> null
            }
        )
    }
    var confirmClearAccount by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var focusTarget by remember(openUpdateOnStart, openAccountsOnStart) {
        mutableStateOf(
            when {
                openUpdateOnStart -> SettingsSearchTarget(sectionId = "updates.app")
                openAccountsOnStart -> SettingsSearchTarget(sectionId = "network.accounts.qr")
                else -> null
            }
        )
    }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    var confirmDisableCertificateCheck by remember { mutableStateOf(false) }
    var showThirdPartyLicenses by remember { mutableStateOf(false) }
    var selectedLicenseAsset by remember { mutableStateOf("THIRD_PARTY_NOTICES.md") }

    val thirdPartyLicenseChoices = remember {
        listOf(
            "THIRD_PARTY_NOTICES.md" to "组件清单",
            "licenses/GPL-3.0.txt" to "GPL-3.0",
            "licenses/Unlicense.txt" to "Unlicense",
            "licenses/QuickJS-NG-MIT.txt" to "MIT · QuickJS-NG"
        )
    }
    val thirdPartyLicenseText = remember(context, showThirdPartyLicenses, selectedLicenseAsset) {
        if (showThirdPartyLicenses) {
            runCatching {
                context.assets.open(selectedLicenseAsset).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrElse { "无法读取许可文本：${it.message ?: "未知错误"}" }
        } else ""
    }
    val updateState = remember { SettingsUpdateState() }
    val settingsStore = remember(context) { AppSettingsStore(context) }
    val youtubeCookieProfileStore = remember(context) { YoutubeCookieProfileStore(context) }
    val generalPreferences by settingsStore.generalPreferences.collectAsState(initial = AppGeneralPreferences())
    val queuePreferences by settingsStore.queuePreferences.collectAsState(initial = QueuePreferences())
    val downloadTreeUri by settingsStore.downloadTreeUri.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val saveGeneralPreferences: (AppGeneralPreferences) -> Unit = { value ->
        scope.launch { settingsStore.setGeneralPreferences(value) }
    }
    val saveQueuePreferences: (QueuePreferences) -> Unit = { value ->
        scope.launch {
            val onlyChargingChanged = value.onlyCharging != queuePreferences.onlyCharging
            settingsStore.setQueuePreferences(value)
            if (onlyChargingChanged) onQueueConstraintsChanged()
        }
    }
    var saveFeedbackJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val saveSettings: (YoutubeDownloadSettings) -> Unit = { updated ->
        onYoutubeSettingsChange(updated)
        saveFeedbackJob?.cancel()
        saveFeedbackJob = scope.launch {
            kotlinx.coroutines.delay(700)
            android.widget.Toast.makeText(context, "设置已保存", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    fun searchSwitchValue(key: String): Boolean = when (key) {
        "dynamicColor" -> dynamicColor
        "clipboardLinkDetection" -> generalPreferences.clipboardLinkDetection
        "receiveSharedLinks" -> generalPreferences.receiveSharedLinks
        "keepScreenOn" -> generalPreferences.keepScreenOn
        "progressNotifications" -> generalPreferences.progressNotifications
        "notifyOnCompletion" -> youtubeSettings.notifyOnCompletion
        "retainFailedTasks" -> queuePreferences.retainFailedTasks
        "failureNotifications" -> generalPreferences.failureNotifications
        "restrictFilenames" -> youtubeSettings.restrictFilenames
        "sponsorBlock" -> youtubeSettings.sponsorBlock
        "deArrowEnabled" -> youtubeSettings.deArrowEnabled
        "lyricsEnabled" -> youtubeSettings.lyricsEnabled
        "writeSubtitles" -> youtubeSettings.writeSubtitles
        "embedMetadata" -> youtubeSettings.embedMetadata
        "embedThumbnail" -> youtubeSettings.embedThumbnail
        "writeThumbnail" -> youtubeSettings.writeThumbnail
        "embedSubtitles" -> youtubeSettings.embedSubtitles
        "embedChapters" -> youtubeSettings.embedChapters
        "biliDownloadCover" -> youtubeSettings.biliDownloadCover
        "biliDownloadDanmaku" -> youtubeSettings.biliDownloadDanmaku
        "biliDownloadSubtitles" -> youtubeSettings.biliDownloadSubtitles
        "biliBurnDanmaku" -> youtubeSettings.biliBurnDanmaku
        "writeDescription" -> youtubeSettings.writeDescription
        "writeInfoJson" -> youtubeSettings.writeInfoJson
        "splitByChapters" -> youtubeSettings.splitByChapters
        "audioMultiStreams" -> youtubeSettings.audioMultiStreams
        "forceKeyframesAtCuts" -> youtubeSettings.forceKeyframesAtCuts
        "mtime" -> youtubeSettings.mtime
        "writeAutoSubtitles" -> youtubeSettings.writeAutoSubtitles
        "keepSubtitleFiles" -> youtubeSettings.keepSubtitleFiles
        "lyricsEmbed" -> youtubeSettings.lyricsEmbed
        "lyricsSaveLrc" -> youtubeSettings.lyricsSaveLrc
        "convertAudioFormat" -> youtubeSettings.convertAudioFormat
        "formatSortingEnabled" -> youtubeSettings.formatSortingEnabled
        "wifiOnly" -> youtubeSettings.wifiOnly
        "onlyCharging" -> queuePreferences.onlyCharging
        "cleanupPartialFiles" -> youtubeSettings.cleanupPartialFiles
        "incognito" -> youtubeSettings.incognito
        "dontFetchData" -> youtubeSettings.dontFetchData
        "downloadArchive" -> youtubeSettings.downloadArchive
        "forceIpv4" -> youtubeSettings.forceIpv4
        "geoBypass" -> youtubeSettings.geoBypass
        "autoRefreshExpiredUrls" -> youtubeSettings.autoRefreshExpiredUrls
        "burnSubtitles" -> youtubeSettings.burnSubtitles
        "useAria2c" -> youtubeSettings.useAria2c
        "useGoDownloader" -> youtubeSettings.useGoDownloader
        "autoPoTokenProvider" -> youtubeSettings.autoPoTokenProvider
        else -> false
    }

    fun setSearchSwitch(key: String, enabled: Boolean) {
        when (key) {
            "dynamicColor" -> onDynamicColorChange(enabled)
            "clipboardLinkDetection" -> saveGeneralPreferences(generalPreferences.copy(clipboardLinkDetection = enabled))
            "receiveSharedLinks" -> saveGeneralPreferences(generalPreferences.copy(receiveSharedLinks = enabled))
            "keepScreenOn" -> saveGeneralPreferences(generalPreferences.copy(keepScreenOn = enabled))
            "progressNotifications" -> saveGeneralPreferences(generalPreferences.copy(progressNotifications = enabled))
            "notifyOnCompletion" -> saveSettings(youtubeSettings.copy(notifyOnCompletion = enabled))
            "retainFailedTasks" -> saveQueuePreferences(queuePreferences.copy(retainFailedTasks = enabled))
            "failureNotifications" -> saveGeneralPreferences(generalPreferences.copy(failureNotifications = enabled))
            "restrictFilenames" -> saveSettings(youtubeSettings.copy(restrictFilenames = enabled))
            "sponsorBlock" -> saveSettings(youtubeSettings.copy(sponsorBlock = enabled))
            "deArrowEnabled" -> saveSettings(youtubeSettings.copy(deArrowEnabled = enabled))
            "lyricsEnabled" -> saveSettings(youtubeSettings.copy(lyricsEnabled = enabled))
            "writeSubtitles" -> saveSettings(youtubeSettings.copy(writeSubtitles = enabled))
            "embedMetadata" -> saveSettings(youtubeSettings.copy(embedMetadata = enabled))
            "embedThumbnail" -> saveSettings(youtubeSettings.copy(embedThumbnail = enabled))
            "writeThumbnail" -> saveSettings(youtubeSettings.copy(writeThumbnail = enabled))
            "embedSubtitles" -> saveSettings(youtubeSettings.copy(embedSubtitles = enabled))
            "embedChapters" -> saveSettings(youtubeSettings.copy(embedChapters = enabled))
            "biliDownloadCover" -> saveSettings(youtubeSettings.copy(biliDownloadCover = enabled))
            "biliDownloadDanmaku" -> saveSettings(youtubeSettings.copy(biliDownloadDanmaku = enabled))
            "biliDownloadSubtitles" -> saveSettings(youtubeSettings.copy(biliDownloadSubtitles = enabled))
            "biliBurnDanmaku" -> saveSettings(youtubeSettings.copy(biliBurnDanmaku = enabled))
            "writeDescription" -> saveSettings(youtubeSettings.copy(writeDescription = enabled))
            "writeInfoJson" -> saveSettings(youtubeSettings.copy(writeInfoJson = enabled))
            "splitByChapters" -> saveSettings(youtubeSettings.copy(splitByChapters = enabled))
            "audioMultiStreams" -> saveSettings(youtubeSettings.copy(audioMultiStreams = enabled))
            "forceKeyframesAtCuts" -> saveSettings(youtubeSettings.copy(forceKeyframesAtCuts = enabled))
            "mtime" -> saveSettings(youtubeSettings.copy(mtime = enabled))
            "writeAutoSubtitles" -> saveSettings(youtubeSettings.copy(writeAutoSubtitles = enabled))
            "keepSubtitleFiles" -> saveSettings(youtubeSettings.copy(keepSubtitleFiles = enabled))
            "lyricsEmbed" -> saveSettings(youtubeSettings.copy(lyricsEmbed = enabled))
            "lyricsSaveLrc" -> saveSettings(youtubeSettings.copy(lyricsSaveLrc = enabled))
            "convertAudioFormat" -> saveSettings(youtubeSettings.copy(convertAudioFormat = enabled))
            "formatSortingEnabled" -> saveSettings(youtubeSettings.copy(formatSortingEnabled = enabled))
            "wifiOnly" -> saveSettings(youtubeSettings.copy(wifiOnly = enabled, meteredNetworks = true))
            "onlyCharging" -> saveQueuePreferences(queuePreferences.copy(onlyCharging = enabled))
            "cleanupPartialFiles" -> saveSettings(youtubeSettings.copy(cleanupPartialFiles = enabled))
            "incognito" -> saveSettings(youtubeSettings.copy(incognito = enabled))
            "dontFetchData" -> saveSettings(youtubeSettings.copy(dontFetchData = enabled))
            "downloadArchive" -> saveSettings(youtubeSettings.copy(downloadArchive = enabled))
            "forceIpv4" -> saveSettings(youtubeSettings.copy(forceIpv4 = enabled))
            "geoBypass" -> saveSettings(youtubeSettings.copy(geoBypass = enabled))
            "autoRefreshExpiredUrls" -> saveSettings(youtubeSettings.copy(autoRefreshExpiredUrls = enabled))
            "burnSubtitles" -> saveSettings(
                youtubeSettings.copy(
                    burnSubtitles = enabled,
                    writeSubtitles = if (enabled) true else youtubeSettings.writeSubtitles
                )
            )
            "useAria2c" -> saveSettings(
                youtubeSettings.copy(
                    useAria2c = enabled,
                    useGoDownloader = if (enabled) false else youtubeSettings.useGoDownloader
                )
            )
            "useGoDownloader" -> saveSettings(
                youtubeSettings.copy(
                    useGoDownloader = enabled,
                    useAria2c = if (enabled) false else youtubeSettings.useAria2c
                )
            )
            "autoPoTokenProvider" -> saveSettings(youtubeSettings.copy(autoPoTokenProvider = enabled))
        }
    }

    fun searchSliderValue(key: String): Int = when (key) {
        "maxConcurrentDownloads" -> youtubeSettings.maxConcurrentDownloads
        "maxConcurrentConnections" -> youtubeSettings.maxConcurrentConnections
        "maxFilenameLength" -> youtubeSettings.maxFilenameLength
        "historyRetentionDays" -> queuePreferences.historyRetentionDays
        "historyMaxItems" -> queuePreferences.historyMaxItems
        "downloadDelaySeconds" -> youtubeSettings.downloadDelaySeconds
        "retries" -> youtubeSettings.retries
        "fragmentRetries" -> youtubeSettings.fragmentRetries
        "socketTimeoutSeconds" -> youtubeSettings.socketTimeoutSeconds
        else -> 0
    }

    fun setSearchSliderValue(key: String, value: Int) {
        when (key) {
            "maxConcurrentDownloads" -> saveSettings(youtubeSettings.copy(maxConcurrentDownloads = value.coerceIn(1, 10)))
            "maxConcurrentConnections" -> saveSettings(youtubeSettings.copy(maxConcurrentConnections = value.coerceIn(1, 256)))
            "maxFilenameLength" -> saveSettings(youtubeSettings.copy(maxFilenameLength = value.coerceIn(64, 240)))
            "historyRetentionDays" -> saveQueuePreferences(queuePreferences.copy(historyRetentionDays = value.coerceIn(1, 3650)))
            "historyMaxItems" -> saveQueuePreferences(queuePreferences.copy(historyMaxItems = (value / 50 * 50).coerceIn(50, 10000)))
            "downloadDelaySeconds" -> saveSettings(youtubeSettings.copy(downloadDelaySeconds = value.coerceIn(0, 60)))
            "retries" -> saveSettings(youtubeSettings.copy(retries = value.coerceIn(0, 100)))
            "fragmentRetries" -> saveSettings(youtubeSettings.copy(fragmentRetries = value.coerceIn(0, 100)))
            "socketTimeoutSeconds" -> saveSettings(youtubeSettings.copy(socketTimeoutSeconds = value.coerceIn(5, 300)))
        }
    }

    var transferMessage by remember { mutableStateOf("尚未导入或导出") }
    var pendingCookieBackup by remember { mutableStateOf<String?>(null) }
    var importingBackupCookies by remember { mutableStateOf(false) }
    val youtubeBackupCookieLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("无法读取备份文件")
                }
            }.onSuccess { backup ->
                val hasCookies = runCatching { JSONObject(backup).optJSONArray("cookies") != null }.getOrDefault(false)
                if (hasCookies) pendingCookieBackup = backup
                else transferMessage = "备份中没有 Cookie 数据。"
            }.onFailure { transferMessage = "读取备份失败：" + (it.message ?: "文件格式无效") }
        }
    }
    val exportSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { settingsStore.exportSettingsJson() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                        ?: error("无法创建设置备份文件")
                }
            }.onSuccess { transferMessage = "设置备份已导出。" }
             .onFailure { transferMessage = "导出失败：" + (it.message ?: "未知错误") }
        }
    }
    val importSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("无法读取设置文件")
                }
                settingsStore.importSettingsJson(json)
            }.onSuccess { count -> transferMessage = "已读取 $count 项设置；无效或不支持的项目保留原值。" }
             .onFailure { transferMessage = "导入失败：" + (it.message ?: "文件格式无效") }
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }.onSuccess {
                scope.launch { settingsStore.setDownloadTreeUri(uri.toString()); android.widget.Toast.makeText(context, "保存位置已更新", android.widget.Toast.LENGTH_SHORT).show() }
            }
        }
    }
    fun leaveOrUp() {
        when {
            page == null -> onBack()
            page == SettingsPage.ACCOUNTS -> {
                if (openAccountsOnStart) onBack()
                else {
                    page = SettingsPage.NETWORK
                    focusTarget = null
                }
            }
            openUpdateOnStart && page == SettingsPage.UPDATING -> onBack()
            else -> { page = null; focusTarget = null }
        }
    }
    BackHandler { leaveOrUp() }

    val settingsScrollState = rememberScrollState()
    LaunchedEffect(page) { settingsScrollState.scrollTo(0) }
    val appBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column(
        Modifier.fillMaxSize()
            .background(Color.Transparent)
            .nestedScroll(appBarScrollBehavior.nestedScrollConnection)
    ) {
        LargeTopAppBar(
            title = { Text(page?.title ?: "设置") },
            navigationIcon = {
                IconButton(onClick = { leaveOrUp() }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                }
            },
            actions = {
                if (page != null) {
                    IconButton(onClick = {
                        page = null
                        focusTarget = null
                        searchQuery = ""
                    }) {
                        Icon(Icons.Outlined.Search, contentDescription = "搜索设置")
                    }
                }
            },
            scrollBehavior = appBarScrollBehavior,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = MaterialTheme.aurora.background.copy(alpha = 0.88f)
            )
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().clipToBounds()
                .verticalScroll(settingsScrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = bottomSystemInset + Dimens.d24),
            verticalArrangement = Arrangement.spacedBy(Dimens.d16)
        ) {
            if (page == null) {
                CompositionLocalProvider(LocalSettingsSearchTarget provides focusTarget) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        glow = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.aurora.accent.copy(alpha = 0.14f))
                                    .border(
                                        1.dp,
                                        MaterialTheme.aurora.accent.copy(alpha = 0.34f),
                                        RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    AuroraIcons.SparkFilled,
                                    contentDescription = null,
                                    tint = MaterialTheme.aurora.accent,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                AuroraEyebrow("AURORA SETTINGS", color = MaterialTheme.aurora.accent.copy(alpha = 0.82f))
                                Text(
                                    "视频下载工作台",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.aurora.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    "v${com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME} · 安静、专注的媒体收藏",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.aurora.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            placeholder = { Text("搜索设置", color = MaterialTheme.aurora.textMuted) },
                            leadingIcon = {
                                Icon(
                                    AuroraIcons.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.aurora.textMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            AuroraIcons.Close,
                                            contentDescription = "清除搜索",
                                            tint = MaterialTheme.aurora.textSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                cursorColor = MaterialTheme.aurora.accent
                            )
                        )
                    }

                    val filteredSettings = remember(searchQuery) {
                        val query = searchQuery.trim().lowercase()
                        if (query.isBlank()) emptyList()
                        else settingsSearchCatalog.filter { item ->
                            listOf(item.title, item.description, item.group, item.keywords)
                                .any { it.lowercase().contains(query) }
                        }
                    }

                    if (searchQuery.isNotBlank()) {
                        if (filteredSettings.isEmpty()) {
                            Text(
                                "没有找到匹配的设置项。",
                                modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.d28),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            filteredSettings.groupBy { it.group }.forEach { (group, items) ->
                                SettingsGroup(group) {
                                    items.forEach { item ->
                                        val isDirectSwitch = item.switchKey != null
                                        val isDirectSlider = item.sliderKey != null
                                        val currentSliderValue = item.sliderKey?.let(::searchSliderValue) ?: 0
                                        var sliderDraft by remember(item.sliderKey, currentSliderValue) {
                                            mutableFloatStateOf(currentSliderValue.toFloat())
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth()
                                                .clip(AppShapes.small)
                                                .background(MaterialTheme.aurora.accent.copy(alpha = 0.06f))
                                                .then(
                                                    if (!isDirectSwitch && !isDirectSlider) {
                                                        Modifier.clickable {
                                                            when {
                                                                item.page != null -> {
                                                                    page = item.page
                                                                    focusTarget = SettingsSearchTarget(item.sectionId, item.title)
                                                                }
                                                                item.sectionId == "root.backup" && item.title == "导出设置" -> {
                                                                    focusTarget = SettingsSearchTarget(item.sectionId, item.title)
                                                                    exportSettingsLauncher.launch("media-downloader-settings.json")
                                                                }
                                                                item.sectionId == "root.backup" && item.title == "导入设置" -> {
                                                                    focusTarget = SettingsSearchTarget(item.sectionId, item.title)
                                                                    importSettingsLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                                                                }
                                                                item.sectionId == "network.cookie.profiles" -> onManageYoutubeCookies()
                                                                else -> focusTarget = SettingsSearchTarget(item.sectionId, item.title)
                                                            }
                                                            searchQuery = ""
                                                        }
                                                    } else Modifier
                                                )
                                                .padding(horizontal = Dimens.d12, vertical = Dimens.d10),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Dimens.d10)
                                        ) {
                                            if (!isDirectSlider) {
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
                                                    Text(item.title, style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        item.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            when {
                                                item.switchKey != null -> Switch(
                                                    checked = searchSwitchValue(item.switchKey),
                                                    onCheckedChange = { setSearchSwitch(item.switchKey, it) }
                                                )
                                                item.sliderKey != null -> {
                                                    Column(Modifier.fillMaxWidth()) {
                                                        Row(
                                                            Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                item.title,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Text(
                                                                sliderDraft.toInt().toString() + item.sliderUnit,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                        Text(
                                                            item.description,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Slider(
                                                            value = sliderDraft.coerceIn(item.sliderMin.toFloat(), item.sliderMax.toFloat()),
                                                            onValueChange = { sliderDraft = it },
                                                            onValueChangeFinished = {
                                                                setSearchSliderValue(item.sliderKey, sliderDraft.toInt())
                                                            },
                                                            valueRange = item.sliderMin.toFloat()..item.sliderMax.toFloat(),
                                                            steps = item.sliderSteps
                                                        )
                                                    }
                                                }
                                                else -> Icon(
                                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                    contentDescription = "打开",
                                                    tint = MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.size(Dimens.d20)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val summaryFor: (SettingsPage) -> String = { entry ->
                            when (entry) {
                                SettingsPage.APPEARANCE -> "主题、界面、剪贴板与通知"
                                SettingsPage.DOWNLOAD -> "保存目录、文件名、分片并发与临时文件"
                                SettingsPage.PROCESSING -> "默认画质、容器、编码、字幕与封面"
                                SettingsPage.QUEUE -> "任务并发、网络约束、历史保留与清理"
                                SettingsPage.NETWORK -> "代理、自定义请求头、证书校验与超时"
                                SettingsPage.ACCOUNTS -> "扫码登录、网页登录、Cookie 配置与授权状态"
                                SettingsPage.ADVANCED -> "yt-dlp、aria2c、Player Client 与 PO Token"
                                SettingsPage.UPDATING -> "应用更新、yt-dlp 运行时与版本信息"
                            }
                        }
                        SettingsGroup("下载与画质", sectionId = "root.download") {
                            SettingsEntry(
                                page = SettingsPage.DOWNLOAD, summary = summaryFor(SettingsPage.DOWNLOAD),
                                first = true, last = false
                            ) { page = SettingsPage.DOWNLOAD; focusTarget = null }
                            SettingsEntry(
                                page = SettingsPage.PROCESSING, summary = summaryFor(SettingsPage.PROCESSING),
                                first = false, last = true
                            ) { page = SettingsPage.PROCESSING; focusTarget = null }
                        }
                        SettingsGroup("网络与并发", sectionId = "root.network") {
                            SettingsEntry(
                                page = SettingsPage.NETWORK, summary = summaryFor(SettingsPage.NETWORK),
                                first = true, last = false
                            ) { page = SettingsPage.NETWORK; focusTarget = null }
                            SettingsEntry(
                                page = SettingsPage.QUEUE, summary = summaryFor(SettingsPage.QUEUE),
                                first = false, last = false
                            ) { page = SettingsPage.QUEUE; focusTarget = null }
                            SettingsRootActionRow(
                                title = "下载器与链路测速",
                                summary = "实测 Aria2c、Go 与内置下载器和线路速度",
                                icon = Icons.Outlined.Speed,
                                first = false,
                                last = true,
                                targetTitle = "下载器与链路测速"
                            ) { showSpeedTestFromSettings = true }
                        }
                        SettingsGroup("存储与目录", sectionId = "root.storage") {
                            SettingsRootActionRow(
                                title = "存储位置与临时文件",
                                summary = summaryFor(SettingsPage.DOWNLOAD),
                                icon = Icons.Outlined.Folder,
                                first = true,
                                last = true,
                                targetTitle = "存储位置与临时文件"
                            ) {
                                focusTarget = SettingsSearchTarget(sectionId = "download.path")
                                page = SettingsPage.DOWNLOAD
                            }
                        }
                        SettingsGroup("账号与高级调试", sectionId = "root.accounts") {
                            SettingsEntry(
                                page = SettingsPage.ACCOUNTS, summary = summaryFor(SettingsPage.ACCOUNTS),
                                first = true, last = false
                            ) { page = SettingsPage.ACCOUNTS; focusTarget = null }
                            SettingsEntry(
                                page = SettingsPage.ADVANCED, summary = summaryFor(SettingsPage.ADVANCED),
                                first = false, last = true
                            ) { page = SettingsPage.ADVANCED; focusTarget = null }
                        }
                        SettingsGroup("外观、更新与系统", sectionId = "root.system") {
                            SettingsEntry(
                                page = SettingsPage.APPEARANCE, summary = summaryFor(SettingsPage.APPEARANCE),
                                first = true, last = false
                            ) { page = SettingsPage.APPEARANCE; focusTarget = null }
                            SettingsEntry(
                                page = SettingsPage.UPDATING, summary = summaryFor(SettingsPage.UPDATING),
                                first = false, last = true
                            ) { page = SettingsPage.UPDATING; focusTarget = null }
                        }

                        SettingsGroup("备份与恢复", sectionId = "root.backup") {
                            SettingsRootActionRow(
                                title = "导出设置",
                                summary = "保存下载偏好；不包含 Cookie、令牌或代理密码。",
                                icon = Icons.Outlined.FileUpload,
                                first = true,
                                targetTitle = "导出设置"
                            ) {
                                exportSettingsLauncher.launch("media-downloader-settings.json")
                            }
                            SettingsRootActionRow(
                                title = "导入设置",
                                summary = "支持本应用及兼容的 YTDLnis 设置 JSON。",
                                icon = Icons.Outlined.FileDownload,
                                last = true,
                                targetTitle = "导入设置"
                            ) {
                                importSettingsLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                            }
                            if (transferMessage != "尚未导入或导出") {
                                Text(
                                    transferMessage,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.d12, vertical = Dimens.d6),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        SettingsAboutPage(
                            onCopyBuildInfo = { clipboard.setText(AnnotatedString(it)) },
                            onShowLicenses = {
                                selectedLicenseAsset = "THIRD_PARTY_NOTICES.md"
                                showThirdPartyLicenses = true
                            }
                        )
                    }
                }
            } else {
                CompositionLocalProvider(LocalSettingsSearchTarget provides focusTarget) {
                    when (page) {
                        SettingsPage.APPEARANCE -> {
                            SettingsAppearancePage(
                                context = context,
                                themeMode = themeMode,
                                onThemeChange = onThemeChange,
                                dynamicColor = dynamicColor,
                                onDynamicColorChange = onDynamicColorChange,
                                accent = accent,
                                onAccentChange = onAccentChange
                            )
                            SettingsGeneralPage(
                                preferences = generalPreferences,
                                onPreferencesChange = saveGeneralPreferences,
                                completionNotifications = youtubeSettings.notifyOnCompletion,
                                onCompletionNotificationsChange = {
                                    saveSettings(youtubeSettings.copy(notifyOnCompletion = it))
                                }
                            )
                        }
                        SettingsPage.DOWNLOAD -> {
                            SettingsFoldersPage(
                                downloadTreeUri = downloadTreeUri,
                                legacyDownloadDirectory = if (android.os.Build.VERSION.SDK_INT >= 29)
                                    "Download/BiliAndYtDownload"
                                else (context.getExternalFilesDir("downloads")?.absolutePath ?: context.filesDir.absolutePath),
                                youtubeSettings = youtubeSettings,
                                onChooseFolder = { folderPicker.launch(downloadTreeUri?.let { Uri.parse(it) }) },
                                onResetFolder = { scope.launch { settingsStore.setDownloadTreeUri(null) } },
                                onCleanupTemporaryFiles = onCleanupTemporaryFiles,
                                saveSettings = saveSettings
                            )
                            SettingsDownloadPage(
                                youtubeSettings = youtubeSettings,
                                saveSettings = saveSettings
                            )
                        }
                        SettingsPage.PROCESSING -> SettingsProcessingPage(
                            youtubeSettings = youtubeSettings,
                            defaultQuality = defaultQuality,
                            onDefaultQualityChange = onDefaultQualityChange,
                            saveSettings = saveSettings
                        )
                        SettingsPage.NETWORK -> SettingsNetworkPage(
                            youtubeSettings = youtubeSettings,
                            saveSettings = saveSettings,
                            onConfirmDisableCertificateCheck = { confirmDisableCertificateCheck = true }
                        )
                        SettingsPage.ACCOUNTS -> SettingsAccountsPage(
                            biliCookieSaved = biliCookieSaved,
                            biliAccountName = biliAccountName,
                            biliAccountFace = biliAccountFace,
                            onBiliLogin = onBiliLogin,
                            youtubeCookieSaved = youtubeCookieSaved,
                            youtubeAccountName = youtubeAccountName,
                            youtubeAccountHandle = youtubeAccountHandle,
                            youtubeAccountAvatar = youtubeAccountAvatar,
                            onImportYoutubeBackup = {
                                youtubeBackupCookieLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                            },
                            onYoutubeLogin = onYoutubeLogin,
                            onManageYoutubeCookies = onManageYoutubeCookies,
                            onClearAccount = { confirmClearAccount = it }
                        )
                        SettingsPage.ADVANCED -> SettingsAdvancedPage(
                            youtubeSettings = youtubeSettings,
                            saveSettings = saveSettings,
                            taskCount = taskCount
                        )
                        SettingsPage.QUEUE -> SettingsQueuePage(
                            queuePreferences = queuePreferences,
                            onQueuePreferencesChange = saveQueuePreferences,
                            youtubeSettings = youtubeSettings,
                            onYoutubeSettingsChange = onYoutubeSettingsChange,
                            taskCount = taskCount,
                            onClearHistory = onClearHistory
                        )
                        SettingsPage.UPDATING -> SettingsUpdatingPage(state = updateState)
                        null -> Unit
                    }
                }
            }
            Spacer(Modifier.height(Dimens.d20))
        }
        pendingCookieBackup?.let { backup ->
            AlertDialog(
                onDismissRequest = { if (!importingBackupCookies) pendingCookieBackup = null },
                title = { Text("导入网站登录 Cookie？") },
                text = {
                    Text("备份含登录凭证，导入后将加密保存在本机。")
                },
                confirmButton = {
                    TextButton(
                        enabled = !importingBackupCookies,
                        onClick = {
                            scope.launch {
                                importingBackupCookies = true
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        youtubeCookieProfileStore.importYtdlnisBackupCookies(backup)
                                    }
                                }.onSuccess {
                                    onYoutubeCookieImported()
                                    transferMessage = "登录 Cookie 已加密导入为配置：" + it.name
                                    pendingCookieBackup = null
                                }.onFailure {
                                    transferMessage = "Cookie 导入失败：" + (it.message ?: "备份中没有有效的网页登录凭证")
                                }
                                importingBackupCookies = false
                            }
                        }
                    ) { Text(if (importingBackupCookies) "正在导入…" else "确认导入并加密保存") }
                },
                dismissButton = {
                    TextButton(enabled = !importingBackupCookies, onClick = { pendingCookieBackup = null }) { Text("取消") }
                }
            )
        }
        if (confirmDisableCertificateCheck) {
            AlertDialog(
                onDismissRequest = { confirmDisableCertificateCheck = false },
                title = { Text("确认跳过 HTTPS 证书校验？") },
                text = { Text("仅在排查证书问题时临时开启。") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDisableCertificateCheck = false
                        saveSettings(youtubeSettings.copy(noCheckCertificates = true))
                    }) { Text("仍然开启") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDisableCertificateCheck = false }) { Text("取消") }
                }
            )
        }
        if (showThirdPartyLicenses) {
            AlertDialog(
                onDismissRequest = { showThirdPartyLicenses = false },
                title = { Text("第三方组件许可文本") },
                text = {
                    Column(
                        Modifier.heightIn(max = Dimens.d480).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Dimens.d10)
                    ) {
                        FlowRowCompat {
                            thirdPartyLicenseChoices.forEach { (asset, label) ->
                                FilterChip(
                                    selected = selectedLicenseAsset == asset,
                                    onClick = { selectedLicenseAsset = asset },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Text(thirdPartyLicenseText, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { TextButton(onClick = { showThirdPartyLicenses = false }) { Text("关闭") } },
                dismissButton = {
                    TextButton(onClick = { uriHandler.openUri("https://github.com/sxsbsxs/video-downloader/blob/main/THIRD_PARTY_NOTICES.md") }) { Text("打开完整声明") }
                }
            )
        }
        if (confirmClearAccount != null) {
            val accountLabel = if (confirmClearAccount == "bili") "扫码登录账号" else "网页登录"
            AlertDialog(
                onDismissRequest = { confirmClearAccount = null },
                title = { Text("退出 $accountLabel 登录？") },
                text = { Text("将清除本机保存的 $accountLabel 登录凭证。之后需要重新登录才能使用账号权限。") },
                confirmButton = {
                    TextButton(onClick = {
                        val target = confirmClearAccount
                        confirmClearAccount = null
                        if (target == "bili") onClearBiliCookie() else onClearYoutubeCookie()
                    }) { Text("退出并清除") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClearAccount = null }) { Text("取消") }
                }
            )
        }
    }

    if (showSpeedTestFromSettings) {
        val speedContext = LocalContext.current
        val speedScope = rememberCoroutineScope()
        val speedStore = remember(speedContext) { AppSettingsStore(speedContext) }
        DownloadSpeedTestScreen(
            sourceUrl = "",
            quality = "",
            onSelectDownloader = { mode ->
                speedScope.launch {
                    runCatching {
                        val cur = speedStore.youtubeSettings.first()
                        val baseMode = mode.substringBefore("|")
                        val connections = mode.substringAfter("|", "").toIntOrNull()
                        val base = when (baseMode) {
                            "aria2c" -> cur.copy(useAria2c = true, useGoDownloader = false)
                            "go" -> cur.copy(useAria2c = false, useGoDownloader = true)
                            else -> cur.copy(useAria2c = false, useGoDownloader = false)
                        }
                        val updated = if (connections != null) base.copy(maxConcurrentConnections = connections) else base
                        speedStore.setYoutubeSettings(updated)
                    }
                }
                showSpeedTestFromSettings = false
            },
            onClose = { showSpeedTestFromSettings = false }
        )
    }
}

