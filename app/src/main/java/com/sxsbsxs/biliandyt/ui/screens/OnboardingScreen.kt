package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sxsbsxs.biliandyt.ui.components.SectionCard
import com.sxsbsxs.biliandyt.ui.theme.AppThemeMode
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.Spacing
import kotlinx.coroutines.launch

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    defaultQuality: String,
    onDefaultQualityChange: (String) -> Unit,
    wifiOnly: Boolean,
    onWifiOnlyChange: (Boolean) -> Unit,
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit,
    onBiliLogin: () -> Unit,
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val pageLabels = listOf("功能介绍", "默认偏好", "账号与授权")

    Scaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = Spacing.comfortable, vertical = Spacing.compact),
            verticalArrangement = Arrangement.spacedBy(Spacing.regular)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        com.sxsbsxs.biliandyt.ui.theme.AuroraIcons.SparkFilled, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(Spacing.regular))
                Column(Modifier.weight(1f)) {
                    Text("媒体下载器", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "快速设置 ${pagerState.currentPage + 1} / 3 · ${pageLabels[pagerState.currentPage]}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (pagerState.currentPage < 2) {
                    TextButton(onClick = onFinish, modifier = Modifier.heightIn(min = 48.dp)) { Text("跳过") }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { page ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = Spacing.tight),
                    verticalArrangement = Arrangement.spacedBy(Spacing.comfortable)
                ) {
                    when (page) {
                        0 -> WelcomePage()
                        1 -> PreferencesPage(
                            defaultQuality = defaultQuality,
                            onDefaultQualityChange = onDefaultQualityChange,
                            wifiOnly = wifiOnly,
                            onWifiOnlyChange = onWifiOnlyChange,
                            themeMode = themeMode,
                            onThemeChange = onThemeChange
                        )
                        2 -> AccountPage(onBiliLogin = onBiliLogin)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = Spacing.compact, bottom = Spacing.tight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.tight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { index ->
                        val active = pagerState.currentPage == index
                        val width by animateDpAsState(if (active) 24.dp else 8.dp, label = "onboarding-dot")
                        Box(
                            Modifier.size(width = width, height = 8.dp).background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape
                            )
                        )
                    }
                }
                if (pagerState.currentPage > 0) {
                    TextButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("上一步") }
                    Spacer(Modifier.width(Spacing.tight))
                }
                Button(
                    onClick = {
                        if (pagerState.currentPage < 2) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else onFinish()
                    },
                    modifier = Modifier.height(48.dp),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Text(if (pagerState.currentPage < 2) "下一步" else "开始使用", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(Spacing.compact))
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.comfortable)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.compact)) {
            Text("粘贴链接，即可下载", style = MaterialTheme.typography.headlineSmall)
            Text(
                "支持哔哩哔哩、YouTube 及其他 yt-dlp 支持的网站；可直接粘贴分享文本自动提取链接。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SectionCard(title = "你能做什么") {
            FeatureRow(
                icon = Icons.Outlined.Download,
                title = "自选画质或仅提取音频",
                detail = "支持分段并发下载、自动调用 FFmpeg 合并与批量解析合集。"
            )
            FeatureRow(
                icon = Icons.Outlined.Settings,
                title = "下载前可调本次选项",
                detail = "在格式页临时调整字幕、封面、容器与编码，不改全局默认。"
            )
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, detail: String) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.d12)
    ) {
        Box(
            Modifier.size(44.dp).clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PreferencesPage(
    defaultQuality: String,
    onDefaultQualityChange: (String) -> Unit,
    wifiOnly: Boolean,
    onWifiOnlyChange: (Boolean) -> Unit,
    themeMode: AppThemeMode,
    onThemeChange: (AppThemeMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.comfortable)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.tight)) {
            Text("默认下载偏好", style = MaterialTheme.typography.headlineSmall)
            Text("之后可随时在「设置」中修改。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SectionCard(title = "默认画质", supportingText = "粘贴链接后的默认清晰度偏好") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.compact)) {
                listOf("2160P" to "2160P", "1080P" to "1080P", "720P" to "720P", "BEST" to "最佳").forEach { (value, label) ->
                    OptionPill(label, defaultQuality == value, { onDefaultQualityChange(value) }, Modifier.weight(1f))
                }
            }
        }

        SectionCard(title = "流量保护") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                    Text("仅在 Wi-Fi 下下载", style = MaterialTheme.typography.bodyLarge)
                    Text("使用移动网络时自动暂停下载任务", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = wifiOnly, onCheckedChange = onWifiOnlyChange)
            }
        }

        SectionCard(title = "外观主题") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.compact)) {
                listOf(
                    AppThemeMode.SYSTEM to "跟随系统",
                    AppThemeMode.LIGHT to "浅色",
                    AppThemeMode.DARK to "深色"
                ).forEach { (mode, label) ->
                    OptionPill(label, themeMode == mode, { onThemeChange(mode) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun OptionPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = PillShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.tight)) {
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun AccountPage(onBiliLogin: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.comfortable)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.compact)) {
            Text("账号与授权（可选）", style = MaterialTheme.typography.headlineSmall)
            Text(
                "不登录也可以直接下载公开内容；登录主要用于解锁高码率、会员清晰度或私享内容。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SectionCard(title = "扫码登录中心") {
            Text(
                "支持哔哩哔哩、YouTube 等多平台扫码或网页授权。凭证加密保存在本机，不会上传到第三方服务器。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onBiliLogin,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = PillShape
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.compact))
                Text("打开扫码登录中心")
            }
        }
        Text(
            "请仅下载你有权保存的内容，并遵守来源平台的使用条款。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
