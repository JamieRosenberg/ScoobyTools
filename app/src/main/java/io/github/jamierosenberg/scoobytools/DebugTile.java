package io.github.jamierosenberg.scoobytools;

import android.database.ContentObserver;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Quick-settings tile for USB / Wi-Fi debugging. Taps only move the choice along
 * Off → USB → USB + Wi-Fi → Wi-Fi → Off; the choice is applied once, 1.5 s after the last tap
 * (or when the panel closes). Every USB on/off restarts the phone's adb daemon, and quick
 * restarts can lose an "Allow USB debugging" answer, so tapping through states must not
 * flip USB each time. Tapping all the way round changes nothing.
 */
public class DebugTile extends TileService {
    private static final long APPLY_DELAY_MS = 1500;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable apply = this::applyPending;
    private DebugState pending; // chosen but not yet applied; null when nothing is waiting

    // Watches the two adb settings only while the panel is open (onStartListening..onStopListening).
    private final ContentObserver observer = new ContentObserver(handler) {
        @Override public void onChange(boolean selfChange) { render(); }
    };

    @Override
    public void onStartListening() {
        for (Uri u : Adb.uris()) getContentResolver().registerContentObserver(u, false, observer);
        render();
    }

    @Override
    public void onStopListening() {
        applyPending(); // the panel closed: don't leave a choice unapplied
        getContentResolver().unregisterContentObserver(observer);
    }

    @Override
    public void onClick() {
        if (isLocked()) unlockAndRun(this::choose);
        else choose();
    }

    private void choose() {
        if (!Adb.granted(this)) return;
        pending = (pending != null ? pending : Adb.read(getContentResolver())).next();
        handler.removeCallbacks(apply);
        handler.postDelayed(apply, APPLY_DELAY_MS);
        render();
    }

    private void applyPending() {
        handler.removeCallbacks(apply);
        if (pending == null) return;
        DebugState target = pending;
        pending = null;
        Adb.write(getContentResolver(), Adb.read(getContentResolver()), target); // writes only what differs
        render(); // the observer corrects it if the system reverts Wi-Fi
    }

    private void render() {
        Tile t = getQsTile();
        if (t == null) return;
        if (!Adb.granted(this)) {
            t.setState(Tile.STATE_UNAVAILABLE);
            t.setLabel("Debug");
            t.setSubtitle("Needs adb grant");
            t.updateTile();
            return;
        }
        DebugState s = pending != null ? pending : Adb.read(getContentResolver());
        int icon;
        String label;
        switch (s) {
            case USB -> { icon = R.drawable.ic_debug_usb; label = "USB"; }
            case BOTH -> { icon = R.drawable.ic_debug_both; label = "USB + Wi-Fi"; }
            case WIFI -> { icon = R.drawable.ic_debug_wifi; label = "Wi-Fi"; }
            default -> { icon = R.drawable.ic_debug_off; label = "Off"; }
        }
        t.setIcon(Icon.createWithResource(this, icon));
        t.setLabel(label);
        // never empty, or SystemUI fills in "On"/"Off"; Wi-Fi only says plainly that the cable link goes
        t.setSubtitle(pending != null ? "Applying…" : s == DebugState.WIFI ? "USB off" : "Debugging");
        t.setState(s == DebugState.OFF ? Tile.STATE_INACTIVE : Tile.STATE_ACTIVE);
        t.updateTile();
    }
}
