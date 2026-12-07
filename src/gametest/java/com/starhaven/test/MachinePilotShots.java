package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.block.FabricatorBlock;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.MachineForms;
import com.starhaven.block.MultiblockMachineBlock;
import com.starhaven.infra.FusionReactor;
import com.starhaven.infra.InfraBlocks;
import com.starhaven.infra.InfraItems;
import com.starhaven.block.BatteryBlock;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelCellBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.construction.AtmosphereControllerBlockEntity;
import com.starhaven.construction.ConstructionBlocks;
import com.starhaven.oxygen.OxygenDistributorBlockEntity;
import com.starhaven.oxygen.OxygenRefillStationBlockEntity;
import com.starhaven.oxygen.OxygenStorageBlock;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 7 (7B pilot) real-client screenshots of the five representative machine models ({@code machine-pilot-shots}
 * marker in build/machinepilot; dev only, {@code -Dstarhaven.clientshot=true}; {@code ./gradlew runMachinePilotShots}
 * under Xvfb on any Overworld save copied to build/machinepilot/saves/pilot). It builds a showroom high in the sky (a
 * daylight deck and a sealed dark room), puts each machine there off and running — running for real: a charged bank
 * powering the Oxygen Generator with water in its slot, pellets and ice around the Fusion Reactor with empty banks to
 * fill, the open-sky wind on the turbine, a craft started at the Fabricator — and shoots each close up from several
 * angles and from an ordinary 6-7 block distance, plus the items in the inventory. Saves
 * {@code screenshots/pilot_<scene>.png}. Optional {@code -Dstarhaven.pilotOnly=<prefix>} limits the scenes. Existing
 * shots are kept (a {@code _later} shot with its scene: delete both to retake). Batch b01 added the top views and
 * their pairs a moment later (the moving parts), the sight-tube close-up, the charging/discharging banks (solar panel on
 * the deck, an Oxygen Generator in the dark room), a state line per shot and an unload/reload round trip. Batch b02:
 * {@code -Dstarhaven.pilotMachines=battery,fuel_cell_generator} (gradle {@code -PpilotMachines=…}) puts only those
 * machines in the showroom (default: the five b01 machines); the Battery charges from a solar panel on the deck and
 * discharges into an Oxygen Generator in the dark room, with a row of five Batteries at charge 0-4 for the gauge; the
 * Fuel Cell Generator burns real canisters into an empty Battery under it, with a vent close-up pair (the fan) and the
 * cell-stack window. Batch b03 ({@code -PpilotMachines=oxygen_storage_tank,large_oxygen_storage_tank,oxygen_distributor,
 * oxygen_refill_station}): the tanks empty (off), half full (on) and full (dark room), plus a row of each at level 0-4;
 * each running Oxygen Distributor is set into the south wall of a small sealed glass room with an Atmosphere Controller,
 * a charged Battery Bank and a full tank behind it, so it really fills that room (its fan from the synced {@code lit});
 * the Suit Refill Station stands on a full tank and refills a suited fake player (the real {@code refill} code path)
 * just before its reel shots, so the reel and the screen flash run from the real refill block event. The revisions of
 * b01/b02 reuse those showrooms; {@code -Dstarhaven.pilotOnly} takes several prefixes separated by commas, and the
 * Fabricator gets a series of top views (the head across the whole bed).
 */
