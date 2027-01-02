package com.sxsbsxs.videodownloader.ui.screens

import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import android.webkit.WebSettings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sxsbsxs.videodownloader.security.BiliQrLoginService
import com.sxsbsxs.videodownloader.security.NetscapeCookie
import com.sxsbsxs.videodownloader.security.NetscapeCookieCodec
import com.sxsbsxs.videodownloader.security.YoutubeCookieProfileStore
import com.sxsbsxs.videodownloader.security.YoutubeCookieProfileSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A video platform that offers QR-code login on its official site or native API. */
data class QrLoginPlatform(
    val id: String,
    val name: String,
    val loginUrl: String,
    val cookieUrl: String,
    val cookieDomain: String,
    val note: String,
    val nativeBiliApi: Boolean = false,
    val clientPackages: List<String> = emptyList()
)

object QrLoginCatalog {
    val platforms = listOf(
        QrLoginPlatform(
            id = "bilibili",
            name = "哔哩哔哩",
            loginUrl = "https://passport.bilibili.com/login",
            cookieUrl = "https://www.bilibili.com/",
            cookieDomain = ".bilibili.com",
            note = "原生接口生成二维码，可用另一台设备扫码，也可点“跳转二维码登录”直接拉起本机哔哩哔哩客户端确认。",
            nativeBiliApi = true
        ),
        QrLoginPlatform(
            id = "tencent",
            name = "腾讯视频",
            loginUrl = "https://ui.ptlogin2.qq.com/cgi-bin/login?style=9&appid=716027609&daid=383&s_url=https%3A%2F%2Fv.qq.com%2F",
            cookieUrl = "https://v.qq.com/",
            cookieDomain = ".qq.com",
            note = "官方登录面板支持 QQ 手机版或微信扫码，扫码确认后点击“保存登录 Cookie”。",
            clientPackages = listOf("com.tencent.qqlive", "com.tencent.mobileqq")
        ),
        QrLoginPlatform(
            id = "douyin",
            name = "抖音",
            loginUrl = "https://www.douyin.com/passport/general/login_guiding_strategy/",
            cookieUrl = "https://www.douyin.com/",
            cookieDomain = ".douyin.com",
            note = "官方网页右上角/登录弹窗提供抖音 App 扫码二维码，登录后保存 Cookie 可提升解析成功率。",
            clientPackages = listOf("com.ss.android.ugc.aweme", "com.ss.android.ugc.aweme.lite")
        ),
        QrLoginPlatform(
            id = "kuaishou",
            name = "快手",
            loginUrl = "https://www.kuaishou.com/",
            cookieUrl = "https://www.kuaishou.com/",
            cookieDomain = ".kuaishou.com",
            note = "官方网页提供快手 App 扫码登录入口，确认授权后保存 Cookie。",
            clientPackages = listOf("com.smile.gifmaker", "com.kuaishou.nebula")
        ),
        QrLoginPlatform(
            id = "iqiyi",
            name = "爱奇艺",
            loginUrl = "https://www.iqiyi.com/",
            cookieUrl = "https://www.iqiyi.com/",
            cookieDomain = ".iqiyi.com",
            note = "爱奇艺官方通行证支持手机客户端扫码登录，登录后回到本页保存 Cookie。",
            clientPackages = listOf("com.qiyi.video")
        ),
        QrLoginPlatform(
            id = "youku",
            name = "优酷",
            loginUrl = "https://account.youku.com/login.htm",
            cookieUrl = "https://youku.com/",
            cookieDomain = ".youku.com",
            note = "优酷官方登录框支持优酷/淘宝 App 扫码，扫码完成后保存 Cookie。",
            clientPackages = listOf("com.youku.phone")
        ),
        QrLoginPlatform(
            id = "mgtv",
            name = "芒果TV",
            loginUrl = "https://www.mgtv.com/",
            cookieUrl = "https://www.mgtv.com/",
            cookieDomain = ".mgtv.com",
            note = "芒果TV 官方网页登录弹窗提供手机芒果TV App 扫码入口。",
            clientPackages = listOf("com.hunantv.imgo.activity")
        ),
        QrLoginPlatform(
            id = "weibo",
            name = "微博",
            loginUrl = "https://passport.weibo.com/sso/signin?entry=weibo&r=https%3A%2F%2Fweibo.com%2F",
            cookieUrl = "https://weibo.com/",
            cookieDomain = ".weibo.com",
            note = "微博官方登录页支持微博客户端扫码，适用于微博视频解析下载。",
            clientPackages = listOf("com.sina.weibo")
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrLoginHubScreen(
    onBack: () -> Unit,
    onLogin: (String) -> Unit,
    service: BiliQrLoginService,
    onOpenWebLogin: () -> Unit,
    onCookieProfilesChange: (List<YoutubeCookieProfileSummary>) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileStore = remember(context) { YoutubeCookieProfileStore(context) }

    var selectedPlatformId by remember { mutableStateOf(QrLoginCatalog.platforms.first().id) }
    val selectedPlatform = QrLoginCatalog.platforms.firstOrNull { it.id == selectedPlatformId }
        ?: QrLoginCatalog.platforms.first()
    var dropdownExpanded by remember { mutableStateOf(false) }
    var desktopMode by remember(selectedPlatformId) { mutableStateOf(false) }
    var webView by remember(selectedPlatformId, desktopMode) { mutableStateOf<WebView?>(null) }
    var pageStatus by remember(selectedPlatformId, desktopMode) { mutableStateOf("正在加载官方登录页…") }
    var pageLoading by remember(selectedPlatformId, desktopMode) { mutableStateOf(true) }
    var pageProgress by remember(selectedPlatformId, desktopMode) { mutableIntStateOf(0) }
    var saveMessage by remember(selectedPlatformId) { mutableStateOf<String?>(null) }
    var saveMessageIsError by remember(selectedPlatformId) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    BackHandler(enabled = webView?.canGoBack() == true && !selectedPlatform.nativeBiliApi) {
        webView?.goBack()
    }
    DisposableEffect(selectedPlatformId, desktopMode) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
            webView = null
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回") }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text("扫码登录", style = MaterialTheme.typography.titleLarge)
                Text(
                    "选择平台后，在官方页面完成扫码授权",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ExposedDropdownMenuBox(
            expanded = dropdownExpanded,
            onExpandedChange = { dropdownExpanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedPlatform.name,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                leadingIcon = {
                    Icon(
                        qrPlatformIcon(selectedPlatform.id),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                label = { Text("登录平台") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                modifier = Modifier.heightIn(max = 360.dp)
            ) {
                QrLoginCatalog.platforms.forEach { platform ->
                    val selected = platform.id == selectedPlatformId
                    DropdownMenuItem(
                        modifier = Modifier.heightIn(min = 56.dp),
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(platform.name, style = MaterialTheme.typography.bodyMedium)
                                if (platform.nativeBiliApi) {
                                    Text(
                                        "原生扫码授权",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                qrPlatformIcon(platform.id),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (selected) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = "已选中",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        onClick = {
                            selectedPlatformId = platform.id
                            dropdownExpanded = false
                        }
                    )
                }
            }
        }

        Text(
            selectedPlatform.note,
            modifier = Modifier.padding(horizontal = 3.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (selectedPlatform.nativeBiliApi) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                BiliQrLoginScreen(
                    onBack = onBack,
                    onLogin = onLogin,
                    service = service,
                    embedded = true
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    SegmentedButton(
                        selected = !desktopMode,
                        onClick = { desktopMode = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        label = { Text("移动") }
                    )
                    SegmentedButton(
                        selected = desktopMode,
                        onClick = { desktopMode = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        label = { Text("桌面") }
                    )
                }
                IconButton(
                    onClick = {
                        pageLoading = true
                        pageProgress = 0
                        pageStatus = "正在刷新官方登录页…"
                        webView?.reload()
                    }
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "刷新登录页")
                }
                IconButton(
                    onClick = {
                        val opened = openOfficialQrClient(
                            context = context,
                            url = selectedPlatform.loginUrl,
                            packages = selectedPlatform.clientPackages
                        )
                        if (!opened) {
                            android.widget.Toast.makeText(
                                context,
                                "未检测到" + selectedPlatform.name + "客户端；请直接在下方网页扫码",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "在官方客户端打开")
                }
            }

            Surface(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (pageLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                Icons.Outlined.Security,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            pageStatus,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (pageLoading) {
                        LinearProgressIndicator(
                            progress = { (pageProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(3.dp)
                        )
                    }
                    key(selectedPlatformId, desktopMode) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    webView = this
                                    settings.apply {
                                        javaScriptEnabled = true
                                        javaScriptCanOpenWindowsAutomatically = true
                                        domStorageEnabled = true
                                        databaseEnabled = true
                                        allowFileAccess = false
                                        allowContentAccess = false
                                        if (desktopMode) {
                                            userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                                            useWideViewPort = true
                                            loadWithOverviewMode = false
                                            textZoom = 100
                                            builtInZoomControls = true
                                            displayZoomControls = false
                                        } else {
                                            userAgentString = WebSettings.getDefaultUserAgent(context)
                                            useWideViewPort = false
                                            loadWithOverviewMode = false
                                        }
                                    }
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            pageProgress = newProgress
                                            pageLoading = newProgress < 100
                                        }
                                    }
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageStarted(
                                            view: WebView?,
                                            url: String?,
                                            favicon: android.graphics.Bitmap?
                                        ) {
                                            super.onPageStarted(view, url, favicon)
                                            pageLoading = true
                                            pageProgress = 0
                                            pageStatus = "正在加载官方登录页…"
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            pageLoading = false
                                            pageProgress = 100
                                            pageStatus = view?.title?.takeIf { it.isNotBlank() }
                                                ?.let { "已加载：" + it }
                                                ?: "官方页面已加载，请扫码并在手机端确认"
                                            CookieManager.getInstance().flush()
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: android.webkit.WebResourceRequest?,
                                            failure: android.webkit.WebResourceError?
                                        ) {
                                            super.onReceivedError(view, request, failure)
                                            if (request?.isForMainFrame == true) {
                                                pageLoading = false
                                                pageStatus = "页面加载失败：" + (failure?.description ?: "网络错误")
                                            }
                                        }
                                    }
                                    loadUrl(selectedPlatform.loginUrl)
                                }
                            },
                            update = { view -> webView = view },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                }
            }

            saveMessage?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (saveMessageIsError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
            Button(
                onClick = {
                    scope.launch {
                        isSaving = true
                        saveMessage = null
                        saveMessageIsError = false
                        runCatching {
                            CookieManager.getInstance().flush()
                            val netscape = withContext(Dispatchers.IO) {
                                buildCookieHeaderNetscape(selectedPlatform)
                            }
                            withContext(Dispatchers.IO) {
                                profileStore.saveProfile(
                                    name = selectedPlatform.name + " 扫码登录",
                                    sourceUrl = selectedPlatform.cookieUrl,
                                    cookieText = netscape,
                                    enabled = true
                                )
                            }
                        }.onSuccess {
                            onCookieProfilesChange(profileStore.listProfiles())
                            saveMessage = "已保存 " + selectedPlatform.name + " Cookie。"
                        }.onFailure { failure ->
                            saveMessage = failure.message ?: "尚未读取到登录 Cookie，请先完成扫码授权。"
                            saveMessageIsError = true
                        }
                        isSaving = false
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
            ) {
                Text(if (isSaving) "正在保存…" else "保存登录 Cookie")
            }
        }
    }
}

private fun qrPlatformIcon(platformId: String): androidx.compose.ui.graphics.vector.ImageVector =
    when (platformId) {
        "douyin", "kuaishou" -> Icons.Outlined.MusicNote
        "weibo" -> Icons.Outlined.Public
        else -> Icons.Outlined.VideoLibrary
    }

private fun buildCookieHeaderNetscape(platform: QrLoginPlatform): String {
    val manager = CookieManager.getInstance()
    val hosts = linkedSetOf(platform.cookieUrl)
    val baseDomain = platform.cookieDomain.trimStart('.')
    hosts += "https://www." + baseDomain + "/"
    hosts += "https://passport." + baseDomain + "/"
    val cookies = LinkedHashMap<Triple<String, String, String>, NetscapeCookie>()
    hosts.forEach { url ->
        val header = manager.getCookie(url).orEmpty()
        header.split(';').forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val name = pair.substring(0, idx).trim()
                val value = pair.substring(idx + 1).trim()
                if (name.isNotBlank() && value.isNotBlank()) {
                    val cookie = NetscapeCookie(
                        domain = platform.cookieDomain,
                        includeSubdomains = true,
                        path = "/",
                        secure = true,
                        expiresEpochSeconds = 0L,
                        name = name,
                        value = value
                    )
                    cookies[Triple(cookie.domain, cookie.path, cookie.name)] = cookie
                }
            }
        }
    }
    require(cookies.isNotEmpty()) { "暂未读取到 " + platform.name + " 的 Cookie，请先在页面内完成扫码登录。" }
    return NetscapeCookieCodec.serialize(cookies.values.toList())
}
