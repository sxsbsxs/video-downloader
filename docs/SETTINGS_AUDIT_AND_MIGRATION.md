# Settings system audit and migration map

Baseline: `ui/universal-media-downloader-20261223` at `e526e0e4b4669b4d60f476e08a8e377b945dc990`.
Reference: YTDLnis v1.9.2 settings modules at source commit `3dad3704fbb88e16e03a8456423efefe80482e9c` (`root_preferences.xml`, `general_preferences.xml`, `downloading_preferences.xml`, `processing_preferences.xml`, `advanced_preferences.xml`, `folders_preference.xml`, `updating_preferences.xml`, `app_update_preferences.xml`, `temporary_files_preferences.xml`) and its modular settings/search implementation.
Scope: audit of checked-in source; this is not a claim that every option has been exercised on-device.

## 1. Existing settings inventory

| Existing area | Current controls / capabilities | Persistence |
|---|---|---|
| General / startup | startup destination HOME/DOWNLOADS; foreground clipboard link detection; ACTION_SEND/ACTION_VIEW share intake; progress/completion/failure notifications; keep screen on; notification permission status and Android battery-optimization settings entry | DataStore `startup_destination`, `clipboard_link_detection`, `receive_shared_links`, `progress_notifications`, `failure_notifications`, `keep_screen_on`; completion in `download_notify_completion` |
| Appearance | SYSTEM/LIGHT/DARK/OLED; Android 12+ dynamic color; accent palette and dynamic-color/OLED disable rules | DataStore `theme`, `dynamic_color`, `accent` |
| Storage / naming | MediaStore default Download directory or persisted SAF tree URI; filename template shared across engines; restrict incompatible characters; max filename length; split output by extractor/site, playlist, media type; temporary-file cleanup | DataStore `download_tree_uri`; `youtube_*_output_template`, `bili_*_name_template`, `youtube_restrict_filenames`, `youtube_max_filename_length`, `youtube_split_output_by_*`, `cleanup_partial_files` |
| Download behavior | max active downloads; max concurrent fragments (1–256); Wi-Fi-only; retry/fragment retry/socket timeout; rate limit/buffer size; download delay; Bilibili retry count; download archive; duplicate policy; incognito; skip prefetch | DataStore `youtube_max_concurrent`, `youtube_max_connections`, `youtube_wifi_only`, `ytdlp_retries`, `ytdlp_fragment_retries`, `ytdlp_socket_timeout`, `ytdlp_rate_limit`, `ytdlp_buffer_size`, `youtube_download_delay_seconds`, `bili_retry_count`, `ytdlp_download_archive`, `download_duplicate_policy`, `download_incognito`, `download_dont_fetch_data` |
| Queue / history | PARALLEL/SEQUENTIAL; max active task count; Wi-Fi and charging constraints; history retention days/count; failed-task retention; clear terminal history | DataStore `queue_execution_mode`, `queue_only_charging`, `history_retention_days`, `history_max_items`, `retain_failed_tasks`; max tasks and Wi-Fi in Youtube settings above |
| Default formats / media | default resolution; VIDEO/AUDIO_ONLY; MP4/MKV general container; Bilibili output container; audio format/quality; video/audio codec and format IDs; format sorting; remux/recode; thumbnail conversion; manual/auto subtitles, languages, subtitle format, keep/embed/burn; metadata, description, info JSON, thumbnail, chapters; chapter split, clip start/end, force keyframes, multiple audio streams; SponsorBlock toggle/categories/API URL; DeArrow; lyrics and providers; Bilibili cover/danmaku/subtitles/burn | DataStore `default_quality` plus corresponding `youtube_*`, `ytdlp_*`, `recode_video_format`, `remux_video_format`, `thumbnail_format`, `bili_*` keys |
| Network / authentication | HTTP(S)/SOCKS5 proxy (no stored credentials); User-Agent, Referer, safe custom headers; Geo-bypass; IPv4 preference; certificate-check confirmation; Cookie enable; domain-matched encrypted Cookie profiles; Bilibili QR login; YouTube WebView login; cookies.txt / YTDLnis backup import; profile list and clear/logout | DataStore `youtube_proxy`, `youtube_custom_user_agent`, `youtube_custom_referer`, `youtube_custom_request_headers`, `youtube_geo_bypass`, `ytdlp_force_ipv4`, `ytdlp_no_check_certificates`, `youtube_use_cookies`; Cookie material stored separately through Keystore-backed vault/profile store |
| Runtime / advanced | bundled yt-dlp + EJS version; manual verified runtime update; app GitHub Release check/install; aria2c and Go direct-link engines (mutually exclusive); FFmpeg/ffprobe bundled and runtime-verified; Player Client profiles; PO Token provider and profiles; extractor args, format sort, command templates; settings backup/import; developer options | DataStore `youtube_use_aria2c`, `youtube_use_go_downloader`, `ytdlp_player_client*`, `ytdlp_auto_po_token_provider`, `ytdlp_extractor_args`, `ytdlp_format_sort`, `youtube_command_templates`; app/yt-dlp update check timestamps in SharedPreferences; runtime files in app-private storage |
| About / diagnostics | app version, component versions, third-party notices and license text; per-task diagnostic logs exist in code | BuildConfig/assets; log store in app-private storage |

