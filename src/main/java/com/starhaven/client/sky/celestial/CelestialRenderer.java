package com.starhaven.client.sky.celestial;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starhaven.Starhaven;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Draws a {@link SkyProfile}: the atmosphere dome, a cached starfield, the galactic band, nebulae, the sun, and every
 * planet and moon as a lit sphere — day and night sides with a soft terminator (so phases and eclipses happen by
 * themselves), city lights on the night side, a cloud layer turning a little faster than the ground, an atmosphere
 * that glows at the limb (and rings red when the sun is behind), and rings that pass behind and in front of their
 * planet. Meteors and auroras are drawn on top. Everything sits on a sphere of radius 100 around the camera.
 *
 * <p>Only the half of each sphere that faces the camera is built, with its rings of vertices running parallel to the
 * silhouette, so limbs stay perfectly round however large the body is (the planet below a station spans 150°). No
 * objects are allocated per frame: vectors and matrices are reused, the stars live in a vertex buffer.
 */
public final class CelestialRenderer {

    private static final float DIST = 100f;
    private static final ResourceLocation STAR = SkyProfile.tex("star");
    private static final ResourceLocation SUN_GLOW = SkyProfile.tex("sun_glow");
    private static final ResourceLocation SUN_FLARE = SkyProfile.tex("sun_flare");
    private static final ResourceLocation METEOR = SkyProfile.tex("shooting_star");
    private static final ResourceLocation AURORA = SkyProfile.tex("aurora");
    private static final ResourceLocation WHITE = SkyProfile.tex("white");

    private static final Map<String, StarBuffer> STARS = new HashMap<>();
    private static final Set<ResourceLocation> PREPARED = new HashSet<>();
    private static int preparedGeneration = -1;

    // scratch state, reused every frame
    static final Quaternionf skyRot = new Quaternionf();
    private static final Quaternionf bodyRot = new Quaternionf(), tmpQ = new Quaternionf(), inv = new Quaternionf();
    /** Direction of the sun (sky space): lights every body. */
    static final Vector3f sun = new Vector3f();
    private static final Vector3f dir = new Vector3f(), axisA = new Vector3f(), axisB = new Vector3f(), axisC = new Vector3f();
    private static final Vector3f n = new Vector3f(), nb = new Vector3f(), tmp = new Vector3f(), tmp2 = new Vector3f();
    static final Matrix4f view = new Matrix4f();
    private static final Matrix4f skyView = new Matrix4f();
    private static float[] capU = new float[0], capV = new float[0], capX = new float[0], capY = new float[0], capZ = new float[0],
        capSun = new float[0], capFres = new float[0];

    private CelestialRenderer() {}

    /** Extra state the renderer cannot know by itself. */
    public record Conditions(float storm) {
        public static final Conditions CLEAR = new Conditions(0);
    }

    // ================================================================== frame

    /** Vanilla's moon phase (0 = full … 4 = new) for the "lunar" anchor, read once a frame. */
    private static int moonPhase;

    public static void render(String profileName, WorldRenderContext ctx, Conditions cond) {
        render(profileName, ctx, cond, false);
    }

    /**
     * Stage 6: the sky of a timed journey ({@link JourneyView} must be current): the profile's deep-space background,
     * with the place left receding and the destination approaching instead of its own sun and bodies (see
     * {@link JourneySky}). A profile without a {@code journey} block is drawn as it is.
     */
    public static void renderJourney(String profileName, WorldRenderContext ctx) {
        render(profileName, ctx, Conditions.CLEAR, true);
    }

    private static void render(String profileName, WorldRenderContext ctx, Conditions cond, boolean journeyView) {
        SkyProfile p = SkyProfiles.get(profileName);
        if (p == null) return;
        boolean journey = journeyView && p.journey() != null;
        if (preparedGeneration != SkyProfiles.generation()) {
            PREPARED.clear();
            SORTED.clear();
            preparedGeneration = SkyProfiles.generation();
        }
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(true);
        var level = ctx.world();
        double ticks = level.getGameTime() + partial;
        float tod = level.getTimeOfDay(partial);
        long day = level.getDayTime() / 24000L;
        SkyQuality q = SkyQuality.get();

        moonPhase = level.getMoonPhase();
        if (journey) {
            JourneySky.prepare(p.journey(), ticks);   // a still sky in the ship's frame; sets the sun
        } else {
            skyRotation(p, tod, day, skyRot);
            sun.set(0, 1, 0);
            skyRot.transform(sun);
        }
        float daylight = Mth.clamp(sun.y * 2.2f + 0.35f, 0, 1);
        float storm = cond.storm();
        float clear = 1 - storm * 0.95f;

        view.set(ctx.positionMatrix());
        skyView.set(view).rotate(skyRot);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        domeG = null;
        if (p.gradient() != null) drawDome(p, daylight, storm);

        float night = 1 - daylight * (1 - p.stars().dayVisibility());
        float starAlpha = night * clear * p.stars().brightness();
        if (starAlpha > 0.01f) {
            additive();
            if (p.galaxy() != null && q.galaxy) drawBand(p.galaxy(), starAlpha);
            if (q.nebulae) for (SkyProfile.Nebula nb : p.nebulae()) drawNebula(nb, starAlpha);
            drawStars(p, ctx, starAlpha, ticks, q);
        }
        if (journey) {
            com.starhaven.client.compat.IrisSpacePipelines.bodiesBegin();
            JourneySky.draw(p.journey(), p.sun(), ticks, q);
            com.starhaven.client.compat.IrisSpacePipelines.bodiesEnd();
            finish();
            return;
        }
        com.starhaven.client.compat.IrisSpacePipelines.bodiesBegin();   // a foreign pack's moon stage (Stage 7A)
        drawSun(p, daylight, clear, p.gradient() != null);

        // bodies: the one below first, then the others from small (far) to large (near)
        List<SkyProfile.Body> bodies = sortedBodies(p);
        for (SkyProfile.Body b : bodies) {
            float alpha = clear * (b.nightOnly() > 0 ? Mth.clamp(1.2f - daylight * 1.4f, 0, 1) : 1);
            // under a daylit atmosphere the unlit side of a body is the sky's colour, not black (Stage 5)
            skyFade = p.gradient() != null && !b.anchor().equals("below") ? daylight : 0f;
            if (alpha > 0.01f) drawBody(b, ticks, alpha, q);
        }
        com.starhaven.client.compat.IrisSpacePipelines.bodiesEnd();
        float flash = p.lightning() != null && storm > 0 ? Lightning.flash(p.lightning(), ticks, storm) : 0;
        // Stage 7 accessibility: reduced flashes keep a faint, soft glow in the storm deck and no bolts
        if (com.starhaven.client.settings.ClientSettings.reducedMotion()) flash = Math.min(flash * 0.25f, 0.2f);
        if (p.gradient() != null && p.gradient().clouds() != null && q.clouds) {
            float cloudStorm = p.lightning() != null ? storm * (1 - p.lightning().keepClouds()) : storm;
            drawClouds(p.gradient(), ticks, daylight, cloudStorm, flash * (p.lightning() != null ? p.lightning().cloudLight() : 0),
                p.lightning() != null ? p.lightning().color() : null);
        }
        if (flash > 0.01f) Lightning.draw(p.lightning(), ticks, flash, view);
        if (p.aurora() != null && q.effects) drawAurora(p.aurora(), day, ticks, (1 - daylight) * clear);
        if (p.meteors() != null && q.effects) Meteors.draw(p.meteors(), ticks, day, (1 - daylight) * clear, view);
        finish();
    }

