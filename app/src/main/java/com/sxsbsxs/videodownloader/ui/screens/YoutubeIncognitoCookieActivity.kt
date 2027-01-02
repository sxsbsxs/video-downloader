package com.sxsbsxs.videodownloader.ui.screens

import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sxsbsxs.videodownloader.security.YoutubeWebViewCookieExporter
import com.sxsbsxs.videodownloader.ui.theme.AppThemeMode
import com.sxsbsxs.videodownloader.ui.theme.BiliAndYtTheme

/**
 * YouTube's private login browser. The manifest runs this Activity in
 * :incognito_process; on Android P+ it also receives its own Chromium data dir.
 * Never call removeAllCookies from the main app process.
 */
class YoutubeIncognitoCookieActivity : ComponentActivity() {
    private var browser: WebView? = null
    private var pendingSave = false
    private var targetUrl: String = "https://www.youtube.com/"
    private var desktop by mutableStateOf(false)
    private var pageProgress by mutableStateOf(0)
    private var statusText by mutableStateOf("正在启动独立登录环境…")
    private var saveEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WebView.setDataDirectorySuffix(COOKIE_WEBVIEW_SUFFIX)
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        targetUrl = intent.getStringExtra(EXTRA_URL) ?: "https://www.youtube.com/"
        desktop = intent.getBooleanExtra(EXTRA_DESKTOP, false)