## 2. YTDLnis-equivalent gaps and capability boundaries

| YTDLnis concept / requested option | Current state | Treatment |
|---|---|---|
| Searchable, modular settings registry | Search catalogue and seven pages already exist; direct section targeting exists | Keep the existing architecture; complete and normalize the catalogue rather than replace it |
| Language / locale override | No app locale preference or locale application path found in the inspected settings model | Do not expose a fake switch; mark unsupported until app-wide locale handling is implemented |
| App icon, navigation customization, home recommendations/search engine | Not part of this downloader's current product behavior | Out of scope; do not copy YTDLnis-only product features |
| Custom download scheduler / scheduled start-end times | WorkManager queue constraints exist; no user-defined clock scheduler found | Unsupported; no placeholder controls |
| Download log export | Task logs exist; an export action was not found in the settings UI inspected | Missing; keep diagnostic logs internal until a safe export flow is implemented |
| Playlist item cap / skip live, premiere, cancelled content | No persisted settings fields or complete UI/engine mapping found | Missing; do not surface until yt-dlp arguments and Bilibili engine behavior are wired and tested |
| aria2 RPC host/port/secret/connections | Bundled aria2c binary is linked into the yt-dlp process PATH; no RPC daemon/configuration path found | Not applicable to the current local-process integration; expose actual enable/status only, no fake RPC fields |
| FFmpeg enable/disable or mux concurrency | FFmpeg/ffprobe are bundled, installed and verified; no user toggle or mux concurrency scheduler found | FFmpeg status is informational; do not imply it can be disabled. Mux concurrency remains unsupported |
| App update channel | App updates query latest GitHub Release; no stable/beta channel selector found | Only the existing Release channel is real; do not show a decorative channel selector |
| Backup / restore full database | Settings JSON import/export exists; Cookie material is deliberately excluded from settings backup; Room database backup not found in inspected UI | Label backup scope precisely; no claim of database backup |
| Proxy bypass local addresses / system proxy selector | App-level proxy URL only | Missing; current blank means direct, not a configurable system proxy |
| Retry failed task from settings | Task retry belongs to task/queue UI, not the global settings page | Keep as task action, do not duplicate as a settings preference |

## 3. Duplicate entries and semantic conflicts

1. The settings enum contains legacy `ACCOUNTS`, `FOLDERS`, and `ABOUT` routes in addition to the canonical seven destinations. The current dispatcher routes the account content through NETWORK and About through UPDATING; the legacy routes are redundant and should not become additional home categories.
2. Account authentication is intentionally one destination under NETWORK: QR login, WebView login, cookie import, profile management, and logout. Cookie use/domain matching is a network behavior; credential lifecycle stays in the account section. Avoid a second top-level Cookie page.
3. Queue scheduling is split correctly by concern: fragment concurrency and per-engine retry parameters are download/network controls; active task limit, sequential/parallel policy, charging constraint and retention are queue/history controls. Search must land at the exact owning section.
4. Download archive/duplicate policy is a per-download behavior, not history retention. Keep it under download behavior and avoid presenting it as history cleanup.
5. General completion notifications are stored in `YoutubeDownloadSettings.notifyOnCompletion`, while progress/failure and other general behavior live in `AppGeneralPreferences`. Keep one visible notification section and make the split persistence explicit in the mapping.
6. App update and yt-dlp runtime update are two distinct update mechanisms. They must remain separately labelled and must not share a misleading version/channel control.
7. FFmpeg is a bundled required runtime for media operations, not an optional external downloader. aria2c and Go downloader are alternative direct-link download engines, not FFmpeg alternatives.