    private static void finish() {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    /** The sky turns once a day around the east–west axis; {@code season_tilt} swings the sun's path over days. */
    static void skyRotation(SkyProfile p, float tod, long day, Quaternionf out) {
        out.identity();
        // the path swings north and south over a 16-day "year" (a tilt about the east-west axis)
        if (p.seasonTilt() != 0) out.rotateX((float) Math.toRadians(p.seasonTilt() * Math.sin(day * Math.PI * 2 / 16.0)));
        out.rotateY((float) Math.toRadians(-90)).rotateX((float) Math.toRadians(tod * 360));
    }

    /**
     * Stage 7: the sky colour a foreign shader pack (Complementary and other packs built around the Overworld) should
     * see in a Starhaven dimension, or null to keep vanilla's. Such packs paint their sky and their ambient light from
     * Iris' {@code skyColor} uniform ({@code ClientLevel.getSkyColor}), which here would be the biome's flat
     * {@code sky_color} (black on most worlds): a black noon sky over Viridia, no daylight fill on Aurora. A world with
     * an atmosphere reports its own sky (zenith and horizon at the time of day), an airless one black.
     */
    public static net.minecraft.world.phys.Vec3 packSkyColour(net.minecraft.client.multiplayer.ClientLevel level, float partial) {
        if (!com.starhaven.client.compat.ShaderPacks.foreign()) return null;
        var id = level.dimension().location();
        if (!id.getNamespace().equals(com.starhaven.Starhaven.MOD_ID)) return null;
        SkyProfile p = SkyProfiles.get(id.getPath());
        if (p == null) return null;
        SkyProfile.Gradient g = p.gradient();
        if (g == null) return net.minecraft.world.phys.Vec3.ZERO;
        Quaternionf q = new Quaternionf();
        skyRotation(p, level.getTimeOfDay(partial), level.getDayTime() / 24000L, q);
        Vector3f up = q.transform(new Vector3f(0, 1, 0));
        float daylight = Mth.clamp(up.y * 2.2f + 0.35f, 0, 1);
        float[] zen = mix(g.nightZenith(), g.dayZenith(), daylight), hor = mix(g.nightHorizon(), g.dayHorizon(), daylight);
        return new net.minecraft.world.phys.Vec3(zen[0] * 0.6f + hor[0] * 0.4f, zen[1] * 0.6f + hor[1] * 0.4f, zen[2] * 0.6f + hor[2] * 0.4f);
    }

    /** The horizon colour of a profile now (fog colour, so distant land fades into the sky). */
    public static float[] horizon(String profileName, float tod, long day, float storm) {
        SkyProfile p = SkyProfiles.get(profileName);
        if (p == null || p.gradient() == null) return new float[]{0, 0, 0};
        skyRotation(p, tod, day, tmpQ);
        tmp.set(0, 1, 0);
        tmpQ.transform(tmp);
        float daylight = Mth.clamp(tmp.y * 2.2f + 0.35f, 0, 1);
        SkyProfile.Gradient g = p.gradient();
        float[] c = mix(g.nightHorizon(), g.dayHorizon(), daylight);
        float set = sunsetFactor(tmp.y);
        c = mix(c, g.sunsetHorizon(), set * 0.5f);
        if (p.stormColor() != null) c = mix(c, scale(p.stormColor(), 0.25f + 0.75f * daylight), storm);
        return c;
    }

    // ================================================================== dome

    private static final float[] RINGS = {-90, -25, -8, 0, 4, 10, 20, 35, 55, 75, 90};

    private static void drawDome(SkyProfile p, float daylight, float storm) {
        SkyProfile.Gradient g = p.gradient();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int seg = 48;
        float set = sunsetFactor(sun.y);
        float[] zen = mix(g.nightZenith(), g.dayZenith(), daylight);
        float[] hor = mix(g.nightHorizon(), g.dayHorizon(), daylight);
        float[] storm1 = p.stormColor() == null ? null : scale(p.stormColor(), 0.25f + 0.75f * daylight);
        float[] storm0 = p.stormColor() == null ? null : scale(p.stormColor(), 0.18f + 0.6f * daylight);
        float sunAz = (float) Math.atan2(sun.x, -sun.z);
        domeG = g;
        domeZen = zen;
        domeHor = hor;
        domeSet = set;
        domeStormLevel = storm;
        domeStorm0 = storm0;
        domeStorm1 = storm1;
        for (int r = 0; r < RINGS.length - 1; r++) {
            for (int s = 0; s < seg; s++) {
                float a0 = s * Mth.TWO_PI / seg, a1 = (s + 1) * Mth.TWO_PI / seg;
                domeVertex(b, g, a0, RINGS[r], zen, hor, set, sunAz, storm, storm0, storm1);
                domeVertex(b, g, a0, RINGS[r + 1], zen, hor, set, sunAz, storm, storm0, storm1);
                domeVertex(b, g, a1, RINGS[r + 1], zen, hor, set, sunAz, storm, storm0, storm1);
                domeVertex(b, g, a1, RINGS[r], zen, hor, set, sunAz, storm, storm0, storm1);
            }
        }
        draw(b);
    }

    private static void domeVertex(BufferBuilder b, SkyProfile.Gradient g, float az, float elDeg, float[] zen, float[] hor, float set,
                                   float sunAz, float storm, float[] storm0, float[] storm1) {
        float el = elDeg * Mth.DEG_TO_RAD;
        float x = Mth.sin(az) * Mth.cos(el), y = Mth.sin(el), z = -Mth.cos(az) * Mth.cos(el);
        domeColour(g, x, y, z, elDeg, zen, hor, set, storm, storm0, storm1, domeOut);
        b.addVertex(view, x * DIST, y * DIST, z * DIST).setColor(domeOut[0], domeOut[1], domeOut[2], 1f);
    }

    // this frame's dome, kept so the unlit side of a body can take the colour of the sky behind it
    private static SkyProfile.Gradient domeG;
    private static float[] domeZen, domeHor, domeStorm0, domeStorm1;
    private static float domeSet, domeStormLevel;
    private static final float[] domeOut = new float[3], fadeOut = new float[3];

    /** The dome's colour in a direction (unit, sky space) this frame, scaled by {@code k}; black without a dome. */
    private static float[] skyColourAt(Vector3f d, float k) {
        if (domeG == null) {
            fadeOut[0] = fadeOut[1] = fadeOut[2] = 0;
            return fadeOut;
        }
        float elDeg = (float) Math.toDegrees(Math.asin(Mth.clamp(d.y, -1, 1)));
        domeColour(domeG, d.x, d.y, d.z, elDeg, domeZen, domeHor, domeSet, domeStormLevel, domeStorm0, domeStorm1, fadeOut);
        fadeOut[0] *= k;
        fadeOut[1] *= k;
        fadeOut[2] *= k;
        return fadeOut;
    }

    private static void domeColour(SkyProfile.Gradient g, float x, float y, float z, float elDeg, float[] zen, float[] hor, float set,
                                   float storm, float[] storm0, float[] storm1, float[] out) {
        // height above the horizon, compressed so the haze band is wide and the zenith colour fills the top
        float t = Mth.clamp(elDeg / Math.max(5, g.hazeHeight() * 2), 0, 1);
        t = (float) Math.sqrt(t);
        float r = Mth.lerp(t, hor[0], zen[0]), gg = Mth.lerp(t, hor[1], zen[1]), bb = Mth.lerp(t, hor[2], zen[2]);
        // a low sun warms (or, on Mars, cools) the horizon all round and glows around itself
        if (set > 0) {
            float horizonWeight = (1 - t) * set * 0.55f;
            r = Mth.lerp(horizonWeight, r, g.sunsetHorizon()[0]);
            gg = Mth.lerp(horizonWeight, gg, g.sunsetHorizon()[1]);
            bb = Mth.lerp(horizonWeight, bb, g.sunsetHorizon()[2]);
            float ang = (float) Math.toDegrees(Math.acos(Mth.clamp(x * sun.x + y * sun.y + z * sun.z, -1, 1)));
            float glow = Mth.clamp(1 - ang / g.sunsetSize(), 0, 1);
            glow = glow * glow * set;
            r = Mth.lerp(glow, r, g.sunsetGlow()[0]);
            gg = Mth.lerp(glow, gg, g.sunsetGlow()[1]);
            bb = Mth.lerp(glow, bb, g.sunsetGlow()[2]);
        }
        if (storm > 0 && storm1 != null) {
            float[] sc = mix(storm0, storm1, 1 - t);
            r = Mth.lerp(storm, r, sc[0]);
            gg = Mth.lerp(storm, gg, sc[1]);
            bb = Mth.lerp(storm, bb, sc[2]);
        }
        out[0] = r;
        out[1] = gg;
        out[2] = bb;
    }

    private static float sunsetFactor(float sunY) {
        return Mth.clamp(1 - Math.abs(sunY + 0.05f) / 0.38f, 0, 1);
    }

    // ================================================================== stars, band, nebulae

    private static void drawStars(SkyProfile p, WorldRenderContext ctx, float alpha, double ticks, SkyQuality q) {
        String key = p.name() + "/" + SkyProfiles.generation() + "/" + q.name();
        StarBuffer sb = STARS.get(p.name());
        if (sb == null || !sb.key.equals(key)) {
            if (sb != null) sb.close();
            sb = StarBuffer.build(p, key, q);
            STARS.put(p.name(), sb);
        }
        prepare(STAR);
        RenderSystem.setShaderTexture(0, STAR);
        float tw = p.stars().twinkle();
        for (int i = 0; i < 2; i++) {
            float wobble = 1 - tw * 0.5f * (1 + Mth.sin((float) (ticks * (0.045 + 0.02 * i)) + i * 2.1f));
            RenderSystem.setShaderColor(1, 1, 1, Mth.clamp(alpha * wobble, 0, 1));
            sb.buffers[i].bind();
            sb.buffers[i].drawWithShader(skyView, ctx.projectionMatrix(), GameRenderer.getPositionTexColorShader());
        }
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** Orientation of the galactic band (and of the stars crowding into it). */
    static void bandRotation(SkyProfile.Band band, Quaternionf out) {
        out.identity().rotateY((float) Math.toRadians(band.yaw())).rotateX((float) Math.toRadians(band.tilt()));
    }

    private static void drawBand(SkyProfile.Band band, float alpha) {
        prepare(band.texture());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, band.texture());
        bandRotation(band, tmpQ);
        tmpQ.premul(skyRot);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int n = 64;
        float a = alpha * band.alpha();
        float[] c = band.tint();
        for (int k = 0; k < n; k++) {
            float l0 = (float) Math.toRadians(-band.arc() / 2 + band.arc() * k / n), l1 = (float) Math.toRadians(-band.arc() / 2 + band.arc() * (k + 1) / n);
            float w = (float) Math.toRadians(band.width() / 2);
            bandVertex(b, l0, -w, k / (float) n, 1, c, a);
            bandVertex(b, l0, w, k / (float) n, 0, c, a);
            bandVertex(b, l1, w, (k + 1) / (float) n, 0, c, a);
            bandVertex(b, l1, -w, (k + 1) / (float) n, 1, c, a);
        }
        draw(b);
    }

    private static void bandVertex(BufferBuilder b, float lon, float lat, float u, float v, float[] c, float a) {
        tmp.set(Mth.cos(lat) * Mth.cos(lon), Mth.sin(lat), Mth.cos(lat) * Mth.sin(lon));
        tmpQ.transform(tmp);
        b.addVertex(view, tmp.x * DIST, tmp.y * DIST, tmp.z * DIST).setUv(u, v).setColor(c[0], c[1], c[2], a);
    }

    private static void drawNebula(SkyProfile.Nebula nb, float alpha) {
        prepare(nb.texture());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, nb.texture());
        azEl(nb.azimuth(), nb.elevation(), dir);
        skyRot.transform(dir);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        billboard(b, dir, (float) (DIST * Math.tan(Math.toRadians(nb.size() / 2))), nb.roll(), nb.tint(), alpha * nb.alpha());
        draw(b);
    }

