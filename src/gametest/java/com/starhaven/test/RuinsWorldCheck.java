package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.ancient.block.GuardianCoreBlockEntity;
import com.starhaven.ancient.block.MechanismBlockEntity;
import com.starhaven.ancient.ruin.RuinDesigns;
import com.starhaven.ancient.ruin.RuinPiece;
import com.starhaven.ancient.ruin.RuinPlan;
import com.starhaven.ancient.ruin.RuinStructure;
import com.starhaven.ancient.ruin.Wards;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stage 7E real-world check ({@code ./gradlew runRuinsCheck}, a fresh world in build/ruinscheck): on a dedicated server,
 * for every world that has ancient ruins,
 * <ol>
 *   <li><b>census</b> — every ruin structure set's candidate chunks within {@value #RADIUS} blocks of a point far from
 *       spawn are generated to the structure-starts stage; the starts that came out are counted per world and tier
 *       (with the reasons candidates were refused), and the distance from each start to its nearest neighbour is
 *       measured (same tier, and any tier);</li>
 *   <li><b>generation</b> — up to two ruins of each tier per world are generated in full: time per chunk, time spent
 *       placing ruins, the share of planned blocks found in the world as planned, the entrance open to the sky
 *       (surface and buried ruins), water in sunken ones, wards found through the real structure references, every
 *       mechanism and guardian core configured;</li>
 *   <li><b>MSPT</b> — a spectator flies 24 blocks a second across new land on two worlds (2400 ticks each) with the
 *       server ticking normally; tick times are recorded. Compare {@code -PwalkOnly} (ruins on, no census before the
 *       walk) with {@code -PruinsOff} (the same seed without ruins).</li>
 * </ol>
 * Writes ruins-report.txt (and ruins-positions.txt for the client screenshots), then stops; exit code 0 only if every
 * check passed.
 */
public final class RuinsWorldCheck implements ModInitializer {

    static final int RADIUS = Integer.getInteger("starhaven.ruinsradius", 2048);
    static final int CENTRE = 20_000;

    private final List<String> report = new ArrayList<>();
    private final List<String> positions = new ArrayList<>();
    private boolean ok = true;
    private final boolean off = "off".equals(System.getProperty("starhaven.ruins"));
    // -Dstarhaven.ruinswalkonly: skip the census (ruins still on) so the walk compares fairly with a ruins-off run
    private final boolean walkOnly = Boolean.getBoolean("starhaven.ruinswalkonly");
    private final List<Long> tickList = new ArrayList<>();
    private long placeNanos0, placeBlocks0;
    // the walk phase
    private int phase, walkTicks;
    private ServerPlayer walker;
    private final List<String> walkWorlds = List.of("mars", "viridia");
    private long tickNanos;
    private int tickSamples;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.ruinscheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(this::run);
        ServerTickEvents.END_SERVER_TICK.register(this::walk);
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    record Found(String world, String structure, String tier, String design, BlockPos origin, StructureStart start) {}

