# Settings architecture audit and mapping

Baseline branch: ui/universal-media-downloader-20261223. Initial audit commit: e526e0e. Implementation baseline: 2ed10aa; ongoing UI and search implementation is recorded in the branch history.
Reference architecture: YTDLnis settings registry with General, Downloading, Folder, Processing, Advanced, Updating and Temporary Files modules. This project retains its native Compose/Material 3 UI and Preferences DataStore schema.

## Existing persisted settings and new placement

| New group | Existing settings / source fields | Storage | UI level |
|---|---|---|---|
| 通用与外观 | theme, dynamic color, accent, startup destination, clipboard detection, share receiver, progress/failure/completion notifications, keep screen on | theme, dynamic_color, accent, startup_destination, clipboard_link_detection, receive_shared_links, progress_notifications, failure_notifications, download_notify_completion, keep_screen_on | Theme and common behavior on group page; system permissions via OS intent |
| 下载与存储 | SAF destination, output templates, extractor/playlist/media-type folders, filename restriction/length, Bilibili naming templates, partial-file cleanup, download archive and duplicate policy | download_tree_uri, youtube_output_template, youtube_audio_output_template, youtube_split_output_by_extractor, youtube_split_output_by_playlist, youtube_split_output_by_media_type, youtube_restrict_filenames, youtube_max_filename_length, bili_*_name_template, cleanup_partial_files, ytdlp_download_archive, download_duplicate_policy | Folder/template editor and cleanup in subgroups; filename template editor is an advanced field |
| 下载与存储 | fragment concurrency, Bilibili retry, no-prefetch, incognito | youtube_max_connections, bili_retry_count, download_dont_fetch_data, download_incognito | Compact controls on download behavior page |
| 默认格式与媒体处理 | quality, video/audio mode, container, audio codec/quality, preferred format IDs and codec preferences, remux/recode, subtitle and auto-subtitle options, metadata, thumbnail, chapters, lyrics, DeArrow, SponsorBlock, Bilibili cover/danmaku/subtitle | default_quality, youtube_download_mode, youtube_container, youtube_audio_format, youtube_audio_quality, youtube_preferred_*_format_id, youtube_*_codec, recode_video_format, remux_video_format, ytdlp_*, youtube_lyrics_*, youtube_dearrow_enabled, ytdlp_sponsorblock*, bili_default_*, bili_output_container | Common format chips on page; advanced format, subtitle and metadata settings in subgroups |
| 网络、代理与账号认证 | proxy, cookies enabled, UA, Referer, request headers, Geo-bypass, retry counts, fragment retries, socket timeout, rate limit, buffer size, IPv4, certificate validation | youtube_proxy, youtube_use_cookies, youtube_custom_user_agent, youtube_custom_referer, youtube_custom_request_headers, youtube_geo_bypass, ytdlp_retries, ytdlp_fragment_retries, ytdlp_socket_timeout, ytdlp_rate_limit, ytdlp_buffer_size, ytdlp_force_ipv4, ytdlp_no_check_certificates | Network controls in subgroups; account and Cookie manager is a dedicated section in this group |
| 网络、代理与账号认证 | Bilibili QR login, YouTube WebView login, Cookie profile import/manage, domain matching and encrypted vault | Cookie profile store / Android Keystore; not plaintext DataStore | Dedicated account and authorization section |
| 运行时与高级 | yt-dlp runtime version/update, Player Client profiles, PO Token provider/policy, extractor args, custom args, command templates, aria2c, bundled Go downloader, settings backup/restore | ytdlp_*, youtube_player_client*, youtube_auto_po_token_provider, youtube_fetch_pot_policy, youtube_extractor_args, extra_download_args, youtube_command_templates, youtube_use_aria2c, youtube_use_go_downloader | Separate runtime, downloader, token and backup subgroups |
| 队列与历史 | max active tasks, parallel/sequential mode, Wi-Fi, charging, history retention days/count, failed-task retention, clear terminal task history | youtube_max_concurrent, queue_execution_mode, youtube_wifi_only, queue_only_charging, history_retention_days, history_max_items, retain_failed_tasks | Queue policy and history maintenance page |
| 更新与关于 | app release check/install, yt-dlp runtime update, component versions, licenses, app build information | Release/runtime services and BuildConfig; not a user preference | Update page and About subgroup |

## Current settings inventory by group