    // ================================================================== sun

    private static void drawSun(SkyProfile p, float daylight, float clear, boolean atmosphere) {
        if (sun.y < -0.35f && atmosphere) return;
        SkyProfile.Sun s = p.sun();
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        float set = atmosphere ? sunsetFactor(sun.y) : 0;
        float sunClear = atmosphere ? clear * Mth.clamp((sun.y + 0.3f) / 0.3f, 0, 1) : 1;
        if (atmosphere && set > 0.01f && p.gradient() != null) {
            prepare(SUN_FLARE);
            RenderSystem.setShaderTexture(0, SUN_FLARE);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            billboard(b, sun, (float) (DIST * Math.tan(Math.toRadians(p.gradient().sunsetSize() * 0.9))), 0, p.gradient().sunsetGlow(), 0.75f * set * sunClear);
            draw(b);
        }
        drawSunAt(sun, s.size(), s.color(), s.glow(), s.glowAlpha(), sunClear);
    }

    /** A sun (or a distant star seen as one): a wide glow and a bright core of the given angular sizes. */
    static void drawSunAt(Vector3f at, float size, float[] color, float glow, float glowAlpha, float alpha) {
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        prepare(SUN_GLOW);
        RenderSystem.setShaderTexture(0, SUN_GLOW);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        billboard(b, at, (float) (DIST * Math.tan(Math.toRadians(glow / 2))), 0, color, glowAlpha * alpha);
        billboard(b, at, (float) (DIST * Math.tan(Math.toRadians(size / 2))), 45, color, alpha);
        draw(b);
    }

    /** A point of light (a far planet or star): the star sprite with a faint halo. */
    static void drawPoint(Vector3f at, float size, float[] color, float alpha) {
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        prepare(SUN_GLOW);
        RenderSystem.setShaderTexture(0, SUN_GLOW);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        billboard(b, at, (float) (DIST * Math.tan(Math.toRadians(size * 2.2f))), 0, color, alpha * 0.35f);
        draw(b);
        prepare(STAR);
        RenderSystem.setShaderTexture(0, STAR);
        b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        billboard(b, at, (float) (DIST * Math.tan(Math.toRadians(size / 2))), 45, color, alpha);
        draw(b);
    }

    // ================================================================== bodies

    private static final Map<SkyProfile, List<SkyProfile.Body>> SORTED = new java.util.IdentityHashMap<>();

