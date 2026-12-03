package io.github.jamierosenberg.scoobytools;

import static org.junit.Assert.*;

import org.junit.Test;

public class StepsTest {
    private static final int W = 480;

    @Test public void dpiForDpRoundsToNearest() {
        assertEquals(208, Steps.dpiForDp(W, 369));
        assertEquals(220, Steps.dpiForDp(W, 349));
        assertEquals(213, Steps.dpiForDp(W, 360));
    }

    @Test public void dpForDpiPrefersExactStep() {
        assertEquals(360, Steps.dpForDpi(W, 213, Steps.DEFAULT_WIDTHS)); // plain rounding would give 361
        assertEquals(349, Steps.dpForDpi(W, 220, Steps.DEFAULT_WIDTHS));
        assertEquals(375, Steps.dpForDpi(W, 205, new int[] {349, 375}));
    }

    @Test public void dpForDpiOffListRounds() {
        assertEquals(356, Steps.dpForDpi(W, 216, Steps.DEFAULT_WIDTHS));
    }

    @Test public void widthLabelNamesDefaultsOnly() {
        assertEquals("369 dp · M", Steps.widthLabel(369));
        assertEquals("349 dp · L", Steps.widthLabel(349));
        assertEquals("356 dp", Steps.widthLabel(356));
    }

    @Test public void fontLabelNamesDefaultsOnly() {
        assertEquals("1.0 · M", Steps.fontLabel(1.0f));
        assertEquals("1.3 · XXL", Steps.fontLabel(1.3f));
        assertEquals("1.15", Steps.fontLabel(1.15f));
    }

    @Test public void nearestIndexPicksClosest() {
        assertEquals(2, Steps.nearestIndex(Steps.DEFAULT_WIDTHS, 356));
        assertEquals(0, Steps.nearestIndex(Steps.DEFAULT_FONTS, 1.0f));
        assertEquals(1, Steps.nearestIndex(Steps.DEFAULT_FONTS, 1.12f));
    }

    @Test public void parseWidthsSortsAndDedups() {
        assertArrayEquals(new int[] {320, 369, 426}, Steps.parseWidths("426, 320,369,369"));
    }

    @Test public void parseWidthsRejectsBadInput() {
        for (String bad : new String[] {"", "abc", "369", "200, 369", "369, 1400"}) {
            try {
                Steps.parseWidths(bad);
                fail("accepted: " + bad);
            } catch (IllegalArgumentException e) {
                assertFalse("empty message for " + bad, e.getMessage() == null || e.getMessage().isEmpty());
            }
        }
    }

    @Test public void parseWidthsAcceptsWidePhones() {
        assertArrayEquals(new int[] {369, 500, 1300}, Steps.parseWidths("1300, 500, 369"));
    }

    @Test public void parseFontsIgnoresBlanksAndChecksRange() {
        assertArrayEquals(new float[] {1.0f, 1.1f}, Steps.parseFonts("1.0,,1.1"), 0.001f);
        try {
            Steps.parseFonts("0.5, 1.0");
            fail("accepted 0.5");
        } catch (IllegalArgumentException expected) {
            assertNotNull(expected.getMessage());
        }
    }

    @Test public void orDefaultFallsBack() {
        assertArrayEquals(Steps.DEFAULT_WIDTHS, Steps.widthsOrDefault(null));
        assertArrayEquals(Steps.DEFAULT_WIDTHS, Steps.widthsOrDefault("junk"));
        assertArrayEquals(Steps.DEFAULT_FONTS, Steps.fontsOrDefault(null), 0.001f);
    }

    @Test public void joinFormats() {
        assertEquals("320, 349, 360, 369, 384, 400, 410, 426", Steps.join(Steps.DEFAULT_WIDTHS));
        assertEquals("1.0, 1.1, 1.2, 1.3", Steps.join(Steps.DEFAULT_FONTS));
    }
}
