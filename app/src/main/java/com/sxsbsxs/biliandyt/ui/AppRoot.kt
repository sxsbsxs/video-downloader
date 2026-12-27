package com.sxsbsxs.biliandyt.ui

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
import com.sxsbsxs.biliandyt.data.model.DownloadStatus
import com.sxsbsxs.biliandyt.data.model.DownloadTask
import com.sxsbsxs.biliandyt.data.settings.AppSettingsStore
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

@Composable
fun AppRoot(
    repository: DownloadRepository,
    manager: DownloadManager,
    sharedUrl: String?,
    onSharedUrlConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val store = remember(context) { AppSettingsStore(context) }
    val cookieVault = remember(context) { CookieVault(context) }
    val youtubeCookieProfileStore = remember(context) { YoutubeCookieProfileStore(context) }
    var youtubeCookieProfiles by remember(context) {
        mutableStateOf(youtubeCookieProfileStore.listProfiles())
    }

    val storedTheme by store.theme.collectAsState(initial = ThemePreference.SYSTEM)
    val dynamicColor by store.dynamicColor.collectAsState(initial = false)
    val accentPreference by store.accent.collectAsState(initial = null)
    val defaultQuality by store.defaultQuality.collectAsState(initial = "1080P")
    val youtubeSettings by store.youtubeSettings.collectAsState(
        initial = com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings()
    )
    var youtubeCookieSaved by remember(context) {
        mutableStateOf(
            runCatching { !cookieVault.read(CookieAccount.YOUTUBE).isNullOrBlank() }
                .getOrDefault(false)
        )
    }
    var biliCookieSaved by remember(context) {
        mutableStateOf(
            runCatching { !cookieVault.read(CookieAccount.BILIBILI).isNullOrBlank() }
                .getOrDefault(false)
        )
    }
    LaunchedEffect(cookieVault, youtubeCookieProfileStore) {
        val profiles = withContext(Dispatchers.IO) {
            if (!youtubeCookieProfileStore.hasProfiles()) {
                val legacyCookie = runCatching { cookieVault.read(CookieAccount.YOUTUBE) }.getOrNull()
                if (!legacyCookie.isNullOrBlank() && NetscapeCookieCodec.parse(legacyCookie).isNotEmpty()) {
                    youtubeCookieProfileStore.saveProfile(
                        name = "旧版网页登录 Cookie",
                        sourceUrl = "https://www.youtube.com/",
                        cookieText = legacyCookie,
                        enabled = true
                    )
                    // Remove the legacy fallback after migration; otherwise deleting the
                    // last profile could silently reactivate the old credential.
                    cookieVault.clear(CookieAccount.YOUTUBE)
                }
            }
            youtubeCookieProfileStore.listProfiles()
        }
        youtubeCookieProfiles = profiles
        youtubeCookieSaved = profiles.any { it.enabled } ||
            (!youtubeCookieProfileStore.hasProfiles() &&
                runCatching { !cookieVault.read(CookieAccount.YOUTUBE).isNullOrBlank() }.getOrDefault(false))
    }

    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var latestRelease by remember { mutableStateOf<AppRelease?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var installingUpdate by remember { mutableStateOf(false) }
    var appUpdateCheckFinished by remember { mutableStateOf(false) }
    var latestYtDlpVersion by remember { mutableStateOf<String?>(null) }
    var showYtDlpUpdateDialog by remember { mutableStateOf(false) }
    var installingYtDlpUpdate by remember { mutableStateOf(false) }
    var ytDlpUpdateMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(context) {
        val prefs = context.getSharedPreferences("app_update_check", android.content.Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("last_check_ms", 0L) >= 24L * 60L * 60L * 1000L) {
            runCatching { withContext(Dispatchers.IO) { fetchLatestAppRelease() } }
                .onSuccess { release ->
                    prefs.edit().putLong("last_check_ms", now).apply()
                    latestRelease = release
                    val skipped = prefs.getString("skipped_version", null)
                    showUpdateDialog = isNewerAppVersion(release.tag, com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME) && skipped != release.tag
                }
        }
        appUpdateCheckFinished = true
    }
    LaunchedEffect(context, appUpdateCheckFinished, showUpdateDialog, installingUpdate, latestRelease) {
        if (!appUpdateCheckFinished || showUpdateDialog || installingUpdate ||
            (latestRelease?.let { isNewerAppVersion(it.tag, com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME) } == true)
        ) return@LaunchedEffect
        val prefs = context.getSharedPreferences("ytdlp_update_check", android.content.Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("last_check_ms", 0L) >= 24L * 60L * 60L * 1000L) {
            runCatching {
                withContext(Dispatchers.IO) { YtDlpRuntimeUpdater.latestAvailableVersion() }
            }.onSuccess { version ->
                prefs.edit().putLong("last_check_ms", now).apply()
                latestYtDlpVersion = version
                val skipped = prefs.getString("skipped_version", null)
                showYtDlpUpdateDialog =
                    isNewerAppVersion(version, YtDlpRuntimeUpdater.currentVersion(context)) && skipped != version
            }
        }
    }
    var themeMode by remember { mutableStateOf(storedTheme.toAppThemeMode()) }
    var accent by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(storedTheme) { themeMode = storedTheme.toAppThemeMode() }
    LaunchedEffect(accentPreference) { accent = accentPreference.toAccentColor() }

    BiliAndYtTheme(mode = themeMode, dynamicColor = dynamicColor, accentOverride = accent) {
        AppContent(
            repository = repository,
            manager = manager,
            sharedUrl = sharedUrl,
            onSharedUrlConsumed = onSharedUrlConsumed,
            themeMode = themeMode,
            onThemeChange = { value ->
                themeMode = value
                scope.launch { store.setTheme(value.toThemePreference()) }
            },
            dynamicColor = dynamicColor,
            onDynamicColorChange = { value -> scope.launch { store.setDynamicColor(value) } },
            accent = accent,
            onAccentChange = { value ->
                accent = value
                scope.launch { store.setAccent(value.toAccentKey()) }
            },
            defaultQuality = defaultQuality,
            onDefaultQualityChange = { value -> scope.launch { store.setDefaultQuality(value) } },
            youtubeSettings = youtubeSettings,
            onYoutubeSettingsChange = { value ->
                scope.launch {
                    runCatching {
                        store.setYoutubeSettings(value)
                        if (
                            value.wifiOnly != youtubeSettings.wifiOnly ||
                            value.meteredNetworks != youtubeSettings.meteredNetworks
                        ) {
                            manager.refreshQueuedNetworkConstraints()
                        }
                    }.onFailure {
                        // Invalid values are blocked at the input surface; keep the last saved state.
                    }
                }
            },
            youtubeCookieSaved = youtubeCookieSaved,
            onYoutubeCookieSavedChange = { youtubeCookieSaved = it },
            biliCookieSaved = biliCookieSaved,
            onBiliCookieSavedChange = { biliCookieSaved = it },
            cookieVault = cookieVault,
            youtubeCookieProfileStore = youtubeCookieProfileStore,
            youtubeCookieProfiles = youtubeCookieProfiles,
            onYoutubeCookieProfilesChange = { profiles ->
                youtubeCookieProfiles = profiles
                youtubeCookieSaved = profiles.any { it.enabled }
            }
        )
        if (showYtDlpUpdateDialog && latestYtDlpVersion != null) {
            val version = latestYtDlpVersion!!
            val prefs = context.getSharedPreferences("ytdlp_update_check", android.content.Context.MODE_PRIVATE)
            AlertDialog(
                onDismissRequest = { if (!installingYtDlpUpdate) showYtDlpUpdateDialog = false },
                title = { Text("yt-dlp 有可用更新") },
                text = {
                    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                        Text("发现 yt-dlp $version，当前已安装版本为 ${YtDlpRuntimeUpdater.currentVersion(context)}。")
                        Text("应用只会检查版本，不会静默替换。更新时会校验 wheel 与 EJS，并保留旧版用于失败回滚；安装后需重启应用生效。")
                        ytDlpUpdateMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                },
                confirmButton = {
                    TextButton(enabled = !installingYtDlpUpdate, onClick = {
                        scope.launch {
                            installingYtDlpUpdate = true
                            ytDlpUpdateMessage = "正在下载并校验 yt-dlp 与 EJS…"
                            runCatching {
                                withContext(Dispatchers.IO) { YtDlpRuntimeUpdater.update(context) }
                            }.onSuccess { result ->
                                showYtDlpUpdateDialog = false
                                Toast.makeText(
                                    context,
                                    if (result.changed) "yt-dlp 已更新；请重启应用后生效。" else "yt-dlp 已是最新版本。",
                                    Toast.LENGTH_LONG
                                ).show()
                            }.onFailure { failure ->
                                ytDlpUpdateMessage = "更新失败：${failure.message ?: "未知错误"}"
                            }
                            installingYtDlpUpdate = false
                        }
                    }) {
                        Text(if (installingYtDlpUpdate) "正在更新…" else "更新 yt-dlp")
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(enabled = !installingYtDlpUpdate, onClick = {
                            prefs.edit().putString("skipped_version", version).apply()
                            showYtDlpUpdateDialog = false
                        }) { Text("跳过此版本") }
                        TextButton(enabled = !installingYtDlpUpdate, onClick = {
                            showYtDlpUpdateDialog = false
                        }) { Text("稍后") }
                    }
                }
            )
        }
        if (showUpdateDialog && latestRelease != null) {
            val release = latestRelease!!
            AlertDialog(
                onDismissRequest = { showUpdateDialog = false },
                title = { Text("发现应用更新") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("新版本：${release.tag} · 当前版本：${com.sxsbsxs.biliandyt.BuildConfig.VERSION_NAME}")
                        if (release.notes.isNotBlank()) Text(release.notes.take(900), style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !installingUpdate,
                        onClick = {
                            val asset = release.apkAsset
                            if (asset == null) {
                                showUpdateDialog = false
                                uriHandler.openUri(release.url)
                            } else {
                                scope.launch {
                                    installingUpdate = true
                                    var installerLaunched = false
                                    runCatching {
                                        val apk = withContext(Dispatchers.IO) {
                                            AppUpdateInstaller.downloadVerified(context, asset)
                                        }
                                        installerLaunched = AppUpdateInstaller.launchInstaller(context, apk)
                                        if (installerLaunched) {
                                            Toast.makeText(context, "APK 校验通过，已打开系统安装程序。", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "请授予安装权限后，返回此页面再次点击安装。", Toast.LENGTH_LONG).show()
                                        }
                                    }.onFailure {
                                        Toast.makeText(context, "更新失败：${it.message ?: "未知错误"}", Toast.LENGTH_LONG).show()
                                    }
                                    installingUpdate = false
                                    if (installerLaunched) showUpdateDialog = false
                                }
                            }
                        }
                    ) { Text(if (installingUpdate) "正在下载并校验…" else if (release.apkAsset != null) "下载并安装" else "查看更新") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            context.getSharedPreferences("app_update_check", android.content.Context.MODE_PRIVATE)
                                .edit().putString("skipped_version", release.tag).apply()
                            showUpdateDialog = false
                        }) { Text("跳过此版本") }
                        TextButton(onClick = { showUpdateDialog = false }) { Text("稍后") }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudioBottomDock(
    selectedTab: MainTab,
    pending: Int,
    bottomInset: Dp,
    onSelect: (MainTab) -> Unit
) {
    val destinations = listOf(MainTab.HOME, MainTab.DOWNLOADS, MainTab.MORE)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.ui.graphics.RectangleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 7.dp)
                .padding(bottom = bottomInset + 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { tab ->
                val selected = selectedTab == tab ||
                    (tab == MainTab.DOWNLOADS && selectedTab == MainTab.QUEUE)
                val content = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
                Surface(
                    onClick = { onSelect(tab) },
                    modifier = Modifier.weight(1f).height(66.dp),
                    color = Color.Transparent,
                    contentColor = content,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        BadgedBox(
                            badge = {
                                if (tab == MainTab.DOWNLOADS && pending > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text(pending.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Surface(
                                modifier = Modifier.size(width = 64.dp, height = 32.dp),
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                else Color.Transparent
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp),
                                        tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tab.label,
                            style = if (selected) MaterialTheme.typography.labelMedium.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                            ) else MaterialTheme.typography.labelMedium,
                            color = content,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
