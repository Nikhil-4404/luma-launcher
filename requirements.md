# Luma 1.0.2 acceptance

- H16 Prioritize exact visible names over exact original names. Show matching original names and highlighted text, allow clearing the query, and leave ambiguous duplicate results open for explicit selection.
- H17 Reserve a separate area for drawer tools in every alignment. Support optional two-line names and adapt grid lettering to cell width in both the drawer and Search.
- H18 Allow pinning directly into existing or new folders. Long-press options can override icon size and label color or reset one app’s appearance without changing its pins, folder, privacy or other apps.
- V14 Restore phone wallpaper mode without writing Android Home or Lock. Keep current artwork if a referenced personal image is unavailable. Keeping icons retains sizes, linkage, spacing and label choices.
- V15 Group appearance file changes by category with current and proposed values. Leave gestures unchecked initially. Apply only selected portable changes and keep per-app overrides and weather data private.
- G4 Resolve a selected city by ID after restart. Retain the returned name for new choices. Offer independent temperature and wind units locally. Show observation time and last successful refresh separately.
- Q7 Stop stopwatch redraws while paused in the background. During alphabet scrubbing, postpone new uncached icon work for transient rows. Measure scrolling and large image behavior with labeled fixtures.

- H14 Keyboard search must ignore empty and normalized blank queries. Exact visible or original names precede prefixes, then substrings and the existing fallback for typos. Hidden apps remain excluded.
- H15 Offer 3–6 columns in drawer preview, drawer, search and suggestion rows. Use four by default. Persist the choice and maintain valid alphabet jumps.
- V12 Read an appearance file into a validated preview. Leave live settings and Android wallpapers unchanged until confirmation. Apply only selected, present, portable fields. Support retaining gestures and current wallpaper.
- V13 Allow users to keep favorite selection, order and folders independently of gesture bindings in a saved look. Show the same choices in preview and on Home.
- G3 Look up cities only after explicit submission. Present matching regions, remember the chosen location by ID and never substitute a different ID after restart. Retain the old selection on cancel. Exclude location data from styles and clear it on disable.

- S16 Credit Open-Meteo alongside current and cached weather on Home and in the forecast. Include GeoNames, the licence and display adjustments in the forecast. Use fixed public links without location data. Keep sample readings inert and hide the Home link when weather is off.

- S13 Offer a readable offline policy from Welcome, Privacy & security, About and weather setup. Opening and closing it must preserve user choices. Reject any APK whose notice differs from the repository copy.
- S14 Support encrypted signing recovery with a separate recovery code. Verify the original signer, reject tampered data before extraction and preserve existing credentials.
- S15 Protect main from deletion and force pushes, including by admins. Enable repository secret scanning, push protection and immutable releases. Preserve ordinary pushes.

- S10 Pin the build tool downloads and resolved dependencies. Reject unverified files. Check public library versions for advisories before publication.
- S11 Stop official packaging on missing or mismatched credentials. Separate personal keys, preserve the existing signer, verify a recoverable local copy and reject wrong-key updates.
- S12 Verify release identity, version progression, Android manifest, backup exclusions, executable entries and alignment. Preserve existing APKs. Require matching tested bytes, reviewed source and version tag for publication.

- S6 Preserve Luma-only artwork through sync and rotation changes. Only return a rotation to the approved image revision on a verified Home link. Never modify Lock during rotation.
- S7 Require explicit weather confirmation on upgrade and fresh install. Keep consent and city independent of looks, file transfers, editor history and schedules. Allow offline removal of a saved city.
- S8 Revoke weather across Home and Preview on disable or city change. Disconnect active work, prevent the next step and discard late results and retries.
- S9 Discard unapplied photo previews on leaving Wallpapers or returning Home, including late imports. Preserve picker returns, accepted writes and source files.

- Q4 Reverse an interrupted drawer animation from its current position, support immediate settling with Motion Off and retain the hidden alphabet's touch target. Bound package batches and defer new catalog work while stopped.
- Q5 Share battery and alarm readings between visible clocks. Observe calendar changes while resumed, with a bounded query covering both local and all-day dates. Honor event title concealment after every refresh.
- Q6 Keep an eligible same-city reading visibly marked after a refresh failure. Discard at two hours or city midnight, whichever is earlier. Retry once after a minute, then at 15-minute intervals while visible. Switching off clears the in-memory copy.
- S5 Require provider document URIs with an authority on photo and style transfer. Keep signing identity, manifest permissions and backup exclusions. Verify upgrades with Android 10 and Android 16 test devices.

