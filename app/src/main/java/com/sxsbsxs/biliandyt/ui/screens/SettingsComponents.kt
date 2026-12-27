package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal enum class SettingsPage(val title: String, val subtitle: String, val icon: ImageVector) {
    APPEARANCE("通用与外观", "主题、启动、剪贴板、通知与界面行为", Icons.Outlined.Palette),
    DOWNLOAD("下载与存储", "保存目录、命名、并发、限速与临时文件", Icons.Outlined.Download),
    PROCESSING("默认格式与媒体处理", "画质、编码、字幕、封面与 FFmpeg", Icons.Outlined.VideoFile),
    NETWORK("网络、代理与账号认证", "代理、请求头、扫码登录与 Cookie", Icons.Outlined.Wifi),
    ADVANCED("运行时与高级", "yt-dlp、aria2c、PO Token、参数与备份", Icons.Outlined.Tune),
    QUEUE("队列与历史", "任务并发、执行策略、历史保留与清理", Icons.Outlined.Folder),
    UPDATING("更新与关于", "应用、yt-dlp 版本、许可与权限", Icons.Outlined.Update)
}
internal data class SettingsSearchTarget(val sectionId: String? = null, val settingTitle: String? = null)
internal val LocalSettingsSearchTarget = staticCompositionLocalOf<SettingsSearchTarget?> { null }

@Composable
internal fun SettingsEntry(
    page: SettingsPage,
    summary: String,
    first: Boolean = false,
    last: Boolean = false,
    onClick: () -> Unit
) {
    val shape = settingsSegmentShape(first, last)
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            page.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(page.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun SettingsRootActionRow(
    title: String,
    summary: String,
    icon: ImageVector,
    first: Boolean = false,
    last: Boolean = false,
    targetTitle: String? = null,
    onClick: () -> Unit
) {
    val shape = settingsSegmentShape(first, last)
    val focused = targetTitle != null && LocalSettingsSearchTarget.current?.settingTitle == targetTitle
    val requester = remember(title) { BringIntoViewRequester() }
    LaunchedEffect(focused) {
        if (focused) {
            kotlinx.coroutines.delay(90)
            requester.bringIntoView()
        }
    }
    Row(
        Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (focused) Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary), shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
    }
}

private fun settingsSegmentShape(first: Boolean, last: Boolean): RoundedCornerShape {
    val outer = 20.dp
    val inner = 4.dp
    return RoundedCornerShape(
        topStart = if (first) outer else inner,
        topEnd = if (first) outer else inner,
        bottomEnd = if (last) outer else inner,
        bottomStart = if (last) outer else inner
    )
}
@Composable
internal fun SettingsSectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp)
    )
}

@Composable
internal fun SettingsHeroCard(
    defaultQuality: String,
    themeLabel: String,
    accountSummary: String
) {
    val qualityLabel = if (defaultQuality.equals("BEST", ignoreCase = true)) {
        "最佳画质"
    } else {
        defaultQuality
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileStat("默认画质", qualityLabel, Modifier.weight(1f))
            StatDivider()
            ProfileStat("外观", themeLabel, Modifier.weight(1f))
            StatDivider()
            ProfileStat("登录凭证", accountSummary, Modifier.weight(1.15f))
        }
    }
}

@Composable
private fun StatDivider() {
    Box(
        Modifier.padding(horizontal = 7.dp).width(1.dp).height(26.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f))
    )
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
internal fun SettingsGroup(
    title: String,
    sectionId: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val searchTarget = LocalSettingsSearchTarget.current
    val focused = sectionId != null && searchTarget?.sectionId == sectionId
    val requester = remember(sectionId) { BringIntoViewRequester() }
    LaunchedEffect(focused) {
        if (focused) {
            kotlinx.coroutines.delay(90)
            requester.bringIntoView()
        }
    }
    Column(
        modifier = Modifier.then(
            if (sectionId != null) Modifier.bringIntoViewRequester(requester) else Modifier
        ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, end = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = if (focused) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(3.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content
            )
        }
    }
}
@Composable
internal fun SettingsSwitchRow(
    title: String,
    detail: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val focused = LocalSettingsSearchTarget.current?.settingTitle == title
    val requester = remember(title) { BringIntoViewRequester() }
    LaunchedEffect(focused) {
        if (focused) {
            kotlinx.coroutines.delay(90)
            requester.bringIntoView()
        }
    }
    val shape = RoundedCornerShape(4.dp)
    Row(
        Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (focused) Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary), shape) else Modifier)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (detail.isNotBlank()) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedBorderColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                disabledUncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledUncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}
@Composable
internal fun AccountStatusRow(label: String, value: String, connected: Boolean) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(8.dp).clip(RoundedCornerShape(999.dp)).background(
                if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        )
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (connected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                value,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (connected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun InfoRow(title: String, value: String) {
    val focused = LocalSettingsSearchTarget.current?.settingTitle == title
    val requester = remember(title) { BringIntoViewRequester() }
    LaunchedEffect(focused) {
        if (focused) {
            kotlinx.coroutines.delay(90)
            requester.bringIntoView()
        }
    }
    val shape = RoundedCornerShape(4.dp)
    Column(
        modifier = Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (focused) Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary), shape) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FlowRowCompat(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}