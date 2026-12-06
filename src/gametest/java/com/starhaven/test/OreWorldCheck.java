package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.world.WorldOres;
import com.starhaven.world.WorldOres.Ore;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Real-world check of the everyday-resource ores ({@code ./gradlew runOreCheck}, fresh world in build/orecheck): the
 * dedicated server loads every Starhaven world from the datapack, generates a 9x9-chunk area around the origin of each
 * (terrain, surface rules, every ore feature) and counts each world ore block: how many, in how many chunks, at which
 * heights, and how many sit against the world's host stone. Writes build/orecheck/ore-report.txt and stops the server;
 * exit code 0 only if every check passed.
 */
public final class OreWorldCheck implements ModInitializer {

    private static final int RADIUS = 4;

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.orecheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(this::run);
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    private void run(MinecraftServer server) {
        long t0 = System.currentTimeMillis();
        try {
            Map<String, List<Ore>> worlds = new LinkedHashMap<>();
            for (Ore o : WorldOres.ORES) worlds.computeIfAbsent(o.world(), k -> new ArrayList<>()).add(o);
            for (var e : worlds.entrySet()) world(server, e.getKey(), e.getValue());
            moonIlmenite(server);
        } catch (Throwable t) {
            Starhaven.LOG.error("[ore-check] crashed", t);
            check(false, "no exception: " + t);
        }
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("ore-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[ore-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[ore-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "ore-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.halt(false);
    }

    /** Stage 7J: where the Moon's titanium is (commit 86b355d moved it off the surface): ilmenite by height band and depth. */
    private static final int ILMENITE_RADIUS = 8;
    private static final int[] BANDS = {-64, -40, 0, 20, 40, 55, 70, 86, 400};

    private void moonIlmenite(MinecraftServer server) {
        ServerLevel level = server.getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, Starhaven.id("moon")));
        check(level != null, "moon: the dimension is loaded (ilmenite census)");
        if (level == null) return;
        long t0 = System.currentTimeMillis();
        int r = ILMENITE_RADIUS;
        for (int cx = -r - 1; cx <= r + 1; cx++) for (int cz = -r - 1; cz <= r + 1; cz++) level.getChunk(cx, cz);
        int[] band = new int[BANDS.length - 1];
        int total = 0, chunks = 0, chunksWith = 0, exposedSky = 0, exposedAir = 0, shallow = 0, deep = 0, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        java.util.TreeMap<Integer, Integer> depthHist = new java.util.TreeMap<>();
        for (int cx = -r; cx <= r; cx++) for (int cz = -r; cz <= r; cz++) {
            chunks++;
            LevelChunk chunk = level.getChunk(cx, cz);
            boolean seen = false;
            LevelChunkSection[] sections = chunk.getSections();
            for (int si = 0; si < sections.length; si++) {
                LevelChunkSection sec = sections[si];
                if (sec.hasOnlyAir()) continue;
                int baseY = level.getSectionYFromSectionIndex(si) << 4;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    if (!sec.getBlockState(x, y, z).is(com.starhaven.registry.ModBlocks.ILMENITE_ORE)) continue;
                    seen = true;
                    total++;
                    BlockPos p = new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z);
                    minY = Math.min(minY, p.getY());
                    maxY = Math.max(maxY, p.getY());
                    for (int b = 0; b < band.length; b++) if (p.getY() >= BANDS[b] && p.getY() < BANDS[b + 1]) band[b]++;
                    // depth under the local surface (the top solid block of this column)
                    int surface = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ()) - 1;
                    int depth = surface - p.getY();
                    depthHist.merge(depth <= 0 ? 0 : depth <= 3 ? 3 : depth <= 8 ? 8 : depth <= 16 ? 16 : depth <= 32 ? 32 : 999, 1, Integer::sum);
                    if (depth <= 3) shallow++;
                    if (depth > 16) deep++;
                    boolean air = false;
                    for (Direction d : Direction.values()) air |= level.getBlockState(p.relative(d)).isAir();
                    if (air) exposedAir++;
                    if (level.canSeeSky(p.above())) exposedSky++;
                }
            }
            if (seen) chunksWith++;
        }
        report.add(String.format("moon ilmenite census: %d chunks (%dx%d), %d ms", chunks, 2 * r + 1, 2 * r + 1, System.currentTimeMillis() - t0));
        report.add(String.format("  ilmenite_ore: %d blocks (%.1f per chunk) in %d/%d chunks, y %s", total, total / (double) chunks, chunksWith, chunks,
            total > 0 ? minY + ".." + maxY : "-"));
        StringBuilder sb = new StringBuilder("  by height:");
        for (int b = 0; b < band.length; b++) sb.append(String.format(" [%d,%d) %d", BANDS[b], BANDS[b + 1], band[b]));
        report.add(sb.toString());
        StringBuilder dh = new StringBuilder("  by depth under the surface:");
        for (var e : depthHist.entrySet()) dh.append(String.format(" %s %d", e.getKey() == 999 ? ">32" : "<=" + e.getKey(), e.getValue()));
        report.add(dh.toString());
        report.add(String.format("  open to the sky %d, touching air (surface or caves) %d, within 3 blocks of the surface %d, deeper than 16 %d",
            exposedSky, exposedAir, shallow, deep));
        check(total > 0, "moon ilmenite generates");
        // 86b355d: titanium is mostly underground; the surface share stays small
        check(shallow * 5 <= Math.max(1, total), "moon ilmenite is mostly underground: " + shallow + " of " + total + " within 3 blocks of the surface");
    }

    private void world(MinecraftServer server, String name, List<Ore> ores) {
        ServerLevel level = server.getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, Starhaven.id(name)));
        check(level != null, name + ": the dimension is loaded by the server");
        if (level == null) return;
        long t0 = System.currentTimeMillis();
        int n = ores.size();
        int[] count = new int[n], chunks = new int[n], touching = new int[n], minY = new int[n], maxY = new int[n];
        java.util.Arrays.fill(minY, Integer.MAX_VALUE);
        java.util.Arrays.fill(maxY, Integer.MIN_VALUE);
        int hostBlocks = 0, total = 0;
        // generate everything first, so the neighbour checks below never reach into an ungenerated chunk
        for (int cx = -RADIUS - 1; cx <= RADIUS + 1; cx++) for (int cz = -RADIUS - 1; cz <= RADIUS + 1; cz++) level.getChunk(cx, cz);
        for (int cx = -RADIUS; cx <= RADIUS; cx++) {
            for (int cz = -RADIUS; cz <= RADIUS; cz++) {
                total++;
                LevelChunk chunk = level.getChunk(cx, cz);
                boolean[] seen = new boolean[n];
                LevelChunkSection[] sections = chunk.getSections();
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection sec = sections[si];
                    if (sec.hasOnlyAir()) continue;
                    int baseY = level.getSectionYFromSectionIndex(si) << 4;
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        BlockState s = sec.getBlockState(x, y, z);
                        boolean host = false;
                        for (int i = 0; i < n; i++) {
                            Ore o = ores.get(i);
                            host |= s.is(o.host());
                            if (!s.is(o.block())) continue;
                            BlockPos p = new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z);
                            count[i]++;
                            seen[i] = true;
                            minY[i] = Math.min(minY[i], p.getY());
                            maxY[i] = Math.max(maxY[i], p.getY());
                            for (Direction d : Direction.values()) {
                                if (level.getBlockState(p.relative(d)).is(o.host())) { touching[i]++; break; }
                            }
                        }
                        if (host) hostBlocks++;
                    }
                }
                for (int i = 0; i < n; i++) if (seen[i]) chunks[i]++;
            }
        }
        report.add(String.format("%s: %d chunks, %d host blocks, %d ms", name, total, hostBlocks, System.currentTimeMillis() - t0));
        for (int i = 0; i < n; i++) {
            Ore o = ores.get(i);
            String host = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(o.host()).getPath();
            report.add(String.format("  %s: %d blocks (%.1f per chunk) in %d/%d chunks, y %s, %d against %s", o.id(), count[i],
                count[i] / (double) total, chunks[i], total, count[i] > 0 ? minY[i] + ".." + maxY[i] : "-", touching[i], host));
            check(count[i] > 0, o.id() + " generates in " + name);
            check(count[i] == 0 || touching[i] * 10 >= count[i] * 9, o.id() + " sits in " + host + " (" + touching[i] + "/" + count[i] + ")");
            if (o.mineral() == WorldOres.Mineral.DIAMOND || o.mineral() == WorldOres.Mineral.EMERALD) {
                check(count[i] <= total * 12, o.id() + " stays rare: " + count[i] + " in " + total + " chunks");
            }
        }
    }
}
