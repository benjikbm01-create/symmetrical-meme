package com.starhaven.client.screen;

import com.starhaven.client.settings.ClientSettings;
import com.starhaven.client.ui.Dial;
import com.starhaven.client.ui.UiColors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Side views of the craft for their Stage 7 screens: a spacecraft with its fuel tank filled to the fuel level and its
 * hull plates tinted by condition, a rover / exosuit / submersible with its battery and headlights, an Odyssey-class
 * ship outline for the vessel consoles, and the docking pad seen from the side. Flat pixel art, sized from the box.
 */
public final class CraftPictures {

    private static final int HULL = 0xFFDCE4EA, HULL_DK = 0xFF9AA8B4, EDGE = 0xFF3A4652, GLASS = 0xFF5BC8F5;

    private CraftPictures() {}

    private static void rect(GuiGraphics g, int x, int y, int w, int h, int c) {
        if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, c);
    }

    /** A shuttle on its legs: nose cone, cabin window, the fuel tank showing {@code fuel} (0..1), hull by condition. */
    public static void ship(GuiGraphics g, int x, int y, int w, int h, double fuel, double condition) {
        int sw = Math.min(w, h * 2), sh = Math.min(h, sw / 2);
        x += (w - sw) / 2;
        y += (h - sh) / 2;
        if (sw < 30) return;
        int bodyY = y + sh / 5, bodyH = sh * 3 / 5, noseW = sw / 5;
        int hull = condition < 0.4 ? UiColors.mix(HULL, UiColors.warn(), 0.35f) : HULL;
        rect(g, x + noseW, bodyY, sw - noseW - sw / 10, bodyH, EDGE);
        rect(g, x + noseW + 1, bodyY + 1, sw - noseW - sw / 10 - 2, bodyH - 2, hull);
        for (int i = 0; i < noseW; i++) {
            int half = bodyH / 2 * i / Math.max(1, noseW);
            rect(g, x + i, bodyY + bodyH / 2 - half, 1, Math.max(1, half * 2), i == 0 ? EDGE : hull);
        }
        rect(g, x + noseW, bodyY + 3, Math.max(4, sw / 10), Math.max(3, bodyH / 3), GLASS);
        // the engine bell
        int ex = x + sw - sw / 10;
        rect(g, ex, bodyY + bodyH / 4, sw / 10, bodyH / 2, HULL_DK);
        // the fuel tank, filled to the level
        int tx = x + noseW + sw / 6, tw = sw / 3, ty = bodyY + bodyH / 3, th = bodyH / 2;
        rect(g, tx, ty, tw, th, EDGE);
        rect(g, tx + 1, ty + 1, tw - 2, th - 2, 0xFF0C1620);
        int fw = (int) Math.round((tw - 2) * Mth.clamp(fuel, 0, 1));
        rect(g, tx + 1, ty + 1, fw, th - 2, UiColors.ORANGE);
        // legs
        rect(g, x + noseW + 4, bodyY + bodyH, 2, sh / 5, EDGE);
        rect(g, x + sw - sw / 4, bodyY + bodyH, 2, sh / 5, EDGE);
        rect(g, x + noseW, y + sh - 2, sw - noseW - sw / 10, 2, 0xFF5A6470);
    }

    /** 0 = rover, 1 = exosuit, 2 = submersible; {@code battery} 0..1; headlight beams when {@code lights}. */
    public static void vehicle(GuiGraphics g, int x, int y, int w, int h, int kind, double battery, boolean lights, float t) {
        int sw = Math.min(w, h * 2), sh = Math.min(h, sw / 2);
        x += (w - sw) / 2;
        y += (h - sh) / 2;
        if (sw < 30) return;
        int cx = x + sw / 2;
        switch (kind) {
            case 1 -> {   // exosuit: a walker with a cab
                int cabW = sw / 3, cabH = sh / 2, cabX = cx - cabW / 2, cabY = y + 2;
                rect(g, cabX, cabY, cabW, cabH, EDGE);
                rect(g, cabX + 1, cabY + 1, cabW - 2, cabH - 2, HULL);
                rect(g, cabX + cabW / 4, cabY + 3, cabW / 2, cabH / 3, GLASS);
                int legY = cabY + cabH;
                float stride = ClientSettings.reducedMotion() ? 0 : (float) Math.sin(t * 0.2) * 3;
                rect(g, cabX + 2 + (int) stride, legY, 4, y + sh - legY - 2, HULL_DK);
                rect(g, cabX + cabW - 6 - (int) stride, legY, 4, y + sh - legY - 2, HULL_DK);
                rect(g, cabX - 2 + (int) stride, y + sh - 3, 9, 3, EDGE);
                rect(g, cabX + cabW - 8 - (int) stride, y + sh - 3, 9, 3, EDGE);
                battery(g, cabX + cabW + 4, cabY + 2, 6, cabH - 4, battery);
                if (lights) beam(g, cabX + cabW / 4, cabY + cabH / 3, x + 2, false);
            }
            case 2 -> {   // submersible: a bubble on a hull, a propeller
                int hy = y + sh / 3, hh = sh / 2;
                rect(g, x + 6, hy, sw - 16, hh, EDGE);
                rect(g, x + 7, hy + 1, sw - 18, hh - 2, 0xFFF2C53D);
                Dial.disc(g, x + 14, hy + hh / 2, Math.max(4, hh / 2), GLASS);
                rect(g, x + sw - 10, hy + hh / 2 - 6, 3, 12, EDGE);
                battery(g, cx, hy + 3, sw / 4, 5, battery, true);
                if (lights) beam(g, x + 6, hy + hh / 2, x - 30, false);
            }
            default -> {  // rover: a cab on six wheels
                int by = y + sh / 4, bh = sh / 2;
                rect(g, x + 4, by, sw - 8, bh, EDGE);
                rect(g, x + 5, by + 1, sw - 10, bh - 2, HULL);
                rect(g, x + 8, by + 3, sw / 4, bh / 2, GLASS);
                for (int i = 0; i < 3; i++) Dial.disc(g, x + 12 + i * (sw - 24) / 2, by + bh + 2, Math.max(3, sh / 8), EDGE);
                battery(g, x + sw / 2, by + 4, sw / 3, 5, battery, true);
                if (lights) beam(g, x + 4, by + bh / 3, x - 30, false);
            }
        }
    }

    private static void battery(GuiGraphics g, int x, int y, int w, int h, double f) {
        rect(g, x, y, w, h, EDGE);
        rect(g, x + 1, y + 1, w - 2, h - 2, 0xFF0C1620);
        int fh = (int) Math.round((h - 2) * Mth.clamp(f, 0, 1));
        rect(g, x + 1, y + h - 1 - fh, w - 2, fh, f < 0.1 ? UiColors.bad() : 0xFF5BC8F5);
    }

    private static void battery(GuiGraphics g, int x, int y, int w, int h, double f, boolean horizontal) {
        rect(g, x, y, w, h, EDGE);
        rect(g, x + 1, y + 1, w - 2, h - 2, 0xFF0C1620);
        int fw = (int) Math.round((w - 2) * Mth.clamp(f, 0, 1));
        rect(g, x + 1, y + 1, fw, h - 2, f < 0.1 ? UiColors.bad() : 0xFF5BC8F5);
    }

    private static void beam(GuiGraphics g, int x, int y, int toX, boolean right) {
        for (int i = 0; i < Math.abs(x - toX); i++) {
            int half = i / 4;
            int px = right ? x + i : x - i;
            g.fill(px, y - half, px + 1, y + half + 1, 0x40FFF1C8);
        }
    }

    /** The docking pad from the side: the pad, the port's arm, and a ship on it when one is docked. */
    public static void pad(GuiGraphics g, int x, int y, int w, int h, boolean docked, double shipFuel, double shipHull, boolean charging, float t) {
        int padY = y + h - 8;
        rect(g, x + 4, padY, w - 8, 4, EDGE);
        rect(g, x + 5, padY + 1, w - 10, 2, 0xFFB9C3CA);
        for (int i = 8; i < w - 8; i += 10) rect(g, x + i, padY + 1, 4, 1, 0xFFF2C53D);
        rect(g, x + 6, y + 4, 4, padY - y - 4, 0xFF5A6470);
        rect(g, x + 6, y + 4, 18, 3, 0xFF5A6470);
        if (docked) {
            ship(g, x + 22, y + 2, w - 30, padY - y - 2, shipFuel, shipHull);
            if (charging && ((int) (t / 8) % 2 == 0 || ClientSettings.reducedMotion())) rect(g, x + 22, y + 6, 3, 3, UiColors.good());
        }
    }
}
