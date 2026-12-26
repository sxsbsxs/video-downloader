# Universal Video Downloader for Android

A native Android downloader for collecting media links, inspecting available formats, managing persistent download jobs, and playing or sharing completed files locally.

The app uses a shared download and file-management layer with two source-resolution paths: a native Kotlin implementation for Bilibili, and an embedded yt-dlp runtime for YouTube and other extractors supported by the bundled runtime. A link being accepted or queued does not guarantee that its source can be downloaded; availability still depends on the extractor, account permissions, platform responses, and device compatibility.

> **Project status:** active alpha development. Current Android version is **0.2.0**. Features and site compatibility can change as upstream platforms and extractors change.

## What the app does

| Area | Current behavior |
|---|---|
| Link intake | Accepts pasted URLs, Android share-sheet text, mixed text, multiple links, Markdown links, raw Bilibili BV/av identifiers, and removes duplicate links. |
| Format inspection | Resolves source metadata and available formats before queueing; supports per-item format selection where the source exposes it. |
| Batch downloads | Parses multiple links together; supports selectable YouTube playlist entries and bounded expansion of supported Bilibili pages, seasons, series, and favorites. |
| Persistent tasks | Stores download tasks in Room and runs foreground work through WorkManager. Queue state is recovered after the app process restarts. |
| Task controls | Supports pause, resume, retry, cancel, and task removal, with progress, transfer speed, and merge-phase reporting where available. |
| Download library | The Downloads area separates active tasks from completed files and supports source filtering and search. |
| Local files | Completed media can be opened in the in-app Media3 player, shared with the Android Sharesheet, removed from the task list without deleting the file, or deleted together with its record. |
| Media processing | Bilibili DASH audio/video tracks are muxed through FFmpegKit. yt-dlp output options include video/audio mode, containers, metadata, thumbnails, subtitles, chapters, and other supported post-processing choices. |
| Account sessions | Bilibili QR login and in-app YouTube WebView login are supported. YouTube Netscape-format `cookies.txt` files can also be imported. |
| Network and queue preferences | Includes Wi-Fi/network constraints, task concurrency, proxy, retry/timeout, rate and buffer settings, and other validated download preferences. |
| Appearance | Supports system, light, dark, and OLED themes, plus configurable accent and dynamic-color preferences. |

## Source engines

| Engine | Implementation |
|---|---|
| Native Bilibili | Kotlin/OkHttp URL and metadata resolution, WBI-signed playurl requests, DURL/DASH track handling, P-page selection, collection expansion, QR authentication, and DASH muxing. |
| yt-dlp runtime | Embedded Android yt-dlp runtime for YouTube and other extractors included in the upstream yt-dlp ecosystem. Includes metadata/format probing, playlist expansion, progress parsing, cookie integration, and validated argument handling. |
| Optional aria2c | An ABI-specific aria2c runtime can be exposed to yt-dlp for supported download paths when enabled in settings. |

No fixed site-count guarantee is made. Extractor availability is determined by the version and configuration bundled with the app, and individual sites may require authentication or additional anti-bot verification.

## App navigation

The current main navigation has **Home** and **Downloads** as its two bottom-level destinations.

- **Home** accepts one or more links and starts the format-inspection flow.
- **Downloads** contains the active and completed sections, source filters, task search, task controls, and completed-file actions.
- **Settings** opens from the top app bar rather than occupying a separate bottom-navigation destination.
- Format selection, account login, and local playback are opened as focused sub-pages.

The app can also receive shared text through Android's standard text-share intent.

## Security and privacy

- Bilibili and YouTube sessions use separate AES-GCM keys held by Android Keystore.
- Cookie values are encrypted before local persistence. YouTube cookies can be imported from Netscape-format text files.
- The application disables Android backup and cleartext network traffic.
- SafeLog redacts common Cookie, Authorization, token, and password patterns. Raw cookies, credentials, response bodies, and sensitive headers must not be logged.
- Signed media CDN URLs are not stored as resumable task metadata; task recovery uses URL fingerprints and HTTP validators instead.
- Never commit real account credentials, exported cookie files, keystores, signing passwords, or other secrets.

## Architecture

The Android application is implemented in Kotlin with Jetpack Compose and Material 3.

