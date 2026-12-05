package com.starhaven.client.ui;

/**
 * Stage 7 house palette (the approved mockups, docs/STAGE7_GUI.md). Text colours come in pairs, one for the light
 * plating and one for the dark displays, each at least WCAG AA (4.5:1) against its surface; {@link #contrast} computes
 * the ratio so tests can prove it.
 */
public final class UiColors {

    // surfaces
    public static final int PANEL = 0xFFE7ECEF;
    public static final int PANEL_HI = 0xFFFAFCFD;
    public static final int PANEL_SH = 0xFFB9C3CA;
    public static final int PANEL_DK = 0xFF7B8891;
    public static final int DISPLAY = 0xFF10202F;
    public static final int DISPLAY_LT = 0xFF17304A;
    public static final int DISPLAY_EDGE = 0xFF080F18;
    public static final int SCAN = 0xFF0D1B28;

    // accents (fills, bars, icons)
    public static final int TEAL = 0xFF2FC4B6;
    public static final int TEAL_DK = 0xFF1E7F78;
    public static final int CYAN = 0xFF7FE6F2;
    public static final int ORANGE = 0xFFF2922E;
    public static final int GO = 0xFF6BD66B;
    public static final int NO_GO = 0xFFF0624F;
    public static final int WATER = 0xFF4FA8E0;
    public static final int BAR_EMPTY = 0xFF0C1620;

    /** The surface a text sits on: it picks the readable variant of each tone. */
    public enum Surface {
        LIGHT(PANEL), TITLE(PANEL_SH), DARK(DISPLAY);

        public final int background;

        Surface(int background) {
            this.background = background;
        }
    }

    /** What a text means; its colour follows from the tone and the surface. Never colour alone: pair it with an icon or a word. */
    public enum Tone {
        //            light       title       dark
        NORMAL(0xFF24323D, 0xFF24323D, 0xFFE9F3F6),
        DIM(0xFF4A5863, 0xFF34414B, 0xFF92A9B8),
        ACCENT(0xFF146C66, 0xFF24323D, 0xFF7FE6F2),
        GOOD(0xFF2B6E2F, 0xFF24323D, 0xFF6BD66B),
        WARN(0xFF8F4B00, 0xFF24323D, 0xFFF2922E),
        BAD(0xFFA8251C, 0xFF24323D, 0xFFFF7B6B),
        TITLE(0xFF24323D, 0xFF24323D, 0xFFFFFFFF);

        private final int light, title, dark;

        Tone(int light, int title, int dark) {
            this.light = light;
            this.title = title;
            this.dark = dark;
        }

        public int on(Surface s) {
            return switch (s) {
                case LIGHT -> light;
                case TITLE -> title;
                case DARK -> dark;
            };
        }

        /** The accent fill that goes with this tone (bars, icons, chips). */
        public int fill() {
            return switch (this) {
                case GOOD -> GO;
                case WARN -> ORANGE;
                case BAD -> NO_GO;
                case ACCENT -> TEAL;
                case DIM -> 0xFF92A9B8;
                default -> 0xFFE9F3F6;
            };
        }
    }

    private UiColors() {}

    /** WCAG relative luminance of an RGB colour. */
    public static double luminance(int rgb) {
        double r = channel((rgb >> 16) & 0xFF), g = channel((rgb >> 8) & 0xFF), b = channel(rgb & 0xFF);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double channel(int v) {
        double c = v / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    /** WCAG contrast ratio between two colours (1..21). */
    public static double contrast(int a, int b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /** a over b with a's alpha. */
    public static int blend(int a, int b) {
        int alpha = (a >>> 24) & 0xFF;
        if (alpha == 0xFF) return a;
        float t = alpha / 255f;
        int r = (int) (((a >> 16) & 0xFF) * t + ((b >> 16) & 0xFF) * (1 - t));
        int g = (int) (((a >> 8) & 0xFF) * t + ((b >> 8) & 0xFF) * (1 - t));
        int bl = (int) ((a & 0xFF) * t + (b & 0xFF) * (1 - t));
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** {@code c} mixed towards {@code d} by {@code t} (0 = c). */
    public static int mix(int c, int d, float t) {
        int r = (int) (((c >> 16) & 0xFF) * (1 - t) + ((d >> 16) & 0xFF) * t);
        int g = (int) (((c >> 8) & 0xFF) * (1 - t) + ((d >> 8) & 0xFF) * t);
        int b = (int) ((c & 0xFF) * (1 - t) + (d & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
