# HyperOS Fixes

A small Android app for Xiaomi **HyperOS** with two jobs:

1. **3 Swipe home fix** — fixes the bug where swiping up from an app to go home sometimes lands
   in the **app drawer**, the **drawer search** (with a stale query), or the **home-screen search**
   (`App Finder`).
2. **AI button remapping** — maps the Xiaomi AI button to single / double / triple / long press
   actions (requires **Shizuku**).

No ads, no network, no analytics. Package: `com.xmozz.hyperosfixes`.

> Upgrading from the old **Home Fix** (`com.example.homefix`)? Uninstall it first; the package
> name changed.

## 3 Swipe home fix

The accessibility service watches the active window **content** (HyperOS keeps the drawer and the
home screen in the same `com.miui.home` window, so class-name detection does not work):

| Screen | Detected by |
| --- | --- |
| App drawer / drawer search | `com.miui.home` window containing `id/all_apps_setting_button` or category tabs (`Tab N of M`) |
| Home screen | `com.miui.home` window containing `id/workspace` / `id/widget_container` |
| Home-screen search (App Finder) | package `com.mi.appfinder` |
| Any other app | anything else |

Detection is **state-transition based**, not time-window based:

- Came **directly from an app** → the drawer is the bug → fires `GLOBAL_ACTION_HOME`.
- Came **from the home screen** → the drawer was opened intentionally → does nothing.
- **Recents** and launching an app (including from a home-screen folder) land in a transitional
  state that is ignored, so they do not trigger the fix.

Settings:

- **Reaction delay** — delay before the first `HOME` action (lower = faster).
- **2nd swipe delay** — gap between the first and second `HOME` action, used when the drawer
  search sits on top of the drawer (search → drawer → home).

## AI button remapping (Shizuku)

HyperOS strips `FLAG_REQUEST_FILTER_KEY_EVENTS`, so the AI button is read directly from the kernel
input device via Shizuku (`getevent`). Long press fires **as soon as the threshold is reached,
while the button is still held**.

Press types: **single**, **double**, **triple**, **long**.

Actions:

- None
- Open app (searchable picker with all launchable apps, icons and package names — one app can be chosen per press type, e.g. single press Google, double press WhatsApp)
- Flashlight
- Do Not Disturb
- Silent
- Privacy display
- Better privacy display (Privacy display on + auto brightness off + configurable brightness, default 20%; toggling again turns Privacy display off and re-enables auto brightness)
- Home / Back / Recents
- Screenshot
- Play/Pause
- Wi-Fi
- Bluetooth

### Privacy display

The **Privacy display** action toggles Xiaomi's anti-peep display directly through its own
provider:

```
content://com.miui.securitycenter.peep_protection_remote
→ toggle_peep_protection
```

This is the same path Xiaomi's tile uses. It opens **no Quick Settings panel**, so nothing scrolls
or flashes. (If the provider is unavailable, the app falls back to the QS tile.)

### Better privacy display

**Better privacy display** is a one-button "private mode" toggle:

- **On:** turns Privacy display on, turns automatic brightness off, and sets brightness to the
  configured level (default 20 %).
- **Off:** turns Privacy display off, re-enables automatic brightness, and restores the previous
  brightness value.

The brightness level for **Better privacy display** can be configured with a slider in the AI
button section of the app.

### Important: set Xiaomi's AI button to None

In the official Xiaomi AI-button settings, set the button action to **None**. Otherwise HyperOS
also runs its own single-press action on every press — including the first press of a double or
triple press. Our app handles the mappings.

## Requirements

- Android 9+ (minSdk 28), target Android 15 (API 35).
- Android Studio with JDK 17+ and Android SDK 35.
- Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9.
- [Shizuku](https://shizuku.rikka.app/) running for AI-button remapping, Privacy display and the
  self-heal watchdog.

## Build

```bash
./gradlew assembleDebug        # or: gradlew.bat assembleDebug
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`
(or `.../release/app-release.apk`).

> The `release` build is signed with a local keystore configured through
> `keystore.properties` (see `app/build.gradle.kts`). If that file is absent, the release build
> falls back to the debug signing config so it still builds.

## Install

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Setup

1. **Enable the "3 Swipe home fix" toggle** in the app.
2. **Turn on the accessibility service** — tap *Open accessibility settings* and enable
   **HyperOS Fixes**.
3. **Disable battery optimization** — tap *Disable battery optimization* and allow the exemption,
   otherwise HyperOS may kill the service.
4. **Start Shizuku** (ADB or root) and tap **Grant Shizuku permission**.
5. In the official Xiaomi AI-button settings, set the button action to **None**.
6. In our app, choose actions for single / double / triple / long press.

A persistent low-priority notification is shown while the service runs.

> Shizuku started via ADB does **not** survive a reboot. Start Shizuku again after rebooting, or
> start it automatically with root.

## Troubleshooting

If the home fix does not trigger:

1. **Accessibility enabled** — the status line in the app must read *enabled*.
2. **Battery optimization disabled** — allow the exemption, and in
   *Settings → Battery → App battery saver* set **HyperOS Fixes** to *No restrictions*.
3. **"Allow restricted settings"** — some HyperOS ROMs block accessibility services installed from
   ADB/third-party stores. Open *Settings → Apps → Manage apps → HyperOS Fixes → ⋮ → Allow
   restricted settings*, then retry.
4. **Autostart** — enable *Settings → Apps → Manage apps → HyperOS Fixes → Autostart*.
5. **Read the log** — enable *Debug mode* in the app, reproduce the bug, then use *Share log* or:

   ```bash
   adb logcat -s HomeFix
   ```

   You should see `fix    : started (came from ...)`, `FIX    : [drawer] -> GLOBAL_ACTION_HOME`,
   and `home   : stable home, clearing context`.

If the AI button does nothing:

- Make sure **Shizuku is running** and the app shows **Shizuku: granted**.
- Make sure Xiaomi's AI button action is **None** (otherwise it may double-trigger).
- Restart Shizuku, then reopen the app (or toggle the accessibility service off/on) so the input
  reader reconnects.

### Tuning

- **Lands in the drawer and stays there** after opening an app via the drawer *search* → raise the
  **2nd swipe delay**.
- **Drawer flashes for a moment** before going home → lower the **reaction delay**.

## Permissions

- `BIND_ACCESSIBILITY_SERVICE` (on the service) — observe window transitions and perform
  `GLOBAL_ACTION_*`.
- `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_SPECIAL_USE` — the persistent notification.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — the battery-exemption button.
- `RECEIVE_BOOT_COMPLETED` — restore the notification after reboot.
- Package visibility query for `MAIN` / `LAUNCHER` — list launchable apps in the app picker.
- Shizuku permission — shell access for the AI-button reader, Privacy display, DND, screenshots,
  Wi-Fi/Bluetooth and the self-heal watchdog.

## License

MIT
