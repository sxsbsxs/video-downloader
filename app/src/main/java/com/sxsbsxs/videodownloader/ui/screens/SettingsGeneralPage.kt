package com.sxsbsxs.videodownloader.ui.screens

import com.sxsbsxs.videodownloader.ui.theme.Dimens
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sxsbsxs.videodownloader.data.settings.AppGeneralPreferences

@Composable
internal fun SettingsGeneralPage(
    preferences: AppGeneralPreferences,
    onPreferencesChange: (AppGeneralPreferences) -> Unit,
    completionNotifications: Boolean,
    onCompletionNotificationsChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val notificationsEnabled = remember(context) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val batteryManager = remember(context) {
        context.getSystemService(PowerManager::class.java)
    }
    val batteryOptimizationIgnored = remember(context, batteryManager) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            batteryManager?.isIgnoringBatteryOptimizations(context.packageName) == true
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    SettingsGroup("启动与界面行为", sectionId = "general.startup") {
        Text("启动后显示", style = MaterialTheme.typography.bodyMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = preferences.startupDestination == "HOME",
                onClick = {
                    onPreferencesChange(preferences.copy(startupDestination = "HOME"))
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                label = { Text("首页") }
            )
            SegmentedButton(
                selected = preferences.startupDestination == "DOWNLOADS",
                onClick = {
                    onPreferencesChange(preferences.copy(startupDestination = "DOWNLOADS"))
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                label = { Text("下载") }
            )
        }
        SettingsSwitchRow(
            "检测剪贴板中的媒体链接",
            "仅在应用前台启动时检测一次；不会自动提交下载。",
            preferences.clipboardLinkDetection
        ) {
            onPreferencesChange(preferences.copy(clipboardLinkDetection = it))
        }
        SettingsSwitchRow(
            "接收其他应用分享的链接",
            "允许通过系统分享菜单或网址 Intent 将链接发送到本应用。",
            preferences.receiveSharedLinks
        ) {
            onPreferencesChange(preferences.copy(receiveSharedLinks = it))
        }
    }

    SettingsGroup("通知", sectionId = "general.notifications") {
        SettingsSwitchRow(
            "下载进度通知",
            "Android 前台下载服务要求保留通知；关闭后仅显示简要后台运行提示。",
            preferences.progressNotifications
        ) {
            onPreferencesChange(preferences.copy(progressNotifications = it))
        }
        SettingsSwitchRow(
            "下载完成通知",
            "任务成功发布到保存目录后发送系统通知。",
            completionNotifications,
            onCheckedChange = onCompletionNotificationsChange
        )
        SettingsSwitchRow(
            "下载失败通知",
            "任务最终失败时发送通知；网络重试过程中不会重复提醒。",
            preferences.failureNotifications
        ) {
            onPreferencesChange(preferences.copy(failureNotifications = it))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.d8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
                Text(
                    if (notificationsEnabled) "系统通知已允许" else "系统通知未允许",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Android 13 及以上版本需要授予通知权限。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    }
                }
            ) {
                IconWithLabel(Icons.Outlined.Notifications, "权限设置")
            }
        }
    }

    SettingsGroup("后台运行", sectionId = "general.background") {
        SettingsSwitchRow(
            "保持屏幕常亮",
            "应用处于前台时阻止屏幕自动熄灭；离开页面后恢复系统策略。",
            preferences.keepScreenOn
        ) {
            onPreferencesChange(preferences.copy(keepScreenOn = it))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.d8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.d2)) {
                Text(
                    if (batteryOptimizationIgnored) "电池优化已豁免" else "电池优化可能限制后台下载",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "系统可能延迟后台任务；可在 Android 系统设置中查看并调整。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.parse("package:" + context.packageName))
                    }
                    runCatching { context.startActivity(intent) }
                }
            ) {
                IconWithLabel(Icons.Outlined.BatteryChargingFull, "系统设置")
            }
        }
        Text(
            "本应用使用 WorkManager 管理可恢复下载任务；系统仍可能根据省电策略调整后台执行时间。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun IconWithLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.d5)
    ) {
        androidx.compose.material3.Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(Dimens.d16)
        )
        Text(label)
    }
}
