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
