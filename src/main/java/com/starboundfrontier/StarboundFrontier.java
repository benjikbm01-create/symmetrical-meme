package com.starboundfrontier;

import com.starboundfrontier.network.SBNetwork;
import com.starboundfrontier.registry.SBBlockEntities;
import com.starboundfrontier.registry.SBBlocks;
import com.starboundfrontier.registry.SBDataComponents;
import com.starboundfrontier.registry.SBItems;
import com.starboundfrontier.registry.SBMenus;
import com.starboundfrontier.space.CelestialBodies;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StarboundFrontier implements ModInitializer {
    public static final String MOD_ID = "starbound_frontier";
    public static final Logger LOG = LoggerFactory.getLogger("Starbound Frontier");

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        SBDataComponents.init();
        SBBlocks.init();
        SBItems.init();
        SBBlockEntities.init();
        com.starboundfrontier.registry.SBEntities.init();
        SBMenus.init();
        SBNetwork.init();
        com.starboundfrontier.util.ServerTasks.init();
        com.starboundfrontier.interior.Interiors.init();
        com.starboundfrontier.ship.ShipTravel.init();
        com.starboundfrontier.ship.FirstJoin.init();
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(CelestialBodies.INSTANCE);
        LOG.info("Starbound Frontier initialised (Ad Astra expansion)");
    }
}
