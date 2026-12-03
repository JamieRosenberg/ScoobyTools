package io.github.jamierosenberg.scoobytools;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.widget.TextView;

/** Main screen: Debugging and Display cards. Also opened by long-pressing either tile. Reads no intent extras. */
public class MainActivity extends Activity {
    private ContentResolver cr;
    private Switch usb, wifi;
    private TextView width, font, grant;
    private View debugCard, displayCard;
    private final CompoundButton.OnCheckedChangeListener onSwitch = (b, on) ->
            // the observer re-renders with whatever the system actually kept
            Adb.write(cr, Adb.read(cr), DebugState.of(usb.isChecked(), wifi.isChecked()));
    // Registered only while visible (onResume..onPause), so nothing runs in the background.
    private final ContentObserver adbObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange) { render(); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        cr = getContentResolver();
        usb = findViewById(R.id.usb);
        wifi = findViewById(R.id.wifi);
        width = findViewById(R.id.width);
        font = findViewById(R.id.font);
        grant = findViewById(R.id.grant);
        debugCard = findViewById(R.id.debugCard);
        displayCard = findViewById(R.id.displayCard);
        findViewById(R.id.adjust).setOnClickListener(v -> startActivity(new Intent(this, DisplayActivity.class)));
        findViewById(R.id.devOptions).setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        for (Uri u : Adb.uris()) cr.registerContentObserver(u, false, adbObserver);
        render();
    }

    @Override
    protected void onPause() {
        super.onPause();
        cr.unregisterContentObserver(adbObserver);
    }

    private void render() {
        boolean granted = Adb.granted(this);
        grant.setVisibility(granted ? View.GONE : View.VISIBLE);
        setEnabled(debugCard, granted);
        setEnabled(displayCard, granted);

        DebugState s = Adb.read(cr);
        usb.setOnCheckedChangeListener(null);
        wifi.setOnCheckedChangeListener(null);
        usb.setChecked(s.usb());
        wifi.setChecked(s.wifi());
        usb.setOnCheckedChangeListener(onSwitch);
        wifi.setOnCheckedChangeListener(onSwitch);

        try {
            width.setText(Steps.widthLabel(Steps.dpForDpi(Screen.widthPx(this), Screen.currentDpi(), Prefs.widths(this))));
        } catch (IllegalStateException e) {
            width.setText("unavailable");
        }
        font.setText(Steps.fontLabel(Screen.font(cr)));
    }

    private static void setEnabled(View v, boolean on) {
        v.setAlpha(on ? 1f : 0.4f);
        enable(v, on);
    }

    private static void enable(View v, boolean on) {
        v.setEnabled(on);
        if (v instanceof ViewGroup g) for (int i = 0; i < g.getChildCount(); i++) enable(g.getChildAt(i), on);
    }
}
