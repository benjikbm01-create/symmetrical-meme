package com.starhaven.client.ui;

import com.mojang.blaze3d.platform.NativeImage;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * The automated text check of docs/STAGE7_GUI.md ("text is never unreadable and never leaves its box"). While
 * {@link #enabled}, every text drawn on a screen is recorded with where it went, the box it belongs to, the scissor
 * around it and its colour: framework text ({@link Text}) names its own box; text drawn by older screens through
 * {@code GuiGraphics.drawString} is caught by a mixin and given the innermost panel/display box it starts in. After a
 * frame, {@link #analyse} compares the records with the rendered pixels and reports every overflow, clipped glyph,
 * overlap, text scaled below the vanilla size and colour pair below WCAG AA contrast. Off (the default) it costs one
 * boolean check per draw.
 */
public final class TextAudit {

    /** Switched on by the client test harness only. */
    public static volatile boolean enabled;
    /** Larger text: framework boxes are given in the screen's own pixels; this converts them to GUI pixels. */
    public static float boxScale = 1f;

    /** One text draw: GUI pixels after the pose transform. */
    public record Draw(String text, int x, int y, int w, int h, int colour, boolean shadow, @Nullable int[] box,
                       @Nullable int[] scissor, boolean framework, boolean truncated, boolean tooltip, float scale) {
        int[] ink() {
            return new int[]{x, y, x + w, y + h};
        }
    }

    public record Violation(String kind, String text, String detail) {
        @Override
        public String toString() {
            return kind + " \"" + text + "\" " + detail;
        }
    }

    private static final List<Draw> FRAME = new ArrayList<>();
    private static final List<int[]> BOXES = new ArrayList<>();
    private static final Deque<int[]> SCISSORS = new ArrayDeque<>();
    private static volatile List<Draw> lastDraws = List.of();
    private static volatile List<int[]> lastBoxes = List.of();
    private static int suppress;
    private static boolean inFramework;
    private static boolean inFrame;

    private TextAudit() {}

    // ------------------------------------------------------------------ recording (render thread)

    public static void beginFrame() {
        if (!enabled) return;
        FRAME.clear();
        BOXES.clear();
        SCISSORS.clear();
        suppress = 0;
        inFrame = true;
    }

    public static void endFrame() {
        if (!enabled || !inFrame) return;
        inFrame = false;
        lastDraws = List.copyOf(FRAME);
        lastBoxes = List.copyOf(BOXES);
    }

    public static List<Draw> lastDraws() {
        return lastDraws;
    }

    public static List<int[]> lastBoxes() {
        return lastBoxes;
    }

    /** A panel or display that text inside it must stay within (UiTheme frames, framework frames). */
    public static void box(int x, int y, int w, int h) {
        if (!enabled || !inFrame) return;
        float s = boxScale;
        BOXES.add(new int[]{lo(x * s), lo(y * s), hi((x + w) * s), hi((y + h) * s)});
    }

    /** A box drawn under a pose (HUD elements moved or scaled by the HUD editor). */
    public static void box(int x, int y, int w, int h, Matrix4f pose) {
        if (!enabled || !inFrame) return;
        BOXES.add(transform(new int[]{x, y, x + w, y + h}, pose));
    }

    private static int[] transform(int[] b, Matrix4f pose) {
        Vector4f a = pose.transform(new Vector4f(b[0], b[1], 0, 1)), c = pose.transform(new Vector4f(b[2], b[3], 0, 1));
        return new int[]{lo(a.x), lo(a.y), hi(c.x), hi(c.y)};
    }

    // boxes and ink both cover every GUI pixel they touch (a scaled pose puts edges on half pixels)
    private static int lo(float v) {
        return (int) Math.floor(v + 1e-3f);
    }

    private static int hi(float v) {
        return (int) Math.ceil(v - 1e-3f);
    }

    public static void pushScissor(int x0, int y0, int x1, int y1, Matrix4f pose) {
        if (!enabled || !inFrame) return;
        int[] t = transform(new int[]{x0, y0, x1, y1}, pose);
        pushScissor(t[0], t[1], t[2], t[3]);
    }

    public static void pushScissor(int x0, int y0, int x1, int y1) {
        if (!enabled || !inFrame) return;
        int[] top = SCISSORS.peek();
        int[] r = top == null ? new int[]{x0, y0, x1, y1}
            : new int[]{Math.max(x0, top[0]), Math.max(y0, top[1]), Math.min(x1, top[2]), Math.min(y1, top[3])};
        SCISSORS.push(r);
    }

    public static void popScissor() {
        if (enabled && inFrame && !SCISSORS.isEmpty()) SCISSORS.pop();
    }

    public static void suppress(boolean on) {
        if (enabled) suppress += on ? 1 : -1;
    }

    public static void framework(boolean on) {
        inFramework = on;
    }

    /** From the GuiGraphics mixin: text drawn by a screen that does not use the framework. */
    public static void legacy(String text, int width, int x, int y, int colour, boolean shadow, Matrix4f pose) {
        if (!enabled || !inFrame || inFramework || suppress > 0 || text.isBlank()) return;
        record(text, width, x, y, colour, shadow, pose, null, false, false, false);
    }

    /** From {@link Text}: a line of framework text and the box it was fitted to. */
    public static void fitted(String text, int width, int x, int y, int colour, boolean shadow, Matrix4f pose, int[] box,
                              boolean truncated, boolean tooltip) {
        if (!enabled || !inFrame || suppress > 0 || text.isBlank()) return;
        record(text, width, x, y, colour, shadow, pose, box == null ? null : transform(box, pose), true, truncated, tooltip);
    }

    private static void record(String text, int width, int x, int y, int colour, boolean shadow, Matrix4f pose, @Nullable int[] box,
                               boolean framework, boolean truncated, boolean tooltip) {
        Vector4f a = pose.transform(new Vector4f(x, y, 0, 1));
        float scale = pose.m00();
        // the glyph cells' corners through the pose: start rounded down, end rounded up (never smaller than drawn)
        int ix = lo(a.x), iy = lo(a.y);
        int inkW = Math.max(1, hi(a.x + (width - 1 + (shadow ? 1 : 0)) * scale) - ix);
        int inkH = Math.max(1, hi(a.y + (8 + (shadow ? 1 : 0)) * scale) - iy);
        int[] sc = SCISSORS.peek();
        if ((colour & 0xFC000000) == 0) colour |= 0xFF000000;   // the font draws alpha-less colours opaque
        FRAME.add(new Draw(text, ix, iy, inkW, inkH, colour, shadow, box, sc == null ? null : sc.clone(),
            framework, truncated, tooltip, scale));
    }

    // ------------------------------------------------------------------ analysis

    /**
     * Checks one recorded frame against its pixels ({@code image} is the window framebuffer, {@code guiScale} pixels
     * per GUI pixel). Rules: inside the box, not cut by a scissor, no overlap with other text, never scaled below 1,
     * contrast at least 4.5:1 against what is actually behind the glyphs.
     */
    public static List<Violation> analyse(List<Draw> draws, List<int[]> boxes, @Nullable NativeImage image, int guiScale,
                                          int screenW, int screenH) {
        List<Violation> out = new ArrayList<>();
        List<Draw> visible = new ArrayList<>();
        for (Draw d : draws) {
            int[] ink = d.ink();
            if (d.scissor() != null) {
                int[] s = d.scissor();
                boolean outside = ink[2] <= s[0] || ink[0] >= s[2] || ink[3] <= s[1] || ink[1] >= s[3];
                if (outside) continue;   // scrolled out of view: not drawn at all
                boolean inside = ink[0] >= s[0] && ink[2] <= s[2] && ink[1] >= s[1] && ink[3] <= s[3];
                if (!inside) out.add(new Violation("CLIPPED", d.text(), "glyphs cut by a clip area " + Arrays.toString(s) + " at " + where(d)));
            }
            visible.add(d);
            int[] box = d.box() != null ? d.box() : innermost(boxes, d.x() + 1, d.y() + 4);
            if (box == null) box = new int[]{0, 0, screenW, screenH};
            if (ink[0] < box[0] || ink[1] < box[1] || ink[2] > box[2] || ink[3] > box[3]) {
                out.add(new Violation("OVERFLOW", d.text(), "ink " + Arrays.toString(ink) + " outside its box " + Arrays.toString(box)));
            }
            if (d.scale() < 0.999f) out.add(new Violation("SMALL", d.text(), "drawn at " + d.scale() + "x the vanilla font size"));
            if (d.truncated() && !d.tooltip()) out.add(new Violation("CUT_NO_TOOLTIP", d.text(), "shortened with no tooltip"));
        }
        for (int i = 0; i < visible.size(); i++) {
            Draw a = visible.get(i);
            for (int j = i + 1; j < visible.size(); j++) {
                Draw b = visible.get(j);
                if (a.x() == b.x() && a.y() == b.y() && a.text().equals(b.text())) continue;   // the same text drawn twice
                // glyph cells without their 1 px shadow, so text lines on a 9 px pitch do not count as touching
                int ax1 = a.x() + Math.max(1, a.w() - (a.shadow() ? 1 : 0)), ay1 = a.y() + Math.max(1, a.h() - (a.shadow() ? 1 : 0));
                int bx1 = b.x() + Math.max(1, b.w() - (b.shadow() ? 1 : 0)), by1 = b.y() + Math.max(1, b.h() - (b.shadow() ? 1 : 0));
                if (a.x() < bx1 && b.x() < ax1 && a.y() < by1 && b.y() < ay1) {
                    out.add(new Violation("OVERLAP", a.text(), "overlaps \"" + b.text() + "\" at " + where(a) + " / " + where(b)));
                }
            }
        }
        if (image != null) {
            for (Draw d : visible) {
                double c = measuredContrast(d, image, guiScale);
                if (c >= 0 && c < 4.5) out.add(new Violation("CONTRAST", d.text(), String.format("%.2f:1 (colour %06X) at %s", c, d.colour() & 0xFFFFFF, where(d))));
            }
        }
        return out;
    }

    private static String where(Draw d) {
        return d.x() + "," + d.y();
    }

    @Nullable
    private static int[] innermost(List<int[]> boxes, int px, int py) {
        int[] best = null;
        long bestArea = Long.MAX_VALUE;
        for (int[] b : boxes) {
            if (px < b[0] || px >= b[2] || py < b[1] || py >= b[3]) continue;
            long area = (long) (b[2] - b[0]) * (b[3] - b[1]);
            if (area < bestArea) {
                bestArea = area;
                best = b;
            }
        }
        return best;
    }

    /**
     * Contrast between the text colour and the median luminance of the pixels behind it (everything in the glyph cells
     * that is neither the text colour nor its shadow). -1 when the text cannot be found in the image (covered).
     */
    public static double measuredContrast(Draw d, NativeImage image, int s) {
        int text = 0xFFFFFF & d.colour();
        int alpha = (d.colour() >>> 24) & 0xFF;
        int shadowC = ((text >> 16 & 0xFF) / 4) << 16 | ((text >> 8 & 0xFF) / 4) << 8 | (text & 0xFF) / 4;
        int x0 = Math.max(0, d.x() * s), y0 = Math.max(0, d.y() * s);
        int x1 = Math.min(image.getWidth(), (d.x() + d.w()) * s), y1 = Math.min(image.getHeight(), (d.y() + 8 * Math.max(1, Math.round(d.scale()))) * s);
        if (x1 <= x0 || y1 <= y0) return -1;
        List<Double> bg = new ArrayList<>();
        List<Double> shadowLike = new ArrayList<>();
        int textHits = 0;
        int[] bgSamples = new int[]{0, 0, 0};
        int sampleCount = 0;
        for (int py = y0; py < y1; py++) {
            for (int px = x0; px < x1; px++) {
                int abgr = image.getPixelRGBA(px, py);
                int rgb = (abgr & 0xFF) << 16 | (abgr >> 8 & 0xFF) << 8 | (abgr >> 16 & 0xFF);
                if (close(rgb, text, 40)) {
                    textHits++;
                    continue;
                }
                if (d.shadow() && close(rgb, shadowC, 20)) {
                    shadowLike.add(UiColors.luminance(rgb));
                    continue;
                }
                bg.add(UiColors.luminance(rgb));
                if (sampleCount < 1_000_000) {
                    bgSamples[0] += rgb >> 16 & 0xFF;
                    bgSamples[1] += rgb >> 8 & 0xFF;
                    bgSamples[2] += rgb & 0xFF;
                    sampleCount++;
                }
            }
        }
        // a fill the colour of the shadow (a hovered row): measure against it, the worst case, rather than call it empty
        if (bg.isEmpty() && textHits > 0) bg = shadowLike;
        if (bg.isEmpty()) return 1.0;   // every pixel is within a hair of the text colour: unreadable
        bg.sort(Double::compare);
        double lb = bg.get(bg.size() / 2);
        int effective = text;
        if (alpha < 0xFF && sampleCount > 0) {
            int avg = (bgSamples[0] / sampleCount) << 16 | (bgSamples[1] / sampleCount) << 8 | bgSamples[2] / sampleCount;
            effective = UiColors.blend(alpha << 24 | text, 0xFF000000 | avg) & 0xFFFFFF;
        } else if (textHits == 0) {
            return -1;   // drawn over, or not drawn at all
        }
        double lt = UiColors.luminance(effective);
        return (Math.max(lt, lb) + 0.05) / (Math.min(lt, lb) + 0.05);
    }

    private static boolean close(int a, int b, int tol) {
        return Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF)) <= tol && Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF)) <= tol
            && Math.abs((a & 0xFF) - (b & 0xFF)) <= tol;
    }
}
