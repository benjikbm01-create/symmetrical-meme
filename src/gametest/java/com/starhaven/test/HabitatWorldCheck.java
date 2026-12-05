package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.construction.AtmosphereControllerBlockEntity;
import com.starhaven.construction.ConstructionBlocks;
import com.starhaven.construction.RoomPurposes;
import com.starhaven.environment.EnvironmentEvents;
import com.starhaven.environment.EnvironmentState;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.RoomScan;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.SolarPanelBlockEntity;
import com.starhaven.oxygen.OxygenDistributorBlockEntity;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.survival.Breathing;
import com.starhaven.world.Planets;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stage 7H real-world check on a dedicated server ({@code ./gradlew runHabitatCheck}, fresh world in build/habitatcheck,
 * port 25770). On the Moon's real terrain it builds a hand-built room (Hull Panels, Pressure Windows, an Atmosphere
 * Controller, a bunk, a chair, a cabinet, a Research Station and a Science Desk) with an Oxygen Distributor inside, fed
 * through the hull from a storage tank and a Battery Bank outside, and a Solar Panel nearby. Then, with one (fake)
 * player and the server's own ticking:
 * <ol>
 *   <li>the controller seals the room by itself; the distributor fills it, and the tank loses exactly what the room gains;</li>
 *   <li>the player breathes inside; a wall is broken: the room is unsealed and vents, the distributor closes; a Pressure
 *       Window closes the gap and the room fills again;</li>
 *   <li>a solar flare is started (as the event clock would): a 60 s warning, then 90 s active with the Solar Panel at 0
 *       and the player's dose inside the unlined room, then with Radiation Lining fitted;</li>
 *   <li>a meteor shower with the player outside: impacts counted, every block in a 48 × 48 area unchanged;</li>
 *   <li>the player leaves the Moon: its chunks unload, the event clock and the room's air stand still; back again,
 *       everything continues from where it stood and the room is still sealed (saved state);</li>
 *   <li>the game rule off: the clock stops; on again: it runs.</li>
 * </ol>
 * Writes habitat-report.txt and stops (exit code 0 only if every check passed).
 */
public final class HabitatWorldCheck implements ModInitializer {

