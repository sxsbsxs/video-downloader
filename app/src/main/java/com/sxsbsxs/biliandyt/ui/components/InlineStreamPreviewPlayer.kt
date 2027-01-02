package com.sxsbsxs.biliandyt.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forward5
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay5
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sxsbsxs.biliandyt.engine.DownloadSpeedTester
import com.sxsbsxs.biliandyt.engine.SpeedTestTarget
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * 点封面原位展开的内嵌视频播放器：支持 YouTube、B站及其他能解析出媒体流的站点。
 * 视觉对齐参考：深色画面 + 5 秒快退 / 大圆播放暂停 / 15 秒快进 + 进度条与时间。
 */
@Composable
fun InlineStreamPreviewPlayer(
    sourceUrl: String,
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var retryTick by remember { mutableIntStateOf(0) }
    var loading by remember(sourceUrl, retryTick) { mutableStateOf(true) }
    var target by remember(sourceUrl, retryTick) { mutableStateOf<SpeedTestTarget?>(null) }
    var loadError by remember(sourceUrl, retryTick) { mutableStateOf<String?>(null) }
    var surface by remember { mutableStateOf<Surface?>(null) }

    LaunchedEffect(sourceUrl, retryTick) {
        loading = true
        loadError = null
        target = null
        runCatching {
            val isBili = sourceUrl.contains("bilibili.com") || sourceUrl.contains("b23.tv")
            DownloadSpeedTester(context.applicationContext)
                .resolveTarget(sourceUrl, "1080P", isBili, previewWithAudio = true)
        }.onSuccess {
            if (it.streamUrls.isNotEmpty()) target = it else loadError = "没有拿到可播放的视频流地址"
        }.onFailure { e ->
            loadError = (e.message ?: e.toString()).take(140)
        }
        loading = false
    }

    Column(modifier = modifier.fillMaxWidth().background(Color.Black), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                        holder.addCallback(object : SurfaceHolder.Callback {
                            override fun surfaceCreated(h: SurfaceHolder) { surface = h.surface }
                            override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hgt: Int) { surface = h.surface }
                            override fun surfaceDestroyed(h: SurfaceHolder) { surface = null }
                        })
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // 播放器生命周期绑定媒体流与画面 Surface
            val currentTarget = target
            val currentSurface = surface
            var playerRef by remember(currentTarget, currentSurface) { mutableStateOf<MediaPlayer?>(null) }
            var prepared by remember(currentTarget, currentSurface) { mutableStateOf(false) }
            var playing by remember(currentTarget, currentSurface) { mutableStateOf(false) }
            var posMs by remember(currentTarget, currentSurface) { mutableLongStateOf(0L) }
            var durMs by remember(currentTarget, currentSurface) { mutableLongStateOf(0L) }
            var playError by remember(currentTarget, currentSurface) { mutableStateOf<String?>(null) }

            DisposableEffect(currentTarget, currentSurface) {
                var player: MediaPlayer? = null
                if (currentTarget != null && currentSurface != null && currentSurface.isValid) {
                    runCatching {
                        val mp = MediaPlayer()
                        player = mp
                        mp.setDataSource(context, Uri.parse(currentTarget.streamUrls.first()), currentTarget.headers)
                        mp.setSurface(currentSurface)
                        mp.setOnPreparedListener { m ->
                            runCatching {
                                m.start()
                                prepared = true
                                playing = m.isPlaying
                                durMs = m.duration.coerceAtLeast(0).toLong()
                            }
                        }
                        mp.setOnErrorListener { _, what, _ ->
                            playError = "播放器解码失败（代码 $what），不影响正常下载"
                            true
                        }
                        mp.prepareAsync()
                    }.onFailure { e ->
                        playError = e.message ?: "无法启动预览播放器"
                    }
                }
                playerRef = player
                onDispose { runCatching { player?.release() } }
            }

            LaunchedEffect(playing, prepared) {
                while (playing && prepared) {
                    val mp = playerRef
                    if (mp != null) {
                        runCatching {
                            posMs = mp.currentPosition.toLong()
                            durMs = mp.duration.coerceAtLeast(0).toLong()
                        }
                    }
                    delay(400L)
                }
            }

            when {
                loading -> Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GoogleLoadingIndicator(size = 44.dp)
                    Text("正在读取预览视频流…", color = Color.White)
                }
                loadError != null -> Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(loadError.orEmpty(), color = Color(0xFFFFB4AB))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(onClick = { retryTick += 1 }) { Text("重试") }
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(sourceUrl)))
                            }
                        }) { Text("浏览器观看", color = Color.White) }
                        TextButton(onClick = onClose) { Text("收起", color = Color.White) }
                    }
                }
                else -> {
                    if (!prepared && playError == null) {
                        GoogleLoadingIndicator(size = 40.dp)
                    }
                    playError?.let { msg ->
                        Text(
                            msg,
                            color = Color(0xFFFFDAD6),
                            modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 76.dp, start = 16.dp, end = 48.dp)
                        )
                    }
                    // 右上角关闭预览回到封面
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                        IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "关闭预览", tint = Color.White)
                        }
                    }
                    // 底部 YTDLnis 同款控制区：5s快退 · 大圆播放暂停 · 15s快进
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0x99000000)).padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            IconButton(
                                onClick = {
                                    val mp = playerRef
                                    if (mp != null && prepared) runCatching { mp.seekTo((mp.currentPosition - 5000).coerceAtLeast(0)) }
                                },
                                modifier = Modifier.size(48.dp)
                            ) { Icon(Icons.Outlined.Replay5, contentDescription = "后退5秒", tint = Color.White) }
                            Box(
                                modifier = Modifier.size(52.dp).background(Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                IconButton(
                                    onClick = {
                                        val mp = playerRef
                                        if (mp != null && prepared) {
                                            runCatching {
                                                if (mp.isPlaying) { mp.pause(); playing = false }
                                                else { mp.start(); playing = true }
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Icon(
                                        if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = if (playing) "暂停" else "播放",
                                        tint = Color.Black
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val mp = playerRef
                                    if (mp != null && prepared) runCatching { mp.seekTo((mp.currentPosition + 15000).coerceAtMost(durMs.toInt()).coerceAtLeast(0)) }
                                },
                                modifier = Modifier.size(48.dp)
                            ) { Icon(Icons.Outlined.Forward5, contentDescription = "快进15秒", tint = Color.White) }
                        }
                        LinearProgressIndicator(
                            progress = { if (durMs > 0L) (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f) else 0f },
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White,
                            trackColor = Color(0x44FFFFFF)
                        )
                        Text(
                            "${formatTimeLabel(posMs / 1000)}  ·  ${formatTimeLabel(durMs / 1000)}",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = title,
            color = Color.White,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            maxLines = 1,
            modifier = Modifier.background(Color(0xFF1A1A1A), RoundedCornerShape(0.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

private fun formatTimeLabel(totalSec: Long): String {
    val s = totalSec.coerceAtLeast(0L)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
    else String.format(Locale.US, "%02d:%02d", m, sec)
}
