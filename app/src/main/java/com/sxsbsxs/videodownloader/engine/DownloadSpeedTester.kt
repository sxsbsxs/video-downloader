package com.sxsbsxs.videodownloader.engine

import kotlinx.coroutines.flow.first
import java.util.UUID
import com.sxsbsxs.videodownloader.security.YoutubeCookieProfileStore
import com.sxsbsxs.videodownloader.security.NetscapeCookieCodec
import com.sxsbsxs.videodownloader.security.CookieAccount
import com.sxsbsxs.videodownloader.engine.ytdlp.YtdlpPoTokenServer
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpPythonOptions
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpProbeOptions
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpPluginInstaller
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpJavaScriptRuntime
import com.sxsbsxs.videodownloader.data.settings.AppSettingsStore
import android.content.Context
import android.system.Os
import com.chaquo.python.Python
import com.sxsbsxs.videodownloader.engine.bilibili.BiliDownloadEngine
import com.sxsbsxs.videodownloader.engine.ytdlp.GoDownloaderRuntime
import com.sxsbsxs.videodownloader.security.CookieVault
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class SpeedTestTarget(
    val streamUrls: List<String>,
    val headers: Map<String, String>,
    val label: String,
    val proxy: String = "",
    val audioUrl: String? = null
)

data class SpeedTestRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val bytesPerSecond: Long,
    val action: String,
    val error: String? = null
)

/**
 * 真机逐项测速：B站复用原生引擎解析出的 DASH 视频流（含备用 CDN），
 * 其他站点用 yt-dlp 提取当前格式的直链与请求头，再分别用 OkHttp、打包的 aria2c、
 * 打包的 Go 下载器 gdl 在真实链路上跑固定时间窗口测吞吐。
 */
