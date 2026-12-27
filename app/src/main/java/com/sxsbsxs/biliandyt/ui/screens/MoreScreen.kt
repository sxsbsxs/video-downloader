package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sxsbsxs.biliandyt.ui.components.EditorialSectionHeader
import com.sxsbsxs.biliandyt.ui.components.InkPanel
import com.sxsbsxs.biliandyt.ui.components.MetricNumber
import com.sxsbsxs.biliandyt.ui.components.StudioEyebrow
import com.sxsbsxs.biliandyt.ui.theme.EditorialEyebrowStyle

@Composable
fun MoreScreen(
    versionName: String,
    activeCount: Int,
    completedCount: Int,
    logCount: Int,
    onOpenDownloads: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdates: () -> Unit,
    onCleanup: () -> Unit,
    onOpenCommandTemplates: () -> Unit = {},
    onOpenTerminal: () -> Unit = {},
    onOpenObserveSources: () -> Unit = {},
    onOpenOnboarding: () -> Unit = {}
) {
    var showAbout by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 0.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MoreSection("下载管理") {
            MoreActionRow(
                Icons.Outlined.Downloading, "下载队列",
                "$activeCount 项待处理任务",
                onOpenQueue, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Download, "已下载媒体",
                "$completedCount 个已完成文件",
                onOpenDownloads, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Notes, "运行日志", "$logCount 条解析与下载记录",
                onOpenLogs
            )
        }

        MoreSection("账号与工具") {
            MoreActionRow(
                Icons.Outlined.AccountCircle, "账号与 Cookie",
                "扫码登录、网页登录、Cookie 配置",
                onOpenAccounts, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.RssFeed, "订阅源监控", "追踪频道与播放列表更新",
                onOpenObserveSources, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Code, "命令模板", "常用附加参数组合",
                onOpenCommandTemplates, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Terminal, "终端", "运行诊断命令",
                onOpenTerminal
            )
        }

        MoreSection("应用") {
            MoreActionRow(
                Icons.Outlined.Settings, "设置", "外观、下载、格式、网络与高级选项",
                onOpenSettings, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Update, "更新与组件", "应用与 yt-dlp 运行时",
                onOpenUpdates, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Info, "新手引导", "重新查看功能介绍",
                onOpenOnboarding, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Info, "关于", "版本 $versionName · 开源许可",
                { showAbout = true }
            )
        }

        Text(
            "媒体下载器 · v$versionName",
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("关于媒体下载器", style = MaterialTheme.typography.headlineSmall)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Download, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column {
                                Text("媒体下载器", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "版本 $versionName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        "GPL-3.0 · 使用 Bilibili 原生解析与 yt-dlp 媒体引擎",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text("关闭") }
            },
            dismissButton = {
                TextButton(onClick = { uriHandler.openUri("https://github.com/sxsbsxs/video-downloader") }) {
                    Text("打开项目主页")
                }
            }
        )
    }
}

@Composable
private fun MoreSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 20.dp, top = 7.dp, bottom = 5.dp)
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun MoreActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showDivider: Boolean = false
) {
    Column {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            color = Color.Transparent,
            shape = RoundedCornerShape(4.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 62.dp, end = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
    }
}
