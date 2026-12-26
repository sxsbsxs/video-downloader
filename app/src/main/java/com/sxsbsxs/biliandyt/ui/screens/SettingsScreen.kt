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
    var confirmClearAccount by remember { mutableStateOf<String?>(null) }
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
                    SettingsPage.ADVANCED -> SettingsAdvancedPage(youtubeSettings = youtubeSettings, saveSettings = saveSettings, transferMessage = transferMessage, taskCount = taskCount, onExportSettings = { exportSettingsLauncher.launch("bili-and-yt-settings.json") }, onImportSettings = { importSettingsLauncher.launch(arrayOf("application/json", "text/*", "*/*")) })
                    SettingsPage.UPDATING -> SettingsUpdatingPage(state = updateState)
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