| Package | Responsibility |
|---|---|
| `data/model`, `data/db` | Download task model, Room database, DAO, and type converters. |
| `data/settings` | DataStore-backed application and download preferences with input normalization. |
| `domain` | Download repository, state machine, media format models, and queue policies. |
| `engine` | Shared engine contract, source routing, multi-link parsing, download manager, and resumable transfer support. |
| `engine/bilibili` | Bilibili URL parsing, metadata and collection probes, WBI signing, DASH selection, and native download engine. |
| `engine/ytdlp` | Embedded yt-dlp integration, metadata and playlist probes, format/progress parsing, runtime patching, PO Token helpers, and aria2c integration. |
| `security` | Android Keystore cookie vault, Netscape cookie codec, Bilibili QR login, YouTube WebView cookie capture, and redacted logging. |
| `worker` | WorkManager foreground download worker and process-restart recovery. |
| `storage`, `postprocess` | Output-path and filename policies, size estimation, and media-sidecar helpers. |
| `ui` | Compose navigation, home and downloads screens, settings, format selection, account flows, and Media3 playback. |

### Main dependencies

- Kotlin, Jetpack Compose, Material 3, Gradle Version Catalog, Java 17
- Room, DataStore, WorkManager, Hilt, Kotlin Coroutines
- Retrofit and OkHttp
- Embedded yt-dlp Android runtime and optional aria2c integration
- FFmpegKit for media muxing and Media3 for local playback
- ZXing for Bilibili QR-code rendering

## Android compatibility and APK variants

- **Minimum Android version:** Android 7.0 (API 24).
- **Compile SDK / target SDK:** 36.
- **Current native ABI splits:** `arm64-v8a` and `x86_64`.
- **Universal APK:** includes both ABIs packaged by the current build.
- **Not currently built:** `armeabi-v7a` and `x86`. The bundled yt-dlp Android native runtime does not currently provide the required binaries for these targets.

Install the ABI-specific APK that matches the device when available. Use the universal APK when the device ABI is uncertain. The minimum Android API level is an OS compatibility floor; it is not a promise that a separate APK is built for every Android release.

The authoritative ABI list is the `splits.abi` configuration in `app/build.gradle.kts`. See [the Android build matrix](docs/android-build-matrix.md).

## Build and verification

The project uses JDK 17, Gradle 8.13 in CI, and Android SDK 36.

Run the same verification tasks used by CI:

`gradle --no-daemon :app:lintDebug :app:testDebugUnitTest :app:assembleDebug`

The GitHub Actions workflow runs on pushes and pull requests targeting `main`, on `v*` tags, and through manual dispatch.

- The verification job runs debug lint, unit tests, and the debug APK build. Successful debug APKs and test reports are uploaded as workflow artifacts.
- The signed release job runs after verification. It requires the repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`.
- Signed release APKs are uploaded as workflow artifacts. A GitHub Release is published when a `v*` tag is pushed.

An APK is not considered a verified release merely because a build was started or an artifact exists. Check that the corresponding workflow completed successfully and that the expected APK files were uploaded.

## Known limitations

- This is an alpha project, not a guarantee of universal site compatibility. Login requirements, regional availability, anti-bot challenges, extractor regressions, and upstream API changes can prevent individual downloads.
- Bilibili authentication, playurl, and collection endpoints require ongoing verification against current platform responses and legitimate account access.
- Bilibili quality options are limited to those returned by the current playurl response. The bounded fallback behavior does not bypass membership, paid-content, regional, DRM, or other access restrictions.
- YouTube playlist expansion applies a per-video quality ceiling; it does not individually probe every playlist item for an exact format ID before enqueueing.
- The embedded yt-dlp wrapper does not expose every upstream option. Only settings and validated argument-template options wired into the app should be treated as supported.
- Subtitle, thumbnail, metadata, and post-processing behavior varies by extractor and output format.
- In-app playback depends on the installed Media3 decoder stack. A completed file can still be unplayable on a device if its codec or container is unsupported.
- Full instrumentation and Compose UI test coverage is not yet complete.

## Compliance

Download only content that you are authorized to access and preserve. DRM circumvention, paid-content bypass, and bypassing platform security controls are out of scope. Respect each platform's terms and applicable law. Third-party components retain their respective licenses; review yt-dlp, FFmpegKit, and other dependency distribution obligations before redistributing builds.
