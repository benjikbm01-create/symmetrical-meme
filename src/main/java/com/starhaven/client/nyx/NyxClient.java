package com.starhaven.client.nyx;

import com.starhaven.client.destination.DestinationSkies;
import com.starhaven.client.screen.ProcessScreen;
import com.starhaven.client.sky.MoonSky;
import com.starhaven.client.sky.celestial.CelestialRenderer;
import com.starhaven.nyx.DeepCryoPlant;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.nyx.NyxContent;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;

import java.util.List;

/**
 * Client side of the Nyx system (Stage 6G): the skies are data profiles ({@code assets/starhaven/skies/<id>.json})
 * drawn by the shared CelestialRenderer — no render code of their own. Noctis and Glacius have air (their land fades
 * into the profile's horizon colour); Umbra and the orbit are black-sky. Plants render cut out; the Deep Cryo Plant
 * uses the shared machine screen; the wildlife registers its generated models ({@link NyxCreatures}).
 */
public final class NyxClient {

    private static final List<Planet> PLACES = List.of(Planets.NYX_ORBIT, Planets.NOCTIS, Planets.GLACIUS, Planets.UMBRA);

    private NyxClient() {}

    public static void init() {
        for (Planet p : PLACES) {
            boolean air = p == Planets.NOCTIS || p == Planets.GLACIUS;
            DimensionRenderingRegistry.registerDimensionEffects(p.dimension().location(),
                air ? new DestinationSkies.Haze(p.id()) : new MoonSky.Effects());
            DimensionRenderingRegistry.registerSkyRenderer(p.dimension(), c -> CelestialRenderer.render(p.id(), c, CelestialRenderer.Conditions.CLEAR));
            DimensionRenderingRegistry.registerCloudRenderer(p.dimension(), c -> {});
            DimensionRenderingRegistry.registerWeatherRenderer(p.dimension(), c -> {});
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), NyxBlocks.DUSKFERN, NyxBlocks.SHADEBLOOM, NyxBlocks.GLIMMERSHROOM,
            NyxBlocks.VEILGRASS, NyxBlocks.LANTERN_POD, NyxBlocks.STARWORT, NyxBlocks.FROSTBLOOM, NyxBlocks.RIME_LICHEN,
            NyxBlocks.THERMAL_MOSS, NyxBlocks.VOIDBLOOM, NyxBlocks.UMBRAL_THISTLE, NyxBlocks.DRIFT_MOSS);
        MenuScreens.register(NyxContent.DEEP_CRYO_PLANT_MENU, ProcessScreen::new);
        ProcessScreen.KEYS.put(NyxContent.DEEP_CRYO_PLANT_MENU, "deep_cryo_plant");
        ProcessScreen.STATUS_LISTS.put(NyxContent.DEEP_CRYO_PLANT_MENU, DeepCryoPlant.STATUSES);
        NyxCreatures.init();
    }
}
