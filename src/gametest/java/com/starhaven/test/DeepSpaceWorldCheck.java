package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.deepspace.DeepSpaceBlocks;
import com.starhaven.deepspace.DeepSpacePlaces.Place;
import com.starhaven.deepspace.DeepSpaceSites;
import com.starhaven.deepspace.Emitter;
import com.starhaven.deepspace.SitePlan;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Real-world check of the deep-space places on a dedicated server ({@code ./gradlew runDeepSpaceCheck}, fresh world in
 * build/deepspacecheck, port 25800). Part 1: the server loads the five dimensions from the datapack and generates every
 * chunk each site occupies (plus a ring of one chunk), timing it, then compares the world with the site plans block by
 * block and counts what came out (blocks by kind, containers with their loot tables, logs, hazards, anomalies, machines,
 * the drifting scenery, Erebus' buoys). Part 2: a test player (creative, so no hazard acts on it) waits beside each
 * place's main site while the server runs; the anomalies' and hazards' cycles are watched in the real world and the
 * server's tick time is recorded. Writes build/deepspacecheck/deepspace-report.txt and stops; exit code 0 only if every
 * check passed.
 */
public final class DeepSpaceWorldCheck implements ModInitializer {

    private static final int VISIT_TICKS = 700;

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;
    private ServerPlayer pilot;
    private int leg = -1, waited;
    private long t0;
    private final Map<BlockPos, Boolean> watched = new HashMap<>();
    private final Map<BlockPos, Integer> flips = new HashMap<>();
    private double tickSum;
    private int tickN;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.deepspacecheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            t0 = System.currentTimeMillis();
            try {
                for (Place p : Place.values()) place(s, p);
            } catch (Throwable t) {
                Starhaven.LOG.error("[deepspace-check] crashed", t);
                check(false, "no exception: " + t);
            }
            report.add(String.format("world generation part: %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
            ServerLevel first = s.getLevel(Place.DERELICT_FIELD.planet.dimension());
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "deepspace-watcher"), false);
            pilot = new ServerPlayer(s, first, cookie.gameProfile(), ClientInformation.createDefault());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            s.getPlayerList().placeNewPlayer(connection, pilot, cookie);
            pilot.setGameMode(GameType.CREATIVE);
            next();
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (pilot == null || leg < 0 || leg >= Place.values().length) return;
            pilot.serverLevel().getChunkSource().move(pilot);
            if (pilot.isChangingDimension()) pilot.hasChangedDimension();
            pilot.getAbilities().flying = true;
            pilot.setDeltaMovement(0, 0, 0);
            ServerLevel level = pilot.serverLevel();
            for (Map.Entry<BlockPos, Boolean> e : watched.entrySet()) {
                BlockState st = level.getBlockState(e.getKey());
                if (!st.hasProperty(Emitter.ACTIVE)) continue;
                boolean a = st.getValue(Emitter.ACTIVE);
                if (a != e.getValue()) {
                    flips.merge(e.getKey(), 1, Integer::sum);
                    e.setValue(a);
                }
            }
            if (waited > 100) {
                tickSum += s.getAverageTickTimeNanos() / 1e6;
                tickN++;
            }
            if (++waited >= VISIT_TICKS) {
                visitResult(Place.values()[leg]);
                next();
            }
        });
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    // ------------------------------------------------------------------ part 1: generation

    private void place(MinecraftServer server, Place place) {
        ServerLevel level = server.getLevel(place.planet.dimension());
        check(level != null, place.id() + ": the dimension is loaded by the server");
        if (level == null) return;
        long t = System.currentTimeMillis();
        int chunks = 0;
        Map<String, Integer> blocks = new TreeMap<>();
        for (DeepSpaceSites.Site s : DeepSpaceSites.of(place)) {
            long ts = System.currentTimeMillis();
            SitePlan plan = DeepSpaceSites.plan(s, level.getSeed());
            long planMs = System.currentTimeMillis() - ts;
            BoundingBox b = plan.box();
            int n = 0;
            ts = System.currentTimeMillis();
            for (int cx = (b.minX() >> 4) - 1; cx <= (b.maxX() >> 4) + 1; cx++) {
                for (int cz = (b.minZ() >> 4) - 1; cz <= (b.maxZ() >> 4) + 1; cz++) {
                    level.getChunk(cx, cz);
                    n++;
                }
            }
            chunks += n;
            long genMs = System.currentTimeMillis() - ts;
            // block by block: the world holds the plan
            int match = 0, total = 0, containers = 0, withLoot = 0;
            Map<Block, Integer> kinds = new HashMap<>();
            for (int x = b.minX(); x <= b.maxX(); x++) for (int z = b.minZ(); z <= b.maxZ(); z++) for (int y = b.minY(); y <= b.maxY(); y++) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState st = level.getBlockState(p);
                if (st.isAir()) continue;
                kinds.merge(st.getBlock(), 1, Integer::sum);
                if (level.getBlockEntity(p) instanceof RandomizableContainer c) {
                    containers++;
                    if (c.getLootTable() != null) withLoot++;
                }
            }
            for (Block k : List.of(DeepSpaceBlocks.SHIP_LOG, DeepSpaceBlocks.DERELICT_HULL, DeepSpaceBlocks.WEATHERED_PANEL, DeepSpaceBlocks.CRYO_POD,
                DeepSpaceBlocks.LEAKING_REACTOR_CORE, DeepSpaceBlocks.ARC_CONDUIT, DeepSpaceBlocks.HULL_BREACH, DeepSpaceBlocks.SIGNAL_SOURCE,
                DeepSpaceBlocks.GRAVITY_EDDY, DeepSpaceBlocks.PLASMA_LATTICE, DeepSpaceBlocks.STRANGE_OBJECT, DeepSpaceBlocks.NEBULA_GAS_COLLECTOR,
                DeepSpaceBlocks.HORIZON_ARRAY)) {
                List<BlockPos> want = plan.positions(k);
                for (BlockPos p : want) {
                    total++;
                    if (level.getBlockState(p).is(k)) match++;
                    if (level.getBlockState(p).hasProperty(Emitter.ACTIVE)) watched.put(p, level.getBlockState(p).getValue(Emitter.ACTIVE));
                }
            }
            // the machines the sites hold can work where they stand (the right place, open space above)
            for (BlockPos m : plan.positions(DeepSpaceBlocks.NEBULA_GAS_COLLECTOR)) {
                String why = com.starhaven.deepspace.NebulaCollector.siteProblem(level, m);
                check(why == null, s.id() + ": its Nebula Gas Collector can work where it stands (" + why + ")");
            }
            for (BlockPos m : plan.positions(DeepSpaceBlocks.HORIZON_ARRAY)) {
                String why = com.starhaven.deepspace.HorizonArray.siteProblem(level, m);
                check(why == null, s.id() + ": its Horizon Array can work where it stands (" + why + ")");
            }
            int solid = kinds.values().stream().mapToInt(Integer::intValue).sum();
            report.add(String.format("%s/%s: plan %d blocks (%d ms), %d chunks generated in %d ms (%.1f ms/chunk); world %d blocks in the box, "
                    + "%d containers (%d with loot tables), %d logs", place.id(), s.id(), plan.size(), planMs, n, genMs, genMs / (double) n,
                solid, containers, withLoot, kinds.getOrDefault(DeepSpaceBlocks.SHIP_LOG, 0)));
            report.add("  top blocks: " + top(kinds, 10));
            check(match == total && total > 0, s.id() + ": every key block of the plan is in the world (" + match + "/" + total + ")");
            check(solid >= plan.size() * 0.97, s.id() + ": the world holds the plan (" + solid + " vs " + plan.size() + " planned)");
            int lootOk = 0;
            List<String> missing = new ArrayList<>();
            for (var e : plan.lootAt().entrySet()) {
                if (level.getBlockEntity(e.getKey()) instanceof RandomizableContainer c && e.getValue().equals(c.getLootTable())) lootOk++;
                else missing.add(e.getKey().toShortString() + "=" + level.getBlockState(e.getKey()).getBlock().getDescriptionId());
            }
            check(lootOk == plan.containers(), s.id() + ": every planned container holds its loot table (" + lootOk + "/" + plan.containers()
                + (missing.isEmpty() ? "" : ", missing " + missing) + "; " + (containers - withLoot) + " empty lockers as furniture)");
            for (var e : kinds.entrySet()) blocks.merge(id(e.getKey()), e.getValue(), Integer::sum);
        }
        // the scenery between the sites (a 17x17-chunk square around the outpost spot) and, at Erebus, the buoys
        int scenery = 0, buoys = 0;
        for (int cx = -8; cx <= 8; cx++) for (int cz = -8; cz <= 8; cz++) {
            LevelChunk c = level.getChunk(cx, cz);
            chunks++;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 40; y < 180; y++) {
                BlockState st = c.getBlockState(new BlockPos(x, y, z));
                if (st.isAir()) continue;
                BlockPos wp = new BlockPos(cx * 16 + x, y, cz * 16 + z);
                if (!DeepSpaceSites.nearSite(place, level.getSeed(), wp, 0)) scenery++;
            }
        }
        if (place == Place.EREBUS) {
            for (int z = -512; z <= 512; z += 32) {
                level.getChunk(com.starhaven.deepspace.TidalZone.ZONE_X >> 4, z >> 4);
                if (level.getBlockState(new BlockPos(com.starhaven.deepspace.TidalZone.ZONE_X, 100, z)).is(DeepSpaceBlocks.TIDAL_BUOY)) buoys++;
            }
            check(buoys == 33, "erebus: the buoy line marks the tidal zone (" + buoys + "/33 at y 100)");
        }
        check(level.getBlockState(new BlockPos(0, 100, 0)).isAir(), place.id() + ": the outpost spot is free");
        report.add(String.format("%s: %d chunks, %.1f s; scenery blocks outside the sites (17x17 chunks): %d", place.id(), chunks,
            (System.currentTimeMillis() - t) / 1000.0, scenery));
        check(scenery > 0 || place == Place.EREBUS, place.id() + ": something drifts between the sites");
    }

    // ------------------------------------------------------------------ part 2: a visit to each place

    private void next() {
        leg++;
        waited = 0;
        tickSum = 0;
        tickN = 0;
        flips.clear();
        if (leg >= Place.values().length) {
            finish();
            return;
        }
        Place place = Place.values()[leg];
        ServerLevel level = server.getLevel(place.planet.dimension());
        DeepSpaceSites.Site main = DeepSpaceSites.of(place).get(0);
        BlockPos c = DeepSpaceSites.plan(main, level.getSeed()).box().getCenter();
        pilot.teleportTo(level, c.getX() + 0.5, c.getY() + 20, c.getZ() + 0.5, 0, 0);
        report.add("visit " + place.id() + ": watcher beside " + main.id() + " at " + c.above(20).toShortString());
    }

    private void visitResult(Place place) {
        ServerLevel level = server.getLevel(place.planet.dimension());
        int cycling = 0, emitters = 0;
        for (BlockPos p : watched.keySet()) {
            if (!level.isLoaded(p) || !level.getBlockState(p).hasProperty(Emitter.ACTIVE)) continue;
            if (level.getBlockState(p).is(DeepSpaceBlocks.HULL_BREACH) || level.getBlockState(p).is(DeepSpaceBlocks.LEAKING_REACTOR_CORE)) continue;
            if (Place.of(level.dimension()) != place) continue;
            emitters++;
            if (flips.getOrDefault(p, 0) >= 2) cycling++;
        }
        report.add(String.format("visit %s: %d cycling emitters seen (of %d), server %.2f ms/tick average over the visit", place.id(), cycling,
            emitters, tickN == 0 ? 0 : tickSum / tickN));
        check(cycling == emitters, place.id() + ": every anomaly and arcing conduit cycles in the real world (" + cycling + "/" + emitters + ")");
        check(tickN > 0 && tickSum / tickN < 50, place.id() + ": the server keeps up beside the site");
    }

    private void finish() {
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("deepspace-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[deepspace-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[deepspace-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "deepspace-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        pilot = null;
        server.halt(false);
    }

    private static String id(Block b) {
        return BuiltInRegistries.BLOCK.getKey(b).getPath();
    }

    private static String top(Map<Block, Integer> m, int n) {
        return m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(n)
            .map(e -> id(e.getKey()) + "=" + e.getValue()).reduce((a, b) -> a + ", " + b).orElse("-");
    }

    static ChunkPos chunk(BlockPos p) {
        return new ChunkPos(p);
    }
}
