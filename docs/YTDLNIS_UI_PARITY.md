# YTDLnis 1.9.2 UI parity work

## Reference build

- Upstream: https://github.com/deniscerri/ytdlnis
- Release: `v1.9.2` (published 2026-12-25)
- Source commit used for comparison: `3dad3704fbb88e16e03a8456423efefe80482e9c`
- Release: https://github.com/deniscerri/ytdlnis/releases/tag/v1.9.2
- Source snapshot: https://github.com/deniscerri/ytdlnis/tree/3dad3704fbb88e16e03a8456423efefe80482e9c

The implementation compares against the shipped release screenshots and the source at the exact release commit, not an old branch or third-party mock-up.

## Visual and interaction mapping

| YTDLnis area | This app | Work in this parity pass |
| --- | --- | --- |
| Home: toolbar, URL SearchBar, media result tile, audio/video actions | `HomeScreen`, root app bar | Replaced nested form cards with a single URL field, compact paste/import actions, full-bleed media preview and in-card audio/video actions. Single URLs now open the download option sheet. |
| Bottom navigation: Home / Downloads / More | `StudioBottomDock`, `MainTab` | Replaced custom two-tab pill dock and settings shortcut with a three-destination Material navigation surface. |
| Downloads: dense media rows, state and filter chips | `DownloadsScreen`, `DownloadQueueItem`, `CompletedBannerCard` | Consolidated status filters into one horizontal strip; reduced repeated headings/actions; made active tasks thumbnail-first rows and retained completed media cover cards. |
| Download options sheet: cover header, scheduling, Audio / Video / Command tabs, format choices | `DownloadQuickSheet`, `DownloadQuickSheetComponents` | Switched to underline tabs and reduced sheet/card geometry; preserved scheduling, formats, custom arguments and enqueue behavior. |
| Format selection and batch/playlist selection | `FormatSelectionScreen`, `FormatSelectionComponents` | Reduced root spacing, source panel padding, sticky footer radius/elevation while retaining multi-link, playlist, Bilibili collection/page selection. |
| Settings root and preference categories | `SettingsScreen`, `SettingsComponents` | Removed the oversized summary hero and card-based category treatment; compact search and preference-style category rows; retained seven functional groups and search anchors. |
| Account / Cookie preferences | `SettingsAccountsPage`, `CookiesScreen` | Replaced separate large login cards and cookie profile cards with compact preference sections/rows; retained QR login, in-app web login, cookie profile operations and encrypted storage. |
| Appearance and Material theme | `Color.kt`, `Theme.kt` | Replaced the blue-first palette with neutral Material You light/dark surfaces and lavender primary accents; kept dynamic color and OLED mode. |

## Product constraints retained

The YTDLnis interaction model is being adapted to this app's own feature set. Existing Bilibili native parsing/login, yt-dlp site coverage, playlist and batch handling, the download queue, cookie profile vault, settings persistence, and local media actions must remain functional. A visual match must not introduce dead controls or pretend to support settings that have no runtime implementation.

The upstream project is GPL-3.0. This branch uses its released application as a visual and interaction reference; when importing any source implementation, preserve compatible licensing and attribution notices.

## Verification checklist

- [ ] Latest branch commit passes Android Lint.
- [ ] Latest branch commit passes unit tests.
- [ ] Latest branch commit produces a Debug APK.
- [ ] Home: single URL, multiple URLs, plain search text, clipboard detection, paste, import text, recent history.
- [ ] Single-link action opens the option sheet; audio/video tabs, format selection, scheduling and custom command still work.
- [ ] Downloads: active, queued, completed, failed and cancelled filters; search, sorting, type filters, pause/resume/retry/cancel, details/log and file actions.
- [ ] Settings: all seven categories, search-to-section anchors, theme, download path, format/media settings, proxy, account login, cookie import and runtime tools.
- [ ] Cookie profile rows: enable/disable, open details, copy, delete confirmation, file/clipboard import and create profile.
- [ ] Manual visual inspection on a real device or emulator at common phone widths, both light and dark themes, and with system navigation insets.

## Current status

The source-level layout pass is in progress. GitHub Actions is the build gate. A successful compile/lint/test does not substitute for a rendered-device visual review; no pixel-perfect claim is made until screenshots of the new APK have been compared against the release screenshots.