    private static final int AWAY_TICKS = 2400;
    /** Diagnostics: skip the two events (5 minutes) and go straight to the unload part. */
    private static final boolean SKIP_EVENTS = Boolean.getBoolean("starhaven.habitatcheck.skipEvents");

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;
    private ServerLevel moon;
    private ServerPlayer player;
    private int phase = -1;
    private long phaseStart, t0, mark;
    private BlockPos o, controller, distributor, tank, bank, solar, wallGap, outside;
    private final List<ChunkPos> chunks = new ArrayList<>();
    private int tank0, air0, dose0, impacts0, warningTicks, airAway, tankAway;
    private long clockAway;
    private boolean sawUnloaded, sawActive, sawSolarZero;
    private int blocksBefore;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.habitatcheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            t0 = System.currentTimeMillis();
            try {
                moon = s.getLevel(Planets.MOON_KEY);
                CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "habitat-tester"), false);
                player = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), ClientInformation.createDefault());
                Connection connection = new Connection(PacketFlow.SERVERBOUND);
                new EmbeddedChannel(connection);
                s.getPlayerList().placeNewPlayer(connection, player, cookie);
                player.setGameMode(GameType.CREATIVE);
                s.overworld().setDayTime(3000);   // morning: the panel has sun
                build();
                phase = 0;
                phaseStart = moon.getGameTime();
            } catch (Throwable t) {
                Starhaven.LOG.error("[habitat-check] setup crashed", t);
                check(false, "setup without an exception: " + t);
                finish();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (player == null || phase < 0 || phase == 99) return;
            player.serverLevel().getChunkSource().move(player);
            if (player.isCreative()) player.getAbilities().flying = true;
            player.setDeltaMovement(0, 0, 0);
            try {
                step();
            } catch (Throwable t) {
                Starhaven.LOG.error("[habitat-check] crashed in phase " + phase, t);
                check(false, "phase " + phase + " without an exception: " + t);
                finish();
            }
        });
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    // ------------------------------------------------------------------ the site

    /**
     * A block entity only if its chunk is already loaded. Never {@code level.getBlockEntity}: that goes through
     * {@code getChunk(..., load = true)}, which renews a ticket every call and would keep the chunk loaded by itself.
     */
    private BlockEntity be(BlockPos p) {
        var chunk = moon.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
        return chunk == null ? null : chunk.getBlockEntity(p);
    }

    private void set(BlockPos p, BlockState s) {
        moon.setBlockAndUpdate(p, s);
    }

    private void force(boolean on) {
        for (ChunkPos cp : chunks) moon.setChunkForced(cp.x, cp.z, on);
    }

    private void build() {
        int cx = 1200, cz = 1200;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) chunks.add(new ChunkPos((cx >> 4) + dx, (cz >> 4) + dz));
        force(true);
        moon.getChunk(cx >> 4, cz >> 4);
        int g = moon.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx, cz);
        o = new BlockPos(cx, g, cz);
        // a level pad: regolith underneath, nothing above
        for (int x = -4; x <= 12; x++) for (int z = -4; z <= 12; z++) {
            set(o.offset(x, -1, z), ModBlocks.LUNAR_REGOLITH.defaultBlockState());
            for (int y = 0; y <= 10; y++) if (!moon.getBlockState(o.offset(x, y, z)).isAir()) set(o.offset(x, y, z), Blocks.AIR.defaultBlockState());
        }
        // the shell: 7 × 5 × 7 of Hull Panels (floor and roof included), inside 5 × 3 × 5
        for (int x = 0; x <= 6; x++) for (int y = 0; y <= 4; y++) for (int z = 0; z <= 6; z++) {
            boolean shell = x == 0 || x == 6 || y == 0 || y == 4 || z == 0 || z == 6;
            if (shell) set(o.offset(x, y, z), ConstructionBlocks.HULL_PANEL.defaultBlockState());
        }
        for (int z = 2; z <= 4; z++) set(o.offset(6, 2, z), ConstructionBlocks.PRESSURE_WINDOW.defaultBlockState());
        set(o.offset(3, 4, 3), ConstructionBlocks.CEILING_PANEL.defaultBlockState());
        controller = o.offset(3, 2, 0);
        set(controller, ConstructionBlocks.ATMOSPHERE_CONTROLLER.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        // life support: distributor inside against the west wall; tank and battery outside it, linked through the hull
        distributor = o.offset(1, 1, 3);
        set(distributor, ModBlocks.OXYGEN_DISTRIBUTOR.defaultBlockState());
        tank = o.offset(-1, 1, 3);
        set(tank, ModBlocks.OXYGEN_STORAGE_TANK.defaultBlockState());
        ((OxygenStorageBlockEntity) moon.getBlockEntity(tank)).o2Put(100_000);
        bank = o.offset(-1, 1, 4);
        set(bank, ModBlocks.BATTERY_BANK.defaultBlockState());
        BatteryBlockEntity b = (BatteryBlockEntity) moon.getBlockEntity(bank);
        b.setStored(b.capacity());
        // furniture: quarters and a laboratory
        set(o.offset(1, 1, 5), ModBlocks.BUNK.defaultBlockState());
        set(o.offset(2, 1, 5), ModBlocks.CHAIR.defaultBlockState());
        set(o.offset(3, 1, 5), ConstructionBlocks.STORAGE_CABINET.defaultBlockState());
        set(o.offset(5, 1, 5), ModBlocks.RESEARCH_STATION.defaultBlockState());
        set(o.offset(5, 1, 4), ConstructionBlocks.SCIENCE_DESK.defaultBlockState());
        // a Solar Panel in the open
        solar = o.offset(10, 0, 10);
        set(solar, ModBlocks.SOLAR_PANEL.defaultBlockState());
        wallGap = o.offset(3, 2, 6);
        outside = o.offset(3, 0, 22);
        player.teleportTo(moon, o.getX() + 3.5, o.getY() + 8, o.getZ() - 6, 0, 30);
        tank0 = ((OxygenStorageBlockEntity) moon.getBlockEntity(tank)).o2Stored();
        report.add(String.format("site on the Moon at %s (ground y %d); tank %,d O2, battery %,d E", o.toShortString(), g, tank0, b.stored()));
    }

    private HabitatModule room() {
        return be(controller) instanceof AtmosphereControllerBlockEntity c ? c.room(moon) : null;
    }

    private int air() {
        HabitatManager m = HabitatManager.get(moon);
        HabitatModule r = room();
        return r == null ? -1 : m.oxygen(m.habitat(r));
    }

    private int capacity() {
        HabitatManager m = HabitatManager.get(moon);
        HabitatModule r = room();
        return r == null ? -1 : m.airCapacity(m.habitat(r));
    }

    private int tankO2() {
        return be(tank) instanceof OxygenStorageBlockEntity t ? t.o2Stored() : -1;
    }

    private int dose() {
        return player.getAttachedOrCreate(ModAttachments.PLAYER).radiation();
    }

    private void next(long now) {
        phase++;
        phaseStart = now;
    }

    // ------------------------------------------------------------------ the run

    private void step() {
        long now = moon.getGameTime();
        long in = now - phaseStart;
        EnvironmentState env = EnvironmentEvents.state(moon);
        switch (phase) {
            case 0 -> {      // the controller seals the room on its own (every 2 s), the distributor fills it
                if (in == 60) {
                    AtmosphereControllerBlockEntity c = (AtmosphereControllerBlockEntity) be(controller);
                    check(c.last() != null && c.last().kind() == RoomScan.Kind.SEALED, "the controller sealed the room by itself: "
                        + (c.last() == null ? "no check yet" : c.last().kind()));
                    HabitatModule r = room();
                    // 5 × 3 × 5 inside; full blocks (the Research Station, the distributor) take room, furniture does not
                    check(r != null && r.room().volume() >= 70 && r.room().volume() <= 75, "the room's air is the inside minus "
                        + "full-block machines: " + (r == null ? -1 : r.room().volume()) + " blocks");
                    var first = server.getAdvancements().get(Starhaven.id("hand_built_room"));
                    check(first != null && player.getAdvancements().getOrStartProgress(first).isDone(), "the player near it got \"Four Walls and Air\"");
                    RoomPurposes.invalidate();
                    var s = RoomPurposes.survey(moon, r);
                    report.add("purposes: " + s.purposes() + " (" + s.windows() + " windows of " + s.walls() + " wall blocks)");
                    check(s.is(RoomPurposes.Purpose.LIVING) && s.is(RoomPurposes.Purpose.RESEARCH), "quarters and laboratory recognised");
                    air0 = air();
                }
                if (in > 60 && (air() >= capacity() || in > 1800)) {
                    int gained = air(), lost = tank0 - tankO2();   // the room started with no air at all
                    report.add(String.format("filled in %.1f s: %d / %d O2; tank gave %d", (in - 60) / 20.0, air(), capacity(), lost));
                    check(air() >= capacity(), "the distributor filled the room");
                    check(gained == lost, "oxygen only moved: the room gained " + gained + ", the tank lost " + lost);
                    player.setGameMode(GameType.SURVIVAL);
                    player.teleportTo(moon, o.getX() + 3.5, o.getY() + 1, o.getZ() + 3.5, 0, 0);
                    next(now);
                }
            }
            case 1 -> {      // breathing inside; then a wall is broken
                if (in == 40) {
                    Breathing.Air a = Breathing.air(player);
                    HabitatManager.Status st = HabitatManager.get(moon).status(moon, room());
                    check(a == Breathing.Air.HABITAT && HabitatManager.breathable(st), "the player breathes the room's air: " + a + ", " + st);
                    moon.destroyBlock(wallGap, false);
                    mark = air();
                }
                if (in == 120) {
                    AtmosphereControllerBlockEntity c = (AtmosphereControllerBlockEntity) be(controller);
                    HabitatManager.Status st = HabitatManager.get(moon).status(moon, room());
                    OxygenDistributorBlockEntity d = (OxygenDistributorBlockEntity) be(distributor);
                    report.add(String.format("4 s after the wall broke: %s, leak at %s, air %d (was %d), distributor %s", st,
                        c.last().leak() == null ? "?" : c.last().leak().toShortString(), air(), mark, d.status()));
                    check(c.last().kind() == RoomScan.Kind.OPEN && st == HabitatManager.Status.UNSEALED, "the room is open: " + st);
                    check(c.last().leak() != null && c.last().leak().distManhattan(wallGap) <= 2, "the leak is found at the gap");
                    check(air() < mark, "it vents");
                    check(d.status() == OxygenDistributorBlockEntity.Status.SEALED_BREACH, "the distributor closes its valves");
                    set(wallGap, ConstructionBlocks.PRESSURE_WINDOW.defaultBlockState());
                    mark = tankO2();
                }
                if (in > 120 && (air() >= capacity() || in > 2400)) {
                    report.add(String.format("closed with a Pressure Window and filled again in %.1f s", (in - 120) / 20.0));
                    check(air() >= capacity() && HabitatManager.breathable(HabitatManager.get(moon).status(moon, room())),
                        "the room holds air again");
                    if (SKIP_EVENTS) {
                        report.add("(events skipped: -Dstarhaven.habitatcheck.skipEvents)");
                        leave();
                        phase = 4;
                        phaseStart = now;
                        return;
                    }
                    // the flare: started as the event clock would start it
                    check(EnvironmentEvents.start(moon, EnvironmentEvents.Kind.SOLAR_FLARE), "a flare can happen on the Moon");
                    next(now);
                }
            }
            case 2 -> {      // a solar flare: warning, then active
                if (env.phase() == EnvironmentEvents.Phase.WARNING) {
                    warningTicks = (int) in;
                    if (in == 200) {
                        SolarPanelBlockEntity p = (SolarPanelBlockEntity) be(solar);
                        report.add("during the warning the panel makes " + p.generate() + " E/t");
                    }
                    return;
                }
                if (!sawActive) {
                    sawActive = true;
                    report.add(String.format("flare warning lasted %.1f s", warningTicks / 20.0));
                    check(Math.abs(warningTicks - EnvironmentEvents.FLARE_WARNING_S * 20) <= 40, "a 60 s warning came first");
                    dose0 = dose();
                    mark = in;
                }
                long a = in - mark;
                if (a == 60) sawSolarZero = ((SolarPanelBlockEntity) be(solar)).generate() == 0;
                if (a == 400) {
                    int d = dose() - dose0;
                    report.add("20 s of flare inside the unlined room: dose +" + d);
                    check(d > 0 && d <= 25, "an unlined room cuts the dose (1 a second, not 4): +" + d);
                    HabitatManager.get(moon).fit(room(), HabitatModule.Plating.RADIATION);
                    dose0 = dose();
                }
                if (a == 800) {
                    int d = dose() - dose0;
                    report.add("20 s more with Radiation Lining fitted: dose " + (d >= 0 ? "+" : "") + d);
                    check(d <= 0, "a lined room shelters fully");
                }
                if (env.phase() == EnvironmentEvents.Phase.NONE) {
                    report.add(String.format("flare active for %.1f s", a / 20.0));
                    check(sawSolarZero, "the Solar Panel made nothing during the flare");
                    check(Math.abs(a - EnvironmentEvents.FLARE_ACTIVE_S * 20) <= 40, "it lasted 90 s");
                    check(((SolarPanelBlockEntity) be(solar)).generate() >= 0, "panel back after it");
                    var adv = server.getAdvancements().get(Starhaven.id("weathered_solar_flare"));
                    check(adv != null && player.getAdvancements().getOrStartProgress(adv).isDone(), "the player weathered it (advancement)");
                    // meteors: the player outside, in the open
                    player.setGameMode(GameType.CREATIVE);
                    player.teleportTo(moon, outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5, 0, 0);
                    blocksBefore = blocks();
                    impacts0 = env.impacts();
                    EnvironmentEvents.start(moon, EnvironmentEvents.Kind.METEOR_SHOWER);
                    sawActive = false;
                    next(now);
                }
            }
            case 3 -> {      // a meteor shower
                if (env.phase() == EnvironmentEvents.Phase.WARNING) {
                    warningTicks = (int) in;
                    return;
                }
                if (!sawActive) {
                    sawActive = true;
                    report.add(String.format("meteor warning lasted %.1f s", warningTicks / 20.0));
                    check(Math.abs(warningTicks - EnvironmentEvents.METEOR_WARNING_S * 20) <= 40, "a 90 s warning came first");
                }
                if (env.phase() == EnvironmentEvents.Phase.NONE) {
                    int impacts = env.impacts() - impacts0;
                    int after = blocks();
                    report.add(String.format("meteor shower: %d impacts near the player in 60 s; blocks in the area %d before, %d after",
                        impacts, blocksBefore, after));
                    check(impacts > 0, "meteors fell");
                    check(after == blocksBefore, "no block was broken or placed by them");
                    check(HabitatManager.breathable(HabitatManager.get(moon).status(moon, room())), "the room is untouched");
                    leave();
                    next(now);
                }
            }
            case 4 -> {      // away: wait for the room to unload, then for AWAY_TICKS
                if (be(controller) != null) {
                    airAway = air();
                    tankAway = tankO2();
                    clockAway = env.clock();
                    if (in % 1200 == 600) {
                        ChunkPos cp = new ChunkPos(controller);
                        report.add(String.format("still loaded after %d ticks: player in %s, forced %s, chunk %s", in,
                            player.level().dimension().location(), moon.getForcedChunks().size(), moon.getChunkSource().getChunkDebugData(cp)) + ", tickets " + tickets(cp));
                    }
                    if (in > 6000) {
                        check(false, "the room's chunk unloaded within 5 minutes of leaving");
                        finish();
                    }
                    return;
                }
                if (!sawUnloaded) {
                    sawUnloaded = true;
                    mark = in;
                    report.add(String.format("the room unloaded %d ticks after the player left (air %d, tank %d, event clock %d s)",
                        in, airAway, tankAway, clockAway));
                }
                if (in - mark >= AWAY_TICKS) {
                    check(env.clock() == clockAway, "the event clock stood still while nobody was on the Moon: " + clockAway + " -> " + env.clock());
                    force(true);
                    player.teleportTo(moon, o.getX() + 3.5, o.getY() + 8, o.getZ() - 6, 0, 30);
                    next(now);
                }
            }
            case 5 -> {      // back: as it was left
                if (be(controller) == null) return;
                if (in == 2) {
                    report.add(String.format("back after %d s away: air %d (was %d), tank %d (was %d)", AWAY_TICKS / 20, air(), airAway, tankO2(), tankAway));
                    HabitatModule r = room();
                    check(r != null && r.room().sealed(), "the room is still known and sealed after its chunk was unloaded");
                    check(Math.abs(air() - airAway) <= 40 && Math.abs(tankO2() - tankAway) <= 40, "nothing moved or leaked while unloaded");
                    clockAway = env.clock();
                }
                if (in == 200) {
                    check(env.clock() > clockAway, "with someone here again the event clock runs: " + clockAway + " -> " + env.clock());
                    GameRules.BooleanValue rule = server.getGameRules().getRule(EnvironmentEvents.RULE);
                    rule.set(false, server);
                    clockAway = env.clock();
                }
                if (in == 600) {
                    check(env.clock() == clockAway, "game rule off: the event clock stops");
                    server.getGameRules().getRule(EnvironmentEvents.RULE).set(true, server);
                    finish();
                }
            }
            default -> {}
        }
    }

    /** Diagnostics: the tickets holding a chunk (dev mappings only). */
    private String tickets(ChunkPos cp) {
        try {
            var m = net.minecraft.server.level.ChunkMap.class.getDeclaredMethod("getDistanceManager");
            m.setAccessible(true);
            Object dm = m.invoke(moon.getChunkSource().chunkMap);
            return String.valueOf(dm.getClass().getSuperclass().getMethod("getTicketDebugString", long.class).invoke(dm, cp.toLong()));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "? (" + e + ")";
        }
    }

    /** Leave the Moon: its chunks are no longer forced and the only player goes to the Overworld. */
    private void leave() {
        force(false);
        player.teleportTo(server.overworld(), 0.5, 200, 0.5, 0, 0);
        report.add("left the Moon for " + player.level().dimension().location());
    }

    /** Non-air blocks in a 48 × 48 area around the meteor spot, from 4 below to 16 above the ground. */
    private int blocks() {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(outside.offset(-24, -4, -24), outside.offset(24, 16, 24))) {
            if (!moon.getBlockState(p).isAir()) n++;
        }
        return n;
    }

    private void finish() {
        phase = 99;
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("habitat-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[habitat-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[habitat-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "habitat-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.getPlayerList().remove(player);
        player = null;
        server.halt(false);
    }
}
