package com.starhaven.client.screen;

import com.starhaven.client.settings.ClientSettings;
import com.starhaven.client.ui.Dial;
import com.starhaven.client.ui.UiColors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * The pictures in the middle of the Stage 7 machine screens: what the machine does, drawn in flat pixel art and
 * animated while it works (a drill bit turning into rock, an arc between electrodes, bubbles of oxygen out of an oven,
 * a dish sending rings...). Sized from the box the layout gives them, never larger than they look good. With "reduced
 * motion" on they stand still in their working pose, and the arc furnace's arc does not flicker.
 */
public final class MachinePictures {

    private static final int METAL = 0xFF7B8891, METAL_LT = 0xFFB9C3CA, METAL_DK = 0xFF46505A, GLASS = 0xFF28597A, GLASS_IN = 0xFF183E5C;
    private static final int ROCK = 0xFF5A4E46, ROCK_LT = 0xFF7A6A5E, ROCK_DK = 0xFF3A322C;

    private MachinePictures() {}

    /** {@code t}: animation time in ticks (frozen when not running or with reduced motion). */
    public static void paint(MachineSpecs.Picture p, GuiGraphics g, int x, int y, int w, int h, float t, boolean running, double progress) {
        // big boxes: the same pixel art at a whole-number scale (crisp), instead of a small picture in a large display
        int k = Math.max(1, Math.min(w / 110, h / 64));
        if (k > 1) {
            int dw = w / k, dh = h / k;
            g.pose().pushPose();
            g.pose().translate(x + (w - dw * k) / 2f, y + (h - dh * k) / 2f, 0);
            g.pose().scale(k, k, 1);
            paintAt(p, g, 0, 0, dw, dh, t, running, progress);
            g.pose().popPose();
            return;
        }
        paintAt(p, g, x, y, w, h, t, running, progress);
    }

    private static void paintAt(MachineSpecs.Picture p, GuiGraphics g, int x, int y, int w, int h, float t, boolean running, double progress) {
        int ph = Math.min(h, 72), pw = Math.min(w, Math.max(48, ph * 2));
        int px = x + (w - pw) / 2, py = y + (h - ph) / 2;
        if (pw < 24 || ph < 18) return;
        if (!running || ClientSettings.reducedMotion()) t = running ? 7 : 0;
        switch (p) {
            case DRILL -> drill(g, px, py, pw, ph, t, running);
            case ARC -> arc(g, px, py, pw, ph, t, running);
            case OVEN -> oven(g, px, py, pw, ph, t, running);
            case PUMP -> pump(g, px, py, pw, ph, t, running, progress);
            case CHEMISTRY -> chemistry(g, px, py, pw, ph, t, running);
            case FUEL_CELL -> fuelCell(g, px, py, pw, ph, t, running);
            case COOLER -> cooler(g, px, py, pw, ph, t, running);
            case COLLECTOR -> collector(g, px, py, pw, ph, t, running);
            case CRYSTAL -> crystal(g, px, py, pw, ph, t, running, progress);
            case LAB -> lab(g, px, py, pw, ph, t, running);
            case DISH -> dish(g, px, py, pw, ph, t, running);
            case SCANNER -> scanner(g, px, py, pw, ph, t, running);
            case CHART -> chart(g, px, py, pw, ph, t, running, progress);
        }
    }

    // ------------------------------------------------------------------ primitives

