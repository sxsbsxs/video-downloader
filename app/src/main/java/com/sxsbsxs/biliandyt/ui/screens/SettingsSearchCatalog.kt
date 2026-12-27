package com.sxsbsxs.biliandyt.ui.screens

internal data class SettingsSearchItem(
    val title: String,
    val description: String,
    val group: String,
    val page: SettingsPage,
    val sectionId: String,
    val keywords: String = ""
)

/**
 * Search catalogue is also the navigation map: every sectionId must match one
 * real BringIntoViewRequester anchor on its destination screen.
 *
 * Keep labels user-facing; keywords may include engine terminology and aliases
 * so settings remain findable without exposing implementation details in rows.
 */
internal val settingsSearchCatalog = listOf(
    // General and appearance
    SettingsSearchItem("主题模式", "浅色、深色、纯黑 OLED、跟随系统", "通用与外观", SettingsPage.APPEARANCE, "appearance.theme", "theme dark light oled system"),
    SettingsSearchItem("动态取色", "Android 12+ 壁纸配色；启用时手动强调色停用", "通用与外观", SettingsPage.APPEARANCE, "appearance.dynamic", "dynamic color wallpaper monet"),
    SettingsSearchItem("手动强调色", "关闭动态取色后选择强调色", "通用与外观", SettingsPage.APPEARANCE, "appearance.accent", "accent palette blue color"),
    SettingsSearchItem("启动后显示", "启动时进入首页或下载页", "通用与外观", SettingsPage.APPEARANCE, "general.startup", "startup destination launch"),
    SettingsSearchItem("剪贴板链接检测", "应用前台启动时检测一次，不自动提交下载", "通用与外观", SettingsPage.APPEARANCE, "general.startup", "clipboard paste copy url"),
    SettingsSearchItem("系统分享接收", "从其他应用的分享菜单接收媒体链接", "通用与外观", SettingsPage.APPEARANCE, "general.startup", "share intent action_send"),
    SettingsSearchItem("下载通知", "进度、完成、失败通知及 Android 权限", "通用与外观", SettingsPage.APPEARANCE, "general.notifications", "notification progress complete failure"),
    SettingsSearchItem("后台运行与电池优化", "查看 Android 后台运行限制和系统设置", "通用与外观", SettingsPage.APPEARANCE, "general.background", "battery background doze"),
    SettingsSearchItem("保持屏幕常亮", "应用处于前台时阻止屏幕自动熄灭", "通用与外观", SettingsPage.APPEARANCE, "general.background", "keep screen awake"),

    // Download and storage
    SettingsSearchItem("默认保存目录", "系统下载目录或 SAF 授权目录", "下载与存储", SettingsPage.DOWNLOAD, "download.path", "folder directory storage saf"),
    SettingsSearchItem("文件名模板", "统一视频、音频和通用媒体文件命名", "下载与存储", SettingsPage.DOWNLOAD, "download.filename.template", "filename template title uploader"),
    SettingsSearchItem("非法字符替换", "将不兼容的文件名字符替换为下划线", "下载与存储", SettingsPage.DOWNLOAD, "download.filename", "restrict filename sanitize"),
    SettingsSearchItem("文件名长度限制", "设置文件名最大长度", "下载与存储", SettingsPage.DOWNLOAD, "download.filename", "filename length truncate"),
    SettingsSearchItem("子目录规则", "按站点、播放列表或媒体类型分类保存", "下载与存储", SettingsPage.DOWNLOAD, "download.subfolders", "subfolder extractor playlist media type"),
    SettingsSearchItem("分片并发数", "控制 HLS / DASH 同时处理的媒体分段数", "下载与存储", SettingsPage.DOWNLOAD, "download.connections", "threads fragments concurrent connections"),
    SettingsSearchItem("基础下载行为", "Bilibili 重试、预解析和无痕下载", "下载与存储", SettingsPage.DOWNLOAD, "download.behavior", "retry incognito fetch metadata"),
    SettingsSearchItem("下载归档", "记录已下载媒体并处理重复任务", "下载与存储", SettingsPage.DOWNLOAD, "download.archive", "archive duplicate overwrite skip"),
    SettingsSearchItem("临时文件清理", "清理失败任务残留与无主分片", "下载与存储", SettingsPage.DOWNLOAD, "download.temporary", "temporary partial cache cleanup"),

    // Default format and media processing
    SettingsSearchItem("默认画质", "最佳画质或指定分辨率偏好", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.quality", "resolution quality best 1080p 720p"),
    SettingsSearchItem("默认下载模式", "视频或仅音频", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.mode", "video audio only mp3"),
    SettingsSearchItem("SponsorBlock", "跳过类别、标记类别与自定义 API 地址", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.sponsor", "sponsorblock sponsor intro outro selfpromo"),
    SettingsSearchItem("Bilibili 附加文件", "封面、弹幕格式、字幕格式和弹幕烧录", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.attachments", "bilibili cover danmaku xml ass subtitle"),
    SettingsSearchItem("容器重封装与转码", "无损 remux 或重新编码输出容器", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.recode", "remux recode ffmpeg mp4 mkv"),
    SettingsSearchItem("视频容器", "通用下载和 Bilibili 原生输出容器", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.container", "container mp4 mkv webm"),
    SettingsSearchItem("编码与格式偏好", "视频 / 音频编码、格式 ID 和格式排序", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.preferences", "codec avc hevc av1 format id sorting"),
    SettingsSearchItem("字幕下载", "手动字幕、自动字幕、语言和字幕格式", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.subtitles", "subtitle captions auto generated language srt ass vtt"),
    SettingsSearchItem("元数据与封面", "嵌入元数据、缩略图、描述和 info.json", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.metadata", "metadata thumbnail cover description json"),
    SettingsSearchItem("章节与视频裁剪", "章节拆分、时间范围裁剪和关键帧", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.metadata", "chapter split crop cut clip keyframe"),
    SettingsSearchItem("歌词与标题增强", "歌词匹配、LRC、DeArrow 标题处理", "默认格式与媒体处理", SettingsPage.PROCESSING, "processing.enhancement", "lyrics lrc dearrow"),

    // Network and authentication
    SettingsSearchItem("代理设置", "HTTP、HTTPS、SOCKS5 或直连", "网络、代理与账号认证", SettingsPage.NETWORK, "network.proxy", "proxy socks5 http direct"),
    SettingsSearchItem("User-Agent 与 Referer", "自定义请求身份", "网络、代理与账号认证", SettingsPage.NETWORK, "network.headers", "user agent ua referer"),
    SettingsSearchItem("自定义请求头", "为请求附加安全过滤后的 Header", "网络、代理与账号认证", SettingsPage.NETWORK, "network.headers", "headers request"),
    SettingsSearchItem("请求重试与连接超时", "yt-dlp 请求、分片重试与 socket timeout", "网络、代理与账号认证", SettingsPage.NETWORK, "network.retries", "retry retries timeout socket fragment"),
    SettingsSearchItem("下载限速与缓冲区", "全局速率上限和接收缓冲区", "网络、代理与账号认证", SettingsPage.NETWORK, "network.retries", "rate limit speed buffer size"),
    SettingsSearchItem("IPv4 优先", "强制 yt-dlp 使用 IPv4", "网络、代理与账号认证", SettingsPage.NETWORK, "network.retries", "ipv4 ipv6"),
    SettingsSearchItem("Geo-bypass", "向 yt-dlp 请求绕过 IP 地区限制", "网络、代理与账号认证", SettingsPage.NETWORK, "network.headers", "geo bypass region"),
    SettingsSearchItem("HTTPS 证书校验", "查看证书校验状态；关闭前需要二次确认", "网络、代理与账号认证", SettingsPage.NETWORK, "network.retries", "tls ssl certificate"),
    SettingsSearchItem("Cookie 与账号授权", "统一管理扫码登录、网页登录和已保存 Cookie", "网络、代理与账号认证", SettingsPage.NETWORK, "network.accounts", "cookie cookies account authentication login"),
    SettingsSearchItem("Cookie 使用开关", "控制解析与下载是否使用按域名匹配的已保存凭证", "网络、代理与账号认证", SettingsPage.NETWORK, "network.cookie", "use cookies enable disable credentials"),
    SettingsSearchItem("扫码登录", "选择平台并使用官方客户端确认授权", "网络、代理与账号认证", SettingsPage.NETWORK, "network.accounts", "qr scan bilibili login"),
    SettingsSearchItem("网页登录", "通过内置 WebView 登录并保存网站 Cookie", "网络、代理与账号认证", SettingsPage.NETWORK, "network.accounts", "webview browser youtube login"),
    SettingsSearchItem("导入 Cookie 备份", "导入 cookies.txt 或兼容的 YTDLnis 备份", "网络、代理与账号认证", SettingsPage.NETWORK, "network.accounts", "netscape cookies.txt import ytdlnis backup"),
    SettingsSearchItem("Keystore 加密", "了解本机 Cookie 凭证的加密存储方式", "网络、代理与账号认证", SettingsPage.NETWORK, "network.accounts", "android keystore encrypted secure"),

    // Runtime and advanced
    SettingsSearchItem("yt-dlp 自定义参数", "全局附加参数与受限参数模板", "运行时与高级", SettingsPage.ADVANCED, "advanced.args", "ytdlp command extra arguments"),
    SettingsSearchItem("开发者命令模板", "保存、选择和管理受限 yt-dlp 参数模板", "运行时与高级", SettingsPage.ADVANCED, "advanced.templates", "command templates custom arguments"),
    SettingsSearchItem("设置备份与恢复", "导出或导入设置 JSON；不含 Cookie 和令牌", "运行时与高级", SettingsPage.ADVANCED, "advanced.backup", "backup restore export import json"),
    SettingsSearchItem("YouTube Player Client", "配置 YouTube 播放器客户端偏好", "运行时与高级", SettingsPage.ADVANCED, "advanced.player", "player client youtube extractor"),
    SettingsSearchItem("播放列表解析策略", "控制扁平播放列表与完整信息抓取", "运行时与高级", SettingsPage.ADVANCED, "advanced.player", "playlist flat playlist full metadata"),
    SettingsSearchItem("aria2c 与 Go 下载器", "两种直链下载器的互斥配置", "运行时与高级", SettingsPage.ADVANCED, "advanced.downloaders", "aria2 go downloader multi connection"),
    SettingsSearchItem("PO Token 与网页验证", "自动获取策略和按网址匹配配置", "运行时与高级", SettingsPage.ADVANCED, "advanced.token.provider", "po token botguard webview"),
    SettingsSearchItem("PO Token 网址匹配规则", "按视频网址匹配 Player Client 和 Token", "运行时与高级", SettingsPage.ADVANCED, "advanced.token.profiles", "po token url regex profiles"),
    SettingsSearchItem("PO Token 获取策略", "自动、始终尝试或禁用网页验证", "运行时与高级", SettingsPage.ADVANCED, "advanced.token.policy", "fetch pot policy"),
    SettingsSearchItem("运行时与本机数据", "查看本机任务记录、凭证加密与日志说明", "运行时与高级", SettingsPage.ADVANCED, "advanced.data", "runtime diagnostics logs local storage"),
    SettingsSearchItem("导出诊断日志", "导出按任务保存的脱敏日志，最多 8 MB", "运行时与高级", SettingsPage.ADVANCED, "advanced.logs", "export logs diagnostics debug share"),

    // Queue and history
    SettingsSearchItem("队列执行模式", "并行或顺序执行后续任务", "队列与历史", SettingsPage.QUEUE, "queue.execution", "queue parallel sequential"),
    SettingsSearchItem("最大活动任务数", "限制同时执行的下载任务数量", "队列与历史", SettingsPage.QUEUE, "queue.execution", "concurrency active tasks"),
    SettingsSearchItem("仅 Wi-Fi 下载", "限制新任务在非计费网络启动", "队列与历史", SettingsPage.QUEUE, "queue.execution", "wifi metered network"),
    SettingsSearchItem("仅充电时下载", "使用 WorkManager 充电约束", "队列与历史", SettingsPage.QUEUE, "queue.execution", "charging battery constraint"),
    SettingsSearchItem("历史保留策略", "保留天数、记录数量和失败任务策略", "队列与历史", SettingsPage.QUEUE, "queue.retention", "history retention days count failed"),
    SettingsSearchItem("清空下载历史", "清除终态任务记录，不删除已保存媒体", "队列与历史", SettingsPage.QUEUE, "queue.cleanup", "clear history delete completed failed cancelled"),

    // Updates and about
    SettingsSearchItem("应用更新", "检查 GitHub Release 并校验 APK", "更新与关于", SettingsPage.UPDATING, "updates.app", "application update github release apk"),
    SettingsSearchItem("yt-dlp 运行时更新", "查看版本并安全更新 yt-dlp 与 EJS", "更新与关于", SettingsPage.UPDATING, "updates.ytdlp", "ytdlp runtime ejs version"),
    SettingsSearchItem("FFmpeg 与 ffprobe 状态", "检测当前 ABI APK 中的媒体处理运行时", "更新与关于", SettingsPage.UPDATING, "updates.about", "ffmpeg ffprobe mux merge runtime"),
    SettingsSearchItem("组件与开源许可", "查看内置组件、版本与第三方许可证", "更新与关于", SettingsPage.UPDATING, "updates.about", "about license ffmpeg quickjs"),
    SettingsSearchItem("安装来源权限", "管理从本应用安装更新包的 Android 系统授权", "更新与关于", SettingsPage.UPDATING, "updates.app", "permission install unknown apps apk source")
)
