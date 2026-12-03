package io.github.jamierosenberg.scoobytools;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Pop-up with the width and font sliders. Nothing changes until Apply. A width change shows a 10 s
 * "Keep this size?" countdown; anything but Keep (timeout, Undo, Back, Home, screen off) reverts it.
 * Not exported: only our own app and Size tile open it, and it reads no intent extras.
 */
public class DisplayActivity extends Activity {
    private static final int COUNTDOWN_S = 10;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ContentResolver cr;
    private int[] widths;
    private float[] fonts;
    private int widthPx;
    private SeekBar widthBar, fontBar;
    private TextView widthValue, widthNow, fontValue, fontNow, error, count, goingBack, summary;
    private View sliders, countdown;
    private boolean widthMoved, fontMoved, ready; // ready: sliders match the loaded step lists
    // Revert state for the countdown: what to go back to if the user doesn't tap Keep.
    private boolean pending, prevOverridden;
    private int prevDpi, secondsLeft;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (secondsLeft <= 0) {
                revertIfPending();
                finish();
                return;
            }
            count.setText(String.valueOf(secondsLeft));
            goingBack.setText("Going back to " + Steps.widthLabel(Steps.dpForDpi(widthPx, prevDpi, widths))
                    + " in " + secondsLeft + " s");
            secondsLeft--;
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_display);
        cr = getContentResolver();
        widthBar = findViewById(R.id.widthBar);
        fontBar = findViewById(R.id.fontBar);
        widthValue = findViewById(R.id.widthValue);
        widthNow = findViewById(R.id.widthNow);
        fontValue = findViewById(R.id.fontValue);
        fontNow = findViewById(R.id.fontNow);
        error = findViewById(R.id.error);
        count = findViewById(R.id.count);
        goingBack = findViewById(R.id.goingBack);
        summary = findViewById(R.id.summary);
        sliders = findViewById(R.id.sliders);
        countdown = findViewById(R.id.countdown);

        widthBar.setOnSeekBarChangeListener(new Moved(() -> widthMoved = true));
        fontBar.setOnSeekBarChangeListener(new Moved(() -> fontMoved = true));
        findViewById(R.id.apply).setOnClickListener(v -> apply());
        findViewById(R.id.factory).setOnClickListener(v -> factory());
        findViewById(R.id.keep).setOnClickListener(v -> keep());
        findViewById(R.id.undo).setOnClickListener(v -> {
            revertIfPending();
            finish();
        });
        findViewById(R.id.editSteps).setOnClickListener(v -> editSteps());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!pending) load(); // never reset the sliders under a running countdown
    }

    // onPause catches Back and finish(); onStop catches Home, screen-off and another app on top.
    @Override
    protected void onPause() {
        super.onPause();
        if (isFinishing()) revertIfPending();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (pending && !isChangingConfigurations()) { // Home, screen off, another app on top
            revertIfPending();
            finish();
        }
    }

    private void load() {
        if (!Adb.granted(this)) {
            showError(getString(R.string.grant_needed));
            return;
        }
        ready = false;
        try {
            widths = Prefs.widths(this);
            fonts = Prefs.fonts(this);
            widthPx = Screen.widthPx(this);
            int curDp = Steps.dpForDpi(widthPx, Screen.currentDpi(), widths);
            float curFont = Screen.font(cr);
            widthBar.setMax(widths.length - 1);
            widthBar.setProgress(posOf(Steps.nearestIndex(widths, curDp)));
            fontBar.setMax(fonts.length - 1);
            fontBar.setProgress(Steps.nearestIndex(fonts, curFont));
            widthNow.setText("now " + Steps.widthLabel(curDp));
            fontNow.setText("now " + Steps.fontLabel(curFont));
            widthMoved = fontMoved = false;
            ready = true;
            labels();
            error.setVisibility(View.GONE);
            sliders.setVisibility(View.VISIBLE);
        } catch (IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    // Fewer dp = bigger UI, so the width slider runs over the steps in reverse: right = bigger, like font.
    private int posOf(int index) { return widths.length - 1 - index; }

    private int selectedWidth() { return widths[posOf(widthBar.getProgress())]; }

    private float selectedFont() { return fonts[fontBar.getProgress()]; }

    private void labels() {
        if (!ready) return;
        widthValue.setText(Steps.widthLabel(selectedWidth()));
        fontValue.setText(Steps.fontLabel(selectedFont()));
    }

    private void apply() {
        try {
            // font has no Keep countdown: it can't make the screen unusable the way a width can
            if (fontMoved) Screen.setFont(cr, selectedFont());
            if (widthMoved) {
                int dpi = Steps.dpiForDp(widthPx, selectedWidth());
                if (dpi != Screen.currentDpi()) {
                    changeWidth(() -> Screen.setDpi(dpi), selectedWidth());
                    return;
                }
            }
            finish();
        } catch (IllegalStateException | SecurityException e) {
            showError(e.getMessage());
        }
    }

    private void factory() {
        try {
            if (Math.round(Screen.font(cr) * 100) != 100) Screen.setFont(cr, 1f);
            if (Screen.overridden()) {
                changeWidth(Screen::clear, Steps.dpForDpi(widthPx, Screen.factoryDpi(), widths));
                return;
            }
            finish();
        } catch (IllegalStateException | SecurityException e) {
            showError(e.getMessage());
        }
    }

    /** Remembers the current width, applies the new one, then starts the Keep countdown. */
    private void changeWidth(Runnable change, int newDp) {
        prevOverridden = Screen.overridden();
        prevDpi = Screen.currentDpi();
        change.run();
        pending = true;
        summary.setText(Steps.widthLabel(newDp) + " · Font " + Steps.fontLabel(Screen.font(cr)));
        sliders.setVisibility(View.GONE);
        countdown.setVisibility(View.VISIBLE);
        secondsLeft = COUNTDOWN_S;
        handler.post(tick);
    }

    private void keep() {
        pending = false;
        handler.removeCallbacks(tick);
        finish();
    }

    private void revertIfPending() {
        if (!pending) return;
        pending = false;
        handler.removeCallbacks(tick);
        try {
            if (prevOverridden) Screen.setDpi(prevDpi);
            else Screen.clear();
        } catch (IllegalStateException ignored) {
            // nothing more we can do; the user can still reset in Developer options
        }
    }

    private void editSteps() {
        View v = getLayoutInflater().inflate(R.layout.dialog_steps, null);
        EditText w = v.findViewById(R.id.widths), f = v.findViewById(R.id.fonts);
        TextView err = v.findViewById(R.id.stepsError);
        w.setText(Steps.join(widths));
        f.setText(Steps.join(fonts));
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("Edit steps")
                .setView(v)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Defaults", null)
                .create();
        d.setOnShowListener(x -> {
            d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(b -> {
                w.setText(Steps.join(Steps.DEFAULT_WIDTHS));
                f.setText(Steps.join(Steps.DEFAULT_FONTS));
            });
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
                try {
                    Prefs.save(this, Steps.parseWidths(w.getText().toString()), Steps.parseFonts(f.getText().toString()));
                    d.dismiss();
                    load();
                } catch (IllegalArgumentException e) {
                    err.setText(e.getMessage());
                    err.setVisibility(View.VISIBLE);
                }
            });
        });
        d.show();
    }

    private void showError(String msg) {
        error.setText(msg);
        error.setVisibility(View.VISIBLE);
        sliders.setVisibility(View.GONE);
    }

    /** Marks a slider as moved only when the user drags it (not when load() positions it). */
    private class Moved implements SeekBar.OnSeekBarChangeListener {
        private final Runnable onUser;

        Moved(Runnable onUser) { this.onUser = onUser; }

        @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
            if (fromUser) onUser.run();
            labels();
        }

        @Override public void onStartTrackingTouch(SeekBar s) {}

        @Override public void onStopTrackingTouch(SeekBar s) {}
    }
}