    private static List<SkyProfile.Body> sortedBodies(SkyProfile p) {
        return SORTED.computeIfAbsent(p, k -> {
            List<SkyProfile.Body> list = new ArrayList<>(k.bodies());
            list.sort(Comparator.comparingInt((SkyProfile.Body b) -> b.anchor().equals("below") ? 0 : 1).thenComparingDouble(SkyProfile.Body::size));
            return list;
        });
    }

    /** Where a body is now (unit vector, sky space). */
    private static void bodyDirection(SkyProfile.Body b, double ticks, Vector3f out) {
        switch (b.anchor()) {
            case "sky" -> {
                azEl(b.azimuth(), b.elevation(), out);
                skyRot.transform(out);
            }
            case "orbit" -> {
                float angle = (float) (b.phase() * 360 + 360 * ticks / b.period());
                tmpQ.identity().rotateY((float) Math.toRadians(b.azimuth())).rotateZ((float) Math.toRadians(b.pathTilt()))
                    .rotateX((float) Math.toRadians(angle));
                out.set(0, 1, 0);
                tmpQ.transform(out);
            }
            case "lunar" -> {
                // Earth's Moon over the Overworld: on the Sun's path, opposite it at full moon and 45° closer each
                // night (vanilla's 8 phases), so the lit sphere shows exactly the phase the game uses
                tmpQ.identity().rotateX((float) Math.toRadians(180 + moonPhase * 45 + b.phase()));
                out.set(0, 1, 0);
                tmpQ.transform(out);
                skyRot.transform(out);
            }
            default -> azEl(b.azimuth(), b.elevation(), out);   // "local" and "below"
        }
    }

    private static void drawBody(SkyProfile.Body b, double ticks, float alpha, SkyQuality q) {
        bodyDirection(b, ticks, dir);
        drawBodyAt(b, dir, b.size(), b.anchor().equals("below"), ticks, alpha, q, 0);
    }

    /**
     * Draws a body's look at any direction (unit, sky space) and angular size; {@code big} uses the finer mesh.
     * {@code tipDeg} tips the body's axis away from the camera (a world seen from low above would otherwise show its
     * pole: the journey sky keeps the latitudes a view from orbit shows).
     */
    static void drawBodyAt(SkyProfile.Body b, Vector3f direction, float size, boolean big, double ticks, float alpha, SkyQuality q,
                           float tipDeg) {
        if (direction != dir) dir.set(direction);
        Vector3f center = tmp2.set(dir).mul(DIST);
        float radius = (float) (DIST * Math.sin(Math.toRadians(Math.min(size, 160) / 2)));
        // the body's own frame: axial tilt, then its spin
        float spin = b.spinPeriod() == 0 ? 0 : (float) (Math.PI * 2 * ticks / b.spinPeriod());
        tip(tipDeg);
        bodyRot.rotateZ((float) Math.toRadians(b.axialTilt())).rotateY(spin);
        int rings = big ? q.belowRings : q.bodyRings;
        int sectors = big ? q.belowSectors : q.bodySectors;

        // rings behind the planet
        if (b.rings() != null) drawRings(b, center, radius, alpha, true);

        // Stage 7: every pass draws its colour flat (one vertex colour for the whole body) and takes the light from a
        // texture lookup by n·sun, so the day/night terminator is computed per pixel. Vertex-coloured light broke
        // into sawtooth triangles along the terminator: Complementary (and other packs) read the vertex colour of
        // sky geometry as a `flat` varying, so each triangle took the light of one corner.
        // ground (only the camera-facing half exists, so no culling is needed)
        buildCap(center, radius, rings, sectors);
        RenderSystem.defaultBlendFunc();
        drawCapTextured(b.texture(), rings, sectors, b.tint(), alpha);
        // clouds, turning a little faster than the ground
        if (b.clouds() != null && q.clouds) {
            tip(tipDeg);
            bodyRot.rotateZ((float) Math.toRadians(b.axialTilt())).rotateY(spin * b.cloudSpinFactor() + 0.7f);
            buildCap(center, Math.min(radius * 1.008f, DIST * 0.985f), rings, sectors);
            RenderSystem.defaultBlendFunc();
            drawCapTextured(b.clouds(), rings, sectors, WHITE_TINT, alpha);
        }
        // the night side: one shadow over ground and clouds (the outermost cap just built), its darkness looked up
        // per pixel; under a daylit atmosphere the unlit side takes the colour of the sky behind it instead of black
        drawShade(rings, sectors, b.ambient(), alpha);
        // city lights on the night side, on a mesh of rings around the anti-sun point (so their fade follows the
        // terminator even where vertex colours are flat)
        if (b.night() != null) {
            tip(tipDeg);
            bodyRot.rotateZ((float) Math.toRadians(b.axialTilt())).rotateY(spin);
            drawNightLights(b.night(), center, radius, b.ambient(), b.tint(), alpha);
        }
        // atmosphere: a glowing shell, brightest at the limb; with the sun behind, a red ring
        if (b.atmosphere() != null) {
            // (kept outside the camera: a shell around the camera would turn into flat sheets across the view)
            buildCap(center, Math.min(radius * 1.035f, DIST * 0.99f), rings, sectors);
            float forward = (float) Math.pow(Math.max(0, dir.dot(sun)), 6);
            drawAtmosphere(b.atmosphere(), rings, sectors, alpha * b.atmosphereStrength(), forward);
        }
        if (b.rings() != null) drawRings(b, center, radius, alpha, false);
        if (b.halo() != null) drawHalo(b.halo(), radius, alpha);
    }

