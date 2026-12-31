# Luma 1.0.0

Android 10 and newer · Version code 25 · 54 MB

Luma puts your wallpaper, clock and favorite apps on Home. Choose from six layouts, 60 bundled wallpapers and 27 font files. Search and customization work offline. Weather is optional.

## Install or update

1. Download [Luma-1.0.0.apk](https://github.com/Nikhil-4404/luma-launcher/releases/download/v1.0.0/Luma-1.0.0.apk) on your phone. Keep Play Protect enabled. The APK is the only file you need to install.
2. For a first install, open the APK, choose **Install**, open Luma and tap **Set as default Home**. You can switch back in Android's default app settings.
3. If you already have an official Luma build, choose **Update** to keep your layout and favorites. If Android rejects the update, keep the existing installation and [check the signing certificate](SECURITY.md).

## Changes since 0.9.8

- Current and saved weather readings on Home now credit Open-Meteo. Tap the temperature for the forecast or the source name to open the provider in your browser.
- The forecast identifies [Open-Meteo](https://open-meteo.com/) and [GeoNames](https://www.geonames.org/), links to [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) and explains rounding, icons and local times. Source links omit your city and coordinates. The [offline privacy policy](PRIVACY.md) covers these links.
- Android permissions, package name and signing certificate are unchanged. Weather stays off until you enable it. Turning it off removes the saved city and reading.

## Before you switch

- Android controls Recents and its transitions. Choose **Luma only** to keep new wallpaper inside the launcher. Applying to Home, Lock or both changes Android's wallpaper and can remain visible after switching launchers.
- Disable weather in **Customize → Clock → Details → Weather & calendar → Turn off weather**. Enabling it again requires entering your city.

## Verification

All 92 JVM tests passed. Android 10 and 16 emulators accepted fresh installs and updates from 0.9.8 and rejected a test update with a different signer. Physical-device behavior can vary, particularly Home gestures and wallpaper transitions.

The release includes the SHA-256 checksum and a verification record with the source commit and signing certificate fingerprint. See [how to verify the APK](SECURITY.md).
