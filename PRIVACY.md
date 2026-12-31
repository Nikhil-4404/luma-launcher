# Luma privacy policy

Updated 1 January 2027 · Luma 1.0.2

Luma works without an account. The developer receives no automatic reports about you, your apps or your activity. Luma has no ads, analytics or crash reporting service. Weather is optional and is the only feature that makes internet requests from the launcher.

## Apps and search

Luma asks Android for launchable apps and icon packs. It uses their names, icons and identifiers to open apps and show your drawer. Search runs on your device. Luma does not save a search history.

Luma saves your preferences, favorites, folders, custom names, per-app icons, sizes and label colors, hidden apps and looks on your device. Reset app appearance removes that app’s current custom name, icon choice, size and label color. Saved looks can still include icon choices. Hiding an app in Luma does not prevent access from elsewhere. If you request an uninstall, Luma passes the selected package to Android for confirmation.

Frequently used apps is off by default. If enabled, it stores local launch counts for up to 128 apps opened through Luma, without timestamps. In Drawer & alphabet, choose Clear launch counts or turn the feature off and apply the change.

## Weather and internet access

Weather starts off. Tapping Find city sends the text you entered to geocoding-api.open-meteo.com over HTTPS. Typing alone sends nothing. Choosing a result saves the city's returned name and identifier on this device and enables automatic refresh while Luma is in use. Cancel leaves your previous choice unchanged.

After restarting, Luma sends the saved identifier to the same geocoding service. A successful lookup replaces any search text saved by 1.0.1 with the returned city name. Older enabled setups without an identifier still use the saved search until you choose a result in Find city. Luma keeps the matched coordinates in memory and sends them to api.open-meteo.com for the forecast. Use a city or region name only. Luma does not request your GPS location. Temperature and wind units are converted on the device.

Open-Meteo sees your IP address and may retain troubleshooting logs containing coordinates for up to 90 days. Its terms are at https://open-meteo.com/en/terms.

Weather data comes from https://open-meteo.com/ and place names from https://www.geonames.org/ under CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/). Luma rounds readings, formats local times and maps weather codes to icons. Tapping a credit opens the linked site through Android. The link does not include your city or coordinates.

Luma keeps forecasts in memory. A reading expires after two hours or at midnight in the selected city, whichever comes first. While visible, Luma may refresh hourly and retry failed requests.

Choose Turn off weather to erase the saved city and identifier, clear the forecast and stop further requests. If an older saved city is shown while weather is off, choose Forget saved city. Turning weather off cannot recall a request already sent.

## Clock and calendar

Optional clock details read the battery level and next alarm time from Android. Luma uses the alarm permission to open the phone’s alarm screen. It does not set alarms.

Next calendar event needs calendar permission. Luma reads times, all-day status and, unless hidden, titles for the seven-day agenda. These details stay in memory and can appear on Home. Hide event titles in Privacy & security to skip reading titles. Turn off Next calendar event or revoke calendar access in Android settings to stop access.

## Wallpaper and files

Android’s picker gives Luma access to the files you select. Luma keeps private copies of selected photos and crops, including temporary previews. In Privacy & security, choose Remove private copies to delete them. This leaves the originals and any wallpaper already applied to Android in place.

Choose “Luma only” to keep new artwork inside the launcher. If you choose to apply it to Android, it may appear on Home, Lock, in Recents or under another launcher. A lock screen image is visible before unlocking. Change the wallpaper in Android settings to replace it.

Save appearance writes design settings to a file you choose. Exports omit personal images, app identities, calendar content, weather settings and security controls. Delete exported files with the provider you chose. That provider may sync files to the cloud.

## Authentication and deletion

Optional locks use Android’s authentication prompt. Luma receives the result. Your passcode and biometric data stay with Android.

Local choices remain until you change or erase them. Luma asks Android to exclude its data from cloud backup and device transfer. Device behavior may vary. Clearing Luma’s storage in Android settings or uninstalling Luma removes its private data. Separate exports and system wallpapers can remain.

## Contact and external services

Other apps, keyboards, file providers and websites you open follow their own privacy policies. Opening this policy does not contact them.

For general questions or to flag a suspected copy, contact the maintainer at https://github.com/Nikhil-4404/luma-launcher/issues. Issues are public. Share no personal details, logs, credentials or private screenshots.

For security reporting options, see https://github.com/Nikhil-4404/luma-launcher/security. Keep vulnerability details out of public issues.
