package io.github.jamierosenberg.scoobytools;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

/** USB / Wi-Fi debugging switches (Settings.Global, watched live by the system's AdbService). */
final class Adb {
    private static final String USB = Settings.Global.ADB_ENABLED; // "adb_enabled"
    private static final String WIFI = "adb_wifi_enabled";          // Settings.Global.ADB_WIFI_ENABLED is hidden

    private Adb() {}

    static boolean granted(Context c) {
        return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED;
    }

    static DebugState read(ContentResolver r) {
        return DebugState.of(Settings.Global.getInt(r, USB, 0) == 1, Settings.Global.getInt(r, WIFI, 0) == 1);
    }

    /** Writes only the switch(es) that differ; the system may still revert Wi-Fi later, so render from an observer. */
    static void write(ContentResolver r, DebugState from, DebugState to) {
        if (from.usb() != to.usb()) Settings.Global.putInt(r, USB, to.usb() ? 1 : 0);
        if (from.wifi() != to.wifi()) Settings.Global.putInt(r, WIFI, to.wifi() ? 1 : 0);
    }

    static Uri[] uris() {
        return new Uri[] {Settings.Global.getUriFor(USB), Settings.Global.getUriFor(WIFI)};
    }
}
