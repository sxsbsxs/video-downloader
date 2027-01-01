package com.sxsbsxs.biliandyt.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sxsbsxs.biliandyt.security.NetscapeCookieCodec
import com.sxsbsxs.biliandyt.security.YoutubeCookieProfileSummary
import kotlinx.coroutines.launch

private val COOKIE_SITE_PRESETS = listOf(
    "YouTube" to "https://www.youtube.com/",
    "哔哩哔哩" to "https://www.bilibili.com/",
    "腾讯视频" to "https://v.qq.com/",
    "抖音" to "https://www.douyin.com/",
    "快手" to "https://www.kuaishou.com/",
    "爱奇艺" to "https://www.iqiyi.com/",
    "优酷" to "https://youku.com/"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CookiesScreen(
    useCookies: Boolean,
    onUseCookiesChange: (Boolean) -> Unit,
    profiles: List<YoutubeCookieProfileSummary>,
    onBack: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onImportFile: () -> Unit,
    onImportClipboard: () -> Unit,
    onWebLogin: () -> Unit,
    onQrLogin: () -> Unit,
    onOpenAccounts: () -> Unit,
    onSaveCustom: suspend (name: String, sourceUrl: String, cookieText: String) -> Unit,
    onLoadCookieText: suspend (String) -> String
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showNewSheet by remember { mutableStateOf(false) }
    var detailId by remember { mutableStateOf<String?>(null) }
    val detailProfile = detailId?.let { id -> profiles.firstOrNull { it.id == id } }
    LaunchedEffect(profiles, detailId) {
        if (detailId != null && detailProfile == null) detailId = null
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回") }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("Cookie 管理", style = MaterialTheme.typography.titleLarge)
                Text(
                    profiles.size.toString() + " 个配置 · " + profiles.count { it.enabled } + " 个启用",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Cookie 管理菜单")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        "导入操作",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DropdownMenuItem(
                        text = { Text("从文件导入") },
                        leadingIcon = { Icon(Icons.Outlined.FileOpen, contentDescription = null) },
                        onClick = { menuExpanded = false; onImportFile() }
                    )
                    DropdownMenuItem(
                        text = { Text("从剪贴板导入") },
                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        onClick = { menuExpanded = false; onImportClipboard() }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 5.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        "登录与管理页面",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DropdownMenuItem(
                        text = { Text("扫码登录") },
                        leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, contentDescription = null) },
                        onClick = { menuExpanded = false; onQrLogin() }
                    )
                    DropdownMenuItem(
                        text = { Text("网页 Cookie 登录") },
                        leadingIcon = { Icon(Icons.Outlined.Web, contentDescription = null) },
                        onClick = { menuExpanded = false; onWebLogin() }
                    )
                    DropdownMenuItem(
                        text = { Text("账号与授权") },
                        leadingIcon = { Icon(Icons.Outlined.ManageAccounts, contentDescription = null) },
                        onClick = { menuExpanded = false; onOpenAccounts() }
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().heightIn(min = 62.dp)
                .clickable { onUseCookiesChange(!useCookies) }
                .padding(horizontal = 20.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("使用 Cookie", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "解析和下载时按域名匹配已启用的登录配置",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = useCookies, onCheckedChange = onUseCookiesChange)
        }

        if (profiles.isEmpty()) {
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Language,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text("暂无 Cookie 配置", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "通过扫码授权、网页登录或导入 cookies.txt 创建登录配置。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Button(
                        onClick = onQrLogin,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("扫码登录")
                    }
                    FilledTonalButton(
                        onClick = onWebLogin,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Outlined.Web, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("网页登录")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onImportFile,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("导入文件", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showNewSheet = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("手动新建", maxLines = 1)
                        }
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onQrLogin,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("扫码登录")
                }
                FilledTonalButton(
                    onClick = onWebLogin,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Outlined.Web, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("网页登录")
                }
                IconButton(onClick = { showNewSheet = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "新建 Cookie")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(profiles, key = { _, item -> item.id }) { index, profile ->
                    val outer = 20.dp
                    val inner = 4.dp
                    val rowShape = RoundedCornerShape(
                        topStart = if (index == 0) outer else inner,
                        topEnd = if (index == 0) outer else inner,
                        bottomEnd = if (index == profiles.lastIndex) outer else inner,
                        bottomStart = if (index == profiles.lastIndex) outer else inner
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(rowShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { detailId = profile.id }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(profile.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                profile.sourceUrl.substringAfter("://").substringBefore("/") +
                                    " · " + profile.cookieCount + " 条 Cookie",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (profile.enabled) "已启用" else "已停用",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (profile.enabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile.enabled,
                            onCheckedChange = { onToggle(profile.id, it) }
                        )
                    }
                }
            }
        }
    }

    if (showNewSheet) {
        ModalBottomSheet(onDismissRequest = { showNewSheet = false }) {
            NewCookieSheetContent(
                onDismiss = { showNewSheet = false },
                onSave = { name, url, text ->
                    onSaveCustom(name, url, text)
                    showNewSheet = false
                }
            )
        }
    }

    detailProfile?.let { profile ->
        var preview by remember(profile.id) { mutableStateOf("正在读取…") }
        LaunchedEffect(profile.id) {
            preview = runCatching { onLoadCookieText(profile.id) }
                .getOrElse { "读取失败：" + (it.message ?: "未知错误") }
        }
        ModalBottomSheet(onDismissRequest = { detailId = null }) {
            CookieDetailSheetContent(
                name = profile.name,
                sourceUrl = profile.sourceUrl,
                enabled = profile.enabled,
                previewText = preview,
                onToggle = { onToggle(profile.id, !profile.enabled) },
                onDelete = { onDelete(profile.id); detailId = null }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewCookieSheetContent(
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var name by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("https://www.youtube.com/") }
    var content by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var urlError by remember { mutableStateOf<String?>(null) }
    var contentError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val selectedPreset = COOKIE_SITE_PRESETS.firstOrNull {
        sourceUrl.trim().trimEnd('/') == it.second.trimEnd('/')
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text("新建 Cookie 配置", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; nameError = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("名称（如：抖音主号）") },
            singleLine = true,
            isError = nameError != null,
            supportingText = nameError?.let { message ->
                { Text(message, color = MaterialTheme.colorScheme.error) }
            }
        )

        OutlinedTextField(
            value = sourceUrl,
            onValueChange = { sourceUrl = it; urlError = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("来源网址（用于匹配站点）") },
            singleLine = true,
            isError = urlError != null,
            supportingText = urlError?.let { message ->
                { Text(message, color = MaterialTheme.colorScheme.error) }
            }
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            COOKIE_SITE_PRESETS.forEach { (label, url) ->
                FilterChip(
                    selected = selectedPreset?.first == label,
                    onClick = {
                        sourceUrl = url
                        urlError = null
                        if (name.isBlank()) name = label
                    },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                )
            }
            FilterChip(
                selected = selectedPreset == null,
                onClick = {
                    sourceUrl = ""
                    urlError = null
                    if (name.isBlank()) name = "自定义"
                },
                label = { Text("其他 / 自定义", style = MaterialTheme.typography.labelMedium) }
            )
        }

        OutlinedTextField(
            value = content,
            onValueChange = { content = it; contentError = null },
            modifier = Modifier.fillMaxWidth().heightIn(min = 108.dp, max = 168.dp),
            label = { Text("Netscape cookies.txt 内容") },
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
            minLines = 4,
            maxLines = 6,
            isError = contentError != null,
            supportingText = contentError?.let { message ->
                { Text(message, color = MaterialTheme.colorScheme.error) }
            }
        )

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    content = clipboard.getText()?.text.orEmpty()
                    contentError = null
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("粘贴")
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("取消") }
            Button(
                enabled = !saving,
                onClick = {
                    nameError = null
                    urlError = null
                    contentError = null

                    val normalizedUrl = runCatching {
                        val candidate = if (sourceUrl.contains("://")) sourceUrl.trim()
                        else "https://" + sourceUrl.trim()
                        val uri = java.net.URI(candidate)
                        require(uri.scheme.equals("https", true) || uri.scheme.equals("http", true))
                        require(!uri.host.isNullOrBlank() && uri.userInfo == null)
                        uri.toString()
                    }.getOrNull()
                    if (normalizedUrl == null) {
                        urlError = "请输入有效的 HTTP 或 HTTPS 网站地址。"
                        return@Button
                    }

                    if (content.isBlank()) {
                        contentError = "请粘贴 Netscape Cookie 内容，或通过上方入口登录 / 导入文件。"
                        return@Button
                    }
                    val parsedCookies = NetscapeCookieCodec.parse(content)
                    if (parsedCookies.isEmpty()) {
                        contentError = "未发现有效的 Netscape Cookie 记录，请检查文件内容。"
                        return@Button
                    }

                    val resolvedName = name.trim().ifBlank {
                        runCatching { java.net.URI(normalizedUrl).host }.getOrNull() ?: "自定义"
                    }
                    scope.launch {
                        saving = true
                        try {
                            onSave(resolvedName, normalizedUrl, content)
                        } catch (failure: Exception) {
                            contentError = failure.message ?: "Cookie 保存失败，请检查内容格式。"
                        } finally {
                            saving = false
                        }
                    }
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(if (saving) "保存中…" else "保存")
            }
        }
    }
}

@Composable
private fun CookieDetailSheetContent(
    name: String,
    sourceUrl: String,
    enabled: Boolean,
    previewText: String,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var confirmDelete by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(sourceUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box {
                Column(Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()).padding(12.dp)) {
                    Text(
                        previewText,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(previewText)) },
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "复制完整 Cookie", modifier = Modifier.size(18.dp))
                }
            }
        }
        Text(
            "Cookie 已使用 Android Keystore 加密存储。复制完整明文前请确认周围环境安全。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onToggle) { Text(if (enabled) "停用" else "启用") }
            Spacer(Modifier.weight(1f))
            if (!confirmDelete) {
                TextButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("删除")
                }
            } else {
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确认删除")
                }
            }
        }
    }
}
