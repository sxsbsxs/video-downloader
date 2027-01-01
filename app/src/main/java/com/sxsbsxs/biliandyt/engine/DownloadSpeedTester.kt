package com.sxsbsxs.biliandyt.engine

import android.content.Context
import android.system.Os
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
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
                Python.start(AndroidPlatform(appContext))
            }
            val executor = Executors.newSingleThreadExecutor { r -> Thread(r, "speed-url-resolve").apply { isDaemon = true } }
            try {
                val future = executor.submit<String> {
                    val py = Python.getInstance()
                    val module = py.getModule("types").callAttr("ModuleType", "biliandyt_speed_resolver")
                    py.getModule("sys").get("modules")!!.callAttr("__setitem__", "biliandyt_speed_resolver", module)
                    py.getModule("builtins").callAttr("exec", PYTHON_EXTRACT, module.get("__dict__"))
                    module.callAttr("extract", sourceUrl).toString()
                }
                val json = try {
                    future.get(45, TimeUnit.SECONDS)
                } catch (timeout: java.util.concurrent.TimeoutException) {
                    future.cancel(true)
                    throw IllegalStateException("提取媒体直链超时，请稍后重试或直接填写测试直链。")
                } catch (exec: java.util.concurrent.ExecutionException) {
                    throw IllegalStateException("提取媒体直链失败：${exec.cause?.message?.take(180) ?: "解析错误"}")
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
                SpeedTestTarget(streamUrls = listOf(streamUrl), headers = headers, label = "当前视频媒体流")
            } finally {
                executor.shutdownNow()
            }
        }

    /** 内置 OkHttp 直连测速：首字节到达后开始计时，跑满窗口或上限即停止，避免下完整部视频。 */
    suspend fun measureHttp(
        url: String,
        headers: Map<String, String>,
        durationMs: Long = 4500L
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
                    var startNs = 0L
                    val windowNs = durationMs * 1_000_000L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        if (startNs == 0L) startNs = System.nanoTime()
                        total += read
                        val now = System.nanoTime()
                        if (now - startNs >= windowNs || total >= 64L * 1024L * 1024L) {
                            val ms = ((now - startNs) / 1_000_000L).coerceAtLeast(1L)
                            return@use computeRate(total, ms)
                        }
                    }
                    if (total <= 0L) throw IOException("未读取到测速数据")
                    computeRate(total, durationMs)
                }
            }
        }
    }

    /** Aria2c 多连接测速：直接运行打包的 libaria2c.so，通过真实落盘块数计算吞吐。 */
    suspend fun measureAria2c(
        url: String,
        headers: Map<String, String>,
        connections: Int = 8,
        durationMs: Long = 6000L
    ): Long {
        val binary = File(appContext.applicationInfo.nativeLibraryDir, "libaria2c.so")
        check(binary.isFile && binary.canExecute()) { "当前安装包未包含可执行的 aria2c" }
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
            "--summary-interval=1",
            "--console-log-level=warn"
        )
        headers.forEach { (k, v) -> if (v.isNotBlank()) args.add("--header=$k: $v") }
        args.add(url)
        return runBinaryWindow(
            command = args,
            fileName = "data.bin",
            durationMs = durationMs,
            sparseOutput = true,
            label = "aria2c"
        )
    }

    /** Go 多线程下载器 gdl 测速：以 curl 兼容参数运行打包的 libgdl.so 并限时采样。 */
    suspend fun measureGoDownloader(
        url: String,
        headers: Map<String, String>,
        durationMs: Long = 6000L
    ): Long {
        val wrapper = GoDownloaderRuntime.install(appContext)
        val args = mutableListOf(wrapper.absolutePath, "-s", "-o", "{FILE}")
        headers.forEach { (k, v) -> if (v.isNotBlank()) { args.add("--header"); args.add("$k: $v") } }
        args.add(url)
        return runBinaryWindow(
            command = args,
            fileName = "gdl-test.bin",
            durationMs = durationMs,
            sparseOutput = false,
            label = "Go 下载器"
        )
    }

    private suspend fun runBinaryWindow(
        command: List<String>,
        fileName: String,
        durationMs: Long,
        sparseOutput: Boolean,
        label: String
    ): Long = withContext(Dispatchers.IO) {
        val workDir = File(appContext.cacheDir, "speedtest-" + System.nanoTime()).apply {
            check(mkdirs()) { "无法创建测速临时目录" }
        }
        var process: Process? = null
        try {
            val outFile = File(workDir, fileName)
            val logFile = File(workDir, "run.log")
            val cmd = command.map { token ->
                token.replace("{DIR}", workDir.absolutePath).replace("{FILE}", outFile.absolutePath)
            }
            val pb = ProcessBuilder(cmd)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.to(logFile))
            val nativeDir = appContext.applicationInfo.nativeLibraryDir
            val binDir = File(appContext.filesDir, "bin").absolutePath
            pb.environment()["LD_LIBRARY_PATH"] = nativeDir
            pb.environment()["PATH"] = binDir + File.pathSeparator + (pb.environment()["PATH"] ?: "/system/bin")
            val p = pb.start()
            process = p
            val startMs = android.os.SystemClock.elapsedRealtime()
            while (android.os.SystemClock.elapsedRealtime() - startMs < durationMs) {
                currentCoroutineContext().ensureActive()
                if (!p.isAlive) {
                    val exit = runCatching { p.exitValue() }.getOrDefault(-1)
                    if (android.os.SystemClock.elapsedRealtime() - startMs < 1200L || bytesOnDisk(outFile) <= 0L) {
                        val logTail = readTail(logFile)
                        throw IOException("$label 异常退出（$exit）：$logTail")
                    }
                    break
                }
                delay(200L)
            }
            val elapsedMs = (android.os.SystemClock.elapsedRealtime() - startMs).coerceAtLeast(300L)
            val bytes = bytesOnDisk(outFile, sparseOutput)
            if (bytes < 16 * 1024L) {
                throw IOException("$label 未拉到有效数据：${readTail(logFile)}")
            }
            computeRate(bytes, elapsedMs)
        } finally {
            process?.let { p ->
                runCatching {
                    if (p.isAlive) p.destroyForcibly()
                }
            }
            runCatching { workDir.deleteRecursively() }
        }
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
            file.readLines().takeLast(4).joinToString(" ").take(160)
        }.getOrDefault("无日志输出")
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

def extract(url):
    opts = {'quiet': True, 'no_warnings': True, 'format': 'bv*/b/best', 'skip_download': True}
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
