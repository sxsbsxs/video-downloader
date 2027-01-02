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
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Terminal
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
import androidx.compose.ui.unit.sp
import com.sxsbsxs.biliandyt.ui.components.AuroraEyebrow
import com.sxsbsxs.biliandyt.ui.components.AuroraGlowDot
import com.sxsbsxs.biliandyt.ui.components.AuroraIconBadge
import com.sxsbsxs.biliandyt.ui.components.GlassCard
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import com.sxsbsxs.biliandyt.ui.theme.aurora

@Composable
fun MoreScreen(
    versionName: String,
    activeCount: Int,
    completedCount: Int,
    logCount: Int,
    onOpenDownloads: () -> Unit,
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
    val colors = MaterialTheme.aurora
    var showAbout by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 34.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        MoreHeaderCard(versionName, activeCount, completedCount, logCount, onOpenDownloads, onOpenLogs)

        MoreSection("工作台") {
            MoreActionRow(
                AuroraIcons.Settings, "设置", "外观、下载、网络与引擎偏好",
                onOpenSettings, showDivider = true
            )
            MoreActionRow(
                Icons.AutoMirrored.Outlined.Notes, "运行日志", "解析与下载记录",
                onOpenLogs
            )
        }

        MoreSection("来源与自动化") {
            MoreActionRow(
                Icons.Outlined.RssFeed, "订阅源监控", "追踪频道与播放列表更新",
                onOpenObserveSources, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.AccountCircle, "账号与授权", "扫码登录、网页授权与 Cookie",
                onOpenAccounts
            )
        }

        MoreSection("高级工具") {
            MoreActionRow(
                Icons.Outlined.Code, "命令模板", "常用附加参数组合",
                onOpenCommandTemplates, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Terminal, "终端", "运行诊断命令",
                onOpenTerminal
            )
        }

        MoreSection("应用与系统") {
            MoreActionRow(
                Icons.Outlined.Update, "更新与组件", "应用与 yt-dlp 运行时",
                onOpenUpdates, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.School, "新手引导", "重新查看功能介绍与初始偏好",
                onOpenOnboarding, showDivider = true
            )
            MoreActionRow(
                Icons.Outlined.Info, "关于", "版本 $versionName · 开源许可",
                { showAbout = true }
            )
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = colors.backgroundAlt,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AuroraEyebrow("ABOUT", color = colors.accent.copy(alpha = 0.82f))
                    Text("关于媒体下载器", style = MaterialTheme.typography.headlineSmall)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.glassFill,
                        border = BorderStroke(1.dp, colors.glassBorderSoft)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                                    .background(colors.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    AuroraIcons.SparkFilled, contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text("媒体下载器", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    "版本 $versionName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                    Text(
                        "GPL-3.0 · Cookie 与 PO Token 流程适配自 YTDLnis",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text("关闭", color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { uriHandler.openUri("https://github.com/sxsbsxs/video-downloader") }) {
                    Text("打开项目主页", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun MoreHeaderCard(
    versionName: String,
    activeCount: Int,
    completedCount: Int,
    logCount: Int,
    onOpenDownloads: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val colors = MaterialTheme.aurora
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        glow = activeCount > 0
    ) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(15.dp))
                        .background(colors.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        AuroraIcons.SparkFilled, contentDescription = null,
                        tint = colors.accent, modifier = Modifier.size(23.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AuroraEyebrow("AURORA HUB", color = colors.accent.copy(alpha = 0.82f))
                    Text(
                        "媒体下载器",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.glassFill,
                    border = BorderStroke(1.dp, colors.glassBorderSoft)
                ) {
                    Text(
                        "v$versionName",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderMetric(
                    value = activeCount.toString(),
                    label = "活动任务",
                    dotColor = if (activeCount > 0) colors.accent else colors.textMuted,
                    onClick = onOpenDownloads,
                    modifier = Modifier.weight(1f)
                )
                HeaderMetricDivider()
                HeaderMetric(
                    value = completedCount.toString(),
                    label = "已完成",
                    dotColor = colors.success,
                    onClick = onOpenDownloads,
                    modifier = Modifier.weight(1f)
                )
                HeaderMetricDivider()
                HeaderMetric(
                    value = logCount.toString(),
                    label = "日志",
                    dotColor = colors.accentViolet,
                    onClick = onOpenLogs,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeaderMetric(
    value: String,
    label: String,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.aurora
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 4.dp, horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(dotColor))
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
    }
}

@Composable
private fun HeaderMetricDivider() {
    Box(Modifier.padding(horizontal = 10.dp).width(1.dp).height(38.dp).background(MaterialTheme.aurora.glassBorderSoft))
}

@Composable
private fun MoreSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.aurora
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(start = 6.dp)
        ) {
            AuroraGlowDot(color = colors.accent, size = 4.dp)
            Text(
                title,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.4.sp),
                color = colors.textSecondary
            )
        }
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), content = content)
        }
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
    val colors = MaterialTheme.aurora
    Column {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AuroraIconBadge(icon = icon, size = 42.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                AuroraIcons.ArrowRight, contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 62.dp, end = 10.dp),
                color = colors.glassBorderSoft
            )
        }
    }
}
