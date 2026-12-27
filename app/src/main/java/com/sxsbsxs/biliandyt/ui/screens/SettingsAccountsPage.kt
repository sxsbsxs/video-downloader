package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
internal fun SettingsAccountsPage(
    biliCookieSaved: Boolean,
    biliAccountName: String?,
    biliAccountFace: String?,
    onBiliLogin: () -> Unit,
    useCookies: Boolean,
    onUseCookiesChange: (Boolean) -> Unit,
    youtubeCookieSaved: Boolean,
    youtubeAccountName: String?,
    youtubeAccountHandle: String?,
    youtubeAccountAvatar: String?,
    onImportYoutubeBackup: () -> Unit,
    onYoutubeLogin: () -> Unit,
    onManageYoutubeCookies: () -> Unit,
    onClearAccount: (String) -> Unit
) {
    val sectionRequester = remember { BringIntoViewRequester() }
    val sectionTarget = LocalSettingsSearchTarget.current
    LaunchedEffect(sectionTarget) {
        if (sectionTarget == "network.accounts") {
            kotlinx.coroutines.delay(90)
            sectionRequester.bringIntoView()
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(sectionRequester),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsGroup("Cookie 使用", sectionId = "network.cookie") {
            SettingsSwitchRow(
                "在解析与下载中使用 Cookie",
                "按来源域名匹配已启用的凭证；关闭后不向下载引擎提供 Cookie。",
                useCookies
            ) { onUseCookiesChange(it) }
        }

        AuthMethodCard(
            icon = Icons.Outlined.QrCodeScanner,
            title = "扫码登录",
            subtitle = "选择平台，使用对应的官方手机客户端确认授权。"
        ) {
            AccountStatusBadge(
                label = if (biliCookieSaved) "凭证已保存" else "尚未授权",
                active = biliCookieSaved
            )
            if (biliCookieSaved && !biliAccountName.isNullOrBlank()) {
                AccountIdentityRow(
                    name = biliAccountName,
                    avatar = biliAccountFace,
                    detail = "扫码授权账号"
                )
            } else {
                Text(
                    "授权后可在支持的平台使用已保存的登录状态。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onBiliLogin,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (biliCookieSaved) "管理扫码授权" else "选择平台并扫码登录")
            }
            if (biliCookieSaved) {
                TextButton(
                    onClick = { onClearAccount("bili") },
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("退出扫码登录")
                }
            }
        }

        AuthMethodCard(
            icon = Icons.Outlined.Web,
            title = "网页 Cookie 登录",
            subtitle = "在内置浏览器登录账号，再将网站 Cookie 安全保存在本机。"
        ) {
            AccountStatusBadge(
                label = if (youtubeCookieSaved) "Cookie 已保存" else "尚未登录",
                active = youtubeCookieSaved
            )
            if (youtubeCookieSaved && !youtubeAccountName.isNullOrBlank()) {
                AccountIdentityRow(
                    name = youtubeAccountName,
                    avatar = youtubeAccountAvatar,
                    detail = youtubeAccountHandle
                )
            } else {
                Text(
                    "可登录 YouTube 等网站，也可以导入已有的 Cookie 备份文件。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onYoutubeLogin,
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                ) {
                    Icon(Icons.Outlined.Web, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (youtubeCookieSaved) "更新登录" else "网页登录")
                }
                FilledTonalButton(
                    onClick = onManageYoutubeCookies,
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                ) {
                    Text("管理 Cookie")
                }
            }
            TextButton(
                onClick = onImportYoutubeBackup,
                modifier = Modifier.align(Alignment.Start)
            ) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("导入 Cookie 备份")
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.Security,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "登录凭证使用 Android Keystore 加密保存在本机。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (youtubeCookieSaved) {
                TextButton(
                    onClick = { onClearAccount("youtube") },
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("清除网页登录 Cookie")
                }
            }
        }
    }
}

@Composable
private fun AuthMethodCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(13.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun AccountStatusBadge(label: String, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AccountIdentityRow(name: String, avatar: String?, detail: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!avatar.isNullOrBlank()) {
            AsyncImage(
                model = avatar,
                contentDescription = "账号头像",
                modifier = Modifier.size(38.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            if (!detail.isNullOrBlank()) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
