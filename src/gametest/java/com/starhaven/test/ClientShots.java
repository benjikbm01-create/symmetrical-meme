package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.client.screen.FabricatorScreen;
import com.starhaven.client.screen.ModulePickerScreen;
import com.starhaven.client.screen.PdaScreen;
import com.starhaven.habitat.ModuleType;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.survival.Oxygen;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Drives the real client (dev only, {@code -Dstarhaven.clientshot=true}) through the self-test world: Earth base,
 * screens, a real flight to the Moon, the Moon's sky and terrain, the habitat, the builder preview and the HUD.
 * Screenshots land in {@code build/clientrun/screenshots/}. Coordinates are where the world self-test built things.
 */
public final class ClientShots implements ClientModInitializer {

    private static final BlockPos BASE = new BlockPos(1000, 200, 1000);
    private static final BlockPos PAD = new BlockPos(1000, 200, 1006);
    private static final BlockPos FABRICATOR = new BlockPos(1000, 200, 997);
    private static final BlockPos REFINERY = new BlockPos(1002, 200, 994);
    /** Where the self-test built the Moon habitat (copied from build/selftest/selftest-expect.properties). */
    private static final BlockPos ROOM_MIN = roomMin();
    private static final BlockPos GENERATOR = ROOM_MIN.offset(3, 1, 2);

