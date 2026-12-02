package com.starhaven.client.elysian;

import com.starhaven.client.destination.DestinationSkies;
import com.starhaven.client.sky.MoonSky;
import com.starhaven.client.sky.celestial.CelestialRenderer;
import com.starhaven.elysian.ElysianBlocks;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.renderer.RenderType;

import java.util.List;

/**
 * Client side of the Elysian system: the skies are data profiles ({@code assets/starhaven/skies/<id>.json}) drawn by
 * the shared CelestialRenderer (Aurora's nightly auroras included) — no render code of their own. The three worlds
 * have atmospheres, so their land fades into the profile's horizon colour; the orbit is black like the others.
 */
public final class ElysianClient {

    private static final List<Planet> PLACES = List.of(Planets.ELYSIAN_ORBIT, Planets.ZEPHYRIA, Planets.AURORA, Planets.PELAGIA);

    private ElysianClient() {}

    public static void init() {
        for (Planet p : PLACES) {
            DimensionRenderingRegistry.registerDimensionEffects(p.dimension().location(),
                p.orbit() ? new MoonSky.Effects() : new DestinationSkies.Haze(p.id()));
            DimensionRenderingRegistry.registerSkyRenderer(p.dimension(), c -> CelestialRenderer.render(p.id(), c, CelestialRenderer.Conditions.CLEAR));
            DimensionRenderingRegistry.registerCloudRenderer(p.dimension(), c -> {});
            DimensionRenderingRegistry.registerWeatherRenderer(p.dimension(), c -> {});
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ElysianBlocks.ZEPHYR_GRASS, ElysianBlocks.SKYBLOSSOM,
            ElysianBlocks.GOSSAMER_PUFF, ElysianBlocks.CASCADE_FERN, ElysianBlocks.CLIFFBELL, ElysianBlocks.GOSSAMER_CROP,
            ElysianBlocks.PRISM_GRASS, ElysianBlocks.AURORA_LILY, ElysianBlocks.LUMEN_FERN, ElysianBlocks.MISTREED, ElysianBlocks.GLOWCAP,
            ElysianBlocks.VITALIS_CROP, ElysianBlocks.SWEETGLOW_CROP, ElysianBlocks.SUNFROND, ElysianBlocks.TIDEBLOOM,
            ElysianBlocks.BRIGHTKELP, ElysianBlocks.SEAGRAPE_CROP);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutoutMipped(), ElysianBlocks.PLUME_LEAVES, ElysianBlocks.GLOWWOOD_LEAVES,
            ElysianBlocks.DUSKBLOOM_LEAVES, ElysianBlocks.SPIRALPALM_FRONDS);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), ElysianBlocks.ZEPHYR_CLOUD, ElysianBlocks.WINDGLASS);
    }
}
