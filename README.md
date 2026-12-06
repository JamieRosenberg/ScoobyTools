# ScoobyTools

Quick-settings tiles for the phone settings you'd normally change from a computer over adb: **USB/Wi-Fi debugging**, **display size and font size**, and **which keyboard is active**.

It's a tiny (~75 KB), offline app with no internet permission. It needs **Android 15 or newer** and has been tested on Android 16.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="190" alt="The three tiles in quick settings">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="190" alt="Main screen">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="190" alt="Display pop-up with sliders">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="190" alt="Keep this size? countdown">
</p>

## Why it exists

ScoobyTools was made for the Unihertz Jelly Star, a 3-inch phone with a 480×854 screen.

On a screen that small, the right display size and font size matter a lot, but the stock settings only offer a few coarse steps. The Jelly Star also uses physical navigation keys, so there's no on-screen keyboard-switch button. And turning adb on or off meant digging through Developer options. The three tiles fix those three problems.

Nothing in the app is specific to the Jelly Star, so it should work on other phones running Android 15 or newer. Older Android versions can't install it.

## The tiles

| Tile | Shows | Tap |
|---|---|---|
| **Debug** | Off, USB, USB + Wi-Fi or Wi-Fi | Moves to the next state. It applies 1.5 s after your last tap, so you can tap past states without restarting adb each time |
| **Size** | The current width and font, e.g. `384 dp · S+` / `Font 1.0 · M` | Opens a pop-up with two stepped sliders. Nothing changes until you press **Apply**. You can edit the steps |
| **Keyboard** | The active keyboard | Opens Android's keyboard picker |

Width is the *smallest width* from Developer options, in dp: fewer dp means bigger text and icons. S+, M, L and so on are names for the default steps.

Long-press any tile to open the app. Without the adb grant (see [Install](#install)), the Debug and Size tiles show "Needs adb grant".

> **Heads-up:** the Debug tile's Wi-Fi-only state turns USB debugging off, which drops any adb session over USB.

**You can't get stuck with an unusable screen.** After a display-size change, the app asks "Keep this size?". Unless you tap **Keep**, it goes back to the old size after 10 seconds, or straight away if you press Undo, Back or Home.

## Install

1. Download the APK from [Releases](../../releases) and install it, or [build it yourself](#build-it-yourself).
2. Grant the one permission the Debug and Size tiles need. Only adb can grant it, so this needs a computer once: install [Android platform-tools](https://developer.android.com/tools/releases/platform-tools), turn on USB debugging, connect the phone, then run:
   ```
   adb shell pm grant --user 0 io.github.jamierosenberg.scoobytools android.permission.WRITE_SECURE_SETTINGS
   ```
   The Keyboard tile works without it.
3. Pull down quick settings, tap the pencil (edit) icon, and drag in the tiles you want.

**If a size ever leaves the screen unusable**, reset it from a computer:
```
adb shell wm density reset
adb shell settings put system font_scale 1.0
```

**Checking a download.** Release APKs are signed with the certificate below. `apksigner` comes with the Android SDK build-tools:
```
apksigner verify --print-certs ScoobyTools-v1.1.apk
# certificate SHA-256 digest should be:
# d139c2591a3afa0b24d517d07b379f4adb64c5dfb9a78322fd4fb18a067598d7
```

## Privacy and security

- **No internet permission**, nothing running in the background, no analytics. The only thing it stores is your slider steps, and those are excluded from backups and phone-to-phone transfers.
- **One permission**, `WRITE_SECURE_SETTINGS`, which lets it change system settings. You grant it yourself over adb.
- **Nothing else can drive it.** Other apps can open only its main screen, which takes no input from them. Only the system can bind the tiles. The Debug and Size tiles ask you to unlock first, and the app's screens ignore taps while another app's window covers them.

## How it works

- **Debugging** writes `Settings.Global` `adb_enabled` and `adb_wifi_enabled`, which Android applies straight away. The tile and the app watch those settings, so they always show what the system actually kept. Android may switch Wi-Fi debugging back off, for example when there's no Wi-Fi.
- **Font size** writes `Settings.System.font_scale`.
- **Display size** is the tricky one:
  - Android only applies the stored density at boot, so a live change needs `IWindowManager.setForcedDisplayDensityForUser`.
  - That's a hidden API, which Android blocks for normal apps. The app uses [AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) to exempt just `IWindowManager` and `WindowManagerGlobal`.
  - If a future Android update breaks this, the Size tile shows an error and the other tiles keep working.
- **Keyboard:** Android only shows its keyboard picker to an app with a focused text field. So the tile opens an invisible one-shot screen with one.

## Build it yourself

You need JDK 17 and the Android SDK with SDK Platform 36.1 and Build-Tools 36.1.0. Point Gradle at the SDK with `export ANDROID_HOME=/path/to/Android/sdk`, or a `local.properties` file containing `sdk.dir=/path/to/Android/sdk`. Opening the project in Android Studio does this for you. Then:

```
git clone https://github.com/JamieRosenberg/ScoobyTools.git
cd ScoobyTools
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Then follow steps 2 and 3 of [Install](#install). Your own build is signed differently from the release APK, so uninstall one before installing the other.

Other commands:

```
./gradlew testDebugUnitTest    # unit tests
./gradlew assembleRelease      # unsigned release APK (app-release-unsigned.apk; sign it before installing)
./build.sh                     # tests + signed release APK (maintainer only: needs the signing key)
```

## Credits

- [AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) by LSPosed (Apache-2.0).
- The tile glyphs are built from [Material Icons](https://github.com/google/material-design-icons) `bug_report`, `usb`, `wifi` and `keyboard` (Apache-2.0).
- Sweep, the dog on the app icon, is AI-generated artwork made for this project, released into the public domain under [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/).

## License

Apache-2.0, see [LICENSE](LICENSE).
