<p align="center">
  <img src="docs/icon.svg" width="88" alt="Glide App Icon" />
</p>

<h1 align="center">Glide</h1>

<p align="center">
  Ultra-lightweight (~71 KB) pure-framework native Android edge navigation gestures with an OLED dark UI, customizable Swipe & Hold colors, 120Hz animations, and automatic crash/reboot recovery.
</p>

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/v33-gestures.png" width="260" alt="Gestures Tab"/><br/><sub><b>Gestures & Actions</b></sub></td>
    <td align="center"><img src="docs/screenshots/v33-themes.png" width="260" alt="Themes Tab"/><br/><sub><b>Swipe & Hold Themes</b></sub></td>
    <td align="center"><img src="docs/screenshots/v33-settings.png" width="260" alt="Settings Tab"/><br/><sub><b>System & Auto-Restore</b></sub></td>
  </tr>
</table>

## Features

- **Smart Edge Engine (Zero-Lockout Tap Pass-Through + Keyboard Avoidance)** — 120Hz Left, Right, and Bottom touch strips (plus optional **3-Zone Bottom Bar**). Short non-swipe taps pass directly through via `dispatchGesture` without toggling window touchability (zero relayout lag), and **Avoid Keyboard Edges** (on by default, toggleable in Settings) shifts side strips above the IME while typing.
- **Rich Actions** — `Back`, `Home`, `Recent Apps`, `Last App`, `App Drawer`, `Notifications`, `Quick Settings`, `Lock Screen`, `Screenshot`, `Split Screen`, `Power Menu`, or `Off`.
- **Customizable Swipe & Hold Colors** — 6 dual-tone Gesture Themes (`Stealth Dark`, `Vivid Blue`, `Crimson`, `Violet`, `Emerald`, `Amber`) plus a dedicated **Hold Color** selector (`Match Swipe` or any color). Themes style the swipe animation only — the app UI stays pure OLED monochrome.
- **3 Animation Styles** — `Fluid Blob`, `Minimal Pill`, and `Edge Glow`.
- **Release-to-Trigger Hold & Comfort** — Swipe-and-hold arms after the Hold Delay with a haptic confirmation buzz and live hold-icon morph, then executes when you release (slide back to edge to cancel). Tunable Edge Width (`10–26dp`), Swipe Distance (`18–48dp`), and Hold Delay (`150–500ms` with one-tap Reset).
- **Self-Healing & Quick Tile Rescue** — Automatic crash/reboot detection & AccessibilityService force-rebind, configurable Auto-Restore schedule (`Off` / `Boot Only` / `15 min` / `1 hour`), and a `+ Tile` Quick Settings rescue toggle in Control Center.
- **Lock Screen Back & Home** — Safely navigate out of lock-screen Camera or notifications while blocking unsafe hold/unlocked actions (toggleable in Settings).
- **Self-healing Pass-Through** — Safe `FLAG_NOT_TOUCHABLE` + `deviceId < 0` filtering prevents synthetic touch feedback loops on Android 16 / HyperOS 3.
- **Zero Bloat** — Compiled directly against Android framework APIs (~71 KB signed release APK).

## Project Structure

```text
├── AndroidManifest.xml
├── docs/
│   ├── icon.svg                  # App icon SVG matching adaptive launcher drawable
│   └── screenshots/
├── res/                          # Adaptive dark icons, vector drawables, accessibility & shortcut XML
├── scripts/
│   └── build.sh                  # Direct aapt2 -> javac -> D8 -> zipalign -> apksigner pipeline
└── src/com/local/gesturerestorer/
    ├── BootReceiver.java         # Restores gestures on boot / package update
    ├── GestureCheckJobService.java
    ├── GestureService.java       # AccessibilityService & edge touch overlay engine
    ├── GestureTileService.java   # Quick Settings rescue & toggle tile
    ├── MainActivity.java         # OLED 3-tab UI (Gestures / Themes / Settings)
    ├── QuickApplyActivity.java   # Launcher shortcut for instant apply
    ├── core/
    │   ├── GestureAction.java
    │   ├── GestureHelper.java    # Settings overrides & crashed-service force-rebind
    │   ├── GesturePrefs.java
    │   ├── GestureWaveView.java  # Custom Canvas edge animations
    │   ├── GlideTheme.java
    │   └── HapticHelper.java
    └── ui/
        ├── LiquidToggleView.java
        ├── PhonePreviewView.java
        └── UiKit.java
```

## Installation

> **Google Play Protect Notice (Sideloading Accessibility Apps)**  
> Because Glide uses Android's `AccessibilityService` to detect edge swipes and is currently distributed outside Google Play, **Google Play Protect / Enhanced Fraud Protection** on Android 13–16 may show *"App blocked to protect your device"* when opening the `.apk` from a Browser or File Manager.  
> - If your device shows **More details → Install anyway**, you can install from there.  
> - If only **OK** is shown (strict File Manager/Browser sideload block), install via **ADB** (`adb install glide-v3.9.apk`) or via **Shizuku** (using an installer like **Obtainium** or **Install with Options**), which are not blocked by the browser/file-manager restriction.  
> - On Android 13+, if Accessibility is grayed out after sideloading, open **App Info → ⋮ (top right) → Allow restricted settings**.

1. Download **`glide-v3.9.apk`** from [Releases](https://github.com/JKc66/glide-android-gestures/releases/latest) and install it (via ADB / Shizuku if File Manager is blocked by Play Protect).
2. Open **Glide**, tap **Gestures Off**, and enable **Glide** in Android Accessibility Settings.
3. Optional: add the **Quick Settings Tile** inside **Settings** for 1-tap toggle or rescue from Control Center.
4. *(Optional, no root)* To hide Android's stock 3-button navigation bar automatically (HyperOS / MIUI with third-party launchers such as Nova Launcher) and enable reboot auto-restore, grant `WRITE_SECURE_SETTINGS` once via ADB or Shizuku:

```bash
adb shell pm grant com.local.gesturerestorer android.permission.WRITE_SECURE_SETTINGS
```

## Building from Source

Requires Android SDK `android.jar`, `aapt2`, `d8`/`r8`, `zipalign`, `apksigner`, JDK 11+, and Python 3:

```bash
./scripts/build.sh
```

The signed APK is output to `build/gesture-restorer.apk`.

## License

[MIT](LICENSE)