## 4. Canonical seven-group destination map

| New first-level group | Page / section | Layer | Data fields / source |
|---|---|---|---|
| 通用与外观 | Theme, dynamic color, accent | Top-level page; compact segmented/chips | `theme`, `dynamic_color`, `accent` |
| 通用与外观 | Startup, clipboard detection, share intake | Subsection | `startup_destination`, `clipboard_link_detection`, `receive_shared_links` |
| 通用与外观 | Progress/completion/failure notifications, permission, battery optimization, keep screen on | Subsection; system actions inline | `progress_notifications`, `failure_notifications`, `download_notify_completion`, `keep_screen_on`; Android system state |
| 下载与存储 | SAF / default directory | Subpage section; system picker | `download_tree_uri` |
| 下载与存储 | Filename template, invalid-character policy, length, subfolders | Subpage section | `youtube_*_output_template`, `bili_*_name_template`, `youtube_restrict_filenames`, `youtube_max_filename_length`, `youtube_split_output_by_*` |
| 下载与存储 | Fragment concurrency, Bilibili retries, cleanup, archive and duplicate behavior | Subpage section | `youtube_max_connections`, `bili_retry_count`, `cleanup_partial_files`, `ytdlp_download_archive`, `download_duplicate_policy` |
| 默认格式与媒体处理 | Default quality, download mode, containers, codecs, audio preferences, format IDs/sorting | Subpage section | `default_quality`, `youtube_download_mode`, `youtube_container`, `bili_output_container`, `youtube_audio_format`, `youtube_audio_quality`, codec/format keys |
| 默认格式与媒体处理 | Subtitles, thumbnails, metadata, chapters, clips, SponsorBlock, lyrics, Bilibili cover/danmaku/subtitles | Subpage sections; complex values in dialogs | matching `ytdlp_*`, `youtube_*`, `bili_*`, `sponsorblock_api_url` |
| 网络、代理与账号认证 | Proxy, request identity/headers, retries, timeout, rate limit, IPv4, Geo-bypass, certificate warning | Subpage sections; header editor in dialog/subpage | `youtube_proxy`, `youtube_custom_*`, `ytdlp_retries`, `ytdlp_fragment_retries`, `ytdlp_socket_timeout`, `ytdlp_rate_limit`, `ytdlp_buffer_size`, `ytdlp_force_ipv4`, `youtube_geo_bypass`, `ytdlp_no_check_certificates` |
| 网络、代理与账号认证 | QR, WebView, cookies.txt/YTDLnis import, saved Cookie profiles, domain matching, enabled state | Unified account center; import/credential editing in dialogs | Keystore-backed `CookieVault` / `YoutubeCookieProfileStore`; `youtube_use_cookies` |
| 运行时与高级 | yt-dlp/EJS version, update action, Player Client, PO Token, custom args/templates, downloader integration, debug/log/backup/reset | Subpage; dangerous actions in confirmation dialogs | runtime manifest/private files; `youtube_use_aria2c`, `youtube_use_go_downloader`, `ytdlp_*`, `youtube_command_templates`; settings JSON |
| 队列与历史 | Parallel/sequential, active task limit, Wi-Fi/charging, retention days/count, failed-task retention, clear history | Subpage; clear action in confirmation dialog | `queue_execution_mode`, `youtube_max_concurrent`, `youtube_wifi_only`, `queue_only_charging`, `history_retention_days`, `history_max_items`, `retain_failed_tasks`; Room tasks |
| 更新与关于 | App Release check/install; yt-dlp runtime check/update; app/runtime versions, licenses, permissions | Subpage; installer/system settings as explicit actions | GitHub Releases, PyPI verified runtime updater, BuildConfig/assets, Android system settings |

## 5. UI / interaction decisions

- Keep the existing seven destinations and existing Compose screen architecture; do not add duplicate routes for account, folders, or about.
- Use compact category rows and restrained icon containers; section rows remain dense and readable.
- Keep the search field on the settings root, with direct section navigation via `BringIntoViewRequester`; every catalogue entry must point to an existing page and section ID.
- Keep an opaque surface top bar with divider/elevation so scrolling content cannot paint through it.
- The overview is informational only; it has no click affordance.
- Segmented controls / FilterChips are for mutually exclusive small sets; switches for true booleans; sliders or validated text inputs for numeric/text settings.
- Disable or omit unsupported options instead of persisting inert values.
- Settings reset must describe its actual scope. Download/media defaults must not imply that theme, queue, directory permission, cookies, or account credentials are reset.
- Credentials and tokens stay out of ordinary settings backup and logs.

