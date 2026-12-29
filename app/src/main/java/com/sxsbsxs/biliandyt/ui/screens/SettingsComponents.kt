package com.sxsbsxs.biliandyt.ui.screens

import com.sxsbsxs.biliandyt.ui.theme.PillShape
import com.sxsbsxs.biliandyt.ui.theme.AppShapes
import com.sxsbsxs.biliandyt.ui.theme.Dimens
import com.sxsbsxs.biliandyt.ui.theme.Spacing
import com.sxsbsxs.biliandyt.ui.theme.AppRadii
import com.sxsbsxs.biliandyt.ui.components.SectionCard
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
    val shape = settingsSegmentShape(first, last)
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = Dimens.d64)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.d16, vertical = Dimens.d8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.d14)
    ) {
        Icon(
            page.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Dimens.d24)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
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
            modifier = Modifier.size(Dimens.d20)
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
            .heightIn(min = Dimens.d64)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (focused) Modifier.border(BorderStroke(Dimens.d1, MaterialTheme.colorScheme.primary), shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.d16, vertical = Dimens.d8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.d14)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Dimens.d24))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(Dimens.d20))
    }
}

private fun settingsSegmentShape(first: Boolean, last: Boolean): RoundedCornerShape {
    val outer = AppRadii.large
    val inner = AppRadii.small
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
        modifier = Modifier.padding(start = Dimens.d16, top = Dimens.d10, bottom = Dimens.d2)
    )
}

@Composable
internal fun SettingsGroup(
    title: String,
    sectionId: String? = null,
    danger: Boolean = false,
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
    SectionCard(
        modifier = Modifier.then(
            if (sectionId != null) Modifier.bringIntoViewRequester(requester) else Modifier
        ),
        title = title,
        borderColor = if (danger) MaterialTheme.colorScheme.error else if (focused) MaterialTheme.colorScheme.primary else null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.tight),
            content = content
        )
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
    val shape = AppShapes.small
    Row(
        Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .heightIn(min = Dimens.d48)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (focused) Modifier.border(BorderStroke(Dimens.d1, MaterialTheme.colorScheme.primary), shape) else Modifier)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = Dimens.d12, vertical = Dimens.d8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.d10)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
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
        Modifier.fillMaxWidth().heightIn(min = Dimens.d48).padding(horizontal = Dimens.d6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.d10)
    ) {
        Box(
            Modifier.size(Dimens.d8).clip(PillShape).background(
                if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        )
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Surface(
            shape = PillShape,
            color = if (connected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                value,
                modifier = Modifier.padding(horizontal = Dimens.d10, vertical = Dimens.d4),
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
    val shape = AppShapes.small
    Column(
        modifier = Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (focused) Modifier.border(BorderStroke(Dimens.d1, MaterialTheme.colorScheme.primary), shape) else Modifier)
            .padding(horizontal = Dimens.d12, vertical = Dimens.d8),
        verticalArrangement = Arrangement.spacedBy(Dimens.d3)
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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