        setContent {
            BiliAndYtTheme(mode = AppThemeMode.SYSTEM) {
                IncognitoLoginScreen(
                    status = statusText,
                    saveEnabled = saveEnabled,
                    desktopMode = desktop,
                    pageProgress = pageProgress,
                    onClose = { setResult(RESULT_CANCELED); finish() },
                    onSave = ::refreshAndExport,
                    onRefresh = ::refreshPage,
                    onDesktopModeChange = ::setDesktopMode,
                    onBrowserCreated = { view ->
                        browser = view
                        configureBrowser(view)
                    },
                    onBrowserReleased = { view ->
                        if (browser === view) {
                            browser = null
                            destroyBrowser(view)
                        }
                    }
                )
            }
        }
    }

    private fun configureBrowser(view: WebView) {
        val manager = CookieManager.getInstance()
        manager.setAcceptCookie(true)
        view.apply {
            settings.javaScriptEnabled = true
            settings.javaScriptCanOpenWindowsAutomatically = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            settings.setGeolocationEnabled(false)
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            if (Build.VERSION.SDK_INT >= 26) settings.safeBrowsingEnabled = true
            applyDisplayMode(this)
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    pageProgress = newProgress.coerceIn(0, 100)
                    super.onProgressChanged(view, newProgress)
                }
            }
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    pageProgress = 0
                    saveEnabled = false
                    statusText = "正在加载网页登录页面…"
                    super.onPageStarted(view, url, favicon)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    pageProgress = 100
                    manager.flush()
                    statusText = if (url?.contains("robots.txt", true) == true) {
                        "会话刷新完成，正在读取 Cookie…"
                    } else {
                        view?.title?.takeIf(String::isNotBlank)?.let { "已加载：$it。请完成登录。" }
                            ?: "网页已加载。请完成登录后保存。"
                    }
                    saveEnabled = true
                    if (pendingSave && url?.contains("youtube.com/robots.txt", true) == true) {
                        pendingSave = false
                        exportCookies()
                    }
                }

                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    return request?.url?.scheme?.let { it != "http" && it != "https" } ?: false
                }
            }
        }
        manager.setAcceptThirdPartyCookies(view, true)
        // This process has a separate WebView data directory. Clear only that
        // directory's session, never the ordinary app's login state.
        manager.removeAllCookies {
            WebStorage.getInstance().deleteAllData()
            view.clearHistory()
            view.clearCache(true)
            view.clearFormData()
            view.post { view.loadUrl(targetUrl) }
        }
    }

    private fun applyDisplayMode(view: WebView) {
        view.settings.apply {
            if (desktop) {
                userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                useWideViewPort = true
                loadWithOverviewMode = true
            } else {
                userAgentString = WebSettings.getDefaultUserAgent(this@YoutubeIncognitoCookieActivity)
                useWideViewPort = false
                loadWithOverviewMode = false
            }
        }
    }

    private fun setDesktopMode(enabled: Boolean) {
        if (desktop == enabled) return
        desktop = enabled
        pageProgress = 0
        saveEnabled = false
        statusText = if (enabled) "正在切换到桌面版网页登录…" else "正在切换到移动版网页登录…"
        browser?.let { view ->
            applyDisplayMode(view)
            view.reload()
        }
    }

    private fun refreshPage() {
        pageProgress = 0
        saveEnabled = false
        statusText = "正在刷新网页登录页面…"
        browser?.reload()
    }

    private fun refreshAndExport() {
        val targetHost = runCatching { java.net.URI(targetUrl).host.orEmpty() }.getOrDefault("")
        if (!YoutubeWebViewCookieExporter.isYoutubeLoginTarget(targetHost)) {
            pendingSave = false
            exportCookies()
            return
        }
        pendingSave = true
        saveEnabled = false
        statusText = "正在刷新网页登录会话…"
        browser?.loadUrl("https://www.youtube.com/robots.txt")
    }

    private fun exportCookies() {
        saveEnabled = false
        runCatching {
            CookieManager.getInstance().flush()
            YoutubeWebViewCookieExporter.export(
                context = this,
                url = targetUrl,
                manager = CookieManager.getInstance(),
                dataDirectorySuffix = COOKIE_WEBVIEW_SUFFIX
            )
        }.onSuccess { cookieText ->
            setResult(RESULT_OK, intent.putExtra(EXTRA_COOKIE_TEXT, cookieText))
            finish()
        }.onFailure { error ->
            statusText = error.message ?: "没有读取到有效登录 Cookie，请确认已登录后重试。"
            saveEnabled = true
        }
    }

    private fun destroyBrowser(view: WebView) {
        view.stopLoading()
        view.webChromeClient = null
        view.webViewClient = WebViewClient()
        view.destroy()
    }

    override fun onDestroy() {
        browser?.let {
            browser = null
            destroyBrowser(it)
        }
        super.onDestroy()
    }

    companion object {
        const val COOKIE_WEBVIEW_SUFFIX = "youtube_cookie_incognito"
        const val EXTRA_URL = "youtube_incognito_url"
        const val EXTRA_DESKTOP = "youtube_incognito_desktop"
        const val EXTRA_COOKIE_TEXT = "youtube_incognito_cookie_text"
        const val EXTRA_ERROR = "youtube_incognito_error"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IncognitoLoginScreen(
    status: String,
    saveEnabled: Boolean,
    desktopMode: Boolean,
    pageProgress: Int,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onRefresh: () -> Unit,
    onDesktopModeChange: (Boolean) -> Unit,
    onBrowserCreated: (WebView) -> Unit,
    onBrowserReleased: (WebView) -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "关闭无痕登录")
                }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text("无痕网页登录", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "独立进程与 Cookie 存储，不影响主应用登录状态",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                    SegmentedButton(
                        selected = !desktopMode,
                        onClick = { onDesktopModeChange(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        label = { Text("移动") }
                    )
                    SegmentedButton(
                        selected = desktopMode,
                        onClick = { onDesktopModeChange(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        label = { Text("桌面") }
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "刷新登录页面")
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pageProgress < 100) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                }
                Text(
                    status,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            if (pageProgress < 100) {
                LinearProgressIndicator(
                    progress = { pageProgress.coerceIn(0, 100) / 100f },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(3.dp)
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                AndroidView(
                    factory = { context ->
                        WebView(context).also(onBrowserCreated)
                    },
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                    onRelease = onBrowserReleased
                )
            }
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Button(
                        onClick = onSave,
                        enabled = saveEnabled,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (saveEnabled) "完成登录并保存 Cookie" else "等待页面加载…")
                    }
                }
            }
        }
    }
}
