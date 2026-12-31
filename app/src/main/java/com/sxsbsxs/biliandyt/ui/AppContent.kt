package com.sxsbsxs.biliandyt.ui

import androidx.compose.runtime.produceState
import com.sxsbsxs.biliandyt.ui.components.AppTopBar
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
import com.sxsbsxs.biliandyt.security.BiliQrLoginService
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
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
import androidx.compose.material.icons.outlined.MoreVert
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
import com.sxsbsxs.biliandyt.data.model.DownloadStatus
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.data.settings.AppSettingsStore
import com.sxsbsxs.biliandyt.data.settings.AppGeneralPreferences
import com.sxsbsxs.biliandyt.data.settings.ThemePreference
import com.sxsbsxs.biliandyt.domain.DownloadRepository
import com.sxsbsxs.biliandyt.engine.DownloadManager
import com.sxsbsxs.biliandyt.engine.LinkInputParser
import com.sxsbsxs.biliandyt.diagnostics.DownloadLogStore
import com.sxsbsxs.biliandyt.engine.bilibili.BiliLinkParser
import com.sxsbsxs.biliandyt.engine.bilibili.BiliMediaProbe
import com.sxsbsxs.biliandyt.engine.bilibili.BiliCollectionProbe
import com.sxsbsxs.biliandyt.security.CookieAccount
import com.sxsbsxs.biliandyt.security.CookieVault
import com.sxsbsxs.biliandyt.security.YoutubeCookieProfileStore
import com.sxsbsxs.biliandyt.security.YoutubeAccountProfileService
import com.sxsbsxs.biliandyt.security.NetscapeCookieCodec
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpMetadataProbe
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpPlaylistProbe
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpRuntimeUpdater
import com.sxsbsxs.biliandyt.ui.screens.*
import com.sxsbsxs.biliandyt.ui.theme.AppThemeMode
import com.sxsbsxs.biliandyt.ui.theme.AccentIndigo
import com.sxsbsxs.biliandyt.ui.theme.BilibiliBlue
import com.sxsbsxs.biliandyt.ui.theme.BilibiliPink
import com.sxsbsxs.biliandyt.ui.theme.BiliAndYtTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first

internal enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("首页", Icons.Outlined.Home),
    DOWNLOADS("下载", Icons.Outlined.Download),
    QUEUE("队列", Icons.Outlined.Downloading),
    MORE("更多", Icons.Outlined.MoreHoriz),
}

private enum class SubPage {
    NONE, SETTINGS, SETTINGS_UPDATE, SETTINGS_ACCOUNTS, FORMATS,
    BILI_LOGIN, YOUTUBE_LOGIN, YOUTUBE_COOKIES, PLAYER, LOGS, LOG_DETAIL,
    COMMAND_TEMPLATES, OBSERVE_SOURCES, ONBOARDING, TERMINAL
}

private data class DuplicatePrompt(val message: String, val onContinue: () -> Unit)

private fun readRecentQueries(context: android.content.Context): List<RecentQueryItem> {
    val preferences = context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE)
    val stored = preferences.getString("recent_queries_v2", null)
    if (!stored.isNullOrBlank()) {
        val decoded = runCatching {
            val array = org.json.JSONArray(stored)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val value = item.optString("value").trim().takeIf(String::isNotBlank) ?: return@mapNotNull null
                RecentQueryItem(value, item.optLong("updatedAtMillis", 0L).coerceAtLeast(0L))
            }.distinctBy { it.value }.take(8)
        }.getOrNull()
        if (decoded != null) return decoded
    }
    return preferences.getString("recent_queries", null).orEmpty()
        .split('\n')
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinct()
        .take(8)
        .map { RecentQueryItem(it, 0L) }
}

