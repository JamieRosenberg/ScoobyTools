package io.github.jamierosenberg.scoobytools;

import android.app.PendingIntent;
import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick-settings tile showing width and font; a tap opens the Display pop-up. */
public class SizeTile extends TileService {
    @Override
    public void onStartListening() { render(); }

    @Override
    public void onClick() {
        if (isLocked()) unlockAndRun(this::open);
        else open();
    }

    private void open() {
        Intent i = new Intent(this, DisplayActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE));
    }

    private void render() {
        Tile t = getQsTile();
        if (t == null) return;
        if (!Adb.granted(this)) {
            t.setState(Tile.STATE_UNAVAILABLE);
            t.setLabel("Size");
            t.setSubtitle("Needs adb grant");
            t.updateTile();
            return;
        }
        try {
            int dp = Steps.dpForDpi(Screen.widthPx(this), Screen.currentDpi(), Prefs.widths(this));
            t.setLabel(Steps.widthLabel(dp));
            t.setSubtitle("Font " + Steps.fontLabel(Screen.font(getContentResolver())));
            t.setState(Screen.overridden() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        } catch (IllegalStateException e) {
            t.setLabel("Size");
            t.setSubtitle("Unavailable");
            t.setState(Tile.STATE_UNAVAILABLE);
        }
        t.updateTile();
    }
}
