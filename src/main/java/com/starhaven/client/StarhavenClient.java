package com.starhaven.client;

import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import com.starhaven.block.FabricatorBlock;
import com.starhaven.client.hud.StarhavenHud;
import com.starhaven.client.screen.CockpitScreen;
import com.starhaven.client.screen.FabricatorScreen;
import com.starhaven.client.screen.ModulePickerScreen;
import com.starhaven.client.screen.OxygenGeneratorScreen;
import com.starhaven.client.screen.PdaScreen;
import com.starhaven.client.screen.RefineryScreen;
import com.starhaven.client.ship.ShipRenderers;
import com.starhaven.client.sky.MoonSky;
import com.starhaven.item.HabitatBuilderItem;
import com.starhaven.item.PdaItem;
import com.starhaven.Starhaven;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModMenus;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.survival.Breathing;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;

import java.util.ArrayList;

public final class StarhavenClient implements ClientModInitializer {

    private static boolean jumpWasDown;
    /** R: rotate the Habitat Builder's module / choose which port connects. Shown in the builder HUD. */
    public static final KeyMapping ROTATE = new KeyMapping("key.starhaven.rotate_module", org.lwjgl.glfw.GLFW.GLFW_KEY_R, "key.categories.starhaven");
    private static boolean elevatorJump, elevatorSneak;
    /**
     * The ship key (Stage 7K; Stage 5's local-flight "take off", same id so a player's binding is kept): G starts ground
     * maneuvering when landed, sets the ship down while maneuvering, and aborts a launch countdown. The Stage 5 "land"
     * key is gone with manual flight.
     */
    public static final KeyMapping TAKEOFF = new KeyMapping("key.starhaven.takeoff", org.lwjgl.glfw.GLFW.GLFW_KEY_G, "key.categories.starhaven");
    /** Last maneuvering keys sent, and when (resent every few ticks while held). */
    private static int lastManeuver = 0, maneuverSentAt;

