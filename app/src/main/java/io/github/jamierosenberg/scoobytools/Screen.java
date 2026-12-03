package io.github.jamierosenberg.scoobytools;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Rect;
import android.os.Process;
import android.provider.Settings;
import android.view.WindowManager;
import java.util.Arrays;
import org.lsposed.hiddenapibypass.HiddenApiBypass;

/** Display density (hidden IWindowManager, needs WRITE_SECURE_SETTINGS) and font scale. */
final class Screen {
    private static final int DISPLAY = 0;
    private static Object wm;    // IWindowManager binder proxy
    private static Class<?> iwm; // the interface; methods must be looked up here, not on the proxy class

    private Screen() {}

    static int widthPx(Context c) {
        Rect b = c.getSystemService(WindowManager.class).getMaximumWindowMetrics().getBounds();
        return Math.min(b.width(), b.height());
    }

    static int factoryDpi() { return (int) call("getInitialDisplayDensity", DISPLAY); }

    static int currentDpi() { return (int) call("getBaseDisplayDensity", DISPLAY); }

    static boolean overridden() { return currentDpi() != factoryDpi(); }

    static void setDpi(int dpi) { call("setForcedDisplayDensityForUser", DISPLAY, dpi, myUser()); }

    static void clear() { call("clearForcedDisplayDensityForUser", DISPLAY, myUser()); }

    static float font(ContentResolver r) {
        return Settings.System.getFloat(r, Settings.System.FONT_SCALE, 1f);
    }

    static void setFont(ContentResolver r, float f) {
        Settings.System.putFloat(r, Settings.System.FONT_SCALE, f);
    }

    // Own user id, not USER_CURRENT (-2): the window manager rejects other users without
    // INTERACT_ACROSS_USERS (seen on a Jelly Star, Android 16). 100000 = uids per Android user.
    private static int myUser() { return Process.myUid() / 100000; }

    private static synchronized void init() {
        if (wm != null) return;
        try {
            // Android blocks these for targetSdk > 26 apps (max-target-o), so exempt just these two classes
            HiddenApiBypass.addHiddenApiExemptions("Landroid/view/IWindowManager;", "Landroid/view/WindowManagerGlobal;");
            iwm = Class.forName("android.view.IWindowManager");
            wm = Class.forName("android.view.WindowManagerGlobal").getMethod("getWindowManagerService").invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            // LinkageError: the bypass library itself fails to load (e.g. after an OTA) — show it, don't crash
            throw new IllegalStateException("Can't reach the window manager: " + e, e);
        }
    }

    /** Calls an IWindowManager method whose parameters are all ints. */
    private static Object call(String name, Object... args) {
        init();
        Class<?>[] types = new Class<?>[args.length];
        Arrays.fill(types, int.class);
        try {
            return iwm.getMethod(name, types).invoke(wm, args);
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new IllegalStateException("Window manager refused: " + cause, cause);
        }
    }
}