- 通用与外观：SYSTEM/LIGHT/DARK/OLED theme, dynamic color, accent, startup destination, clipboard link detection, shared-link receiver, progress/failure/completion notification preferences, keep-screen-on, Android notification permission and battery optimization status.
- 下载与存储：SAF tree URI, per-engine filename templates, filename restriction and max length, extractor/playlist/media-type subfolders, fragment concurrency, Bilibili retry, partial-file cleanup, download archive, duplicate policy, incognito mode and skip-prefetch mode.
- 默认格式与媒体处理：default quality, video/audio mode, video container, audio format/quality and conversion, preferred format IDs, codec preferences, subtitle language/format/auto-subtitles/embed/burn, metadata, description/info JSON, thumbnail, chapters, clip start/end, SponsorBlock categories, lyrics, DeArrow and Bilibili cover/danmaku/subtitle output.
- 网络、代理与账号认证：HTTP(S)/SOCKS5 proxy URL, cookies enablement, User-Agent, Referer, extra headers, Geo-bypass, request and fragment retries, socket timeout, rate limit, buffer size, IPv4 preference, certificate validation, QR login, WebView login, Cookie import and encrypted profile management.
- 运行时与高级：yt-dlp runtime updater, Player Client and profiles, PO Token WebView provider and policy, extractor args, restricted custom arguments, command templates, aria2c flag, bundled Go downloader, settings backup/restore and reset.
- 队列与历史：parallel/sequential execution, max active tasks, Wi-Fi-only, charging constraint, retention days/count, retain-failed preference, clear terminal task records.
- 更新与关于：app update check/install, yt-dlp runtime check/update, component version details, build information and third-party licenses.

## Duplicate-entry cleanup

- Folder and naming controls are part of Download & Storage. SettingsPage.FOLDERS is not a second root destination.
- Account authorization is a section inside Network, Proxy & Accounts. SettingsPage.ACCOUNTS is not a second root destination.
- About and licenses are part of Updates & About. SettingsPage.ABOUT is not a second root destination.
- Queue policy is configured only in Queue & History. The Downloads screen owns task filtering, sorting and task actions, not a second queue-configuration page.
- The root settings index contains exactly the seven requested first-level groups. Search results route to the actual page and section identifier.

## Capability gaps: not presented as active settings

- Notification permission and battery optimization are Android system state, not app-owned preferences. The UI reads system state and opens the relevant system settings screen.
- SAF destination is stored as a tree URI and requires Android persisted URI permission; it is not a raw filesystem path.
- Cookie material and PO Tokens are excluded from settings JSON. Cookie profiles are encrypted separately; settings export redacts token-bearing values.
- FFmpeg is bundled and used for muxing/transcoding/subtitle burn-in. No separate user-facing FFmpeg concurrency preference exists in the current model.
- SponsorBlock is supported by yt-dlp and is a functional preference, not a placeholder.
- aria2c and the bundled Go downloader have separate engine flags. RPC endpoint/password/external daemon connection settings are not part of the current model.
- There is no current app-owned setting for language/locale, density scaling, IPv6-only mode, bypass-local proxy rules, charging-completion action, playlist item cap, skip-live/skip-premiere, or database backup. Do not display these as working controls until an execution path and persisted schema are added.
- App update checking and yt-dlp runtime update are implemented. A generic automatic background update channel is not represented as a persisted preference.

## Baseline CI failures

The most recent Actions run for baseline commit e526e0e failed during Kotlin compilation. Its log reported unresolved Check icons at four call sites, a wrong completion-notification callback argument, an unresolved normalized variable in User-Agent validation, a missing RectangleShape import, and malformed settings-category list syntax. Commit 2ed10aa addresses those compiler errors; the subsequent Actions run is the verification authority.


## UI reference lock — YTDLnis v1.9.2

