package com.starhaven.client.hud;

import com.starhaven.client.ui.TextAudit;
import com.starhaven.client.ui.UiColors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Drawing for the Stage 7 HUD: every element is a dark plate with a thin light rim and a coloured accent edge, its text
 * white or tinted at AA contrast on the plate (no text on the bare world), icons beside words, gauges with their number
 * written. Text is wrapped to the plate (never cut) and recorded for the text check with its box.
 */
public final class HudDraw {

    /** Plate colour: dark enough that every text tone reaches 4.5:1 over any world behind it. */
    public static final int PLATE = 0xE6101C28, RIM = 0x80E9F3F6;
    public static final int TEXT = 0xFFE9F3F6, DIM = 0xFFA8BCC8, ACCENT = 0xFF7FE6F2;
    public static final int LINE = 10;

    private HudDraw() {}

    public static int good() {
        return UiColors.Tone.GOOD.on(UiColors.Surface.DARK);
    }

    public static int warn() {
        return UiColors.Tone.WARN.on(UiColors.Surface.DARK);
    }

    public static int bad() {
        return UiColors.Tone.BAD.on(UiColors.Surface.DARK);
    }

    public static int text() {
        return UiColors.highContrast() ? 0xFFFFFFFF : TEXT;
    }

    public static int dim() {
        return UiColors.highContrast() ? 0xFFDCE6EC : DIM;
    }

    public static int accent() {
        return UiColors.Tone.ACCENT.on(UiColors.Surface.DARK);
    }

    /** The plate (with its accent edge on the left); recorded as the text check's box. */
    public static void plate(GuiGraphics g, int x, int y, int w, int h, int accent) {
        int plate = UiColors.highContrast() ? 0xF8000000 : PLATE;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, RIM);
        g.fill(x, y, x + w, y + h, plate);
        g.fill(x, y, x + 2, y + h, accent);
        TextAudit.box(x, y, w, h, g.pose().last().pose());
    }

    /** One line of text in a box of width {@code w} (it must fit: callers size their plates from {@link #width}). */
    public static void line(GuiGraphics g, Font font, Component text, int x, int y, int w, int colour) {
        draw(g, font, text.getVisualOrderText(), x, y, w, colour);
    }

    private static void draw(GuiGraphics g, Font font, FormattedCharSequence seq, int x, int y, int w, int colour) {
        TextAudit.framework(true);
        try {
            g.drawString(font, seq, x, y + 1, colour, false);
            TextAudit.fitted(com.starhaven.client.ui.Text.plain(seq), font.width(seq), x, y + 1, colour, false, g.pose().last().pose(),
                new int[]{x, y, x + Math.max(w, font.width(seq)), y + LINE}, false, false);
        } finally {
            TextAudit.framework(false);
        }
    }

    /** Wrapped text; returns the height used. */
    public static int para(GuiGraphics g, Font font, Component text, int x, int y, int w, int colour) {
        List<FormattedCharSequence> lines = font.split(text, Math.max(1, w));
        for (int i = 0; i < lines.size(); i++) draw(g, font, lines.get(i), x, y + i * LINE, w, colour);
        return lines.size() * LINE;
    }

    public static int lines(Font font, Component text, int w) {
        return font.split(text, Math.max(1, w)).size();
    }

    public static int width(Font font, Component text) {
        return font.width(text);
    }

    public static void icon(GuiGraphics g, String icon, int x, int y, int colour) {
        com.starhaven.client.ui.Ui.icon(g, icon, x, y, colour);
    }

    /** A gauge: dark track, fill, a lit top edge. */
    public static void bar(GuiGraphics g, int x, int y, int w, int h, double fill, int colour) {
        g.fill(x, y, x + w, y + h, 0xFF050A10);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF14222E);
        int fw = (int) Math.round((w - 2) * Mth.clamp(fill, 0, 1));
        if (fw > 0) {
            g.fill(x + 1, y + 1, x + 1 + fw, y + h - 1, colour);
            if (h > 3) g.fill(x + 1, y + 1, x + 1 + fw, y + 2, UiColors.mix(colour, 0xFFFFFFFF, 0.3f));
        }
    }
}