- G1 Support city-local weather with humidity, wind, precipitation probability, 24 future hours and seven dates. Preserve offline access to Home and manual retry.
- G2 Show optional greetings, battery and the next alarm. Display a seven-day agenda, including overlapping and all-day events. Skip title queries when concealed and request calendar access only on opt-in.
- H12 Try one-character spelling corrections after exact matches fail. Permit opt-in suggestions based on bounded, local launch counts. Omit hidden apps. Erase counts on disable and exclude counts from files and looks.
- H13 Support four swipe directions, double tap and hold with local actions. Preserve earlier bindings and leave new directions off. Support named favorite folders and filters. Deleting a folder preserves its pins.
- V11 Switch between visual styles at two distinct local times or follow Android dark mode. Keep manual edits until the next period. Preserve layout, local icons, privacy settings and Android wallpapers. Optional scheduled artwork uses bundled images within Luma.

- V8 Keep appearance edits in one draft across editors. Back returns to the prior editor. Provide grouped Undo and Redo, section resets, Apply and a choice to discard. Keep Android wallpaper targets and privacy controls separate.
- V9 Support drag placement with collision feedback, stable favorites when revealing the alphabet, drag ordering, groups, icons or text, dock shape and opacity. Use the configured gear size and opacity on Home. Keep group membership out of exported files.
- V10 Preview named looks, duplicate them, update from Home, preserve icons by choice and restore a previous local appearance. Match the preview and applied rotating artwork. Keep private artwork version checks.
- H11 Preview drawer position, transparency and alphabet controls. Offer list and grid, alphabet jumps, gesture dismissal and search by original or custom name, without showing hidden apps or duplicate matches.
- W8 Share framing, pinch, pan, reset, blur, brightness and dimming across Home and lock editing. Preview both destinations. Keep lock sources independent of new Home edits. Use local time for rotation and avoid background services.

- H10 Return to the search query or drawer position after closing app options. Give favorites priority over the invisible alphabet. Exclude every launcher entry of hidden packages from app lists and clock or calendar shortcuts.
- W7 Keep the previous lock source and framing until Android confirms Apply for Lock or Both. Preserve device-local icon choices on appearance import. Ignore private photo references in portable files and preserve the existing wallpaper in that case.
- V7 Show the clock draft alongside enabled favorites and alphabet in the expanded preview. Use Home’s contrast logic. Match weather glyphs to reported conditions and daylight. Leave the icon blank if the condition is unknown.

- H9 Offer Uninstall for user-installed apps in the shared long-press menu. Keep Android in charge of confirmation and keep the app visible until removal. Leave built-in apps with Android app info. Preserve the settings lock on app options.

- S1 Exclude app files and preferences from automatic backup and device transfer. Keep manual appearance exports independent of local privacy choices.
- S2 Offer independent locks for Customize and hidden app management. Verify through Android when changing either switch. Never unlock on cancellation or a missing screen lock. Relock on Home or background. Leave ordinary Home and app launching available.
- S3 Allow calendar previews to omit event titles at the query and on Home. Let the user choose which private photos and saved crops to remove. Preserve exported files, Android wallpapers and original images.
- S4 Bound the bytes and dimensions of imported photos. Reject malformed icon names and oversized pack indexes. Bound both weather responses and fail through the existing unavailable state.

- V5 Show the favorites dock beside the position controls. Reflect both axes during the gesture using Home’s available space, app order, layout, size, spacing and labels. Keep preview taps from launching apps. Preserve the selected position after leaving the editor.
- V6 Offer a graphical hue and shade picker for accent, clock, icon tint, app names and alphabet. Preview the new color while dragging, compare it with the original and allow editing by hex. Invalid text cannot be applied. Cancel preserves the original draft and Use color returns the selection to the editor.

- V1 Preserve the current setup on upgrade. Offer Autumn, Woodland, Graphite, Aurora, Mist and Afterglow. Support named local looks, reusable settings with existing artwork, explicit wallpaper targets and previews that leave system wallpaper alone.
- V2 Provide Appearance, Layout and Gestures with a wallpaper preview. Edit icon rendering, shape, color, size, names, packs and individual icons. Keep settings usable with oversized or decorative Home fonts.
- V3 Edit all 20 clocks with a movable preview, alignment, independent time and detail sizes, color, date formatting and optional weather. Keep dragging confined to editing. Allow each glass panel to be switched off.
- V4 Preserve gesture navigation, existing offline assets and the minimal permission set, adding USE_BIOMETRIC for S2 and REQUEST_DELETE_PACKAGES for H9. Keep device identifiers, private media and app-specific icon choices out of portable files.

- M1 In 0.5.1 and later, show actual drawer content as the finger moves. Support a canceled swipe, pull dismissal, fast flicks, four persistent speed settings and system animation scaling. Keep search, alphabet scrubbing, favorites and Back functional.
- P2 Deliver 11 new themes and Autumn. Offer five selectable variants per theme, optional font pairings, 59 new photographs with credits and original Autumn 1. Preserve the option to keep images private, imported images, the Autumn 1 star and the phone wallpaper option. Clear stars for retired images on upgrade or restore.
- T4 Provide 12 packs and 27 font files with licenses. Include Google Sans, Pixelify Sans and Silkscreen. Verify saved pack IDs, app labels, clock and digit choices. Preserve the previous four packs.

