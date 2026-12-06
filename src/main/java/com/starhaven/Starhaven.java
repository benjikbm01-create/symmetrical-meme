package com.starhaven;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.SurvivalTicker;
import com.starhaven.world.MoonTerrain;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Starhaven: a lone-astronaut space survival adventure. */
public final class Starhaven implements ModInitializer {

    public static final String MOD_ID = "starhaven";
    public static final Logger LOG = LoggerFactory.getLogger("Starhaven");

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        com.starhaven.config.StarhavenConfig.load();
        ModDataComponents.init();
        ModAttachments.init();
        ModBlocks.init();
        ModItems.init();
        ModBlockEntities.init();
        ModEntities.init();
        ModMenus.init();
        ModNetwork.init();
        ModSounds.init();
        MoonTerrain.init();
        com.starhaven.mars.MarsWorld.init();
        com.starhaven.destination.WorldShapes.init();
        com.starhaven.destination.DestinationSites.init();
        com.starhaven.destination.DestinationFeatures.init();
        com.starhaven.halcyon.HalcyonContent.init();
        com.starhaven.odyssey.OdysseyBlocks.init();     // Stage 6 (O-sys): the Odyssey's functional blocks, items, shell, events
        com.starhaven.odyssey.OdysseyItems.init();
        com.starhaven.odyssey.OdysseyEntities.init();
        com.starhaven.odyssey.OdysseyEvents.init();
        com.starhaven.galaxy.GalaxyContent.init();
        com.starhaven.elysian.ElysianContent.init();
        com.starhaven.obsidian.ObsidianContent.init();   // Stage 6F
        com.starhaven.nyx.NyxContent.init();      // Stage 6G: the Nyx system
        com.starhaven.propulsion.PropulsionContent.init();   // Stage 6D: engines, route plans
        com.starhaven.infra.InfraContent.init();   // Stage 6I: fusion power, transportation hubs, science projects
        com.starhaven.deepspace.DeepSpaceContent.init();   // Stage 6H: deep space
        com.starhaven.equipment.EquipmentItems.init();   // Stage 7D: equipment families, suit sealing
        com.starhaven.planetary.PlanetaryContent.init();   // Stage 7C: planetary purposes, geology, orbital collectors
        com.starhaven.ancient.AncientContent.init();   // Stage 7E: ancient ruins, wards, guardians
        com.starhaven.wildlife.WildlifeContent.init();   // Stage 7F: wildlife, farming, cooking, potions, discovery log
        com.starhaven.automation.AutomationContent.init();   // Stage 7G: industry and automation
        com.starhaven.construction.ConstructionContent.init();   // Stage 7H: habitats, stations, environmental events
        com.starhaven.guide.ProgressHints.init();   // Stage 7I: hints and the Field Notes advancement from what a player carries/found
        com.starhaven.world.WorldOres.init();
        com.starhaven.Stage3Events.init();
        com.starhaven.science.Sites.init();
        com.starhaven.creature.CreatureSpawning.init();
        com.starhaven.odyssey.OdysseyDecor.init();
        SurvivalTicker.init();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("distanthorizons")) {
            try {   // Stage 7: soft dependency, never required (see compat.dh.DhCompat)
                com.starhaven.compat.dh.DhCompat.init();
            } catch (Throwable t) {
                LOG.warn("[dh] Distant Horizons integration disabled (unsupported DH API): {}", t.toString());
            }
        }
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.getGameTime() % 20 == 0) HabitatManager.get((ServerLevel) level).tick((ServerLevel) level);
        });
        ServerTickEvents.END_SERVER_TICK.register(com.starhaven.space.Vessels::tick);
        ServerTickEvents.END_SERVER_TICK.register(com.starhaven.ship.LaneReturns::tick);   // Stage 7K: nobody left in the lane
        ServerTickEvents.END_SERVER_TICK.register(com.starhaven.ship.Derelicts::tick);     // Stage 7K: sighted wrecks become destinations
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(com.starhaven.data.WorldInfo::onServerStarted);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ModNetwork.sendBalance(handler.player);
            com.starhaven.data.Migrations.player(handler.player);
            com.starhaven.ship.LaneReturns.onJoin(handler.player);
            // Stage 5: crew members catch up on research shared while they were away
            var crews = com.starhaven.crew.Crews.get(server);
            var crew = crews.crewOf(handler.player.getUUID());
            if (crew != null) server.execute(() -> crews.shareResearch(server, crew));
        });
        LOG.info("Starhaven ready");
    }
}
