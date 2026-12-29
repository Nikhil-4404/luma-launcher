# Luma build and storage

One native Android app, `app.cineproj.luma`. Version 0.9.4, code 20. Android 10 minimum (API 29), compile and target API 36. Kotlin 2.2.21 and Compose with BOM 2025.09.01, Material 3, Activity Compose 1.11.0 and Core KTX 1.17.0. Android Gradle Plugin 8.13.2, Gradle 8.13, build tools 35.0.0, Java 21 toolchain and JVM 17 bytecode. JUnit 4.13.2 covers pure logic.

## Rebuild on this PC

Use a separate PowerShell process from `D:\cineproj` so the temporary environment is scoped to the build.

```powershell
pwsh -NoProfile -File .\build.ps1
```

The script runs `:app:testDebugUnitTest` and `:app:assembleRelease`, verifies the APK signature, then copies the result to `Luma.apk`. For focused UI checks, `-ReleaseOnly` skips the debug unit suite and retains release signing and manifest checks. Release uses R8 and resource shrinking. Keep `.local/signing` private and intact. The key and password are needed to sign updates accepted by an existing installation. A new key would change the signing identity.

`environment.ps1` points to the existing JDK 21.0.11 and puts downloaded SDK components, Gradle home, emulator data and temporary paths under `.local`. Gradle also produces project-local build outputs. Project versions live in the Gradle files. Keep versions explicit and verify updates before changing them. Use `setup.ps1` for missing build tools and `setup.ps1 -Emulator` for the optional API 36 AOSP image and platform tools. The setup script checks upstream archive hashes. `tools/emulator.ps1` launches the headless test emulator on port 5580. For an alternate API 29 test, run `setup.ps1 -Android10` and `tools/emulator.ps1 -Api 29` after stopping the API 36 emulator. Each virtual device has private storage under `.local/avd`.

## Local privacy

Version 0.9.3 keeps one in-memory settings draft for the customization session. Undo holds up to 30 snapshots of editable fields. Apply writes changed keys together. The previous appearance and favorite groups remain device-local. Rotation uses the visible Home clock, and blur runs on a bounded image off the UI thread. No new dependencies or permissions.

Version 0.9.1 adds REQUEST_DELETE_PACKAGES. The shared app menu sends ACTION_DELETE with the package URI of the selected launcher entry. Android handles confirmation and the existing LauncherApps callback refreshes the list after removal.

The framework BiometricPrompt requests a strong biometric or device credential on Android 11 and later. On Android 10 it allows the device credential alongside the platform biometric prompt. USE_BIOMETRIC is the only permission added in 0.9.0. Each activity holds its own transient authorization. Protected panels request FLAG_SECURE. The locks control Luma screens, leaving installed apps and Android settings independent.

Android backup is disabled. The legacy full backup rules and the cloud and device transfer sections of the data extraction rules exclude every storage domain used by Luma. Calendar privacy omits the title column. Security switches stay out of portable appearance data and named looks.

Photo import stages at most 32 MiB, checks still image dimensions before decoding, limits output to 3,200 pixels on the longest edge and re-encodes as JPEG. Local cleanup targets the two photo slots, the independent Home crop and staging files. Weather uses a 256 KiB limit per HTTPS response with redirects disabled. Plain icon indexes are limited to 4 MiB, with depth and entry limits for both compiled and plain indexes.

## Personalization

The editors use detached Settings instances with the same validated options. A commit copies the relevant fields in one preferences editor. Named looks use a local JSON object. Saved personal photo references are versioned. A replaced private photo falls back to the current image. Portable appearance exports exclude package names, icon overrides, named snapshots and image data.

Icon packs are queried by launcher theme intents. A bounded appfilter parser resolves components to drawables from installed resources. Bitmaps use a separate 4 MiB cache. A missing mapping falls back to a Luma style. The app loads no code from other packages. The glass renderer samples only Luma artwork, using the system blur effect on supported versions. Older devices and the phone wallpaper mode receive a translucent surface.

## Boundaries

- Android Home role, LauncherApps and the current Android user handle provide discovery and launching. Manifest queries cover launcher entries and alarm handlers. The icon points to PreviewActivity, and Android resolves the Home category to MainActivity. Both use the AndroidX Back dispatcher. The catalog registers for package updates for the lifetime of the activity. A serial queue batches callbacks for 120 ms and updates affected packages. Startup, retries and batches above eight packages use the full catalog. An activity has byte-limited caches of 8 MiB for icons, 4 MiB for thumbnails and 24 MiB for wallpaper images. Full-size decodes run one at a time per activity. Each small-image cache has three loading lanes, and duplicate visible keys reuse results. Hidden activities drop cached artwork and thumbnails. Memory pressure also evicts icons.
- Preview and Home share settings through LumaApplication. Opt-in frequent apps use local counters for up to 128 components. They store no timestamps and require no package usage access. No task screenshots. Backgrounds.kt shares the same framing between the preview and the image submitted to Android. The Home window allocates an alpha-capable surface before attachment. An opaque fallback covers image loading, then a center-cropped drawable holds the private bitmap behind Compose. Show phone wallpaper and a confirmed sync use FLAG_SHOW_WALLPAPER with a transparent background. HomeWallpaperSync serializes writes through WallpaperManager.setStream with FLAG_SYSTEM, FLAG_LOCK or both. Checks accept a shared image with no separate lock ID. Automatic rotation stays Home-only. Gallery imports are staged until a target is chosen. The Home link is excluded from backups. For that choice only, WallpaperManager supplies colors for legibility. Luma draws all custom art inside its own window.
- Private SharedPreferences store preferences and app choices. `app/rules.pro` keeps the names used as preference keys. The Home and lock photo pickers each keep their own private JPEG copy. Android document pickers handle import and export. The version 1 JSON appearance format uses an allowlist and a 16 KiB import limit. The optional fontSpec field stores stable font IDs and a relative label size. The legacy face field supplies a fallback. Font resources and licenses remain offline.
- No developer backend. The signed APK must include SET_WALLPAPER. The build still rejects accessibility services, notification listeners and SMS read or receive permissions. The DeskClock app on the Android 16 test image requires com.android.alarm.permission.SET_ALARM to view alarms. The app sends SHOW_ALARMS and only queries SET_ALARM to find compatible clock packages. READ_CALENDAR supports an optional seven-day agenda. All-day dates use UTC and timed events use the local zone. INTERNET supports city search and weather over HTTPS. A process-local forecast cache expires at the next city-local hour on success or 15 minutes after failure. Only a visible activity schedules the next refresh. See [data use](README.md#data-and-limitations).
- The photo catalog uses a version marker in SharedPreferences and appearance JSON. Version 2 retires old positions except 55. The original Autumn 1 remains in the APK. The 59 CC0 photographs are listed with individual sources in [photos.csv](tools/photos.csv). PreparePhotos.ps1 uses the local source files in .local/v06/photos for portrait framing and preview sizes. Gradle uses the resulting assets directly. The old Java generator is historical and would overwrite this catalog.
- Font files come from the Google Fonts repository, each with its corresponding license in assets/licenses. The new resource links are in [font sources](tools/font-sources.md). Motion.kt drives drawer visibility from a tracked fraction and scales the settling duration for the selected speed.