    static void rect(GuiGraphics g, int x, int y, int w, int h, int c) {
        if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, c);
    }

    static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            int px = x0 + (x1 - x0) * i / Math.max(1, steps), py = y0 + (y1 - y0) * i / Math.max(1, steps);
            g.fill(px, py, px + 1, py + 1, c);
        }
    }

    static void ring(GuiGraphics g, int cx, int cy, int r, int c) {
        for (int a = 0; a < 360; a += Math.max(2, 40 / Math.max(1, r))) {
            double rad = Math.toRadians(a);
            int px = cx + (int) Math.round(Math.cos(rad) * r), py = cy + (int) Math.round(Math.sin(rad) * r);
            g.fill(px, py, px + 1, py + 1, c);
        }
    }

    private static void tank(GuiGraphics g, int x, int y, int w, int h) {
        rect(g, x, y, w, h, GLASS);
        rect(g, x + 1, y + 1, w - 2, h - 2, GLASS_IN);
        rect(g, x + 2, y + 2, 1, h - 4, 0xFF6EAAC8);
    }

    private static void ground(GuiGraphics g, int x, int y, int w, int h) {
        rect(g, x, y, w, h, ROCK);
        for (int i = 0; i < w; i += 7) rect(g, x + i, y + (i * 13 % 5), 3, 2, ROCK_LT);
        for (int i = 3; i < w; i += 9) rect(g, x + i, y + h - 3 - (i * 7 % 4), 4, 2, ROCK_DK);
    }

    // ------------------------------------------------------------------ pictures

    private static void drill(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int gy = y + h * 3 / 5;
        ground(g, x, gy, w, y + h - gy);
        int cx = x + w / 2;
        rect(g, cx - 14, y + 2, 28, 10, METAL);
        rect(g, cx - 13, y + 3, 26, 2, METAL_LT);
        rect(g, cx - 2, y + 12, 4, gy - y - 8, METAL_DK);
        int depth = Math.min(y + h - 2, gy + 4 + (on ? (int) (Math.sin(t * 0.3) * 2 + 2) : 0));
        for (int k = 0; k < 6; k++) {
            int bw = 7 - k;
            rect(g, cx - bw, depth + k * 2 - 6, bw * 2, 2, (k + (int) (t * 0.8)) % 2 == 0 ? METAL_LT : METAL);
        }
        if (on) {
            for (int i = 0; i < 6; i++) {
                float a = (t * 0.5f + i * 1.7f) % 6;
                int dx = (i % 2 == 0 ? -1 : 1) * (int) (4 + a * 3), dy = (int) (-a * 2 + a * a * 0.35f);
                rect(g, cx + dx, gy - 2 + dy, 2, 2, ROCK_LT);
            }
        }
        rect(g, cx + 10, y + 5, 3, 3, on ? UiColors.good() : METAL_DK);
    }

    private static void arc(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int cx = x + w / 2, base = y + h - 4;
        rect(g, cx - 22, base - 14, 44, 14, METAL_DK);
        rect(g, cx - 20, base - 12, 40, 10, on ? 0xFFB0441C : 0xFF3A2A24);
        if (on) rect(g, cx - 18, base - 11, 36, 3, 0xFFF2B04A);
        int ex = 10;
        rect(g, cx - ex - 2, y + 2, 4, base - 16 - y, METAL);
        rect(g, cx + ex - 2, y + 2, 4, base - 16 - y, METAL);
        rect(g, cx - ex - 2, y + 2, 4, 2, UiColors.ORANGE);
        rect(g, cx + ex - 2, y + 2, 4, 2, UiColors.CYAN);
        if (on) {
            boolean reduced = ClientSettings.reducedMotion();
            int tip = base - 17;
            boolean lit = reduced || ((int) (t * 1.3f)) % 5 != 0;
            if (lit) {
                int seed = reduced ? 3 : (int) (t * 2.0f);
                int px = cx - ex, py = tip;
                for (int i = 1; i <= 6; i++) {
                    int nx = cx - ex + 2 * ex * i / 6, ny = tip - 3 + ((seed * 7 + i * 13) % 7) - (i == 6 ? 0 : 0);
                    if (i == 6) ny = tip;
                    line(g, px, py, nx, ny, reduced ? 0xFFBFE8FF : 0xFFE8F8FF);
                    line(g, px, py + 1, nx, ny + 1, 0xFF7FB8F2);
                    px = nx;
                    py = ny;
                }
            }
        }
    }

    private static void oven(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int bx = x + w / 2 - 22, by = y + h - 30;
        rect(g, bx, by, 44, 28, METAL);
        rect(g, bx + 3, by + 3, 38, 18, 0xFF2A2420);
        rect(g, bx + 5, by + 13, 34, 7, 0xFF8A7A6A);
        for (int i = 0; i < 5; i++) rect(g, bx + 6 + i * 7, by + 21 + 2, 4, 2, on ? 0xFFF26A2E : METAL_DK);
        // oxygen leaves through a pipe at the top
        rect(g, bx + 30, y + 2, 4, by - y - 2, METAL_LT);
        rect(g, bx + 30, y + 2, 14, 4, METAL_LT);
        if (on) {
            for (int i = 0; i < 4; i++) {
                float a = (t * 0.6f + i * 6) % 24;
                int ry = by + 18 - (int) a;
                if (ry > by + 3) rect(g, bx + 8 + (i * 9) % 26, ry, 2, 2, 0xFFC8F0FF);
            }
            float a = (t * 0.6f) % 10;
            rect(g, bx + 44 + (int) a, y + 3, 2, 2, 0xFFC8F0FF);
        }
    }

    private static void pump(GuiGraphics g, int x, int y, int w, int h, float t, boolean on, double progress) {
        int gy = y + h * 2 / 3;
        ground(g, x, gy, w, y + h - gy);
        rect(g, x + 4, gy + 4, w / 2 - 8, (y + h - gy) - 6, 0xFF4F7FA8);   // the source below (ice / liquid)
        int cx = x + w / 2;
        rect(g, cx - 2, y + 8, 4, gy + 6 - (y + 8), METAL_LT);
        rect(g, cx - 10, y + 2, 20, 8, METAL);
        int tx = cx + 12, tw = Math.min(22, x + w - tx - 2), th = gy - y - 6;
        if (tw > 6) {
            tank(g, tx, y + 4, tw, th);
            double level = on ? 0.3 + 0.6 * ((t * 0.02) % 1) : Mth.clamp(progress, 0.15, 1);
            int ly = y + 4 + th - 1 - (int) ((th - 3) * level);
            rect(g, tx + 1, ly, tw - 2, y + 4 + th - 1 - ly, 0xFF24729A);
            rect(g, cx + 2, y + 4, tx - cx - 2, 3, METAL_LT);
        }
        if (on) {
            for (int i = 0; i < 3; i++) {
                int dy = (int) ((t * 1.2f + i * 8) % (gy - y - 4));
                rect(g, cx - 1, gy - dy, 2, 2, 0xFF8FD3FF);
            }
        }
    }

    private static void chemistry(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int cx = x + w / 2;
        // the intake fan (Mars air) on the left, the reaction vessel, a fuel canister forming on the right
        int fx = x + 14, fy = y + h / 2, r = Math.min(12, h / 3);
        Dial.disc(g, fx, fy, r, METAL_DK);
        Dial.disc(g, fx, fy, r - 2, 0xFF0E2638);
        double turn = t * 0.35;
        for (int b = 0; b < 3; b++) {
            double a = turn + b * Math.PI * 2 / 3;
            line(g, fx, fy, fx + (int) Math.round(Math.cos(a) * (r - 3)), fy + (int) Math.round(Math.sin(a) * (r - 3)), 0xFF8FC8E0);
        }
        tank(g, cx - 10, y + 4, 20, h - 8);
        rect(g, cx - 9, y + h / 2, 18, h / 2 - 5, 0xFF8A5A2A);
        if (on) for (int i = 0; i < 6; i++) {
            int by = y + h - 6 - (int) ((t * 0.9f + i * 5) % (h / 2 - 4));
            rect(g, cx - 7 + (i * 5) % 14, by, 2, 1, 0xFFF2C53D);
        }
        rect(g, fx + r, fy - 1, cx - 10 - fx - r, 3, METAL_LT);
        int ox = cx + 16;
        rect(g, cx + 10, fy - 1, 6, 3, METAL_LT);
        rect(g, ox, fy - 9, 12, 18, 0xFFC0402A);
        rect(g, ox + 2, fy - 7, 3, 14, 0xFFE87A5A);
        rect(g, ox + 3, fy - 12, 6, 3, METAL);
    }

    private static void fuelCell(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int cx = x + w / 2, cy = y + h / 2;
        for (int i = 0; i < 6; i++) {
            rect(g, cx - 18 + i * 6, cy - 14, 4, 28, i % 2 == 0 ? METAL_LT : METAL);
            if (on) rect(g, cx - 18 + i * 6, cy - 14 + (int) ((t * 0.7f + i * 4) % 26), 4, 2, 0xFF8FD3FF);
        }
        rect(g, cx - 20, cy + 14, 40, 4, METAL_DK);
        // the bolt it makes
        int bx = cx + 26, by = cy - 8;
        int c = on ? UiColors.ORANGE : METAL_DK;
        String[] bolt = {"..##", ".##.", "####", ".##.", "##..", "#..."};
        for (int r = 0; r < bolt.length; r++) for (int k = 0; k < 4; k++) if (bolt[r].charAt(k) == '#') rect(g, bx + k * 2, by + r * 3, 2, 3, c);
    }

    private static void cooler(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int cx = x + w / 2, cy = y + h / 2;
        tank(g, cx - 18, y + 4, 36, h - 8);
        for (int i = 0; i < 4; i++) {
            int ry = y + 10 + i * ((h - 18) / 4);
            rect(g, cx - 15, ry, 30, 2, on ? 0xFF9FE8FF : METAL);
        }
        // a snowflake, turning slowly while it cools
        int r = Math.min(9, h / 5);
        double a0 = on ? t * 0.05 : 0;
        for (int k = 0; k < 6; k++) {
            double a = a0 + k * Math.PI / 3;
            line(g, cx, cy, cx + (int) Math.round(Math.cos(a) * r), cy + (int) Math.round(Math.sin(a) * r), 0xFFE8F8FF);
        }
        // thermometer
        int tx = cx + 24;
        rect(g, tx, y + 6, 4, h - 14, METAL_DK);
        int fill = on ? (int) ((h - 16) * (0.15 + 0.1 * Math.sin(t * 0.1))) : h - 18;
        rect(g, tx + 1, y + h - 9 - fill, 2, fill, on ? 0xFF6FC8FF : 0xFFC0402A);
        Dial.disc(g, tx + 2, y + h - 7, 3, on ? 0xFF6FC8FF : 0xFFC0402A);
    }

    private static void collector(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int cx = x + w / 2;
        for (int r = 0; r < 10; r++) {
            int half = 26 - r * 2;
            rect(g, cx - half, y + 4 + r * 2, half * 2, 2, r % 3 == 0 ? METAL_LT : METAL);
        }
        rect(g, cx - 5, y + 24, 10, h - 30, METAL_DK);
        rect(g, cx - 12, y + h - 8, 24, 6, METAL);
        if (on) for (int i = 0; i < 10; i++) {
            float a = (t * 0.7f + i * 3.3f) % 20;
            int side = i % 2 == 0 ? -1 : 1;
            int px = cx + side * (int) (30 - a * 1.3f), py = y + 2 + (int) (a * 1.1f);
            rect(g, px, py, 2, 2, i % 3 == 0 ? 0xFFF2C53D : 0xFFE09AD8);
        }
    }

    private static void crystal(GuiGraphics g, int x, int y, int w, int h, float t, boolean on, double progress) {
        int cx = x + w / 2, base = y + h - 6;
        tank(g, cx - 20, y + 2, 40, h - 6);
        rect(g, cx - 14, base - 2, 28, 4, METAL);
        double size = on ? Mth.clamp(progress, 0.15, 1) : 0.6;
        int ch = (int) ((h - 16) * size), cw = Math.max(3, ch / 3);
        for (int r = 0; r < ch; r++) {
            int half = r < cw ? r : Math.max(1, cw - (r - cw) / 3);
            rect(g, cx - half, base - 2 - ch + r, half * 2, 1, r % 3 == 0 ? 0xFFE6D8FF : 0xFFB89CF2);
        }
        if (on && (int) (t / 6) % 3 == 0) rect(g, cx - 1, base - 2 - ch - 2, 2, 2, 0xFFFFFFFF);
        // no gravity: motes floating
        for (int i = 0; i < 5; i++) {
            int my = y + 6 + (int) ((t * 0.15f + i * 9) % (h - 16));
            rect(g, cx - 16 + i * 7, my, 1, 1, 0xFF9FC8E8);
        }
    }

    private static void lab(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int cx = x + w / 2, base = y + h - 4;
        rect(g, cx - 26, base - 4, 52, 4, METAL);
        // the sample under a scanning beam
        rect(g, cx - 8, base - 12, 16, 8, 0xFF9AA4AE);
        rect(g, cx - 6, base - 10, 12, 4, 0xFFC8D2DA);
        rect(g, cx - 3, y + 4, 6, base - 20 - y, METAL_DK);
        rect(g, cx - 10, y + 2, 20, 6, METAL);
        if (on) {
            int sy = base - 13 + (int) (Math.sin(t * 0.25) * 4);
            rect(g, cx - 10, sy, 20, 1, 0xFF7FE6F2);
        }
        // a readout screen with a growing graph
        int sx = cx + 14, sw = Math.min(24, x + w - sx - 2), sh = 18;
        if (sw > 8) {
            rect(g, sx, y + 6, sw, sh, 0xFF0A141E);
            for (int i = 0; i < sw - 2; i++) {
                int v = (int) (Math.abs(Math.sin((i + t * (on ? 0.5 : 0)) * 0.5)) * (sh - 6));
                rect(g, sx + 1 + i, y + 6 + sh - 2 - v, 1, 1, UiColors.good());
            }
        }
    }

    private static void dish(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int cx = x + w / 3, cy = y + h / 2;
        int r = Math.min(16, h / 3);
        for (int k = -r; k <= r; k++) {
            int dx = (int) (Math.sqrt(Math.max(0, r * r - k * k)) * 0.45);
            rect(g, cx - dx - 2, cy + k, dx + 2, 1, k % 3 == 0 ? METAL_LT : METAL);
        }
        rect(g, cx - 2, cy + r - 2, 4, y + h - (cy + r - 2) - 2, METAL_DK);
        rect(g, cx - 10, y + h - 4, 20, 3, METAL);
        line(g, cx, cy, cx + 10, cy, METAL_LT);
        rect(g, cx + 10, cy - 1, 3, 3, UiColors.ORANGE);
        if (on) {
            for (int i = 0; i < 3; i++) {
                float a = (t * 0.6f + i * 8) % 24;
                int rr = (int) (4 + a * 1.2f);
                for (int k = -rr / 2; k <= rr / 2; k++) {
                    int px = cx + 14 + (int) Math.sqrt(Math.max(0, rr * rr - k * k)), py = cy + k;
                    if (px < x + w - 2) rect(g, px, py, 1, 1, 0xFF7FE6F2);
                }
            }
        }
    }

    private static void scanner(GuiGraphics g, int x, int y, int w, int h, float t, boolean on) {
        int cx = x + w / 2, r = Math.min(h - 18, w / 3);
        int cy = y + h + r - 22;
        // the world below: a curved horizon
        for (int dy = 0; dy < 22; dy++) {
            int yy = y + h - 22 + dy;
            int half = (int) Math.sqrt(Math.max(0, r * r - (cy - yy) * (cy - yy)));
            rect(g, cx - half, yy, half * 2, 1, dy < 2 ? 0xFF6FA8D8 : 0xFF2E5A3E);
        }
        rect(g, cx - 8, y + 4, 16, 6, METAL);
        rect(g, cx - 3, y + 10, 6, 3, METAL_DK);
        if (on) {
            int sweep = (int) ((t * 1.5f) % 60) - 30;
            line(g, cx, y + 13, cx + sweep, y + h - 20, 0xFF7FE6F2);
            line(g, cx + 1, y + 13, cx + sweep + 1, y + h - 20, 0xFF4FA8B8);
        }
        for (int i = 0; i < 4; i++) rect(g, cx - 20 + i * 13, y + h - 12 + (i % 2) * 4, 2, 2, UiColors.ORANGE);
    }

    private static void chart(GuiGraphics g, int x, int y, int w, int h, float t, boolean on, double progress) {
        rect(g, x, y, w, h, 0xFF08111A);
        for (int i = 0; i < 18; i++) rect(g, x + (i * 37) % w, y + (i * 23) % h, 1, 1, 0xFF8FA8C0);
        int ax = x + 8, ay = y + h - 10, bx = x + w - 10, by = y + 8;
        Dial.disc(g, ax, ay, 3, 0xFFF2E08A);
        Dial.disc(g, bx, by, 3, 0xFF9FD8FF);
        double p = Mth.clamp(progress, 0, 1);
        int steps = 24;
        for (int i = 0; i <= steps; i++) {
            double f = i / (double) steps;
            int px = (int) (ax + (bx - ax) * f), py = (int) (ay + (by - ay) * f + Math.sin(f * Math.PI) * -10);
            int c = f <= p ? UiColors.ORANGE : 0xFF2A3A4A;
            rect(g, px, py, 2, 2, c);
        }
        if (on && (int) (t / 5) % 2 == 0) {
            double f = p;
            int px = (int) (ax + (bx - ax) * f), py = (int) (ay + (by - ay) * f + Math.sin(f * Math.PI) * -10);
            rect(g, px - 1, py - 1, 4, 4, 0xFFFFFFFF);
        }
    }
}
