package com.sxsbsxs.videodownloader.ui.components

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.sxsbsxs.videodownloader.engine.DownloadSpeedTester
import com.sxsbsxs.videodownloader.engine.SpeedTestTarget
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * 点封面原位展开的内嵌高清播放器：1080P 视频流 + 独立音轨双流同步合流播放，支持 YouTube/B站等站点。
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

    Column(modifier = modifier.fillMaxWidth().background(Color.Black)) {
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

            val currentTarget = target
            val currentSurface = surface
            var videoPlayer by remember(currentTarget, currentSurface) { mutableStateOf<MediaPlayer?>(null) }
            var audioPlayer by remember(currentTarget, currentSurface) { mutableStateOf<MediaPlayer?>(null) }
            var prepared by remember(currentTarget, currentSurface) { mutableStateOf(false) }
            var playing by remember(currentTarget, currentSurface) { mutableStateOf(false) }
            var posMs by remember(currentTarget, currentSurface) { mutableLongStateOf(0L) }
            var durMs by remember(currentTarget, currentSurface) { mutableLongStateOf(0L) }
            var playError by remember(currentTarget, currentSurface) { mutableStateOf<String?>(null) }

            DisposableEffect(currentTarget, currentSurface) {
                var vMp: MediaPlayer? = null
                var aMp: MediaPlayer? = null
                var vReady = false
                var aReady = currentTarget?.audioUrl.isNullOrBlank()
                val tryStartBoth = {
                    val v = vMp
                    val a = aMp
                    if (v != null && vReady && aReady && currentSurface != null) {
                        runCatching {
                            if (a != null) runCatching { a.start() }
                            v.start()
                            prepared = true
                            playing = v.isPlaying
                            durMs = v.duration.coerceAtLeast(0).toLong()
                        }
                    }
                }
                if (currentTarget != null && currentSurface != null && currentSurface.isValid) {
                    runCatching {
                        val v = MediaPlayer()
                        vMp = v
                        v.setDataSource(context, Uri.parse(currentTarget.streamUrls.first()), currentTarget.headers)
                        v.setSurface(currentSurface)
                        v.setOnPreparedListener { vReady = true; tryStartBoth() }
                        v.setOnErrorListener { _, what, _ ->
                            playError = "视频解码失败（$what），不影响下载"
                            true
                        }
                        v.prepareAsync()
                        val au = currentTarget.audioUrl
                        if (!au.isNullOrBlank()) {
                            val a = MediaPlayer()
                            aMp = a
                            a.setDataSource(context, Uri.parse(au), currentTarget.headers)
                            a.setOnPreparedListener { aReady = true; tryStartBoth() }
                            a.setOnErrorListener { _, _, _ -> aReady = true; tryStartBoth(); true }
                            a.prepareAsync()
                        }
                    }.onFailure { e -> playError = e.message ?: "无法启动预览播放器" }
                }
                videoPlayer = vMp
                audioPlayer = aMp
                onDispose {
                    runCatching { vMp?.release() }
                    runCatching { aMp?.release() }
                }
            }

            LaunchedEffect(playing, prepared) {
                while (playing && prepared) {
                    val v = videoPlayer
                    if (v != null) {
                        runCatching {
                            posMs = v.currentPosition.toLong()
                            durMs = v.duration.coerceAtLeast(0).toLong()
                        }
                    }
                    delay(400L)
                }
            }

            fun seekBoth(deltaMs: Int? = null, toMs: Int? = null) {
                val v = videoPlayer ?: return
                if (!prepared) return
                runCatching {
                    val targetMs = (toMs ?: (v.currentPosition + (deltaMs ?: 0))).coerceIn(0, durMs.toInt().coerceAtLeast(1))
                    v.seekTo(targetMs)
                    audioPlayer?.let { runCatching { it.seekTo(targetMs) } }
                }
            }

            when {
                loading -> Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GoogleLoadingIndicator(size = 44.dp)
                    Text("正在读取高清预览流…", color = Color.White)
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
                            modifier = Modifier.align(Alignment.TopStart).padding(top = 12.dp, start = 16.dp, end = 48.dp)
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                        IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "关闭预览", tint = Color.White)
                        }
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0x99000000)).padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            IconButton(onClick = { seekBoth(deltaMs = -5000) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.Replay5, contentDescription = "后退5秒", tint = Color.White)
                            }
                            Box(
                                modifier = Modifier.size(52.dp).background(Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                IconButton(
                                    onClick = {
                                        val v = videoPlayer ?: return@IconButton
                                        if (!prepared) return@IconButton
                                        runCatching {
                                            if (v.isPlaying) { v.pause(); audioPlayer?.let { runCatching { it.pause() } }; playing = false }
                                            else { audioPlayer?.let { runCatching { it.start() } }; v.start(); playing = true }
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
                            IconButton(onClick = { seekBoth(deltaMs = 15000) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.Forward5, contentDescription = "快进15秒", tint = Color.White)
                            }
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
            modifier = Modifier.fillMaxWidth().background(Color(0xFF1A1A1A)).padding(horizontal = 12.dp, vertical = 6.dp)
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
