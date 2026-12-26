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
internal fun SettingsAppearancePage(context: android.content.Context, themeMode: AppThemeMode, onThemeChange: (AppThemeMode) -> Unit, dynamicColor: Boolean, onDynamicColorChange: (Boolean) -> Unit, accent: Color?, onAccentChange: (Color?) -> Unit) {
        SettingsGroup("主题模式") {
            FlowRowCompat {
                listOf(
                    AppThemeMode.LIGHT to "浅色",
                    AppThemeMode.DARK to "深色",
                    AppThemeMode.OLED to "纯黑 OLED",
                    AppThemeMode.SYSTEM to "跟随系统"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        label = { Text(label) }
                    )
                }
            }
        }
        SettingsGroup("动态取色") {
            SettingsSwitchRow("跟随系统壁纸颜色", "Android 12 及以上设备可用。", dynamicColor, onDynamicColorChange)
        }
        var checkClipboard by remember {
            mutableStateOf(context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE).getBoolean("check_clipboard", true))
        }
        SettingsGroup("首页行为") {
            SettingsSwitchRow("首页检测剪贴板链接", "首页检测到剪贴板链接时提示填入。", checkClipboard) { enabled ->
                checkClipboard = enabled
                context.getSharedPreferences("home_prefs", android.content.Context.MODE_PRIVATE).edit().putBoolean("check_clipboard", enabled).apply()
            }
        }
        SettingsGroup("强调色") {
            Text(
                if (dynamicColor) "已跟随壁纸配色，关闭动态取色后可手动选择"
                else "默认玫瑰粉",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
            FlowRowCompat {
                val options = listOf(
                    Triple("玫瑰粉 · 默认", null, "默认"),
                    Triple("樱花粉", com.sxsbsxs.biliandyt.ui.theme.AccentSakura, "樱"),
                    Triple("珊瑚红", com.sxsbsxs.biliandyt.ui.theme.AccentCoral, "珊"),
                    Triple("琥珀橙", com.sxsbsxs.biliandyt.ui.theme.AccentAmber, "橙"),
                    Triple("森林绿", com.sxsbsxs.biliandyt.ui.theme.AccentForest, "绿"),
                    Triple("青绿", com.sxsbsxs.biliandyt.ui.theme.AccentTeal, "青"),
                    Triple("天空蓝", com.sxsbsxs.biliandyt.ui.theme.AccentSky, "蓝"),
                    Triple("靛蓝", AccentIndigo, "靛"),
                    Triple("紫罗兰", com.sxsbsxs.biliandyt.ui.theme.AccentViolet, "紫")
                )
                options.forEach { (label, color, _) ->
                    val swatch = color ?: com.sxsbsxs.biliandyt.ui.theme.AccentRose
                    val isSelected = if (color == null) accent == null else accent == color
                    FilterChip(
                        selected = isSelected,
                        onClick = { onAccentChange(color) },
                        enabled = !dynamicColor,
                        shape = RoundedCornerShape(999.dp),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Surface(
                                    modifier = Modifier.size(14.dp),
                                    shape = RoundedCornerShape(999.dp),
                                    color = swatch
                                ) {}
                                Text(label)
                            }
                        }
                    )
                }
            }
        }
}