    /** Stage 6H: a camera-facing glow around a body (a black hole's lensed disk and photon ring), added to the sky. */
    private static void drawHalo(SkyProfile.Halo h, float radius, float alpha) {
        prepare(h.texture());
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, h.texture());
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        billboard(buf, dir, radius * h.size(), h.roll(), h.tint(), alpha * h.alpha());
        draw(buf);
        RenderSystem.defaultBlendFunc();
    }

    private static void tip(float tipDeg) {
        bodyRot.identity();
        if (tipDeg == 0) return;
        float len = (float) Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        if (len > 1e-3f) bodyRot.rotateAxis((float) Math.toRadians(tipDeg), -dir.z / len, 0, dir.x / len);
    }

    /**
     * Builds the camera-facing cap of a sphere: rings of vertices around the line from the body to the camera, denser
     * towards the silhouette. Stores positions, texture coordinates (from the body's own frame), n·sun and fresnel.
     */
    private static void buildCap(Vector3f center, float radius, int rings, int sectors) {
        int count = (rings + 1) * (sectors + 1);
        if (capU.length < count) {
            capU = new float[count]; capV = new float[count]; capX = new float[count]; capY = new float[count];
            capZ = new float[count]; capSun = new float[count]; capFres = new float[count];
        }
        float d = center.length();
        // axis A: from the body's centre towards the camera
        axisA.set(center).mul(-1 / d);
        axisB.set(Math.abs(axisA.y) < 0.9f ? 0 : 1, Math.abs(axisA.y) < 0.9f ? 1 : 0, 0).cross(axisA).normalize();
        axisC.set(axisA).cross(axisB).normalize();
        float limb = (float) Math.acos(Mth.clamp(radius / d, 0, 1));
        bodyRot.invert(inv);
        for (int i = 0; i <= rings; i++) {
            float theta = limb * Mth.sin((float) (Math.PI / 2 * i / rings));
            float ct = Mth.cos(theta), st = Mth.sin(theta);
            for (int j = 0; j <= sectors; j++) {
                float phi = (float) (Math.PI * 2 * j / sectors);
                n.set(axisA).mul(ct).add(axisB.x * st * Mth.cos(phi), axisB.y * st * Mth.cos(phi), axisB.z * st * Mth.cos(phi))
                    .add(axisC.x * st * Mth.sin(phi), axisC.y * st * Mth.sin(phi), axisC.z * st * Mth.sin(phi));
                int k = i * (sectors + 1) + j;
                capX[k] = center.x + n.x * radius;
                capY[k] = center.y + n.y * radius;
                capZ[k] = center.z + n.z * radius;
                nb.set(n);
                inv.transform(nb);
                capU[k] = 0.5f + (float) Math.atan2(nb.z, nb.x) / Mth.TWO_PI;
                capV[k] = 0.5f - (float) Math.asin(Mth.clamp(nb.y, -1, 1)) / Mth.PI;
                capSun[k] = n.dot(sun);
                // fresnel: 0 facing the camera, 1 at the limb
                float len = (float) Math.sqrt(capX[k] * capX[k] + capY[k] * capY[k] + capZ[k] * capZ[k]);
                float facing = -(n.x * capX[k] + n.y * capY[k] + n.z * capZ[k]) / len;
                capFres[k] = 1 - Mth.clamp(facing, 0, 1);
            }
        }
    }

    private static final float[] WHITE_TINT = {1, 1, 1}, BLACK = {0, 0, 0};

    /** A texture on the cap last built, in one flat colour (the light comes from {@link #drawShade}). */
    private static void drawCapTextured(ResourceLocation texture, int rings, int sectors, float[] tint, float alpha) {
        prepare(texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < sectors; j++) {
                int k00 = i * (sectors + 1) + j, k01 = k00 + 1, k10 = k00 + sectors + 1, k11 = k10 + 1;
                // keep the four texture u values on one side of the date line
                float u00 = capU[k00], u01 = capU[k01], u10 = capU[k10], u11 = capU[k11];
                float lo = Math.min(Math.min(u00, u01), Math.min(u10, u11)), hi = Math.max(Math.max(u00, u01), Math.max(u10, u11));
                if (hi - lo > 0.5f) {
                    if (u00 < 0.5f) u00 += 1;
                    if (u01 < 0.5f) u01 += 1;
                    if (u10 < 0.5f) u10 += 1;
                    if (u11 < 0.5f) u11 += 1;
                }
                capVertex(b, k00, u00, capV[k00], tint, alpha);
                capVertex(b, k10, u10, capV[k10], tint, alpha);
                capVertex(b, k11, u11, capV[k11], tint, alpha);
                capVertex(b, k01, u01, capV[k01], tint, alpha);
            }
        }
        draw(b);
    }

    /** 0 in space or at night; up to 1 by day under an atmosphere, where unlit parts of a body take the sky's colour. */
    static float skyFade;

    private static void capVertex(BufferBuilder b, int k, float u, float v, float[] c, float alpha) {
        b.addVertex(view, capX[k], capY[k], capZ[k]).setUv(u, v).setColor(c[0], c[1], c[2], alpha);
    }

    /** Texture u of the light tables for an n·sun (-1 … 1). */
    private static float sunU(float nDotSun) {
        return 0.5f + 0.5f * Mth.clamp(nDotSun, -1, 1);
    }

    /**
     * The night side over the cap last built: {@link SkyLight#SHADE}, darkness by n·sun (u) and the body's ambient
     * light (v), laid over the day side in black (or, by day under an atmosphere, in the sky's colour). The darkness is
     * the texture's alpha, which every pipeline reads per pixel (Complementary ignores the vertex alpha of sky geometry
     * and flattens its vertex colours). Drawn with vanilla's {@code position_tex} shader and the colour as the shader
     * colour: {@code position_tex_color} discards every pixel under alpha 0.1, which cut the soft edge of the shadow off
     * into a visible step on the lit side; {@code position_tex} only drops alpha 0.
     */
    private static void drawShade(int rings, int sectors, float ambient, float alpha) {
        RenderSystem.defaultBlendFunc();
        SkyLight.bind(SkyLight.SHADE, false);
        float v = SkyLight.ambientV(ambient);
        float[] c = skyFade > 0.001f ? skyColourAt(dir, skyFade) : BLACK;
        RenderSystem.setShaderColor(c[0], c[1], c[2], alpha);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < sectors; j++) {
                int k00 = i * (sectors + 1) + j, k01 = k00 + 1, k10 = k00 + sectors + 1, k11 = k10 + 1;
                shadeVertex(b, k00, v);
                shadeVertex(b, k10, v);
                shadeVertex(b, k11, v);
                shadeVertex(b, k01, v);
            }
        }
        draw(b);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static void shadeVertex(BufferBuilder b, int k, float v) {
        b.addVertex(view, capX[k], capY[k], capZ[k]).setUv(sunU(capSun[k]), v);
    }

    // ---- night lights: rings of constant n·sun around the anti-sun point, clipped to the visible cap
    private static final int NL_SECTORS = 72, NL_CORE = 12, NL_BAND = 20;
    private static final Vector3f nlP = new Vector3f(), nlQ = new Vector3f(), nlR = new Vector3f();
    private static float[] nlX = new float[0], nlY = new float[0], nlZ = new float[0], nlU = new float[0], nlV = new float[0],
        nlM = new float[0];
    private static boolean[] nlHidden = new boolean[0];

    /** How bright the city lights are at an n·sun: they fade out as the light comes (1.6 × the lit fraction). */
    static float nightMask(float ambient, float nDotSun) {
        float light = ambient + (1 - ambient) * smooth(-0.14f, 0.24f, nDotSun);
        return Mth.clamp(1 - light * 1.6f, 0, 1);
    }

    private static void drawNightLights(ResourceLocation texture, Vector3f center, float radius, float ambient, float[] tint, float alpha) {
        if (nightMask(ambient, -1) <= 0.002f) return;   // lit all round (high ambient): no lights to show
        // where the lights end: the n·sun at which the mask reaches 0 (bisection; the rule only falls)
        float lo = -1, hi = 1;
        for (int it = 0; it < 24; it++) {
            float mid = (lo + hi) / 2;
            if (nightMask(ambient, mid) > 0) lo = mid;
            else hi = mid;
        }
        float edge = hi, bandStart = Math.min(-0.14f, edge - 0.02f);   // the mask is constant below bandStart
        float aCore = (float) Math.acos(-bandStart), aMax = (float) Math.acos(Mth.clamp(-edge, -1, 1));
        int rings = NL_CORE + NL_BAND, sectors = NL_SECTORS, count = (rings + 1) * (sectors + 1);
        if (nlX.length < count) {
            nlX = new float[count]; nlY = new float[count]; nlZ = new float[count]; nlU = new float[count]; nlV = new float[count];
            nlM = new float[count]; nlHidden = new boolean[count];
        }
        float d = center.length();
        axisA.set(center).mul(-1 / d);                                   // from the body's centre towards the camera
        float cosL = Mth.clamp(radius / d, 0, 1), sinL = (float) Math.sqrt(1 - cosL * cosL);   // visible: n·A >= cosL
        nlP.set(sun).mul(-1);
        nlQ.set(Math.abs(nlP.y) < 0.9f ? 0 : 1, Math.abs(nlP.y) < 0.9f ? 1 : 0, 0).cross(nlP).normalize();
        nlR.set(nlP).cross(nlQ).normalize();
        bodyRot.invert(inv);
        for (int i = 0; i <= rings; i++) {
            float a = i <= NL_CORE ? aCore * i / NL_CORE : aCore + (aMax - aCore) * (i - NL_CORE) / NL_BAND;
            float ca = Mth.cos(a), sa = Mth.sin(a);
            float mask = nightMask(ambient, -ca);
            for (int j = 0; j <= sectors; j++) {
                float phi = Mth.TWO_PI * j / sectors, cp = Mth.cos(phi), sp = Mth.sin(phi);
                n.set(nlP.x * ca + (nlQ.x * cp + nlR.x * sp) * sa, nlP.y * ca + (nlQ.y * cp + nlR.y * sp) * sa,
                    nlP.z * ca + (nlQ.z * cp + nlR.z * sp) * sa);
                int k = i * (sectors + 1) + j;
                float vis = n.dot(axisA);
                nlHidden[k] = vis < cosL;
                if (nlHidden[k]) {
                    // behind the limb: pulled onto the silhouette (only used where it closes a visible quad)
                    tmp.set(n).sub(axisA.x * vis, axisA.y * vis, axisA.z * vis);
                    if (tmp.lengthSquared() < 1e-8f) tmp.set(axisA.y, -axisA.x, 0);
                    if (tmp.lengthSquared() < 1e-8f) tmp.set(1, 0, 0);
                    tmp.normalize();
                    n.set(axisA).mul(cosL).add(tmp.x * sinL, tmp.y * sinL, tmp.z * sinL);
                }
                nlX[k] = center.x + n.x * radius;
                nlY[k] = center.y + n.y * radius;
                nlZ[k] = center.z + n.z * radius;
                nb.set(n);
                inv.transform(nb);
                nlU[k] = 0.5f + (float) Math.atan2(nb.z, nb.x) / Mth.TWO_PI;
                nlV[k] = 0.5f - (float) Math.asin(Mth.clamp(nb.y, -1, 1)) / Mth.PI;
                nlM[k] = mask;
            }
        }
        prepare(texture);
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int drawn = 0;
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < sectors; j++) {
                int k00 = i * (sectors + 1) + j, k01 = k00 + 1, k10 = k00 + sectors + 1, k11 = k10 + 1;
                if (nlHidden[k00] && nlHidden[k01] && nlHidden[k10] && nlHidden[k11]) continue;
                float u00 = nlU[k00], u01 = nlU[k01], u10 = nlU[k10], u11 = nlU[k11];
                float ulo = Math.min(Math.min(u00, u01), Math.min(u10, u11)), uhi = Math.max(Math.max(u00, u01), Math.max(u10, u11));
                if (uhi - ulo > 0.5f) {
                    if (u00 < 0.5f) u00 += 1;
                    if (u01 < 0.5f) u01 += 1;
                    if (u10 < 0.5f) u10 += 1;
                    if (u11 < 0.5f) u11 += 1;
                }
                // one brightness per quad (the mean of its two rings): flat or smooth, the fade steps ring by ring
                float m = (nlM[k00] + nlM[k10]) * 0.5f;
                nlVertex(b, k00, u00, tint, m, alpha);
                nlVertex(b, k10, u10, tint, m, alpha);
                nlVertex(b, k11, u11, tint, m, alpha);
                nlVertex(b, k01, u01, tint, m, alpha);
                drawn++;
            }
        }
        if (drawn > 0) draw(b);
        else b.build();
    }

    private static void nlVertex(BufferBuilder b, int k, float u, float[] tint, float m, float alpha) {
        b.addVertex(view, nlX[k], nlY[k], nlZ[k]).setUv(u, nlV[k]).setColor(tint[0] * m, tint[1] * m, tint[2] * m, alpha);
    }

    private static final float[] atmoCol = new float[3];

    /**
     * Atmosphere shell over the cap last built: a haze by n·sun and fresnel ({@link SkyLight#HAZE}) in the
     * atmosphere's colour and, with the sun behind the planet, a sunset-coloured ring by fresnel ({@link SkyLight#RIM}).
     * Strengths above 1 are drawn as several additive passes (a vertex colour cannot exceed 1).
     */
    private static void drawAtmosphere(float[] c, int rings, int sectors, float strength, float forward) {
        int passes = Math.max(1, (int) Math.ceil(strength - 1e-3f));
        float s = strength / passes;
        atmoCol[0] = Math.min(1, c[0] * s);
        atmoCol[1] = Math.min(1, c[1] * s);
        atmoCol[2] = Math.min(1, c[2] * s);
        for (int p = 0; p < passes; p++) atmospherePass(SkyLight.HAZE, rings, sectors, atmoCol, false);
        float ring = strength * forward;
        if (ring > 0.002f) {
            int rp = Math.max(1, (int) Math.ceil(ring - 1e-3f));
            float rs = ring / rp;
            atmoCol[0] = Math.min(1, rs);
            atmoCol[1] = Math.min(1, 0.45f * rs);
            atmoCol[2] = Math.min(1, 0.25f * rs);
            for (int p = 0; p < rp; p++) atmospherePass(SkyLight.RIM, rings, sectors, atmoCol, true);
        }
    }

    private static void atmospherePass(ResourceLocation table, int rings, int sectors, float[] col, boolean rim) {
        additive();
        SkyLight.bind(table, true);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < sectors; j++) {
                int k00 = i * (sectors + 1) + j, k01 = k00 + 1, k10 = k00 + sectors + 1, k11 = k10 + 1;
                atmoVertex(b, k00, col, rim);
                atmoVertex(b, k10, col, rim);
                atmoVertex(b, k11, col, rim);
                atmoVertex(b, k01, col, rim);
            }
        }
        draw(b);
    }

    private static void atmoVertex(BufferBuilder b, int k, float[] c, boolean rim) {
        float u = rim ? capFres[k] : sunU(capSun[k]), v = rim ? 0.5f : capFres[k];
        b.addVertex(view, capX[k], capY[k], capZ[k]).setUv(u, v).setColor(c[0], c[1], c[2], 1f);
    }

    /** Rings: an annulus in the planet's equatorial plane, split into the half behind it and the half in front. */
    private static void drawRings(SkyProfile.Body b, Vector3f center, float radius, float alpha, boolean behind) {
        SkyProfile.Rings r = b.rings();
        prepare(r.texture());
        additiveOrNormal(r.emissive());     // Stage 6H: an accretion disk gives its own light
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, r.texture());
        tmpQ.identity().rotateZ((float) Math.toRadians(b.axialTilt())).rotateX((float) Math.toRadians(r.tilt()));
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int seg = 128;
        float cd = center.length();
        float lit = r.emissive() ? 1f : 0.35f + 0.65f * Mth.clamp(Math.abs(sun.dot(dir)) * 0.5f + 0.5f, 0, 1);
        int drawn = 0;
        for (int s = 0; s < seg; s++) {
            float a0 = Mth.TWO_PI * s / seg, a1 = Mth.TWO_PI * (s + 1) / seg, am = (a0 + a1) / 2;
            tmp.set(Mth.cos(am) * radius * (r.inner() + r.outer()) / 2, 0, Mth.sin(am) * radius * (r.inner() + r.outer()) / 2);
            tmpQ.transform(tmp).add(center);
            boolean isBehind = tmp.length() > cd;
            if (isBehind != behind) continue;
            ringVertex(buf, center, radius * r.inner(), a0, 0, r, lit, alpha);
            ringVertex(buf, center, radius * r.outer(), a0, 1, r, lit, alpha);
            ringVertex(buf, center, radius * r.outer(), a1, 1, r, lit, alpha);
            ringVertex(buf, center, radius * r.inner(), a1, 0, r, lit, alpha);
            drawn++;
        }
        if (drawn > 0) draw(buf);
        else buf.build();
    }

    private static void ringVertex(BufferBuilder buf, Vector3f center, float rad, float a, float u, SkyProfile.Rings r, float lit, float alpha) {
        n.set(Mth.cos(a) * rad, 0, Mth.sin(a) * rad);
        tmpQ.transform(n).add(center);
        buf.addVertex(view, n.x, n.y, n.z).setUv(u, 0.5f).setColor(r.tint()[0] * lit, r.tint()[1] * lit, r.tint()[2] * lit, alpha * r.alpha());
    }

    // ================================================================== high clouds

    private static void drawClouds(SkyProfile.Gradient g, double ticks, float daylight, float storm, float lit, float[] litColor) {
        SkyProfile.Clouds c = g.clouds();
        float alpha = c.alpha() * (0.25f + 0.75f * daylight) * (1 - storm) + (litColor != null ? lit * 0.35f : 0);
        if (alpha < 0.01f) return;
        prepare(c.texture());
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, c.texture());
        float set = sunsetFactor(sun.y);
        float lightLevel = 0.3f + 0.7f * daylight;
        float[] tint = mix(c.tint(), g.sunsetGlow(), set * 0.35f);
        if (litColor != null && lit > 0) {                      // Stage 6F: a lightning flash lights the deck from inside
            tint = mix(tint, litColor, Mth.clamp(lit, 0, 1));
            lightLevel = Math.min(1.0f, lightLevel + lit);       // never above 1: vertex colours would overflow
        }
        float scroll = (float) (ticks * c.speed());
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] el = {5, 10, 18, 30, 45, 65, 90};
        int seg = 48;
        for (int r = 0; r < el.length - 1; r++) {
            for (int s2 = 0; s2 < seg; s2++) {
                float a0 = s2 * Mth.TWO_PI / seg, a1 = (s2 + 1) * Mth.TWO_PI / seg;
                cloudVertex(b, a0, el[r], c, scroll, tint, lightLevel, alpha);
                cloudVertex(b, a0, el[r + 1], c, scroll, tint, lightLevel, alpha);
                cloudVertex(b, a1, el[r + 1], c, scroll, tint, lightLevel, alpha);
                cloudVertex(b, a1, el[r], c, scroll, tint, lightLevel, alpha);
            }
        }
        draw(b);
    }

    private static void cloudVertex(BufferBuilder b, float az, float elDeg, SkyProfile.Clouds c, float scroll, float[] tint, float light, float alpha) {
        float el = elDeg * Mth.DEG_TO_RAD;
        float x = Mth.sin(az) * Mth.cos(el), y = Mth.sin(el), z = -Mth.cos(az) * Mth.cos(el);
        // a flat cloud deck seen from below: project onto a plane above the viewer
        float k = c.scale() / (y + 0.22f);
        float u = x * k * 0.25f + scroll, v = z * k * 0.25f + scroll * 0.6f;
        float fade = smooth(5, 22, elDeg);
        b.addVertex(view, x * DIST * 0.97f, y * DIST * 0.97f, z * DIST * 0.97f).setUv(u, v)
            .setColor(tint[0] * light, tint[1] * light, tint[2] * light, alpha * fade);
    }

    // ================================================================== aurora

    private static void drawAurora(SkyProfile.Aurora a, long day, double ticks, float night) {
        if (night < 0.05f) return;
        int period = Math.max(1, a.period());
        RandomSource rnd = RandomSource.create(day / period * 341873128712L + 132897987541L);
        if (rnd.nextFloat() > a.chance()) return;
        float az0 = a.azimuth() + (rnd.nextFloat() - 0.5f) * 60;
        prepare(AURORA);
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, AURORA);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float t = (float) ticks;
        for (int layer = 0; layer < 2; layer++) {
            int cols = 40;
            float alpha = a.alpha() * night * (layer == 0 ? 1 : 0.6f);
            for (int k = 0; k < cols; k++) {
                float f0 = k / (float) cols, f1 = (k + 1) / (float) cols;
                float edge0 = Mth.sin(f0 * Mth.PI), edge1 = Mth.sin(f1 * Mth.PI);
                auroraColumn(b, a, az0, f0, t, layer, alpha * edge0, alpha * edge1, f1);
            }
        }
        draw(b);
    }

    private static void auroraColumn(BufferBuilder b, SkyProfile.Aurora a, float az0, float f0, float t, int layer, float al0, float al1, float f1) {
        float[] c = a.tint();
        float u0 = f0 * 3 + layer * 0.37f, u1 = f1 * 3 + layer * 0.37f;
        auroraVertex(b, a, az0, f0, t, layer, false, u0, 1, c, al0);
        auroraVertex(b, a, az0, f0, t, layer, true, u0, 0, c, al0);
        auroraVertex(b, a, az0, f1, t, layer, true, u1, 0, c, al1);
        auroraVertex(b, a, az0, f1, t, layer, false, u1, 1, c, al1);
    }

    private static void auroraVertex(BufferBuilder b, SkyProfile.Aurora a, float az0, float f, float t, int layer, boolean top,
                                     float u, float v, float[] c, float alpha) {
        float az = az0 - a.spread() / 2 + a.spread() * f
            + 4 * Mth.sin(t * 0.004f + f * 9 + layer) + 2 * Mth.sin(t * 0.011f + f * 23);
        float el = (layer == 0 ? 9 : 14) + 3 * Mth.sin(t * 0.006f + f * 13 + layer * 2)
            + (top ? a.height() * (0.8f + 0.2f * Mth.sin(f * 17 + t * 0.01f)) : 0);
        azEl(az, el, n);
        b.addVertex(view, n.x * DIST * 0.95f, n.y * DIST * 0.95f, n.z * DIST * 0.95f).setUv(u, v).setColor(c[0], c[1], c[2], alpha);
    }

    // ================================================================== helpers

    static void azEl(float azDeg, float elDeg, Vector3f out) {
        float az = azDeg * Mth.DEG_TO_RAD, el = elDeg * Mth.DEG_TO_RAD;
        out.set(Mth.sin(az) * Mth.cos(el), Mth.sin(el), -Mth.cos(az) * Mth.cos(el));
    }

    /** A camera-facing square at direction d (unit, sky space), half-size h, rolled by deg. */
    static void billboard(BufferBuilder b, Vector3f d, float h, float rollDeg, float[] c, float a) {
        axisB.set(Math.abs(d.y) < 0.95f ? 0 : 1, Math.abs(d.y) < 0.95f ? 1 : 0, 0).cross(d).normalize();
        axisC.set(d).cross(axisB).normalize();
        float r = rollDeg * Mth.DEG_TO_RAD, cr = Mth.cos(r), sr = Mth.sin(r);
        float bx = axisB.x * cr + axisC.x * sr, by = axisB.y * cr + axisC.y * sr, bz = axisB.z * cr + axisC.z * sr;
        float cx = axisC.x * cr - axisB.x * sr, cy = axisC.y * cr - axisB.y * sr, cz = axisC.z * cr - axisB.z * sr;
        float x = d.x * DIST, y = d.y * DIST, z = d.z * DIST;
        b.addVertex(view, x - bx * h - cx * h, y - by * h - cy * h, z - bz * h - cz * h).setUv(0, 0).setColor(c[0], c[1], c[2], a);
        b.addVertex(view, x - bx * h + cx * h, y - by * h + cy * h, z - bz * h + cz * h).setUv(0, 1).setColor(c[0], c[1], c[2], a);
        b.addVertex(view, x + bx * h + cx * h, y + by * h + cy * h, z + bz * h + cz * h).setUv(1, 1).setColor(c[0], c[1], c[2], a);
        b.addVertex(view, x + bx * h - cx * h, y + by * h - cy * h, z + bz * h - cz * h).setUv(1, 0).setColor(c[0], c[1], c[2], a);
    }

    /**
     * Stage 7: begins untextured sky geometry (atmosphere shells, lightning, journey streaks) as textured quads with a
     * white texel. Without shaders, and with Starhaven Shaders, the result is identical; but Iris sends untextured sky
     * geometry to {@code gbuffers_skybasic}, which packs such as Complementary overwrite with their own Overworld sky
     * (a patch of blue or night sky with its stars where Earth's atmosphere should glow). Textured sky geometry goes to
     * {@code gbuffers_skytextured}, which packs keep as custom sky. Vertices need {@code setUv(0.5f, 0.5f)}.
     */
    static BufferBuilder beginFlat() {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, WHITE);
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    static void additive() {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
    }

    private static void additiveOrNormal(boolean add) {
        if (add) additive();
        else RenderSystem.defaultBlendFunc();
    }

    static void draw(BufferBuilder b) {
        MeshData md = b.build();
        if (md != null) BufferUploader.drawWithShader(md);
    }

    /** First use of a sky texture: smooth (linear) filtering and wrapping, so big planets are not pixel mosaics —
     *  except the stylized pixel-art textures (file names starting {@code px_}), which keep crisp pixels. */
    static void prepare(ResourceLocation id) {
        if (PREPARED.contains(id)) return;
        AbstractTexture t = Minecraft.getInstance().getTextureManager().getTexture(id);
        t.setFilter(!id.getPath().contains("/px_"), false);
        RenderSystem.bindTexture(t.getId());
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T,
            id.getPath().contains("cirrus") ? GL11.GL_REPEAT : org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
        PREPARED.add(id);
    }

    static float smooth(float e0, float e1, float x) {
        float t = Mth.clamp((x - e0) / (e1 - e0), 0, 1);
        return t * t * (3 - 2 * t);
    }

    static float[] mix(float[] a, float[] b, float t) {
        return new float[]{Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2])};
    }

    static float[] scale(float[] a, float s) {
        return new float[]{a[0] * s, a[1] * s, a[2] * s};
    }

    // ================================================================== star buffer

    /** The starfield of a profile, built once into two GPU buffers (two groups twinkle out of step). */
    private static final class StarBuffer {
        final String key;
        final VertexBuffer[] buffers = new VertexBuffer[2];

        private StarBuffer(String key) {
            this.key = key;
        }

        static StarBuffer build(SkyProfile p, String key, SkyQuality q) {
            StarBuffer sb = new StarBuffer(key);
            SkyProfile.Stars st = p.stars();
            int count = (int) (st.count() * q.starFactor);
            RandomSource rnd = RandomSource.create(st.seed() * 7919L + 17);
            Quaternionf band = new Quaternionf();
            if (p.galaxy() != null) bandRotation(p.galaxy(), band);
            for (int g = 0; g < 2; g++) {
                BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                Matrix4f id = new Matrix4f();
                Vector3f d = new Vector3f(), a = new Vector3f(), c = new Vector3f();
                for (int i = g; i < count; i += 2) {
                    if (p.galaxy() != null && rnd.nextFloat() < 0.38f) {
                        // crowd into the galactic band (gaussian in latitude)
                        float lon = (float) Math.toRadians((rnd.nextFloat() - 0.5f) * p.galaxy().arc());
                        float lat = (float) (rnd.nextGaussian() * Math.toRadians(p.galaxy().width() * 0.28));
                        d.set(Mth.cos(lat) * Mth.cos(lon), Mth.sin(lat), Mth.cos(lat) * Mth.sin(lon));
                        band.transform(d);
                    } else {
                        float z = rnd.nextFloat() * 2 - 1, phi = rnd.nextFloat() * Mth.TWO_PI, rr = (float) Math.sqrt(1 - z * z);
                        d.set(rr * Mth.cos(phi), z, rr * Mth.sin(phi));
                    }
                    float m = rnd.nextFloat();
                    float size = st.size() * (0.10f + 0.16f * m + (m > 0.985f ? 0.45f * rnd.nextFloat() : 0) + (m > 0.997f ? 0.5f : 0));
                    float bright = Mth.clamp(0.35f + 0.65f * m * m + (m > 0.97f ? 0.3f : 0), 0, 1);
                    // colour temperature: mostly white, some blue, some gold and a few red
                    float t = rnd.nextFloat();
                    float r, gg, bl;
                    if (t < 0.18f) { r = 0.70f; gg = 0.82f; bl = 1.0f; }
                    else if (t < 0.70f) { r = 1.0f; gg = 0.98f; bl = 0.95f; }
                    else if (t < 0.90f) { r = 1.0f; gg = 0.88f; bl = 0.66f; }
                    else { r = 1.0f; gg = 0.66f; bl = 0.52f; }
                    float sx = d.x * DIST, sy = d.y * DIST, sz = d.z * DIST;
                    a.set(Math.abs(d.y) < 0.95f ? 0 : 1, Math.abs(d.y) < 0.95f ? 1 : 0, 0).cross(d).normalize().mul(size * 2.2f);
                    c.set(d).cross(a).normalize().mul(size * 2.2f);
                    b.addVertex(id, sx - a.x - c.x, sy - a.y - c.y, sz - a.z - c.z).setUv(0, 0).setColor(r, gg, bl, bright);
                    b.addVertex(id, sx - a.x + c.x, sy - a.y + c.y, sz - a.z + c.z).setUv(0, 1).setColor(r, gg, bl, bright);
                    b.addVertex(id, sx + a.x + c.x, sy + a.y + c.y, sz + a.z + c.z).setUv(1, 1).setColor(r, gg, bl, bright);
                    b.addVertex(id, sx + a.x - c.x, sy + a.y - c.y, sz + a.z - c.z).setUv(1, 0).setColor(r, gg, bl, bright);
                }
                VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
                vb.bind();
                MeshData md = b.build();
                if (md != null) vb.upload(md);
                VertexBuffer.unbind();
                sb.buffers[g] = vb;
            }
            Starhaven.LOG.debug("Built {} stars for sky {}", count, p.name());
            return sb;
        }

        void close() {
            for (VertexBuffer vb : buffers) if (vb != null) vb.close();
        }
    }
}
