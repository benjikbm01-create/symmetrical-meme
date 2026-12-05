package com.starhaven.client.destination;

import com.starhaven.client.sky.MoonSky;
import com.starhaven.client.sky.celestial.CelestialRenderer;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Skies of the Stage 4 places: each draws its own profile ({@code assets/starhaven/skies/<id>.json}) — no new render
 * code per destination. Airless worlds and orbits use the black-sky effects; Venus and Titan fade their land into the
 * colour of their haze (fog distances in FogRendererMixin).
 */
public final class DestinationSkies {

    private static final List<Planet> PLACES = List.of(Planets.MERCURY, Planets.VENUS, Planets.ASTEROID_BELT, Planets.JUPITER_ORBIT,
        Planets.EUROPA, Planets.SATURN_ORBIT, Planets.TITAN, Planets.ENCELADUS);

    private DestinationSkies() {}

    public static void init() {
        for (Planet p : PLACES) {
            boolean hazy = p == Planets.VENUS || p == Planets.TITAN;
            DimensionRenderingRegistry.registerDimensionEffects(p.dimension().location(), hazy ? new Haze(p.id()) : new MoonSky.Effects());
            DimensionRenderingRegistry.registerSkyRenderer(p.dimension(), c -> CelestialRenderer.render(p.id(), c, CelestialRenderer.Conditions.CLEAR));
            DimensionRenderingRegistry.registerCloudRenderer(p.dimension(), c -> {});
            DimensionRenderingRegistry.registerWeatherRenderer(p.dimension(), c -> {});
        }
    }

    /** A thick atmosphere: the fog takes the profile's horizon colour, so the land melts into the haze. */
    public static final class Haze extends DimensionSpecialEffects {
        private final String profile;

        public Haze(String profile) {
            super(Float.NaN, true, SkyType.NORMAL, false, false);
            this.profile = profile;
        }

        /** No pack clouds either: a foreign shader pack would otherwise draw Overworld clouds here (Stage 7). */
        @Override
        public float getCloudHeight() {
            return com.starhaven.client.compat.ShaderPacks.cloudHeight();
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            Minecraft mc = Minecraft.getInstance();
            float tod = mc.level == null ? 0 : mc.level.getTimeOfDay(1f);
            long day = mc.level == null ? 0 : mc.level.getDayTime() / 24000L;
            float[] h = CelestialRenderer.horizon(profile, tod, day, 0);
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
