package com.sxsbsxs.biliandyt.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import com.sxsbsxs.biliandyt.data.settings.AppSettingsStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import com.sxsbsxs.biliandyt.storage.FileNameContext
import com.sxsbsxs.biliandyt.storage.FileNameTemplate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.sxsbsxs.biliandyt.data.settings.YoutubeCommandTemplate
import com.sxsbsxs.biliandyt.data.settings.YoutubePlayerClientProfile
import com.sxsbsxs.biliandyt.data.settings.YoutubePoTokenEntry
import com.sxsbsxs.biliandyt.data.settings.YoutubeDownloadSettings
import com.sxsbsxs.biliandyt.data.settings.YoutubeSettingsValidation
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpRunnerPatcher
import com.sxsbsxs.biliandyt.engine.ytdlp.YtDlpRuntimeUpdater
import com.sxsbsxs.biliandyt.ui.AppUpdateAsset
import com.sxsbsxs.biliandyt.ui.AppUpdateInstaller
import com.sxsbsxs.biliandyt.security.YoutubeCookieProfileStore
import java.util.UUID
import com.sxsbsxs.biliandyt.ui.theme.*

@Composable
internal fun SettingsAccountsPage(biliCookieSaved: Boolean, biliAccountName: String?, biliAccountFace: String?, onBiliLogin: () -> Unit, youtubeCookieSaved: Boolean, youtubeAccountName: String?, youtubeAccountHandle: String?, youtubeAccountAvatar: String?, onImportYoutubeBackup: () -> Unit, onYoutubeLogin: () -> Unit, onManageYoutubeCookies: () -> Unit, onClearAccount: (String) -> Unit) {
        SettingsGroup("登录与授权") {
            Button(onClick = onBiliLogin, modifier = Modifier.fillMaxWidth()) {
                Text("打开多平台扫码登录中心")
            }
            AccountStatusRow("扫码登录状态", when { !biliCookieSaved -> "未配置"; !biliAccountName.isNullOrBlank() -> "已授权 · $biliAccountName"; else -> "凭证已保存" }, biliCookieSaved)
            if (biliCookieSaved && !biliAccountName.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!biliAccountFace.isNullOrBlank()) {
                        AsyncImage(
                            model = biliAccountFace,
                            contentDescription = "账号头像",
                            modifier = Modifier.size(42.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text(biliAccountName.orEmpty(), style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface)
                }
            }
            if (biliCookieSaved) {
                TextButton(onClick = { onClearAccount("bili") }, modifier = Modifier.fillMaxWidth()) {
                    Text("退出扫码登录并清除凭证")
                }
            }
        }
        SettingsGroup("网页 Cookie 登录") {
            AccountStatusRow("网页登录状态", when { !youtubeCookieSaved -> "未配置"; !youtubeAccountName.isNullOrBlank() -> "已授权 · $youtubeAccountName"; else -> "凭证已保存" }, youtubeCookieSaved)
            if (youtubeCookieSaved && !youtubeAccountName.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!youtubeAccountAvatar.isNullOrBlank()) {
                        AsyncImage(
                            model = youtubeAccountAvatar,
                            contentDescription = "网页登录账号头像",
                            modifier = Modifier.size(42.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(youtubeAccountName.orEmpty(), style = MaterialTheme.typography.titleSmall)
                        youtubeAccountHandle?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { onImportYoutubeBackup() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("导入网页登录 Cookie 备份") }
            Text("凭证使用 Android Keystore 加密保存在本机。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onYoutubeLogin, modifier = Modifier.fillMaxWidth()) {
                Text(if (youtubeCookieSaved) "新建或更新 Cookie 配置" else "开始网页 Cookie 登录")
            }
            OutlinedButton(onClick = onManageYoutubeCookies, modifier = Modifier.fillMaxWidth()) {
                Text("管理已保存的 Cookie")
            }
            if (youtubeCookieSaved) {
                TextButton(onClick = { onClearAccount("youtube") }, modifier = Modifier.fillMaxWidth()) {
                    Text("清除网页登录 Cookie")
                }
            }
        }
}
