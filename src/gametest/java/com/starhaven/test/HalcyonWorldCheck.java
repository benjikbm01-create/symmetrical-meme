package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.halcyon.HalcyonSites;
import com.starhaven.world.Planets;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Real-world check of the Halcyon worlds on a dedicated server ({@code ./gradlew runHalcyonCheck}, fresh world in
 * build/halcyoncheck): the server really loads the five dimensions from the datapack, generates a 9x9-chunk area
 * around the origin of each (terrain, surface rules, ores, growth features) plus the chunk of the probe wreck nearest
 * the origin, and counts what came out. Writes build/halcyoncheck/halcyon-report.txt and stops the server; exit code
 * 0 only if every check passed.
 */
public final class HalcyonWorldCheck implements ModInitializer {

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.halcyoncheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(this::run);
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    private void run(MinecraftServer server) {
        long t0 = System.currentTimeMillis();
        try {
            for (var w : List.of(Planets.HALCYON_ORBIT_KEY, Planets.VIRIDIA_KEY, Planets.NERIDIA_KEY, Planets.AETHERIS_KEY, Planets.VULKAR_KEY)) {
                world(server, w);
            }
        } catch (Throwable t) {
            Starhaven.LOG.error("[halcyon-check] crashed", t);
            check(false, "no exception: " + t);
        }
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("halcyon-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[halcyon-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[halcyon-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "halcyon-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.halt(false);
    }

    private void world(MinecraftServer server, ResourceKey<Level> key) {
        ServerLevel level = server.getLevel(key);
        String name = key.location().getPath();
        check(level != null, name + ": the dimension is loaded by the server");
        if (level == null) return;
        long t0 = System.currentTimeMillis();
        Map<String, Integer> surface = new TreeMap<>(), all = new TreeMap<>();
        int columns = 0, voidColumns = 0, minTop = 999, maxTop = -999, belowZeroSolid = 0;
        for (int cx = -4; cx <= 4; cx++) {
            for (int cz = -4; cz <= 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int bx = cx * 16 + x, bz = cz * 16 + z;
                        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        columns++;
                        if (top <= level.getMinBuildHeight()) { voidColumns++; continue; }
                        minTop = Math.min(minTop, top);
                        maxTop = Math.max(maxTop, top);
                        BlockState s = level.getBlockState(new BlockPos(bx, top, bz));
                        surface.merge(id(s.getBlock()), 1, Integer::sum);
                        if ((x & 3) == 0 && (z & 3) == 0) {
                            for (int y = level.getMinBuildHeight(); y <= top; y++) {
                                BlockState b = level.getBlockState(new BlockPos(bx, y, bz));
                                if (!b.isAir()) all.merge(id(b.getBlock()), 1, Integer::sum);
                                if (y < 0 && !b.isAir() && key == Planets.AETHERIS_KEY) belowZeroSolid++;
                            }
                        }
                    }
                }
            }
        }
        report.add(String.format("%s: %d columns, surface y %d..%d, %d empty columns, %d ms", name, columns, minTop, maxTop,
            voidColumns, System.currentTimeMillis() - t0));
        report.add("  surface: " + top(surface, 12));
        report.add("  blocks:  " + top(all, 16));
        String probe = probe(level);
        switch (name) {
            case "halcyon_orbit" -> check(voidColumns == columns || voidColumns > columns * 9 / 10, name + ": empty space (" + voidColumns + "/" + columns + ")");
            case "viridia" -> {
                check(surface.containsKey("viridia_soil") || all.containsKey("viridia_soil"), name + ": teal soil");
                check(all.containsKey("sporewood") && all.containsKey("parasol_cap"), name + ": parasol trees");
                check(surface.keySet().stream().anyMatch(k -> k.equals("glowfrond") || k.equals("sporebell") || k.equals("spirecane")),
                    name + ": undergrowth");
            }
            case "neridia" -> {
                check(all.getOrDefault("water", 0) > 1000, name + ": an ocean (" + all.getOrDefault("water", 0) + " water blocks sampled)");
                check(all.containsKey("neridia_sand") && all.containsKey("neridia_basalt"), name + ": sand and basalt");
                int seeps = count(level, HalcyonBlocks.METHANE_SEEP, 6);
                report.add("  methane seeps within 6 chunks of the origin: " + seeps);
                check(seeps > 0, name + ": methane seeps (the fuel stop) generate near the landing area: " + seeps);
            }
            case "aetheris" -> {
                check(voidColumns > 0 && voidColumns < columns, name + ": islands with void between (" + voidColumns + "/" + columns + " empty)");
                check(belowZeroSolid == 0, name + ": nothing below y 0 (" + belowZeroSolid + ")");
                check(all.containsKey("skystone") && surface.keySet().stream().anyMatch(k -> k.equals("aether_turf") || k.equals("windreed")
                    || k.equals("aether_moss")), name + ": skystone islands with turf");
                check(!level.getBlockState(new BlockPos(0, 99, 0)).isAir() || !level.getBlockState(new BlockPos(0, 96, 0)).isAir(),
                    name + ": the home island at the origin");
            }
            case "vulkar" -> {
                check(all.containsKey("vulkar_basalt"), name + ": basalt");
                check(all.getOrDefault("lava", 0) > 0 || count(level, Blocks.LAVA, 6) > 0, name + ": lava rivers or lakes");
            }
            default -> { }
        }
        report.add("  probe wreck: " + probe);
        check(probe.startsWith("barrel"), name + ": the probe wreck nearest the origin has its cache");
    }

    private String probe(ServerLevel level) {
        HalcyonSites.World w = HalcyonSites.worldOf(level.dimension());
        var site = HalcyonSites.siteOf(level.getSeed(), w, 0, 0);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.getChunk((site.x() >> 4) + dx, (site.z() >> 4) + dz);
        for (int x = site.x() - 4; x <= site.x() + 4; x++) {
            for (int z = site.z() - 4; z <= site.z() + 4; z++) {
                for (int y = level.getMinBuildHeight(); y < 200; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (level.getBlockState(p).is(Blocks.BARREL)) {
                        var be = level.getBlockEntity(p);
                        String table = be instanceof net.minecraft.world.RandomizableContainer rc && rc.getLootTable() != null
                            ? rc.getLootTable().location().toString() : "(opened or no table)";
                        return "barrel at " + p.toShortString() + " (site " + site.x() + ", " + site.z() + "), loot " + table;
                    }
                }
            }
        }
        return "none found at site " + site.x() + ", " + site.z();
    }

    private static int count(ServerLevel level, Block block, int r) {
        int n = 0;
        for (int cx = -r; cx <= r; cx++) for (int cz = -r; cz <= r; cz++) {
            LevelChunk c = level.getChunk(cx, cz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int top = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = Math.max(level.getMinBuildHeight(), top - 12); y <= top; y++) {
                    if (c.getBlockState(new BlockPos(x, y, z)).is(block)) n++;
                }
            }
        }
        return n;
    }

    private static String id(Block b) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath();
    }

    private static String top(Map<String, Integer> m, int n) {
        return m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(n)
            .map(e -> e.getKey() + "=" + e.getValue()).reduce((a, b) -> a + ", " + b).orElse("-");
    }
}
