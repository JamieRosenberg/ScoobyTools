package io.github.jamierosenberg.scoobytools;

import android.app.Activity;
import android.os.Bundle;
import android.widget.EditText;
import android.view.inputmethod.InputMethodManager;

/**
 * Invisible one-shot screen that opens Android's keyboard picker for the Keyboard tile.
 * Android only shows the picker for the app whose text field has focus, so this screen holds an
 * invisible, focused field (its keyboard stays hidden). Not exported; started only by the tile.
 */
public class KeyboardPickerActivity extends Activity {
    private boolean pickerShown;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        EditText field = new EditText(this);
        field.setAlpha(0f);
        field.setShowSoftInputOnFocus(false);
        setContentView(field);
        field.requestFocus();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) return;
        if (!pickerShown) {
            pickerShown = true;
            // let the input system register our focused field before asking for the picker
            getWindow().getDecorView().postDelayed(
                    () -> getSystemService(InputMethodManager.class).showInputMethodPicker(), 150);
        } else {
            finish(); // focus is back: the picker was closed
        }
    }
}
