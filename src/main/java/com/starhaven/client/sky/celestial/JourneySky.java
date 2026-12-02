package com.starhaven.client.sky.celestial;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Stage 6: the sky of a timed journey. Over the deep-space background of the transit sky, the place left recedes
 * behind the ship and the destination approaches ahead, following the journey's progress ({@link JourneyView}):
 * <ul>
 *   <li>Sizes change in log space with {@code progress^recede}: the place left shrinks quickly at first and the
 *       destination swells mostly near the end, as real recession and approach do. A body smaller than
 *       {@code point_size} becomes a point of light in its colour; between stars it fades into the starfield.</li>
 *   <li>Each place looks as it does in the other skies: an orbit uses the body below it in its own sky (texture,
 *       clouds, city lights, atmosphere, rings, spin); a surface uses the body of that name wherever another sky shows
 *       it (preferring a sky where it is the body below). Explicit looks in the journey block come first; then a
 *       {@code px_<body>} texture; then a cratered disc in the planet's colour. New worlds work without code.</li>
 *   <li>Kinds: a surface and its own orbit (one body below grows or shrinks), a hop within a planet's system (both
 *       bodies stay visible), between the Sun's planets (the Sun stays put while the planets swap), between stars
 *       (the origin star shrinks into the starfield behind, the destination star grows from a point ahead, and stars
 *       stream past the ship).</li>
 *   <li>At the start the place left hangs where its own sky shows it and drifts behind; at the end the destination
 *       settles where its own sky will show it (so the windows of a vessel do not jump when it arrives).</li>
 * </ul>
 * Nothing here allocates per frame: the looks are cached per place (rebuilt on resource reload) and all vectors are
 * reused.
 */
final class JourneySky {

    private static final float DIST = 100f;
    private static final ResourceLocation DISC = SkyProfile.tex("moon_surface");

    enum Kind { SAME_BODY, SYSTEM, PLANET, STAR }

    /** How a place looks from a ship near it. */
    private static final class Look {
        SkyProfile.Body body;
        String bodyName;
        /** Angular size from just off the place (its own sky's body below, or surface/orbit size). */
        float near;
        /** Where its own sky shows the body (azimuth relative to the heading, elevation). */
        float placeAz, placeEl;
        /** The sun seen from there in space (null: the transit sky's). */
        @Nullable SkyProfile.Sun sun;
        float[] point;
    }

    private static final Map<String, Look> LOOKS = new HashMap<>();
    private static int generation = -1;

    // ---- this frame (set by prepare, used by draw)
    private static Kind kind = Kind.PLANET;
    @Nullable private static Look origin;
    private static Look destination;
    private static float t, originSize, destSize, streakStrength;
    private static final Vector3f originDir = new Vector3f(), destDir = new Vector3f(), sunDir = new Vector3f(),
        originStar = new Vector3f(), destStar = new Vector3f(), va = new Vector3f(), vb = new Vector3f(),
        fwd = new Vector3f(), side = new Vector3f(), radial = new Vector3f(), across = new Vector3f();
    private static final float[] colA = new float[3], colB = new float[3];

    // ---- streaks: fixed random parameters
    private static final int MAX_STREAKS = 1024;
    private static final float[] PHI = new float[MAX_STREAKS], U0 = new float[MAX_STREAKS], SPEED = new float[MAX_STREAKS],
        BRIGHT = new float[MAX_STREAKS];

    static {
        RandomSource r = RandomSource.create(0x5EEDL);
        for (int i = 0; i < MAX_STREAKS; i++) {
            PHI[i] = r.nextFloat() * Mth.TWO_PI;
            U0[i] = r.nextFloat();
            SPEED[i] = 0.5f + r.nextFloat();
            BRIGHT[i] = 0.35f + 0.65f * r.nextFloat() * r.nextFloat();
        }
    }

    private JourneySky() {}

    // ================================================================== this frame's geometry

