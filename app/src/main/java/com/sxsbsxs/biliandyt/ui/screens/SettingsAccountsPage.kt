package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
    youtubeCookieSaved: Boolean,
    youtubeAccountName: String?,
    youtubeAccountHandle: String?,
    youtubeAccountAvatar: String?,
    onImportYoutubeBackup: () -> Unit,
    onYoutubeLogin: () -> Unit,
    onManageYoutubeCookies: () -> Unit,
    onClearAccount: (String) -> Unit
) {
    SettingsGroup("扫码登录", sectionId = "network.accounts.qr") {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Outlined.QrCodeScanner,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("平台扫码授权", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "通过平台官方客户端确认登录。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AccountStatusBadge(
                label = if (biliCookieSaved) "已授权" else "未登录",
                active = biliCookieSaved
            )
        }
        if (biliCookieSaved && !biliAccountName.isNullOrBlank()) {
            AccountIdentityRow(
                name = biliAccountName,
                avatar = biliAccountFace,
                detail = "扫码授权账号"
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onBiliLogin,
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (biliCookieSaved) "管理授权" else "选择平台并扫码")
            }
            Spacer(Modifier.weight(1f))
            if (biliCookieSaved) {
                TextButton(
                    onClick = { onClearAccount("bili") },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("退出")
                }
            }
        }
    }

    SettingsGroup("网页 Cookie", sectionId = "network.accounts.web") {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Outlined.Web,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("网页登录", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "在应用内浏览器登录，再加密保存网站 Cookie。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AccountStatusBadge(
                label = if (youtubeCookieSaved) "已保存" else "未登录",
                active = youtubeCookieSaved
            )
        }
        if (youtubeCookieSaved && !youtubeAccountName.isNullOrBlank()) {
            AccountIdentityRow(
                name = youtubeAccountName,
                avatar = youtubeAccountAvatar,
                detail = youtubeAccountHandle
            )
        }
        FlowRowCompat {
            Button(
                onClick = onYoutubeLogin,
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Icon(Icons.Outlined.Web, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (youtubeCookieSaved) "更新登录" else "网页登录")
            }
            FilledTonalButton(
                onClick = onManageYoutubeCookies,
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text("管理 Cookie")
            }
            OutlinedButton(
                onClick = onImportYoutubeBackup,
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("导入备份")
            }
            if (youtubeCookieSaved) {
                TextButton(
                    onClick = { onClearAccount("youtube") },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text("退出登录")
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(
                Icons.Outlined.Security,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Cookie 凭证由 Android Keystore 加密保存在本机，不会进入设置备份。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
