package io.github.jamierosenberg.scoobytools;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;

/** Quick-settings tile showing the current keyboard; tap opens Android's keyboard picker. */
public class KeyboardTile extends TileService {
    @Override
    public void onStartListening() { render(); }

    @Override
    public void onClick() {
        // The picker only appears for an app with a focused text field, so hand over to a one-shot screen.
        Intent i = new Intent(this, KeyboardPickerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivityAndCollapse(PendingIntent.getActivity(this, 2, i, PendingIntent.FLAG_IMMUTABLE));
    }

    private void render() {
        Tile t = getQsTile();
        if (t == null) return;
        t.setLabel(currentName());
        t.setSubtitle("Keyboard");
        t.setState(Tile.STATE_ACTIVE);
        t.updateTile();
    }

    private String currentName() {
        String id = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        ComponentName cur = id == null ? null : ComponentName.unflattenFromString(id);
        for (InputMethodInfo imi : getSystemService(InputMethodManager.class).getEnabledInputMethodList())
            if (imi.getComponent().equals(cur)) return imi.loadLabel(getPackageManager()).toString();
        return "Keyboard";
    }
}