    /** Fixes the sky to the ship's frame and works out where everything is; sets the renderer's sun (the light). */
    static void prepare(SkyProfile.Journey j, double ticks) {
        CelestialRenderer.skyRot.identity();
        if (generation != SkyProfiles.generation()) {
            LOOKS.clear();
            generation = SkyProfiles.generation();
        }
        Planet from = JourneyView.from, to = JourneyView.to;
        float h = JourneyView.heading;
        t = Mth.clamp(JourneyView.progress, 0, 1);
        destination = look(to, j);
        origin = from == null ? null : look(from, j);
        if (origin == null) kind = Kind.PLANET;
        else if (origin.bodyName.equals(destination.bodyName)) kind = Kind.SAME_BODY;
        else if (Planets.interstellar(from, to)) kind = Kind.STAR;
        else if (from.system().equals(to.system())) kind = Kind.SYSTEM;
        else kind = Kind.PLANET;

        float settle = Math.max(0.01f, j.settle());
        if (kind == Kind.SAME_BODY) {
            // one body below: it grows on the way down and shrinks on the way up
            float k = CelestialRenderer.smooth(0, 1, t);
            destSize = (float) (origin.near * Math.pow(destination.near / origin.near, k));
            azEl(h + origin.placeAz, origin.placeEl, va);
            azEl(h + destination.placeAz, destination.placeEl, vb);
            nlerp(va, vb, k, destDir);
        } else {
            float far = kind == Kind.SYSTEM ? j.farSystem() : kind == Kind.STAR ? j.farStar() : j.farPlanet();
            if (origin != null) {
                originSize = (float) (origin.near * Math.pow(far / origin.near, Math.pow(t, j.recede())));
                SkyProfile.Placement o = j.origin();
                azEl(h + origin.placeAz, origin.placeEl, va);
                azEl(h + Mth.lerp(t, o.azimuth(), o.azimuthEnd()), Mth.lerp(t, o.elevation(), o.elevationEnd()), vb);
                // it leaves where its own sky showed it while it is still large, then hangs behind the ship
                float big = originSize / origin.near;
                nlerp(va, vb, 1 - (1 - CelestialRenderer.smooth(0, settle, t)) * big * big, originDir);
            }
            destSize = (float) (destination.near * Math.pow(far / destination.near, Math.pow(1 - t, j.recede())));
            SkyProfile.Placement d = j.destination();
            azEl(h + Mth.lerp(t, d.azimuth(), d.azimuthEnd()), Mth.lerp(t, d.elevation(), d.elevationEnd()), va);
            azEl(h + destination.placeAz, destination.placeEl, vb);
            // it settles where its own sky will show it only once it is nearly full size (never out of the windows early)
            float big = destSize / destination.near;
            nlerp(va, vb, CelestialRenderer.smooth(1 - settle, 1, t) * big * big, destDir);
        }

        // the light: the Sun stays put within a star system; between stars it passes from the star left to the next
        azEl(h + j.sunAzimuth(), j.sunElevation(), sunDir);
        if (kind == Kind.STAR) {
            SkyProfile.StarPath s = j.star();
            azEl(h + s.behindAzimuth(), s.behindElevation(), va);
            nlerp(sunDir, va, CelestialRenderer.smooth(0, 0.5f, t), originStar);
            azEl(h + s.azimuth(), s.elevation(), destStar);
            azEl(h + s.lightAzimuth(), s.lightElevation(), vb);
            nlerp(originStar, vb, CelestialRenderer.smooth(0.35f, 0.65f, t), CelestialRenderer.sun);
        } else {
            CelestialRenderer.sun.set(sunDir);
        }

        SkyProfile.Streaks st = j.streaks();
        float strength = switch (kind) {
            case STAR -> st.star();
            case PLANET -> st.planet();
            default -> st.system();
        };
        streakStrength = strength * CelestialRenderer.smooth(0, 0.06f, t) * CelestialRenderer.smooth(1, 0.94f, t);
    }

    // ================================================================== drawing

