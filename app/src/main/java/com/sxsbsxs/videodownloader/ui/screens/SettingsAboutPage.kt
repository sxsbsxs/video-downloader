package com.sxsbsxs.videodownloader.ui.screens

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
import com.sxsbsxs.videodownloader.data.settings.AppSettingsStore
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import com.sxsbsxs.videodownloader.storage.FileNameContext
import com.sxsbsxs.videodownloader.storage.FileNameTemplate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.sxsbsxs.videodownloader.data.settings.YoutubeCommandTemplate
import com.sxsbsxs.videodownloader.data.settings.YoutubePlayerClientProfile
import com.sxsbsxs.videodownloader.data.settings.YoutubePoTokenEntry
import com.sxsbsxs.videodownloader.data.settings.YoutubeDownloadSettings
import com.sxsbsxs.videodownloader.data.settings.YoutubeSettingsValidation
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpRunnerPatcher
import com.sxsbsxs.videodownloader.engine.ytdlp.YtDlpRuntimeUpdater
import com.sxsbsxs.videodownloader.ui.AppUpdateAsset
import com.sxsbsxs.videodownloader.ui.AppUpdateInstaller
import com.sxsbsxs.videodownloader.security.YoutubeCookieProfileStore
import java.util.UUID
import com.sxsbsxs.videodownloader.ui.theme.*

@Composable
internal fun SettingsAboutPage(onCopyBuildInfo: (String) -> Unit, onShowLicenses: () -> Unit) {
        SettingsGroup("应用信息", sectionId = "updates.about.info") {
            Text(
                "媒体下载器 · " + com.sxsbsxs.videodownloader.BuildConfig.VERSION_NAME,
                modifier = Modifier.fillMaxWidth().combinedClickable(
                    onClick = {},
                    onLongClick = {
                        onCopyBuildInfo("媒体下载器\nversion=" + com.sxsbsxs.videodownloader.BuildConfig.VERSION_NAME + "\nversionCode=" + com.sxsbsxs.videodownloader.BuildConfig.VERSION_CODE + "\napplicationId=" + com.sxsbsxs.videodownloader.BuildConfig.APPLICATION_ID)
                    }
                ),
                style = MaterialTheme.typography.titleMedium
            )
            Text("长按版本信息可复制构建信息。", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            InfoRow("下载引擎", "多引擎媒体解析")
            InfoRow("开源许可", "应用 GPL-3.0。")
            OutlinedButton(onClick = { onShowLicenses() }, modifier = Modifier.fillMaxWidth()) { Text("查看第三方组件许可文本") }
        }
        SettingsGroup("使用说明", sectionId = "updates.about.usage") {
            Text("请仅下载你有权访问和保存的内容。账号登录不会提升平台授予的内容权限。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
}
