package com.starhaven.client.sky.celestial;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Stage 6F: lightning inside a storm deck, drawn from a profile's {@link SkyProfile.Lightning} (Tempest). Flashes are
 * deterministic slots of game time (so all players see the same flash): each slot may hold one flash at a hashed moment
 * and azimuth with a lightning-like flicker (bright, dim, bright, fade). A flash lights a broad lobe of the dome around
 * its azimuth (additive, strongest low in the sky where the deck is), and the brightest part draws forked bolts from
 * the cloud base down to the horizon. No allocation per frame.
 */
public final class Lightning {

    private static final float DIST = 99f;

    private Lightning() {}

    private static long hash(long k, long salt) {
        long h = k * 0x9E3779B97F4A7C15L + salt * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    private static float unit(long h, int shift) {
        return ((h >>> shift) & 0xFFFF) / 65535f;
    }

    private static float slotLength(SkyProfile.Lightning l) {
        return 1200f / Math.max(0.5f, l.perMinute());
    }

    /** Flicker 0..1 of a flash {@code dt} ticks after it began. */
    static float flicker(float dt) {
        if (dt < 0) return 0;
        if (dt < 2) return 1;
        if (dt < 4) return 0.25f;
        if (dt < 6) return 0.85f;
        if (dt < 14) return 0.6f * (1 - (dt - 6) / 8f);
        return 0;
    }

    /** Brightness of the flash at this moment (0 = none) for a storm of the given strength. */
    public static float flash(SkyProfile.Lightning l, double ticks, float storm) {
        float len = slotLength(l);
        long slot = (long) Math.floor(ticks / len);
        long h = hash(slot, 977);
        if (unit(h, 0) > 0.25f + 0.7f * storm) return 0;          // a weak storm skips more slots
        float start = slot * len + unit(h, 16) * Math.max(1, len - 16);
        return flicker((float) (ticks - start)) * storm;
    }

    private static float azimuth(SkyProfile.Lightning l, double ticks) {
        long slot = (long) Math.floor(ticks / slotLength(l));
        return unit(hash(slot, 977), 32) * Mth.TWO_PI;
    }

    static void draw(SkyProfile.Lightning l, double ticks, float flash, Matrix4f view) {
        float az = azimuth(l, ticks);
        float[] c = l.color();
        CelestialRenderer.additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // the lit lobe of the deck: a band from the horizon up to ~45°, brightest toward the flash
        float[] el = {-4, 3, 10, 20, 32, 48, 70};
        int seg = 36;
        for (int r = 0; r < el.length - 1; r++) {
            for (int s = 0; s < seg; s++) {
                float a0 = s * Mth.TWO_PI / seg, a1 = (s + 1) * Mth.TWO_PI / seg;
                lobe(b, view, a0, el[r], az, c, flash * l.flash());
                lobe(b, view, a0, el[r + 1], az, c, flash * l.flash());
                lobe(b, view, a1, el[r + 1], az, c, flash * l.flash());
                lobe(b, view, a1, el[r], az, c, flash * l.flash());
            }
        }
        // forked bolts while the flash is bright
        if (flash > 0.5f && l.bolts() > 0) {
            long slot = (long) Math.floor(ticks / slotLength(l));
            for (int k = 0; k < l.bolts(); k++) {
                long h = hash(slot * 7 + k, 31);
                float a = az + (unit(h, 0) - 0.5f) * 0.6f;
                bolt(b, view, h, a, 26 + unit(h, 16) * 14, -1, c, Math.min(1, flash) * (k == 0 ? 1 : 0.7f), 0.55f);
            }
        }
        CelestialRenderer.draw(b);
        RenderSystem.defaultBlendFunc();
    }

    private static void lobe(BufferBuilder b, Matrix4f view, float a, float elDeg, float az, float[] c, float strength) {
        float elr = elDeg * Mth.DEG_TO_RAD;
        float x = Mth.sin(a) * Mth.cos(elr), y = Mth.sin(elr), z = -Mth.cos(a) * Mth.cos(elr);
        float toward = 0.5f + 0.5f * Mth.cos(a - az);
        float w = toward * toward * toward;
        float height = Mth.clamp(1 - Math.max(0, elDeg - 8) / 55f, 0, 1);
        float alpha = Mth.clamp(strength * (0.12f + 0.88f * w) * height, 0, 1);
        b.addVertex(view, x * DIST, y * DIST, z * DIST).setColor(c[0], c[1], c[2], alpha);
    }

    /** A jagged bolt from elevation {@code top} down to {@code bottom} along azimuth {@code a}, with one fork. */
    private static void bolt(BufferBuilder b, Matrix4f view, long h, float a, float top, float bottom, float[] c, float alpha, float width) {
        int steps = 9;
        float pa = a, pe = top;
        float forkAt = 3 + (h & 3);
        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps;
            float e = Mth.lerp(t, top, bottom);
            float na = a + (unit(hash(h, i), 0) - 0.5f) * 0.16f;
            segment(b, view, pa, pe, na, e, c, alpha, width * (1.15f - 0.5f * t));
            if (i == forkAt) {
                float fa = na, fe = e;
                for (int j = 1; j <= 3; j++) {
                    float ga = na + j * 0.025f * (((h >>> 9) & 1) == 0 ? 1 : -1) + (unit(hash(h, 40 + j), 0) - 0.5f) * 0.02f;
                    float ge = e - j * 3.2f;
                    segment(b, view, fa, fe, ga, ge, c, alpha * 0.6f, width * 0.5f);
                    fa = ga;
                    fe = ge;
                }
            }
            pa = na;
            pe = e;
        }
    }

    private static void segment(BufferBuilder b, Matrix4f view, float a0, float e0, float a1, float e1, float[] c, float alpha, float w) {
        float r0 = e0 * Mth.DEG_TO_RAD, r1 = e1 * Mth.DEG_TO_RAD;
        float x0 = Mth.sin(a0) * Mth.cos(r0) * DIST, y0 = Mth.sin(r0) * DIST, z0 = -Mth.cos(a0) * Mth.cos(r0) * DIST;
        float x1 = Mth.sin(a1) * Mth.cos(r1) * DIST, y1 = Mth.sin(r1) * DIST, z1 = -Mth.cos(a1) * Mth.cos(r1) * DIST;
        // widen sideways (horizontal, perpendicular to the azimuth)
        float sx = Mth.cos(a0) * w, sz = Mth.sin(a0) * w;
        float core = Math.min(1, alpha * 1.4f);
        b.addVertex(view, x0 - sx, y0, z0 - sz).setColor(c[0], c[1], c[2], core);
        b.addVertex(view, x1 - sx, y1, z1 - sz).setColor(c[0], c[1], c[2], core);
        b.addVertex(view, x1 + sx, y1, z1 + sz).setColor(1f, 1f, 1f, core);
        b.addVertex(view, x0 + sx, y0, z0 + sz).setColor(1f, 1f, 1f, core);
    }
}
