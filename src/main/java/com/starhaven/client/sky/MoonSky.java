package com.starhaven.client.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.starhaven.Starhaven;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The lunar sky: pure black, thousands of steady stars (no atmosphere to make them twinkle or fade by day), a sharp
 * white sun, and the Earth hanging still above the horizon (the Moon always shows Earth the same face).
 */
public final class MoonSky {

    private static final ResourceLocation EARTH = Starhaven.id("textures/environment/earth.png");
    private static final ResourceLocation SUN = Starhaven.id("textures/environment/moon_sun.png");
    static float[] stars;

    private MoonSky() {}

    public static void init() {
        DimensionRenderingRegistry.registerDimensionEffects(Starhaven.id("moon"), new Effects());
        DimensionRenderingRegistry.registerSkyRenderer(Planets.MOON_KEY, c -> com.starhaven.client.sky.celestial.CelestialRenderer.render("moon", c,
            com.starhaven.client.sky.celestial.CelestialRenderer.Conditions.CLEAR));
        DimensionRenderingRegistry.registerCloudRenderer(Planets.MOON_KEY, context -> {});
        DimensionRenderingRegistry.registerWeatherRenderer(Planets.MOON_KEY, context -> {});
    }

    static void buildStars() {
        RandomSource random = RandomSource.create(10842L);
        stars = new float[2400 * 4];
        for (int i = 0; i < 2400; i++) {
            double x = random.nextFloat() * 2 - 1, y = random.nextFloat() * 2 - 1, z = random.nextFloat() * 2 - 1;
            double len = Math.sqrt(x * x + y * y + z * z);
            if (len < 0.01 || len > 1) { i--; continue; }
            stars[i * 4] = (float) (x / len);
            stars[i * 4 + 1] = (float) (y / len);
            stars[i * 4 + 2] = (float) (z / len);
            stars[i * 4 + 3] = 0.15f + random.nextFloat() * (random.nextFloat() < 0.08f ? 0.45f : 0.2f);
        }
    }

    public static void render(WorldRenderContext context) {
        if (stars == null) buildStars();
        PoseStack pose = new PoseStack();
        pose.mulPose(context.positionMatrix());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);

        // Stars
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = pose.last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < stars.length / 4; i++) {
            Vec3 d = new Vec3(stars[i * 4], stars[i * 4 + 1], stars[i * 4 + 2]).scale(100);
            float s = stars[i * 4 + 3];
            Vec3 up = Math.abs(d.y) > 90 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 a = d.cross(up).normalize().scale(s);
            Vec3 c = d.cross(a).normalize().scale(s);
            int bright = (int) (150 + 100 * (s / 0.6f));
            int alpha = Math.min(255, bright);
            quad(b, m, d, a, c, 255, 255, 255, alpha);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        // Earth: fixed in the sky, slightly east of overhead.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-35));
        pose.mulPose(Axis.XP.rotationDegrees(-58));
        texturedQuad(pose.last().pose(), EARTH, 14);
        pose.popPose();
        // Sun: follows the day like on Earth.
        float timeOfDay = context.world().getTimeOfDay(context.tickCounter().getGameTimeDeltaPartialTick(true));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360));
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        texturedQuad(pose.last().pose(), SUN, 12);
        RenderSystem.defaultBlendFunc();
        pose.popPose();

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    /**
     * A small square at {@code d}, wound so that it faces the camera at the origin (with a = d×up and c = d×a the order
     * −a−c, −a+c, +a+c, +a−c turns towards the viewer; the opposite order was back-face culled and no star showed).
     */
    static void quad(BufferBuilder b, Matrix4f m, Vec3 d, Vec3 a, Vec3 c, int r, int g, int bl, int alpha) {
        b.addVertex(m, (float) (d.x - a.x - c.x), (float) (d.y - a.y - c.y), (float) (d.z - a.z - c.z)).setColor(r, g, bl, alpha);
        b.addVertex(m, (float) (d.x - a.x + c.x), (float) (d.y - a.y + c.y), (float) (d.z - a.z + c.z)).setColor(r, g, bl, alpha);
        b.addVertex(m, (float) (d.x + a.x + c.x), (float) (d.y + a.y + c.y), (float) (d.z + a.z + c.z)).setColor(r, g, bl, alpha);
        b.addVertex(m, (float) (d.x + a.x - c.x), (float) (d.y + a.y - c.y), (float) (d.z + a.z - c.z)).setColor(r, g, bl, alpha);
    }

    /** A square facing the viewer at distance 100 straight up in the given pose. */
    static void texturedQuad(Matrix4f m, ResourceLocation texture, float size) {
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(m, -size, 100, -size).setUv(0, 0);
        b.addVertex(m, size, 100, -size).setUv(1, 0);
        b.addVertex(m, size, 100, size).setUv(1, 1);
        b.addVertex(m, -size, 100, size).setUv(0, 1);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** No clouds, no fog, no sunrise glow. */
    public static final class Effects extends DimensionSpecialEffects {
        public Effects() {
            super(Float.NaN, false, SkyType.NONE, false, false);
        }

        /** No pack clouds either: a foreign shader pack would otherwise draw Overworld clouds here (Stage 7). */
        @Override
        public float getCloudHeight() {
            return com.starhaven.client.compat.ShaderPacks.cloudHeight();
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return Vec3.ZERO;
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
