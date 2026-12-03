# ScoobyTools

A tiny (~70 KB), offline Android app with quick-settings tiles for things you'd normally do over adb:

| Tool | Quick-settings tile | In the app |
|---|---|---|
| **Debugging** | **Debug**: each tap flips one switch, Off → USB → USB + Wi-Fi → Wi-Fi → Off | USB and Wi-Fi debugging switches, link to Developer options |
| **Display** | **Size**: shows the current width and font, e.g. "369 dp · M / Font 1.0 · M"; tap to adjust | A pop-up with two stepped sliders (display size and font size), Apply, Factory and Edit steps. A size change asks "Keep this size?" and reverts after 10 s unless you tap Keep |

Long-press either tile to open the app.

Tested on one phone so far: a Unihertz Jelly Star (3", 480×854) on Android 16. Main user only.

## Setup

The app needs one permission that only adb can grant:

```
adb install app-release.apk
adb shell pm grant io.github.jamierosenberg.scoobytools android.permission.WRITE_SECURE_SETTINGS
```

Then add the **Debug** and **Size** tiles in the quick-settings editor (or `adb shell cmd statusbar add-tile io.github.jamierosenberg.scoobytools/.DebugTile`, and the same for `.SizeTile`).

If a size ever leaves the screen unusable: `adb shell wm density reset` and `adb shell settings put system font_scale 1.0`.

## Privacy and security

- **No internet permission**, no background service, no analytics. The only data it stores is your slider steps, and those are excluded from backup and phone-to-phone transfer.
- **One permission**, `WRITE_SECURE_SETTINGS`, which lets it change system settings.
- **Nothing else can drive it.**
  - Other apps can't use its screens: the slider pop-up isn't exported, and the main screen ignores anything sent with it.
  - Only the system can bind the tiles.
  - Tiles ask you to unlock first, and the buttons ignore taps while another app's window covers them.

## How it works

- **Debugging:** writes `Settings.Global` `adb_enabled` / `adb_wifi_enabled`, which Android applies immediately.
  - The tile and the app watch those settings while visible, so they show what the system actually kept. Android may switch Wi-Fi debugging back off, for example with no Wi-Fi.
- **Font size:** `Settings.System.font_scale`.
- **Display size (density):**
  - Android only applies `display_density_forced` at boot. A live change needs `IWindowManager.setForcedDisplayDensityForUser`, which is a hidden API. Android 16 blocks it for normal apps.
  - So the app uses [AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) to exempt only `IWindowManager` and `WindowManagerGlobal`.
  - It passes the app's own user id; at least one ROM rejects `USER_CURRENT` from apps.
  - If a future Android update breaks this, the Display tool shows an error and the rest keeps working.

## Building

```
./gradlew :app:testDebugUnitTest :app:assembleRelease   # unsigned release APK
./build.sh                                              # tests + signed APK (asks for the keystore password)
```

- Needs JDK 17 and the Android SDK (compileSdk 36.1).
- `build.sh` expects a gitignored `keystore.properties` holding `storeFile` and `keyAlias`.
- The password is never stored: the script asks for it, or reads `SCOOBY_KEYSTORE_PASSWORD`.

## Credits

- [AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) by LSPosed (Apache-2.0).
- Sweep, the app-icon dog, is AI-generated artwork made for this project, released into the public domain under [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/).
- Tile glyphs are built from [Material Icons](https://github.com/google/material-design-icons) `bug_report`, `usb` and `wifi` (Apache-2.0).

## License

Apache-2.0, see [LICENSE](LICENSE).
