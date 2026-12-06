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
        //            light       title       dark        | high contrast: light, title, dark | colour-blind: light, dark
        NORMAL(0xFF24323D, 0xFF24323D, 0xFFE9F3F6, 0xFF05090C, 0xFF05090C, 0xFFFFFFFF, 0xFF24323D, 0xFFE9F3F6),
        DIM(0xFF4A5863, 0xFF34414B, 0xFF92A9B8, 0xFF1B252D, 0xFF10181E, 0xFFDCE6EC, 0xFF4A5863, 0xFF92A9B8),
        ACCENT(0xFF146C66, 0xFF24323D, 0xFF7FE6F2, 0xFF06403C, 0xFF05090C, 0xFFC4F8FF, 0xFF146C66, 0xFF7FE6F2),
        GOOD(0xFF2B6E2F, 0xFF24323D, 0xFF6BD66B, 0xFF0D3F10, 0xFF05090C, 0xFFB6F5B6, 0xFF0B5A8C, 0xFF8CCBF0),
        WARN(0xFF8F4B00, 0xFF24323D, 0xFFF2922E, 0xFF4F2800, 0xFF05090C, 0xFFFFCC8A, 0xFF7A4A00, 0xFFF5C15A),
        BAD(0xFFA8251C, 0xFF24323D, 0xFFFF7B6B, 0xFF6E0E08, 0xFF05090C, 0xFFFFB9B0, 0xFF9C2A00, 0xFFFF9C70),
        TITLE(0xFF24323D, 0xFF24323D, 0xFFFFFFFF, 0xFF05090C, 0xFF05090C, 0xFFFFFFFF, 0xFF24323D, 0xFFFFFFFF);

        private final int light, title, dark, hcLight, hcTitle, hcDark, cbLight, cbDark;

        Tone(int light, int title, int dark, int hcLight, int hcTitle, int hcDark, int cbLight, int cbDark) {
            this.light = light;
            this.title = title;
            this.dark = dark;
            this.hcLight = hcLight;
            this.hcTitle = hcTitle;
            this.hcDark = hcDark;
            this.cbLight = cbLight;
            this.cbDark = cbDark;
        }

        public int on(Surface s) {
            if (highContrast()) {
                return switch (s) {
                    case LIGHT -> hcLight;
                    case TITLE -> hcTitle;
                    case DARK -> hcDark;
                };
            }
            boolean cb = colourBlind();
            return switch (s) {
                case LIGHT -> cb ? cbLight : light;
                case TITLE -> title;
                case DARK -> cb ? cbDark : dark;
            };
        }

        /** The accent fill that goes with this tone (bars, icons, chips). */
        public int fill() {
            return switch (this) {
                case GOOD -> good();
                case WARN -> warn();
                case BAD -> bad();
                case ACCENT -> TEAL;
                case DIM -> 0xFF92A9B8;
                default -> 0xFFE9F3F6;
            };
        }
    }

    // ------------------------------------------------------------------ accessibility modes (client settings)

    public static boolean highContrast() {
        return com.starhaven.client.settings.ClientSettings.highContrast();
    }

    public static boolean colourBlind() {
        return com.starhaven.client.settings.ClientSettings.colourBlind();
    }

    /** "OK / done / running" fill: green, or sky blue in the colour-blind-safe palette (Okabe–Ito). */
    public static int good() {
        return colourBlind() ? 0xFF56B4E9 : GO;
    }

    /** "Missing / low" fill: orange (also in the colour-blind-safe palette, a yellower orange). */
    public static int warn() {
        return colourBlind() ? 0xFFE69F00 : ORANGE;
    }

    /** "Failed / no" fill: red, or vermilion in the colour-blind-safe palette. */
    public static int bad() {
        return colourBlind() ? 0xFFD55E00 : NO_GO;
    }

    /**
     * A colour chosen elsewhere (the server sends line colours, a planet has its own) made readable on a surface: mixed
     * toward white (dark surface) or black (light surface) until it reaches 4.5:1 (7:1 in high contrast).
     */
    public static int readable(int colour, Surface s) {
        int c = 0xFF000000 | colour;
        if (colourBlind()) c = remapForColourBlind(c);
        double need = highContrast() ? 7.0 : 4.6;
        int towards = s == Surface.DARK ? 0xFFFFFFFF : 0xFF000000;
        for (int i = 0; i < 20 && contrast(c, s.background) < need; i++) c = mix(c, towards, 0.12f);
        return c;
    }

    /** Server/legacy greens and reds mapped onto the colour-blind-safe blue and vermilion (same lightness order). */
    private static int remapForColourBlind(int c) {
        int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
        if (g > r + 40 && g > b + 20) return 0xFF000000 | (b << 16) | (Math.min(255, (r + g) / 2 + 30) << 8) | Math.min(255, g + 40);   // green -> blue
        if (r > g + 70 && r > b + 50) return 0xFF000000 | (Math.min(255, r + 10) << 16) | (Math.min(255, g + 40) << 8) | (b / 2);    // red -> vermilion
        return c;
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