class DownloadSpeedTester(context: Context) {
    private val appContext = context.applicationContext
    private val httpClient = OkHttpClient.Builder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 32
            maxRequestsPerHost = 16
        })
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /** 当前测速使用的代理（与 yt-dlp 解析同源），非空时 HTTP 测速与并发扫描全部走该代理。 */
    @Volatile
    var activeProxyUrl: String? = null

    private val proxyClientLock = Any()
    private var cachedProxyKey: String = ""
    private var cachedHttpClient: OkHttpClient = httpClient
    private var cachedScanClient: OkHttpClient = httpClient

    private fun proxiedClients(): Pair<OkHttpClient, OkHttpClient> {
        val raw = activeProxyUrl?.trim().orEmpty()
        if (raw.isEmpty()) return httpClient to scanHttpClient
        synchronized(proxyClientLock) {
            if (cachedProxyKey == raw) return cachedHttpClient to cachedScanClient
            val pair = runCatching {
                val normalized = if (raw.contains("://")) raw else "http://$raw"
                val uri = java.net.URI(normalized)
                val host = uri.host ?: return@runCatching null
                val port = if (uri.port > 0) uri.port else (if (uri.scheme.startsWith("socks", true)) 1080 else 8080)
                val type = if (uri.scheme.startsWith("socks", true)) java.net.Proxy.Type.SOCKS else java.net.Proxy.Type.HTTP
                val proxy = java.net.Proxy(type, java.net.InetSocketAddress(host, port))
                val base = httpClient.newBuilder().proxy(proxy).build()
                val scan = scanHttpClient.newBuilder().proxy(proxy).build()
                Pair(base, scan)
            }.getOrNull()
            cachedHttpClient = pair?.first ?: httpClient
            cachedScanClient = pair?.second ?: scanHttpClient
            cachedProxyKey = raw
            return cachedHttpClient to cachedScanClient
        }
    }

    /** 并发扫描专用客户端：不设 maxRequests/maxRequestsPerHost 队列上限，避免高并发档位被静默压到 16 连接。 */
    private val scanHttpClient = httpClient.newBuilder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 1024
            maxRequestsPerHost = 1024
        })
        // 与内置测速共享同一连接池：复用已验证可用、已预热的 CDN 边缘连接，避免另开冷连被分派到拥塞边缘节点
        .connectionPool(httpClient.connectionPool)
        // 读超时必须小于外层无首字节兜底时间，让 OkHttp 超时异常先抛出并记录真实原因，不再静默空等 12 秒
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private data class RangeProbeInfo(
        val totalLength: Long,
        val supportsRange: Boolean
    )

    private val probeLock = Any()
    private var cachedProbeKey: String? = null
    private var cachedProbeInfo = RangeProbeInfo(-1L, false)

    private fun requestSignature(url: String, headers: Map<String, String>): String =
        url + "\n" + headers.entries
            .filter { it.value.isNotBlank() }
            .sortedBy { it.key.lowercase() }
            .joinToString("\n") { it.key.lowercase() + ":" + it.value }

    /**
     * 用 Range: bytes=0-0 探测媒体总大小与是否支持分片并发。
     * 只有明确返回 206 且 Content-Range 带有效总大小时才认为支持 Range；
     * 200（忽略 Range）、416、异常等一律视为不支持，交给完整 GET Fallback。
     */
    private fun probeRangeSupport(url: String, headers: Map<String, String>): RangeProbeInfo {
        val key = requestSignature(url, headers)
        synchronized(probeLock) {
            if (cachedProbeKey == key) return cachedProbeInfo
        }
        val info = runCatching {
            val builder = Request.Builder().url(url).header("Range", "bytes=0-0")
            headers.forEach { (k, v) -> if (v.isNotBlank() && !k.equals("Range", true)) builder.header(k, v) }
            proxiedClients().second.newCall(builder.build()).execute().use { res ->
                val contentRange = res.header("Content-Range")
                val total = contentRange?.substringAfterLast('/', "")?.trim()?.toLongOrNull()
                if (res.code == 206 && contentRange != null && total != null && total > 1L) {
                    RangeProbeInfo(total, true)
                } else {
                    RangeProbeInfo(-1L, false)
                }
            }
        }.getOrDefault(RangeProbeInfo(-1L, false))
        synchronized(probeLock) {
            cachedProbeKey = key
            cachedProbeInfo = info
        }
        return info
    }

    suspend fun resolveTargetCached(
        sourceUrl: String,
        quality: String?,
        isBili: Boolean,
        forceRefresh: Boolean = false
    ): SpeedTestTarget {
        // 提取流与 quality 参数无关：key 只用链接和平台类型，保证下载页、首页解析弹窗、设置页测速共享同一份已解析媒体流地址
        val key = "$sourceUrl|$isBili"
        if (!forceRefresh) {
            getCachedTarget(key)?.let { return it }
        }
        val resolved = resolveTarget(sourceUrl, quality, isBili)
        putCachedTarget(key, resolved)
        return resolved
    }

    fun isMeteredNetwork(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        return runCatching { cm?.isActiveNetworkMetered ?: false }.getOrDefault(false)
    }

    /** 单次测速流量预算：移动/计费网络每项最多 8MB，Wi-Fi 不限量网络每项最多 24MB，拉满即停。 */
    fun budgetBytes(): Long = if (isMeteredNetwork()) 8L * 1024L * 1024L else 24L * 1024L * 1024L

    suspend fun resolveTarget(sourceUrl: String, quality: String?, isBili: Boolean, previewWithAudio: Boolean = false): SpeedTestTarget =
        withContext(Dispatchers.IO) {
            if (isBili) {
                val engine = BiliDownloadEngine(appContext, CookieVault(appContext))
                val (urls, headers, title) = engine.resolveForSpeedTest(sourceUrl, if (previewWithAudio) (quality?.ifBlank { "1080P" }) else quality)
                require(urls.isNotEmpty()) { "B站接口未返回可下载的视频流地址" }
                return@withContext SpeedTestTarget(
                    streamUrls = urls,
                    headers = headers,
                    label = title
                )
            }
            if (!Python.isStarted()) {
                val detail = com.sxsbsxs.videodownloader.BiliAndYtApplication.ytDlpInitializationError
                throw IllegalStateException(detail?.let { "yt-dlp 初始化失败：$it" } ?: "yt-dlp 运行时尚未就绪，请重启应用后再试。")
            }
            // 与主解析 YtDlpMetadataProbe 完全同源：同一套 Cookie、代理、extractor_args、JS 运行时与 PO Token。
            val settings = AppSettingsStore(appContext).youtubeSettings.first()
            val pluginDirectories = YtDlpPluginInstaller.install(appContext)
            val quickJsPath = if (YtDlpProbeOptions.isYoutubeUrl(sourceUrl)) {
                YtDlpJavaScriptRuntime.quickJsPath(appContext)
            } else {
                null
            }
            val options = YtDlpProbeOptions.build(
                settings = settings,
                pluginDirectories = pluginDirectories.map { it.absolutePath },
                url = sourceUrl,
                playlist = false,
                quickJsPath = quickJsPath
            )
            // 测速优先挑 1080P 以内较热门缓存的视频流，避免抽到十几 GB 冷 4K 流导致首字节超时失真
            options["format"] = if (previewWithAudio) "bv[height<=1080]+ba/b[height<=1080]/b/best" else "bv[height<=1080]/b/best"

            val cookieVault = CookieVault(appContext)
            val cookieProfiles = YoutubeCookieProfileStore(appContext)
            var cookieFile: File? = null
            val executor = Executors.newSingleThreadExecutor { r -> Thread(r, "speed-url-resolve").apply { isDaemon = true } }
            var poTokenLease: AutoCloseable? = null
            try {
                if (settings.useCookies) {
                    val cookieText = if (YtDlpProbeOptions.isYoutubeUrl(sourceUrl)) {
                        cookieProfiles.readEnabledCookieText() ?: cookieVault.read(CookieAccount.YOUTUBE)
                    } else {
                        cookieProfiles.readEnabledCookieTextForUrl(sourceUrl)
                    }
                    cookieText?.takeIf(String::isNotBlank)?.let { cookie ->
                        if (NetscapeCookieCodec.parse(cookie).isNotEmpty()) {
                            cookieFile = File(appContext.cacheDir, "speed-probe-" + UUID.randomUUID() + ".cookies.txt").apply {
                                writeText(cookie.trimEnd() + "\n", Charsets.UTF_8)
                                setReadable(false, false)
                                setReadable(true, true)
                            }
                            options["cookiefile"] = cookieFile!!.absolutePath
                        } else {
                            val headers = (options["http_headers"] as? Map<String, String>).orEmpty()
                            options["http_headers"] = headers + ("Cookie" to cookie)
                        }
                    }
                }
                val pyInstance = Python.getInstance()
                if (settings.autoPoTokenProvider && YtDlpProbeOptions.isYoutubeUrl(sourceUrl)) {
                    poTokenLease = runCatching { YtdlpPoTokenServer.acquire(appContext, pyInstance) }.getOrNull()
                }
                val pythonOptions = YtDlpPythonOptions.toPythonDict(pyInstance, options)
                val future = executor.submit<String> {
                    val module = pyInstance.getModule("types").callAttr("ModuleType", "biliandyt_speed_resolver")
                    pyInstance.getModule("sys").get("modules")!!.callAttr("__setitem__", "biliandyt_speed_resolver", module)
                    pyInstance.getModule("builtins").callAttr("exec", PYTHON_EXTRACT, module.get("__dict__"))
                    module.callAttr("extract", sourceUrl, pythonOptions).toString()
                }
                val json = try {
                    future.get(70, TimeUnit.SECONDS)
                } catch (timeout: java.util.concurrent.TimeoutException) {
                    future.cancel(true)
                    throw IllegalStateException("提取媒体直链超时（已带登录 Cookie 与代理配置），请检查网络后重试。")
                } catch (exec: java.util.concurrent.ExecutionException) {
                    throw IllegalStateException("提取媒体直链失败：${exec.cause?.message?.take(200) ?: "解析错误"}")
                }
                val obj = JSONObject(json)
                val streamUrl = obj.optString("url")
                if (streamUrl.isBlank()) {
                    throw IllegalStateException("没有拿到该链接的媒体直链，请手动填入视频文件直链进行测速。")
                }
                val headersObj = obj.optJSONObject("headers")
                val headers = mutableMapOf<String, String>()
                if (headersObj != null) {
                    val keys = headersObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        headers[k] = headersObj.optString(k)
                    }
                }
                val proxyStr = (options["proxy"] as? String)?.trim().orEmpty().ifBlank { settings.proxy?.trim().orEmpty() }
                val audioUrl = if (previewWithAudio) obj.optString("audio_url").trim().ifBlank { null } else null
                return@withContext SpeedTestTarget(streamUrls = listOf(streamUrl), headers = headers, label = "当前视频媒体流", proxy = proxyStr, audioUrl = audioUrl)
            } finally {
                runCatching { poTokenLease?.close() }
                cookieFile?.delete()
                executor.shutdownNow()
            }
        }

    /** 内置 OkHttp 直连测速：首字节后预热跳过建连握手，统计预热后的纯传输窗口；提前下完按实际结束时间算。 */
    suspend fun measureHttp(
        url: String,
        headers: Map<String, String>,
        durationMs: Long = 2000L,
        maxBytes: Long = budgetBytes(),
        warmupMs: Long = 500L
    ): Long = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> if (v.isNotBlank()) builder.header(k, v) }
        val call = proxiedClients().first.newCall(builder.build())
        coroutineScopeCancellable(call) {
            currentCoroutineContext().ensureActive()
            val response = call.execute()
            response.use { res ->
                if (!res.isSuccessful) throw IOException("HTTP ${res.code}")
                val body = res.body ?: throw IOException("响应体为空")
                body.byteStream().use { input ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    var firstByteNs = 0L
                    var sampleStartNs = 0L
                    var sampleBaseBytes = 0L
                    val windowNs = durationMs * 1_000_000L
                    val warmupNs = warmupMs * 1_000_000L

                    fun rateAt(endNs: Long): Long {
                        val baseNs = if (sampleStartNs > 0L) sampleStartNs else firstByteNs
                        val baseBytes = if (sampleStartNs > 0L) sampleBaseBytes else 0L
                        val delta = total - baseBytes
                        val ms = ((endNs - baseNs) / 1_000_000L).coerceAtLeast(1L)
                        return computeRate(delta, ms)
                    }

                    var result: Long? = null
                    loop@ while (true) {
                        val read = input.read(buf)
                        val now = System.nanoTime()
                        if (read <= 0) {
                            // EOF 提前下完：用实际结束时间 now 计算，绝不用完整窗口时长做分母。
                            if (total <= 0L) throw IOException("未读取到测速数据")
                            result = rateAt(now)
                            break@loop
                        }
                        if (firstByteNs == 0L) firstByteNs = now
                        total += read
                        if (sampleStartNs == 0L && now - firstByteNs >= warmupNs) {
                            sampleStartNs = now
                            sampleBaseBytes = total
                        }
                        val refNs = if (sampleStartNs > 0L) sampleStartNs else firstByteNs
                        if (now - refNs >= windowNs || total >= maxBytes) {
                            result = rateAt(now)
                            break@loop
                        }
                    }
                    result ?: throw IOException("未读取到测速数据")
                }
            }
        }
    }

    /** Aria2c 多连接测速：直接运行打包的 libaria2c.so，通过真实落盘块数计算吞吐。 */
    suspend fun measureAria2c(
        url: String,
        headers: Map<String, String>,
        connections: Int = 8,
        durationMs: Long = 4500L,
        maxBytes: Long = budgetBytes()
    ): Long {
        val binary = File(appContext.applicationInfo.nativeLibraryDir, "libaria2c.so")
        check(binary.isFile && binary.canExecute()) { "当前安装包未包含可执行的 aria2c" }
        val settings = runCatching { AppSettingsStore(appContext).youtubeSettings.first() }.getOrNull()
        val args = mutableListOf(
            binary.absolutePath,
            "--dir={DIR}",
            "--out=data.bin",
            "--allow-overwrite=true",
            "--auto-file-renaming=false",
            "--file-allocation=none",
            "-x${connections.coerceIn(1, 16)}",
            "-s${connections.coerceIn(1, 16)}",
            "-k1M",
            "--min-split-size=1M",
            "--max-tries=2",
            "--retry-wait=1",
            "--connect-timeout=8",
            "--timeout=12",
            "--summary-interval=1",
            "--console-log-level=notice"
        )
        // 临时测速文件下完即删，跳过证书校验以规避安卓 CA 证书路径问题
        args.add("--check-certificate=false")
        // aria2 不支持 SOCKS 代理，传 socks5:// 会直接报网络错误（退出码 6）；socks 下走直连/系统路由
        settings?.proxy?.trim()?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
            ?.let { args.add("--all-proxy=$it") }
        headers.forEach { (k, v) -> if (v.isNotBlank()) args.add("--header=$k: $v") }
        args.add(url)
        return runBinaryWindow(
            command = args,
            fileName = "data.bin",
            durationMs = durationMs,
            sparseOutput = true,
            label = "aria2c",
            maxBytes = maxBytes,
            trackAriaDlRate = true
        )
    }

    /** Go 多线程下载器 gdl 测速：以 curl 兼容参数运行打包的 libgdl.so 并限时采样。 */
    suspend fun measureGoDownloader(
        url: String,
        headers: Map<String, String>,
        durationMs: Long = 4500L,
        maxBytes: Long = budgetBytes()
    ): Long {
        val wrapper = GoDownloaderRuntime.install(appContext)
        val settings = runCatching { AppSettingsStore(appContext).youtubeSettings.first() }.getOrNull()
        // 与生产环境一致：-n 指定并发数，-s 仅为静默；同时带上主解析使用的代理
        val args = mutableListOf(wrapper.absolutePath, "-s", "-n", "8", "--chunk-size", "4M", "--retry", "1", "-o", "{FILE}")
        if (settings?.noCheckCertificates == true) args.add("--insecure")
        settings?.proxy?.trim()?.takeIf(String::isNotBlank)?.let { args.add("--proxy"); args.add(it) }
        headers.forEach { (k, v) -> if (v.isNotBlank()) { args.add("--header"); args.add("$k: $v") } }
        args.add(url)
        return runBinaryWindow(
            command = args,
            fileName = "gdl-test.bin",
            durationMs = durationMs,
            sparseOutput = false,
            label = "Go 下载器",
            maxBytes = maxBytes
        )
    }

    private suspend fun runBinaryWindow(
        command: List<String>,
        fileName: String,
        durationMs: Long,
        sparseOutput: Boolean,
        label: String,
        maxBytes: Long,
        trackAriaDlRate: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val workDir = File(appContext.cacheDir, "speedtest-" + System.nanoTime()).apply {
            check(mkdirs()) { "无法创建测速临时目录" }
        }
        var process: Process? = null
        var drainThread: Thread? = null
        try {
            val outFile = File(workDir, fileName)
            val logFile = File(workDir, "run.log")
            val cmd = command.map { token ->
                token.replace("{DIR}", workDir.absolutePath).replace("{FILE}", outFile.absolutePath)
            }
            // ProcessBuilder.redirectOutput(File) 需要 API 26，改用守护线程把标准输出拷到日志文件以兼容 API 24
            val pb = ProcessBuilder(cmd).redirectErrorStream(true)
            val nativeDir = appContext.applicationInfo.nativeLibraryDir
            val binDir = File(appContext.filesDir, "bin").absolutePath
            pb.environment()["LD_LIBRARY_PATH"] = nativeDir
            pb.environment()["PATH"] = binDir + File.pathSeparator + (pb.environment()["PATH"] ?: "/system/bin")
            val p = pb.start()
            process = p
            val dlRates = java.util.concurrent.CopyOnWriteArrayList<Long>()
            drainThread = Thread {
                runCatching {
                    p.inputStream.use { input ->
                        logFile.outputStream().use { output ->
                            if (trackAriaDlRate) {
                                val reader = input.bufferedReader()
                                val re = Regex("DL:([0-9.]+)([KMGT]?)iB", RegexOption.IGNORE_CASE)
                                for (l in reader.lineSequence()) {
                                    output.write((l + "\n").toByteArray())
                                    output.flush()
                                    re.find(l)?.let { m ->
                                        val num = m.groupValues[1].toDoubleOrNull() ?: 0.0
                                        val mult = when (m.groupValues[2].uppercase()) {
                                            "K" -> 1024.0
                                            "M" -> 1048576.0
                                            "G" -> 1073741824.0
                                            else -> 1.0
                                        }
                                        val bps = (num * mult).toLong()
                                        if (bps > 0L) dlRates.add(bps)
                                    }
                                }
                            } else {
                                input.copyTo(output)
                            }
                        }
                    }
                }
            }.apply {
                isDaemon = true
                start()
            }
            val startMs = android.os.SystemClock.elapsedRealtime()
            var firstDataMs = 0L
            var sampleStartMs = 0L
            var sampleBaseBytes = 0L
            var dlWindowStartCount = 0
            val warmupNsMs = 600L
            // 直接读取内核统计的本进程网络/文件读取字节（/proc/<pid>/io 的 rchar），不受稀疏文件跳跃影响
            // pid() 公开方法在 API 26 才有；API 24/25 用 UNIXProcess 的 pid 字段兜底
            val pid = runCatching { Process::class.java.getMethod("pid").invoke(p) as Int }.getOrElse {
                runCatching {
                    val f = p.javaClass.getDeclaredField("pid")
                    f.isAccessible = true
                    f.getInt(p)
                }.getOrDefault(-1)
            }
            val rcharStart = if (pid > 0) readProcessRchar(pid) else -1L
            var lastGoodBytes = 0L
            fun downloadedBytes(): Long {
                // 只用 rchar 单调递增计数：某次读取失败时保持上次有效值，绝不用文件表面长度兜底混算
                if (pid > 0 && rcharStart >= 0L) {
                    val cur = readProcessRchar(pid)
                    if (cur >= rcharStart) {
                        lastGoodBytes = maxOf(lastGoodBytes, cur - rcharStart)
                    }
                }
                return lastGoodBytes
            }
            while (true) {
                currentCoroutineContext().ensureActive()
                val nowMs = android.os.SystemClock.elapsedRealtime()
                val curBytes = downloadedBytes()
                if (firstDataMs == 0L && (curBytes > 0L || (trackAriaDlRate && dlRates.isNotEmpty()))) firstDataMs = nowMs
                if (firstDataMs == 0L && nowMs - startMs >= 15_000L) {
                    runCatching { drainThread?.join(300L) }
                    throw IOException("$label 15 秒内未收到数据（直连不通请检查代理）：${readTail(logFile)}")
                }
                if (sampleStartMs == 0L && firstDataMs > 0L && nowMs - firstDataMs >= warmupNsMs) {
                    sampleStartMs = nowMs
                    sampleBaseBytes = curBytes
                    dlWindowStartCount = dlRates.size
                }
                val refMs = if (sampleStartMs > 0L) sampleStartMs else firstDataMs
                val hitWindow = refMs > 0L && (nowMs - refMs >= durationMs)
                val hitBudget = curBytes >= maxBytes
                val exited = !isProcessAlive(p)
                if (exited || hitWindow || hitBudget || nowMs - startMs >= 40_000L) {
                    // aria2c 走 C++ recv() 不计入 /proc rchar，直接采用其每秒汇报的真实 DL 速率均值
                    if (trackAriaDlRate) {
                        val windowSamples = if (sampleStartMs > 0L && dlWindowStartCount < dlRates.size) {
                            dlRates.subList(dlWindowStartCount, dlRates.size)
                        } else {
                            dlRates.toList()
                        }
                        val avgBps = if (windowSamples.isNotEmpty()) windowSamples.map { it }.average().toLong() else 0L
                        if (avgBps > 0L) return@withContext avgBps
                    }
                    if (curBytes < 16 * 1024L) {
                        runCatching { drainThread?.join(500L) }
                        val exit = runCatching { p.exitValue() }.getOrDefault(-1)
                        throw IOException("$label 未拉到有效数据（退出码 $exit）：${readTail(logFile)}")
                    }
                    val baseMs = if (refMs > 0L) refMs else startMs
                    val baseBytes = if (sampleStartMs > 0L) sampleBaseBytes else 0L
                    val elapsedMs = (nowMs - baseMs).coerceAtLeast(1L)
                    val rate = computeRate((curBytes - baseBytes).coerceAtLeast(0L), elapsedMs)
                    if (rate <= 0L) throw IOException("$label 在测速窗口内没有拉到数据（该源站可能对单进程多线程做了限速）")
                    return@withContext rate
                }
                delay(150L)
            }
            @Suppress("UNREACHABLE_CODE") throw IllegalStateException("unreachable")
        } finally {
            process?.let { p ->
                runCatching {
                    if (isProcessAlive(p)) p.destroy()
                }
            }
            drainThread?.join(1500L)
            runCatching { workDir.deleteRecursively() }
        }
    }

    private fun readProcessRchar(pid: Int): Long = runCatching {
        File("/proc/$pid/io").useLines { lines ->
            val line = lines.firstOrNull { it.startsWith("rchar:") } ?: return@useLines -1L
            line.substringAfter(':').trim().toLongOrNull() ?: -1L
        }
    }.getOrDefault(-1L)

    /** Process.isAlive() 需要 API 26，用 exitValue() 抛异常判断存活以兼容 API 24。 */
    private fun isProcessAlive(p: Process): Boolean =
        try {
            p.exitValue()
            false
        } catch (_: IllegalThreadStateException) {
            true
        }

    private fun bytesOnDisk(file: File, sparse: Boolean = true): Long {
        if (!file.isFile) return 0L
        if (sparse) {
            val blocks = runCatching { Os.stat(file.absolutePath).st_blocks * 512L }.getOrDefault(0L)
            if (blocks > 0L) return blocks
        }
        return file.length()
    }

    private fun readTail(file: File): String {
        return runCatching {
            val lines = file.readLines()
            val errorLines = lines.filter { line ->
                val low = line.lowercase()
                low.contains("exception") || low.contains("error") || low.contains("err") ||
                    low.contains("refused") || low.contains("failed") || low.contains("fail")
            }.map { it.filterNot { ch -> ch == '\r' } }
            (errorLines.takeLast(2).ifEmpty { lines.filter { it.contains('|') }.takeLast(1) })
                .joinToString(" ")
                .take(180)
                .ifBlank { "无详细日志" }
        }.getOrDefault("无日志输出")
    }

    @Volatile
    var lastConcurrentBytes: Long = 0L
        private set

    /**
     * 指定并发连接数的内置 Range 并发测速（支持 1~256 任意整数档位）。
     * 所有档位使用相同的分块偏移步长、预热时长与采样窗口，严格串行执行不互抢带宽。
     */

    private val concLock = Any()
    private var concBase: OkHttpClient? = null
    private var concCached: OkHttpClient? = null
    /** 并发客户端：与内置单流共用底层连接池/超时/代理配置，仅放开同主机连接数上限 */
    private fun concurrentClient(): OkHttpClient {
        val base = proxiedClients().first
        synchronized(concLock) {
            if (concBase !== base || concCached == null) {
                concBase = base
                concCached = base.newBuilder().dispatcher(Dispatcher().apply {
                    maxRequests = 1024
                    maxRequestsPerHost = 1024
                }).build()
            }
            return concCached!!
        }
    }

    private data class ConcurrentWindowResult(
        val totalBytes: Long,
        val firstByteNs: Long,
        val sampleStartNs: Long,
        val sampleBaseBytes: Long,
        val endNs: Long,
        val firstError: String?,
        val rangeUnsupported: Boolean
    )

    private val aliveProbeLock = Any()
    private var aliveProbeKey: String? = null
    private var aliveProbeAtMs: Long = 0L

    /** 并发档位开始前的轻量单连接探测；同一 URL/请求头 15 秒内复用成功结果，避免每个档位重复消耗流量。 */
    private suspend fun ensureSingleConnectionAlive(
        url: String,
        headers: Map<String, String>,
        maxBytes: Long
    ) {
        val key = requestSignature(url, headers)
        val nowMs = System.currentTimeMillis()
        synchronized(aliveProbeLock) {
            if (aliveProbeKey == key && nowMs - aliveProbeAtMs < 15_000L) return
        }
        try {
            val probeBudget = minOf(maxBytes, 256L * 1024L).coerceAtLeast(1L)
            val rate = measureHttp(
                url = url,
                headers = headers,
                durationMs = 900L,
                maxBytes = probeBudget,
                warmupMs = 0L
            )
            if (rate <= 0L) throw IOException("未读取到测速数据")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IOException("媒体直链已失效或网络异常，请先点「重新解析媒体流」", e)
        }
        synchronized(aliveProbeLock) {
            aliveProbeKey = key
            aliveProbeAtMs = System.currentTimeMillis()
        }
    }

    /** 把 [0, totalLength) 切成与连接数对应的连续分片，文件过小时自动减少有效分片数。 */
    private fun splitRanges(totalLength: Long, connections: Int): List<LongRange> {
        val ranges = ArrayList<LongRange>(connections)
        for (index in 0 until connections) {
            val start = totalLength * index / connections
            val endExclusive = totalLength * (index + 1) / connections
            if (endExclusive > start) ranges += start until endExclusive
        }
        return ranges
    }

    private suspend fun runConcurrentWindow(
        url: String,
        headers: Map<String, String>,
        connectionCount: Int,
        durationMs: Long,
        warmupMs: Long,
        minSampleMs: Long,
        bestBpsSoFar: Long,
        maxBytes: Long,
        ranges: List<LongRange>?
    ): ConcurrentWindowResult {
        val total = java.util.concurrent.atomic.AtomicLong(0L)
        val running = java.util.concurrent.atomic.AtomicBoolean(true)
        val firstByteNs = java.util.concurrent.atomic.AtomicLong(0L)
        val sampleStartNs = java.util.concurrent.atomic.AtomicLong(0L)
        val sampleBaseBytes = java.util.concurrent.atomic.AtomicLong(0L)
        val firstError = java.util.concurrent.atomic.AtomicReference<String?>(null)
        val rangeUnsupported = java.util.concurrent.atomic.AtomicBoolean(false)
        val calls = java.util.Collections.synchronizedList(mutableListOf<okhttp3.Call>())
        val launchNs = System.nanoTime()
        var endNs = launchNs
        val rangeMode = ranges != null
        val workerRanges: List<LongRange?> = ranges ?: List(connectionCount) { null }
        val activeWorkers = java.util.concurrent.atomic.AtomicInteger(workerRanges.size)

        try {
            kotlinx.coroutines.coroutineScope {
                val jobs = workerRanges.mapIndexed { idx, range ->
                    launch(Dispatchers.IO, start = CoroutineStart.DEFAULT) {
                        try {
                            val builder = Request.Builder().url(url)
                            headers.forEach { (k, v) ->
                                if (v.isNotBlank() && !k.equals("Range", true)) builder.header(k, v)
                            }
                            if (range != null) {
                                builder.header("Range", "bytes=${range.first}-${range.last}")
                            }
                            val call = concurrentClient().newCall(builder.build())
                            calls.add(call)
                            try {
                                val res = call.execute()
                                if (rangeMode) {
                                    if (res.code == 416 || res.code == 200) {
                                        // 416 或 200（源站忽略 Range 返回完整流）都视为不支持分片并发
                                        rangeUnsupported.set(true)
                                        running.set(false)
                                        res.close()
                                        return@launch
                                    }
                                    if (res.code != 206) {
                                        if (!res.isSuccessful && running.get()) {
                                            firstError.compareAndSet(null, "HTTP ${res.code}")
                                        }
                                        res.close()
                                        return@launch
                                    }
                                    val contentRange = res.header("Content-Range")
                                    if (contentRange.isNullOrBlank() || !contentRange.contains("/")) {
                                        rangeUnsupported.set(true)
                                        running.set(false)
                                        res.close()
                                        return@launch
                                    }
                                } else if (!res.isSuccessful) {
                                    if (running.get()) firstError.compareAndSet(null, "HTTP ${res.code}")
                                    res.close()
                                    return@launch
                                }
                                val body = res.body ?: run { res.close(); return@launch }
                                body.byteStream().use { input ->
                                    val buf = ByteArray(64 * 1024)
                                    while (running.get()) {
                                        val read = input.read(buf)
                                        if (read <= 0) break
                                        val now = System.nanoTime()
                                        if (firstByteNs.get() == 0L) firstByteNs.compareAndSet(0L, now)
                                        val t = total.addAndGet(read.toLong())
                                        val fb = firstByteNs.get()
                                        if (sampleStartNs.get() == 0L && fb > 0L &&
                                            now - fb >= warmupMs * 1_000_000L) {
                                            if (sampleStartNs.compareAndSet(0L, now)) {
                                                sampleBaseBytes.set(t)
                                            }
                                        }
                                        if (t >= maxBytes) {
                                            running.set(false)
                                            break
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                if (e !is kotlinx.coroutines.CancellationException &&
                                    !e.message.orEmpty().contains("Canceled")) {
                                    firstError.compareAndSet(null, e.message ?: e.javaClass.simpleName)
                                }
                            } finally {
                                runCatching { call.cancel() }
                            }
                        } finally {
                            activeWorkers.decrementAndGet()
                        }
                    }
                }
                // 外层只负责控场：握手与等首字节不占用预热/采样时间，最多给 15 秒等首字节
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val now = System.nanoTime()
                    if (total.get() >= maxBytes || rangeUnsupported.get() || activeWorkers.get() == 0) break
                    val sampleStart = sampleStartNs.get()
                    if (sampleStart > 0L) {
                        val elapsedSampleMs = (now - sampleStart) / 1_000_000L
                        if (elapsedSampleMs >= durationMs) break
                        if (elapsedSampleMs >= minSampleMs && bestBpsSoFar > 0L) {
                            val curBps = computeRate(
                                (total.get() - sampleBaseBytes.get()).coerceAtLeast(0L),
                                elapsedSampleMs.coerceAtLeast(1L)
                            )
                            if (curBps < (bestBpsSoFar * 0.65).toLong()) break
                        }
                    } else if (firstByteNs.get() > 0L) {
                        val sinceFirstByteMs = (now - firstByteNs.get()) / 1_000_000L
                        if (sinceFirstByteMs >= warmupMs + 5_000L) break
                    } else if (now - launchNs >= 15_000L) {
                        break
                    }
                    if (now - launchNs >= 30_000L) break
                    delay(50L)
                }
                endNs = System.nanoTime()
                running.set(false)
                calls.toList().forEach { runCatching { it.cancel() } }
                jobs.forEach { it.join() }
            }
        } finally {
            running.set(false)
            calls.toList().forEach { runCatching { it.cancel() } }
        }
        return ConcurrentWindowResult(
            totalBytes = total.get(),
            firstByteNs = firstByteNs.get(),
            sampleStartNs = sampleStartNs.get(),
            sampleBaseBytes = sampleBaseBytes.get(),
            endNs = endNs,
            firstError = firstError.get(),
            rangeUnsupported = rangeUnsupported.get()
        )
    }

    private fun finishConcurrentRate(
        result: ConcurrentWindowResult,
        connections: Int,
        durationMs: Long
    ): Long {
        lastConcurrentBytes = result.totalBytes
        if (result.totalBytes <= 0L) {
            throw IOException("并发 $connections 个连接未拉到数据（${result.firstError ?: "源站响应超时未下发视频数据，点「重新解析媒体流」换新地址试试"}）")
        }
        val delta: Long
        val elapsedMs: Long
        if (result.sampleStartNs > 0L) {
            delta = (result.totalBytes - result.sampleBaseBytes).coerceAtLeast(0L)
            elapsedMs = ((result.endNs - result.sampleStartNs) / 1_000_000L).coerceAtLeast(1L)
        } else {
            // 首字节已收到但未及预热完就被预算/上限截停：按首字节后的实际传输时长算
            val fbMs = if (result.firstByteNs > 0L) {
                (result.endNs - result.firstByteNs) / 1_000_000L
            } else {
                durationMs
            }
            delta = result.totalBytes
            elapsedMs = fbMs.coerceIn(100L, durationMs)
        }
        return computeRate(delta, elapsedMs)
    }

    suspend fun measureConcurrentHttp(
        url: String,
        headers: Map<String, String>,
        connections: Int,
        durationMs: Long = 1400L,
        warmupMs: Long = 500L,
        minSampleMs: Long = 700L,
        bestBpsSoFar: Long = 0L,
        maxBytes: Long = budgetBytes()
    ): Long {
        val n = connections.coerceIn(1, 256)

        // 1) 前置单连接探测：直链失效/网络异常时立刻给出明确错误，不再空跑后续并发档位
        if (n > 1) ensureSingleConnectionAlive(url, headers, maxBytes)

        // 2) 主路径：Range 分片并发，每个连接拉取不同的字节区间
        if (n > 1) {
            val probe = probeRangeSupport(url, headers)
            if (probe.supportsRange && probe.totalLength > 1L) {
                val ranges = splitRanges(probe.totalLength, n)
                if (ranges.isNotEmpty()) {
                    val rangeResult = runConcurrentWindow(
                        url = url,
                        headers = headers,
                        connectionCount = ranges.size,
                        durationMs = durationMs,
                        warmupMs = warmupMs,
                        minSampleMs = minSampleMs,
                        bestBpsSoFar = bestBpsSoFar,
                        maxBytes = maxBytes,
                        ranges = ranges
                    )
                    if (!rangeResult.rangeUnsupported && rangeResult.totalBytes > 0L) {
                        return finishConcurrentRate(rangeResult, n, durationMs)
                    }
                }
            }
        }

        // 3) Fallback：源站不支持 Range 时回退到多条完整 GET，请求头与单连接保持完全一致
        val fallback = runConcurrentWindow(
            url = url,
            headers = headers,
            connectionCount = n,
            durationMs = durationMs,
            warmupMs = warmupMs,
            minSampleMs = minSampleMs,
            bestBpsSoFar = bestBpsSoFar,
            maxBytes = maxBytes,
            ranges = null
        )
        return finishConcurrentRate(fallback, n, durationMs)
    }

    private fun computeRate(bytes: Long, elapsedMs: Long): Long =
        (bytes.toDouble() * 1000.0 / elapsedMs.coerceAtLeast(1L).toDouble()).toLong()

    private suspend fun <T> coroutineScopeCancellable(call: okhttp3.Call, block: suspend () -> T): T {
        return kotlinx.coroutines.coroutineScope {
            val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    awaitCancellation()
                } finally {
                    call.cancel()
                }
            }
            try {
                block()
            } finally {
                watcher.cancel()
            }
        }
    }

    private companion object {
        private const val CACHE_TTL_MS = 10L * 60L * 1000L
        private val resolvedCache = LinkedHashMap<String, Pair<Long, SpeedTestTarget>>()

        @Synchronized
        fun getCachedTarget(key: String): SpeedTestTarget? {
            val entry = resolvedCache[key] ?: return null
            if (System.currentTimeMillis() - entry.first > CACHE_TTL_MS) {
                resolvedCache.remove(key)
                return null
            }
            return entry.second
        }

        @Synchronized
        fun putCachedTarget(key: String, target: SpeedTestTarget) {
            if (resolvedCache.size >= 8) resolvedCache.remove(resolvedCache.keys.firstOrNull())
            resolvedCache[key] = Pair(System.currentTimeMillis(), target)
        }
        val PYTHON_EXTRACT = """
import json
import yt_dlp

def extract(url, options):
    opts = dict(options) if options is not None else {}
    opts['quiet'] = True
    opts['no_warnings'] = True
    opts['skip_download'] = True
    opts['noplaylist'] = True
    with yt_dlp.YoutubeDL(opts) as ydl:
        info = ydl.extract_info(url, download=False) or {}
        stream_url = info.get('url') or ''
        audio_url = ''
        rf = info.get('requested_formats') or []
        if rf:
            vids = [f for f in rf if (f.get('vcodec') or 'none') != 'none']
            auds = [f for f in rf if (f.get('acodec') or 'none') != 'none' and (f.get('vcodec') or 'none') == 'none']
            if vids:
                stream_url = vids[0].get('url') or stream_url
            if auds:
                audio_url = auds[0].get('url') or ''
        headers = dict(info.get('http_headers') or {})
        return json.dumps({'url': stream_url, 'audio_url': audio_url, 'headers': headers})
""".trimIndent()
    }
}
