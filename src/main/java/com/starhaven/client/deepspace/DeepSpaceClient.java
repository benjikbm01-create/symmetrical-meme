package com.starhaven.client.deepspace;

import com.starhaven.client.screen.ProcessScreen;
import com.starhaven.client.sky.MoonSky;
import com.starhaven.client.sky.celestial.CelestialRenderer;
import com.starhaven.deepspace.DeepSpaceBlocks;
import com.starhaven.deepspace.DeepSpaceContent;
import com.starhaven.deepspace.DeepSpacePlaces;
import com.starhaven.deepspace.HorizonArray;
import com.starhaven.deepspace.NebulaCollector;
import com.starhaven.world.Planet;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;

/**
 * Client side of the deep-space places (Stage 6H). Their skies are data profiles ({@code assets/starhaven/skies/<id>.json})
 * drawn by the shared CelestialRenderer on black-sky effects (no air): the outer belt's dwarf world and distant Sun,
 * Threshold Station's banded giant, the ark's ice giant, the Ember Nebula's glowing clouds, Erebus' disk and lensed halo
 * (the profile's {@code halo} and emissive rings). The machines use the shared machine screen.
 */
public final class DeepSpaceClient {

    private DeepSpaceClient() {}

    public static void init() {
        for (Planet p : DeepSpacePlaces.ALL) {
            // the nebula glows all around: distant rock fades into the glow (the profile's horizon), not into black
            DimensionRenderingRegistry.registerDimensionEffects(p.dimension().location(), p == DeepSpacePlaces.EMBER_NEBULA
                ? new com.starhaven.client.destination.DestinationSkies.Haze(p.id()) : new MoonSky.Effects());
            DimensionRenderingRegistry.registerSkyRenderer(p.dimension(), c -> CelestialRenderer.render(p.id(), c, CelestialRenderer.Conditions.CLEAR));
            DimensionRenderingRegistry.registerCloudRenderer(p.dimension(), c -> {});
            DimensionRenderingRegistry.registerWeatherRenderer(p.dimension(), c -> {});
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), DeepSpaceBlocks.CRACKED_VIEWPORT);
        MenuScreens.register(DeepSpaceContent.NEBULA_GAS_COLLECTOR_MENU, ProcessScreen::new);
        ProcessScreen.KEYS.put(DeepSpaceContent.NEBULA_GAS_COLLECTOR_MENU, "nebula_gas_collector");
        ProcessScreen.STATUS_LISTS.put(DeepSpaceContent.NEBULA_GAS_COLLECTOR_MENU, NebulaCollector.STATUSES);
        MenuScreens.register(DeepSpaceContent.HORIZON_ARRAY_MENU, ProcessScreen::new);
        ProcessScreen.KEYS.put(DeepSpaceContent.HORIZON_ARRAY_MENU, "horizon_array");
        ProcessScreen.STATUS_LISTS.put(DeepSpaceContent.HORIZON_ARRAY_MENU, HorizonArray.STATUSES);
    }
}
