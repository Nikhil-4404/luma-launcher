# Luma v1.0.2 for Android · Final Stable Release

Luma is a personal launcher for Android 10 and later, built with Kotlin and Jetpack Compose. Choose one of six Home styles, move the clock and favorites, and browse apps with a sliding alphabet. The app bundles 60 wallpapers and 27 font files for offline use.

[**Download Luma 1.0.2 · 54.1 MB**](https://github.com/Nikhil-4404/luma-launcher/releases/download/v1.0.2/Luma-1.0.2.apk) · [Release notes and checksums](https://github.com/Nikhil-4404/luma-launcher/releases/tag/v1.0.2)

Luma is now in maintenance mode. Any future updates will focus on critical bugs, security fixes, and Android compatibility.

[Privacy policy](PRIVACY.md) · [Install](#update-or-install) · [Verify the APK](SECURITY.md) · [Build from source](#build-from-source) · [Home screen gallery](Screenshots/v080)

<p>
  <img src="Screenshots/v080/Autumn.png" width="23%" alt="Autumn clock on a sunset wallpaper">
  <img src="Screenshots/v080/Woodland.png" width="23%" alt="Woodland with tonal favorites">
  <img src="Screenshots/v081/right-end.png" width="23%" alt="Live horizontal and vertical placement controls">
  <img src="Screenshots/v081/shade-moving.png" width="23%" alt="Clock color preview during a drag">
</p>

## What changed in 1.0.2

- Search prioritizes the name on screen, highlights matches and lets you clear the text. When the leading match has duplicate names, tap the one you want.
- Drawer buttons have their own space. Turn on **Two-line app names** under **Layout → Drawer & alphabet → Apps** for long labels.
- Hold an app to move it straight into a favorites folder or adjust its icon size and label color. Resetting the app’s appearance keeps its folder and pin.
- **Restore appearance** lets you compare changes by category. **Keep my icons** in Home looks now preserves sizes, spacing and label choices. Previous looks can return to following the phone wallpaper.
- Select °C or °F and km/h or mph independently in **At a glance**. The forecast shows when Luma last refreshed successfully. See the [privacy policy](PRIVACY.md) for how the selected city is remembered.

## What changed in 1.0.1

- Pressing the keyboard Search button with a blank query keeps Search open. Exact app names and aliases appear before partial matches.
- In **Customize → Layout → Drawer & alphabet → Apps**, select **Grid** and preview 3, 4, 5 or 6 columns. The same width applies to Search. The default is four.
- **Restore appearance** now previews the file and summarizes changes. Choose **Apply** or **Cancel**. Unspecified fields stay as they were. Personal files, app selections, privacy and weather settings stay on your device.
- Named **Home looks** offer **Keep my favorites** and **Keep my gestures**. Both start enabled. A look can change the layout and visibility of favorites while keeping the current apps, order and folders.
- In **At a glance**, enter a city, tap **Find city** and choose a region. The selected city is remembered across restarts. To change a previous match, tap **Find city** again.

## What changed in 1.0.0

- Tap the temperature to see the forecast and its sources. An Open-Meteo link appears with live and saved readings on Home. The source links open through Android without adding your city or coordinates.
- This update keeps your settings and uses the same Android permissions as 0.9.8. See the [release notes](RELEASE_NOTES.md) for installation and device checks.

## What changed in 0.9.8

- Read the [privacy policy](PRIVACY.md) offline from Welcome, **Customize → Privacy & security**, **About & privacy**, or the weather setup screen. It explains what stays on the phone, what Open-Meteo receives when you enable weather and how to remove data.
- The release checks compare the notice inside the APK with the repository policy. This update adds no permissions and preserves your existing choices.
- The [maintainer guide](SECURITY.md) covers signing key recovery and GitHub safeguards.

## What changed in 0.9.7

- Builds check locked versions and SHA-256 hashes for dependencies. The build tools and Android lint dependencies have been updated.
- Official updates must match Luma’s original signing certificate, package, expected version and reviewed Android manifest. Each candidate includes a checksum and verification record.
- Home behaviour and permissions stay the same. See [how to verify Luma](SECURITY.md) before installing an APK.

## What changed in 0.9.6

- **Luma only** remains private through rotation and sync changes. Choose **Match Home now** to send the current artwork to Android.
- **Live weather** needs confirmation once after upgrading. Open **Clock → Details → Weather & calendar** and tap **Find city** and select a result to resume. A saved city is available to confirm or forget. Applying a style cannot restart weather.
- **Turn off weather** clears the saved city and forecast, stops retries and prevents the next request. A request already sent cannot be recalled. Open-Meteo sees the connecting IP and may retain troubleshooting logs containing coordinates for up to 90 days under its [privacy terms](https://open-meteo.com/en/terms).
- Leaving a photo preview before applying it discards the temporary copy. The original stays in your photo library.

## What changed in 0.9.5

- Pull down during the drawer’s opening animation to reverse it from the current position. Short corrections settle sooner. Turning motion off also disables app press animations.
- The hidden alphabet keeps its touch area while skipping invisible letters. App updates that arrive while Home is stopped are grouped for the next visit.
- Battery percentage, next alarm and the agenda update from Android changes while in use. Clock previews share the battery and alarm readings.
- A failed weather refresh can keep the last reading for the same city. A **~** next to the temperature marks it as old. Open the forecast for the observation time and a retry button.
- Luma checks Android document links when saving or opening photos and appearances. It reports when the file picker is unavailable. The update adds no permissions.

## What changed in 0.9.4

- **At a glance** offers a seven-day agenda and weather by city. Tap a day to see its events. Hide titles to display “Busy”. Tap the temperature for humidity, wind, hourly precipitation chances and daily highs and lows.
- **Clock → Details** adds a greeting, battery level and next alarm. All three start off. With calendar access enabled, tapping the date opens the agenda.
- **Search** tries close spellings when direct matches run out. In **Layout → Drawer & alphabet → Apps**, enable **Frequently used apps** to suggest apps you opened at least twice through Luma. Suggestions fit one grid row or four visible apps in list mode. Clear counts there or turn the option off and apply. Counts stay on the device and out of saved looks and exports.
- **Layout → Favorites → Folders & groups** lets you create a folder, rename a group, and choose members. A group can be a Home folder or a filter. Removing the folder keeps its apps pinned.
- **Gestures** adds left and right swipes. Assign double-tap, hold or any swipe to the agenda, weather, stopwatch, alarms, alphabet or existing actions. Use blank wallpaper away from the screen edges.
- **Day & night** switches between themes, built-in looks or saved styles. Follow Android dark mode or pick two local times. Luma applies visual changes when Home is visible. The optional artwork switch uses bundled images inside Luma and stops wallpaper rotation. It leaves Android Home and Lock unchanged.

## What changed in 0.9.3

- Hold a blank area to open **Customize**. Try settings across the clock, colors, icons, fonts, favorites, drawer and gestures. Back returns to the previous editor. **Undo**, **Redo** and **Reset section** affect the preview. **Apply** saves the draft. Closing with edits lets you discard them. Pressing Home drops the draft.
- Expand the Home preview to drag the clock and favorites. Check the overlap warning before applying. In **Layout → Favorites**, drag the handles to reorder and tap a name to group apps under Work, Social or Entertainment. Choose icons, names or both and adjust the dock shape and opacity.
- **Drawer & alphabet** previews the list or grid, opening position, transparency, alphabet and floating buttons. Search understands both the original and custom app names. Hidden apps stay out of both searches.
- In **Home looks**, preview the previous appearance or a saved look, keep your icons and choose the wallpaper destination. Each saved look has a menu to update from Home, duplicate, rename or delete it. The previous appearance stores one local setup. It cannot recover a replaced photo or an earlier Android wallpaper.
- In **Wallpaper** or **Lock screen**, pinch and drag the image or use the crop and effect sliders. When applying to both screens, switch between their previews. Rotation can follow local 1, 3, 6 or 12 hour intervals, days or weeks. Luma catches up when visible. Android controls the final system crop and lock clock.

## What changed in 0.9.2

- Close app options to return to your search or the same spot in the drawer. Favorites at the screen edge respond even while the alphabet is hidden.
- Hiding an app covers its other launcher entries and excludes it from Luma’s time and calendar shortcuts.
- Expand the clock preview to position it alongside your favorites and alphabet. Home weather icons now reflect the reported conditions and distinguish clear nights from sunny days.
- Back out of a new lock photo or crop to keep the previous selection. Restoring an appearance keeps your local icon choices. Files that refer to a private photo keep your current wallpaper.

## Privacy controls in 0.9.0

Hold empty wallpaper and scroll down in **Customize → Privacy & security**.

- **Lock Luma settings** asks for Android verification when you enter Customize, an editor or app options. **Lock hidden apps** protects access to the hidden list and the action to hide an app. Both start off. Enable either with your screen lock or a supported biometric. Luma receives only the result. Return Home or leave the launcher to lock it again.
- These controls apply inside Luma. Other apps, Android settings and other launchers can still open installed apps. Keep a screen lock set on the phone. If you remove it, set one again to regain access.
- **Hide event titles** keeps the event time or day and displays “Busy” instead of a title. This setting is also in **At a glance**. Calendar access stays optional.
- **Remove private copies** lets you select the Home photo, lock photo and saved crop. Review your selection before tapping **Remove**. Deleting the current private wallpaper returns Luma to the Android background. Your original images, exported copies and the wallpapers already applied to Android stay in place.

Luma excludes its private data from automatic Android backups and device transfers. **Save appearance** still exports a style file without the privacy switches. For wallpaper import, use a still image up to 32 MiB and 120 megapixels with neither side over 32,768 pixels.

## Live previews in 0.8.1

[Moving favorites](Screenshots/v081/up-moving.png) · [Clock color](Screenshots/v081/shade-moving.png) · [Icon color](Screenshots/v081/iconColor.png)

- **Customize → Layout → Favorites**. Turn on **Show favorites on Home**. Drag either position slider and watch the group move. Tap the preview to enlarge it. Use **Apply** to save the position. A row that fills the screen has little room to move sideways. Reduce icon size or spacing to give it more room.
- **Customize → Appearance → Colors**. Tap **Custom**, drag along the rainbow for hue, then drag across the shade area for saturation and up or down for brightness. Compare **Current** and **New** on screen. Tap **Current** to start over. **Use color** returns to the editor and **Apply** saves your choice. The same picker is in Clock and in App icons for styles that use a tint. Hex entry is optional.

## Try the six Home looks

Hold empty wallpaper, then open **Appearance → Home looks**. Try Autumn for a quiet clock, Woodland for a row of tinted icons, Graphite for a vertical list, Aurora for pixel art, Mist for dark type on a light background or Afterglow for translucent panels. You can expand a preview before applying. **Keep my wallpaper** changes the design around the image you already use. **Luma only** keeps new art inside the launcher.

- **Appearance** opens the clock, app icons, fonts, wallpaper and color editors. Use **Save as new look** to keep your design on this phone. Find it in **Home looks** to reapply, update, duplicate, rename or delete it. The photo itself stays in its original Luma slot. Replacing that photo can make older looks fall back to your current wallpaper.
- **App icons** offers Original, Tonal, Outline and Pixel. Try a shape, change spacing and size, match the Home size or pick an individual symbol. Install a compatible Android icon pack and select it under **Icon packs**. Missing entries fall back to the selected style. Some stylized icons use initials.
- **Layout** changes favorites, app names, the alphabet, drawer height, transparency and floating controls. **Gestures** changes shortcuts, motion and touch feedback.
- **Apply** commits edits. Back returns to the previous editor with your draft intact. Close Customize and choose Discard to abandon it. The editor may use sample apps and weather. Choose your city under **At a glance** for a real forecast.

## Build from source

On Windows, install JDK 21 and PowerShell 7. Check that `JAVA_HOME` in `environment.ps1` points to your JDK. In the project root run

```powershell
pwsh -NoProfile -File .\build.ps1 -Personal
```

The first build downloads Gradle and the Android build tools into `.local`, runs the unit tests and creates a signed `Luma-local.apk` in the project root. See [build notes](techstack.md) for details and [photo credits](tools/photos.csv) and [font licenses](app/src/main/assets/licenses) for the bundled assets.

**Keep the signing material private.** Personal builds use a separate key in `.local/development`. They share the official package name and require a separate test device or emulator if you already use the official app. Keep your key for future updates. Only the maintainer can build an official update with the original key.

## Verification

For 1.0.2, all 109 JVM tests passed. Android 10 and 16 emulators upgraded from 1.0.1 and kept Home and all compared settings. Android 10 restored phone wallpaper mode without changing the system Home and Lock wallpaper IDs. Android 16 kept the selected city and unit preferences across a process restart. Physical OPPO testing remains open.

For 1.0.1, 98 JVM tests passed. Android 10 and 16 emulators upgraded from 1.0.0 and kept Luma as Home. All 9 settings compared on Android 10 and all 19 on Android 16 matched. Physical OPPO testing remains open.

For 1.0.0, 92 JVM tests passed. Android 10 and 16 emulators accepted clean installs and updates from 0.9.8, preserved the Home role and compared settings, and rejected a test update signed with a different key. On Android 10, the updated privacy policy opened offline and applying Autumn to Home kept the lock wallpaper. On Android 16, the system Home gesture returned to Luma and swipe-and-hold opened Android Recents. Tapping the temperature on both clock layouts opened a live forecast. The Open-Meteo link opened the browser with the provider's public homepage. Testing on a physical OPPO with Play Protect remains open.

For 0.9.8, 91 JVM tests passed. Android 10 and 16 emulators opened Home after clean installs and upgrades from 0.9.7. Both rejected a test update signed with the wrong key. The offline notice was readable with no active network on Android 10. On Android 16, Luma recorded no traffic while reading the policy with weather off. Enabling weather reached the two Open-Meteo hosts. Turning weather off cleared the city and consent, and restarting Home initiated no further weather requests during the test. Physical OPPO and Play Protect checks remain open.

For 0.9.7, 91 JVM tests passed. Android 10 and 16 emulators accepted clean installs and upgrades from 0.9.6, preserving Home and the settings compared during upgrade. Both rejected a test update signed by an unrelated key. The final permission list and signing certificate match 0.9.6. Physical OPPO installation remains unverified.

For 0.9.6, 25 focused JVM tests passed. Signed updates from 0.9.5 retained Home on Android 10 and 16 emulators. On Android 16, private artwork stayed local through rotation, confirmed matches returned after rotation, and Home cleared an abandoned preview. A legacy style restore made no observed Luma requests. Explicit weather setup returned live conditions. Turning weather off during two slow lookups prevented the forecast connection. Signing identity and permissions matched 0.9.5. Physical OPPO checks remain open.

For 0.9.5, 68 focused JVM tests passed. The signed upgrade from 0.9.4 kept Luma as Home on Android 10 and 16 emulators. On Android 16, a saved JPEG reopened in the crop editor. Canceling preserved both wallpapers. The signing certificate and permission list match 0.9.4.

During development, the Android 16 emulator showed changes to alarms, battery readings and calendar events. Tests used sample events in the Android calendar provider. The emulator’s Calendar widget crashed twice during setup. Luma stayed open. Live Mumbai weather recovered automatically after reconnecting. A short drawer timing comparison improved on the emulator. Physical OPPO performance and battery life remain unmeasured.

For 0.9.4, 62 focused JVM tests passed. The signed update from 0.9.3 preserved the Android 16 emulator's Home role, favorites, signing certificate and permission list. Checked the smart clock, swipe bindings, calendar access and empty agenda, live Mumbai weather, typo correction, folder launches and frequent suggestions. Timed and Android dark-mode changes both switched styles without changing Android wallpaper IDs. One automatic weather refresh failed and manual refresh recovered. Populated calendar and alarm cases used test data. Physical OPPO and older Android testing is pending for this version.

For 0.9.3, 48 focused JVM tests passed. The signed update from 0.9.2 preserved the Home role and a favorite on an Android 16 emulator. Checked Undo, Redo, Apply, Discard, drag placement, the overlap warning, favorite ordering and grouping, the grid drawer, duplicating a look and switching between Home and Lock previews. Canceling the photo edit kept both Android wallpapers. Physical pinch gestures, OPPO firmware and older Android versions still need checking for this build.

For 0.9.2, seven focused tests passed. The Android 16 emulator kept Luma as Home after an update from 0.9.1. Checked returning to search and drawer positions, a favorite under the hidden alphabet, the hidden Clock shortcut, the expanded preview, lock photo cancellation and application, and restoring a style with a custom icon. Weather condition mapping was tested with sample data.

On Android 16, upgrading to 0.9.1 preserved the Home role and a pinned test app. Uninstall opened the Android confirmation dialog from Home favorites, the drawer and search. Cancel kept the app. Confirming removed it from the launcher. The built-in Clock kept Android app info without an Uninstall action. Two focused catalog tests passed.

For 0.9.0, seven focused JVM tests covered input limits, calendar query columns and selective wallpaper cleanup. Android 10 and 16 emulators kept Luma as Home through the update. Verified the settings lock with an Android PIN, return to Home and the separate hidden list lock on Android 16. Physical sensors, an actual device transfer and OPPO firmware remain untested.

The 0.8.1 release passed five focused JVM tests. On the Android 16 emulator, the signed update from 0.8.0 kept the Home role. Both placement sliders moved the favorites during a drag, and the clock color survived a reboot. The [screenshots](Screenshots/v081) show these editors. Other devices, large type and landscape layouts have limited coverage. The original development workspace keeps detailed test notes in `status.md`.

## Update or install

1. Copy **Luma-1.0.2.apk** to your phone. Keep Play Protect on. If you have a previous version signed with the same key, open the APK and accept **Update** to preserve your data. If Android asks you to allow installs from your file manager you can switch that permission off after installation.
2. Open **Luma**. Choose **Set as default Home** in the setup screen or the bottom preview button, then select Luma in Android’s dialog. You can change this later under **Settings → Apps → Default apps → Home app**. Wording varies by manufacturer.
3. Press Home. If Android asks which launcher to use after the update, choose **Luma → Always**. A **Preview** button means Android still has another Home app selected. The active Home screen has no preview button. You can return to your former launcher through the same Android setting.

## Wallpaper privacy and controls

Choose **Home only**, **Lock only** or **Both** in Wallpapers, Themes or the lock editor. Home and Both update the Android wallpaper other launchers use. Lock only leaves your Home wallpaper and theme settings alone. A lock wallpaper can be seen before unlocking your phone.

**Sync Android Home** is on by default. Daily rotation and Match Home now update Home only. With sync off, **Luma only** is the default in Wallpapers and Themes. You can still choose an Android destination for an individual image.

Installing this update leaves your current wallpaper in place. To share an existing Luma image, hold blank wallpaper and choose **Wallpaper → Match Home now**. Rotation follows a confirmed link. Matching a rotating slide never authorizes a private photo underneath it.

Choose **Luma only** for a private image. Turning **Sync Android Home** off or on leaves Android’s last image in place. If you change the background in Android, automatic rotation stops writing to Android until you match again or apply new artwork to Home.

Swipe up and tap the **gear above Search**, or hold blank wallpaper. In **Drawer & alphabet → Buttons**, turn on **Settings gear on Home** for direct access.

In **Gestures**, choose **Apps**, **Search**, **Customize** or **Off**. Saved gestures that opened the retired Luma shortcuts list become Off.

To see notifications or Quick Settings, swipe down from the very top edge. If the first swipe reveals the hidden status bar, swipe down again. Android handles these gestures. Luma 0.6.1 removed the accessibility service and its setup prompts.

## Try the font packs

Hold empty wallpaper, then tap **Fonts**. Pick a pack and tap **Home**, **Apps** or **Settings** to preview it. The four wallpaper circles change only the preview. Tap **Apply** to save or use Back to cancel. Installing the update preserves your previous style.

| Pack | Interface and alphabet | Clock | App names and favorites | Other numbers |
| --- | --- | --- | --- | --- |
| Pixel | Google Sans | Google Sans | Google Sans | Google Sans |
| Pixel Art | Pixelify Sans | Silkscreen | Pixelify Sans | Pixelify Sans |
| Vector | Space Grotesk | Oxanium | Space Grotesk | Oxanium |
| Linen | Outfit | DM Serif Display | Outfit | DM Serif Display |
| Pebble | Quicksand | Outfit | Quicksand | Outfit |
| Console | DM Mono | VT323 | DM Mono | VT323 |
| Muse | Josefin Sans | Josefin Sans | Josefin Sans | Space Grotesk |
| Sketch | Outfit | Patrick Hand | Patrick Hand | Patrick Hand |
| Orbit | Righteous | Audiowide | Righteous | Space Mono |
| Novel | System | Abril Fatface | System | Abril Fatface |
| Arcade | Space Mono | Press Start 2P | Space Mono | Space Mono |
| Script | System | Allura | Poiret One | Righteous |

Tap a font row for individual choices. **Use interface font everywhere** copies your interface choice to all four slots. **App name size** scales the base label size from 80% to 130%. **Reset → Apply** restores Luma's default fonts and the current clock design's own typeface. Selecting a design under **Clock → Style** restores that clock's typeface and keeps the other font choices.

The editor controls use system text so they stay legible. The app previews use visible apps, the current time and a sample temperature. Android controls the status bar, lock screen, system Recents and system dialogs. Other apps keep their own typography. Font choices are included in **Save appearance** and **Restore appearance**.

## Other controls

Hold an empty part of Home to open **Customize**.

- **Drawer & alphabet** lets you adjust **Opening position** and **Wallpaper transparency**. The first apps start about a third down the screen. The gap scrolls away. Use 0% opening position for an immediate full list, or 100% transparency for no added drawer tint.
- **Favorites → Choose apps** lets you select multiple apps. Turn on **Show favorites on Home** for a horizontal row, vertical column or grid. Adjust names, icon size, placement, columns and order. Auto puts them at the opposite end from the clock. You can also choose an exact position. Swipe through long lists.
- **Clock → Style** includes separate **Time size** and **Date size** sliders. Hold the time to go there directly. Large faces fit within the display, so the maximum visible size depends on the font and screen.
- **Lock screen** starts with **Lock only** selected. Tap **Choose photo**, **Use Home art** or a thumbnail. Adjust the crop and dimming, then tap **Done** or the apply button. Back leaves the device wallpapers unchanged. The sample time stays out of the image. When Luma follows an external phone wallpaper, pick the original photo to reuse it.

### System Recents

The bottom swipe and hold or the Recents button opens Android’s own switcher. Matching gives it the same Home artwork as Luma. The phone may tint, crop or blur the image or use a solid background. Luma’s dimming slider only affects Luma.

## Everyday controls

To remove an installed app, hold its icon in the drawer, search results or Home favorites and tap **Uninstall**. Android asks you to confirm. Cancel keeps the app and its favorites entry. To remove only the shortcut, choose **Remove from favorites**. Built-in apps keep **Android app info** for the options your phone supports.

| Gesture | Result with default settings |
| --- | --- |
| Tap empty wallpaper | Reveal or hide the index. If pinned, open search |
| Drag up or down on the index | Show a large letter beside your thumb and jump to that heading |
| Swipe up on wallpaper | Favorites and all visible apps in one scrolling list |
| Scroll in the middle | Move freely between sections |
| Pull down at the beginning of the list | Dismiss the list |
| Double-tap empty wallpaper | Off by default. Change it in Gestures |
| Swipe down in the middle of Home | Search apps |
| Swipe down near the top | Reveal the status bar for three seconds. The top edge also handles Android notification gestures |
| Hold an app | Pin, hide, rename, view app info or request uninstall |
| Tap the time | Open alarms, with a Clock app fallback |
| Hold the time | Clock style, position, size and tap action |
| Tap date, event or weather | Agenda or forecast |
| Hold empty wallpaper or hold the floating search button | Customize |

**Gestures** changes swipe actions, double tap, hold, haptic feedback and status visibility. **Drawer & alphabet** changes the index side, letter timeout and app labels. Android’s temporary bar is available as a compatibility option. It may include a tinted strip. Android controls the Recents background, transitions and the notification shade.

## Clock and artwork

The clock stays locked on Home. Go to **Clock → Position**. Drag in the preview or expand it, choose any of the nine anchors, or adjust horizontal and vertical position. **Apply** saves the draft. Back returns to the previous editor. Under **Clock → Details → Tap the time**, choose alarms, a clock app, Luma’s session stopwatch, a chosen app or no action.

**Themes** has 12 presets. Use the accent alone to keep your background. **Wallpaper** includes 60 portrait backgrounds at 1080 × 2400 or higher, saved designs, rotation, photo import and dimming. Use automatic contrast or choose a dark or light clock.

- **Show phone wallpaper** follows the existing Android background. **Save a copy** exports a Home image. Picking a new image opens a preview so you can choose where to apply it.

## Data and limitations

Luma supports Android 10 and newer and personal-profile apps. No ads, subscriptions, accounts, usage analytics or developer backend. Hiding an app removes it from Luma’s lists. Appearance exports exclude app choices, personal photos, lock art, calendar, city and access grants. The alarm permission lets Luma open supported Clock screens. Luma never creates or edits alarms.

Optional **At a glance** features include local calendar events and optional online forecasts. Event titles can be visible on Home. City searches, saved place ID lookups and forecast coordinates go to [Open-Meteo](https://open-meteo.com/en/terms) for the forecast. Luma uses the non-commercial service. [Open-Meteo](https://open-meteo.com/) supplies weather and [GeoNames](https://www.geonames.org/) supplies place names under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Luma rounds readings, converts times to city time and maps weather codes to icons. While visible, Luma refreshes at the next hour in the selected city. Following a failure it retries after one minute and then every 15 minutes. Last known readings expire after two hours or at midnight in the city, whichever comes first. Use **Refresh forecast** for an immediate retry. No GPS access. Clock designs use system and licensed fonts with credits in About.

Only the APK goes to your phone. See [build notes](techstack.md) for rebuilding.