    static void draw(SkyProfile.Journey j, SkyProfile.Sun transitSun, double ticks, SkyQuality q) {
        CelestialRenderer.skyFade = 0;
        if (streakStrength > 0.01f && q.effects) drawStreaks(j.streaks(), ticks);
        drawSuns(j, transitSun);
        if (kind == Kind.SAME_BODY) {
            // keep the latitudes a view from orbit shows (from low above, the body's top would be its pole)
            float el = (float) Math.toDegrees(Math.asin(Mth.clamp(destDir.y, -1, 1)));
            drawBody(j, destination, destDir, destSize, ticks, q, Math.max(0, -el - 36));
            return;
        }
        // the smaller (farther) body first, so a large one passes in front
        if (origin != null && originSize < destSize) drawBody(j, origin, originDir, originSize, ticks, q, 0);
        drawBody(j, destination, destDir, destSize, ticks, q, 0);
        if (origin != null && originSize >= destSize) drawBody(j, origin, originDir, originSize, ticks, q, 0);
    }

    private static void drawBody(SkyProfile.Journey j, Look l, Vector3f d, float size, double ticks, SkyQuality q, float tip) {
        float ps = j.pointSize();
        float sphere = CelestialRenderer.smooth(ps * 0.6f, ps * 1.3f, size);
        float point = (1 - CelestialRenderer.smooth(ps * 1.3f, ps * 3f, size)) * CelestialRenderer.smooth(0.04f, 0.35f, size);
        if (sphere > 0.01f) CelestialRenderer.drawBodyAt(l.body, d, size, size > 30, ticks, sphere, q, tip);
        if (point > 0.01f) CelestialRenderer.drawPoint(d, Math.max(0.7f, size * 0.8f), l.point, point * 0.9f);
    }

    private static void drawSuns(SkyProfile.Journey j, SkyProfile.Sun transitSun) {
        SkyProfile.Sun so = origin == null || origin.sun == null ? transitSun : origin.sun;
        SkyProfile.Sun sd = destination.sun == null ? transitSun : destination.sun;
        if (kind != Kind.STAR) {
            float k = CelestialRenderer.smooth(0, 1, t);
            lerp(so.color(), sd.color(), k, colA);
            CelestialRenderer.drawSunAt(sunDir, Mth.lerp(k, so.size(), sd.size()), colA, Mth.lerp(k, so.glow(), sd.glow()),
                Mth.lerp(k, so.glowAlpha(), sd.glowAlpha()), 1);
            return;
        }
        SkyProfile.StarPath s = j.star();
        float e = j.recede();
        // the star left: a sun that dwindles to a point behind the ship
        float os = (float) (so.size() * Math.pow(s.point() / so.size(), Math.pow(t, e)));
        rgb(starColour(JourneyView.from), colB);
        lerp(so.color(), colB, CelestialRenderer.smooth(0, 0.6f, t), colA);
        CelestialRenderer.drawSunAt(originStar, os, colA, Math.max(s.glowFloor(), so.glow() * (float) Math.sqrt(os / so.size())),
            Mth.lerp(CelestialRenderer.smooth(0, 0.5f, t), so.glowAlpha(), 0.5f), 1);
        // the star ahead: a point that swells into the next sun
        float ds = (float) (sd.size() * Math.pow(s.point() / sd.size(), Math.pow(1 - t, e)));
        rgb(starColour(JourneyView.to), colB);
        lerp(colB, sd.color(), CelestialRenderer.smooth(0.4f, 1, t), colA);
        CelestialRenderer.drawSunAt(destStar, ds, colA, Math.max(s.glowFloor(), sd.glow() * (float) Math.sqrt(ds / sd.size())),
            Mth.lerp(CelestialRenderer.smooth(0.5f, 1, t), 0.5f, sd.glowAlpha()), 1);
    }

