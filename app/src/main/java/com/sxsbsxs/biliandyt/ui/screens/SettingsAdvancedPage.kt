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
internal fun SettingsAdvancedPage(youtubeSettings: YoutubeDownloadSettings, saveSettings: (YoutubeDownloadSettings) -> Unit, transferMessage: String, taskCount: Int, onExportSettings: () -> Unit, onImportSettings: () -> Unit) {
    var showResetConfirmation by remember { mutableStateOf(false) }
    var developerOptionsExpanded by remember { mutableStateOf(false) }
        SettingsGroup("附加 yt-dlp 参数与重置") {
            var extraDraft by remember(youtubeSettings.extraDownloadArgs) { mutableStateOf(youtubeSettings.extraDownloadArgs) }
            OutlinedTextField(
                value = extraDraft,
                onValueChange = { extraDraft = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("下载附加自定义参数（Extra commands）") },
                supportingText = { Text("如 --prefer-free-formats，禁止 -o/--exec 等参数") },
                minLines = 2
            )
            Button(onClick = { saveSettings(youtubeSettings.copy(extraDownloadArgs = extraDraft.trim())) }, modifier = Modifier.fillMaxWidth()) {
                Text("保存附加参数")
            }
            OutlinedButton(onClick = { showResetConfirmation = true }, modifier = Modifier.fillMaxWidth()) {
                Text("恢复全部设置为默认值")
            }
            if (showResetConfirmation) {
                AlertDialog(
                    onDismissRequest = { showResetConfirmation = false },
                    title = { Text("恢复默认设置？") },
                    text = { Text("下载、网络与媒体偏好恢复默认，Cookie 与账号保留。") },
                    confirmButton = {
                        TextButton(onClick = {
                            showResetConfirmation = false
                            saveSettings(YoutubeDownloadSettings())
                        }) { Text("确认恢复") }
                    },
                    dismissButton = { TextButton(onClick = { showResetConfirmation = false }) { Text("取消") } }
                )
            }
        }
        SettingsGroup("配置迁移与备份") {
            Text(
                "仅迁移下载偏好，不包含 Cookie、令牌或代理密码。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { onExportSettings() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("导出全部设置为 JSON") }
            Button(
                onClick = { onImportSettings() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("导入 Seal / YTDLnis / 本应用 JSON") }
            Text(transferMessage, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    
                                SettingsGroup("高级解析") {
            Text("播放器客户端", style = MaterialTheme.typography.titleSmall)
            Text(
                "自动模式会依次尝试可用客户端。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRowCompat {
                listOf(
                    "default" to "自动（推荐）",
                    "web" to "网页",
                    "web_safari" to "Web Safari",
                    "android" to "Android",
                    "mweb" to "移动网页",
                    "ios" to "iOS"
                ).forEach { (client, label) ->
                    FilterChip(
                        selected = youtubeSettings.playerClient == client,
                        onClick = { saveSettings(youtubeSettings.copy(playerClient = client)) },
                        label = { Text(label) }
                    )
                }
            }
            SettingsSwitchRow("SponsorBlock 章节处理", "标记社区识别的广告、自我推广和片头片尾片段。",
                youtubeSettings.sponsorBlock) {
                saveSettings(youtubeSettings.copy(sponsorBlock = it))
            }
            val sponsorCategories = listOf(
                "sponsor" to "广告",
                "selfpromo" to "自我推广",
                "interaction" to "关注引导",
                "intro" to "片头",
                "outro" to "片尾",
                "preview" to "预览",
                "music_offtopic" to "非主题音乐",
                "filler" to "填充内容",
                "poi_highlight" to "重点片段"
            )
            val selectedSponsorCategories = remember(youtubeSettings.sponsorBlockCategories) {
                youtubeSettings.sponsorBlockCategories.split(',').map(String::trim)
                    .filter(String::isNotBlank).toSet()
            }
            Text("自动跳过类别", style = MaterialTheme.typography.labelLarge)
            FlowRowCompat {
                sponsorCategories.forEach { (category, label) ->
                    FilterChip(
                        selected = category in selectedSponsorCategories,
                        onClick = {
                            val updated = if (category in selectedSponsorCategories) {
                                selectedSponsorCategories - category
                            } else {
                                selectedSponsorCategories + category
                            }
                            saveSettings(
                                youtubeSettings.copy(
                                    sponsorBlockCategories = sponsorCategories.map { it.first }
                                        .filter { it in updated }.joinToString(",")
                                )
                            )
                        },
                        label = { Text(label) }
                    )
                }
            }
            Text(
                "选择后立即保存。仅对视频已提交 SponsorBlock 标记的片段生效。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            var sponsorApiDraft by remember(youtubeSettings.sponsorBlockApiUrl) {
                mutableStateOf(youtubeSettings.sponsorBlockApiUrl)
            }
            OutlinedTextField(
                value = sponsorApiDraft,
                onValueChange = { sponsorApiDraft = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("SponsorBlock API 地址（可选）") },
                supportingText = { Text("留空使用官方 sponsor.ajay.app；仅支持 http/https 地址。") },
                singleLine = true
            )
            Button(
                onClick = { saveSettings(youtubeSettings.copy(sponsorBlockApiUrl = sponsorApiDraft.trim())) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("保存 API 地址") }
            SettingsSwitchRow(
                "禁用扁平播放列表解析",
                "播放列表解析时逐个抓取完整视频信息；速度更慢但条目数据更完整。",
                youtubeSettings.disableFlatPlaylist
            ) {
                saveSettings(youtubeSettings.copy(disableFlatPlaylist = it))
            }
            TextButton(onClick = { developerOptionsExpanded = !developerOptionsExpanded },
                modifier = Modifier.fillMaxWidth()) {
                Text(if (developerOptionsExpanded) "收起开发者选项" else "开发者选项")
            }
            if (developerOptionsExpanded) {
                var extractorArgs by remember(youtubeSettings.extractorArgs) { mutableStateOf(youtubeSettings.extractorArgs) }
                OutlinedTextField(extractorArgs, { value ->
                    extractorArgs = value
                    runCatching { YoutubeSettingsValidation.normalizeExtractorArgs(value) }
                        .onSuccess { saveSettings(youtubeSettings.copy(extractorArgs = it)) }
                }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Extractor 参数") }, supportingText = { Text("仅接受受限参数文本；有效输入自动保存，不允许执行命令或加载插件。") })
                var sort by remember(youtubeSettings.formatSort) { mutableStateOf(youtubeSettings.formatSort) }
                OutlinedTextField(sort, { value ->
                    sort = value
                    runCatching { YoutubeSettingsValidation.normalizeFormatSort(value) }
                        .onSuccess { saveSettings(youtubeSettings.copy(formatSort = it)) }
                }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("格式排序表达式") }, supportingText = { Text("yt-dlp format sort 语法，例如 +res,+fps；有效输入自动保存。") })
            }
        }
    
        SettingsGroup("自动 PO Token（BotGuard WebView）") {
            SettingsSwitchRow(
                "自动获取网页验证令牌",
                "使用内置 WebView 完成网页验证，令牌仅用于当前任务。",
                youtubeSettings.autoPoTokenProvider
            ) {
                saveSettings(youtubeSettings.copy(autoPoTokenProvider = it))
            }
            Text(
                "Token 只在当前解析或下载任务期间按需生成；关闭后仍可使用下方手动配置的 PO Token。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    
        if (developerOptionsExpanded) {
        SettingsGroup("按网址匹配 Player Client / PO Token") {
            Text(
                "按网址正则匹配 Player Client 与 PO Token，每行一条。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            var profileClient by remember { mutableStateOf("web") }
            var profileRegex by remember { mutableStateOf("") }
            var profileTokens by remember { mutableStateOf("") }
            var profileOnlyToken by remember { mutableStateOf(false) }
            var editingProfileId by remember { mutableStateOf<String?>(null) }
            var profileError by remember { mutableStateOf<String?>(null) }
            OutlinedTextField(
                value = profileClient,
                onValueChange = { profileClient = it.trim(); profileError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Player Client 名称") },
                supportingText = { Text("例如 default、web、web_safari、android、tv；也可填 yt-dlp 支持的客户端名称。") },
                singleLine = true
            )
            OutlinedTextField(
                value = profileRegex,
                onValueChange = { profileRegex = it; profileError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("匹配视频 URL 的正则表达式") },
                supportingText = { Text("例如：^https://www\\.youtube\\.com/watch\\?v=.*$；留空匹配所有。") },
                minLines = 2,
                maxLines = 4
            )
            OutlinedTextField(
                value = profileTokens,
                onValueChange = { profileTokens = it; profileError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("PO Token（每行：上下文|Token）") },
                supportingText = { Text("上下文可填 gvs、player 或 subs。示例：gvs|在此粘贴 GVS PO Token。") },
                minLines = 2,
                maxLines = 5
            )
            SettingsSwitchRow(
                "仅使用 PO Token，不把该客户端加入 player_client",
                "对应 YTDLnis 的 useOnlyPoToken。需要至少填写一个 PO Token。",
                profileOnlyToken
            ) {
                profileOnlyToken = it
            }
            if (profileError != null) {
                Text(profileError.orEmpty(), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error)
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        val tokens = profileTokens.lineSequence()
                            .map(String::trim)
                            .filter(String::isNotBlank)
                            .map { line ->
                                val separator = line.indexOf('|')
                                require(separator > 0 && separator < line.lastIndex) {
                                    "PO Token 每行格式应为：上下文|Token"
                                }
                                YoutubePoTokenEntry(
                                    context = line.substring(0, separator).trim(),
                                    token = line.substring(separator + 1).trim()
                                )
                            }.toList()
                        val profile = YoutubePlayerClientProfile(
                            id = editingProfileId ?: UUID.randomUUID().toString(),
                            playerClient = profileClient,
                            poTokens = tokens,
                            enabled = youtubeSettings.playerClientProfiles
                                .firstOrNull { it.id == editingProfileId }?.enabled ?: true,
                            useOnlyPoToken = profileOnlyToken,
                            urlRegex = profileRegex.lineSequence()
                                .map(String::trim).filter(String::isNotBlank).toList()
                        )
                        val changedProfiles = if (editingProfileId == null) {
                            youtubeSettings.playerClientProfiles + profile
                        } else {
                            youtubeSettings.playerClientProfiles.map {
                                if (it.id == editingProfileId) profile else it
                            }
                        }
                        val normalized = YoutubeSettingsValidation.normalizePlayerClientProfiles(changedProfiles)
                        saveSettings(youtubeSettings.copy(playerClientProfiles = normalized))
                        profileClient = "web"
                        profileRegex = ""
                        profileTokens = ""
                        profileOnlyToken = false
                        editingProfileId = null
                        profileError = null
                    }.onFailure {
                        profileError = it.message ?: "Player Client 配置无效。"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = profileClient.isNotBlank()
            ) { Text(if (editingProfileId == null) "添加匹配规则" else "应用规则修改") }
    
            if (youtubeSettings.playerClientProfiles.isEmpty()) {
                Text(
                    "尚未添加网址匹配配置。当前仍使用上方的全局 Player Client。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                youtubeSettings.playerClientProfiles.forEach { profile ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(profile.playerClient, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (profile.urlRegex.isEmpty()) "全部视频链接"
                                        else profile.urlRegex.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Checkbox(
                                    checked = profile.enabled,
                                    onCheckedChange = { enabled ->
                                        saveSettings(
                                            youtubeSettings.copy(
                                                playerClientProfiles = youtubeSettings.playerClientProfiles.map {
                                                    if (it.id == profile.id) it.copy(enabled = enabled) else it
                                                }
                                            )
                                        )
                                    }
                                )
                                TextButton(onClick = {
                                    profileClient = profile.playerClient
                                    profileRegex = profile.urlRegex.joinToString("\n")
                                    profileTokens = profile.poTokens.joinToString("\n") {
                                        it.context + "|" + it.token
                                    }
                                    profileOnlyToken = profile.useOnlyPoToken
                                    editingProfileId = profile.id
                                    profileError = null
                                }) { Text("编辑") }
                                TextButton(onClick = {
                                    saveSettings(
                                        youtubeSettings.copy(
                                            playerClientProfiles = youtubeSettings.playerClientProfiles.filterNot {
                                                it.id == profile.id
                                            }
                                        )
                                    )
                                    if (editingProfileId == profile.id) {
                                        editingProfileId = null
                                        profileClient = "web"
                                        profileRegex = ""
                                        profileTokens = ""
                                        profileOnlyToken = false
                                    }
                                }) { Text("删除") }
                            }
                            Text(
                                "${profile.poTokens.size} 个 PO Token · " +
                                    if (profile.useOnlyPoToken) "仅 Token 模式" else "客户端 + Token",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    
        }
    
        if (developerOptionsExpanded) SettingsGroup("开发者命令模板") {
            var templateName by remember { mutableStateOf("") }
            var templateArguments by remember { mutableStateOf("") }
            var templateError by remember { mutableStateOf<String?>(null) }
            Text(
                "保存常用的安全下载参数组合，可设为默认模板。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = templateName,
                onValueChange = { templateName = it.take(32); templateError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("模板名称") },
                singleLine = true
            )
            OutlinedTextField(
                value = templateArguments,
                onValueChange = { templateArguments = it.take(600); templateError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("参数列表") },
                supportingText = { Text("例如：--retries 20 --fragment-retries 20 --concurrent-fragments 32") },
                minLines = 2,
                maxLines = 4
            )
            if (templateError != null) {
                Text(templateError.orEmpty(), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    runCatching {
                        val next = YoutubeSettingsValidation.normalizeCommandTemplates(
                            youtubeSettings.commandTemplates + YoutubeCommandTemplate(
                                id = UUID.randomUUID().toString(),
                                name = templateName,
                                arguments = templateArguments
                            )
                        )
                        saveSettings(
                            youtubeSettings.copy(
                                commandTemplates = next,
                                selectedCommandTemplateId = next.last().id
                            )
                        )
                        templateName = ""
                        templateArguments = ""
                        templateError = null
                    }.onFailure {
                        templateError = it.message ?: "模板参数无效"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = templateName.isNotBlank() && templateArguments.isNotBlank()
            ) { Text("保存并启用模板") }
    
            if (youtubeSettings.commandTemplates.isEmpty()) {
                Text("尚未保存自定义模板。", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                youtubeSettings.commandTemplates.forEach { template ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = youtubeSettings.selectedCommandTemplateId == template.id,
                            onClick = {
                                saveSettings(
                                    youtubeSettings.copy(selectedCommandTemplateId = template.id)
                                )
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(template.name, style = MaterialTheme.typography.bodyMedium)
                            Text(template.arguments, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = {
                            val remaining = youtubeSettings.commandTemplates.filterNot { it.id == template.id }
                            saveSettings(
                                youtubeSettings.copy(
                                    commandTemplates = remaining,
                                    selectedCommandTemplateId = if (youtubeSettings.selectedCommandTemplateId == template.id) "" else youtubeSettings.selectedCommandTemplateId
                                )
                            )
                        }) { Text("删除") }
                    }
                }
                TextButton(
                    onClick = { saveSettings(youtubeSettings.copy(selectedCommandTemplateId = "")) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("不使用自定义模板") }
            }
        }
    
    
        SettingsGroup("PO Token 获取策略") {
            Text("策略", style = MaterialTheme.typography.titleSmall)
            FlowRowCompat {
                listOf("auto" to "自动", "always" to "始终尝试", "never" to "禁用").forEach { (value, label) ->
                    FilterChip(selected = youtubeSettings.fetchPotPolicy == value,
                        onClick = { saveSettings(youtubeSettings.copy(fetchPotPolicy = value)) },
                        label = { Text(label) })
                }
            }
            Text("使用内置网页验证按需生成 Token，需要 Android System WebView。。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SettingsGroup("本机数据") {
            InfoRow("下载记录", "${taskCount} 条")
            InfoRow("账号凭证", "使用 Android Keystore 加密")
            InfoRow("日志", "不会主动记录 Cookie 或密码")
        }
}