    private void run(MinecraftServer server) {
        long t0 = System.currentTimeMillis();
        report.add("Stage 7E ruins check, ruins " + (off ? "OFF (-Dstarhaven.ruins=off)" : walkOnly ? "ON, walk only (no census)" : "ON") + ", census radius " + RADIUS
            + " blocks round (" + CENTRE + ", " + CENTRE + ") in every world with ruins");
        try {
            if (!off && !walkOnly) {
                Map<String, List<Holder.Reference<StructureSet>>> byWorld = new TreeMap<>();
                var sets = server.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
                for (var ref : sets.holders().toList()) {
                    if (!ref.key().location().getNamespace().equals(Starhaven.MOD_ID) || !ref.key().location().getPath().startsWith("ruin_")) continue;
                    var st = ref.value().structures().get(0).structure().value();
                    if (st instanceof RuinStructure rs) byWorld.computeIfAbsent(rs.palette(), k -> new ArrayList<>()).add(ref);
                }
                int worlds = 0, starts = 0;
                for (var e : byWorld.entrySet()) {
                    List<Found> found = census(server, e.getKey(), e.getValue());
                    starts += found.size();
                    generate(server, e.getKey(), found);
                    worlds++;
                }
                report.add(String.format("census: %d worlds, %d ruins started", worlds, starts));
                if (RuinStructure.STATS) {
                    report.add("refused candidates by reason:");
                    new TreeMap<>(RuinStructure.REJECTED).forEach((k, v) -> report.add("  " + k + ": " + v));
                }
            }
        } catch (Throwable t) {
            Starhaven.LOG.error("[ruins-check] crashed", t);
            check(false, "no exception: " + t);
        }
        report.add(String.format("census and generation %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        phase = 1;     // the walk runs on the following ticks
    }

    // ------------------------------------------------------------------ census

    private List<Found> census(MinecraftServer server, String world, List<Holder.Reference<StructureSet>> sets) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Starhaven.id(world)));
        check(level != null, world + ": dimension loaded");
        if (level == null) return List.of();
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        int c0 = (CENTRE - RADIUS) >> 4, c1 = (CENTRE + RADIUS) >> 4;
        List<Found> out = new ArrayList<>();
        Map<String, int[]> perTier = new TreeMap<>();
        long t0 = System.nanoTime();
        int candidates = 0;
        for (var ref : sets) {
            StructureSet set = ref.value();
            Holder<Structure> holder = set.structures().get(0).structure();
            RuinStructure rs = (RuinStructure) holder.value();
            String name = ref.key().location().getPath();
            String tier = name.substring("ruin_".length(), name.indexOf('_', "ruin_".length()));
            RandomSpreadStructurePlacement spread = (RandomSpreadStructurePlacement) set.placement();
            int sp = spread.spacing();
            for (int rx = Math.floorDiv(c0, sp); rx <= Math.floorDiv(c1, sp); rx++)
                for (int rz = Math.floorDiv(c0, sp); rz <= Math.floorDiv(c1, sp); rz++) {
                    ChunkPos p = spread.getPotentialStructureChunk(seed, rx * sp, rz * sp);
                    if (p.x < c0 || p.x > c1 || p.z < c0 || p.z > c1) continue;
                    candidates++;
                    perTier.computeIfAbsent(tier, k -> new int[2])[0]++;
                    ChunkAccess chunk = level.getChunk(p.x, p.z, ChunkStatus.STRUCTURE_STARTS, true);
                    StructureStart start = chunk.getStartForStructure(holder.value());
                    if (start == null || !start.isValid()) continue;
                    perTier.get(tier)[1]++;
                    RuinPiece piece = (RuinPiece) start.getPieces().get(0);
                    out.add(new Found(world, name, tier, piece.design(), piece.origin(), start));
                }
        }
        double areaKm2 = Math.pow(2 * RADIUS / 1000.0, 2);
        StringBuilder sb = new StringBuilder(String.format("%s: %d candidate chunks, %.1f s;", world, candidates, (System.nanoTime() - t0) / 1e9));
        perTier.forEach((t, n) -> sb.append(String.format(" %s %d/%d (%.1f per km²)", t, n[1], n[0], n[1] / areaKm2)));
        report.add(sb.toString());
        Map<String, Integer> designs = new TreeMap<>();
        for (Found f : out) designs.merge(f.design(), 1, Integer::sum);
        report.add("  designs: " + designs);
        // spacing: nearest neighbour of the same tier, and of any tier
        double minSame = Double.MAX_VALUE, minAny = Double.MAX_VALUE, sumSame = 0;
        int nSame = 0;
        for (Found a : out) {
            double same = Double.MAX_VALUE;
            for (Found b : out) {
                if (a == b) continue;
                double d = Math.sqrt(a.origin().distSqr(new BlockPos(b.origin().getX(), a.origin().getY(), b.origin().getZ())));
                minAny = Math.min(minAny, d);
                if (a.tier().equals(b.tier())) same = Math.min(same, d);
            }
            if (same < Double.MAX_VALUE) {
                minSame = Math.min(minSame, same);
                sumSame += same;
                nSame++;
            }
        }
        if (nSame > 0) report.add(String.format("  nearest neighbour: same tier min %.0f / mean %.0f blocks; any tier min %.0f", minSame, sumSame / nSame, minAny));
        boolean planet = !world.endsWith("_orbit");
        if (perTier.containsKey("small")) check(perTier.get("small")[1] >= 4, world + ": small ruins found (" + perTier.get("small")[1] + ")");
        if (planet && minAny < Double.MAX_VALUE) {
            // two ruins of different tiers never overlap: their boxes do not intersect
            for (Found a : out)
                for (Found b : out) {
                    if (a == b || a.tier().equals(b.tier())) continue;
                    if (a.start().getBoundingBox().intersects(b.start().getBoundingBox())) {
                        check(false, world + ": " + a.design() + " at " + a.origin() + " overlaps " + b.design() + " at " + b.origin());
                        return out;
                    }
                }
        }
        return out;
    }

    // ------------------------------------------------------------------ full generation of a sample

    private void generate(MinecraftServer server, String world, List<Found> found) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Starhaven.id(world)));
        Map<String, Integer> done = new LinkedHashMap<>();
        for (Found f : found) {
            int limit = f.tier().equals("great") ? 1 : f.tier().equals("small") ? 2 : 1;
            if (done.getOrDefault(f.tier(), 0) >= limit) continue;
            done.merge(f.tier(), 1, Integer::sum);
            BoundingBox box = f.start().getBoundingBox();
            long n0 = RuinPiece.NANOS.get(), t0 = System.nanoTime();
            int chunks = 0;
            for (int cx = (box.minX() >> 4) - 1; cx <= (box.maxX() >> 4) + 1; cx++)
                for (int cz = (box.minZ() >> 4) - 1; cz <= (box.maxZ() >> 4) + 1; cz++) {
                    level.getChunk(cx, cz);
                    chunks++;
                }
            double ms = (System.nanoTime() - t0) / 1e6, placeMs = (RuinPiece.NANOS.get() - n0) / 1e6;
            RuinPiece piece = (RuinPiece) f.start().getPieces().get(0);
            RuinPlan plan = piece.plan();
            int planned = 0, asPlanned = 0;
            for (var e : plan.blocks().long2ObjectEntrySet()) {
                BlockState s = e.getValue();
                if (s.isAir()) continue;
                planned++;
                if (level.getBlockState(BlockPos.of(e.getLongKey())).getBlock() == s.getBlock()) asPlanned++;
            }
            String tag = String.format("%s %s %s at %s", world, f.tier(), f.design(), f.origin().toShortString());
            report.add(String.format("  %s: %d chunks in %.0f ms (%.1f ms/chunk), placing %.1f ms; %d/%d blocks as planned", tag, chunks, ms,
                ms / chunks, placeMs, asPlanned, planned));
            check(asPlanned >= planned * 0.93, tag + ": at least 93 % of the planned blocks stand as planned (" + asPlanned + "/" + planned + ")");
            RuinDesigns.Mode mode = RuinDesigns.get(f.design()).mode();
            BlockPos o = f.origin();
            if (mode == RuinDesigns.Mode.BURIED) {
                BlockPos door = plan.world(0, 0, -1);
                check(level.getBlockState(door).isAir() && level.canSeeSky(door.above()), tag + ": the entrance stair is open to the sky");
            } else if (mode == RuinDesigns.Mode.SURFACE) {
                int open = 0, solid = 0;
                for (var e : plan.blocks().long2ObjectEntrySet()) {
                    BlockPos p = BlockPos.of(e.getLongKey());
                    if (e.getValue().isAir() || p.getY() <= o.getY()) continue;
                    solid++;
                    if (level.canSeeSky(p.above())) open++;
                }
                check(solid == 0 || open >= solid * 0.1, tag + ": the ruin stands out of the ground (" + open + "/" + solid + " blocks under open sky)");
            } else if (mode == RuinDesigns.Mode.UNDERWATER) {
                check(level.getFluidState(o.above(8)).isSource(), tag + ": the hall is under water");
            }
            for (StructurePiece sp : f.start().getPieces()) {
                for (RuinPlan.Room r : ((RuinPiece) sp).rooms()) {
                    if (r.kind() == RuinPlan.Kind.GRAVITY) {
                        check(Wards.gravityAt(level, r.box().getCenter()) >= 0, tag + ": gravity field " + r.id() + " found in the world");
                        continue;
                    }
                    check(Wards.wardAt(level, r.controller()) != null, tag + ": the ward over " + r.id() + " is found through the chunk's references");
                    var be = level.getBlockEntity(r.controller());
                    boolean configured = be instanceof MechanismBlockEntity m && !m.kind().isEmpty() && !m.parts().isEmpty()
                        || be instanceof GuardianCoreBlockEntity c && c.arena() != null && !c.bossId().isEmpty();
                    check(configured, tag + ": " + r.id() + " controller configured (" + be + ")");
                }
            }
            positions.add(String.format("%s %s %s %d %d %d %d %d", world, f.tier(), f.design(), o.getX(), o.getY(), o.getZ(),
                plan.rotation().ordinal(), piece.seed()));
        }
    }

    // ------------------------------------------------------------------ the walk (MSPT with the server ticking)

    private void walk(MinecraftServer server) {
        if (phase == 0) return;
        if (phase == 1) {
            walker = AncientGameTests.survivor(server.overworld(), "ruins-walker");
            walker.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            phase = 2;
            walkTicks = 0;
            placeNanos0 = com.starhaven.ancient.ruin.RuinPiece.NANOS.get();
            placeBlocks0 = com.starhaven.ancient.ruin.RuinPiece.BLOCKS.get();
            return;
        }
        int perWorld = 2400;
        int w = walkTicks / perWorld;
        if (w >= walkWorlds.size()) {
            report.add(String.format("walk: %d ticks over new land (%s), average tick %.2f ms", tickSamples, walkWorlds, tickNanos / 1e6 / Math.max(1, tickSamples)));
            List<Long> sorted = new ArrayList<>(tickList);
            java.util.Collections.sort(sorted);
            if (!sorted.isEmpty())
                report.add(String.format("walk: median tick %.2f ms, 95th percentile %.2f ms, worst %.2f ms; ticks over 50 ms: %d",
                    sorted.get(sorted.size() / 2) / 1e6, sorted.get((int) (sorted.size() * 0.95)) / 1e6, sorted.get(sorted.size() - 1) / 1e6,
                    sorted.stream().filter(t -> t > 50_000_000L).count()));
            report.add(String.format("walk: ruin pieces placed %d blocks in %.1f ms of worldgen-thread time",
                com.starhaven.ancient.ruin.RuinPiece.BLOCKS.get() - placeBlocks0, (com.starhaven.ancient.ruin.RuinPiece.NANOS.get() - placeNanos0) / 1e6));
            finish(server);
            phase = 0;
            return;
        }
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Starhaven.id(walkWorlds.get(w))));
        int k = walkTicks % perWorld;
        // 24 blocks a second (fast flight) across land never visited (south of the census square): ~2.9 km per world
        double x = CENTRE + 0.5, z = CENTRE + RADIUS + 300 + k * 1.2;
        if (k % 20 == 0) {
            AncientGameTests.keepAlive(walker);
            walker.teleportTo(level, x, 140, z, 0, 0);
        }
        if (k > 100) {
            long t = server.getTickTimesNanos()[server.getTickCount() % server.getTickTimesNanos().length];
            tickNanos += t;
            tickList.add(t);
            tickSamples++;
        }
        walkTicks++;
    }

    private void finish(MinecraftServer server) {
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of(off ? "ruins-report-off.txt" : "ruins-report.txt"), report);
            if (!off) Files.write(Path.of("ruins-positions.txt"), positions);
        } catch (Exception e) {
            Starhaven.LOG.error("[ruins-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[ruins-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "ruins-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.halt(false);
    }
}
