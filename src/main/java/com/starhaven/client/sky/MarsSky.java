package com.starhaven.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.starhaven.Starhaven;
import com.starhaven.mars.ClientWeatherView;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The Martian sky. By day a dusty butterscotch dome, paler towards the horizon; at sunrise and sunset a cold blue glow
 * around a small, pale Sun (fine dust scatters blue light forward — the reverse of Earth); at night a deep brown-black
 * sky full of stars, with Phobos racing across it the "wrong" way (it orbits faster than Mars turns) and little Deimos
 * drifting slowly, and Earth as a bright blue evening star. In a dust storm everything closes in to a dim ochre glow.
 */
public final class MarsSky {

    private static final ResourceLocation SUN = Starhaven.id("textures/environment/mars_sun.png");
    private static final ResourceLocation PHOBOS = Starhaven.id("textures/environment/phobos.png");
    private static final ResourceLocation DEIMOS = Starhaven.id("textures/environment/deimos.png");
    private static final ResourceLocation EARTH = Starhaven.id("textures/environment/earth_from_mars.png");

    // zenith and horizon colours by day and by night (0..1)
    private static final float[] DAY_ZENITH = {0.66f, 0.45f, 0.31f}, DAY_HORIZON = {0.89f, 0.69f, 0.50f};
    private static final float[] NIGHT_ZENITH = {0.025f, 0.018f, 0.016f}, NIGHT_HORIZON = {0.06f, 0.04f, 0.035f};
    private static final float[] STORM = {0.62f, 0.40f, 0.24f};
    private static final float[] SUNSET_BLUE = {0.45f, 0.63f, 0.85f};

    private static final boolean DEBUG = Boolean.getBoolean("starhaven.clientshot");

    private MarsSky() {}

    public static void init() {
        DimensionRenderingRegistry.registerDimensionEffects(Starhaven.id("mars"), new Effects());
        DimensionRenderingRegistry.registerSkyRenderer(Planets.MARS_KEY, MarsSky::render);
        DimensionRenderingRegistry.registerCloudRenderer(Planets.MARS_KEY, context -> {});
        DimensionRenderingRegistry.registerWeatherRenderer(Planets.MARS_KEY, context -> {});
    }

    /** 0 at night, 1 in full day, from the Sun's height. */
    static float daylight(float timeOfDay) {
        float sunY = Mth.cos(timeOfDay * Mth.TWO_PI);
        return Mth.clamp(sunY * 2.2f + 0.35f, 0, 1);
    }

