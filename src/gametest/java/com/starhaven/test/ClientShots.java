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
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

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
        if (++total > 20 * 60 * 12) {
            Starhaven.LOG.error("[clientshot] giving up after 12 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) return;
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
}
