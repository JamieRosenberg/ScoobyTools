package io.github.jamierosenberg.scoobytools;

import static org.junit.Assert.*;

import org.junit.Test;

public class DebugStateTest {
    @Test public void cycleFlipsOneSwitchPerStep() {
        assertEquals(DebugState.USB, DebugState.OFF.next());
        assertEquals(DebugState.BOTH, DebugState.USB.next());
        assertEquals(DebugState.WIFI, DebugState.BOTH.next());
        assertEquals(DebugState.OFF, DebugState.WIFI.next());
    }

    @Test public void ofMapsSwitches() {
        assertEquals(DebugState.WIFI, DebugState.of(false, true));
        assertEquals(DebugState.OFF, DebugState.of(false, false));
        assertTrue(DebugState.BOTH.usb() && DebugState.BOTH.wifi());
        assertFalse(DebugState.USB.wifi());
    }
}