    /**
     * Stars streaming past: thin streaks that start near the point ahead and race outwards and behind, faint at the
     * tail. Their pattern is fixed; only the alpha follows the journey (so the motion never jumps).
     */
    private static void drawStreaks(SkyProfile.Streaks st, double ticks) {
        CelestialRenderer.additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        azEl(JourneyView.heading, 0, fwd);
        side.set(fwd).cross(0, 1, 0).normalize();
        float[] c = st.color();
        float hw0 = (float) (DIST * Math.tan(Math.toRadians(st.width() / 2)));
        double seconds = ticks / 20.0;
        int n = Math.min(MAX_STREAKS, st.count());
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < n; i++) {
            double cycle = U0[i] + seconds * st.speed() * SPEED[i];
            float u = (float) (cycle - Math.floor(cycle));
            float theta = (4 + 150 * u * u) * Mth.DEG_TO_RAD;
            float theta2 = Math.min(178, (4 + 150 * u * u) + st.length() * (0.25f + 1.2f * u) * (0.5f + 0.5f * streakStrength)) * Mth.DEG_TO_RAD;
            float phi = PHI[i], cp = Mth.cos(phi), sp = Mth.sin(phi);
            // radial: away from the axis of motion; across: around it (the streak's width)
            radial.set(side).mul(sp).add(0, cp, 0);
            across.set(side).mul(cp).add(0, -sp, 0);
            float a = st.alpha() * streakStrength * BRIGHT[i] * Mth.sin(Mth.PI * u);
            float hw = hw0 * (0.6f + u);
            float c1 = Mth.cos(theta), s1 = Mth.sin(theta), c2 = Mth.cos(theta2), s2 = Mth.sin(theta2);
            float x1 = (fwd.x * c1 + radial.x * s1) * DIST, y1 = (fwd.y * c1 + radial.y * s1) * DIST, z1 = (fwd.z * c1 + radial.z * s1) * DIST;
            float x2 = (fwd.x * c2 + radial.x * s2) * DIST, y2 = (fwd.y * c2 + radial.y * s2) * DIST, z2 = (fwd.z * c2 + radial.z * s2) * DIST;
            float ax = across.x * hw, ay = across.y * hw, az = across.z * hw;
            b.addVertex(CelestialRenderer.view, x1 - ax, y1 - ay, z1 - az).setColor(c[0], c[1], c[2], 0f);
            b.addVertex(CelestialRenderer.view, x1 + ax, y1 + ay, z1 + az).setColor(c[0], c[1], c[2], 0f);
            b.addVertex(CelestialRenderer.view, x2 + ax, y2 + ay, z2 + az).setColor(c[0], c[1], c[2], a);
            b.addVertex(CelestialRenderer.view, x2 - ax, y2 - ay, z2 - az).setColor(c[0], c[1], c[2], a);
        }
        CelestialRenderer.draw(b);
    }

    // ================================================================== how a place looks

    private static Look look(Planet p, SkyProfile.Journey j) {
        Look l = LOOKS.get(p.id());
        if (l == null) {
            l = buildLook(p, j);
            LOOKS.put(p.id(), l);
        }
        return l;
    }

    private static Look buildLook(Planet p, SkyProfile.Journey j) {
        Look l = new Look();
        SkyProfile own = SkyProfiles.get(p.id());
        SkyProfile.Body below = null;
        if (own != null) for (SkyProfile.Body b : own.bodies()) if (b.anchor().equals("below")) below = b;
        if (p.orbit() && below != null) {
            // an orbit: the body below it in its own sky, exactly where that sky shows it
            l.bodyName = below.name();
            l.body = j.bodies().getOrDefault(below.name(), below);
            l.near = below.size();
            l.placeAz = below.azimuth();
            l.placeEl = below.elevation();
        } else {
            l.bodyName = p.body();
            l.body = bodyNamed(p, j);
            l.near = p.orbit() ? j.orbitSize() : j.surfaceSize();
            l.placeAz = 0;
            l.placeEl = p.orbit() ? -36 : j.surfaceElevation();
        }
        // the sun from there, in space (a surface sky's sun is tinted by its air: use the deep-space one instead)
        l.sun = own != null && own.gradient() == null ? own.sun() : null;
        rgb(p.colour(), l.point = new float[3]);
        for (int i = 0; i < 3; i++) l.point[i] = 0.45f + 0.55f * l.point[i];
        return l;
    }

    /** A body's look by name: the journey block, the other skies (preferring one where it is below), px_ texture, disc. */
    private static SkyProfile.Body bodyNamed(Planet p, SkyProfile.Journey j) {
        String name = p.body();
        SkyProfile.Body explicit = j.bodies().get(name);
        if (explicit != null) return explicit;
        SkyProfile.Body best = null;
        for (SkyProfile sky : SkyProfiles.all()) {
            for (SkyProfile.Body b : sky.bodies()) {
                if (!b.name().equals(name)) continue;
                boolean below = b.anchor().equals("below"), bestBelow = best != null && best.anchor().equals("below");
                if (best == null || below && !bestBelow || below == bestBelow && b.size() > best.size()) best = b;
            }
        }
        if (best != null) return best;
        ResourceLocation px = SkyProfile.tex("px_" + name);
        boolean hasPx = Minecraft.getInstance().getResourceManager().getResource(px).isPresent();
        float[] tint = new float[3];
        if (hasPx) tint[0] = tint[1] = tint[2] = 1;
        else rgb(p.colour(), tint);
        return new SkyProfile.Body(name, hasPx ? px : DISC, null, null, "local", 0, 0, 10, 24000, 0, 0, 0, 0, 1.4f,
            null, 1, tint, 0.04f, null, 0);
    }

    // ================================================================== helpers

    private static void azEl(float azDeg, float elDeg, Vector3f out) {
        CelestialRenderer.azEl(azDeg, elDeg, out);
    }

    /** Normalised linear blend of two directions (never NaN: falls back to the end direction). */
    private static void nlerp(Vector3f a, Vector3f b, float k, Vector3f out) {
        float x = Mth.lerp(k, a.x, b.x), y = Mth.lerp(k, a.y, b.y), z = Mth.lerp(k, a.z, b.z);
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len < 1e-3f) out.set(b);
        else out.set(x / len, y / len, z / len);
    }

    private static void lerp(float[] a, float[] b, float k, float[] out) {
        for (int i = 0; i < 3; i++) out[i] = Mth.lerp(k, a[i], b[i]);
    }

    /** The colour of the star a place belongs to (0.5: the Sun or Halcyon). */
    private static int starColour(@org.jetbrains.annotations.Nullable com.starhaven.world.Planet p) {
        return p != null && p.system().equals(Planets.HALCYON) ? 0xF6C98A : 0xFFF1C8;
    }

    private static void rgb(int colour, float[] out) {
        out[0] = ((colour >> 16) & 255) / 255f;
        out[1] = ((colour >> 8) & 255) / 255f;
        out[2] = (colour & 255) / 255f;
    }

    /** For tests and screenshots: how every place looks on a journey (body, texture, size from close by). */
    static String lookReport() {
        SkyProfile transit = SkyProfiles.get("transit");
        if (transit == null || transit.journey() == null) return "no journey block";
        StringBuilder out = new StringBuilder();
        for (Planet p : Planets.ALL) {
            Look l = look(p, transit.journey());
            out.append(p.id()).append('=').append(l.bodyName).append('/').append(l.body.texture().getPath().replace("textures/environment/sky/", ""))
                .append('/').append(Math.round(l.near)).append(' ');
        }
        return out.toString().trim();
    }

    /** For tests and screenshots: the kind of the current journey and the two bodies' angular sizes. */
    static String describe() {
        return kind + " t=" + String.format("%.2f", t) + " from=" + (origin == null ? "?" : origin.bodyName + " " + String.format("%.1f", originSize))
            + " to=" + destination.bodyName + " " + String.format("%.1f", destSize);
    }
}
