package com.starhaven.client.planetary;

import com.starhaven.client.screen.ProcessScreen;
import com.starhaven.planetary.OrbitalCollector;
import com.starhaven.planetary.PlanetaryBlocks;
import com.starhaven.planetary.PlanetaryContent;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;

/** Stage 7C client side: the Orbital Collector's screen (the shared machine screen) and the crystal cluster's layer. */
public final class PlanetaryClient {

    private PlanetaryClient() {}

    public static void init() {
        MenuScreens.register(PlanetaryContent.ORBITAL_COLLECTOR_MENU, ProcessScreen::new);
        ProcessScreen.KEYS.put(PlanetaryContent.ORBITAL_COLLECTOR_MENU, "orbital_collector");
        ProcessScreen.STATUS_LISTS.put(PlanetaryContent.ORBITAL_COLLECTOR_MENU, OrbitalCollector.STATUSES);
        BlockRenderLayerMap.INSTANCE.putBlock(PlanetaryBlocks.PLUME_CRYSTAL_CLUSTER, RenderType.cutout());
    }
}
