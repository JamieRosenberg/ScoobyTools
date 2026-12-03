package io.github.jamierosenberg.scoobytools;

import java.util.Arrays;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Slider steps, their size names, and dp <-> dpi conversion. Pure Java, unit-tested.
 * "dp" here is the smallest-width value Developer options shows; fewer dp = bigger UI.
 */
final class Steps {
    static final int[] DEFAULT_WIDTHS = {320, 349, 360, 369, 384, 400, 410, 426};
    static final float[] DEFAULT_FONTS = {1.0f, 1.1f, 1.2f, 1.3f};
    // T-shirt names for how big things look; L is the Jelly Star's factory 349 dp.
    private static final String[] WIDTH_NAMES = {"XL", "L", "M+", "M", "S+", "S", "XS", "XXS"};
    private static final String[] FONT_NAMES = {"M", "L", "XL", "XXL"};

    private Steps() {}

    static int[] parseWidths(String csv) {
        TreeSet<Integer> out = new TreeSet<>();
        for (String part : parts(csv)) {
            int v;
            try {
                v = Integer.parseInt(part);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Not a whole number: " + part);
            }
            // 240 dp is already huge on a small phone; 1300 dp covers tablets.
            if (v < 240 || v > 1300) throw new IllegalArgumentException("Width must be 240–1300 dp: " + v);
            out.add(v);
        }
        if (out.size() < 2) throw new IllegalArgumentException("Give at least two different widths");
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    static float[] parseFonts(String csv) {
        TreeSet<Integer> hundredths = new TreeSet<>();
        for (String part : parts(csv)) {
            float v;
            try {
                v = Float.parseFloat(part);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Not a number: " + part);
            }
            if (!(v >= 0.85f && v <= 2.0f)) throw new IllegalArgumentException("Font must be 0.85–2.0: " + part);
            hundredths.add(Math.round(v * 100));
        }
        if (hundredths.size() < 2) throw new IllegalArgumentException("Give at least two different font sizes");
        float[] out = new float[hundredths.size()];
        int i = 0;
        for (int h : hundredths) out[i++] = h / 100f;
        return out;
    }

    static int[] widthsOrDefault(String csvOrNull) {
        try {
            return parseWidths(csvOrNull);
        } catch (IllegalArgumentException e) {
            return DEFAULT_WIDTHS;
        }
    }

    static float[] fontsOrDefault(String csvOrNull) {
        try {
            return parseFonts(csvOrNull);
        } catch (IllegalArgumentException e) {
            return DEFAULT_FONTS;
        }
    }

    static String join(int[] v) {
        StringBuilder sb = new StringBuilder();
        for (int x : v) sb.append(sb.length() == 0 ? "" : ", ").append(x);
        return sb.toString();
    }

    static String join(float[] v) {
        StringBuilder sb = new StringBuilder();
        for (float x : v) sb.append(sb.length() == 0 ? "" : ", ").append(font(x));
        return sb.toString();
    }

    static String widthLabel(int dp) {
        for (int i = 0; i < DEFAULT_WIDTHS.length; i++)
            if (DEFAULT_WIDTHS[i] == dp) return dp + " dp · " + WIDTH_NAMES[i];
        return dp + " dp";
    }

    static String fontLabel(float f) {
        for (int i = 0; i < DEFAULT_FONTS.length; i++)
            if (Math.round(DEFAULT_FONTS[i] * 100) == Math.round(f * 100)) return font(f) + " · " + FONT_NAMES[i];
        return font(f);
    }

    static int nearestIndex(int[] steps, int v) {
        int best = 0;
        for (int i = 1; i < steps.length; i++) if (Math.abs(steps[i] - v) < Math.abs(steps[best] - v)) best = i;
        return best;
    }

    static int nearestIndex(float[] steps, float v) {
        int best = 0;
        for (int i = 1; i < steps.length; i++) if (Math.abs(steps[i] - v) < Math.abs(steps[best] - v)) best = i;
        return best;
    }

    static int dpiForDp(int widthPx, int dp) { return Math.round(widthPx * 160f / dp); }

    /** A step that maps to exactly this dpi wins, so 360 dp (213 dpi) doesn't read back as 361. */
    static int dpForDpi(int widthPx, int dpi, int[] steps) {
        for (int s : steps) if (dpiForDp(widthPx, s) == dpi) return s;
        return Math.round(widthPx * 160f / dpi);
    }

    private static String[] parts(String csv) {
        if (csv == null) throw new IllegalArgumentException("Nothing entered");
        return Arrays.stream(csv.split(",")).map(String::trim).filter(p -> !p.isEmpty()).toArray(String[]::new);
    }

    /** "1.0", "1.1", "1.15": at least one decimal, at most two. */
    private static String font(float f) {
        int h = Math.round(f * 100);
        return h % 10 == 0 ? String.format(Locale.ROOT, "%.1f", h / 100f) : String.format(Locale.ROOT, "%.2f", h / 100f);
    }
}
