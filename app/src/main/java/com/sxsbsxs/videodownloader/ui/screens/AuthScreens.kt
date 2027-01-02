package com.sxsbsxs.videodownloader.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebSettings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.sxsbsxs.videodownloader.security.BiliQrChallenge
import com.sxsbsxs.videodownloader.security.BiliQrLoginService
import com.sxsbsxs.videodownloader.security.BiliQrState
import com.sxsbsxs.videodownloader.security.YoutubeWebViewCookieExporter
import com.sxsbsxs.videodownloader.ui.components.PrimaryButton
import com.sxsbsxs.videodownloader.ui.components.SecondaryButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun BiliQrLoginScreen(
    onBack: () -> Unit,
    onLogin: (String) -> Unit,
    service: BiliQrLoginService,
    embedded: Boolean = false
) {
    var reload by remember { mutableIntStateOf(0) }
    var challenge by remember { mutableStateOf<BiliQrChallenge?>(null) }
    var status by remember { mutableStateOf("正在申请二维码…") }
    var expired by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(180) }
    var automaticRefreshCount by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var stepsExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(reload) {
        challenge = null
        qrBitmap = null
        expired = false
        remainingSeconds = 180
        error = null
        status = "正在申请二维码…"
        try {
            val next = withContext(Dispatchers.IO) { service.generate() }
            challenge = next
            status = "请使用官方手机客户端扫描二维码。"
            repeat(90) { attempt ->
                delay(2_000)
                remainingSeconds = (180 - (attempt + 1) * 2).coerceAtLeast(0)
                val result = try {
                    withContext(Dispatchers.IO) { service.poll(next) }
                } catch (failure: Exception) {
                    if (failure is CancellationException) throw failure
                    status = "网络暂时异常，正在继续检查登录状态…"
                    return@repeat
                }
                status = result.message
                when (result.state) {
                    BiliQrState.WAITING -> Unit
                    BiliQrState.SCANNED -> status = "已扫码，请在手机上确认登录。"
                    BiliQrState.EXPIRED -> {
                        if (automaticRefreshCount < 1) {
                            automaticRefreshCount++
                            reload++
                        } else {
                            expired = true
                            status = "二维码已过期，请重新生成。"
                        }
                        return@LaunchedEffect
                    }
                    BiliQrState.SUCCESS -> {
                        onLogin(requireNotNull(result.cookie))
                        return@LaunchedEffect
                    }
                }
            }
            if (automaticRefreshCount < 1) {
                automaticRefreshCount++
                status = "二维码等待超时，正在自动刷新…"
                reload++
            } else {
                expired = true
                status = "二维码等待超时，请手动重新生成。"
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.message ?: "扫码授权失败"
            expired = true
        }
    }

    LaunchedEffect(challenge) {
        qrBitmap = null
        val value = challenge?.url ?: return@LaunchedEffect
        qrBitmap = withContext(Dispatchers.Default) {
            runCatching {
                val size = 420
                val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, size, size)
                val pixels = IntArray(size * size)
                for (y in 0 until size) {
                    val row = y * size
                    for (x in 0 until size) {
                        pixels[row + x] = if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE
                    }
                }
                Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
            }.getOrNull()
        }
    }

    Column(
        modifier = (if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
            .padding(horizontal = if (embedded) 0.dp else 20.dp, vertical = if (embedded) 4.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!embedded) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("扫码登录", style = MaterialTheme.typography.titleLarge)
                    Text("使用官方手机客户端确认授权",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Surface(
                    modifier = Modifier.size(if (embedded) 216.dp else 232.dp),
                    shape = MaterialTheme.shapes.large,
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap!!.asImageBitmap(),
                            contentDescription = "授权二维码",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(10.dp)
                        )
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                Text(
                    status,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                if (!expired && challenge != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Security,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (remainingSeconds <= 30) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "剩余 " + (remainingSeconds / 60) + ":" +
                                (remainingSeconds % 60).toString().padStart(2, '0'),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (remainingSeconds <= 30) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (challenge != null) {
                    TextButton(
                        onClick = {
                            val opened = openBilibiliQrClient(context, challenge!!.url)
                            if (!opened) {
                                android.widget.Toast.makeText(
                                    context,
                                    "未检测到哔哩哔哩客户端，请安装后重试，或使用另一台设备扫码",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("在本机打开登录确认")
                    }
                }
            }
        }

        TextButton(
            onClick = { stepsExpanded = !stepsExpanded },
            modifier = Modifier.align(Alignment.Start),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(if (stepsExpanded) "收起登录步骤" else "查看登录步骤")
        }
        if (stepsExpanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(
                    "打开手机客户端并进入扫一扫",
                    "扫描上方二维码，在手机端确认授权",
                    "授权成功后凭证会加密保存在本机"
                ).forEachIndexed { index, label ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Surface(
                            Modifier.size(23.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text((index + 1).toString(), style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("取消") }
            if (expired) {
                Spacer(Modifier.width(8.dp))
                Button(onClick = { automaticRefreshCount = 0; reload++ }) { Text("重新生成") }
            }
        }
    }
}

/** Opens an official client's login/scan page without ever falling back to a browser. */
/** Opens an official client's login/scan page without ever falling back to a browser. */
internal fun openOfficialQrClient(
    context: android.content.Context,
    url: String,
    packages: List<String>
): Boolean {
    packages.forEach { packageName ->
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).apply {
            setPackage(packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
            return true
        } catch (_: android.content.ActivityNotFoundException) {
            // Try the next installed official client variant.
        } catch (_: SecurityException) {
            // Package visibility must not turn this into a browser fallback.
        }
    }
    return false
}

internal fun openBilibiliQrClient(context: android.content.Context, url: String): Boolean =
    openOfficialQrClient(
        context = context,
        url = url,
        packages = listOf(
            "tv.danmaku.bili",          // 哔哩哔哩
            "com.bilibili.app.blue",    // 概念版
            "com.bilibili.app.in",      // 国际版
            "tv.danmaku.bilibilihd"     // HD
        )
    )

@Composable
fun YoutubeCookieLoginScreen(
    onBack: () -> Unit,
    initialProfile: com.sxsbsxs.videodownloader.security.YoutubeCookieProfileSummary? = null,
    onSave: (profileName: String, sourceUrl: String, cookieText: String, profileId: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var incognitoMode by remember { mutableStateOf(false) }
    var profileName by remember(initialProfile?.id) { mutableStateOf(initialProfile?.name ?: "主账号") }
    var sourceUrl by remember(initialProfile?.id) {
        mutableStateOf(initialProfile?.sourceUrl ?: "https://www.youtube.com/")
    }
    var pageStatus by remember { mutableStateOf("请在网页中完成登录。") }
    var saveError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var pendingCookieSave by remember { mutableStateOf(false) }
    var desktopMode by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pageLoading by remember { mutableStateOf(true) }
    var pageProgress by remember { mutableIntStateOf(0) }
    var loadedUrl by remember(initialProfile?.id) {
        mutableStateOf(initialProfile?.sourceUrl ?: "https://www.youtube.com/")
    }

    val incognitoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val cookieText = result.data?.getStringExtra(YoutubeIncognitoCookieActivity.EXTRA_COOKIE_TEXT)
        if (result.resultCode == Activity.RESULT_OK && !cookieText.isNullOrBlank()) {
            onSave(profileName.trim(), sourceUrl.trim(), cookieText, initialProfile?.id)
        } else {
            result.data?.getStringExtra(YoutubeIncognitoCookieActivity.EXTRA_ERROR)?.let { saveError = it }
        }
    }

    fun saveCurrentCookies() {
        scope.launch {
            isSaving = true
            saveError = null
            runCatching {
                CookieManager.getInstance().flush()
                withContext(Dispatchers.IO) {
                    YoutubeWebViewCookieExporter.export(
                        context = context,
                        url = sourceUrl,
                        manager = CookieManager.getInstance()
                    )
                }
            }.onSuccess { cookieText ->
                onSave(profileName.trim(), sourceUrl.trim(), cookieText, initialProfile?.id)
            }.onFailure { failure ->
                saveError = failure.message ?: "读取网页登录 Cookie 失败。"
            }
            isSaving = false
        }
    }

    fun openSourceUrl() {
        val normalized = runCatching {
            YoutubeWebViewCookieExporter.normalizeTargetUrl(sourceUrl).toString()
        }.getOrElse {
            saveError = it.message ?: "网址无效，请输入完整网址或域名。"
            return
        }
        sourceUrl = normalized
        loadedUrl = normalized
        saveError = null
        pageLoading = true
        pageProgress = 0
        pageStatus = "正在打开输入的网站…"
        val browser = webView
        if (browser != null) browser.post { browser.loadUrl(normalized) }
    }

    fun updateDesktopMode(enabled: Boolean) {
        desktopMode = enabled
        webView?.let { browser ->
            browser.settings.apply {
                userAgentString = if (enabled) {
                    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                } else {
                    WebSettings.getDefaultUserAgent(context)
                }
                useWideViewPort = enabled
                // Keep desktop text at normal CSS size in portrait instead of shrinking
                // the entire desktop canvas to the phone width.
                loadWithOverviewMode = false
                textZoom = 100
                builtInZoomControls = enabled
                displayZoomControls = false
            }
            browser.reload()
        }
    }

    fun launchIncognito() {
        runCatching {
            val normalized = YoutubeWebViewCookieExporter.normalizeTargetUrl(sourceUrl)
            val intent = Intent(context, YoutubeIncognitoCookieActivity::class.java)
                .putExtra(YoutubeIncognitoCookieActivity.EXTRA_URL, normalized.toString())
                .putExtra(YoutubeIncognitoCookieActivity.EXTRA_DESKTOP, desktopMode)
            incognitoLauncher.launch(intent)
        }.onFailure { saveError = it.message ?: "无法启动无痕网页登录。" }
    }

    LaunchedEffect(incognitoMode) {
        if (incognitoMode) {
            webView?.stopLoading()
            webView?.destroy()
            webView = null
            pageLoading = false
            pageStatus = "无痕会话已准备就绪。"
        } else {
            pageLoading = true
            pageStatus = "正在打开登录页面…"
        }
    }

    BackHandler(enabled = webView?.canGoBack() == true) {
        webView?.goBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
            webView = null
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
            }
            Text(
                if (initialProfile == null) "网页登录" else "更新 Cookie 配置",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    if (incognitoMode) {
                        pageStatus = "请先退出无痕模式，再刷新普通网页登录页面。"
                    } else {
                        pageLoading = true
                        pageStatus = "正在刷新网页…"
                        webView?.reload()
                    }
                },
                enabled = !incognitoMode
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "刷新网页")
            }
        }

        OutlinedTextField(
            value = profileName,
            onValueChange = { profileName = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("配置名称") },
            singleLine = true
        )

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = sourceUrl,
                onValueChange = { sourceUrl = it; saveError = null },
                modifier = Modifier.weight(1f),
                label = { Text("网站地址") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { openSourceUrl() })
            )
            IconButton(onClick = { openSourceUrl() }) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "打开网址")
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                SegmentedButton(
                    selected = !desktopMode,
                    onClick = { if (desktopMode) updateDesktopMode(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    label = { Text("移动") }
                )
                SegmentedButton(
                    selected = desktopMode,
                    onClick = { if (!desktopMode) updateDesktopMode(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    label = { Text("桌面") }
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().heightIn(min = 42.dp).padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("无痕登录", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "独立 WebView 会话，不读取普通浏览器 Cookie",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = incognitoMode,
                enabled = android.os.Build.VERSION.SDK_INT >= 28,
                onCheckedChange = { incognitoMode = it; saveError = null }
            )
        }

        Text(
            pageStatus,
            style = MaterialTheme.typography.labelSmall,
            color = if (saveError != null) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            if (!incognitoMode) {
                Column(Modifier.fillMaxSize()) {
                    if (pageLoading) {
                        LinearProgressIndicator(
                            progress = { (pageProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(3.dp)
                        )
                    }
                    AndroidView(
                        factory = { viewContext ->
                            WebView(viewContext).apply {
                                webView = this
                                settings.apply {
                                    javaScriptEnabled = true
                                    javaScriptCanOpenWindowsAutomatically = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    setGeolocationEnabled(true)
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    if (android.os.Build.VERSION.SDK_INT >= 26) safeBrowsingEnabled = true
                                    userAgentString = if (desktopMode) {
                                        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                                    } else {
                                        WebSettings.getDefaultUserAgent(context)
                                    }
                                    useWideViewPort = desktopMode
                                    loadWithOverviewMode = false
                                    textZoom = 100
                                    builtInZoomControls = desktopMode
                                    displayZoomControls = false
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
                                        pageStatus = "正在加载网页…"
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        loadedUrl = url ?: loadedUrl
                                        pageLoading = false
                                        pageProgress = 100
                                        pageStatus = view?.title?.takeIf { it.isNotBlank() }
                                            ?.let { "已加载：" + it } ?: "网页已加载，完成登录后可保存 Cookie。"
                                        CookieManager.getInstance().flush()
                                        if (
                                            pendingCookieSave &&
                                            url?.contains("youtube.com/robots.txt", ignoreCase = true) == true
                                        ) {
                                            pendingCookieSave = false
                                            saveCurrentCookies()
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: android.webkit.WebResourceRequest?,
                                        failure: android.webkit.WebResourceError?
                                    ) {
                                        super.onReceivedError(view, request, failure)
                                        if (request?.isForMainFrame == true) {
                                            pageLoading = false
                                            pageStatus = "网页加载失败：" + (failure?.description ?: "网络错误")
                                        }
                                    }
                                }
                                loadUrl(loadedUrl)
                            }
                        },
                        update = { view -> webView = view },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Outlined.Security,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("独立无痕登录", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "登录页面将在独立进程和 Cookie 数据目录中打开。普通 WebView 的登录状态不会被读取或修改。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { launchIncognito() }, modifier = Modifier.padding(top = 12.dp)) {
                        Text("打开无痕登录")
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            saveError?.let {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onBack) { Text("取消") }
            Button(
                enabled = !isSaving && profileName.isNotBlank(),
                onClick = {
                    if (incognitoMode) {
                        launchIncognito()
                    } else {
                        runCatching { YoutubeWebViewCookieExporter.normalizeTargetUrl(sourceUrl) }
                            .onSuccess { normalized ->
                                if (normalized.host.endsWith("youtube.com", ignoreCase = true) &&
                                    !loadedUrl.contains("robots.txt", ignoreCase = true)
                                ) {
                                    pendingCookieSave = true
                                    pageStatus = "正在刷新网页登录会话…"
                                    pageLoading = true
                                    webView?.loadUrl("https://www.youtube.com/robots.txt")
                                } else {
                                    saveCurrentCookies()
                                }
                            }
                            .onFailure { saveError = it.message ?: "网址无效。" }
                    }
                }
            ) {
                Text(
                    if (isSaving) "正在读取…" else if (incognitoMode) "开始无痕登录并保存 Cookie"
                    else "保存 Cookie 配置"
                )
            }
        }
    }
}

@Composable
fun YoutubeCookieProfilesScreen(
    profiles: List<com.sxsbsxs.videodownloader.security.YoutubeCookieProfileSummary>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onImport: () -> Unit,
    onImportClipboard: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onCopy: (String) -> Unit,
    onExport: (String) -> Unit,
    onEdit: (com.sxsbsxs.videodownloader.security.YoutubeCookieProfileSummary) -> Unit = {},
    onExportAllClipboard: () -> Unit = {},
    onExportAllFile: () -> Unit = {},
    cookiesEnabled: Boolean = true,
    onCookiesEnabledChange: (Boolean) -> Unit = {},
    onDeleteAll: () -> Unit = {}
) {
    var pendingDeleteProfile by remember {
        mutableStateOf<com.sxsbsxs.videodownloader.security.YoutubeCookieProfileSummary?>(null)
    }
    var expandedProfileId by remember { mutableStateOf<String?>(null) }
    var expandedManageMenu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Cookie 管理", style = MaterialTheme.typography.titleLarge)
                Text(
                    profiles.size.toString() + " 个配置 · " + profiles.count { it.enabled } + " 个启用",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (profiles.isNotEmpty()) {
                Box {
                    IconButton(onClick = { expandedManageMenu = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Cookie 管理菜单")
                    }
                    DropdownMenu(
                        expanded = expandedManageMenu,
                        onDismissRequest = { expandedManageMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("导出全部到剪贴板") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                            onClick = { expandedManageMenu = false; onExportAllClipboard() }
                        )
                        DropdownMenuItem(
                            text = { Text("导出全部为文件") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
                            onClick = { expandedManageMenu = false; onExportAllFile() }
                        )
                        DropdownMenuItem(
                            text = { Text("删除全部配置") },
                            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                            onClick = { expandedManageMenu = false; onDeleteAll() }
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("使用 Cookie", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "关闭后，解析和下载均不注入已保存的登录凭证。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = cookiesEnabled, onCheckedChange = onCookiesEnabledChange)
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onAdd,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("网页登录") }
            OutlinedButton(
                onClick = onImport,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) { Text("导入文件") }
        }
        TextButton(
            onClick = onImportClipboard,
            modifier = Modifier.align(Alignment.Start).padding(start = 12.dp)
        ) {
            Icon(Icons.Outlined.ContentCopy, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("从剪贴板导入")
        }
        Text(
            "启用的配置会用于媒体解析和下载。登录凭证仅保存在本机的加密存储中。",
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (profiles.isEmpty()) {
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text("尚无登录配置", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "登录后保存配置，或导入已有的 Cookie 文件。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onAdd) { Text("开始网页登录") }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(profiles, key = { it.id }) { profile ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        profile.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        profile.sourceUrl.substringAfter("://").substringBefore("/"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = profile.enabled,
                                    onCheckedChange = { onToggle(profile.id, it) }
                                )
                                Box {
                                    IconButton(onClick = { expandedProfileId = profile.id }) {
                                        Icon(Icons.Outlined.MoreVert, contentDescription = "更多操作")
                                    }
                                    DropdownMenu(
                                        expanded = expandedProfileId == profile.id,
                                        onDismissRequest = { expandedProfileId = null }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("编辑配置") },
                                            onClick = {
                                                expandedProfileId = null
                                                onEdit(profile)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("复制 Cookie") },
                                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                            onClick = {
                                                expandedProfileId = null
                                                onCopy(profile.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("导出文件") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
                                            onClick = {
                                                expandedProfileId = null
                                                onExport(profile.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("删除配置") },
                                            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                            onClick = {
                                                expandedProfileId = null
                                                pendingDeleteProfile = profile
                                            }
                                        )
                                    }
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    profile.cookieCount.toString() + " 条 Cookie",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    if (profile.enabled) "用于下载" else "已停用",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (profile.enabled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProfile = null },
            title = { Text("删除登录配置？") },
            text = { Text("将永久删除“" + profile.name + "”中的登录凭证。此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteProfile = null
                    onDelete(profile.id)
                }) {
                    Text("确认删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProfile = null }) { Text("取消") }
            }
        )
    }
}
