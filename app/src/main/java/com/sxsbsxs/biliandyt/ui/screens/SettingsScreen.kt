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
    openUpdateOnStart: Boolean = false,
    openAccountsOnStart: Boolean = false
) {
    var page by remember(openUpdateOnStart, openAccountsOnStart) {
        mutableStateOf<SettingsPage?>(
            when {
                openUpdateOnStart -> SettingsPage.UPDATING
                openAccountsOnStart -> SettingsPage.ACCOUNTS
                else -> null
            }
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var confirmResetSettings by remember { mutableStateOf(false) }
    var confirmClearAccount by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    var checkingAppUpdate by remember { mutableStateOf(false) }
    var installingAppUpdate by remember { mutableStateOf(false) }
    var checkingYtDlpUpdate by remember { mutableStateOf(false) }
    var installingYtDlpUpdate by remember { mutableStateOf(false) }
    var appUpdateMessage by remember { mutableStateOf("尚未检查") }
    var ytDlpUpdateMessage by remember { mutableStateOf("尚未检查") }
    var latestAppRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
    var latestYtDlpRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
    var showComponentDetails by remember { mutableStateOf(false) }
    var developerOptionsExpanded by remember { mutableStateOf(false) }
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
    val settingsStore = remember(context) { AppSettingsStore(context) }
    val youtubeCookieProfileStore = remember(context) { YoutubeCookieProfileStore(context) }
    val downloadTreeUri by settingsStore.downloadTreeUri.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var saveFeedbackJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val saveSettings: (YoutubeDownloadSettings) -> Unit = { updated ->
        onYoutubeSettingsChange(updated)
        saveFeedbackJob?.cancel()
        saveFeedbackJob = scope.launch {
            kotlinx.coroutines.delay(700)
            android.widget.Toast.makeText(context, "设置已保存", android.widget.Toast.LENGTH_SHORT).show()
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
            (openAccountsOnStart && page == SettingsPage.ACCOUNTS) || (openUpdateOnStart && page == SettingsPage.UPDATING) -> onBack()
            else -> { page = null; searchQuery = ""; searchExpanded = false }
        }
    }
    BackHandler { leaveOrUp() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 18.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = { leaveOrUp() }) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
            }
            Text(
                page?.title ?: "设置",
                modifier = Modifier.weight(1f),
                style = if (page == null) MaterialTheme.typography.headlineLarge
                else MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (page == null) {
                val themeLabel = when (themeMode) {
                    AppThemeMode.SYSTEM -> "跟随系统"
                    AppThemeMode.LIGHT -> "浅色"
                    AppThemeMode.DARK -> "深色"
                    AppThemeMode.OLED -> "纯黑"
                }
                SettingsHeroCard(
                    defaultQuality = defaultQuality,
                    themeLabel = themeLabel,
                    accountCount = (if (biliCookieSaved) 1 else 0) + (if (youtubeCookieSaved) 1 else 0),
                    dynamicColor = dynamicColor,
                    taskCount = taskCount
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    singleLine = true,
                    placeholder = { Text("搜索设置") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "清除搜索")
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
                val matches: (SettingsPage) -> Boolean = {
                    searchQuery.isBlank() ||
                        (it.title + " " + it.subtitle + " " + it.searchTerms())
                            .contains(searchQuery.trim(), ignoreCase = true)
                }
                val allPages = listOf(
                    SettingsPage.APPEARANCE, SettingsPage.ACCOUNTS,
                    SettingsPage.FOLDERS, SettingsPage.DOWNLOAD, SettingsPage.NETWORK,
                    SettingsPage.PROCESSING, SettingsPage.UPDATING, SettingsPage.ADVANCED,
                    SettingsPage.ABOUT
                ).filter(matches)
                val grouped = listOf(
                    "通用" to listOf(SettingsPage.APPEARANCE, SettingsPage.ACCOUNTS),
                    "下载与网络" to listOf(SettingsPage.FOLDERS, SettingsPage.DOWNLOAD, SettingsPage.NETWORK),
                    "处理与维护" to listOf(SettingsPage.PROCESSING, SettingsPage.UPDATING, SettingsPage.ADVANCED),
                    "其他" to listOf(SettingsPage.ABOUT)
                )
                grouped.forEach { (groupTitle, pages) ->
                    val entries = pages.filter { it in allPages }
                    if (entries.isNotEmpty()) {
                        SettingsGroup(groupTitle) {
                            entries.forEach { entry -> SettingsEntry(entry, entry.subtitle) { page = entry } }
                        }
                    }
                }
                if (allPages.isEmpty()) {
                    Text("没有找到匹配的设置项", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(20.dp))
            } else {
                when (page) {
                    SettingsPage.ACCOUNTS -> SettingsAccountsPage(biliCookieSaved = biliCookieSaved, biliAccountName = biliAccountName, biliAccountFace = biliAccountFace, onBiliLogin = onBiliLogin, youtubeCookieSaved = youtubeCookieSaved, youtubeAccountName = youtubeAccountName, youtubeAccountHandle = youtubeAccountHandle, youtubeAccountAvatar = youtubeAccountAvatar, onImportYoutubeBackup = { youtubeBackupCookieLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, onYoutubeLogin = onYoutubeLogin, onManageYoutubeCookies = onManageYoutubeCookies, onClearAccount = { confirmClearAccount = it })
                    SettingsPage.DOWNLOAD -> SettingsDownloadPage(youtubeSettings = youtubeSettings, defaultQuality = defaultQuality, onDefaultQualityChange = onDefaultQualityChange, saveSettings = saveSettings)
                    SettingsPage.FOLDERS -> SettingsFoldersPage(downloadTreeUri = downloadTreeUri, legacyDownloadDirectory = if (android.os.Build.VERSION.SDK_INT >= 29) "Download/BiliAndYtDownload" else (context.getExternalFilesDir("downloads")?.absolutePath ?: context.filesDir.absolutePath), youtubeSettings = youtubeSettings, onChooseFolder = { folderPicker.launch(downloadTreeUri?.let { Uri.parse(it) }) }, onResetFolder = { scope.launch { settingsStore.setDownloadTreeUri(null) } }, onCleanupTemporaryFiles = onCleanupTemporaryFiles, saveSettings = saveSettings)
                    SettingsPage.NETWORK -> SettingsNetworkPage(youtubeSettings = youtubeSettings, saveSettings = saveSettings, onConfirmDisableCertificateCheck = { confirmDisableCertificateCheck = true })
                    SettingsPage.PROCESSING -> SettingsProcessingPage(youtubeSettings = youtubeSettings, saveSettings = saveSettings)
                    SettingsPage.APPEARANCE -> SettingsAppearancePage(context = context, themeMode = themeMode, onThemeChange = onThemeChange, dynamicColor = dynamicColor, onDynamicColorChange = onDynamicColorChange, accent = accent, onAccentChange = onAccentChange)
                    SettingsPage.ADVANCED -> {
                        SettingsGroup("附加 yt-dlp 参数与重置") {
                            var extraDraft by remember(youtubeSettings.extraDownloadArgs) { mutableStateOf(youtubeSettings.extraDownloadArgs) }
                            OutlinedTextField(
                                value = extraDraft,
                                onValueChange = { extraDraft = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("下载附加自定义参数（Extra commands）") },
                                supportingText = { Text("如 --prefer-free-formats，禁止 -o/--exec 等参数") },
                                minLines = 2
                            )
                            Button(onClick = { saveSettings(youtubeSettings.copy(extraDownloadArgs = extraDraft.trim())) }, modifier = Modifier.fillMaxWidth()) {
                                Text("保存附加参数")
                            }
                            OutlinedButton(onClick = { confirmResetSettings = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("恢复全部设置为默认值")
                            }
                            if (confirmResetSettings) {
                                AlertDialog(
                                    onDismissRequest = { confirmResetSettings = false },
                                    title = { Text("恢复默认设置？") },
                                    text = { Text("下载、网络与媒体偏好恢复默认，Cookie 与账号保留。") },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            confirmResetSettings = false
                                            saveSettings(YoutubeDownloadSettings())
                                        }) { Text("确认恢复") }
                                    },
                                    dismissButton = { TextButton(onClick = { confirmResetSettings = false }) { Text("取消") } }
                                )
                            }
                        }
                        SettingsGroup("配置迁移与备份") {
                            Text(
                                "仅迁移下载偏好，不包含 Cookie、令牌或代理密码。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { exportSettingsLauncher.launch("bili-and-yt-settings.json") },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("导出全部设置为 JSON") }
                            Button(
                                onClick = { importSettingsLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("导入 Seal / YTDLnis / 本应用 JSON") }
                            Text(transferMessage, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                                                SettingsGroup("高级解析") {
                            Text("播放器客户端", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "自动模式会依次尝试可用客户端。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRowCompat {
                                listOf(
                                    "default" to "自动（推荐）",
                                    "web" to "网页",
                                    "web_safari" to "Web Safari",
                                    "android" to "Android",
                                    "mweb" to "移动网页",
                                    "ios" to "iOS"
                                ).forEach { (client, label) ->
                                    FilterChip(
                                        selected = youtubeSettings.playerClient == client,
                                        onClick = { saveSettings(youtubeSettings.copy(playerClient = client)) },
                                        label = { Text(label) }
                                    )
                                }
                            }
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
                                label = { Text("SponsorBlock API 地址（可选）") },
                                supportingText = { Text("留空使用官方 sponsor.ajay.app；仅支持 http/https 地址。") },
                                singleLine = true
                            )
                            Button(
                                onClick = { saveSettings(youtubeSettings.copy(sponsorBlockApiUrl = sponsorApiDraft.trim())) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("保存 API 地址") }
                            SettingsSwitchRow(
                                "禁用扁平播放列表解析",
                                "播放列表解析时逐个抓取完整视频信息；速度更慢但条目数据更完整。",
                                youtubeSettings.disableFlatPlaylist
                            ) {
                                saveSettings(youtubeSettings.copy(disableFlatPlaylist = it))
                            }
                            TextButton(onClick = { developerOptionsExpanded = !developerOptionsExpanded },
                                modifier = Modifier.fillMaxWidth()) {
                                Text(if (developerOptionsExpanded) "收起开发者选项" else "开发者选项")
                            }
                            if (developerOptionsExpanded) {
                                var extractorArgs by remember(youtubeSettings.extractorArgs) { mutableStateOf(youtubeSettings.extractorArgs) }
                                OutlinedTextField(extractorArgs, { value ->
                                    extractorArgs = value
                                    runCatching { YoutubeSettingsValidation.normalizeExtractorArgs(value) }
                                        .onSuccess { saveSettings(youtubeSettings.copy(extractorArgs = it)) }
                                }, modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Extractor 参数") }, supportingText = { Text("仅接受受限参数文本；有效输入自动保存，不允许执行命令或加载插件。") })
                                var sort by remember(youtubeSettings.formatSort) { mutableStateOf(youtubeSettings.formatSort) }
                                OutlinedTextField(sort, { value ->
                                    sort = value
                                    runCatching { YoutubeSettingsValidation.normalizeFormatSort(value) }
                                        .onSuccess { saveSettings(youtubeSettings.copy(formatSort = it)) }
                                }, modifier = Modifier.fillMaxWidth(),
                                    label = { Text("格式排序表达式") }, supportingText = { Text("yt-dlp format sort 语法，例如 +res,+fps；有效输入自动保存。") })
                            }
                        }

                        SettingsGroup("自动 PO Token（BotGuard WebView）") {
                            SettingsSwitchRow(
                                "自动获取网页验证令牌",
                                "使用内置 WebView 完成网页验证，令牌仅用于当前任务。",
                                youtubeSettings.autoPoTokenProvider
                            ) {
                                saveSettings(youtubeSettings.copy(autoPoTokenProvider = it))
                            }
                            Text(
                                "Token 只在当前解析或下载任务期间按需生成；关闭后仍可使用下方手动配置的 PO Token。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (developerOptionsExpanded) {
                        SettingsGroup("按网址匹配 Player Client / PO Token") {
                            Text(
                                "按网址正则匹配 Player Client 与 PO Token，每行一条。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            var profileClient by remember { mutableStateOf("web") }
                            var profileRegex by remember { mutableStateOf("") }
                            var profileTokens by remember { mutableStateOf("") }
                            var profileOnlyToken by remember { mutableStateOf(false) }
                            var editingProfileId by remember { mutableStateOf<String?>(null) }
                            var profileError by remember { mutableStateOf<String?>(null) }
                            OutlinedTextField(
                                value = profileClient,
                                onValueChange = { profileClient = it.trim(); profileError = null },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Player Client 名称") },
                                supportingText = { Text("例如 default、web、web_safari、android、tv；也可填 yt-dlp 支持的客户端名称。") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = profileRegex,
                                onValueChange = { profileRegex = it; profileError = null },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("匹配视频 URL 的正则表达式") },
                                supportingText = { Text("例如：^https://www\\.youtube\\.com/watch\\?v=.*$；留空匹配所有。") },
                                minLines = 2,
                                maxLines = 4
                            )
                            OutlinedTextField(
                                value = profileTokens,
                                onValueChange = { profileTokens = it; profileError = null },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("PO Token（每行：上下文|Token）") },
                                supportingText = { Text("上下文可填 gvs、player 或 subs。示例：gvs|在此粘贴 GVS PO Token。") },
                                minLines = 2,
                                maxLines = 5
                            )
                            SettingsSwitchRow(
                                "仅使用 PO Token，不把该客户端加入 player_client",
                                "对应 YTDLnis 的 useOnlyPoToken。需要至少填写一个 PO Token。",
                                profileOnlyToken
                            ) {
                                profileOnlyToken = it
                            }
                            if (profileError != null) {
                                Text(profileError.orEmpty(), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val tokens = profileTokens.lineSequence()
                                            .map(String::trim)
                                            .filter(String::isNotBlank)
                                            .map { line ->
                                                val separator = line.indexOf('|')
                                                require(separator > 0 && separator < line.lastIndex) {
                                                    "PO Token 每行格式应为：上下文|Token"
                                                }
                                                YoutubePoTokenEntry(
                                                    context = line.substring(0, separator).trim(),
                                                    token = line.substring(separator + 1).trim()
                                                )
                                            }.toList()
                                        val profile = YoutubePlayerClientProfile(
                                            id = editingProfileId ?: UUID.randomUUID().toString(),
                                            playerClient = profileClient,
                                            poTokens = tokens,
                                            enabled = youtubeSettings.playerClientProfiles
                                                .firstOrNull { it.id == editingProfileId }?.enabled ?: true,
                                            useOnlyPoToken = profileOnlyToken,
                                            urlRegex = profileRegex.lineSequence()
                                                .map(String::trim).filter(String::isNotBlank).toList()
                                        )
                                        val changedProfiles = if (editingProfileId == null) {
                                            youtubeSettings.playerClientProfiles + profile
                                        } else {
                                            youtubeSettings.playerClientProfiles.map {
                                                if (it.id == editingProfileId) profile else it
                                            }
                                        }
                                        val normalized = YoutubeSettingsValidation.normalizePlayerClientProfiles(changedProfiles)
                                        saveSettings(youtubeSettings.copy(playerClientProfiles = normalized))
                                        profileClient = "web"
                                        profileRegex = ""
                                        profileTokens = ""
                                        profileOnlyToken = false
                                        editingProfileId = null
                                        profileError = null
                                    }.onFailure {
                                        profileError = it.message ?: "Player Client 配置无效。"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = profileClient.isNotBlank()
                            ) { Text(if (editingProfileId == null) "添加匹配规则" else "应用规则修改") }

                            if (youtubeSettings.playerClientProfiles.isEmpty()) {
                                Text(
                                    "尚未添加网址匹配配置。当前仍使用上方的全局 Player Client。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                youtubeSettings.playerClientProfiles.forEach { profile ->
                                    Card(Modifier.fillMaxWidth()) {
                                        Column(
                                            Modifier.fillMaxWidth().padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(profile.playerClient, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        if (profile.urlRegex.isEmpty()) "全部视频链接"
                                                        else profile.urlRegex.joinToString(" · "),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Checkbox(
                                                    checked = profile.enabled,
                                                    onCheckedChange = { enabled ->
                                                        saveSettings(
                                                            youtubeSettings.copy(
                                                                playerClientProfiles = youtubeSettings.playerClientProfiles.map {
                                                                    if (it.id == profile.id) it.copy(enabled = enabled) else it
                                                                }
                                                            )
                                                        )
                                                    }
                                                )
                                                TextButton(onClick = {
                                                    profileClient = profile.playerClient
                                                    profileRegex = profile.urlRegex.joinToString("\n")
                                                    profileTokens = profile.poTokens.joinToString("\n") {
                                                        it.context + "|" + it.token
                                                    }
                                                    profileOnlyToken = profile.useOnlyPoToken
                                                    editingProfileId = profile.id
                                                    profileError = null
                                                }) { Text("编辑") }
                                                TextButton(onClick = {
                                                    saveSettings(
                                                        youtubeSettings.copy(
                                                            playerClientProfiles = youtubeSettings.playerClientProfiles.filterNot {
                                                                it.id == profile.id
                                                            }
                                                        )
                                                    )
                                                    if (editingProfileId == profile.id) {
                                                        editingProfileId = null
                                                        profileClient = "web"
                                                        profileRegex = ""
                                                        profileTokens = ""
                                                        profileOnlyToken = false
                                                    }
                                                }) { Text("删除") }
                                            }
                                            Text(
                                                "${profile.poTokens.size} 个 PO Token · " +
                                                    if (profile.useOnlyPoToken) "仅 Token 模式" else "客户端 + Token",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        }

                        if (developerOptionsExpanded) SettingsGroup("开发者命令模板") {
                            var templateName by remember { mutableStateOf("") }
                            var templateArguments by remember { mutableStateOf("") }
                            var templateError by remember { mutableStateOf<String?>(null) }
                            Text(
                                "保存常用的安全下载参数组合，可设为默认模板。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = templateName,
                                onValueChange = { templateName = it.take(32); templateError = null },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("模板名称") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = templateArguments,
                                onValueChange = { templateArguments = it.take(600); templateError = null },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("参数列表") },
                                supportingText = { Text("例如：--retries 20 --fragment-retries 20 --concurrent-fragments 32") },
                                minLines = 2,
                                maxLines = 4
                            )
                            if (templateError != null) {
                                Text(templateError.orEmpty(), color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = {
                                    runCatching {
                                        val next = YoutubeSettingsValidation.normalizeCommandTemplates(
                                            youtubeSettings.commandTemplates + YoutubeCommandTemplate(
                                                id = UUID.randomUUID().toString(),
                                                name = templateName,
                                                arguments = templateArguments
                                            )
                                        )
                                        saveSettings(
                                            youtubeSettings.copy(
                                                commandTemplates = next,
                                                selectedCommandTemplateId = next.last().id
                                            )
                                        )
                                        templateName = ""
                                        templateArguments = ""
                                        templateError = null
                                    }.onFailure {
                                        templateError = it.message ?: "模板参数无效"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = templateName.isNotBlank() && templateArguments.isNotBlank()
                            ) { Text("保存并启用模板") }

                            if (youtubeSettings.commandTemplates.isEmpty()) {
                                Text("尚未保存自定义模板。", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                youtubeSettings.commandTemplates.forEach { template ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(
                                            selected = youtubeSettings.selectedCommandTemplateId == template.id,
                                            onClick = {
                                                saveSettings(
                                                    youtubeSettings.copy(selectedCommandTemplateId = template.id)
                                                )
                                            }
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(template.name, style = MaterialTheme.typography.bodyMedium)
                                            Text(template.arguments, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(onClick = {
                                            val remaining = youtubeSettings.commandTemplates.filterNot { it.id == template.id }
                                            saveSettings(
                                                youtubeSettings.copy(
                                                    commandTemplates = remaining,
                                                    selectedCommandTemplateId = if (youtubeSettings.selectedCommandTemplateId == template.id) "" else youtubeSettings.selectedCommandTemplateId
                                                )
                                            )
                                        }) { Text("删除") }
                                    }
                                }
                                TextButton(
                                    onClick = { saveSettings(youtubeSettings.copy(selectedCommandTemplateId = "")) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("不使用自定义模板") }
                            }
                        }


                        SettingsGroup("PO Token 获取策略") {
                            Text("策略", style = MaterialTheme.typography.titleSmall)
                            FlowRowCompat {
                                listOf("auto" to "自动", "always" to "始终尝试", "never" to "禁用").forEach { (value, label) ->
                                    FilterChip(selected = youtubeSettings.fetchPotPolicy == value,
                                        onClick = { saveSettings(youtubeSettings.copy(fetchPotPolicy = value)) },
                                        label = { Text(label) })
                                }
                            }
                            Text("使用内置网页验证按需生成 Token，需要 Android System WebView。。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SettingsGroup("本机数据") {
                            InfoRow("下载记录", "${taskCount} 条")
                            InfoRow("账号凭证", "使用 Android Keystore 加密")
                            InfoRow("日志", "不会主动记录 Cookie 或密码")
                        }
                    }
                    SettingsPage.UPDATING -> {
                        SettingsGroup("应用更新") {
                            InfoRow("当前版本", com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME)
                            Text("检查只查询版本和发行说明，不会在后台下载或安装。",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(enabled = !checkingAppUpdate, onClick = {
                                scope.launch {
                                    checkingAppUpdate = true
                                    appUpdateMessage = "正在检查 GitHub Releases…"
                                    runCatching { withContext(Dispatchers.IO) { fetchLatestGitHubRelease("sxsbsxs", "video-downloader") } }
                                        .onSuccess { release ->
                                            latestAppRelease = release
                                            appUpdateMessage = if (isVersionNewer(release.tag, com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME)) "发现新版本：" + release.tag else "当前已是最新版本"
                                        }.onFailure { appUpdateMessage = "检查失败：" + (it.message ?: "网络请求失败") }
                                    checkingAppUpdate = false
                                }
                            }, modifier = Modifier.fillMaxWidth()) {
                                if (checkingAppUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("检查应用更新")
                            }
                            Text(appUpdateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            latestAppRelease?.let { release ->
                                if (isVersionNewer(release.tag, com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME)) {
                                    InfoRow("最新版本", release.tag)
                                    if (release.notes.isNotBlank()) Text(release.notes.take(900), style = MaterialTheme.typography.bodySmall)
                                    if (release.apkAsset != null) {
                                        OutlinedButton(
                                            enabled = !installingAppUpdate,
                                            onClick = {
                                                scope.launch {
                                                    installingAppUpdate = true
                                                    appUpdateMessage = "正在下载并校验 APK…"
                                                    runCatching {
                                                        withContext(Dispatchers.IO) {
                                                            AppUpdateInstaller.downloadVerified(context, release.apkAsset)
                                                        }
                                                    }.onSuccess { apk ->
                                                        runCatching { AppUpdateInstaller.launchInstaller(context, apk) }
                                                            .onSuccess { launched ->
                                                                appUpdateMessage = if (launched) "APK 校验通过，已打开 Android 系统安装程序。"
                                                                    else "请先允许此应用安装未知应用，然后返回并重新点击安装。"
                                                            }
                                                            .onFailure { appUpdateMessage = "无法启动系统安装程序：" + (it.message ?: "未知错误") }
                                                    }.onFailure { appUpdateMessage = "更新失败：" + (it.message ?: "下载或校验失败") }
                                                    installingAppUpdate = false
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (installingAppUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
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
                        SettingsGroup("yt-dlp 组件") {
                            InfoRow("已安装 yt-dlp 版本", YtDlpRuntimeUpdater.currentVersion(context))
                            InfoRow("更新方式", "从官方 PyPI 获取更新并校验 SHA-256，重启后生效。")
                            OutlinedButton(enabled = !checkingYtDlpUpdate, onClick = {
                                scope.launch {
                                    checkingYtDlpUpdate = true
                                    ytDlpUpdateMessage = "正在检查 yt-dlp 官方版本…"
                                    runCatching { withContext(Dispatchers.IO) { fetchLatestGitHubRelease("yt-dlp", "yt-dlp") } }
                                        .onSuccess { release ->
                                            latestYtDlpRelease = release
                                            ytDlpUpdateMessage = if (isVersionNewer(release.tag, YtDlpRuntimeUpdater.currentVersion(context))) "发现新版本：" + release.tag + "。可使用下方按钮安全更新组件。" else "已安装组件已是最新或上游尚无更新。"
                                        }.onFailure { ytDlpUpdateMessage = "检查失败：" + (it.message ?: "网络请求失败") }
                                    checkingYtDlpUpdate = false
                                }
                            }, modifier = Modifier.fillMaxWidth()) {
                                if (checkingYtDlpUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("检查 yt-dlp 更新")
                            }
                            OutlinedButton(
                                enabled = !installingYtDlpUpdate,
                                onClick = {
                                    scope.launch {
                                        installingYtDlpUpdate = true
                                        ytDlpUpdateMessage = "正在下载并校验 yt-dlp 与 EJS 运行时…"
                                        runCatching {
                                            withContext(Dispatchers.IO) { YtDlpRuntimeUpdater.update(context) }
                                        }.onSuccess { result ->
                                            ytDlpUpdateMessage = if (result.changed) {
                                                "已安装 yt-dlp ${result.ytDlpVersion} 与 EJS ${result.ejsVersion}。完全关闭并重新打开应用后生效。"
                                            } else {
                                                "运行时已是最新：yt-dlp ${result.ytDlpVersion} · EJS ${result.ejsVersion}。"
                                            }
                                        }.onFailure {
                                            ytDlpUpdateMessage = "组件更新失败：" + (it.message ?: "未知错误")
                                        }
                                        installingYtDlpUpdate = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (installingYtDlpUpdate) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text("下载并安装 yt-dlp 更新")
                            }
                            Text(ytDlpUpdateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            latestYtDlpRelease?.let { release -> TextButton(onClick = { uriHandler.openUri(release.url) }, modifier = Modifier.fillMaxWidth()) { Text("查看 yt-dlp 发布记录") } }
                            TextButton(onClick = { uriHandler.openUri("https://mirrors.tuna.tsinghua.edu.cn/help/pypi/") }, modifier = Modifier.fillMaxWidth()) {
                                Text("查看 PyPI 镜像说明")
                            }
                        }
                        SettingsGroup("组件详情") {
                            TextButton(onClick = { showComponentDetails = !showComponentDetails }, modifier = Modifier.fillMaxWidth()) { Text(if (showComponentDetails) "收起组件详情" else "展开组件详情") }
                            if (showComponentDetails) {
                                InfoRow("JavaScript 运行时", "QuickJS-NG 0.15.1")
                                InfoRow("yt-dlp EJS", "yt-dlp-ejs 0.9.0")
                                InfoRow("PO Token", "由独立的 Android WebView BotGuard Provider 按需生成。")
                                InfoRow("更新安全", "PyPI SHA-256 校验、私有目录暂存、路径穿越防护、原子切换与失败回滚。")
                            }
                        }
                    }
                    SettingsPage.ABOUT -> SettingsAboutPage(onCopyBuildInfo = { clipboard.setText(AnnotatedString(it)) }, onShowLicenses = { selectedLicenseAsset = "THIRD_PARTY_NOTICES.md"; showThirdPartyLicenses = true })
                    null -> Unit
                }
                Spacer(Modifier.height(20.dp))
            }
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
                        Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
}

