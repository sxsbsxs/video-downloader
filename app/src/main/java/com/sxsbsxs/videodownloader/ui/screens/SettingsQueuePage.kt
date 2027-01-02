package com.sxsbsxs.videodownloader.ui.screens

import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.BorderStroke
import com.sxsbsxs.videodownloader.ui.theme.Dimens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sxsbsxs.videodownloader.data.settings.QueuePreferences
import com.sxsbsxs.videodownloader.data.settings.YoutubeDownloadSettings

@Composable
internal fun SettingsQueuePage(
    queuePreferences: QueuePreferences,
    onQueuePreferencesChange: (QueuePreferences) -> Unit,
    youtubeSettings: YoutubeDownloadSettings,
    onYoutubeSettingsChange: (YoutubeDownloadSettings) -> Unit,
    taskCount: Int,
    onClearHistory: () -> Unit
) {
    var concurrentDraft by remember(youtubeSettings.maxConcurrentDownloads) {
        mutableFloatStateOf(youtubeSettings.maxConcurrentDownloads.toFloat())
    }
    var showClearHistory by remember { mutableStateOf(false) }
    var retentionDraft by remember(queuePreferences.historyRetentionDays) {
        mutableFloatStateOf(queuePreferences.historyRetentionDays.toFloat())
    }
    var historyLimitDraft by remember(queuePreferences.historyMaxItems) {
        mutableFloatStateOf(queuePreferences.historyMaxItems.toFloat())
    }

    SettingsGroup("任务调度", sectionId = "queue.execution") {
        Text("队列模式", style = MaterialTheme.typography.bodyMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = queuePreferences.executionMode == "PARALLEL",
                onClick = {
                    onQueuePreferencesChange(queuePreferences.copy(executionMode = "PARALLEL"))
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                label = { Text("并行") }
            )
            SegmentedButton(
                selected = queuePreferences.executionMode == "SEQUENTIAL",
                onClick = {
                    onQueuePreferencesChange(queuePreferences.copy(executionMode = "SEQUENTIAL"))
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                label = { Text("顺序") }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("最大活动任务数", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "同时执行的任务上限；切换策略不会中断在途任务，后续任务按新策略启动。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(concurrentDraft.toInt().toString(), style = MaterialTheme.typography.titleMedium)
        }
        Slider(
            value = concurrentDraft,
            onValueChange = { concurrentDraft = it },
            onValueChangeFinished = {
                val value = concurrentDraft.toInt().coerceIn(1, 10)
                if (value != youtubeSettings.maxConcurrentDownloads) {
                    onYoutubeSettingsChange(youtubeSettings.copy(maxConcurrentDownloads = value))
                }
            },
            valueRange = 1f..10f,
            steps = 8
        )
        SettingsSwitchRow(
            "仅在 Wi-Fi 下载",
            "新任务只在非计费网络启动；关闭后允许使用移动数据。",
            youtubeSettings.wifiOnly
        ) {
            onYoutubeSettingsChange(
                youtubeSettings.copy(wifiOnly = it, meteredNetworks = true)
            )
        }
        SettingsSwitchRow(
            "仅在充电时启动任务",
            "使用 WorkManager 充电约束；正在下载的任务不会被立即强制中断。",
            queuePreferences.onlyCharging
        ) {
            onQueuePreferencesChange(queuePreferences.copy(onlyCharging = it))
        }
    }

    SettingsGroup("历史记录保留", sectionId = "queue.retention") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("保留天数", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "自动清理超过此期限的已完成和已取消任务记录。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(retentionDraft.toInt().toString() + " 天", style = MaterialTheme.typography.titleSmall)
        }
        Slider(
            value = retentionDraft,
            onValueChange = { retentionDraft = it },
            onValueChangeFinished = {
                onQueuePreferencesChange(
                    queuePreferences.copy(historyRetentionDays = retentionDraft.toInt().coerceIn(1, 3650))
                )
            },
            valueRange = 1f..3650f,
            steps = 72
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("最多保留记录数", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "超出数量时优先清理最旧的终态任务记录。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(historyLimitDraft.toInt().toString(), style = MaterialTheme.typography.titleSmall)
        }
        Slider(
            value = historyLimitDraft,
            onValueChange = { historyLimitDraft = it },
            onValueChangeFinished = {
                onQueuePreferencesChange(
                    queuePreferences.copy(historyMaxItems = (historyLimitDraft.toInt() / 50 * 50).coerceIn(50, 10000))
                )
            },
            valueRange = 50f..10000f,
            steps = 198
        )
        SettingsSwitchRow(
            "保留失败任务",
            "开启后失败任务不参与自动历史清理；仍可手动删除。",
            queuePreferences.retainFailedTasks
        ) {
            onQueuePreferencesChange(queuePreferences.copy(retainFailedTasks = it))
        }
    }

    SettingsGroup("危险操作 · 历史记录管理", sectionId = "queue.cleanup", danger = true) {
        Text(
            "当前共有 " + taskCount + " 条任务记录。清理历史只删除任务记录，不会删除已经保存的视频或音频文件。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = { showClearHistory = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.d48),
            border = BorderStroke(Dimens.d1, MaterialTheme.colorScheme.error),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Text("清空终态任务记录")
        }
        Text(
            "正在排队、下载、暂停或合并的任务不会被此操作删除。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (showClearHistory) {
        AlertDialog(
            onDismissRequest = { showClearHistory = false },
            title = { Text("清空历史记录？") },
            text = {
                Text("将删除所有已完成、失败和已取消的任务记录，不会删除下载文件。此操作不可撤销。")
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearHistory = false
                    onClearHistory()
                }) { Text("清空记录", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistory = false }) { Text("取消") }
            }
        )
    }
}
