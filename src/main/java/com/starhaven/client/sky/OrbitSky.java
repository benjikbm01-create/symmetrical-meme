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
 * windows show the place it is at; on a journey, the place left and the destination (see {@code JourneySky}).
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
        // Stage 6: on a timed journey (a shuttle crossing the lane, a vessel under way) the place left recedes behind
        // and the destination approaches ahead
        if (com.starhaven.client.sky.celestial.JourneyView.update(context.tickCounter().getGameTimeDeltaPartialTick(true))) {
            com.starhaven.client.sky.celestial.CelestialRenderer.renderJourney("transit", context);
            return;
        }
        var v = ClientState.vessel;
        String place = v == null ? "" : v.getString("planet");
        boolean transit = v != null && !v.getString("state").equals("LANDED");
        if (transit) render(context, "");
        else if (place.equals("earth_orbit") || place.equals("earth")) render(context, "earth_orbit");
        else if (place.equals("lunar_orbit") || place.equals("moon")) render(context, "lunar_orbit");
        else if (place.equals("mars_orbit") || place.equals("mars")) render(context, "mars_orbit");
        else if (com.starhaven.client.sky.celestial.SkyProfiles.get(place) != null) render(context, place);   // Stage 4 places
        else render(context, "");
    }

    private static void render(WorldRenderContext context, String which) {
        com.starhaven.client.sky.celestial.CelestialRenderer.render(which.isEmpty() ? "transit" : which, context,
            com.starhaven.client.sky.celestial.CelestialRenderer.Conditions.CLEAR);
    }
}
