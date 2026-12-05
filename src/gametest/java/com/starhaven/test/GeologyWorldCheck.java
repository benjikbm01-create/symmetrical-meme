package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.geology.GeologyStats;
import com.starhaven.geology.GeologyTable;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.world.WorldOres;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stage 7C real-world check ({@code ./gradlew runGeologyCheck}, fresh world in build/geologycheck): the dedicated server
 * generates a 15×15-chunk area of every world that has Stage 7C features (centred 640 blocks out, away from the spawn
 * sites and the station slots) and reports, per feature, how often it was tried and placed and the time spent in it, the
 * generation time per chunk, the counts of the blocks the features place, the vanilla-resource ore counts (to compare
 * with a run where the features are off: {@code -PgeologyOff}), that the staging orbits hold no ore at all, and Viridia's
 * new parasol-tree heights. Writes geology-report.txt and geology-positions.txt (for the client screenshots), then stops;
 * exit code 0 only if every check passed.
 */
public final class GeologyWorldCheck implements ModInitializer {

    static final int CENTRE = Integer.getInteger("starhaven.geologycentre", 40), RADIUS = 7;

    private final List<String> report = new ArrayList<>();
    private final List<String> positions = new ArrayList<>();
    private boolean ok = true;
    private final boolean off = "off".equals(System.getProperty("starhaven.geology"));

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.geologycheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(this::run);
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    private void run(MinecraftServer server) {
        long t0 = System.currentTimeMillis();
        report.add("Stage 7C geology check, features " + (off ? "OFF (-Dstarhaven.geology=off)" : "ON") + ", "
            + (2 * RADIUS + 1) + "x" + (2 * RADIUS + 1) + " chunks per world centred on chunk " + CENTRE + "," + CENTRE);
        try {
            Map<String, List<GeologyTable.Entry>> worlds = new LinkedHashMap<>();
            for (GeologyTable.Entry e : GeologyTable.ALL) worlds.computeIfAbsent(e.dimension(), k -> new ArrayList<>()).add(e);
            worlds.computeIfAbsent("viridia", k -> new ArrayList<>());
            for (var e : worlds.entrySet()) world(server, e.getKey(), e.getValue());
        } catch (Throwable t) {
            Starhaven.LOG.error("[geology-check] crashed", t);
            check(false, "no exception: " + t);
        }
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of(off ? "geology-report-off.txt" : "geology-report.txt"), report);
            if (!off) Files.write(Path.of("geology-positions.txt"), positions);
        } catch (Exception e) {
            Starhaven.LOG.error("[geology-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[geology-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "geology-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.halt(false);
    }

    private void world(MinecraftServer server, String name, List<GeologyTable.Entry> entries) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Starhaven.id(name)));
        check(level != null, name + ": the dimension is loaded by the server");
        if (level == null) return;
        long t0 = System.nanoTime();
        int lo = CENTRE - RADIUS - 1, hi = CENTRE + RADIUS + 1;
        for (int cx = lo; cx <= hi; cx++) for (int cz = lo; cz <= hi; cz++) level.getChunk(cx, cz);
        long genNanos = System.nanoTime() - t0;
        int generated = (hi - lo + 1) * (hi - lo + 1);
        // block census of the inner area
        Map<String, Integer> counts = new TreeMap<>();
        List<WorldOres.Ore> ores = WorldOres.ORES.stream().filter(o -> o.world().equals(name)).toList();
        int[] oreCount = new int[ores.size()];
        int anyOre = 0, total = 0;
        boolean orbit = name.endsWith("_orbit");
        for (int cx = CENTRE - RADIUS; cx <= CENTRE + RADIUS; cx++) {
            for (int cz = CENTRE - RADIUS; cz <= CENTRE + RADIUS; cz++) {
                total++;
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (LevelChunkSection sec : sections) {
                    if (sec.hasOnlyAir()) continue;
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        BlockState s = sec.getBlockState(x, y, z);
                        if (s.isAir() && !s.is(Blocks.CAVE_AIR)) continue;
                        Block b = s.getBlock();
                        String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
                        if (TRACKED.contains(id)) counts.merge(id, 1, Integer::sum);
                        if (id.endsWith("_ore")) anyOre++;
                        for (int i = 0; i < ores.size(); i++) if (s.is(ores.get(i).block())) oreCount[i]++;
                    }
                }
            }
        }
        report.add(String.format("%s: %d chunks generated in %.1f s (%.1f ms per chunk incl. features)", name, generated,
            genNanos / 1e9, genNanos / 1e6 / generated));
        StringBuilder sb = new StringBuilder("  blocks:");
        counts.forEach((k, v) -> sb.append(' ').append(k).append('=').append(v));
        report.add(sb.toString());
        if (!ores.isEmpty()) {
            StringBuilder ob = new StringBuilder("  vanilla-resource ores:");
            for (int i = 0; i < ores.size(); i++) ob.append(' ').append(ores.get(i).id()).append('=').append(oreCount[i]);
            report.add(ob.toString());
        }
        if (orbit) check(anyOre == 0, name + ": no ore block anywhere in the area (" + anyOre + ")");
        var placedReg = server.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        // a biome missing from the area (Mars' polar cap lies far out): find it and generate a small area there too
        if (!off) {
            for (GeologyTable.Entry e : entries) {
                PlacedFeature pf = placedReg.get(Starhaven.id(e.id()));
                if (pf == null) continue;
                GeologyStats.Stat st = GeologyStats.of(pf.feature().value().config());
                if (st != null && st.placed > 0) continue;
                var found = level.findClosestBiome3d(b -> b.unwrapKey().map(k -> k.location().getNamespace().equals(Starhaven.MOD_ID)
                    && e.biomes().contains(k.location().getPath())).orElse(false), new BlockPos(CENTRE * 16, 64, CENTRE * 16), 8000, 32, 64);
                if (found == null) {
                    report.add("  " + e.id() + ": its biome was not found within 8000 blocks");
                    continue;
                }
                BlockPos at = found.getFirst();
                int bx = at.getX() >> 4, bz = at.getZ() >> 4;
                long t1 = System.nanoTime();
                for (int cx = bx - 5; cx <= bx + 5; cx++) for (int cz = bz - 5; cz <= bz + 5; cz++) level.getChunk(cx, cz);
                report.add(String.format("  %s: its biome lies outside the area; generated 11x11 chunks round %d,%d too (%.1f s)",
                    e.id(), at.getX(), at.getZ(), (System.nanoTime() - t1) / 1e9));
            }
        }
        long featureNanos = 0;
        for (GeologyTable.Entry e : entries) {
            PlacedFeature pf = placedReg.get(Starhaven.id(e.id()));
            check(pf != null, e.id() + ": placed feature registered");
            if (pf == null) continue;
            if (off) continue;
            Object cfg = pf.feature().value().config();
            GeologyStats.Stat st = GeologyStats.of(cfg);
            int tried = st == null ? 0 : st.tried, placed = st == null ? 0 : st.placed;
            long nanos = st == null ? 0 : st.nanos;
            featureNanos += nanos;
            report.add(String.format("  %s: placed %d of %d tries (%.2f per 100 chunks generated), %.2f ms per try",
                e.id(), placed, tried, placed * 100.0 / generated, tried == 0 ? 0 : nanos / 1e6 / tried));
            check(placed > 0, e.id() + " generates in " + name);
            if (st != null) for (BlockPos p : st.where) positions.add(name + " " + e.id() + " " + p.getX() + " " + p.getY() + " " + p.getZ());
        }
        if (!off && !entries.isEmpty()) {
            double perChunk = featureNanos / 1e6 / generated;
            report.add(String.format("  Stage 7C features: %.3f ms per generated chunk in all (%.1f %% of generation)", perChunk,
                100.0 * featureNanos / genNanos));
            check(perChunk < 2.0, name + ": the features cost under 2 ms per chunk (" + String.format("%.3f", perChunk) + ")");
        }
        if (name.equals("viridia")) trees(level);
    }

    /** Viridia's parasol trees: how many, how tall the canopy stands over the ground, and how varied. */
    private void trees(ServerLevel level) {
        List<Integer> heights = new ArrayList<>();
        int forks = 0;
        // a stem base: vertical sporewood on soil; follow it up (through its kinks) to measure the tree
        for (int x = (CENTRE - RADIUS) * 16; x < (CENTRE + RADIUS + 1) * 16; x++) {
            for (int z = (CENTRE - RADIUS) * 16; z < (CENTRE + RADIUS + 1) * 16; z++) {
                int g = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                for (int y = g - 20; y < g + 2; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!level.getBlockState(p).is(HalcyonBlocks.SPOREWOOD) || !level.getBlockState(p.below()).is(HalcyonBlocks.VIRIDIA_SOIL)) continue;
                    if (!level.getBlockState(p).getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS).isVertical()) continue;
                    int h = 0;
                    BlockPos q = p;
                    while (h < 40) {
                        BlockPos up = q.above();
                        BlockState s = level.getBlockState(up);
                        if (s.is(HalcyonBlocks.SPOREWOOD)) { q = up; h++; continue; }
                        boolean moved = false;
                        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                            if (level.getBlockState(up.relative(d)).is(HalcyonBlocks.SPOREWOOD) && level.getBlockState(q.relative(d)).is(HalcyonBlocks.SPOREWOOD)) {
                                q = up.relative(d);
                                h++;
                                moved = true;
                                break;
                            }
                        }
                        if (!moved) break;
                    }
                    if (h >= 2) heights.add(h + 1);
                    break;
                }
            }
        }
        for (int x = (CENTRE - RADIUS) * 16; x < (CENTRE + RADIUS + 1) * 16; x += 1)
            for (int z = (CENTRE - RADIUS) * 16; z < (CENTRE + RADIUS + 1) * 16; z += 1) {
                int g = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                for (int y = g - 25; y < g; y++) {   // side branches: horizontal sporewood over air (roots lie on the ground)
                    BlockState s = level.getBlockState(new BlockPos(x, y, z));
                    if (s.is(HalcyonBlocks.SPOREWOOD) && !s.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS).isVertical() && level.getBlockState(new BlockPos(x, y - 1, z)).isAir()) forks++;
                }
            }
        if (heights.isEmpty()) {
            check(false, "viridia: parasol trees found");
            return;
        }
        double mean = heights.stream().mapToInt(i -> i).average().orElse(0);
        double sd = Math.sqrt(heights.stream().mapToDouble(i -> (i - mean) * (i - mean)).average().orElse(0));
        int min = heights.stream().mapToInt(i -> i).min().orElse(0), max = heights.stream().mapToInt(i -> i).max().orElse(0);
        Map<Integer, Integer> hist = new TreeMap<>();
        for (int h : heights) hist.merge(h, 1, Integer::sum);
        report.add(String.format("  viridia parasol trees: %d stems, height %d..%d (mean %.1f, sd %.1f), branch blocks (horizontal, 3+ above ground): %d, heights %s",
            heights.size(), min, max, mean, sd, forks, hist));
        check(heights.size() > 20, "viridia: parasol trees grow (" + heights.size() + ")");
        check(min <= 5 && max >= 12, "viridia: young and giant trees both appear (" + min + ".." + max + ")");
    }

    static final java.util.Set<String> TRACKED = java.util.Set.of("cave_air", "plume_crystal_cluster", "barrel", "emergency_light",
        "lava", "water", "liquid_methane", "ilmenite_ore", "hematite_ore", "impact_glass", "sulfur_crust", "rime_crystal",
        "graviton_crystal", "rhenium_ore", "lunar_ice", "polar_ice", "subsurface_ice", "mercury_hollows", "derelict_hull",
        "geyser_vent", "parasol_cap", "sporewood");

}
