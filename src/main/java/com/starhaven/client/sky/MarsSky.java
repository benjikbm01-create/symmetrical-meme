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
        DimensionRenderingRegistry.registerSkyRenderer(Planets.MARS_KEY, c -> com.starhaven.client.sky.celestial.CelestialRenderer.render("mars", c,
            new com.starhaven.client.sky.celestial.CelestialRenderer.Conditions(ClientWeatherView.intensity())));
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
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        long day = mc.level == null ? 0 : mc.level.getDayTime() / 24000L;
        return com.starhaven.client.sky.celestial.CelestialRenderer.horizon("mars", timeOfDay, day, ClientWeatherView.intensity());
    }

    /** Fog fades the land into the horizon colour (and into the storm). */
    public static final class Effects extends DimensionSpecialEffects {
        public Effects() {
            super(Float.NaN, true, SkyType.NORMAL, false, false);
        }

        /** No pack clouds either: a foreign shader pack would otherwise draw Overworld clouds here (Stage 7). */
        @Override
        public float getCloudHeight() {
            return com.starhaven.client.compat.ShaderPacks.cloudHeight();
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
