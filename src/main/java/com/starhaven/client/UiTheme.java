package com.starhaven.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Shared look of every Starhaven screen: a clean white instrument frame around deep-navy displays, teal for
 * information, orange for costs and warnings, green/red for go/no-go. Every screen uses these helpers.
 */
public final class UiTheme {

    public static final int FRAME = 0xFFE7ECEF;
    public static final int FRAME_SHADE = 0xFFB9C3CA;
    public static final int FRAME_DARK = 0xFF7B8891;
    public static final int DISPLAY = 0xFF10202F;
    public static final int DISPLAY_LIGHT = 0xFF17304A;
    public static final int DISPLAY_EDGE = 0xFF0A141E;
    public static final int TEAL = 0xFF2FC4B6;
    public static final int TEAL_DIM = 0xFF1E7F78;
    public static final int CYAN = 0xFF7FE6F2;
    public static final int ORANGE = 0xFFF2922E;
    public static final int GO = 0xFF6BD66B;
    public static final int NO_GO = 0xFFF0624F;
    public static final int TEXT = 0xFFE9F3F6;
    public static final int TEXT_DIM = 0xFF92A9B8;
    public static final int TEXT_DARK = 0xFF24323D;
    public static final int SELECTION = 0x662FC4B6;
    public static final int SLOT = 0xFF0C1823;

    private UiTheme() {}

    /** Stage 7 text rule for scrolling panels: only lines wholly inside this band are drawn (none cut by the clip). */
    private static int bandTop = Integer.MIN_VALUE, bandBottom = Integer.MAX_VALUE;

    public static void band(int top, int bottom) {
        bandTop = top;
        bandBottom = bottom;
    }

    public static void noBand() {
        bandTop = Integer.MIN_VALUE;
        bandBottom = Integer.MAX_VALUE;
    }

    /** Whether a text line at y is wholly inside the current band. */
    public static boolean lineVisible(int y) {
        return y >= bandTop && y + 9 <= bandBottom;
    }

    /** White frame with a soft bevel. */
    public static void frame(GuiGraphics g, int x, int y, int w, int h) {
        com.starhaven.client.ui.TextAudit.box(x, y, w, h);
        g.fill(x, y, x + w, y + h, FRAME_DARK);
        g.fill(x, y, x + w - 1, y + h - 1, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, FRAME);
        g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, FRAME_SHADE);
    }

    /** Recessed navy display. */
    /** {@code text} cut to {@code width} pixels, ending in an ellipsis when it had to be shortened. */
    public static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, width - font.width("…")).stripTrailing() + "…";
    }

    public static void display(GuiGraphics g, int x, int y, int w, int h) {
        com.starhaven.client.ui.TextAudit.box(x, y, w, h);
        g.fill(x, y, x + w, y + h, 0xFFFFFFFF);
        g.fill(x, y, x + w - 1, y + h - 1, DISPLAY_EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, DISPLAY);
    }

    /** Title bar: dark text on the frame with a teal underline. */
    public static void title(GuiGraphics g, Font font, int x, int y, int w, Component title) {
        g.drawString(font, title, x + 6, y + 5, TEXT_DARK, false);
        g.fill(x + 6, y + 15, x + w - 6, y + 16, TEAL);
    }

    /** Item slot background. */
    public static void slot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, FRAME_DARK);
        g.fill(x, y, x + 16, y + 16, SLOT);
    }

    /** Horizontal bar with a label inside. */
    public static void bar(GuiGraphics g, int x, int y, int w, int h, double fill, int color) {
        display(g, x, y, w, h);
        int fx = (int) Math.round((w - 2) * Math.max(0, Math.min(1, fill)));
        if (fx > 0) g.fill(x + 1, y + 1, x + 1 + fx, y + h - 1, color);
    }

    /** Wrapped paragraph; returns the y below it. */
    public static int paragraph(GuiGraphics g, Font font, Component text, int x, int y, int width, int color) {
        List<FormattedCharSequence> lines = font.split(text, width);
        for (FormattedCharSequence line : lines) {
            if (lineVisible(y)) g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    public static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.floor(Math.sqrt(r * r - dy * dy + 0.25));
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }
}
