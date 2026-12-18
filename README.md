# ODMT

An offline Android mileage log for business drives. Tap **Start trip** before leaving, wait for a GPS fix and tap **Stop trip** when parked. Review the mileage and add a client, route and business purpose before saving.

<img src="ODMT-icon.png" width="520" alt="ODMT launcher icon with a road inside an odometer ring">

## Install

Download the signed **ODMT.apk** from [Releases](https://github.com/b14nks/ODMT/releases). ODMT targets Android 15 and supports Android 8 or later with a current Android WebView. The package is `local.odmt.trips`.

Manual entry and odometer readings work without GPS. For GPS trips, allow precise location while using the app and enable notifications. An active trip runs as a foreground service with an End trip notification. Check the distance against your odometer if the signal drops.

## Clients and favorite routes in 1.9

Tap **Saved** beside **Log manually**, or open **Settings → Saved clients & routes**. Search either list, tap a row to fill a trip or use the pencil to edit or delete the shortcut. A client can have a usual destination and business purpose. A favorite route can include a client, both endpoints, a purpose, a round-trip flag and optional total miles.

You can also check **Save client** or **Favorite route** while logging a trip. The swap button reverses the endpoints, and **Recent** offers up to 12 previously used purposes. Review the form before saving. A route stores total miles including any return leg. Applying one in GPS review keeps the measured distance. Changes to shortcuts never rewrite past trips. Client details in routes are independent snapshots.

## Dashboard in 1.8

Choose **Log manually** for a new entry. Tap a route to edit it or the copy icon to repeat it today. In year and all-time views, tap a month to collapse its trips. Search filters the totals and the CSV export.

Open the three-dot **Settings** menu for appearance, GPS guidance, app connections, backup and privacy. **Trip preferences** lets you set a starting point and display miles or kilometres. The log stores miles. Trip entry, odometer readings, the widget and CSV reports still use miles.

While tracking, the timer shows elapsed time. GPS accuracy is in metres. If the signal weakens, the timer continues and the app shows how long ago it received the last accepted fix. Review and save the trip after stopping.

## Follow KRNL landscape in ODMT 1.6

In the ODMT theme menu, enable **Follow KRNL landscape**. In a compatible KRNL build in the same Android profile, open **Settings → App connections → ODMT → Share landscape**. Theme sync and the trip widget can both stay off.

ODMT draws the selected landscape using its own colors and local clock. **None** hides the artwork. ODMT keeps its original artwork until the first update, then remembers the last landscape. Turn off **Follow KRNL landscape** in ODMT to restore the original artwork. Only the landscape ID crosses between apps.

## Follow KRNL in ODMT 1.5

Theme sync is optional and requires a KRNL version with **Sync theme** under ODMT. Install both apps in the same Android profile. In ODMT, tap the half-circle theme button and select **Follow KRNL**. Then open **Settings → App connections → ODMT → Sync theme** in KRNL. The trip widget can stay off.

ODMT follows the device until the first preset arrives, then remembers the last preset. Only the preset name is shared. Custom colors stay in KRNL. Select **Follow device** or a manual preset in ODMT to stop following KRNL.

## Edge-to-edge themes in 1.4.3

All 21 themes extend behind the system bars. ODMT keeps controls clear of the status icons, camera cutout and navigation area. Trip dates, reporting periods, distance options and confirmations use the selected theme. Android handles permission prompts, the keyboard and file selection.

![Frutiger Aero dashboard, GPS tracking and date selection with sample data and simulated system bars](ODMT-1.4.3.png)

[Menus and confirmations](ODMT-Menus.png) · [Theme picker and backups](ODMT-Settings.png)

Run `node tests/edge.cjs` with the preview test dependencies to check portrait and landscape layouts with simulated system bars.

## Device theme

New installations use Paper in Android light mode and Monochrome in dark mode. Tap the half-circle theme button to select a fixed preset or **Follow device**. Existing selections stay in place. In 1.7.1, missing or unrecognized settings and the default trip widget also follow the device colors. KRNL can still apply its own widget colors.

## Frutiger Aero

Tap the half-circle theme button and choose **Frutiger Aero**. The mountain and lake scene follows the phone’s local clock, with an approximate moon phase at night. It uses no location or weather lookup. The theme stays selected when you reopen ODMT.

Version 1.4.1 shares the cloud drawing routine from [KRNL 1.23.2](https://github.com/b14nks/KRNL/releases/tag/v1.23.2). ODMT uses its still frame for the offline sky. Run `node tests/aero-clouds.cjs` alongside the theme tests to check day and night redraws.

![Daytime mileage, nighttime tracking and GPS trip review with sample data](ODMT-Aero-Preview.png)

[Theme picker and backup preview](ODMT-Aero-Settings.png) · [KRNL design reference](https://github.com/b14nks/KRNL/tree/v1.22.1)

## KRNL widget

Install ODMT and a [KRNL release with ODMT support](https://github.com/b14nks/KRNL/releases/latest) in the same Android profile. In KRNL, open **Settings → App connections → ODMT**, enable **Trip widget** and approve the Android widget prompt if shown.

The widget follows KRNL’s theme. It shows saved mileage for the month when idle and distance and GPS status while tracking. After stopping, tap **Review trip** to save or discard the draft. Removing the widget leaves an active trip running.

<img src="ODMT-EVA.png" width="700" alt="Simulated KRNL home screens showing ODMT idle and tracking below the Zero Hour clock and alarm">

*EVA-UI preview with simulated widgets and example data. Live widget behavior and GPS accuracy still need physical-device testing.*

## Privacy and backups

ODMT requests no internet or always-on location permission and requires no account or Google Play Services. It calculates distance on the phone without saving GPS coordinates. It keeps a local trip draft, saved entries and settings. Entered place names and client information are part of the log.

### Encrypted backups in ODMT 1.7

Open **Settings** → **Backup & privacy → Create encrypted backup**. Choose a unique passphrase of at least 12 characters and keep it in a password manager. ODMT does not store the password and cannot recover it. Save the resulting **.odmt** file somewhere accessible before uninstalling or clearing data. Backups include saved trips, clients and favorite routes. Use ODMT 1.9 or later to restore files containing shortcuts. Finish and save active trips first.

Use **Restore backup** to open an encrypted file on another device or import an older JSON backup. ODMT asks before adding missing trips, clients and routes and keeps existing entries with matching IDs. The file limit is 16 MiB. A compatible Android WebView with Web Crypto is required for encrypted backups.

Version 1 files contain the ASCII prefix ODMT1 followed by a colon and Base64 of the 16-byte random salt, 12-byte random nonce, ciphertext and 16-byte authentication tag. PBKDF2-HMAC-SHA256 derives a 256-bit key from the exact UTF-8 password with 600,000 iterations. AES-256-GCM authenticates the prefix including the colon, salt and nonce as additional data. The UTF-8 JSON payload is a trip array for trip-only backups, or a version 1 object with trips, clients and routes when shortcuts are present.

**Export CSV** still produces a readable report of the filtered trip list. CSV reports and old JSON backups remain unencrypted. Store them privately. Backup encryption does not change the app's local trip storage.

### Recent apps

**Backup & privacy → Hide in recent apps** is off by default. When enabled, ODMT covers the live view as it loses focus. Android may show the ODMT logo or a blank task card. On Android 13 and later, regular screenshots remain available when using ODMT. On Android 8–12, enabling this protection also blocks screenshots and screen sharing of the app. The widget and tracking notification are unchanged. This setting does not lock the app.

## Build on Windows

Run PowerShell 7 on Windows. Place these dependencies under the ignored `.tools` folder in the repository root.

| Path | Dependency |
| --- | --- |
| `.tools/jdk17/bin/java.exe` | JDK 17, including the compiler and signing tools |
| `.tools/android-15/` | Android SDK Build Tools 35.0.0 for Windows |
| `.tools/android-35/android.jar` | Android SDK Platform 35 |
| `.tools/json.jar` | [org.json 20240303](https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar) for JVM tests |

Run `./build.ps1` from the project root. It runs the mileage and widget-total tests, builds the APK, signs it and verifies the signature. The first build creates a local key and a Windows user-protected password file. Keep both private. A self-signed build cannot update an installation signed by a different key.

For the optional theme preview test, install Node.js and Chrome or Edge on Windows, run `npm install --no-save --package-lock=false playwright-core@1.66.0`, then run `node tests/preview.cjs`. This regenerates the app and icon previews. Run `node tests/aero.cjs` with Chrome installed to check the Aero theme and simulated trip controls.
