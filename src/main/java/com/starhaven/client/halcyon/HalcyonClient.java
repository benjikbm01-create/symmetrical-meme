package com.starhaven.client.halcyon;

import com.starhaven.client.destination.DestinationSkies;
import com.starhaven.client.sky.MoonSky;
import com.starhaven.client.sky.celestial.CelestialRenderer;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.renderer.RenderType;

import java.util.List;

/**
 * Client side of the Halcyon system: the skies are data profiles ({@code assets/starhaven/skies/<id>.json}) drawn by
 * the shared CelestialRenderer — no render code of their own. The four worlds have atmospheres, so their land fades
 * into the profile's horizon colour (the Haze effects of Venus and Titan); the orbit is black like the others.
 */
public final class HalcyonClient {

    private static final List<Planet> PLACES = List.of(Planets.HALCYON_ORBIT, Planets.VIRIDIA, Planets.NERIDIA, Planets.AETHERIS, Planets.VULKAR);

    private HalcyonClient() {}

    public static void init() {
        for (Planet p : PLACES) {
            DimensionRenderingRegistry.registerDimensionEffects(p.dimension().location(),
                p.orbit() ? new MoonSky.Effects() : new DestinationSkies.Haze(p.id()));
            DimensionRenderingRegistry.registerSkyRenderer(p.dimension(), c -> CelestialRenderer.render(p.id(), c, CelestialRenderer.Conditions.CLEAR));
            DimensionRenderingRegistry.registerCloudRenderer(p.dimension(), c -> {});
            DimensionRenderingRegistry.registerWeatherRenderer(p.dimension(), c -> {});
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), HalcyonBlocks.GLOWFROND, HalcyonBlocks.SPOREBELL, HalcyonBlocks.SPIRECANE,
            HalcyonBlocks.SUNPOD_CROP, HalcyonBlocks.THREADLEAF_CROP, HalcyonBlocks.LANTERN_KELP, HalcyonBlocks.TIDEFAN, HalcyonBlocks.BRINEBLOOM,
            HalcyonBlocks.WINDREED, HalcyonBlocks.SKYBELL, HalcyonBlocks.DRIFTVINE, HalcyonBlocks.AETHER_MOSS, HalcyonBlocks.EMBERBLOOM,
            HalcyonBlocks.CINDERBRUSH, HalcyonBlocks.ASHCAP, HalcyonBlocks.EMBER_MOSS);
    }
}