private fun persistRecentQueries(context: android.content.Context, items: List<RecentQueryItem>) {
    val array = org.json.JSONArray()
    items.take(8).forEach { item ->
        array.put(JSONObject().put("value", item.value).put("updatedAtMillis", item.updatedAtMillis.coerceAtLeast(0L)))
    }
    context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE)
        .edit()
        .putString("recent_queries_v2", array.toString())
        .putString("recent_queries", items.take(8).joinToString("\n") { it.value })
        .apply()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppContent(
    repository: DownloadRepository,
    manager: DownloadManager,
    sharedUrl: String?,
    onSharedUrlConsumed: () -> Unit,
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    accent: Color?,
    onAccentChange: (Color?) -> Unit,
    defaultQuality: String,
    onDefaultQualityChange: (String) -> Unit,
    youtubeSettings: com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings,
    onYoutubeSettingsChange: (com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings) -> Unit,
    youtubeCookieSaved: Boolean,
    onYoutubeCookieSavedChange: (Boolean) -> Unit,
    biliCookieSaved: Boolean,
    onBiliCookieSavedChange: (Boolean) -> Unit,
    cookieVault: CookieVault,
    youtubeCookieProfileStore: YoutubeCookieProfileStore,
    youtubeCookieProfiles: List<com.sxsbsxs.biliandyt.security.YoutubeCookieProfileSummary>,
    onYoutubeCookieProfilesChange: (List<com.sxsbsxs.biliandyt.security.YoutubeCookieProfileSummary>) -> Unit
) {
    val context = LocalContext.current
    val appSettingsStore = remember(context) { AppSettingsStore(context) }
    val generalPreferences by appSettingsStore.generalPreferences.collectAsState(
        initial = AppGeneralPreferences(startupDestination = "")
    )
    var startupDestinationApplied by remember { mutableStateOf(false) }
    LaunchedEffect(appSettingsStore) {
        val prefs = context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean("clipboard_detection_migrated", false)) {
            val existing = appSettingsStore.generalPreferences.first()
            appSettingsStore.setGeneralPreferences(
                existing.copy(clipboardLinkDetection = prefs.getBoolean("check_clipboard", true))
            )
            prefs.edit().putBoolean("clipboard_detection_migrated", true).apply()
        }
    }
    DisposableEffect(context, generalPreferences.keepScreenOn) {
        val activity = context as? android.app.Activity
        if (generalPreferences.keepScreenOn) {
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    var editingYoutubeCookieProfile by remember { mutableStateOf<com.sxsbsxs.biliandyt.security.YoutubeCookieProfileSummary?>(null) }
    var confirmDeleteAllYoutubeCookies by remember { mutableStateOf(false) }
    val youtubeAccountProfileService = remember { YoutubeAccountProfileService() }
    var youtubeAccountName by remember(context) { mutableStateOf<String?>(null) }
    var youtubeAccountHandle by remember(context) { mutableStateOf<String?>(null) }
    var youtubeAccountAvatar by remember(context) { mutableStateOf<String?>(null) }
    var biliAccountName by remember(context) { mutableStateOf<String?>(null) }
    var biliAccountFace by remember(context) { mutableStateOf<String?>(null) }
    LaunchedEffect(youtubeCookieProfiles, youtubeCookieProfileStore, youtubeAccountProfileService) {
        val cookieText = withContext(Dispatchers.IO) {
            runCatching { youtubeCookieProfileStore.readEnabledCookieText() }.getOrNull()
        }
        val profile = if (!cookieText.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching { youtubeAccountProfileService.fetch(cookieText) }.getOrNull()
            }
        } else null
        youtubeAccountName = profile?.name
        youtubeAccountHandle = profile?.handle
        youtubeAccountAvatar = profile?.avatarUrl
    }
    val youtubeProbe = remember(context, cookieVault) { YtDlpMetadataProbe(context, cookieVault) }
    val youtubePlaylistProbe = remember(context, cookieVault) {
        YtDlpPlaylistProbe(context, cookieVault)
    }
    val biliMediaProbe = remember(context, cookieVault) { BiliMediaProbe(context, cookieVault) }
    val biliCollectionProbe = remember(cookieVault) { BiliCollectionProbe(cookieVault) }
    val biliQrLoginService = remember { BiliQrLoginService() }
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    LaunchedEffect(generalPreferences.startupDestination) {
        if (!startupDestinationApplied && generalPreferences.startupDestination.isNotBlank()) {
            selectedTab = if (generalPreferences.startupDestination == "DOWNLOADS") MainTab.DOWNLOADS else MainTab.HOME
            startupDestinationApplied = true
        }
    }
    var authOrigin by remember { mutableStateOf(SubPage.SETTINGS_ACCOUNTS) }
    var subPage by remember {
        mutableStateOf(
            if (!context.getSharedPreferences("app_onboarding", android.content.Context.MODE_PRIVATE)
                    .getBoolean("completed", false)
            ) SubPage.ONBOARDING else SubPage.NONE
        )
    }
    var url by remember { mutableStateOf("") }
    var pendingInput by remember { mutableStateOf("") }
    var playbackTask by remember { mutableStateOf<DownloadTask?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var quickShareUrl by remember { mutableStateOf<String?>(null) }
    var quickShareInitialTab by remember { mutableIntStateOf(1) }
    var pendingDuplicate by remember { mutableStateOf<DuplicatePrompt?>(null) }
    var logTaskId by remember { mutableStateOf<String?>(null) }
    var recentQueries by remember(context) { mutableStateOf(readRecentQueries(context)) }
    var quickDownload by remember(context) {
        mutableStateOf(
            context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE)
                .getBoolean("quick_download", false)
        )
    }
    var topBarActionsExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(cookieVault, biliQrLoginService) {
        val savedCookie = withContext(Dispatchers.IO) {
            runCatching { cookieVault.read(CookieAccount.BILIBILI) }.getOrNull()
        }
        if (!savedCookie.isNullOrBlank()) {
            val valid = withContext(Dispatchers.IO) {
                runCatching { biliQrLoginService.verifySession(savedCookie) }.getOrNull()
            }
            if (valid == true) {
                onBiliCookieSavedChange(true)
                val profile = withContext(Dispatchers.IO) {
                    runCatching { biliQrLoginService.getAccountProfile(savedCookie) }.getOrNull()
                }
                biliAccountName = profile?.name
                biliAccountFace = profile?.faceUrl
            } else if (valid == false) {
                biliAccountName = null
                biliAccountFace = null
                withContext(Dispatchers.IO) { cookieVault.clear(CookieAccount.BILIBILI) }
                onBiliCookieSavedChange(false)
                message = "网站授权状态已失效，请重新授权。"
            }
        }
    }
    var taskLoadFailure by remember { mutableStateOf<String?>(null) }
    var taskLoadRetry by remember { mutableIntStateOf(0) }
    val taskSnapshot by produceState<List<DownloadTask>?>(initialValue = null, key1 = repository, key2 = taskLoadRetry) {
        taskLoadFailure = null
        try {
            repository.observeTasks().collect { latest ->
                value = latest
                taskLoadFailure = null
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (value == null) taskLoadFailure = failure.message ?: "读取下载记录失败"
        }
    }
    val tasks = taskSnapshot ?: emptyList()
    val tasksLoading = taskSnapshot == null && taskLoadFailure == null
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val pending = tasks.count {
        it.status in setOf(
            DownloadStatus.PENDING, DownloadStatus.FETCHING_INFO, DownloadStatus.READY,
            DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING, DownloadStatus.PAUSED,
            DownloadStatus.MERGING
        )
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            message = null
        }
    }

    fun runAction(action: suspend () -> Unit) {
        scope.launch {
            try {
                action()
            } catch (error: Exception) {
                message = error.message ?: "操作失败，请稍后重试"
            }
        }
    }

    val logCount = remember(tasks) {
        tasks.count { DownloadLogStore.hasLog(context, it.id) }
    }

    fun recordQuery(input: String) {
        val trimmed = input.trim().replace(Regex("\\s+"), " ").take(160)
        if (trimmed.isBlank()) return
        val updated = (
            listOf(RecentQueryItem(trimmed, System.currentTimeMillis())) +
                recentQueries.filterNot { it.value == trimmed }
            ).take(8)
        recentQueries = updated
        persistRecentQueries(context, updated)
    }

    fun deleteRecentQuery(value: String) {
        val updated = recentQueries.filterNot { it.value == value }
        recentQueries = updated
        persistRecentQueries(context, updated)
    }

    fun duplicateTasksFor(input: String): List<DownloadTask> {
        val links = runCatching { LinkInputParser.extractUrls(input) }.getOrDefault(emptyList())
        if (links.isEmpty()) return emptyList()
        return tasks.filter { task ->
            task.status != DownloadStatus.CANCELLED &&
                (task.normalizedUrl in links || task.sourceUrl in links)
        }
    }

    fun proceedWithDuplicateCheck(input: String, onProceed: () -> Unit) {
        val duplicates = duplicateTasksFor(input)
        if (duplicates.isEmpty()) {
            onProceed()
        } else {
            pendingDuplicate = DuplicatePrompt(
                message = "已存在 ${duplicates.size} 个相同链接的任务：\n" +
                    duplicates.take(3).joinToString("\n") { task ->
                        "· " + (task.title?.takeIf(String::isNotBlank) ?: task.sourceUrl).take(48)
                    } + if (duplicates.size > 3) "\n…" else "",
                onContinue = onProceed
            )
        }
    }

    fun quickEnqueue(input: String, formatSelector: String? = null) {
        runAction {
            val added = manager.enqueueAll(
                input,
                if (formatSelector == null) defaultQuality else null,
                formatSelector,
                null
            )
            url = ""
            pendingInput = ""
            selectedTab = MainTab.DOWNLOADS
            message = if (formatSelector == null) {
                "已将 ${added.size} 条任务加入下载队列。"
            } else {
                "已将 ${added.size} 条音频任务加入下载队列。"
            }
        }
    }

    fun cleanupTemporaryFiles() {
        runAction {
            val removed = withContext(Dispatchers.IO) { manager.cleanupTemporaryFiles() }
            message = if (removed > 0) {
                "已清理 $removed 个临时文件；活动任务和暂停断点均已保留。"
            } else {
                "没有需要清理的临时文件。"
            }
        }
    }

    LaunchedEffect(sharedUrl, generalPreferences.receiveSharedLinks) {
        if (!sharedUrl.isNullOrBlank()) {
            if (generalPreferences.receiveSharedLinks) {
                quickShareUrl = sharedUrl
            } else {
                message = "已按设置忽略来自其他应用的分享链接。"
            }
            onSharedUrlConsumed()
        }
    }

        if (confirmDeleteAllYoutubeCookies) {
            AlertDialog(
                onDismissRequest = { confirmDeleteAllYoutubeCookies = false },
                title = { Text("清空全部 Cookie 配置？") },
                text = { Text("所有已保存的登录凭证都会从本机删除，且无法恢复。") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDeleteAllYoutubeCookies = false
                        runAction {
                            withContext(Dispatchers.IO) {
                                youtubeCookieProfileStore.deleteAll()
                                cookieVault.clear(CookieAccount.YOUTUBE)
                            }
                            onYoutubeCookieProfilesChange(emptyList())
                            onYoutubeCookieSavedChange(false)
                            message = "全部 Cookie 配置已删除。"
                        }
                    }) { Text("清空", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeleteAllYoutubeCookies = false }) { Text("取消") }
                }
            )
        }
    val cookieImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runAction {
                val cookieText = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: throw IllegalStateException("无法读取 Cookie 文件")
                }
                require(NetscapeCookieCodec.parse(cookieText).isNotEmpty()) {
                    "文件不是有效的 Netscape cookies.txt 格式"
                }
                withContext(Dispatchers.IO) {
                    youtubeCookieProfileStore.saveProfile(
                        name = "导入的网页登录 Cookie",
                        sourceUrl = "https://www.youtube.com/",
                        cookieText = cookieText,
                        enabled = true
                    )
                    cookieVault.clear(CookieAccount.YOUTUBE)
                    youtubeCookieProfileStore.listProfiles()
                }.also(onYoutubeCookieProfilesChange)
                onYoutubeCookieSavedChange(true)
                message = "网页登录 Cookie 已加密导入为新配置。"
            }
        }
    }

    BackHandler(enabled = subPage != SubPage.NONE) {
        when (subPage) {
            SubPage.PLAYER -> {
                playbackTask = null
                subPage = SubPage.NONE
            }
            SubPage.YOUTUBE_LOGIN -> {
                editingYoutubeCookieProfile = null
                subPage = SubPage.YOUTUBE_COOKIES
            }
            SubPage.YOUTUBE_COOKIES, SubPage.BILI_LOGIN -> subPage = authOrigin
            SubPage.SETTINGS_UPDATE, SubPage.SETTINGS_ACCOUNTS -> subPage = SubPage.NONE
            SubPage.LOG_DETAIL -> subPage = SubPage.LOGS
            SubPage.ONBOARDING -> {
                context.getSharedPreferences("app_onboarding", android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean("completed", true).apply()
                subPage = SubPage.NONE
            }
            else -> subPage = SubPage.NONE
        }
    }

    // Read the live navigation-bar inset at the root (before any Scaffold consumes
    // insets) so the dock always clears gesture pills and three-button bars.
    val rootNavInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (subPage == SubPage.NONE) {
                AppTopBar(
                    title = {
                        Text(
                            when (selectedTab) {
                                MainTab.HOME -> "首页"
                                MainTab.DOWNLOADS -> "下载"
                                MainTab.QUEUE -> "队列"
                                MainTab.MORE -> "更多"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        Box {
                            IconButton(onClick = { topBarActionsExpanded = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "更多选项")
                            }
                            DropdownMenu(
                                expanded = topBarActionsExpanded,
                                onDismissRequest = { topBarActionsExpanded = false }
                            ) {
                                when (selectedTab) {
                                    MainTab.HOME -> {
                                        DropdownMenuItem(
                                            text = {
                                                Text(if (quickDownload) "关闭快速下载" else "快速下载（跳过格式确认）")
                                            },
                                            onClick = {
                                                topBarActionsExpanded = false
                                                quickDownload = !quickDownload
                                                context.getSharedPreferences(
                                                    "home_prefs",
                                                    android.content.Context.MODE_PRIVATE
                                                ).edit().putBoolean("quick_download", quickDownload).apply()
                                            }
                                        )
                                        if (url.isNotBlank()) {
                                            DropdownMenuItem(
                                                text = { Text("清空输入") },
                                                onClick = {
                                                    topBarActionsExpanded = false
                                                    url = ""
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("更多工具") },
                                            onClick = {
                                                topBarActionsExpanded = false
                                                selectedTab = MainTab.MORE
                                            }
                                        )
                                    }
                                    MainTab.DOWNLOADS, MainTab.QUEUE ->
                                        DropdownMenuItem(
                                            text = { Text("更多工具") },
                                            onClick = {
                                                topBarActionsExpanded = false
                                                selectedTab = MainTab.MORE
                                            }
                                        )
                                    MainTab.MORE -> {
                                        DropdownMenuItem(
                                            text = { Text("首页") },
                                            onClick = {
                                                topBarActionsExpanded = false
                                                selectedTab = MainTab.HOME
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("下载") },
                                            onClick = {
                                                topBarActionsExpanded = false
                                                selectedTab = MainTab.DOWNLOADS
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(onClick = {
                            topBarActionsExpanded = false
                            subPage = SubPage.SETTINGS
                        }) {
                            Icon(Icons.Outlined.Settings, contentDescription = "设置")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        bottomBar = {
            if (subPage == SubPage.NONE) {
                StudioBottomDock(
                    selectedTab = selectedTab,
                    pending = pending,
                    bottomInset = rootNavInset,
                    onSelect = { selectedTab = it }
                )
            }
        }
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)) {
            fun finishOnboarding() {
                context.getSharedPreferences("app_onboarding", android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean("completed", true).apply()
                subPage = SubPage.NONE
            }
            when (subPage) {
                SubPage.COMMAND_TEMPLATES -> CommandTemplatesScreen(
                    settings = youtubeSettings,
                    onSettingsChange = onYoutubeSettingsChange,
                    onBack = { subPage = SubPage.NONE }
                )
                SubPage.TERMINAL -> TerminalScreen(onBack = { subPage = SubPage.NONE })
                SubPage.OBSERVE_SOURCES -> ObserveSourcesScreen(
                    onBack = { subPage = SubPage.NONE },
                    onEnqueueUrls = { urls, audioOnly ->
                        runAction {
                            var addedCount = 0
                            urls.distinct().take(20).forEach { link ->
                                runCatching {
                                    val isBilibili = BiliLinkParser.isBilibiliUrl(link)
                                    val selector = if (audioOnly && !isBilibili) "audio:bestaudio" else null
                                    addedCount += manager.enqueueAll(
                                        link,
                                        defaultQuality,
                                        selector,
                                        null,
                                        audioOnly = audioOnly && isBilibili
                                    ).size
                                }
                            }
                            message = if (addedCount > 0) "已将 $addedCount 条新内容加入下载队列。"
                                else "没有新内容成功加入队列（链接可能需要先解析）。"
                        }
                    }
                )
                SubPage.ONBOARDING -> OnboardingScreen(
                    defaultQuality = defaultQuality,
                    onDefaultQualityChange = onDefaultQualityChange,
                    wifiOnly = youtubeSettings.wifiOnly,
                    onWifiOnlyChange = { value ->
                        onYoutubeSettingsChange(youtubeSettings.copy(wifiOnly = value))
                        scope.launch { runCatching { manager.refreshQueuedNetworkConstraints() } }
                    },
                    themeMode = themeMode,
                    onThemeChange = onThemeChange,
                    onBiliLogin = {
                        finishOnboarding()
                        authOrigin = SubPage.NONE
                        subPage = SubPage.BILI_LOGIN
                    },
                    onFinish = { finishOnboarding() }
                )
                SubPage.SETTINGS, SubPage.SETTINGS_UPDATE, SubPage.SETTINGS_ACCOUNTS -> SettingsScreen(
                        onBack = { subPage = SubPage.NONE },
                        taskCount = tasks.size,
                        themeMode = themeMode,
                        onThemeChange = onThemeChange,
                        dynamicColor = dynamicColor,
                        onDynamicColorChange = onDynamicColorChange,
                        accent = accent,
                        onAccentChange = onAccentChange,
                        defaultQuality = defaultQuality,
                        onDefaultQualityChange = onDefaultQualityChange,
                        youtubeSettings = youtubeSettings,
                        onYoutubeSettingsChange = onYoutubeSettingsChange,
                        youtubeCookieSaved = youtubeCookieSaved,
                        youtubeAccountName = youtubeAccountName,
                        youtubeAccountHandle = youtubeAccountHandle,
                        youtubeAccountAvatar = youtubeAccountAvatar,
                        onYoutubeLogin = { subPage = SubPage.YOUTUBE_LOGIN },
                        onManageYoutubeCookies = { authOrigin = subPage; subPage = SubPage.YOUTUBE_COOKIES },
                        onYoutubeCookieImported = {
                            val refreshedProfiles = youtubeCookieProfileStore.listProfiles()
                            onYoutubeCookieProfilesChange(refreshedProfiles)
                            onYoutubeCookieSavedChange(refreshedProfiles.any { it.enabled })
                        },
                        biliCookieSaved = biliCookieSaved,
                        biliAccountName = biliAccountName,
                        biliAccountFace = biliAccountFace,
                        onBiliLogin = { authOrigin = subPage; subPage = SubPage.BILI_LOGIN },
                        onClearBiliCookie = {
                            runAction {
                                withContext(Dispatchers.IO) {
                                    cookieVault.clear(CookieAccount.BILIBILI)
                                }
                                onBiliCookieSavedChange(false)
                                biliAccountName = null
                                biliAccountFace = null
                                message = "扫码登录凭证已清除。"
                            }
                        },
                        onClearYoutubeCookie = {
                            runAction {
                                withContext(Dispatchers.IO) {
                                    youtubeCookieProfileStore.deleteAll()
                                    cookieVault.clear(CookieAccount.YOUTUBE)
                                }
                                onYoutubeCookieProfilesChange(emptyList())
                                CookieManager.getInstance().removeAllCookies(null)
                                CookieManager.getInstance().flush()
                                android.webkit.WebStorage.getInstance().deleteAllData()
                                onYoutubeCookieSavedChange(false)
                                message = "网页登录 Cookie 配置和本机浏览器登录状态已清除。"
                            }
                        },
                        onCleanupTemporaryFiles = { cleanupTemporaryFiles() },
                        onClearHistory = {
                            runAction {
                                val removed = manager.clearHistory()
                                message = "已清除 $removed 条终态任务记录；下载文件未删除。"
                            }
                        },
                        onQueueConstraintsChanged = {
                            runAction { manager.refreshQueuedNetworkConstraints() }
                        },
                        openUpdateOnStart = subPage == SubPage.SETTINGS_UPDATE,
                        openAccountsOnStart = subPage == SubPage.SETTINGS_ACCOUNTS,
                        bottomSystemInset = rootNavInset
                    )
                SubPage.FORMATS -> FormatSelectionScreen(
                    sourceText = pendingInput,
                    defaultQuality = defaultQuality,
                    downloadSettings = youtubeSettings,
                    onDownloadSettingsChange = onYoutubeSettingsChange,
                    onBack = { subPage = SubPage.NONE },
                    onProbeYoutube = { url -> youtubeProbe.probe(url) },
                    onProbeYoutubePlaylist = { url -> youtubePlaylistProbe.probe(url) },
                    onSearchYtDlp = { query -> youtubePlaylistProbe.search(query) },
                    onProbeYtDlpBatch = { sources, onResult ->
                        youtubeProbe.probeBatch(sources, onResult)
                    },
                    onEnqueueBatch = { sources, parsedResults ->
                        runAction {
                            val added = manager.enqueueParsedBatch(sources, parsedResults)
                            url = ""
                            pendingInput = ""
                            subPage = SubPage.NONE
                            selectedTab = MainTab.DOWNLOADS
                            message = "已将 ${added.size} 条逐项解析结果加入下载队列。"
                        }
                    },
                    onEnqueueYoutubePlaylist = { entries, quality ->
                        runAction {
                            val added = manager.enqueueYoutubePlaylist(entries, quality)
                            url = ""
                            pendingInput = ""
                            subPage = SubPage.NONE
                            selectedTab = MainTab.DOWNLOADS
                            message = "已将 ${added.size} 条解析结果加入下载队列。"
                        }
                    },
                    onProbeBilibili = { source -> biliMediaProbe.probe(source) },
                    onProbeBilibiliCollection = { source -> biliCollectionProbe.probe(source) },
                    onDownloadBilibili = { urls, quality, info ->
                        runAction {
                            val added = manager.enqueueBilibiliPages(urls, quality, info)
                            url = ""
                            pendingInput = ""
                            subPage = SubPage.NONE
                            selectedTab = MainTab.DOWNLOADS
                            message = "已将 ${added.size} 个视频分段加入下载队列。"
                        }
                    },
                    onEnqueueBilibiliCollection = { entries, quality, uploader ->
                        runAction {
                            val added = manager.enqueueBilibiliCollection(entries, quality, uploader)
                            url = ""
                            pendingInput = ""
                            subPage = SubPage.NONE
                            selectedTab = MainTab.DOWNLOADS
                            message = "已将 ${added.size} 条列表视频加入下载队列。"
                        }
                    },
                    onDownload = { quality, formatSelector, mediaMetadata ->
                        runAction {
                            val added = manager.enqueueAll(pendingInput, quality, formatSelector, mediaMetadata)
                            url = ""
                            pendingInput = ""
                            subPage = SubPage.NONE
                            selectedTab = MainTab.DOWNLOADS
                            message = if (!formatSelector.isNullOrBlank()) {
                                "已将 ${added.size} 条任务按手动选择的格式加入队列。"
                            } else {
                                "已将 ${added.size} 条任务按自动最高可用画质加入队列。"
                            }
                        }
                    }
                )

                SubPage.BILI_LOGIN -> QrLoginHubScreen(
                    onBack = { subPage = authOrigin },
                    service = biliQrLoginService,
                    onOpenWebLogin = { subPage = SubPage.YOUTUBE_LOGIN },
                    onCookieProfilesChange = onYoutubeCookieProfilesChange,
                    onLogin = { cookie ->
                        runAction {
                            withContext(Dispatchers.IO) {
                                cookieVault.save(CookieAccount.BILIBILI, cookie)
                            }
                            onBiliCookieSavedChange(true)
                            val profile = withContext(Dispatchers.IO) {
                                runCatching { biliQrLoginService.getAccountProfile(cookie) }.getOrNull()
                            }
                            biliAccountName = profile?.name
                            biliAccountFace = profile?.faceUrl
                            subPage = SubPage.NONE
                            message = "扫码登录成功，凭证已加密保存在本机。"
                        }
                    }
                )

                SubPage.YOUTUBE_LOGIN -> YoutubeCookieLoginScreen(
                    onBack = { editingYoutubeCookieProfile = null; subPage = SubPage.YOUTUBE_COOKIES },
                    initialProfile = editingYoutubeCookieProfile,
                    onSave = { profileName, sourceUrl, cookieText, profileId ->
                        runAction {
                            val profiles = withContext(Dispatchers.IO) {
                                youtubeCookieProfileStore.saveProfile(
                                    name = profileName,
                                    sourceUrl = sourceUrl,
                                    cookieText = cookieText,
                                    enabled = true,
                                    profileId = profileId
                                )
                                cookieVault.clear(CookieAccount.YOUTUBE)
                                youtubeCookieProfileStore.listProfiles()
                            }
                            onYoutubeCookieProfilesChange(profiles)
                            editingYoutubeCookieProfile = null
                            subPage = SubPage.YOUTUBE_COOKIES
                            message = "网页登录 Cookie 已加密保存，并可用于解析和下载。"
                        }
                    }
                )

                SubPage.YOUTUBE_COOKIES -> com.sxsbsxs.biliandyt.ui.screens.CookiesScreen(
                    useCookies = youtubeSettings.useCookies,
                    onUseCookiesChange = { enabled ->
                        onYoutubeSettingsChange(youtubeSettings.copy(useCookies = enabled))
                    },
                    profiles = youtubeCookieProfiles,
                    onBack = { subPage = authOrigin },
                    onToggle = { id, enabled ->
                        runAction {
                            val profiles = withContext(Dispatchers.IO) {
                                youtubeCookieProfileStore.setEnabled(id, enabled)
                                youtubeCookieProfileStore.listProfiles()
                            }
                            onYoutubeCookieProfilesChange(profiles)
                            message = if (enabled) "Cookie 配置已启用。" else "Cookie 配置已停用。"
                        }
                    },
                    onDelete = { id ->
                        runAction {
                            val profiles = withContext(Dispatchers.IO) {
                                youtubeCookieProfileStore.deleteProfile(id)
                                val updated = youtubeCookieProfileStore.listProfiles()
                                if (updated.isEmpty()) cookieVault.clear(CookieAccount.YOUTUBE)
                                updated
                            }
                            onYoutubeCookieProfilesChange(profiles)
                            message = "Cookie 配置已删除。"
                        }
                    },
                    onImportFile = { cookieImportLauncher.launch(arrayOf("text/plain", "application/octet-stream")) },
                    onImportClipboard = {
                        runAction {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                as android.content.ClipboardManager
                            val cookieText = clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            require(NetscapeCookieCodec.parse(cookieText).isNotEmpty()) {
                                "剪贴板中没有有效的 Netscape Cookie 内容。"
                            }
                            val profiles = withContext(Dispatchers.IO) {
                                youtubeCookieProfileStore.saveProfile(
                                    name = "剪贴板导入",
                                    sourceUrl = "https://www.youtube.com/",
                                    cookieText = cookieText,
                                    enabled = true
                                )
                                cookieVault.clear(CookieAccount.YOUTUBE)
                                youtubeCookieProfileStore.listProfiles()
                            }
                            onYoutubeCookieProfilesChange(profiles)
                            message = "剪贴板 Cookie 已加密导入。"
                        }
                    },
                    onWebLogin = { subPage = SubPage.YOUTUBE_LOGIN },
                    onQrLogin = { authOrigin = SubPage.YOUTUBE_COOKIES; subPage = SubPage.BILI_LOGIN },
                    onOpenAccounts = { subPage = SubPage.SETTINGS_ACCOUNTS },
                    onSaveCustom = { name, sourceUrl, cookieText ->
                        val updated = withContext(Dispatchers.IO) {
                            youtubeCookieProfileStore.saveProfile(
                                name = name,
                                sourceUrl = sourceUrl,
                                cookieText = cookieText,
                                enabled = true
                            )
                            youtubeCookieProfileStore.listProfiles()
                        }
                        onYoutubeCookieProfilesChange(updated)
                    },
                    onLoadCookieText = { id ->
                        withContext(Dispatchers.IO) { youtubeCookieProfileStore.exportProfile(id) }
                    }
                )
                SubPage.PLAYER -> LocalPlayerScreen(
                    title = playbackTask?.title ?: "本地媒体",
                    outputPath = playbackTask?.outputPath,
                    onBack = {
                        playbackTask = null
                        subPage = SubPage.NONE
                    }
                )

                SubPage.LOGS -> LogsScreen(
                    tasks = tasks,
                    onBack = { subPage = SubPage.NONE },
                    onOpenLog = { task ->
                        logTaskId = task.id
                        subPage = SubPage.LOG_DETAIL
                    }
                )

                SubPage.LOG_DETAIL -> {
                    val task = tasks.firstOrNull { it.id == logTaskId }
                    if (task != null) {
                        LogDetailScreen(task = task, onBack = { subPage = SubPage.LOGS })
                    } else {
                        LogsScreen(
                            tasks = tasks,
                            onBack = { subPage = SubPage.NONE },
                            onOpenLog = { selected ->
                                logTaskId = selected.id
                                subPage = SubPage.LOG_DETAIL
                            }
                        )
                    }
                }

                SubPage.NONE -> Crossfade(targetState = selectedTab, label = "main-tab-transition") { tab ->
                    when (tab) {
                    MainTab.HOME -> HomeScreen(
                        url = url,
                        onUrlChange = { url = it },
                        onAdd = {
                            val input = url
                            recordQuery(input)
                            val links = runCatching { LinkInputParser.extractUrls(input) }
                                .getOrDefault(emptyList())
                            proceedWithDuplicateCheck(input) {
                                if (quickDownload && links.isNotEmpty()) {
                                    quickEnqueue(input)
                                } else {
                                    pendingInput = input
                                    subPage = SubPage.FORMATS
                                }
                            }
                        },
                        recentTasks = tasks,
                        onShowDownloads = { selectedTab = MainTab.DOWNLOADS },
                        recentQueries = recentQueries,
                        onDeleteRecentQuery = { deleteRecentQuery(it) },
                        clipboardDetectionEnabled = generalPreferences.clipboardLinkDetection,
                    )

                    MainTab.DOWNLOADS, MainTab.QUEUE -> DownloadsScreen(
                        tasks = tasks,
                        initialSection = if (tab == MainTab.QUEUE) "QUEUED" else "ACTIVE",
                        isLoading = tasksLoading,
                        errorMessage = taskLoadFailure,
                        onRetryLoad = { taskLoadFailure = null; taskLoadRetry += 1 },
                        onPause = { id -> runAction { manager.pause(id) } },
                        onResume = { id -> runAction { manager.resume(id) } },
                        onRetry = { id -> runAction { manager.retry(id) } },
                        onCancel = { id -> runAction { manager.cancel(id) } },
                        onDelete = { id -> runAction { manager.delete(id, false) } },
                        onPauseAll = {
                            tasks.filter { it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING) }
                                .forEach { task -> runAction { manager.pause(task.id) } }
                        },
                        onResumeAll = {
                            tasks.filter { it.status == DownloadStatus.PAUSED }
                                .forEach { task -> runAction { manager.resume(task.id) } }
                        },
                        onOpen = { task -> playbackTask = task; subPage = SubPage.PLAYER },
                        onShare = { task -> runAction { shareDownloadedFile(context, task.outputPath) } },
                        onDeleteFile = { id -> runAction { manager.delete(id, true) } },
                        onRemoveRecord = { id -> runAction { manager.delete(id, false) } },
                        onGoHome = { selectedTab = MainTab.HOME },
                        onOpenUpdateSettings = { subPage = SubPage.SETTINGS_UPDATE },
                        onSchedule = { id, atMillis ->
                            runAction {
                                manager.scheduleAt(id, atMillis)
                                message = "已设置为定时开始。"
                            }
                        },
                        onStartNow = { id ->
                            runAction {
                                manager.startNow(id)
                                message = "任务将立即开始。"
                            }
                        },
                        onOpenLog = { task ->
                            logTaskId = task.id
                            subPage = SubPage.LOG_DETAIL
                        },
                        onOpenExternal = { task ->
                            runAction { openDownloadedFile(context, task.outputPath) }
                        },
                    )

                    MainTab.MORE -> MoreScreen(
                        versionName = com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME,
                        activeCount = pending,
                        completedCount = tasks.count { it.status == DownloadStatus.COMPLETED },
                        logCount = logCount,
                        onOpenDownloads = { selectedTab = MainTab.DOWNLOADS },
                        onOpenLogs = { subPage = SubPage.LOGS },
                        onOpenAccounts = { subPage = SubPage.SETTINGS_ACCOUNTS },
                        onOpenSettings = { subPage = SubPage.SETTINGS },
                        onOpenUpdates = { subPage = SubPage.SETTINGS_UPDATE },
                        onCleanup = { cleanupTemporaryFiles() },
                        onOpenCommandTemplates = { subPage = SubPage.COMMAND_TEMPLATES },
                        onOpenTerminal = { subPage = SubPage.TERMINAL },
                        onOpenObserveSources = { subPage = SubPage.OBSERVE_SOURCES },
                        onOpenOnboarding = { subPage = SubPage.ONBOARDING }
                    )
                    }
                }
            }
        }
    }

    fun runCustomCommand(targetUrl: String, extraArgs: String, delayMillis: Long?) {
        quickShareUrl = null
        recordQuery(targetUrl)
        val scheduled = delayMillis != null && delayMillis > 0L
        message = if (scheduled) "自定义命令已安排定时执行。" else "自定义命令已开始在内置引擎执行…"
        runAction {
            val response = withContext(Dispatchers.IO) {
                if (scheduled) kotlinx.coroutines.delay(delayMillis!!)
                val tokens = com.sxsbsxs.biliandyt.engine.ytdlp.TerminalCommandParser.tokenize(extraArgs)
                val safeArgs = com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpArgumentPolicy.validate(tokens)
                val directory = java.io.File(context.getExternalFilesDir(null) ?: context.filesDir, "downloads")
                    .apply { if (!isDirectory) mkdirs() }
                val ffmpegExecutable = com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpFfmpegRuntime.install(context)
                val req = dev.ffmpegkit_maintained.ytdlp.YtDlpRequest(targetUrl)
                    .addOption("--newline")
                    .addOption("--ffmpeg-location", ffmpegExecutable.absolutePath)
                    .setOutputTemplate(java.io.File(directory, "custom-%(title).180B.%(ext)s").absolutePath)
                com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpPluginInstaller.install(context)
                    .forEach { req.addOption("--plugin-dirs", it.absolutePath) }
                safeArgs.forEach { req.addOption(it) }
                com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpDirect.execute(
                    req,
                    dev.ffmpegkit_maintained.ytdlp.DownloadProgressCallback { _, _, _ -> }
                )
            }
            message = if (response.isSuccess) "自定义命令执行完成。"
            else "自定义命令失败（退出码 ${response.exitCode}）。"
        }
    }

    quickShareUrl?.let { shared ->
        com.sxsbsxs.biliandyt.ui.screens.DownloadQuickSheet(
            input = shared,
            defaultQuality = defaultQuality,
            initialTab = quickShareInitialTab,
            onDismiss = { quickShareUrl = null },
            onProbeVideo = { link -> youtubeProbe.probe(link) },
            onProbeBilibili = { link -> biliMediaProbe.probe(link) },
            onConfirmGeneric = { input, quality, selector, metadata, delayMillis ->
                proceedWithDuplicateCheck(input) {
                    runAction {
                        val added = manager.enqueueAll(input, quality, selector, metadata)
                        val appliedSchedule = if (delayMillis != null) {
                            val at = System.currentTimeMillis() + delayMillis
                            var count = 0
                            added.forEach { task ->
                                if (runCatching { manager.scheduleAt(task.id, at) }.isSuccess) count++
                            }
                            count
                        } else 0
                        quickShareUrl = null
                        recordQuery(input)
                        url = ""
                        pendingInput = ""
                        selectedTab = MainTab.DOWNLOADS
                        message = if (appliedSchedule > 0) {
                            "已加入 $appliedSchedule 条定时下载任务。"
                        } else {
                            "已将 ${added.size} 条任务加入下载队列。"
                        }
                    }
                }
            },
            onConfirmBilibili = { link, quality, info, delayMillis ->
                proceedWithDuplicateCheck(link) {
                    runAction {
                        val added = manager.enqueueBilibiliPages(listOf(link), quality, info)
                        val appliedSchedule = if (delayMillis != null) {
                            val at = System.currentTimeMillis() + delayMillis
                            var count = 0
                            added.forEach { task ->
                                if (runCatching { manager.scheduleAt(task.id, at) }.isSuccess) count++
                            }
                            count
                        } else 0
                        quickShareUrl = null
                        recordQuery(link)
                        url = ""
                        pendingInput = ""
                        selectedTab = MainTab.DOWNLOADS
                        message = if (appliedSchedule > 0) "已设置 $appliedSchedule 个定时下载任务。" else "已将 ${added.size} 个视频任务加入下载队列。"
                    }
                }
            },
            onRunCustomCommand = { targetUrl, extraArgs ->
                runCustomCommand(targetUrl, extraArgs, null)
            },
            onRunCustomDelayedCommand = { targetUrl, extraArgs, delayMillis ->
                runCustomCommand(targetUrl, extraArgs, delayMillis)
            },
            onOpenAdvanced = { input ->
                quickShareUrl = null
                recordQuery(input)
                pendingInput = input
                url = input
                selectedTab = MainTab.HOME
                subPage = SubPage.FORMATS
            }
        )
    }

    pendingDuplicate?.let { prompt ->
        AlertDialog(
            onDismissRequest = { pendingDuplicate = null },
            title = { Text("发现重复任务") },
            text = { Text(prompt.message) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDuplicate = null
                    prompt.onContinue()
                }) { Text("仍然继续") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        pendingDuplicate = null
                        selectedTab = MainTab.DOWNLOADS
                        subPage = SubPage.NONE
                    }) { Text("查看已有") }
                    TextButton(onClick = { pendingDuplicate = null }) { Text("取消") }
                }
            }
        )
    }
}
