package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.ui.platform.LocalClipboardManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sxsbsxs.biliandyt.ui.theme.aurora
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sxsbsxs.biliandyt.engine.DownloadSpeedTester
import com.sxsbsxs.biliandyt.engine.SpeedTestRow
import com.sxsbsxs.biliandyt.engine.SpeedTestTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 全屏覆盖在解析弹窗上方的下载器/链路测速页：
 * 不关闭底层解析弹窗，因此左上角返回时解析进度、所选清晰度与滚动位置原样保留。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadSpeedTestScreen(
    sourceUrl: String,
    quality: String,
    onSelectDownloader: (String) -> Unit,
    onClose: () -> Unit,
    useDialog: Boolean = true
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val tester = remember { DownloadSpeedTester(context) }
    var results by remember { mutableStateOf<List<SpeedTestRow>>(emptyList()) }
    var testing by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("准备开始测速") }
    var targetLabel by remember { mutableStateOf("") }
    // 不自动读取剪贴板覆盖目标：带 sourceUrl 进入时永远只测当前视频，防止误测剪贴板里其他链接
    var manualUrl by remember(sourceUrl) { mutableStateOf("") }
    var testJob by remember { mutableStateOf<Job?>(null) }
    var sweepMode by remember { mutableStateOf(0) }
    var runId by remember { mutableIntStateOf(0) }

    fun startTests(forceResolve: Boolean = false, modeToRun: Int = sweepMode) {
        val rawInput = manualUrl.trim().ifBlank { sourceUrl.trim() }
        if (rawInput.isBlank()) {
            statusText = "请先粘贴视频链接（B站/YouTube 等）或媒体文件直链，再点击「开始测速」。"
            return
        }
        testJob?.cancel()
        val myRun = ++runId
        sweepMode = modeToRun
        testJob = scope.launch {
            testing = true
            results = emptyList()
            statusText = "正在准备媒体流地址（10 分钟内解析过的直接复用，不重复解析）…"
            try {
                require(rawInput.startsWith("http://") || rawInput.startsWith("https://")) {
                    "链接必须以 http:// 或 https:// 开头"
                }
                val isBiliLink = rawInput.contains("bilibili.com", true) || rawInput.contains("b23.tv", true)
                val isMediaDirect = run {
                    val clean = rawInput.substringBefore('?').substringBefore('#').lowercase()
                    val ext = clean.substringAfterLast('.', "")
                    ext in setOf("mp4", "m4a", "m4s", "mp3", "webm", "mkv", "flv", "ts", "m3u8")
                }
                val target: SpeedTestTarget = if (isBiliLink) {
                    tester.resolveTargetCached(rawInput, quality.ifBlank { null }, true, forceResolve)
                } else if (!isMediaDirect) {
                    tester.resolveTargetCached(rawInput, quality.ifBlank { null }, false, forceResolve)
                } else {
                    SpeedTestTarget(
                        streamUrls = listOf(rawInput),
                        headers = mapOf("User-Agent" to "Mozilla/5.0"),
                        label = "自定义媒体直链"
                    )
                }
                tester.activeProxyUrl = target.proxy.ifBlank { null }
                targetLabel = target.label + (if (target.proxy.isNotBlank()) " · 走已配置代理" else " · 直连线路")
                val primaryUrl = target.streamUrls.first()

                if (modeToRun == 3) {
                    var testedCount = 0
                    suspend fun runPoint(n: Int) {
                        testedCount++
                        statusText = "正在自动找最快并发：已测 $testedCount 个（当前测 $n 个连接）…"
                        val row = runCatching {
                            val bps = tester.measureConcurrentHttp(
                                primaryUrl, target.headers, connections = n,
                                durationMs = 900L, warmupMs = 350L, minSampleMs = 0L,
                                bestBpsSoFar = 0L
                            )
                            SpeedTestRow(
                                id = "conc-$n",
                                title = "并发 $n 个连接",
                                subtitle = "点「使用」把下载并发数设为 $n",
                                bytesPerSecond = bps,
                                action = "builtin|$n"
                            )
                        }.getOrElse { failure ->
                            if (failure is CancellationException) throw failure
                            SpeedTestRow("conc-$n", "并发 $n 个连接", "测试失败", 0L, "builtin|$n", failure.message?.take(90))
                        }
                        if (results.none { it.id == row.id }) results = results + row
                    }
                    val coarse = listOf(1, 2, 4, 8, 16)
                    coarse.forEach { runPoint(it) }
                    val okCoarse = coarse.mapNotNull { c ->
                        results.firstOrNull { it.id == "conc-$c" && it.error == null }?.let { c to it.bytesPerSecond }
                    }
                    val bestIdx = okCoarse.indexOfFirst { it.second == okCoarse.maxOfOrNull { p -> p.second } }
                    val neighbors = mutableSetOf<Int>()
                    if (bestIdx in okCoarse.indices) {
                        val bestC = okCoarse[bestIdx].first
                        val lo = if (bestIdx > 0) okCoarse[bestIdx - 1].first else 1
                        val hi = if (bestIdx < okCoarse.lastIndex) okCoarse[bestIdx + 1].first else 24
                        listOf(((lo + bestC) / 2), ((bestC + hi + 1) / 2)).forEach { mid ->
                            if (mid in 1..32 && mid != bestC && mid !in coarse) neighbors.add(mid)
                        }
                    }
                    neighbors.take(2).forEach { runPoint(it) }
                    val bestConc = results.filter { it.error == null }.maxByOrNull { it.bytesPerSecond }
                    statusText = if (bestConc != null) "测完了 · 最快是 ${bestConc.title}，点它右边「使用」就能用上"
                    else "测完了，但没测到有效数据"
                } else if (modeToRun == 1 || modeToRun == 2) {
                    val levels = if (modeToRun == 1) (1..16).toList() else (1..256).toList()
                    val perItemCap = when {
                        modeToRun == 2 && tester.isMeteredNetwork() -> 2L * 1024L * 1024L
                        modeToRun == 2 -> 4L * 1024L * 1024L
                        else -> tester.budgetBytes()
                    }
                    var usedBytes = 0L
                    var emptyStreak = 0
                    for ((idx, n) in levels.withIndex()) {
                        val estText = if (usedBytes > 0L && idx > 0) {
                            val avgMb = usedBytes.toDouble() / idx / (1024.0 * 1024.0)
                            val estTotal = avgMb * levels.size
                            " · 已用约 ${(usedBytes / 1024 / 1024)}MB，预计全程约 ${estTotal.toInt()}MB"
                        } else " · 每项约 1~4MB"
                        statusText = "正在测 $n 个连接（第 ${idx + 1}/${levels.size} 个）$estText"
                        val bestSoFar = results.filter { it.error == null }.maxOfOrNull { it.bytesPerSecond } ?: 0L
                        val item = runCatching {
                            val bps = tester.measureConcurrentHttp(
                                primaryUrl, target.headers, connections = n,
                                durationMs = if (modeToRun == 1) 1100L else 700L,
                                warmupMs = if (modeToRun == 1) 400L else 300L,
                                minSampleMs = if (modeToRun == 1) 500L else 350L,
                                bestBpsSoFar = bestSoFar,
                                maxBytes = perItemCap
                            )
                            usedBytes += tester.lastConcurrentBytes
                            SpeedTestRow(
                                id = "conc-$n",
                                title = "并发 $n 个连接",
                                subtitle = "点「使用」把下载并发数设为 $n",
                                bytesPerSecond = bps,
                                action = "builtin|$n"
                            )
                        }.getOrElse { failure ->
                            if (failure is CancellationException) throw failure
                            SpeedTestRow("conc-$n", "并发 $n 个连接", "测试失败", 0L, "builtin|$n", failure.message?.take(90))
                        }
                        results = results + item
                        emptyStreak = if (item.error == null) 0 else emptyStreak + 1
                        // 连续 3 档零字节说明断网或直链已失效，立即熔断，避免 256 档空跑近一小时
                        if (emptyStreak >= 3) break
                    }
                    val bestConc = results.filter { it.error == null }.maxByOrNull { it.bytesPerSecond }
                    statusText = if (emptyStreak >= 3) {
                        "连续 3 个并发档位都没拉到数据（网络可能断了或媒体直链已过期），已自动提前停止，可点右上角「重新解析媒体流」后重试"
                    } else if (bestConc != null) {
                        "测完了 · 最快是 ${bestConc.title}，点它右边「使用」就能用上"
                    } else {
                        "测完了，但没测到有效数据"
                    }
                } else {
                    statusText = "正在测备用链路速度…"
                    target.streamUrls.drop(1).take(2).forEachIndexed { index, linkUrl ->
                        val host = Uri.parse(linkUrl).host.orEmpty().ifBlank { "备用线路 ${index + 1}" }
                        val row = try {
                            val bps = tester.measureHttp(linkUrl, target.headers, 2000L, warmupMs = 500L)
                            SpeedTestRow(
                                id = "link-$index",
                                title = "备用链路 · $host",
                                subtitle = "链速参考（选择后使用内置直连方式下载）",
                                bytesPerSecond = bps,
                                action = "builtin"
                            )
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            SpeedTestRow(
                                id = "link-$index",
                                title = "备用链路 · $host",
                                subtitle = "链速测试失败",
                                bytesPerSecond = 0L,
                                action = "builtin",
                                error = failure.message?.take(80) ?: "连接失败"
                            )
                        }
                        results = results + row
                    }

                    statusText = "正在测下载器：内置原生…"
                    results = results + runCatching {
                        val bps = tester.measureHttp(primaryUrl, target.headers, 2000L, warmupMs = 500L)
                        SpeedTestRow(
                            id = "builtin",
                            title = "内置原生下载器",
                            subtitle = "App 自带单流直连 · 稳定兼容",
                            bytesPerSecond = bps,
                            action = "builtin"
                        )
                    }.getOrElse { failure ->
                        SpeedTestRow("builtin", "内置原生下载器", "测速失败", 0L, "builtin", failure.message?.take(80))
                    }

                    statusText = "正在测下载器：Aria2c 8 线程…"
                    results = results + try {
                        val bps = tester.measureAria2c(primaryUrl, target.headers, connections = 8, durationMs = 2600L)
                        SpeedTestRow(
                            id = "aria2c",
                            title = "Aria2c 多线程",
                            subtitle = "8 连接并发分段下载 · 独立二进制运行",
                            bytesPerSecond = bps,
                            action = "aria2c"
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        SpeedTestRow("aria2c", "Aria2c 多线程", "本机运行失败", 0L, "aria2c", failure.message?.take(100))
                    }

                    statusText = "正在测下载器：Go 多线程加速…"
                    results = results + try {
                        val bps = tester.measureGoDownloader(primaryUrl, target.headers, durationMs = 2600L)
                        SpeedTestRow(
                            id = "go",
                            title = "Go 多线程加速（gdl）",
                            subtitle = "App 内置 Go 下载器 · 分块并发拉流",
                            bytesPerSecond = bps,
                            action = "go"
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        SpeedTestRow("go", "Go 多线程加速（gdl）", "本机运行失败", 0L, "go", failure.message?.take(100))
                    }

                    statusText = "测速完成 · 已按速度从高到低排序，点击任意一项即可使用"
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                statusText = failure.message ?: "测速中断，请重试"
            } finally {
                if (runId == myRun) testing = false
            }
        }
    }

    LaunchedEffect(sourceUrl) { if (sourceUrl.isNotBlank()) startTests() }
    BackHandler { onClose() }
    DisposableEffect(Unit) {
        onDispose { testJob?.cancel() }
    }

    val sortedResults = results.sortedWith(
        compareByDescending<SpeedTestRow> { it.error == null }.thenByDescending { it.bytesPerSecond }
    )

    val pageContent: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = androidx.compose.ui.graphics.Color.Transparent
        ) {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            scrolledContainerColor = MaterialTheme.aurora.background.copy(alpha = 0.9f)
                        ),
                        title = { Text("下载器与链路测速", style = MaterialTheme.typography.titleMedium, maxLines = 1) },
                        navigationIcon = {
                            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回解析页面")
                            }
                        },
                        actions = {
                            if (testing) {
                                TextButton(
                                    onClick = {
                                        testJob?.cancel()
                                        testing = false
                                        statusText = "已停止，上面保留已经测出来的结果"
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("停止", maxLines = 1) }
                            } else {
                                TextButton(
                                    onClick = { startTests() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("重测", maxLines = 1)
                                }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "status") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (testing) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Text(
                                statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (!testing && results.all { it.error != null } && results.isNotEmpty())
                                    MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (targetLabel.isNotBlank()) {
                                Text(
                                    "目标：$targetLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    item(key = "manual-url") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = if (manualUrl.isBlank()) sourceUrl else manualUrl,
                                onValueChange = { manualUrl = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text(if (sourceUrl.isNotBlank()) "留空自动测当前视频流，也可粘贴其他链接" else "粘贴 B站/YouTube 视频链接或 mp4 直链", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                            TextButton(
                                onClick = { startTests() },
                                enabled = manualUrl.isNotBlank() || sourceUrl.isNotBlank(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("开始测速") }
                        }
                    }

                    item(key = "sweep-modes") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("测速模式（点一下直接测）", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = { startTests(forceResolve = true) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("重新解析媒体流", maxLines = 1)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = sweepMode == 0,
                                    onClick = { if (sweepMode != 0 || !testing) startTests(modeToRun = 0) },
                                    label = { Text("下载器对比") }
                                )
                                FilterChip(
                                    selected = sweepMode == 3,
                                    onClick = { if (sweepMode != 3 || !testing) startTests(modeToRun = 3) },
                                    label = { Text("自动找最快并发") }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = sweepMode == 1,
                                    onClick = { if (sweepMode != 1 || !testing) startTests(modeToRun = 1) },
                                    label = { Text("1~16 全测") }
                                )
                                FilterChip(
                                    selected = sweepMode == 2,
                                    onClick = { if (sweepMode != 2 || !testing) startTests(modeToRun = 2) },
                                    label = { Text("1~256 全测") }
                                )
                            }
                        }
                    }

                    item(key = "order-hint") {
                        val metered = remember { tester.isMeteredNetwork() }
                        val budgetMb = remember { (tester.budgetBytes() / (1024L * 1024L)).toInt() }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (metered) "当前为移动/计费网络：测速会消耗流量，每项上限 ${budgetMb}MB（拉满即提前停止）。"
                                else "流量提醒：测速会消耗实际网络流量，每项上限约 ${budgetMb}MB（拉满即提前停止）。",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                if (sweepMode == 3) "自动找最快并发：挑几个关键并发数测一下（最多测 7 次），每次测的时长一样，大约 9 秒找出最快的连接数。"
                                else if (sweepMode == 1) "1~16 全测：从 1 到 16 个连接，每个数字都测一遍，大约 20 秒测完。"
                                else if (sweepMode == 2) "1~256 全测：1 到 256 每个数字都测。流量预估：每项上限 ${if (tester.isMeteredNetwork()) "2MB（共最多约 512MB）" else "4MB（极端全跑满上限约 1GB）"}，正常会自动快跳，实际大多约 200~400MB；测的时候上方会实时显示已用和预计总流量。可随时点右上角「停止」。"
                                else "下载器对比：分别测内置、Aria2c、Go 三个下载器的速度，一个测完再测下一个，大约 10 秒出结果。",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(sortedResults, key = { it.id }) { row ->
                        val rank = sortedResults.indexOfFirst { it.id == row.id }
                        val isFastest = row.error == null && rank == 0 && results.isNotEmpty()
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isFastest) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            row.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isFastest) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isFastest) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    "最快",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (row.error != null) {
                                        Text(
                                            "失败：${row.error}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            formatSpeedText(row.bytesPerSecond),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        row.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFastest) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (row.error == null) {
                                    Button(
                                        onClick = { onSelectDownloader(row.action) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("使用", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (useDialog) {
        Dialog(
            onDismissRequest = onClose,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) { pageContent() }
    } else {
        pageContent()
    }
}

private fun formatSpeedText(bytesPerSecond: Long): String {
    val mb = bytesPerSecond.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format("%.2f MB/s", mb)
    else String.format("%.1f KB/s", bytesPerSecond.toDouble() / 1024.0)
}
