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
import com.starhaven.client.ClientState;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Skies of orbit and of the vessel's windows. Earth orbit: the Earth fills the sky below you, slowly turning, with
 * the Moon small and far away. Lunar orbit: the grey Moon below, the blue Earth hanging above. Inside a vessel the
 * windows show the place it is at (or only stars while in transit).
 */
public final class OrbitSky {

    private static final ResourceLocation EARTH_BELOW = Starhaven.id("textures/environment/earth_orbit_view.png");
    private static final ResourceLocation MOON_BELOW = Starhaven.id("textures/environment/moon_orbit_view.png");
    private static final ResourceLocation EARTH = Starhaven.id("textures/environment/earth.png");
    private static final ResourceLocation MARS_BELOW = Starhaven.id("textures/environment/mars_orbit_view.png");
    private static final ResourceLocation PHOBOS = Starhaven.id("textures/environment/phobos.png");
    private static final ResourceLocation DEIMOS = Starhaven.id("textures/environment/deimos.png");
    private static final ResourceLocation SUN = Starhaven.id("textures/environment/moon_sun.png");

    private OrbitSky() {}

    public static void init() {
        DimensionRenderingRegistry.registerDimensionEffects(Starhaven.id("earth_orbit"), new MoonSky.Effects());
        DimensionRenderingRegistry.registerDimensionEffects(Starhaven.id("lunar_orbit"), new MoonSky.Effects());
        DimensionRenderingRegistry.registerDimensionEffects(Starhaven.id("vessel_interior"), new MoonSky.Effects());
        DimensionRenderingRegistry.registerSkyRenderer(Planets.EARTH_ORBIT_KEY, c -> render(c, "earth_orbit"));
        DimensionRenderingRegistry.registerSkyRenderer(Planets.LUNAR_ORBIT_KEY, c -> render(c, "lunar_orbit"));
        DimensionRenderingRegistry.registerDimensionEffects(Starhaven.id("mars_orbit"), new MoonSky.Effects());
        DimensionRenderingRegistry.registerSkyRenderer(Planets.MARS_ORBIT_KEY, c -> render(c, "mars_orbit"));
        DimensionRenderingRegistry.registerSkyRenderer(Planets.INTERIORS_KEY, OrbitSky::renderVessel);
        for (var key : new net.minecraft.resources.ResourceKey[]{Planets.EARTH_ORBIT_KEY, Planets.LUNAR_ORBIT_KEY, Planets.MARS_ORBIT_KEY, Planets.INTERIORS_KEY}) {
            @SuppressWarnings("unchecked") var k = (net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>) key;
            DimensionRenderingRegistry.registerCloudRenderer(k, context -> {});
            DimensionRenderingRegistry.registerWeatherRenderer(k, context -> {});
        }
    }

    private static void renderVessel(WorldRenderContext context) {
        var v = ClientState.vessel;
        String place = v == null ? "" : v.getString("planet");
        boolean transit = v != null && !v.getString("state").equals("LANDED");
        if (transit) render(context, "");
        else if (place.equals("earth_orbit") || place.equals("earth")) render(context, "earth_orbit");
        else if (place.equals("lunar_orbit") || place.equals("moon")) render(context, "lunar_orbit");
        else if (place.equals("mars_orbit") || place.equals("mars")) render(context, "mars_orbit");
        else render(context, "");
    }

    private static void render(WorldRenderContext context, String which) {
        if (MoonSky.stars == null) MoonSky.buildStars();
        PoseStack pose = new PoseStack();
        pose.mulPose(context.positionMatrix());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = pose.last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] stars = MoonSky.stars;
        for (int i = 0; i < stars.length / 4; i++) {
            Vec3 d = new Vec3(stars[i * 4], stars[i * 4 + 1], stars[i * 4 + 2]).scale(100);
            float s = stars[i * 4 + 3];
            Vec3 up = Math.abs(d.y) > 90 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 a = d.cross(up).normalize().scale(s);
            Vec3 c = d.cross(a).normalize().scale(s);
            MoonSky.quad(b, m, d, a, c, 255, 255, 255, Math.min(255, (int) (150 + 100 * (s / 0.6f))));
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        float partial = context.tickCounter().getGameTimeDeltaPartialTick(true);
        float time = (context.world().getGameTime() + partial) / 24000f;
        // Sun
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.XP.rotationDegrees(context.world().getTimeOfDay(partial) * 360));
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        MoonSky.texturedQuad(pose.last().pose(), SUN, 12);
        RenderSystem.defaultBlendFunc();
        pose.popPose();
        if (which.equals("earth_orbit")) {
            below(pose, EARTH_BELOW, 175, time * 360 * 4);
            above(pose, MOON_BELOW, 5, 40, 30);
        } else if (which.equals("lunar_orbit")) {
            below(pose, MOON_BELOW, 150, time * 360 * 6);
            above(pose, EARTH, 12, -30, -50);
        } else if (which.equals("mars_orbit")) {
            below(pose, MARS_BELOW, 165, time * 360 * 5);
            above(pose, PHOBOS, 4, 60, 25);
            above(pose, DEIMOS, 2, -110, 40);
        }
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    /** The body you orbit: a huge disc below the horizon, turning slowly as you circle it. */
    private static void below(PoseStack pose, ResourceLocation tex, float size, float spin) {
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        MoonSky.texturedQuad(pose.last().pose(), tex, size);
        pose.popPose();
    }

    private static void above(PoseStack pose, ResourceLocation tex, float size, float yaw, float pitch) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        MoonSky.texturedQuad(pose.last().pose(), tex, size);
        pose.popPose();
    }
}
