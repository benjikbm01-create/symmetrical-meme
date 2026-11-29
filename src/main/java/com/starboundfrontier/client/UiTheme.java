package com.starboundfrontier.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Shared look for Starbound Frontier interfaces: dark instrument panels, a steel bezel, cyan for information, amber
 * for warnings/costs, green/red for go/no-go. Every screen uses these helpers so the UI stays cohesive.
 */
public final class UiTheme {

    public static final int BACKDROP = 0xD0080C12;
    public static final int PANEL = 0xFF121B25;
    public static final int PANEL_LIGHT = 0xFF1A2733;
    public static final int INSET = 0xFF0B1118;
    public static final int BEZEL_LIGHT = 0xFF5B7388;
    public static final int BEZEL_DARK = 0xFF26323E;
    public static final int GRID = 0x2235C3E0;
    public static final int ACCENT = 0xFF4FD1E8;
    public static final int ACCENT_DIM = 0xFF2A7F91;
    public static final int AMBER = 0xFFF2B33D;
    public static final int GO = 0xFF6BD66B;
    public static final int NO_GO = 0xFFE05A4F;
    public static final int TEXT = 0xFFE6EEF2;
    public static final int TEXT_DIM = 0xFF8FA3B0;
    public static final int TEXT_MUTED = 0xFF5A6B78;
    public static final int SELECTION = 0x553FC1D9;

    private UiTheme() {}

    /** Raised instrument panel with a two-tone bevel. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, BEZEL_DARK);
        g.fill(x, y, x + w - 1, y + h - 1, BEZEL_LIGHT);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
    }

    /** Recessed display area (screens, gauges). */
    public static void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, BEZEL_LIGHT);
        g.fill(x, y, x + w - 1, y + h - 1, 0xFF05080C);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, INSET);
    }

    /** Header strip with a cyan underline. */
    public static void header(GuiGraphics g, Font font, int x, int y, int w, Component title) {
        g.fill(x, y, x + w, y + 12, PANEL_LIGHT);
        g.fill(x, y + 12, x + w, y + 13, ACCENT_DIM);
        g.drawString(font, title, x + 4, y + 2, ACCENT, false);
    }

    /** Horizontal gauge with an optional marker region (e.g. the fuel a journey will burn). */
    public static void gauge(GuiGraphics g, int x, int y, int w, int h, double fill, double markFrom, double markTo, int fillColor, int markColor) {
        inset(g, x, y, w, h);
        int inner = w - 2;
        int fx = (int) Math.round(inner * clamp(fill));
        g.fill(x + 1, y + 1, x + 1 + fx, y + h - 1, fillColor);
        if (markTo > markFrom) {
            int a = (int) Math.round(inner * clamp(markFrom));
            int b = (int) Math.round(inner * clamp(markTo));
            g.fill(x + 1 + a, y + 1, x + 1 + Math.max(a + 1, b), y + h - 1, markColor);
        }
        for (int i = 1; i < 10; i++) {
            int tx = x + 1 + inner * i / 10;
            g.fill(tx, y + h - 3, tx + 1, y + h - 1, 0x66000000);
        }
    }

    /** Filled disc drawn as horizontal spans (used for planets on the system map). */
    public static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.floor(Math.sqrt(r * r - dy * dy + 0.25));
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    public static void ring(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int deg = 0; deg < 360; deg += 6) {
            double a = Math.toRadians(deg);
            int px = cx + (int) Math.round(Math.cos(a) * r);
            int py = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }

    public static int shade(int rgb, double factor) {
        int r = (int) Math.min(255, ((rgb >> 16) & 0xFF) * factor);
        int gg = (int) Math.min(255, ((rgb >> 8) & 0xFF) * factor);
        int b = (int) Math.min(255, (rgb & 0xFF) * factor);
        return 0xFF000000 | (r << 16) | (gg << 8) | b;
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}