    static float[] mix(float[] a, float[] b, float t) {
        return new float[]{Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2])};
    }

    /** The sky colour at the horizon right now (also the fog colour, so the land fades into the sky). */
    public static float[] horizon(float timeOfDay) {
        float day = daylight(timeOfDay);
        float storm = ClientWeatherView.intensity();
        float[] c = mix(NIGHT_HORIZON, DAY_HORIZON, day);
        return mix(c, new float[]{STORM[0] * (0.25f + 0.75f * day), STORM[1] * (0.25f + 0.75f * day), STORM[2] * (0.25f + 0.75f * day)}, storm);
    }

    public static void render(WorldRenderContext context) {
        if (MoonSky.stars == null) MoonSky.buildStars();
        float partial = context.tickCounter().getGameTimeDeltaPartialTick(true);
        float timeOfDay = context.world().getTimeOfDay(partial);
        float day = daylight(timeOfDay);
        float storm = ClientWeatherView.intensity();
        float sunY = Mth.cos(timeOfDay * Mth.TWO_PI);

        PoseStack pose = new PoseStack();
        pose.mulPose(context.positionMatrix());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = pose.last().pose();

        // ---- the dome: rings from below the horizon to the zenith
        float[] zen = mix(mix(NIGHT_ZENITH, DAY_ZENITH, day), new float[]{STORM[0] * (0.2f + 0.7f * day), STORM[1] * (0.2f + 0.7f * day), STORM[2] * (0.2f + 0.7f * day)}, storm);
        float[] hor = horizon(timeOfDay);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int seg = 24;
        float[] el = {-30, -5, 8, 25, 50, 90};
        for (int r = 0; r < el.length - 1; r++) {
            float t0 = Mth.clamp((el[r] + 5) / 60f, 0, 1), t1 = Mth.clamp((el[r + 1] + 5) / 60f, 0, 1);
            float[] c0 = mix(hor, zen, (float) Math.sqrt(t0)), c1 = mix(hor, zen, (float) Math.sqrt(t1));
            for (int s = 0; s < seg; s++) {
                float a0 = s * Mth.TWO_PI / seg, a1 = (s + 1) * Mth.TWO_PI / seg;
                vertex(b, m, a0, el[r], c0);
                vertex(b, m, a1, el[r], c0);
                vertex(b, m, a1, el[r + 1], c1);
                vertex(b, m, a0, el[r + 1], c1);
            }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());

        // ---- stars (fade out by day and in storms)
        float starAlpha = (1 - day) * (1 - storm * 0.95f);
        if (DEBUG && context.world().getGameTime() % 100 == 0) {
            Starhaven.LOG.info("[marssky] time {} day {} storm {} starAlpha {} stars {}", timeOfDay, day, storm, starAlpha, MoonSky.stars.length / 4);
        }
        if (starAlpha > 0.02f) {
            b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            float[] stars = MoonSky.stars;
            pose.pushPose();
            pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360));
            Matrix4f sm = pose.last().pose();
            for (int i = 0; i < stars.length / 4; i++) {
                Vec3 d = new Vec3(stars[i * 4], stars[i * 4 + 1], stars[i * 4 + 2]).scale(100);
                float sz = stars[i * 4 + 3] * 0.9f;
                Vec3 up = Math.abs(d.y) > 90 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                Vec3 a = d.cross(up).normalize().scale(sz);
                Vec3 c = d.cross(a).normalize().scale(sz);
                MoonSky.quad(b, sm, d, a, c, 255, 244, 232, (int) (Math.min(255, 140 + 110 * (sz / 0.6f)) * starAlpha));
            }
            pose.popPose();
            BufferUploader.drawWithShader(b.buildOrThrow());
        }

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        float clear = 1 - storm * 0.85f;

        // ---- the small pale Sun, with the blue glow at low sun
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360));
        RenderSystem.setShaderColor(1, 1, 1, clear);
        MoonSky.texturedQuad(pose.last().pose(), SUN, 7);
        float blue = Mth.clamp(1 - Math.abs(sunY) / 0.35f, 0, 1) * (sunY > -0.2f ? 1 : 0) * clear;
        if (blue > 0.01f) {
            // ordinary alpha blending tints the dusty sky blue (adding light washed it out to white)
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(SUNSET_BLUE[0], SUNSET_BLUE[1], SUNSET_BLUE[2], 0.75f * blue);
            MoonSky.texturedQuad(pose.last().pose(), SUN, 40);
            RenderSystem.setShaderColor(SUNSET_BLUE[0] * 0.9f, SUNSET_BLUE[1], SUNSET_BLUE[2] * 1.1f, 0.6f * blue);
            MoonSky.texturedQuad(pose.last().pose(), SUN, 22);
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.setShaderColor(1, 1, 1, clear);
            MoonSky.texturedQuad(pose.last().pose(), SUN, 7);      // the Sun itself stays on top of its glow
        }
        pose.popPose();

        // ---- the moons and Earth (night and twilight)
        float night = Mth.clamp(1.2f - day, 0, 1) * clear;
        if (night > 0.02f) {
            long t = context.world().getDayTime();
            float phobos = ((t + partial) % 8000) / 8000f * 360;   // three laps a day, rising in the west
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(90));
            pose.mulPose(Axis.XP.rotationDegrees(-phobos));
            pose.mulPose(Axis.ZP.rotationDegrees(20));
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1, 1, 1, night);
            MoonSky.texturedQuad(pose.last().pose(), PHOBOS, 3.2f);
            pose.popPose();
            float deimos = ((t + partial) % 30000) / 30000f * 360;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-90));
            pose.mulPose(Axis.XP.rotationDegrees(deimos));
            pose.mulPose(Axis.ZP.rotationDegrees(-15));
            RenderSystem.setShaderColor(1, 1, 1, night);
            MoonSky.texturedQuad(pose.last().pose(), DEIMOS, 1.6f);
            pose.popPose();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-60));
            pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360 + 205));
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.setShaderColor(1, 1, 1, night);
            MoonSky.texturedQuad(pose.last().pose(), EARTH, 1.4f);
            pose.popPose();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float azimuth, float elevationDeg, float[] c) {
        float e = elevationDeg * Mth.DEG_TO_RAD;
        float x = Mth.cos(azimuth) * Mth.cos(e) * 100, z = Mth.sin(azimuth) * Mth.cos(e) * 100, y = Mth.sin(e) * 100;
        b.addVertex(m, x, y, z).setColor(c[0], c[1], c[2], 1f);
    }

    /** Fog fades the land into the horizon colour (and into the storm). */
    public static final class Effects extends DimensionSpecialEffects {
        public Effects() {
            super(Float.NaN, true, SkyType.NORMAL, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            float tod = mc.level == null ? 0 : mc.level.getTimeOfDay(1f);
            float[] h = horizon(tod);
            return new Vec3(h[0], h[1], h[2]);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }

        @Override
        public float[] getSunriseColor(float timeOfDay, float partialTicks) {
            return null;
        }
    }
}