public final class MachinePilotShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;

    /** The day deck (y 200) and the dark room (sealed, no light) along x; bays every 12 blocks. */
    static final int Y = 200, DECK_Z = 0, ROOM_Z = 40;
    static final BlockPos COMPACT = new BlockPos(20, Y, 8);
    static final String[] MACHINES = System.getProperty("starhaven.pilotMachines",
        "battery_bank,oxygen_generator,fusion_reactor,wind_turbine,fabricator").split(",");
    /** Batch b02: the Battery gauge row (charge 0..4), south of the machines on the deck. */
    static final BlockPos GAUGES = new BlockPos(0, Y, 9);
    /** Batch b03: the tank rows (level 0..4), small tanks then large ones, south of the machines on the deck. */
    static final BlockPos TANKS = new BlockPos(0, Y, 9);

    static boolean tank(String name) {
        return name.equals("oxygen_storage_tank") || name.equals("large_oxygen_storage_tank");
    }

    static boolean has(String name) {
        return java.util.Arrays.asList(MACHINES).contains(name);
    }

    static int index(String name) {
        return java.util.Arrays.asList(MACHINES).indexOf(name);
    }

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("machine-pilot-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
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
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++total > 20 * 60 * 25) {
            Starhaven.LOG.error("[pilotshot] giving up after 25 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 3000) {
                Starhaven.LOG.error("[pilotshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[pilotshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        // a "_later" shot belongs to the scene just before it: kept like that scene (delete both to retake the pair)
        if (name.endsWith("_later") && Files.exists(Path.of("screenshots", "pilot_" + name + ".png"))) return;
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "pilot_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[pilotshot] {} -> {}", name, msg.getString()));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean arrived() {
        var pl = Minecraft.getInstance().player;
        Vec3 t = target;
        return pl != null && t != null && pl.position().distanceTo(t) < 0.6;
    }

    // ------------------------------------------------------------------ the showroom

    /** Origin (controller) of machine {@code i}: the off copy, and the running copy 6 blocks east of it. */
    static BlockPos deck(int i, boolean on) {
        return new BlockPos(i * 14 + (on ? 6 : 0), Y, DECK_Z);
    }

    static BlockPos room(int i) {
        return new BlockPos(i * 14 + 6, Y, ROOM_Z);
    }

    private static void fill(ServerLevel l, int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (BlockPos p : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) l.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    private static void build(ServerPlayer p) {
        ServerLevel l = p.server.overworld();
        p.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server);
        p.server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.server);
        l.setWeatherParameters(6000, 0, false, false);
        l.setDayTime(6000);
        int x1 = MACHINES.length * 14 + 4;
        // clear the air, a pale deck with a darker border, a sealed black room
        fill(l, -8, Y - 1, -14, x1, Y + 12, ROOM_Z + 10, Blocks.AIR.defaultBlockState());
        fill(l, -8, Y - 1, -14, x1, Y - 1, 12, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        fill(l, -8, Y - 1, 12, x1, Y - 1, 12, Blocks.GRAY_CONCRETE.defaultBlockState());
        fill(l, -4, Y - 1, ROOM_Z - 8, x1, Y + 8, ROOM_Z + 8, Blocks.BLACK_CONCRETE.defaultBlockState());
        fill(l, -3, Y, ROOM_Z - 7, x1 - 1, Y + 7, ROOM_Z + 7, Blocks.AIR.defaultBlockState());
        fill(l, -3, Y - 1, ROOM_Z - 7, x1 - 1, Y - 1, ROOM_Z + 7, Blocks.GRAY_CONCRETE.defaultBlockState());
        for (int i = 0; i < MACHINES.length; i++) {
            place(l, MACHINES[i], deck(i, false), false);
            place(l, MACHINES[i], deck(i, true), true);
            place(l, MACHINES[i], room(i), true);
        }
        // the compact forms an older save keeps when there is no room (placed by code: default state, not assembled)
        if (has("fusion_reactor")) {
            l.setBlockAndUpdate(COMPACT, InfraBlocks.FUSION_REACTOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
            l.setBlockAndUpdate(COMPACT.east(2), ModBlocks.WIND_TURBINE.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
            l.setBlockAndUpdate(COMPACT.east(4), InfraBlocks.FUSION_REACTOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH)
                .setValue(MultiblockMachineBlock.ASSEMBLED, true));
            MachineForms.FUSION.placeParts(l, COMPACT.east(4), Direction.NORTH);
        }
        // batch b02: five Batteries two blocks apart (not one grid) at charge 0, 1, 2, 3, 4
        if (has("battery")) {
            for (int c = 0; c <= 4; c++) {
                BlockPos b = GAUGES.east(c * 2);
                l.setBlockAndUpdate(b, ModBlocks.BATTERY.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
                if (l.getBlockEntity(b) instanceof BatteryBlockEntity be) be.setStored(be.capacity() * c / 4);
            }
        }
        // batch b03: a row of each tank at level 0, 1, 2, 3, 4 (two blocks apart: separate networks)
        if (has("oxygen_storage_tank") || has("large_oxygen_storage_tank")) {
            Block[] kinds = {ModBlocks.OXYGEN_STORAGE_TANK, ModBlocks.LARGE_OXYGEN_STORAGE_TANK};
            for (int k = 0; k < 2; k++) {
                for (int c = 0; c <= 4; c++) {
                    BlockPos b = TANKS.east(k * 12 + c * 2);
                    l.setBlockAndUpdate(b, kinds[k].defaultBlockState());
                    if (l.getBlockEntity(b) instanceof OxygenStorageBlockEntity t) t.o2Put(t.o2Capacity() * c / 4);
                }
            }
        }
        // rebuilding over an earlier showroom drops the old machines' contents: clear them away
        for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(-10, Y - 2, -16, x1 + 2, Y + 14, ROOM_Z + 12))) e.discard();
        Starhaven.LOG.info("[pilotshot] showroom built");
    }

    /** One machine at {@code at} facing north; {@code on}: give it what it really needs to run. */
    private static void place(ServerLevel l, String name, BlockPos at, boolean on) {
        Direction f = Direction.NORTH;
        switch (name) {
            case "battery_bank" -> {
                l.setBlockAndUpdate(at, ModBlocks.BATTERY_BANK.defaultBlockState().setValue(MachineBlock.FACING, f));
                if (l.getBlockEntity(at) instanceof BatteryBlockEntity b) b.setStored(on ? b.capacity() / 4 : 0);
                if (on) {
                    // energy really moving (the synced flow drives the strap pulses): a solar panel charges the bank on
                    // the deck; in the dark room the bank discharges into a running Oxygen Generator beside it
                    if (at.getZ() < ROOM_Z / 2) {    // the deck (the sealed room is further along z)
                        l.setBlockAndUpdate(at.east(), ModBlocks.SOLAR_PANEL.defaultBlockState());
                    } else {
                        l.setBlockAndUpdate(at.east(), ModBlocks.OXYGEN_GENERATOR.defaultBlockState().setValue(MachineBlock.FACING, f));
                        if (l.getBlockEntity(at) instanceof BatteryBlockEntity b) b.setStored(b.capacity() * 3 / 4);
                        if (l.getBlockEntity(at.east()) instanceof OxygenGeneratorBlockEntity g) g.setItem(OxygenGeneratorBlockEntity.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
                    }
                }
            }
            case "oxygen_generator" -> {
                l.setBlockAndUpdate(at, ModBlocks.OXYGEN_GENERATOR.defaultBlockState().setValue(MachineBlock.FACING, f));
                if (on) {
                    l.setBlockAndUpdate(at.below(), ModBlocks.BATTERY_BANK.defaultBlockState());
                    if (l.getBlockEntity(at.below()) instanceof BatteryBlockEntity b) b.setStored(b.capacity());
                    if (l.getBlockEntity(at) instanceof OxygenGeneratorBlockEntity g) g.setItem(OxygenGeneratorBlockEntity.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
                }
            }
            case "fusion_reactor" -> {
                l.setBlockAndUpdate(at, InfraBlocks.FUSION_REACTOR.defaultBlockState().setValue(MachineBlock.FACING, f)
                    .setValue(MultiblockMachineBlock.ASSEMBLED, true));
                MachineForms.FUSION.placeParts(l, at, f);
                if (on) {
                    // coolant: blue ice under one cell (the bottom side) and behind it (the back side); empty banks
                    // under the other three cells take the output
                    l.setBlockAndUpdate(at.below(), Blocks.BLUE_ICE.defaultBlockState());
                    l.setBlockAndUpdate(at.south(2), Blocks.BLUE_ICE.defaultBlockState());
                    l.setBlockAndUpdate(at.south(2).east(), Blocks.BLUE_ICE.defaultBlockState());
                    for (BlockPos b : new BlockPos[]{at.below().east(), at.below().south(), at.below().south().east()}) {
                        l.setBlockAndUpdate(b, ModBlocks.BATTERY_BANK.defaultBlockState());
                    }
                    if (l.getBlockEntity(at) instanceof FusionReactor r) r.setItem(0, new ItemStack(InfraItems.FUSION_FUEL_PELLET, 4));
                }
            }
            case "wind_turbine" -> {
                l.setBlockAndUpdate(at, ModBlocks.WIND_TURBINE.defaultBlockState().setValue(MachineBlock.FACING, f)
                    .setValue(MultiblockMachineBlock.ASSEMBLED, true));
                MachineForms.WIND.placeParts(l, at, f);
                if (!on) {
                    // a turbine with wind always turns: the "off" one has a roof over it (sheltered: no sky, no wind)
                    fill(l, at.getX() - 1, at.getY() + 4, at.getZ() - 1, at.getX() + 1, at.getY() + 4, at.getZ() + 1, Blocks.WHITE_CONCRETE.defaultBlockState());
                }
            }
            case "fabricator" -> l.setBlockAndUpdate(at, ModBlocks.FABRICATOR.defaultBlockState().setValue(FabricatorBlock.FACING, f));
            case "battery" -> {
                // batch b02: as the bank — charging from a solar panel on the deck, discharging into a running Oxygen
                // Generator in the dark room (the synced flow drives the pulse on the bus strap); the off one is empty
                l.setBlockAndUpdate(at, ModBlocks.BATTERY.defaultBlockState().setValue(MachineBlock.FACING, f));
                if (l.getBlockEntity(at) instanceof BatteryBlockEntity b) b.setStored(on ? b.capacity() / 2 : 0);
                if (on) {
                    if (at.getZ() < ROOM_Z / 2) {
                        l.setBlockAndUpdate(at.east(), ModBlocks.SOLAR_PANEL.defaultBlockState());
                    } else {
                        l.setBlockAndUpdate(at.east(), ModBlocks.OXYGEN_GENERATOR.defaultBlockState().setValue(MachineBlock.FACING, f));
                        if (l.getBlockEntity(at.east()) instanceof OxygenGeneratorBlockEntity g) g.setItem(OxygenGeneratorBlockEntity.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
                    }
                }
            }
            case "fuel_cell_generator" -> {
                // batch b02: burning for real — canisters in its slot and an empty Battery under the floor, linked by a
                // deck plate (a conductor; the grid's batteries are below 90 %, so it starts); the off one has no canister
                l.setBlockAndUpdate(at, ModBlocks.FUEL_CELL_GENERATOR.defaultBlockState().setValue(MachineBlock.FACING, f));
                if (on) {
                    l.setBlockAndUpdate(at.below(), ModBlocks.DECK_PLATING.defaultBlockState());
                    l.setBlockAndUpdate(at.below(2), ModBlocks.BATTERY.defaultBlockState());
                    if (l.getBlockEntity(at) instanceof FuelCellBlockEntity fc) fc.setItem(0, new ItemStack(ModItems.FUEL_CANISTER, 16));
                }
            }
            case "oxygen_storage_tank", "large_oxygen_storage_tank" -> {
                // batch b03: empty (off), half full (the deck's running copy), full (the dark room: the strips glow)
                l.setBlockAndUpdate(at, (name.equals("oxygen_storage_tank") ? ModBlocks.OXYGEN_STORAGE_TANK : ModBlocks.LARGE_OXYGEN_STORAGE_TANK).defaultBlockState());
                if (on && l.getBlockEntity(at) instanceof OxygenStorageBlockEntity t) t.o2Put(at.getZ() < ROOM_Z / 2 ? t.o2Capacity() / 2 : t.o2Capacity());
            }
            case "oxygen_distributor" -> {
                l.setBlockAndUpdate(at, ModBlocks.OXYGEN_DISTRIBUTOR.defaultBlockState().setValue(MachineBlock.FACING, f));
                if (on) vitrine(l, at);
            }
            case "oxygen_refill_station" -> {
                // batch b03: a full tank under it is its network (lit screen); the off one has none
                l.setBlockAndUpdate(at, ModBlocks.OXYGEN_REFILL_STATION.defaultBlockState().setValue(MachineBlock.FACING, f));
                if (on) {
                    l.setBlockAndUpdate(at.below(), ModBlocks.LARGE_OXYGEN_STORAGE_TANK.defaultBlockState());
                    if (l.getBlockEntity(at.below()) instanceof OxygenStorageBlockEntity t) t.o2Put(t.o2Capacity());
                }
            }
            default -> { }
        }
    }

    /**
     * Batch b03: a small sealed room for a running Oxygen Distributor at {@code d} (facing north into it): glass walls and
     * roof over the deck floor, 5 x 3 x 3 inside, north of {@code d}, which sits in its south wall; an Atmosphere
     * Controller in the west wall measures it; a charged Battery Bank behind the distributor powers it and a full tank
     * under it supplies the oxygen. The distributor then fills the room for real (lit, fan running).
     */
    private static void vitrine(ServerLevel l, BlockPos d) {
        BlockState glass = Blocks.GLASS.defaultBlockState();
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 3; y++) for (int z = -4; z <= 0; z++) {
            boolean wall = x == -3 || x == 3 || y == 3 || z == -4 || z == 0;
            BlockPos p = d.offset(x, y, z);
            if (x == 0 && y == 0 && z == 0) continue;                  // the distributor itself
            l.setBlock(p, wall ? glass : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            l.setBlock(p.atY(d.getY() - 1), l.getBlockState(p.atY(d.getY() - 1)).isAir() ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()
                : l.getBlockState(p.atY(d.getY() - 1)), Block.UPDATE_CLIENTS);
        }
        l.setBlockAndUpdate(d.offset(-3, 0, -2), ConstructionBlocks.ATMOSPHERE_CONTROLLER.defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST));
        l.setBlockAndUpdate(d.south(), ModBlocks.BATTERY_BANK.defaultBlockState());
        if (l.getBlockEntity(d.south()) instanceof BatteryBlockEntity b) b.setStored(b.capacity());
        l.setBlockAndUpdate(d.below(), ModBlocks.LARGE_OXYGEN_STORAGE_TANK.defaultBlockState());
        if (l.getBlockEntity(d.below()) instanceof OxygenStorageBlockEntity t) t.o2Put(t.o2Capacity());
    }

    /** Batch b03: refills a suited fake player with an empty suit at the station {@code at} (the real refill path). */
    private static void refill(ServerPlayer p, BlockPos at) {
        ServerLevel l = p.server.overworld();
        if (!(l.getBlockEntity(at) instanceof OxygenRefillStationBlockEntity station)) return;
        var fake = net.fabricmc.fabric.api.entity.FakePlayer.get(l);
        fake.setPos(Vec3.atCenterOf(at.north()));
        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        fake.setAttached(ModAttachments.PLAYER, fake.getAttachedOrCreate(ModAttachments.PLAYER).withSuitOxygen(0));
        Starhaven.LOG.info("[pilotshot] refill at {}: {} (station lit={})", at.toShortString(), station.refill(l, fake).getString(),
            l.getBlockState(at).getValue(MachineBlock.LIT));
    }

    /** Keeps the scene running for the next shot: empty the reactors' banks, restart the fabricators. */
    private static void refresh(ServerPlayer p) {
        ServerLevel l = p.server.overworld();
        if (!has("fusion_reactor")) {
            if (has("battery") || has("fuel_cell_generator")) refreshB02(l);
            refreshB03(l);
            return;
        }
        for (BlockPos at : new BlockPos[]{deck(2, true), room(2)}) {
            for (BlockPos b : new BlockPos[]{at.below().east(), at.below().south(), at.below().south().east()}) {
                if (l.getBlockEntity(b) instanceof BatteryBlockEntity bank) bank.setStored(0);
            }
            if (l.getBlockEntity(at) instanceof FusionReactor r && r.fuel().getCount() < 2) r.setItem(0, new ItemStack(InfraItems.FUSION_FUEL_PELLET, 4));
        }
        for (BlockPos at : new BlockPos[]{deck(4, true), room(4)}) FabricatorBlock.startWork(l, at);
        // keep energy flowing through the running banks and the oxygen generators running (room in their buffers)
        if (l.getBlockEntity(deck(0, true)) instanceof BatteryBlockEntity b && b.stored() > b.capacity() * 9 / 10) b.setStored(b.capacity() / 4);
        if (l.getBlockEntity(room(0)) instanceof BatteryBlockEntity b && b.stored() < b.capacity() / 5) b.setStored(b.capacity() * 3 / 4);
        for (BlockPos at : new BlockPos[]{deck(1, true), room(1), room(0).east()}) {
            if (l.getBlockEntity(at) instanceof OxygenGeneratorBlockEntity g) {
                g.o2Take(OxygenGeneratorBlockEntity.BUFFER);
                if (g.water() < 4) g.setItem(OxygenGeneratorBlockEntity.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
            }
        }
        // what the animated parts are driven by, for the record
        StringBuilder sb = new StringBuilder("[pilotshot] state:");
        for (BlockPos at : new BlockPos[]{deck(0, true), room(0)}) {
            if (l.getBlockEntity(at) instanceof BatteryBlockEntity b) sb.append(" bank flow=").append(b.flow()).append(" stored=").append(b.stored());
        }
        for (BlockPos at : new BlockPos[]{deck(1, true), room(1), room(0).east()}) {
            if (l.getBlockEntity(at) instanceof OxygenGeneratorBlockEntity g) sb.append(" o2gen ").append(g.status()).append(" lit=").append(l.getBlockState(at).getValue(MachineBlock.LIT));
        }
        for (BlockPos at : new BlockPos[]{deck(2, true), room(2)}) {
            if (l.getBlockEntity(at) instanceof FusionReactor r) sb.append(" reactor lit=").append(l.getBlockState(at).getValue(MachineBlock.LIT)).append(" load=").append(r.load());
        }
        Starhaven.LOG.info(sb.toString());
    }

    /** Batch b02 showroom: keep the Batteries' energy moving and the Fuel Cells burning; log what drives the parts. */
    private static void refreshB02(ServerLevel l) {
        StringBuilder sb = new StringBuilder("[pilotshot] state:");
        int bi = index("battery"), fi = index("fuel_cell_generator");
        if (bi >= 0) {
            if (l.getBlockEntity(deck(bi, true)) instanceof BatteryBlockEntity b && b.stored() > b.capacity() * 7 / 8) b.setStored(b.capacity() / 2);
            if (l.getBlockEntity(room(bi)) instanceof BatteryBlockEntity b && b.stored() < b.capacity() / 8) b.setStored(b.capacity() / 2);
            if (l.getBlockEntity(room(bi).east()) instanceof OxygenGeneratorBlockEntity g) {
                g.o2Take(OxygenGeneratorBlockEntity.BUFFER);
                if (g.water() < 4) g.setItem(OxygenGeneratorBlockEntity.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
            }
            for (BlockPos at : new BlockPos[]{deck(bi, false), deck(bi, true), room(bi)}) {
                if (l.getBlockEntity(at) instanceof BatteryBlockEntity b) sb.append(" battery flow=").append(b.flow())
                    .append(" charge=").append(l.getBlockState(at).getValue(BatteryBlock.CHARGE));
            }
            sb.append(" gauges=");
            for (int c = 0; c <= 4; c++) sb.append(l.getBlockState(GAUGES.east(c * 2)).getValue(BatteryBlock.CHARGE));
        }
        if (fi >= 0) {
            for (BlockPos at : new BlockPos[]{deck(fi, false), deck(fi, true), room(fi)}) {
                if (l.getBlockEntity(at.below(2)) instanceof BatteryBlockEntity b && b.stored() > b.capacity() / 2) b.setStored(0);
                if (l.getBlockEntity(at) instanceof FuelCellBlockEntity fc && !at.equals(deck(fi, false)) && fc.getItem(0).getCount() < 8) {
                    fc.setItem(0, new ItemStack(ModItems.FUEL_CANISTER, 16));
                }
                if (l.getBlockEntity(at) instanceof FuelCellBlockEntity fc) sb.append(" fuelcell lit=")
                    .append(l.getBlockState(at).getValue(MachineBlock.LIT)).append(" canisters=").append(fc.getItem(0).getCount());
            }
        }
        Starhaven.LOG.info(sb.toString());
    }

    /** Batch b03 showroom: keep the distributors powered and supplied; log what drives the parts. */
    private static void refreshB03(ServerLevel l) {
        StringBuilder sb = new StringBuilder("[pilotshot] state b03:");
        for (String t : new String[]{"oxygen_storage_tank", "large_oxygen_storage_tank"}) {
            int i = index(t);
            if (i < 0) continue;
            sb.append(' ').append(t).append(" level=");
            for (BlockPos at : new BlockPos[]{deck(i, false), deck(i, true), room(i)}) sb.append(l.getBlockState(at).getValue(OxygenStorageBlock.LEVEL));
        }
        if (has("oxygen_storage_tank") || has("large_oxygen_storage_tank")) {
            sb.append(" rows=");
            for (int k = 0; k < 2; k++) for (int c = 0; c <= 4; c++) sb.append(l.getBlockState(TANKS.east(k * 12 + c * 2)).getValue(OxygenStorageBlock.LEVEL));
        }
        int di = index("oxygen_distributor");
        if (di >= 0) {
            for (BlockPos at : new BlockPos[]{deck(di, false), deck(di, true), room(di)}) {
                if (l.getBlockEntity(at.south()) instanceof BatteryBlockEntity b && b.stored() < b.capacity() / 2) b.setStored(b.capacity());
                if (l.getBlockEntity(at) instanceof OxygenDistributorBlockEntity d) sb.append(" distributor ").append(d.status())
                    .append(" lit=").append(l.getBlockState(at).getValue(MachineBlock.LIT));
                if (l.getBlockEntity(at.offset(-3, 0, -2)) instanceof AtmosphereControllerBlockEntity c && c.last() != null) {
                    sb.append(" room=").append(c.last().kind());
                }
            }
        }
        int ri = index("oxygen_refill_station");
        if (ri >= 0) {
            for (BlockPos at : new BlockPos[]{deck(ri, false), deck(ri, true), room(ri)}) {
                if (l.getBlockEntity(at.below()) instanceof OxygenStorageBlockEntity t) t.o2Put(t.o2Capacity());
                sb.append(" refill lit=").append(l.getBlockState(at).getValue(MachineBlock.LIT));
            }
        }
        Starhaven.LOG.info(sb.toString());
    }

    // ------------------------------------------------------------------ cameras

    private record Cam(Vec3 eye, float yaw, float pitch) {}

    private static Cam look(Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new Cam(eye, yaw, pitch);
    }

    /** Centre of a machine at origin {@code o} (north-facing): multi-block machines extend east/south/up. */
    static Vec3 centre(String name, BlockPos o) {
        return switch (name) {
            case "fusion_reactor" -> Vec3.atLowerCornerOf(o).add(1, 1, 1);
            case "wind_turbine" -> Vec3.atLowerCornerOf(o).add(0.5, 1.7, 0.5);
            default -> Vec3.atLowerCornerOf(o).add(0.5, 0.45, 0.5);
        };
    }

    /** Camera eye offsets (from the centre) for close-ups; scaled by the machine's size. */
    static double size(String name) {
        return switch (name) {
            case "fusion_reactor" -> 1.9;
            case "wind_turbine" -> 2.2;
            default -> 1.0;
        };
    }

    /** {@code -Dstarhaven.pilotOnly=<prefix>[,<prefix>…]}: only the scenes whose names start with one of them. */
    static boolean wanted(String name) {
        String only = System.getProperty("starhaven.pilotOnly", "");
        if (only.isEmpty()) return true;
        for (String p : only.split(",")) if (!p.isEmpty() && name.startsWith(p)) return true;
        return false;
    }

    /** A later shot of the scene just before (kept with it; skipped when that scene is not wanted). */
    private void later(int delay, String name) {
        if (wanted(name)) then(delay, MachinePilotShots::inWorld, () -> shot(name));
    }

    private void scene(String name, Vec3 eye, Vec3 at, boolean refresh, int settle) {
        if (!wanted(name)) return;
        if (Files.exists(Path.of("screenshots", "pilot_" + name + ".png"))) return;
        Cam c = look(eye, at);
        then(5, MachinePilotShots::inWorld, () -> onServer(p -> {
            Vec3 feet = c.eye().subtract(0, p.getEyeHeight(), 0);
            target = feet;
            p.teleportTo(p.server.overworld(), feet.x, feet.y, feet.z, c.yaw(), c.pitch());
            if (refresh) refresh(p);
        }));
        then(settle, MachinePilotShots::arrived, () -> {
            var pl = Minecraft.getInstance().player;
            pl.setYRot(c.yaw());
            pl.setXRot(c.pitch());
        });
        then(12, MachinePilotShots::inWorld, () -> shot(name));
    }

    /**
     * Batch b03: a scene at the Suit Refill Station {@code station}: once the camera is there, a real refill (the block
     * event reaches the client), the shot {@code ticks} later (the reel mid-turn, the flash) and its pair
     * {@code laterTicks} after that.
     */
    private void refillScene(String name, Vec3 eye, Vec3 at, BlockPos station, int ticks, int laterTicks) {
        if (!wanted(name) || Files.exists(Path.of("screenshots", "pilot_" + name + ".png"))) return;
        Cam c = look(eye, at);
        then(5, MachinePilotShots::inWorld, () -> onServer(p -> {
            Vec3 feet = c.eye().subtract(0, p.getEyeHeight(), 0);
            target = feet;
            p.teleportTo(p.server.overworld(), feet.x, feet.y, feet.z, c.yaw(), c.pitch());
            refresh(p);
        }));
        then(40, MachinePilotShots::arrived, () -> {
            var pl = Minecraft.getInstance().player;
            pl.setYRot(c.yaw());
            pl.setXRot(c.pitch());
        });
        then(30, MachinePilotShots::inWorld, () -> onServer(p -> refill(p, station)));
        then(ticks, MachinePilotShots::inWorld, () -> shot(name));
        later(laterTicks, name + "_later");
    }

    private void plan() {
        then(80, MachinePilotShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
            build(p);
            target = new Vec3(30, Y + 6, -10);
            p.teleportTo(p.server.overworld(), 30, Y + 6, -10, 0, 30);
        }));
        then(20, MachinePilotShots::inWorld, () -> {
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.fov().set(70);
        });
        // let the machines settle into their real states (lit, charge bars, water, rotor up to speed)
        then(200, MachinePilotShots::arrived, () -> onServer(MachinePilotShots::refresh));
        then(60, MachinePilotShots::inWorld, () -> onServer(MachinePilotShots::refresh));

        // the whole deck
        Vec3 mid = new Vec3(MACHINES.length * 7, Y + 0.8, DECK_Z);
        scene("overview_day", mid.add(-6, 7, -16), mid.add(0, 0, 1), true, 50);
        for (int i = 0; i < MACHINES.length; i++) {
            String m = MACHINES[i];
            double k = size(m);
            Vec3 off = centre(m, deck(i, false)), on = centre(m, deck(i, true));
            // close-ups, daylight: off (front) and running (front, front-left high, back-right, side)
            scene(m + "_day_off_front", off.add(-0.3 * k, 0.6 * k, -1.6 * k), off, true, 40);
            scene(m + "_day_on_front", on.add(-0.3 * k, 0.6 * k, -1.6 * k), on, true, 40);
            scene(m + "_day_on_left", on.add(-1.3 * k, 1.0 * k, -1.2 * k), on, true, 40);
            scene(m + "_day_on_back", on.add(1.35 * k, 0.8 * k, 1.45 * k), on, true, 40);
            scene(m + "_day_on_side", on.add(1.7 * k, 0.25 * k, -0.15 * k), on, true, 40);
            if (m.equals("wind_turbine")) {
                Vec3 hub = Vec3.atLowerCornerOf(deck(i, true)).add(0.5, 2.55, 0.1);
                scene(m + "_day_on_rotor", hub.add(-1.1, 0.35, -2.2), hub, true, 40);
                // motion proof: the same camera a quarter second later (the rotor has turned; the sheltered one has not)
                later(5, m + "_day_on_rotor_later");
                Vec3 hubOff = Vec3.atLowerCornerOf(deck(i, false)).add(0.5, 2.55, 0.1);
                scene(m + "_day_off_rotor", hubOff.add(-1.1, 0.35, -2.2), hubOff, true, 40);
                later(5, m + "_day_off_rotor_later");
            }
            if (m.equals("fabricator")) later(10, m + "_day_on_side_later");
            if (!m.equals("wind_turbine")) {
                // batch b01: from above (the strap pulses, the gas in the sight tube, the rings, the print on the bed),
                // and the same camera a second later (the parts have moved; the print has grown a layer)
                scene(m + "_day_on_top", on.add(-0.35 * k, 1.25 * k, -0.75 * k), on.add(0, 0.25 * k, 0), true, 30);
                later(20, m + "_day_on_top_later");
                scene(m + "_day_off_top", off.add(-0.35 * k, 1.25 * k, -0.75 * k), off.add(0, 0.25 * k, 0), true, 30);
            }
            if (m.equals("oxygen_generator")) {
                // the gas bubbles in the sight tube (x 6..8.5, y 13.75, z 12.75 px): close, from behind and above
                Vec3 tube = Vec3.atLowerCornerOf(deck(i, true)).add(7.25 / 16, 13.75 / 16, 12.75 / 16);
                scene(m + "_day_on_tube", tube.add(-0.35, 0.45, 0.75), tube, true, 30);
                later(4, m + "_day_on_tube_later");
            }
            // ordinary viewing distance (6-7 blocks, eye height above the deck)
            Vec3 pair = off.add(on).scale(0.5);
            scene(m + "_day_distance", new Vec3(pair.x - 2.0, Y + 1.62, pair.z - 6.5 - (k - 1)), pair, true, 40);
            // the sealed dark room: lamps, displays, plasma glow (emissive parts only)
            Vec3 r = centre(m, room(i));
            scene(m + "_dark_front", r.add(-0.45 * k, 0.6 * k, -1.7 * k), r, true, 40);
            scene(m + "_dark_distance", new Vec3(r.x - 1.5, Y + 1.62, r.z - 6.2), r, true, 40);
            if (m.equals("fuel_cell_generator")) {
                // batch b02: the exhaust fan under the louvred cap (pivot 8, 15, 8 px) and the cell-stack window (west side)
                Vec3 vent = Vec3.atLowerCornerOf(deck(i, true)).add(0.5, 15.5 / 16, 0.5);
                scene(m + "_day_on_vent", vent.add(-0.25, 0.55, -0.35), vent, true, 30);
                later(3, m + "_day_on_vent_later");
                Vec3 offVent = Vec3.atLowerCornerOf(deck(i, false)).add(0.5, 15.5 / 16, 0.5);
                scene(m + "_day_off_vent", offVent.add(-0.25, 0.55, -0.35), offVent, true, 30);
                later(3, m + "_day_off_vent_later");
                Vec3 stackW = Vec3.atLowerCornerOf(deck(i, true)).add(2.0 / 16, 7.75 / 16, 0.5);
                scene(m + "_day_on_window", stackW.add(-0.95, 0.2, -0.25), stackW, true, 30);
            }
            if (m.equals("battery")) {
                // batch b02: the bus strap close up (the pulse runs along it), then the gauges at 0-4 from 6 blocks
                Vec3 strap = Vec3.atLowerCornerOf(deck(i, true)).add(8.0 / 16, 15.25 / 16, 4.75 / 16);
                scene(m + "_day_on_strap", strap.add(-0.2, 0.45, -0.55), strap, true, 30);
                later(4, m + "_day_on_strap_later");
                Vec3 row = Vec3.atLowerCornerOf(GAUGES).add(4.5, 0.45, 0.5);
                scene(m + "_gauges_6_blocks", new Vec3(row.x, Y + 1.62, row.z - 6.0), row, true, 40);
                scene(m + "_gauges_close", row.add(0, 0.5, -2.6), row, true, 40);
            }
            if (m.equals("battery_bank") || m.equals("battery")) {
                // discharging into the Oxygen Generator beside it: the pulses glow on the straps in the dark
                scene(m + "_dark_top", r.add(-0.35, 1.25, -0.75), r.add(0, 0.25, 0), true, 30);
                later(10, m + "_dark_top_later");
            }
            if (m.equals("fabricator")) {
                // b01 r2: the head sweeps the whole bed (x 4.5..11.5 px): through the front glass, under the display
                // (the roof is solid), six shots 4 ticks apart (a sweep takes about 15 ticks one way); a short settle,
                // so all six fall inside the 60 ticks of work the refresh starts
                Vec3 bed = Vec3.atLowerCornerOf(deck(i, true)).add(0.5, 9.0 / 16, 0.5);
                scene(m + "_day_on_bed_0", bed.add(0, 0.1, -0.85), bed, true, 8);
                for (int s = 1; s <= 5; s++) later(4, m + "_day_on_bed_" + s + "_later");
            }
            if (m.equals("oxygen_storage_tank")) {
                // batch b03: both rows of tanks at level 0-4 (small x 0..8, large x 12..20), from 6 blocks and close
                Vec3 rows = Vec3.atLowerCornerOf(TANKS).add(10.5, 0.5, 0.5);
                scene("tanks_levels_6_blocks", new Vec3(rows.x, Y + 1.62, rows.z - 7.5), rows, true, 40);
                Vec3 small = Vec3.atLowerCornerOf(TANKS).add(4.5, 0.5, 0.5), large = Vec3.atLowerCornerOf(TANKS).add(16.5, 0.5, 0.5);
                scene("tanks_levels_small_close", small.add(0, 0.6, -3.2), small, true, 40);
                scene("tanks_levels_large_close", large.add(0, 0.6, -3.2), large, true, 40);
            }
            if (tank(m)) {
                // the sight strip (x 3.5..4.75, y 5.5..10.85 px on the front) close up: half full by day, full in the dark
                Vec3 strip = Vec3.atLowerCornerOf(deck(i, true)).add(4.0 / 16, 8.0 / 16, 0);
                scene(m + "_day_on_strip", strip.add(-0.25, 0.15, -0.75), strip, true, 30);
                Vec3 stripDark = Vec3.atLowerCornerOf(room(i)).add(4.0 / 16, 8.0 / 16, 0);
                scene(m + "_dark_strip", stripDark.add(-0.25, 0.15, -0.75), stripDark, true, 30);
            }
            if (m.equals("oxygen_distributor")) {
                // batch b03: the impeller behind the grille (pivot 8, 8, 1.5 px) close up, running and idle, each with its pair
                Vec3 fan = Vec3.atLowerCornerOf(deck(i, true)).add(0.5, 0.5, 1.5 / 16);
                scene(m + "_day_on_fan", fan.add(-0.12, 0.08, -0.55), fan, true, 30);
                later(3, m + "_day_on_fan_later");
                Vec3 offFan = Vec3.atLowerCornerOf(deck(i, false)).add(0.5, 0.5, 1.5 / 16);
                scene(m + "_day_off_fan", offFan.add(-0.12, 0.08, -0.55), offFan, true, 30);
                later(3, m + "_day_off_fan_later");
            }
            if (m.equals("oxygen_refill_station")) {
                // batch b03: a real refill just before each pair — the reel mid-turn and the screen flash, then later
                Vec3 reel = Vec3.atLowerCornerOf(deck(i, true)).add(14.5 / 16, 0.5, 0.5);
                refillScene(m + "_day_refill_reel", reel.add(0.8, 0.3, -0.5), reel, deck(i, true), 4, 6);
                Vec3 screen = Vec3.atLowerCornerOf(deck(i, true)).add(0.5, 11.75 / 16, 1.5 / 16);
                refillScene(m + "_day_refill_screen", screen.add(-0.2, 0.05, -0.7), screen, deck(i, true), 3, 12);
                Vec3 screenDark = Vec3.atLowerCornerOf(room(i)).add(0.5, 11.75 / 16, 1.5 / 16);
                refillScene(m + "_dark_refill_screen", screenDark.add(-0.2, 0.05, -0.7), screenDark, room(i), 3, 12);
                Vec3 reelDark = Vec3.atLowerCornerOf(room(i)).add(14.5 / 16, 0.5, 0.5);
                refillScene(m + "_dark_refill_reel", reelDark.add(0.8, 0.3, -0.5), reelDark, room(i), 5, 5);
            }
        }
        // unload and reload: away beyond view and simulation distance, back, the whole deck again (the idle machines'
        // moving parts must stand where the baked models expect them; batch b01)
        then(5, MachinePilotShots::inWorld, () -> onServer(p -> {
            target = new Vec3(4000, Y + 6, 4000);
            p.teleportTo(p.server.overworld(), 4000, Y + 6, 4000, 0, 30);
        }));
        then(200, MachinePilotShots::arrived, () -> Starhaven.LOG.info("[pilotshot] away, chunks unloaded"));
        scene("overview_day_reloaded", mid.add(-6, 7, -16), mid.add(0, 0, 1), true, 80);
        if (has("fusion_reactor")) {
            // compact (old-save) forms next to an assembled reactor
            Vec3 cm = Vec3.atLowerCornerOf(COMPACT).add(2.5, 0.6, 0.5);
            scene("compact_forms", cm.add(-1.5, 1.4, -4.2), cm, true, 40);
        }
        if (has("wind_turbine")) {
            // the turbine at night under the open sky (it only runs outdoors)
            then(5, MachinePilotShots::inWorld, () -> onServer(p -> p.server.overworld().setDayTime(18000)));
            scene("wind_turbine_night", centre("wind_turbine", deck(index("wind_turbine"), true)).add(-3.5, 1.2, -6.5),
                centre("wind_turbine", deck(index("wind_turbine"), true)), false, 60);
            then(5, MachinePilotShots::inWorld, () -> onServer(p -> p.server.overworld().setDayTime(6000)));
        }
        // the items in a survival inventory
        then(10, MachinePilotShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(ModItems.BATTERY_BANK, 4));
            p.getInventory().add(new ItemStack(ModItems.OXYGEN_GENERATOR, 2));
            p.getInventory().add(new ItemStack(InfraItems.FUSION_REACTOR, 1));
            p.getInventory().add(new ItemStack(ModItems.WIND_TURBINE, 3));
            p.getInventory().add(new ItemStack(ModItems.FABRICATOR, 1));
            p.getInventory().add(new ItemStack(ModItems.BATTERY, 2));
            p.getInventory().add(new ItemStack(ModItems.SOLAR_PANEL, 6));
            p.getInventory().add(new ItemStack(ModItems.FUEL_CELL_GENERATOR, 2));
            p.getInventory().add(new ItemStack(ModItems.OXYGEN_STORAGE_TANK, 4));          // batch b03
            p.getInventory().add(new ItemStack(ModItems.LARGE_OXYGEN_STORAGE_TANK, 2));
            p.getInventory().add(new ItemStack(ModItems.OXYGEN_DISTRIBUTOR, 2));
            p.getInventory().add(new ItemStack(ModItems.OXYGEN_REFILL_STATION, 3));
            target = new Vec3(20.5, Y, -6.5);
            p.teleportTo(p.server.overworld(), 20.5, Y, -6.5, 0, 10);
        }));
        then(40, MachinePilotShots::inWorld, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.hideGui = false;
            mc.options.guiScale().set(4);
            mc.resizeDisplay();
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        });
        then(30, MachinePilotShots::inWorld, () -> shot("items_inventory"));
        then(10, MachinePilotShots::inWorld, () -> Minecraft.getInstance().setScreen(null));
        // the night shot needs night: set it just before (kept last but one)
        then(10, MachinePilotShots::inWorld, () -> Minecraft.getInstance().stop());
    }
}
