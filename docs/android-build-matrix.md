# Android release APK matrix

The current release build produces two ABI-specific APKs plus one universal APK. This matrix follows the ABI list configured in `app/build.gradle.kts`.

| Variant | Android CPU ABI | Intended devices |
|---|---|---|
| arm64-v8a | 64-bit ARM | Most current Android phones and tablets |
| x86_64 | 64-bit Intel/AMD | x86_64 Android emulators and devices |
| universal | arm64-v8a + x86_64 | Fallback when the device ABI is uncertain |

## Not currently supported by the packaged native runtime

- `armeabi-v7a` (32-bit ARM)
- `x86` (32-bit Intel)

These variants are intentionally not listed as build outputs. The embedded yt-dlp Android runtime currently provides the native binaries required by this project for `arm64-v8a` and `x86_64`; creating extra APK names without matching native libraries would not add device compatibility.

The app's minimum Android API is 24 (Android 7.0). This is one OS compatibility floor, not a separate APK for every Android release.

The universal APK is larger because it packages the native libraries for both included ABIs. Prefer the matching ABI-specific APK when possible.
