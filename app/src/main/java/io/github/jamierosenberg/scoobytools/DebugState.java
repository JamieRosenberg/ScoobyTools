package io.github.jamierosenberg.scoobytools;

/** The four USB / Wi-Fi debugging combinations, in tile cycle order (each step flips one switch). */
enum DebugState {
    OFF(false, false), USB(true, false), BOTH(true, true), WIFI(false, true);

    private final boolean usb, wifi;

    DebugState(boolean usb, boolean wifi) {
        this.usb = usb;
        this.wifi = wifi;
    }

    static DebugState of(boolean usb, boolean wifi) {
        for (DebugState s : values()) if (s.usb == usb && s.wifi == wifi) return s;
        throw new AssertionError();
    }

    DebugState next() { return values()[(ordinal() + 1) % values().length]; }

    boolean usb() { return usb; }

    boolean wifi() { return wifi; }
}
