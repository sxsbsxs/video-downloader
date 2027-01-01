package com.sxsbsxs.biliandyt.engine

import kotlinx.coroutines.flow.first
import java.util.UUID
import com.sxsbsxs.biliandyt.security.YoutubeCookieProfileStore
import com.sxsbsxs.biliandyt.security.NetscapeCookieCodec
import com.sxsbsxs.biliandyt.security.CookieAccount
import com.sxsbsxs.biliandyt.engine.ytdlp.YtdlpPoTokenServer
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpPythonOptions
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpProbeOptions
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpPluginInstaller
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpJavaScriptRuntime
import com.sxsbsxs.biliandyt.data.settings.AppSettingsStore
import android.content.Context
import android.system.Os
import com.chaquo.python.Python
import com.sxsbsxs.biliandyt.engine.bilibili.BiliDownloadEngine
import com.sxsbsxs.biliandyt.engine.ytdlp.GoDownloaderRuntime
import com.sxsbsxs.biliandyt.security.CookieVault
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
    val label: String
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

    /** 并发扫描专用客户端：不设 maxRequests/maxRequestsPerHost 队列上限，避免高并发档位被静默压到 16 连接。 */
    private val scanHttpClient = httpClient.newBuilder()
        .dispatcher(Dispatcher().apply {
            maxRequests = 1024
            maxRequestsPerHost = 1024
        })
        .connectionPool(okhttp3.ConnectionPool(256, 2, TimeUnit.MINUTES))
        .build()

    private val probeLock = Any()
    private var cachedProbeUrl: String? = null
    private var cachedProbeLen: Long = -1L

    /** 单字节 Range 探测媒体总字节数（同一 URL 缓存，整轮扫描只请求一次）。 */
    private fun probeTotalLength(url: String, headers: Map<String, String>): Long {
        synchronized(probeLock) {
            if (cachedProbeUrl == url) return cachedProbeLen
            val len = runCatching {
                val builder = Request.Builder().url(url).header("Range", "bytes=0-0")
                headers.forEach { (k, v) -> if (v.isNotBlank() && !k.equals("Range", true)) builder.header(k, v) }
                scanHttpClient.newCall(builder.build()).execute().use { res ->
                    val fromRange = res.header("Content-Range")?.substringAfterLast('/', "")?.trim()?.toLongOrNull()
                    if (fromRange != null && fromRange > 0L) fromRange
                    else res.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0L } ?: -1L
                }
            }.getOrDefault(-1L)
            cachedProbeUrl = url
            cachedProbeLen = len
            return len
        }
    }

    fun isMeteredNetwork(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        return runCatching { cm?.isActiveNetworkMetered ?: false }.getOrDefault(false)
    }

    /** 单次测速流量预算：移动/计费网络每项最多 8MB，Wi-Fi 不限量网络每项最多 24MB，拉满即停。 */
    fun budgetBytes(): Long = if (isMeteredNetwork()) 8L * 1024L * 1024L else 24L * 1024L * 1024L

    suspend fun resolveTarget(sourceUrl: String, quality: String?, isBili: Boolean): SpeedTestTarget =
        withContext(Dispatchers.IO) {
            if (isBili) {
                val engine = BiliDownloadEngine(appContext, CookieVault(appContext))
                val (urls, headers, title) = engine.resolveForSpeedTest(sourceUrl, quality)
                require(urls.isNotEmpty()) { "B站接口未返回可下载的视频流地址" }
                return@withContext SpeedTestTarget(
                    streamUrls = urls,
                    headers = headers,
                    label = title
                )
            }
            if (!Python.isStarted()) {
                val detail = com.sxsbsxs.biliandyt.BiliAndYtApplication.ytDlpInitializationError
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
            options["format"] = "bv*/b/best"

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
                return@withContext SpeedTestTarget(streamUrls = listOf(streamUrl), headers = headers, label = "当前视频媒体流")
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
        val call = httpClient.newCall(builder.build())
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
            "--summary-interval=0",
            "--console-log-level=warn"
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
            maxBytes = maxBytes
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
        maxBytes: Long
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
            drainThread = Thread {
                runCatching {
                    p.inputStream.use { input ->
                        logFile.outputStream().use { output -> input.copyTo(output) }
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
            val warmupNsMs = 600L
            // gdl 并行分片先落盘到 .gdlXXX 临时文件，合并前主文件一直是 0，必须统计目录内所有数据文件
            fun downloadedBytes(): Long = workDir.listFiles()?.sumOf { f ->
                if (f.name == "run.log" || !f.isFile) 0L else bytesOnDisk(f, sparseOutput)
            } ?: 0L
            while (true) {
                currentCoroutineContext().ensureActive()
                val nowMs = android.os.SystemClock.elapsedRealtime()
                val curBytes = downloadedBytes()
                if (firstDataMs == 0L && curBytes > 0L) firstDataMs = nowMs
                if (firstDataMs == 0L && nowMs - startMs >= 15_000L) {
                    runCatching { drainThread?.join(300L) }
                    throw IOException("$label 15 秒内未收到数据（直连不通请检查代理）：${readTail(logFile)}")
                }
                if (sampleStartMs == 0L && firstDataMs > 0L && nowMs - firstDataMs >= warmupNsMs) {
                    sampleStartMs = nowMs
                    sampleBaseBytes = curBytes
                }
                val refMs = if (sampleStartMs > 0L) sampleStartMs else firstDataMs
                val hitWindow = refMs > 0L && (nowMs - refMs >= durationMs)
                val hitBudget = curBytes >= maxBytes
                val exited = !isProcessAlive(p)
                if (exited || hitWindow || hitBudget || nowMs - startMs >= 40_000L) {
                    if (curBytes < 16 * 1024L) {
                        runCatching { drainThread?.join(500L) }
                        val exit = runCatching { p.exitValue() }.getOrDefault(-1)
                        throw IOException("$label 未拉到有效数据（退出码 $exit）：${readTail(logFile)}")
                    }
                    val baseMs = if (refMs > 0L) refMs else startMs
                    val baseBytes = if (sampleStartMs > 0L) sampleBaseBytes else 0L
                    val elapsedMs = (nowMs - baseMs).coerceAtLeast(1L)
                    return@withContext computeRate((curBytes - baseBytes).coerceAtLeast(0L), elapsedMs)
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
        val fileSize = probeTotalLength(url, headers)
        val total = java.util.concurrent.atomic.AtomicLong(0L)
        val lock = Any()
        var sampleStartNs = 0L
        var sampleBaseBytes = 0L
        val calls = java.util.Collections.synchronizedList(mutableListOf<okhttp3.Call>())
        val startWarmupNs = System.nanoTime()
        val stopAtNs = startWarmupNs + (warmupMs + durationMs) * 1_000_000L
        var endNs = stopAtNs

        try {
            kotlinx.coroutines.coroutineScope {
            val jobs = (0 until n).map { idx ->
                launch(Dispatchers.IO, start = CoroutineStart.DEFAULT) {
                    // 按已知文件大小把文件均分为 n 段，保证每个连接起点都落在文件内，绝不触发 416
                    val offset = if (fileSize > 0L) {
                        ((fileSize / n) * idx + (idx * (fileSize % n)) / n).coerceIn(0L, fileSize - 1L)
                    } else {
                        (idx % 16) * 2L * 1024L * 1024L
                    }
                    val builder = Request.Builder().url(url).header("Range", "bytes=$offset-")
                    headers.forEach { (k, v) -> if (v.isNotBlank() && !k.equals("Range", true)) builder.header(k, v) }
                    val call = scanHttpClient.newCall(builder.build())
                    calls.add(call)
                    runCatching {
                        val res = call.execute()
                        if (!res.isSuccessful) { res.close(); return@launch }
                        val body = res.body ?: run { res.close(); return@launch }
                        body.byteStream().use { input ->
                            val buf = ByteArray(32 * 1024)
                            while (System.nanoTime() < stopAtNs) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                val now = System.nanoTime()
                                val t = total.addAndGet(read.toLong())
                                synchronized(lock) {
                                    if (sampleStartNs == 0L && now - startWarmupNs >= warmupMs * 1_000_000L) {
                                        sampleStartNs = now
                                        sampleBaseBytes = t
                                    }
                                }
                                if (t >= maxBytes) break
                            }
                        }
                    }
                    runCatching { call.cancel() }
                }
            }
            while (System.nanoTime() < stopAtNs) {
                currentCoroutineContext().ensureActive()
                if (total.get() >= maxBytes) break
                val now = System.nanoTime()
                if (sampleStartNs > 0L) {
                    val elapsedSampleMs = (now - sampleStartNs) / 1_000_000L
                    if (elapsedSampleMs >= durationMs) break
                    // 慢档提前淘汰：达到最低公平采样窗口后仍低于当前最快 65% 即停，不拖长时间
                    if (elapsedSampleMs >= minSampleMs && bestBpsSoFar > 0L) {
                        val curBps = computeRate((total.get() - sampleBaseBytes).coerceAtLeast(0L), elapsedSampleMs.coerceAtLeast(1L))
                        if (curBps < (bestBpsSoFar * 0.65).toLong()) break
                    }
                }
                delay(50L)
            }
            endNs = System.nanoTime()
            calls.toList().forEach { runCatching { it.cancel() } }
            jobs.forEach { it.join() }
            }
        } finally {
            calls.toList().forEach { runCatching { it.cancel() } }
        }
        val delta: Long
        val elapsedMs: Long
        if (sampleStartNs > 0L) {
            delta = (total.get() - sampleBaseBytes).coerceAtLeast(0L)
            elapsedMs = ((endNs - sampleStartNs) / 1_000_000L).coerceAtLeast(1L)
        } else {
            delta = total.get()
            elapsedMs = durationMs
        }
        lastConcurrentBytes = total.get()
        if (delta <= 0L) throw IOException("并发 $n 连接未读取到数据（该源站可能不支持 Range 分段）")
        return computeRate(delta, elapsedMs)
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
        if not stream_url and info.get('requested_formats'):
            stream_url = info['requested_formats'][0].get('url') or ''
        headers = dict(info.get('http_headers') or {})
        return json.dumps({'url': stream_url, 'headers': headers})
""".trimIndent()
    }
}