Reference release: [YTDLnis v1.9.2](https://github.com/deniscerri/ytdlnis/releases/tag/v1.9.2), published 2026-12-25. The target source is the `v1.9.2` tag, not an older branch or a screenshot-only imitation.

Reference source read for the settings information architecture and interaction:
- `app/src/main/res/layout/activity_settings.xml`: large collapsing settings toolbar, search bar and full-screen search presentation.
- `app/src/main/res/xml/root_preferences.xml`: compact root entries, separate Backup & Restore and About groups.
- `app/src/main/res/navigation/settings_nav.xml`: independent destinations for general, folders, downloading, processing, updating, app/runtime updates and advanced settings.
- `app/src/main/java/com/deniscerri/ytdl/ui/more/settings/SettingsRegistry.kt`: recursive preference indexing and search-to-module routing.
- `app/src/main/java/com/deniscerri/ytdl/ui/more/settings/SettingsActivity.kt` and `search/SettingsSearchAdapter.kt`: grouped search results, live switch/seekbar values and preference deep links.
- `app/src/main/java/com/deniscerri/ytdl/util/GroupedListUtil.kt` and `BaseSettingsFragment.kt`: segmented Material preference rows, compact row spacing, rounded group ends and system inset handling.
- `app/src/main/res/xml/general_preferences.xml`, `folders_preference.xml`, `downloading_preferences.xml`, `processing_preferences.xml`, `advanced_preferences.xml`, `updating_preferences.xml`, and `temporary_files_preferences.xml`: actual preference categories and secondary destinations.

Implementation mapping in this repository:
- The seven user-requested top-level categories remain the root destinations; account authorization is a child page of Network & Proxy, and Cookie profiles open the dedicated Cookie manager.
- The root uses a large collapsing Material 3 app bar, persistent global search entry, compact segmented preference entries, and distinct Backup & Restore and About groups.
- Subpages share one segmented group style: restrained group labels, surface-container rows, 20dp outside corners, 4dp inside corners and 2dp row separation.
- Search indexes 130 setting entries grouped by category. Ordinary preferences open the owning subpage and scroll to a unique section anchor; Cookie-management results open the multi-profile Cookie manager directly. Forty-seven Boolean preferences expose live switches in search, and nine numeric preferences expose live sliders that persist on release.
- Account authorization is a dedicated subpage. QR login, WebView login, migration import and Cookie management are visible actions, not hidden under an unreachable menu.
- The YouTube isolated WebView login uses separate mobile/desktop controls, a dedicated refresh action, DOM Storage for first-party login sessions, a bounded WebView surface and page-progress feedback. File/content access remains disabled and the WebView cookie store is isolated from the main app process.
- Existing DataStore values, Room tasks, encrypted Cookie profiles, login services and download engine calls remain the data/behavior source. The redesign changes presentation and navigation, not the download backend.


## Search interaction and navigation audit

The settings catalog now includes 92 indexed entries. This is a curated index of the actual settings exposed by this application, rather than a synthetic list of every YTDLnis option. The current searchable controls include:

- 33 live Boolean controls, mapped to the same callbacks used by the owning page. This includes dynamic color, clipboard/share handling, notifications, Wi-Fi and charging constraints, filename safety, Bilibili media attachments, subtitle/metadata behavior, network preferences, downloader backends, PO Token automation and download archive behavior.
- Nine persisted numeric controls: active concurrent tasks (1–10), HLS/DASH concurrent fragments (1–256), maximum filename length (64–240), history retention days (1–3650), history item count (50–10000 in 50-item increments), download start delay (0–60 seconds), request retries (0–100), fragment retries (0–100), and socket timeout (5–300 seconds). The value label updates while dragging; the value is committed when the gesture finishes. Default quality remains exclusively in the Processing page; the Download page's fragment section is labelled accordingly.
- Other preferences open their owning page, then request the matching group/row to be brought into view. Cookie-management results invoke the existing multi-profile manager directly.
- Section anchors have been separated where several settings groups previously reused one ID, including dynamic color/accent, About/usage, component details, Player Client URL matching, PO Token policies and developer command templates. Search navigation also expands the relevant advanced/collapsible settings groups before scrolling to the target.
- Dependent media options (Bilibili danmaku/subtitle formats, audio-only format/quality, lyrics options and FFmpeg burn presets) remain visible but disabled when their parent feature is off; search does not silently switch on a parent feature.
- Player Client URL profiles use compact segmented rows with inline enable switches instead of individual large cards.

The search control bindings were source-audited against both getter and setter branches. Each catalog switch key currently has a corresponding read value and persistent update handler. This is a source-level consistency check, not a substitute for running the final Android build or device interaction tests.

Visual limitations: repository source and the published release package metadata were inspected. The YTDLnis release APK itself was not installed into an emulator in this session, and this repository's Android CI does not provide rendered device screenshots. Therefore source-level structure is verified; pixel-level parity across light/dark/OLED themes and large-font device states still requires an emulator/device screenshot comparison.