- W4 From 0.6.3, sync new theme artwork, manual wallpapers, imported Home photos and enabled daily rotation to Android Home by default. Automatic sync targets FLAG_SYSTEM only. Explicit destination choices follow W6. Retain a private option. Installing, restoring a backup, previewing or applying an accent alone must never initiate a write. Match Home now applies the current image. Disabling sync leaves the last Android image intact.
- W5 After applying art with sync on, check Android Home by ID and inspect native Recents and the return gesture from an app. Confirm the wallpaper persists when switching launchers. Record system tints or a solid backdrop separately from wallpaper write results. With sync off, independent Recents art remains subject to the [platform limitation](README.md#system-recents).

- H6 Show a gear in the drawer before searching. Mirror it with the index, preserve long press, offer an optional gear on Home and keep favorites accessible.
- H7 From 0.6.1, remove the panel service, prompts and actions. Keep Android top-edge gestures available. Keep Apps, Search, Customize and Off. Map old system panel actions to Search on update or restore. Verify the signed manifest excludes accessibility services, notification listeners and SMS read or receive permissions.
- W6 Open the lock editor directly. Choosing a photo or Use Home art previews the source. Done and Apply commit the crop, zoom and dimming without the sample clock. Remove the JPEG export from this editor. Provide Home only, Lock only and Both in the editor, image gallery and theme previews. Verify wallpaper IDs before reporting success. A lock-only choice must preserve Home artwork, theme, fonts and sync settings.
- H8 Remove the legacy shortcuts list, chronological launch history, controls and gesture choice. H12 permits opt-in counters. Retire saved and restored bindings to Off. Keep Android Recents and favorites.
- W7 For private art, start with an opaque background and retain the selected art on the Home window. Only Show phone wallpaper or a confirmed match may use the system wallpaper. Compare app-to-Home gesture frames with different private and phone art. Track any system-owned frames separately from Luma frames and W5.

## Retained behavior

- T1 Offer the approved Orbit, Novel, Arcade and Script combinations and the original 15 local fonts. Support separate interface and alphabet, clock, app names and favorites, and other numbers. Include a one-tap uniform font, reset, and 80–130% relative label size.
- T2 Preview Home, Apps and Settings against four sample backgrounds. Cancel leaves the saved appearance alone. Apply persists across relaunches without changing Home wallpaper, clock placement, favorites or Android system text.
- T3 Older installations and backup files retain existing face selections. Save and restore the new choices using stable identifiers. Invalid font settings fall back safely.

- H4 Open the drawer with the first visible group about one third down the screen. A normal scroll consumes that gap and fills the viewport. Allow an adjustable opening height and wallpaper transparency, with search and alphabet available.
- H5 Home favorites are optional. Support horizontal, vertical and grid arrangements with placement, sizing, labels and ordering. Never launch hidden or removed apps from Home or search.
- C2 Expose a direct time size control with a preview. Preserve existing clock size, placement and the scale of date and details during upgrade.

- H1 Preserve the Home component and signing identity on upgrade. Android Home and preview have separate tasks. Show the current role, request it through Android and keep preview usable if declined. Returning Home collapses overlays. Back dismisses one layer and stays on active Home. Apps, Recents and system navigation retain Android task behavior.
- H2 One vertically scrolling Favorites and A–Z list. Finger-driven reveal and dismissal from the list at the top. Jump to sections from either edge with a visible letter above or beside the thumb. Retain search, 1/3/5/10 second hiding or a pinned index, app actions and ordering.
- H3 Independent status visibility. Draw behind the transparent status area, adapt icon contrast, offer timed reveal and a system-managed fallback. Keep Android edge gestures available.
- C1 Lock clock placement on Home. Edit freely from Clock settings with nine anchors, X/Y, size, reset, apply and cancel. Preserve style, placement and 55–220% size across updates. Tap launches alarms with fallback, clock app, stopwatch, chosen app or nothing.
- P1 Keep 12 themes, 60 offline designs, photo import, daily rotation and accent only. Keep font and clock changes inside Luma.
- D1 No app inventory transmission, storage or location permission. A picked image stays local until the owner applies it to Android or exports a copy. Preserve optional calendar and weather. Export appearance without device app IDs or runtime permissions.
- Q2 Coalesce app changes without losing callbacks during an active refresh. Preserve visible sort order, hidden apps, aliases, unique favorites and prefix-first search. Avoid overlapping full-size image decodes within an activity. Release cached images on memory pressure.
- Q3 Schedule optional forecasts only while visible. Reuse the same city's forecast until its next local hour, back off after failure and allow immediate manual refresh. Preserve the permission set and installed user data.
- Q1 Keep API 29 minimum. Verify signed upgrade on Android 16 with both navigation modes. Test indexing, geometry, settings, Back and gestures. Profile a release build and report limits. Targets are frame delivery at the device's refresh rate and local search under 100 ms with 300 apps.