    private static BlockPos roomMin() {
        java.util.Properties p = new java.util.Properties();
        try (var r = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("selftest-expect.properties"))) {
            p.load(r);
        } catch (java.io.IOException e) {
            Starhaven.LOG.error("[clientshot] copy selftest-expect.properties into the client run directory", e);
            return BlockPos.ZERO;
        }
        String[] a = p.getProperty("roomMin").split(",\\s*");
        return new BlockPos(Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim()));
    }

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, total;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("starhaven.clientshot")) return;
        if (java.nio.file.Files.exists(java.nio.file.Path.of("cockpit-shots"))) planCockpits();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("selftest-expect-stage2.properties"))) planStage2();
        else plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private int stuck;

    private void tick(Minecraft mc) {
        if (mc.screen != null && mc.level == null) {
            String skip = net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton").getString();
            for (var child : mc.screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(skip)) {
                    b.onPress();
                    return;
                }
            }
        }
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
            Starhaven.LOG.error("[clientshot] the camera player died; respawning");
            mc.player.respawn();
            mc.setScreen(null);
        }
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++total > 20 * 60 * 20) {
            Starhaven.LOG.error("[clientshot] giving up after 20 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            // A step that never becomes ready is reported and skipped, so one problem does not cost the other shots.
            if (++stuck % 200 == 0) Starhaven.LOG.warn("[clientshot] waiting {} ticks; screen {}", stuck, mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
            if (stuck > 600) {
                Starhaven.LOG.error("[clientshot] step never became ready; skipped");
                steps.poll();
                stuck = 0;
            }
            return;
        }
        stuck = 0;
        if (wait++ < step.delay()) return;
        wait = 0;
        steps.poll();
        try {
            step.action().run();
        } catch (Throwable t) {
            Starhaven.LOG.error("[clientshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[clientshot] {} -> {}", name, msg.getString()));
    }

    private static void gui(boolean visible) {
        Minecraft.getInstance().options.hideGui = !visible;
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
    }

    private static void go(ServerPlayer p, ResourceKeyLevel where, double x, double y, double z, float yaw, float pitch) {
        ServerLevel level = p.server.getLevel(where == ResourceKeyLevel.EARTH ? Level.OVERWORLD : Planets.MOON_KEY);
        p.teleportTo(level, x, y, z, yaw, pitch);
    }

    private enum ResourceKeyLevel { EARTH, MOON }

    private static SkylarkEntity ship(ServerPlayer p) {
        List<SkylarkEntity> ships = p.serverLevel().getEntitiesOfClass(SkylarkEntity.class, new AABB(p.blockPosition()).inflate(64));
        return ships.isEmpty() ? null : ships.getFirst();
    }

    private static void hand(ServerPlayer p, Item item) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
    }

    private static boolean onMoon() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == Planets.MOON_KEY && mc.screen == null;
    }

    private void plan() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;

        // Kit the player out like the self-test pilot.
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            // A camera, not a test subject: hover in place (survival HUD kept) and never die mid-shoot.
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (Item item : List.of(ModItems.SCANNER, ModItems.PDA, ModItems.HABITAT_BUILDER, ModItems.OXYGEN_TANK,
                ModItems.HIGH_CAPACITY_OXYGEN_TANK, ModItems.FUEL_CANISTER, ModItems.SOLAR_PANEL, ModItems.BATTERY,
                ModItems.OXYGEN_GENERATOR, ModItems.FUEL_REFINERY, ModItems.POWER_CABLE, ModItems.CIRCUIT_BOARD,
                ModItems.STRUCTURAL_PANEL, ModItems.SKYLARK_KIT, ModItems.TITANIUM_INGOT, ModItems.RAW_ILMENITE,
                ModItems.LUNAR_ICE_CRYSTAL, ModItems.LUNAR_REGOLITH, ModItems.EMERGENCY_BEACON, ModItems.FABRICATOR)) {
                ItemStack stack = new ItemStack(item, item == ModItems.STRUCTURAL_PANEL ? 32 : 1);
                if (Oxygen.capacity(stack) > 0) Oxygen.setStored(stack, Oxygen.capacity(stack));
                p.getInventory().add(stack);
            }
            for (Item item : List.of(Items.IRON_INGOT, Items.COPPER_INGOT, Items.GLASS, Items.REDSTONE)) p.getInventory().add(new ItemStack(item, 32));
            p.getInventory().add(new ItemStack(Items.WHITE_WOOL, 8));
            go(p, ResourceKeyLevel.EARTH, BASE.getX() + 9.5, BASE.getY() + 1, BASE.getZ() + 12.5, 145, 18);
        }));
        then(200, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("01_earth_base"));
        then(5, inWorld, () -> onServer(p -> go(p, ResourceKeyLevel.EARTH, PAD.getX() - 5.5, PAD.getY() + 1.5, PAD.getZ() + 5.5, 225, 14)));
        then(80, inWorld, () -> shot("02_skylark"));
        then(5, inWorld, () -> onServer(p -> {
            p.serverLevel().setDayTime(13800);
            go(p, ResourceKeyLevel.EARTH, PAD.getX() - 6.5, PAD.getY() + 1.5, PAD.getZ() + 4.5, 235, 10);
        }));
        then(80, inWorld, () -> shot("03_skylark_dusk_lights"));
        then(5, inWorld, () -> onServer(p -> {
            p.serverLevel().setDayTime(3000);
            hand(p, ModItems.SCANNER);
            go(p, ResourceKeyLevel.EARTH, BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5, 180, 25);
        }));
        then(60, inWorld, () -> gui(true));
        then(10, inWorld, () -> shot("04_hud_earth"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(new FabricatorScreen(FABRICATOR)));
        then(30, inWorld, () -> shot("05_fabricator"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(new PdaScreen()));
        then(30, inWorld, () -> shot("06_pda"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            if (p.serverLevel().getBlockEntity(REFINERY) instanceof FuelRefineryBlockEntity r) {
                r.setItem(FuelRefineryBlockEntity.INPUT, new ItemStack(Items.COAL, 9));
                p.openMenu((MenuProvider) r);
            }
        }));
        then(60, inWorld, () -> shot("07_fuel_refinery"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
        // Board, fuel and fly to the Moon for real.
        then(10, inWorld, () -> onServer(p -> {
            go(p, ResourceKeyLevel.EARTH, PAD.getX() + 3.5, PAD.getY(), PAD.getZ() + 0.5, 90, 0);
            SkylarkEntity s = ship(p);
            if (s == null) { Starhaven.LOG.error("[clientshot] no shuttle on the pad"); return; }
            s.setFuel(700);
            s.interact(p, InteractionHand.MAIN_HAND);
        }));
        then(60, inWorld, () -> shot("08_cockpit"));
        then(5, inWorld, () -> onServer(p -> {
            SkylarkEntity s = ship(p);
            if (s != null) ModNetwork.launch(p, s.getId(), Planets.MOON.id());
        }));
        then(5, inWorld, () -> camera(CameraType.THIRD_PERSON_BACK));
        then(40, inWorld, () -> gui(false));
        then(5, inWorld, () -> shot("09_launch"));
        then(1, inWorld, () -> gui(true));
        then(25, () -> inWorld.getAsBoolean() && com.starhaven.client.ClientState.transitPlanet != null
            && Minecraft.getInstance().level.getGameTime() - com.starhaven.client.ClientState.transitStart > 30
            && Minecraft.getInstance().level.getGameTime() - com.starhaven.client.ClientState.transitStart < 120,
            () -> shot("10_transit_overlay"));
        then(1, inWorld, () -> gui(false));
        then(10, () -> Minecraft.getInstance().level != null && Minecraft.getInstance().level.dimension() == Planets.MOON_KEY
            && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.ARRIVING
            && s.stateTicks() > 70, () -> shot("11_moon_descent"));
        then(20, () -> onMoon() && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.LANDED, () -> shot("12_moon_landed"));
        then(5, inWorld, () -> camera(CameraType.FIRST_PERSON));
        then(5, inWorld, () -> onServer(p -> p.stopRiding()));
        // The sky in four directions (one shows Earth), and the terrain.
        float[] yaws = {0, 90, 180, 270};
        for (float yaw : yaws) {
            then(5, inWorld, () -> onServer(p -> go(p, ResourceKeyLevel.MOON, p.getX(), p.getY(), p.getZ(), yaw, -32)));
            then(40, inWorld, () -> shot("13_moon_sky_yaw" + (int) yaw));
        }
        then(5, inWorld, () -> onServer(p -> go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() - 30.5, ROOM_MIN.getY() + 14, ROOM_MIN.getZ() - 30.5, -45, 12)));
        then(120, inWorld, () -> shot("14_moon_terrain"));
        then(5, inWorld, () -> onServer(p -> go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() - 6.5, ROOM_MIN.getY() + 4, ROOM_MIN.getZ() + 19.5, 210, 15)));
        then(100, inWorld, () -> shot("15_moon_base"));
        then(5, inWorld, () -> onServer(p -> {
            p.serverLevel().setDayTime(13800);
        }));
        then(60, inWorld, () -> shot("16_moon_base_dusk"));
        then(5, inWorld, () -> onServer(p -> {
            p.serverLevel().setDayTime(3000);
            hand(p, ModItems.PDA);
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() + 6.5, ROOM_MIN.getY() + 1, ROOM_MIN.getZ() + 6.5, 135, 12);
        }));
        then(75, inWorld, () -> gui(true));
        then(5, inWorld, () -> shot("17_habitat_interior_hud"));
        then(5, inWorld, () -> onServer(p -> {
            if (p.serverLevel().getBlockEntity(GENERATOR) instanceof MenuProvider gen) p.openMenu(gen);
        }));
        then(40, inWorld, () -> shot("18_oxygen_generator"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
        // Builder preview: a corridor snapped to the room's free east port, seen from outside.
        then(5, inWorld, () -> onServer(p -> {
            ItemStack builder = new ItemStack(ModItems.HABITAT_BUILDER);
            builder.set(ModDataComponents.SELECTED_MODULE, ModuleType.CORRIDOR.id());
            p.setItemInHand(InteractionHand.MAIN_HAND, builder);
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() + 12.5, ROOM_MIN.getY() + 1, ROOM_MIN.getZ() + 4.5, 90, 2);
        }));
        then(120, inWorld, () -> shot("19_builder_preview_port"));
        then(5, inWorld, () -> onServer(p -> {
            ItemStack builder = new ItemStack(ModItems.HABITAT_BUILDER);
            builder.set(ModDataComponents.SELECTED_MODULE, ModuleType.OBSERVATION.id());
            p.setItemInHand(InteractionHand.MAIN_HAND, builder);
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() + 4.5, ROOM_MIN.getY() + 1, ROOM_MIN.getZ() - 1.5, 180, 38);
        }));
        then(80, inWorld, () -> shot("20_builder_preview_ground"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(new ModulePickerScreen()));
        then(30, inWorld, () -> shot("21_module_picker"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            hand(p, ModItems.SCANNER);
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() - 4.5, ROOM_MIN.getY() + 1, ROOM_MIN.getZ() + 14.5, 200, 20);
        }));
        then(80, inWorld, () -> shot("22_hud_vacuum"));
        then(5, inWorld, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new InventoryScreen(mc.player));
        });
        then(30, inWorld, () -> shot("23_inventory"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    // ================================================================== Stage 2

    private static ServerLevel orbitLevel(ServerPlayer p) {
        return p.server.getLevel(Planets.EARTH_ORBIT_KEY);
    }

    private static void at(ServerPlayer p, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim, double x, double y, double z, float yaw, float pitch) {
        p.teleportTo(p.server.getLevel(dim), x, y, z, yaw, pitch);
    }

    private void planStage2() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        var ORBIT = Planets.EARTH_ORBIT_KEY;
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (Item item : List.of(ModItems.HABITAT_BUILDER, ModItems.SCANNER, ModItems.PDA, ModItems.STRUCTURAL_PANEL, ModItems.TITANIUM_INGOT,
                ModItems.PHOTONIC_CRYSTAL, ModItems.UPGRADE_HEAT_SHIELD, ModItems.UPGRADE_CARGO_POD, ModItems.REPAIR_KIT, ModItems.FUEL_CANISTER)) {
                p.getInventory().add(new ItemStack(item, item == ModItems.STRUCTURAL_PANEL || item == ModItems.TITANIUM_INGOT ? 32 : 2));
            }
            ItemStack tank = new ItemStack(ModItems.OXYGEN_TANK);
            Oxygen.setStored(tank, Oxygen.capacity(tank));
            p.getInventory().add(tank);
            at(p, ORBIT, -16.5, 109, -16.5, -45, 22);
        }));
        then(240, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("s2_01_station"));
        then(5, inWorld, () -> onServer(p -> at(p, ORBIT, -34.5, 116, -30.5, -50, 24)));
        then(120, inWorld, () -> shot("s2_02_station_wide"));
        then(5, inWorld, () -> onServer(p -> at(p, ORBIT, 30.5, 107, 16.5, 125, 14)));
        then(100, inWorld, () -> shot("s2_03_wayfarer_docked"));
        then(5, inWorld, () -> onServer(p -> at(p, ORBIT, 24.5, 105, -17.5, 38, 12)));
        then(80, inWorld, () -> shot("s2_04_kestrel_docked"));
        then(5, inWorld, () -> onServer(p -> at(p, ORBIT, 0.5, 118, -26.5, 0, 62)));
        then(80, inWorld, () -> shot("s2_05_earth_below"));
        then(5, inWorld, () -> onServer(p -> {
            // From one end of the room looking along it (the room may be rotated: aim at the far end).
            BlockPos c = roomLocal(4, 1, 1), far = roomLocal(4, 1, 8);
            float yaw = (float) Math.toDegrees(Math.atan2(-(far.getX() - c.getX()), far.getZ() - c.getZ()));
            at(p, ORBIT, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, yaw, 12);
        }));
        then(80, inWorld, () -> gui(true));
        then(5, inWorld, () -> shot("s2_06_station_room"));
        // Screens
        then(5, inWorld, () -> onServer(p -> {
            at(p, ORBIT, 3.5, 101, -4.5, 90, 0);
            SkylarkEntity s = ship(p);
            if (s != null) s.interact(p, InteractionHand.MAIN_HAND);
        }));
        then(40, inWorld, () -> shot("s2_07_cockpit"));
        then(5, inWorld, () -> onServer(com.starhaven.space.Panels::openShuttleNav));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.NavigationScreen, () -> shot("s2_08_navigation"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            p.stopRiding();
            at(p, ORBIT, 0.5, 101, -5.5, 180, 0);
            com.starhaven.space.Panels.openDock(p, new BlockPos(0, 101, -7));
        }));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.DockScreen, () -> shot("s2_09_docking_port"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            at(p, ORBIT, 11.5, 103, 5.5, 0, 0);
            com.starhaven.space.Panels.openShipyard(p, new BlockPos(11, 102, 7));
        }));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.ShipyardScreen, () -> shot("s2_10_shipyard"));
        then(5, inWorld, () -> onServer(p -> {
            at(p, ORBIT, 11.5, 103, -5.5, 180, 0);
            com.starhaven.space.Panels.openShipyard(p, new BlockPos(11, 102, -7));
        }));
        then(30, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.ShipyardScreen, () -> {
            Minecraft mc = Minecraft.getInstance();
            for (var child : List.copyOf(mc.screen.children())) {
                if (child instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable("shipyard.starhaven.tab_ship").getString())) {
                    b.onPress();
                    break;
                }
            }
        });
        then(30, inWorld, () -> shot("s2_11_shipyard_docked_ship"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            BlockPos lab = roomLocal(3, 1, 1);
            at(p, ORBIT, lab.getX() + 0.5, lab.getY(), lab.getZ() + 2.5, 180, 20);
            if (p.serverLevel().getBlockEntity(lab) instanceof MenuProvider m) {
                if (m instanceof com.starhaven.machine.ResearchStationBlockEntity r) r.setItem(0, new ItemStack(ModItems.ANORTHOSITE, 2));
                p.openMenu(m);
            }
        }));
        then(40, inWorld, () -> shot("s2_12_research_station"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
        // The Wayfarer
        then(5, inWorld, () -> onServer(p -> {
            var data = com.starhaven.space.SpaceData.get(p.server);
            var v = data.vessels().iterator().next();
            com.starhaven.space.Vessels.board(p, v);
        }));
        then(120, inWorld, () -> onServer(p -> {
            BlockPos o = com.starhaven.space.SpaceData.get(p.server).vessels().iterator().next().cellOrigin();
            at(p, Planets.INTERIORS_KEY, o.getX() + 5.5, o.getY() + 1, o.getZ() + 9.5, 180, 4);
        }));
        then(60, inWorld, () -> shot("s2_13_wayfarer_bridge_view"));
        then(5, inWorld, () -> onServer(p -> {
            BlockPos o = com.starhaven.space.SpaceData.get(p.server).vessels().iterator().next().cellOrigin();
            at(p, Planets.INTERIORS_KEY, o.getX() + 5.5, o.getY() + 1, o.getZ() + 6.5, 0, 6);
        }));
        then(60, inWorld, () -> shot("s2_14_wayfarer_aft_view"));
        then(5, inWorld, () -> onServer(com.starhaven.space.Panels::openEngineering));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.EngineeringScreen, () -> shot("s2_15_engineering"));
        then(5, inWorld, () -> onServer(com.starhaven.space.Panels::openHelm));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.NavigationScreen, () -> shot("s2_16_helm_navigation"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(com.starhaven.space.Vessels::exit));
        // Spacewalk HUD and the builder
        then(120, inWorld, () -> onServer(p -> {
            ItemStack builder = new ItemStack(ModItems.HABITAT_BUILDER);
            builder.set(ModDataComponents.SELECTED_MODULE, ModuleType.GREENHOUSE.id());
            p.setItemInHand(InteractionHand.MAIN_HAND, builder);
            at(p, ORBIT, -2.5, 101.5, -9.5, 200, 30);
        }));
        then(80, inWorld, () -> shot("s2_17_spacewalk_builder"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(new ModulePickerScreen()));
        then(30, inWorld, () -> shot("s2_18_module_picker"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        // A lunar site
        then(5, inWorld, () -> onServer(p -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); // no builder preview over the site views
            at(p, ResourceKeyLevelMoon.MOON, 140.5, 72, 194.5, 150, 25);
        }));
        then(160, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("s2_19_crashed_probe"));
        then(5, inWorld, () -> onServer(p -> at(p, ResourceKeyLevelMoon.MOON, 274.5, 63, -96.5, 135, 18)));
        then(160, inWorld, () -> shot("s2_20_abandoned_outpost"));
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ cockpit views (Stage 3A)

    /** Turns the camera player's head relative to the vehicle it sits in (client side, as the mouse would). */
    private static void look(float yawOffset, float pitch) {
        var pl = Minecraft.getInstance().player;
        if (pl == null) return;
        float base = pl.getVehicle() != null ? pl.getVehicle().getYRot() : pl.getYRot();
        pl.setYRot(base + yawOffset);
        pl.setYHeadRot(base + yawOffset);
        pl.setXRot(pitch);
        pl.yRotO = pl.getYRot();
        pl.xRotO = pl.getXRot();
    }

    private static SkylarkEntity nearestShip(ServerPlayer p, com.starhaven.space.ShipClass cls) {
        return p.serverLevel().getEntitiesOfClass(SkylarkEntity.class, p.getBoundingBox().inflate(80),
            s -> s.shipClass() == cls).stream().min(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(p))).orElse(null);
    }

    /** Seat views of every crewed spacecraft: first person in all directions, third person, flight phases, exit. */
    private void planCockpits() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        var ORBIT = Planets.EARTH_ORBIT_KEY;
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            at(p, ORBIT, 3.5, 102, -4.5, 90, 0);
        }));
        for (var cls : new com.starhaven.space.ShipClass[]{com.starhaven.space.ShipClass.SKYLARK, com.starhaven.space.ShipClass.KESTREL}) {
            String n = cls.id();
            then(80, inWorld, () -> onServer(p -> {
                p.stopRiding();
                SkylarkEntity s = nearestShip(p, cls);
                if (s == null) { at(p, ORBIT, 14.5, 103, -8.5, 0, 0); s = nearestShip(p, cls); }
                if (s != null) p.startRiding(s, true);
                Starhaven.LOG.info("[clientshot] seated in {}: {}", n, s);
            }));
            then(40, inWorld, () -> { camera(net.minecraft.client.CameraType.FIRST_PERSON); gui(true); look(0, 4); });
            then(20, inWorld, () -> shot("cp_" + n + "_1_forward"));
            then(5, inWorld, () -> look(0, 4));
            then(5, inWorld, () -> { gui(false); });
            then(5, inWorld, () -> shot("cp_" + n + "_2_forward_nohud"));
            then(5, inWorld, () -> { gui(true); look(-75, 6); });
            then(10, inWorld, () -> shot("cp_" + n + "_3_left"));
            then(5, inWorld, () -> look(75, 6));
            then(10, inWorld, () -> shot("cp_" + n + "_4_right"));
            then(5, inWorld, () -> look(0, 45));
            then(10, inWorld, () -> shot("cp_" + n + "_5_down_dashboard"));
            then(5, inWorld, () -> look(0, -40));
            then(10, inWorld, () -> shot("cp_" + n + "_6_up"));
            then(5, inWorld, () -> look(170, 10));
            then(10, inWorld, () -> shot("cp_" + n + "_7_behind"));
            then(5, inWorld, () -> { look(0, 12); camera(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
            then(20, inWorld, () -> shot("cp_" + n + "_8_third_back"));
            then(5, inWorld, () -> camera(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            then(20, inWorld, () -> shot("cp_" + n + "_9_third_front"));
            then(5, inWorld, () -> camera(net.minecraft.client.CameraType.FIRST_PERSON));
        }
        // Flight phases in the Skylark: launch to Earth, transit, descent; then back to the station's Main Dock.
        then(5, inWorld, () -> onServer(p -> {
            p.stopRiding();
            SkylarkEntity s = nearestShip(p, com.starhaven.space.ShipClass.SKYLARK);
            if (s == null) return;
            p.startRiding(s, true);
            s.setFuel(1000);
            s.launch(com.starhaven.space.Destination.surface(Planets.EARTH));
        }));
        then(5, inWorld, () -> look(0, 4));
        then(45, inWorld, () -> shot("cp_flight_1_liftoff"));
        then(5, inWorld, () -> look(0, 4));
        then(45, inWorld, () -> shot("cp_flight_2_climb"));
        then(5, inWorld, () -> look(0, 4));
        then(70, inWorld, () -> shot("cp_flight_3_transit"));
        then(5, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.ARRIVING, () -> look(0, 10));
        then(60, inWorld, () -> shot("cp_flight_4_descent"));
        then(5, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.LANDED, () -> look(0, 4));
        then(20, inWorld, () -> shot("cp_flight_5_landed_earth"));
        then(5, inWorld, () -> onServer(p -> {
            if (p.getVehicle() instanceof SkylarkEntity s) {
                var dock = com.starhaven.space.SpaceData.get(p.server).dock(1);
                if (dock != null) s.launch(com.starhaven.space.Destination.dock(dock, Planets.EARTH_ORBIT));
            }
        }));
        then(5, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.ARRIVING && Minecraft.getInstance().player.level().dimension() == Planets.EARTH_ORBIT_KEY,
            () -> look(0, 15));
        then(90, inWorld, () -> shot("cp_flight_6_docking_approach"));
        then(5, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.LANDED, () -> look(0, 4));
        then(20, inWorld, () -> shot("cp_flight_7_docked"));
        // Exit: where does the pilot stand, and is it clear?
        then(5, inWorld, () -> onServer(p -> {
            p.stopRiding();
            boolean clear = p.level().noCollision(p, p.getBoundingBox());
            Starhaven.LOG.info("[clientshot] dismounted at {} clear={}", p.position(), clear);
        }));
        then(20, inWorld, () -> look(-90, 10));
        then(20, inWorld, () -> shot("cp_exit_beside_ship"));
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    private static final class ResourceKeyLevelMoon {
        static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> MOON = Planets.MOON_KEY;
    }

    /** A position inside the station's first room (from the Stage 2 self-test's expectations). */
    private static BlockPos roomLocal(int x, int y, int z) {
        java.util.Properties p = new java.util.Properties();
        try (var r = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("selftest-expect-stage2.properties"))) {
            p.load(r);
        } catch (java.io.IOException e) {
            return BlockPos.ZERO;
        }
        String[] a = p.getProperty("roomMin").split(",\\s*");
        BlockPos min = new BlockPos(Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim()));
        var server = Minecraft.getInstance().getSingleplayerServer();
        var m = com.starhaven.habitat.HabitatManager.get(server.getLevel(Planets.EARTH_ORBIT_KEY)).moduleAt(min);
        return m == null ? min.offset(x, y, z) : com.starhaven.habitat.ModuleLayout.toWorld(m.type, m.rotation, m.min, x, y, z);
    }
}
