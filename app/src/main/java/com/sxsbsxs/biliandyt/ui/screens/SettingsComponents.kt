package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.theme.AuroraIcons
import com.sxsbsxs.biliandyt.ui.theme.TransparentColor
import com.sxsbsxs.biliandyt.ui.theme.aurora
import com.sxsbsxs.biliandyt.ui.components.AuroraIconBadge
import com.sxsbsxs.biliandyt.ui.components.GlassCard
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class SettingsPage(val title: String, val subtitle: String, val icon: ImageVector) {
    APPEARANCE("通用与外观", "主题、启动、剪贴板、通知与界面行为", Icons.Outlined.Palette),
    DOWNLOAD("下载与存储", "保存目录、命名、并发、限速与临时文件", Icons.Outlined.Download),
    PROCESSING("默认格式与媒体处理", "画质、编码、字幕、封面与 FFmpeg", Icons.Outlined.VideoFile),
    NETWORK("网络与代理", "代理、请求头、超时与传输策略", Icons.Outlined.Wifi),
    ACCOUNTS("账号与授权", "扫码登录、网页登录、Cookie 配置与授权状态", Icons.Outlined.AccountCircle),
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
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AuroraIconBadge(icon = page.icon, size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                page.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.aurora.textPrimary
            )
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.aurora.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            AuroraIcons.ArrowRight,
            contentDescription = null,
            tint = MaterialTheme.aurora.textMuted,
            modifier = Modifier.size(16.dp)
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
    val focused = targetTitle != null && LocalSettingsSearchTarget.current?.settingTitle == targetTitle
    val colors = MaterialTheme.aurora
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
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (focused) colors.accent.copy(alpha = 0.10f) else TransparentColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AuroraIconBadge(icon = icon, size = 40.dp, selected = focused)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary
            )
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            AuroraIcons.ArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
internal fun SettingsSectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
        color = MaterialTheme.aurora.textMuted,
        modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 2.dp)
    )
}

@Composable
internal fun SettingsGroup(
    title: String,
    sectionId: String? = null,
    danger: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.aurora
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
        modifier = Modifier.fillMaxWidth().then(
            if (sectionId != null) Modifier.bringIntoViewRequester(requester) else Modifier
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Medium
            ),
            color = if (danger) colors.error else colors.textMuted,
            modifier = Modifier.padding(start = 8.dp)
        )
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            selected = focused,
            glow = focused
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(6.dp),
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
    val colors = MaterialTheme.aurora
    val focused = LocalSettingsSearchTarget.current?.settingTitle == title
    val requester = remember(title) { BringIntoViewRequester() }
    LaunchedEffect(focused) {
        if (focused) {
            kotlinx.coroutines.delay(90)
            requester.bringIntoView()
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(if (focused) colors.accent.copy(alpha = 0.10f) else TransparentColor)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            Modifier.weight(1f).alpha(if (enabled) 1f else 0.38f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary
            )
            if (detail.isNotBlank()) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.textPrimary,
                checkedTrackColor = colors.accent.copy(alpha = 0.72f),
                checkedBorderColor = colors.accent.copy(alpha = 0.45f),
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceLow,
                uncheckedBorderColor = colors.glassBorder,
                disabledCheckedTrackColor = colors.accent.copy(alpha = 0.28f),
                disabledUncheckedTrackColor = colors.glassFill
            )
        )
    }
}

@Composable
internal fun AccountStatusRow(label: String, value: String, connected: Boolean) {
    val colors = MaterialTheme.aurora
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(Dimens.d8).clip(PillShape).background(
                if (connected) colors.accent else colors.textMuted
            )
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
        Spacer(Modifier.weight(1f))
        Surface(
            shape = PillShape,
            color = if (connected) colors.accent.copy(alpha = 0.14f) else colors.glassFill,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (connected) colors.accent.copy(alpha = 0.35f) else colors.glassBorderSoft
            )
        ) {
            Text(
                value,
                modifier = Modifier.padding(horizontal = Dimens.d10, vertical = Dimens.d4),
                style = MaterialTheme.typography.labelMedium,
                color = if (connected) colors.accent else colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun InfoRow(title: String, value: String) {
    val colors = MaterialTheme.aurora
    val focused = LocalSettingsSearchTarget.current?.settingTitle == title
    val requester = remember(title) { BringIntoViewRequester() }
    LaunchedEffect(focused) {
        if (focused) {
            kotlinx.coroutines.delay(90)
            requester.bringIntoView()
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .clip(shape)
            .background(if (focused) colors.accent.copy(alpha = 0.10f) else TransparentColor)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FlowRowCompat(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.d8),
        verticalArrangement = Arrangement.spacedBy(Dimens.d8),
        content = content
    )
}