    @Override
    public void onInitializeClient() {
        FabricatorBlock.openScreen = pos -> Minecraft.getInstance().setScreen(new FabricatorScreen(pos));
        PdaItem.openScreen = () -> Minecraft.getInstance().setScreen(new PdaScreen());
        HabitatBuilderItem.openPicker = () -> Minecraft.getInstance().setScreen(new ModulePickerScreen());

        MenuScreens.register(ModMenus.REFINERY, RefineryScreen::new);
        MenuScreens.register(ModMenus.OXYGEN_GENERATOR, OxygenGeneratorScreen::new);
        MenuScreens.register(ModMenus.COCKPIT, CockpitScreen::new);
        MenuScreens.register(ModMenus.RESEARCH_STATION, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.CRYSTALLIZER, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.WATER_EXTRACTOR, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.ATMOSPHERIC_PROCESSOR, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.FUEL_CELL, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.ASTEROID_DRILL, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.ARC_FURNACE, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.REGOLITH_PROCESSOR, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.ATMOSPHERIC_COLLECTOR, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.CRYO_CONDENSER, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.SURVEY_SCANNER, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.DEEP_SPACE_RELAY, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.INTERSTELLAR_NAV_ARRAY, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.METHANE_HARVESTER, com.starhaven.client.screen.ProcessScreen::new);
        MenuScreens.register(ModMenus.VEHICLE, com.starhaven.client.stage3.VehicleScreen::new);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.SHELTER_WALL, RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.LIQUID_METHANE, RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ModBlocks.LAB_BENCH, ModBlocks.EQUIPMENT_RACK, ModBlocks.SURVEY_BEACON,
            ModBlocks.VEHICLE_CHARGING_PAD, ModBlocks.SHELTER_CORE, ModBlocks.GARAGE_CONSOLE);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, level, pos, tint) ->
            level != null && pos != null && level.getBlockEntity(pos) instanceof com.starhaven.explore.SurveyBeaconBlockEntity b ? b.colour()
                : com.starhaven.explore.SurveyBeaconBlockEntity.COLOURS[0], ModBlocks.SURVEY_BEACON);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register((stack, tint) ->
            tint == 0 ? 0xFF000000 | com.starhaven.explore.SurveyBeaconBlockEntity.COLOURS[0] : -1, com.starhaven.registry.ModItems.SURVEY_BEACON);

        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), ModBlocks.HABITAT_GLASS, ModBlocks.HABITAT_WINDOW,
            ModBlocks.HABITAT_DOME_GLASS);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.AIRLOCK_DOOR, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.SOLAR_PANEL, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.POWER_CABLE, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.VESSEL_WINDOW, RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ModBlocks.ADVANCED_SOLAR_PANEL, ModBlocks.TELESCOPE, ModBlocks.CHAIR,
            ModBlocks.TABLE, ModBlocks.WALL_LAMP, ModBlocks.STATUS_DISPLAY, ModBlocks.BUNK, ModBlocks.HELM_CONSOLE, ModBlocks.DATA_TERMINAL,
            ModBlocks.HYDROPONIC_TRAY, ModBlocks.SALVAGE_DEBRIS, ModBlocks.LOCKER);

        ShipRenderers.init();
        com.starhaven.client.sky.celestial.SkyProfiles.init();
        MoonSky.init();
        com.starhaven.client.sky.OrbitSky.init();
        com.starhaven.client.sky.MarsSky.init();
        com.starhaven.client.sky.OverworldSky.init();
        com.starhaven.client.stage3.Stage3Client.init();
        com.starhaven.client.vehicle.VehicleRenderers.init();
        com.starhaven.client.creature.CreatureRenderers.init();

        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.starhaven.registry.ModEntities.SEAT,
            net.minecraft.client.renderer.entity.NoopRenderer::new);
        KeyBindingHelper.registerKeyBinding(ROTATE);
        KeyBindingHelper.registerKeyBinding(TAKEOFF);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean shipKey = TAKEOFF.consumeClick();
            if (shipKey && mc.player != null && mc.player.getVehicle() instanceof com.starhaven.ship.SkylarkEntity ship) {
                ClientPlayNetworking.send(new ModNetwork.ShipCommand(ship.getId(), "maneuver"));
            }
            maneuverKeys(mc);
            // Elevator Pads: a fresh jump or sneak while standing on one asks the server for a ride
            boolean jump = mc.options.keyJump.isDown(), sneak = mc.options.keyShift.isDown();
            if (mc.player != null && mc.screen == null && !mc.player.isPassenger() && mc.level != null
                && mc.level.getBlockState(net.minecraft.core.BlockPos.containing(mc.player.getX(), mc.player.getY() - 0.2, mc.player.getZ()))
                    .is(com.starhaven.registry.ModBlocks.HABITAT_ELEVATOR)) {
                if (jump && !elevatorJump) ClientPlayNetworking.send(new ModNetwork.ElevatorRide(true));
                else if (sneak && !elevatorSneak) ClientPlayNetworking.send(new ModNetwork.ElevatorRide(false));
            }
            elevatorJump = jump;
            elevatorSneak = sneak;
        });
        // one HUD pass in a fixed order, so the shared layout (HudSlots) is reset once per frame
        HudRenderCallback.EVENT.register((g, delta) -> {
            com.starhaven.client.hud.HudSlots.begin(g.guiWidth(), g.guiHeight());
            StarhavenHud.render(g, delta);
            com.starhaven.client.stage3.Stage3Hud.render(g, delta);
            com.starhaven.client.habitat.HabitatClient.hud(g, delta);   // Stage 7H: environmental event banner
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(BuilderPreview::render);

        com.starhaven.client.destination.DestinationEffects.init();
        com.starhaven.client.destination.DestinationSkies.init();
        com.starhaven.client.halcyon.HalcyonClient.init();
        com.starhaven.client.odyssey.OdysseyClient.init();
        com.starhaven.client.galaxy.GalaxyClient.init();
        com.starhaven.client.propulsion.PlanClient.init();   // Stage 6D: route plans on the galaxy map
        com.starhaven.client.elysian.ElysianClient.init();
        com.starhaven.client.obsidian.ObsidianClient.init();   // Stage 6F
        com.starhaven.client.nyx.NyxClient.init();          // Stage 6G: the Nyx system
        com.starhaven.client.deepspace.DeepSpaceClient.init();   // Stage 6H: deep space
        com.starhaven.client.planetary.PlanetaryClient.init();   // Stage 7C: planetary purposes
        com.starhaven.client.ancient.AncientClient.init();   // Stage 7E: ancient ruins and guardians
        com.starhaven.client.wildlife.WildlifeClient.init();     // Stage 7F: galley, saplings, hunters, plant tooltips
        com.starhaven.client.habitat.HabitatClient.init();   // Stage 7H: habitats, stations, events
        com.starhaven.client.automation.AutomationClient.init();   // Stage 7G: industry and automation
        com.starhaven.client.audio.StarhavenAudio.init();
        com.starhaven.client.machine.MachineModelsClient.init();   // Stage 7: shaped machine models and their moving parts
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Balance.TYPE, (p, ctx) -> com.starhaven.config.StarhavenConfig.apply(p.values()));
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Environment.TYPE, (p, ctx) -> {
            ClientState.air = Breathing.Air.values()[Math.max(0, Math.min(Breathing.Air.values().length - 1, p.air()))];
            ClientState.envFlags = p.flags();
            ClientState.radiation = p.radiation();
            ClientState.supply = p.supply();
            ClientState.supplyCapacity = p.supplyCapacity();
            ClientState.habitatStatus = p.habitat();
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.VesselStatus.TYPE, (p, ctx) -> {
            ClientState.vessel = p.data();
            ClientState.vesselSeen = ctx.client().level == null ? 0 : ctx.client().level.getGameTime();
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.PanelData.TYPE, (p, ctx) -> {
            try {
                openPanel(ctx.client(), p);
            } catch (RuntimeException e) {
                Starhaven.LOG.error("Could not open the {} panel", p.kind(), e);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Hint.TYPE, (p, ctx) -> ClientState.hints.add(p.id()));
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Transit.TYPE, (p, ctx) -> {
            ClientState.transitPlanet = p.planet();
            ClientState.transitTicks = p.ticks();
            ClientState.transitStart = ctx.client().level.getGameTime();
            if (!com.starhaven.client.audio.MusicDirector.active()) ctx.client().getMusicManager().startPlaying(new net.minecraft.sounds.Music(com.starhaven.registry.ModSounds.MUSIC_TRANSIT, 0, 0, true));
            ctx.client().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(com.starhaven.registry.ModSounds.TRANSIT_WHOOSH, 1f, 0.6f));
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Habitats.TYPE, (p, ctx) -> {
            var list = new ArrayList<com.starhaven.habitat.HabitatModule>();
            for (var m : p.modules()) list.add(m.toModule());
            ClientState.habitats = list;
        });

        // Seated in the shuttle: press jump to reopen the cockpit (sneak still climbs out, as with any vehicle).
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            boolean jump = mc.options.keyJump.isDown();
            if (jump && !jumpWasDown && mc.screen == null && mc.player.getVehicle() instanceof SkylarkEntity) {
                ClientPlayNetworking.send(new ModNetwork.OpenCockpit());
            }
            jumpWasDown = jump;
            while (ROTATE.consumeClick()) {
                if (mc.player.getMainHandItem().getItem() instanceof HabitatBuilderItem) ClientPlayNetworking.send(new ModNetwork.RotateModule());
            }
            if (mc.player != null && !com.starhaven.world.Planets.isInterior(mc.player.level())) ClientState.vessel = null;
            // The transit clock runs on level time; a new level (after the dimension change) restarts it.
            if (ClientState.transitPlanet != null && mc.level != null && mc.level.getGameTime() < ClientState.transitStart) {
                ClientState.transitStart = mc.level.getGameTime();
            }
        });
    }

    /**
     * Stage 7K ground maneuvering: while the pilot's ship is in maneuvering mode, the held movement keys go to the server
     * (W/S forward and back, A/D turn, A/D with Sprint held slide sideways). The server moves the ship.
     */
    private static void maneuverKeys(Minecraft mc) {
        if (mc.player == null || !(mc.player.getVehicle() instanceof SkylarkEntity ship) || ship.getFirstPassenger() != mc.player
            || ship.state() != SkylarkEntity.State.MANEUVER) {
            lastManeuver = 0;
            return;
        }
        boolean free = mc.screen == null;
        int f = !free ? 0 : (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
        int side = !free ? 0 : (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
        boolean slide = free && mc.options.keySprint.isDown();
        int strafe = slide ? side : 0, turn = slide ? 0 : side;
        int packed = (f + 1) * 9 + (strafe + 1) * 3 + (turn + 1) + 1;
        int now = mc.player.tickCount;
        boolean held = f != 0 || strafe != 0 || turn != 0;
        if (packed != lastManeuver || (held && now - maneuverSentAt >= 3)) {
            ClientPlayNetworking.send(new ModNetwork.ShipManeuver(ship.getId(), (byte) f, (byte) strafe, (byte) turn));
            lastManeuver = packed;
            maneuverSentAt = now;
        }
    }

    private static void openPanel(Minecraft mc, ModNetwork.PanelData p) {
        if (mc.screen instanceof com.starhaven.client.screen.PanelView open && open.kind().equals(p.kind())) {
            open.update(p.data());
        } else if (p.open()) {
            mc.setScreen(switch (p.kind()) {
                case com.starhaven.space.Panels.NAV -> new com.starhaven.client.screen.NavigationScreen(p.data());
                case com.starhaven.space.Panels.DOCK -> new com.starhaven.client.screen.DockScreen(p.data());
                case com.starhaven.space.Panels.SHIPYARD -> new com.starhaven.client.screen.ShipyardScreen(p.data());
                case com.starhaven.space.Panels.CREW -> new com.starhaven.client.screen.CrewScreen(p.data());
                case com.starhaven.odyssey.OdysseyPanels.KIND -> new com.starhaven.client.odyssey.OdysseyScreen(p.data());
                case com.starhaven.infra.InfraPanels.KIND -> new com.starhaven.client.infra.InfraScreen(p.data());   // Stage 6I
                case com.starhaven.construction.HabitatPanels.KIND -> new com.starhaven.client.habitat.HabitatScreen(p.data());   // Stage 7H
                default -> new com.starhaven.client.screen.EngineeringScreen(p.data());
            });
        }
    }
}

