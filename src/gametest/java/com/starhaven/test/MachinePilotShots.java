package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.block.FabricatorBlock;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.MachineForms;
import com.starhaven.block.MultiblockMachineBlock;
import com.starhaven.infra.FusionReactor;
import com.starhaven.infra.InfraBlocks;
import com.starhaven.infra.InfraItems;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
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
 * the deck, an Oxygen Generator in the dark room), a state line per shot and an unload/reload round trip.
 */
public final class MachinePilotShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;

    /** The day deck (y 200) and the dark room (sealed, no light) along x; bays every 12 blocks. */
    static final int Y = 200, DECK_Z = 0, ROOM_Z = 40;
    static final BlockPos COMPACT = new BlockPos(20, Y, 8);
    static final String[] MACHINES = {"battery_bank", "oxygen_generator", "fusion_reactor", "wind_turbine", "fabricator"};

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
        l.setBlockAndUpdate(COMPACT, InfraBlocks.FUSION_REACTOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        l.setBlockAndUpdate(COMPACT.east(2), ModBlocks.WIND_TURBINE.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        l.setBlockAndUpdate(COMPACT.east(4), InfraBlocks.FUSION_REACTOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH)
            .setValue(MultiblockMachineBlock.ASSEMBLED, true));
        MachineForms.FUSION.placeParts(l, COMPACT.east(4), Direction.NORTH);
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
            default -> { }
        }
    }

    /** Keeps the scene running for the next shot: empty the reactors' banks, restart the fabricators. */
    private static void refresh(ServerPlayer p) {
        ServerLevel l = p.server.overworld();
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

    private void scene(String name, Vec3 eye, Vec3 at, boolean refresh, int settle) {
        String only = System.getProperty("starhaven.pilotOnly", "");
        if (!only.isEmpty() && !name.startsWith(only)) return;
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
                then(5, MachinePilotShots::inWorld, () -> shot(m + "_day_on_rotor_later"));
                Vec3 hubOff = Vec3.atLowerCornerOf(deck(i, false)).add(0.5, 2.55, 0.1);
                scene(m + "_day_off_rotor", hubOff.add(-1.1, 0.35, -2.2), hubOff, true, 40);
                then(5, MachinePilotShots::inWorld, () -> shot(m + "_day_off_rotor_later"));
            }
            if (m.equals("fabricator")) then(10, MachinePilotShots::inWorld, () -> shot(m + "_day_on_side_later"));
            if (!m.equals("wind_turbine")) {
                // batch b01: from above (the strap pulses, the gas in the sight tube, the rings, the print on the bed),
                // and the same camera a second later (the parts have moved; the print has grown a layer)
                scene(m + "_day_on_top", on.add(-0.35 * k, 1.25 * k, -0.75 * k), on.add(0, 0.25 * k, 0), true, 30);
                then(20, MachinePilotShots::inWorld, () -> shot(m + "_day_on_top_later"));
                scene(m + "_day_off_top", off.add(-0.35 * k, 1.25 * k, -0.75 * k), off.add(0, 0.25 * k, 0), true, 30);
            }
            if (m.equals("oxygen_generator")) {
                // the gas bubbles in the sight tube (x 6..8.5, y 13.75, z 12.75 px): close, from behind and above
                Vec3 tube = Vec3.atLowerCornerOf(deck(i, true)).add(7.25 / 16, 13.75 / 16, 12.75 / 16);
                scene(m + "_day_on_tube", tube.add(-0.35, 0.45, 0.75), tube, true, 30);
                then(4, MachinePilotShots::inWorld, () -> shot(m + "_day_on_tube_later"));
            }
            // ordinary viewing distance (6-7 blocks, eye height above the deck)
            Vec3 pair = off.add(on).scale(0.5);
            scene(m + "_day_distance", new Vec3(pair.x - 2.0, Y + 1.62, pair.z - 6.5 - (k - 1)), pair, true, 40);
            // the sealed dark room: lamps, displays, plasma glow (emissive parts only)
            Vec3 r = centre(m, room(i));
            scene(m + "_dark_front", r.add(-0.45 * k, 0.6 * k, -1.7 * k), r, true, 40);
            scene(m + "_dark_distance", new Vec3(r.x - 1.5, Y + 1.62, r.z - 6.2), r, true, 40);
            if (m.equals("battery_bank")) {
                // discharging into the Oxygen Generator beside it: the pulses glow on the straps in the dark
                scene(m + "_dark_top", r.add(-0.35, 1.25, -0.75), r.add(0, 0.25, 0), true, 30);
                then(10, MachinePilotShots::inWorld, () -> shot(m + "_dark_top_later"));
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
        // compact (old-save) forms next to an assembled reactor
        Vec3 cm = Vec3.atLowerCornerOf(COMPACT).add(2.5, 0.6, 0.5);
        scene("compact_forms", cm.add(-1.5, 1.4, -4.2), cm, true, 40);
        // the turbine at night under the open sky (it only runs outdoors)
        then(5, MachinePilotShots::inWorld, () -> onServer(p -> p.server.overworld().setDayTime(18000)));
        scene("wind_turbine_night", centre("wind_turbine", deck(3, true)).add(-3.5, 1.2, -6.5), centre("wind_turbine", deck(3, true)), false, 60);
        then(5, MachinePilotShots::inWorld, () -> onServer(p -> p.server.overworld().setDayTime(6000)));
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