## 6. Verification requirements

Run the repository workflow's actual commands: `gradle --no-daemon :app:lintDebug`, `gradle --no-daemon :app:testDebugUnitTest`, and `gradle --no-daemon :app:assembleDebug`. The CI workflow additionally prepares QuickJS and the pinned yt-dlp runtime before those commands. A successful GitHub Actions run is the build proof; do not infer a build result from a source commit.

## 7. Follow-up implementation status (2026-12-27)

The source changes on `work/settings-ia-rebuild-20261227` supersede the initial audit observations where noted:

- The settings home exposes the canonical seven destinations only. Folder configuration remains inside 文件夹与下载; account/Cookie management remains inside 网络与账号; About/license content remains inside 更新与关于.
- The search catalogue now has 169 unique searchable entries and 51 unique destinations (46 section anchors plus 5 individual filename-editor anchors). All 162 targets were checked against the current Compose page source; there are no missing targets, duplicate titles, or duplicate `sectionId` anchors.
- Search entries now identify individual controls including notification types, filename and directory rules, codecs, format IDs, subtitle languages and conversion, Bilibili sidecar formats, retry/timeout values, PO Token controls, queue limits, retention, and update components.
- Category entries use compact 40dp icon containers. Settings groups use labelled, rounded surface sections; switch rows no longer add a repeated leading icon and use 52dp/64dp minimum heights based on whether a supporting description is present.
- Filename settings support both one unified template and five independent output templates (YouTube video/audio, Bilibili video/audio/mixed). Each independent editor uses the existing safe template normalization and previews the extension for its output type; unified mode updates all five stored templates together. Searches for any of the five independent templates automatically switch to separate mode and scroll directly to that editor via a control-level bring-into-view anchor.
- Media preferences dependent on a parent feature remain visible but disabled while unavailable: SponsorBlock categories/API, Bilibili danmaku/subtitle formats and burn controls, audio-only output choices, manual/automatic subtitle language and embedding controls, lyrics options, format-sort expressions, and subtitle-burn presets. This makes the dependency discoverable without silently enabling its parent. Turning off manual subtitle download also clears subtitle burning to prevent a stale child option from remaining active.
- Media subtitle and metadata options are visible by default. Lower-level format selectors remain tucked under Advanced format options, and developer command/PO Token profile panels remain collapsed until opened. Searching one of those sections expands it before the target section is brought into view.
- The About page now has unique anchors for app information and usage instructions; the update page retains a separate anchor for runtime/component details. This prevents ambiguous search navigation.
- Diagnostic log export is implemented through SAF as a text file. Existing task logs are re-sanitized at export, URL text is masked, and the combined export is size-bounded. There is no independent global Debug toggle; the UI states this rather than inventing one.
- The Update/About page reports whether the current ABI package contains executable FFmpeg/ffprobe binaries and provides a direct Android install-source permission entry.
- Fragment concurrency, task-start delay, request retries, fragment retries and socket timeout sliders now keep a local drag value and persist only on release. Request-header and Referer editors now use strict validation with visible error feedback; legacy preference loading remains tolerant so an old malformed value cannot crash DataStore collection. Invalid individual User-Agent, rate-limit and buffer-size inputs also show inline errors and do not overwrite the last valid value.
- The download settings page no longer accepts unused default-quality parameters; the canonical default-quality control remains on the media-processing page only.
- The task-start delay slider now matches the persisted 0–300 second range, and Bilibili retry presets cover the full supported 0–20 range. The clipboard auto-detection default is consistent between the general preference model and first-read DataStore fallback.
- Source-level delimiter checks passed for all 14 settings screen/component files and the settings unit-test file; search catalogue verification found 169 unique titles mapped to 51 unique destinations with zero missing targets. This check verifies balanced Kotlin delimiters and catalogue-to-anchor mapping only; no emulator screenshots or post-edit Gradle/CI build were run in this pass, so these changes are not represented as visually or compile verified.

The following remain deliberately unsupported and must not be represented as functional toggles until their engine or system integration exists: app locale override, user-defined scheduled start/end times, full Room database backup/restore, local-address proxy bypass/system-proxy selector, aria2 RPC server settings, a separately configurable FFmpeg mux concurrency limit, live/premiere/cancelled-content policy controls, and a global Debug logging switch.
