package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.equipment.EquipmentItems;
import com.starhaven.equipment.SuitSeal;
import com.starhaven.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 7D equipment in a real client ({@code equipment-shots} marker in build/equipmentshots, any world as
 * saves/equipment; dev only, {@code -Dstarhaven.clientshot=true}; {@code ./gradlew runEquipmentShots} under Xvfb). It
 * builds a small stage at 7400, 7400 in the Overworld and shoots, all SPOILER material (copied to
 * docs/screenshots/spoilers/equipment/, never the public set): every family's armour on a player model from the front,
 * side and back, the six families side by side, each tool held in first person and the family tool held in third
 * person, the inventory with every icon, and a Smithing Table sealing a piece with a spacesuit piece.
 */
public final class EquipmentShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static final int X = 7400, Z = 7400;
    private static int y0;
    private static volatile boolean built;
    private static final String[] FAMILIES = {"titanium", "infernite", "ferrite", "abyssal", "cryo", "verdant"};
    private static final String[] TOOL = {"titanium_pickaxe", "infernite_pickaxe", "ferrite_pickaxe", "abyssal_pickaxe", "cryo_sword", "verdant_hoe"};

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("equipment-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        // stand-ins are client-only entities: hold their facing every tick (nothing on the server turns them)
        ClientTickEvents.START_CLIENT_TICK.register(mc -> STAND_INS.forEach(r -> face(r, YAW.getOrDefault(r, 180f))));
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private void then(int delay, Runnable action) {
        then(delay, EquipmentShots::inWorld, action);
    }

    private void tick(Minecraft mc) {
        if (mc.screen != null && mc.level == null) {
            String skip = Component.translatable("selectWorld.backupJoinSkipButton").getString();
            for (var child : mc.screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(skip)) {
                    b.onPress();
                    return;
                }
            }
        }
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++total > 20 * 60 * 12) {
            Starhaven.LOG.error("[equipmentshot] giving up after 12 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 900) {
                Starhaven.LOG.error("[equipmentshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[equipmentshot] step failed", t);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "eq_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[equipmentshot] {} -> {}", name, msg.getString()));
    }

    private static Item item(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Starhaven.id(path));
    }

    private static ItemStack piece(String fam, String piece) {
        Item i = item(fam + "_" + piece);
        return i == net.minecraft.world.item.Items.AIR ? ItemStack.EMPTY : new ItemStack(i);
    }

    private static void viewFrom(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - (y + 1.62), dz = tz - z;      // from the eye, not the feet
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        p.teleportTo(p.serverLevel(), X + x, y0 + y, Z + z, yaw, pitch);
    }

    private static final List<RemotePlayer> STAND_INS = new ArrayList<>();
    private static final java.util.Map<RemotePlayer, Float> YAW = new java.util.HashMap<>();

    /** A client-only player model wearing a family's armour and holding its tool, facing north (toward the camera). */
    private static void standIn(int index, String fam, double x, double z, float yaw) {
        var mc = Minecraft.getInstance();
        var r = new RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(
            ("starhaven-equipment-" + fam).getBytes()), "Explorer"));
        r.setId(-6100 - index);
        r.moveTo(X + x, y0, Z + z, yaw, 0);
        r.setYHeadRot(yaw);
        r.yBodyRot = yaw;
        r.yBodyRotO = yaw;
        r.yHeadRotO = yaw;
        r.setItemSlot(EquipmentSlot.HEAD, piece(fam, "helmet"));
        r.setItemSlot(EquipmentSlot.CHEST, piece(fam, "chestplate"));
        r.setItemSlot(EquipmentSlot.LEGS, piece(fam, "leggings"));
        r.setItemSlot(EquipmentSlot.FEET, piece(fam, "boots"));
        r.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item(TOOL[index])));
        mc.level.addEntity(r);
        STAND_INS.add(r);
        face(r, yaw);
    }

    private static void face(RemotePlayer r, float yaw) {
        YAW.put(r, yaw);
        r.setYRot(yaw);
        r.yRotO = yaw;
        r.setYHeadRot(yaw);
        r.yHeadRotO = yaw;
        r.yBodyRot = yaw;
        r.yBodyRotO = yaw;
    }

    private static void clearStandIns() {
        var mc = Minecraft.getInstance();
        for (var r : STAND_INS) mc.level.removeEntity(r.getId(), Entity.RemovalReason.DISCARDED);
        STAND_INS.clear();
        YAW.clear();
    }

    private static void fill(ServerLevel l, int x0, int y0r, int z0, int x1, int y1r, int z1, Block b) {
        for (int x = x0; x <= x1; x++) for (int y = y0r; y <= y1r; y++) for (int z = z0; z <= z1; z++) {
            l.setBlock(new BlockPos(X + x, y0 + y, Z + z), b.defaultBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------ the stage

    private static void build(ServerPlayer p) {
        ServerLevel l = p.server.overworld();
        l.setDayTime(6000);
        l.setWeatherParameters(20000, 0, false, false);
        for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) l.getChunk((X >> 4) + cx, (Z >> 4) + cz);
        y0 = l.getHeight(Heightmap.Types.MOTION_BLOCKING, X, Z) + 1;
        fill(l, -16, -3, -16, 16, -1, 16, Blocks.SMOOTH_STONE);
        fill(l, -16, 0, -16, 16, 14, 16, Blocks.AIR);
        fill(l, -16, -1, -16, 16, -1, 16, Blocks.POLISHED_ANDESITE);
        fill(l, -16, 0, 6, 16, 8, 6, Blocks.LIGHT_GRAY_CONCRETE);                 // a plain backdrop behind the row
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.getAbilities().invulnerable = true;
        p.onUpdateAbilities();
        p.getInventory().clearContent();
        p.teleportTo(l, X + 0.5, y0 + 2, Z - 6.5, 0, 10);
        built = true;
    }

    private static boolean ready() {
        var mc = Minecraft.getInstance();
        if (!built || mc.player == null || mc.level == null) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!mc.level.getChunkSource().hasChunk((X >> 4) + dx, (Z >> 4) + dz)) return false;
        }
        return Math.abs(mc.player.getX() - X) < 40;
    }

    private static void gui(boolean visible) {
        Minecraft.getInstance().options.hideGui = !visible;
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(60, () -> onServer(EquipmentShots::build));
        then(60, EquipmentShots::ready, () -> { gui(false); camera(CameraType.FIRST_PERSON); });
        // the six families side by side, front and back (row along x at z = 2, facing north)
        then(5, () -> {
            for (int i = 0; i < FAMILIES.length; i++) standIn(i, FAMILIES[i], -6.25 + i * 2.5, 2.5, 180f);
        });
        then(5, () -> onServer(p -> viewFrom(p, 0.0, 0.2, -5.5, 0.0, 1.0, 2.5)));
        then(40, () -> shot("lineup_front"));
        then(5, () -> STAND_INS.forEach(r -> face(r, 0)));
        then(30, () -> shot("lineup_back"));
        then(5, EquipmentShots::clearStandIns);
        // each family close: front, side, back
        for (int i = 0; i < FAMILIES.length; i++) {
            int k = i;
            String fam = FAMILIES[i];
            then(5, () -> standIn(k, fam, 0.5, 2.5, 180f));
            then(5, () -> onServer(p -> viewFrom(p, 0.5, 0.0, -0.6, 0.5, 1.05, 2.5)));
            then(30, () -> shot(fam + "_front"));
            then(5, () -> onServer(p -> viewFrom(p, -2.6, 0.0, 2.5, 0.5, 1.05, 2.5)));
            then(30, () -> shot(fam + "_side"));
            then(5, () -> face(STAND_INS.getFirst(), 0));
            then(5, () -> onServer(p -> viewFrom(p, 0.5, 0.0, -0.6, 0.5, 1.05, 2.5)));
            then(30, () -> shot(fam + "_back"));
            then(5, EquipmentShots::clearStandIns);
        }
        // tools held in first person, every one of them (the hand is only drawn with the GUI on)
        then(5, () -> { gui(true); onServer(p -> viewFrom(p, 0.5, 0.0, -3.0, 0.5, 0.6, 3.0)); });
        for (Item tool : EquipmentItems.all()) {
            if (tool instanceof net.minecraft.world.item.ArmorItem || tool == EquipmentItems.SUIT_SEAL_KIT) continue;
            String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(tool).getPath();
            then(5, () -> onServer(p -> p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(tool))));
            then(25, () -> shot("held_fp_" + name));
        }
        // third person, wearing each family and holding its tool
        then(5, () -> gui(false));
        for (int i = 0; i < FAMILIES.length; i++) {
            String fam = FAMILIES[i], tool = TOOL[i];
            then(5, () -> onServer(p -> {
                p.setItemSlot(EquipmentSlot.HEAD, piece(fam, "helmet"));
                p.setItemSlot(EquipmentSlot.CHEST, piece(fam, "chestplate"));
                p.setItemSlot(EquipmentSlot.LEGS, piece(fam, "leggings"));
                p.setItemSlot(EquipmentSlot.FEET, piece(fam, "boots"));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item(tool)));
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                viewFrom(p, 0.5, 0.0, -2.0, 0.5, 0.8, -8.0);
            }));
            then(25, () -> camera(CameraType.THIRD_PERSON_FRONT));
            then(25, () -> shot("held_3p_front_" + fam));
            then(5, () -> camera(CameraType.THIRD_PERSON_BACK));
            then(25, () -> shot("held_3p_back_" + fam));
            then(5, () -> camera(CameraType.FIRST_PERSON));
        }
        // the inventory with every icon
        then(5, () -> onServer(p -> {
            p.getInventory().clearContent();
            p.setGameMode(GameType.SURVIVAL);
            for (Item i : EquipmentItems.all()) p.getInventory().add(new ItemStack(i));
        }));
        then(20, () -> { gui(true); Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)); });
        then(20, () -> shot("inventory_icons"));
        then(5, () -> Minecraft.getInstance().setScreen(null));
        // a Smithing Table sealing a helmet with the spacesuit helmet
        then(5, () -> onServer(p -> {
            p.getInventory().clearContent();
            p.openMenu(new SimpleMenuProvider((id, inv, pl) -> {
                SmithingMenu menu = new SmithingMenu(id, inv, ContainerLevelAccess.create(p.serverLevel(), BlockPos.containing(p.position()))) {
                    @Override
                    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                        return true;
                    }
                };
                menu.getSlot(0).set(new ItemStack(EquipmentItems.SUIT_SEAL_KIT));
                menu.getSlot(1).set(new ItemStack(EquipmentItems.TITANIUM_HELMET));
                menu.getSlot(2).set(new ItemStack(ModItems.SPACESUIT_HELMET));
                menu.slotsChanged(menu.getSlot(0).container);
                Starhaven.LOG.info("[equipmentshot] smithing result: {} sealed={}", menu.getSlot(3).getItem(), SuitSeal.sealed(menu.getSlot(3).getItem()));
                return menu;
            }, Component.translatable("container.upgrade")));
        }));
        then(30, () -> shot("smithing_seal"));
        then(5, () -> Minecraft.getInstance().setScreen(null));
        then(20, () -> Minecraft.getInstance().stop());
    }
}
