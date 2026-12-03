package io.github.jamierosenberg.scoobytools;

import android.content.Context;
import android.content.SharedPreferences;

/** The user's slider steps, kept in private app storage. */
final class Prefs {
    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("steps", Context.MODE_PRIVATE);
    }

    static int[] widths(Context c) { return Steps.widthsOrDefault(sp(c).getString("w", null)); }

    static float[] fonts(Context c) { return Steps.fontsOrDefault(sp(c).getString("f", null)); }

    static void save(Context c, int[] widths, float[] fonts) {
        sp(c).edit().putString("w", Steps.join(widths)).putString("f", Steps.join(fonts)).apply();
    }
}
