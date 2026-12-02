package com.starhaven.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.zip.GZIPInputStream;

/**
 * Builds the Odyssey's walkable interior in its cell of {@code starhaven:vessel_interiors}, once.
 *
 * <p>The design is data: {@code data/starhaven/odyssey/interior.gz} (palette + run-length slices, generated with
 * {@link OdysseyLayout} by {@code tools/art/generate_odyssey.py}). {@link #ensure} queues a build that places one z-slice
 * ({@value #SLICES_PER_TICK} per server tick, about 1,200 blocks each, loading only the chunks of that slice), then calls
 * {@link #FITOUT} once (O-sys places its functional blocks at the layout's anchors) and sets
 * {@code VesselRecord.interiorBuilt}. A build interrupted by a server stop simply starts again from the bow the next time
 * {@code ensure} is called: it places the same blocks, so it is idempotent, and nothing runs once {@code interiorBuilt}
 * is true, so player changes are never touched.
 */
public final class OdysseyInterior {

    /** Set by O-sys: places functional blocks (helm, taps, bay ports, plaques...) at the anchors. Called once per build. */
    public static BiConsumer<ServerLevel, BlockPos> FITOUT = (level, origin) -> {};

    public static final int SLICES_PER_TICK = 1;
    /** Placement: send to clients, skip neighbour shape updates (attachments are placed with their supports). */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static Design design;
    private static final Map<Long, Job> JOBS = new LinkedHashMap<>();

    private OdysseyInterior() {}

    private static final class Job {
        final ServerLevel level;
        final VesselRecord record;
        final BlockPos origin;
        int next;

        Job(ServerLevel level, VesselRecord record, BlockPos origin) {
            this.level = level;
            this.record = record;
            this.origin = origin;
        }
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(OdysseyInterior::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> JOBS.clear());
    }

    /**
     * Makes sure the vessel's interior exists: does nothing once {@code interiorBuilt} is true, otherwise queues (or
     * keeps) the build. Safe to call every tick.
     */
    public static void ensure(ServerLevel level, VesselRecord v) {
        if (v.interiorBuilt) return;
        BlockPos origin = v.cellOrigin();
        JOBS.computeIfAbsent(origin.asLong(), k -> {
            Starhaven.LOG.info("[odyssey] building the interior of '{}' at {} ({} slices)", v.name, origin, OdysseyLayout.L);
            return new Job(level, v, origin);
        });
    }

    /** Whether a build for this vessel is queued or running. */
    public static boolean building(VesselRecord v) {
        return !v.interiorBuilt && JOBS.containsKey(v.cellOrigin().asLong());
    }

    /** Build progress 0..1 (1 once built, 0 if not queued). */
    public static float progress(VesselRecord v) {
        if (v.interiorBuilt) return 1f;
        Job job = JOBS.get(v.cellOrigin().asLong());
        return job == null ? 0f : job.next / (float) OdysseyLayout.L;
    }

    /** Builds the whole interior at {@code origin} right now (tests, screenshots) and calls {@link #FITOUT}. */
    public static void buildAt(ServerLevel level, BlockPos origin) {
        Design d = design();
        for (int z = 0; z < OdysseyLayout.L; z++) placeSlice(level, origin, d, z);
        FITOUT.accept(level, origin);
    }

    private static void tick(MinecraftServer server) {
        if (JOBS.isEmpty()) return;
        Job job = JOBS.values().iterator().next();
        Design d = design();
        for (int i = 0; i < SLICES_PER_TICK && job.next < OdysseyLayout.L; i++) placeSlice(job.level, job.origin, d, job.next++);
        if (job.next >= OdysseyLayout.L) {
            JOBS.remove(job.origin.asLong());
            FITOUT.accept(job.level, job.origin);
            job.record.interiorBuilt = true;
            SpaceData.get(server).touch();
            Starhaven.LOG.info("[odyssey] interior of '{}' built", job.record.name);
        }
    }

    private static void placeSlice(ServerLevel level, BlockPos origin, Design d, int z) {
        int wz = origin.getZ() + z;
        for (int cx = origin.getX() >> 4; cx <= (origin.getX() + OdysseyLayout.W - 1) >> 4; cx++) level.getChunk(cx, wz >> 4);
        int[] cells = d.slices[z];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int i = 0;
        for (int y = 0; y < OdysseyLayout.H; y++) {
            for (int x = 0; x < OdysseyLayout.W; x++) {
                BlockState s = d.palette[cells[i++]];
                pos.set(origin.getX() + x, origin.getY() + y, wz);
                if (level.getBlockState(pos) != s) level.setBlock(pos, s, FLAGS);
            }
        }
    }

    /** The designed block at a local position (tests compare the world with this). */
    public static BlockState designed(int x, int y, int z) {
        Design d = design();
        return d.palette[d.slices[z][y * OdysseyLayout.W + x]];
    }

    /** Palette entries that did not parse (should be empty; checked by a GameTest). */
    public static List<String> problems() {
        return design().problems;
    }

    // ---------------------------------------------------------------- design data

    private static final class Design {
        BlockState[] palette;
        int[][] slices;
        final List<String> problems = new ArrayList<>();
    }

    private static synchronized Design design() {
        if (design == null) design = load();
        return design;
    }

    private static Design load() {
        Design d = new Design();
        try (InputStream raw = OdysseyInterior.class.getResourceAsStream("/data/starhaven/odyssey/interior.gz")) {
            if (raw == null) throw new IOException("missing data/starhaven/odyssey/interior.gz");
            BufferedReader in = new BufferedReader(new InputStreamReader(new GZIPInputStream(raw), StandardCharsets.UTF_8));
            String[] head = in.readLine().split(" ");
            int w = Integer.parseInt(head[2]), h = Integer.parseInt(head[3]), l = Integer.parseInt(head[4]);
            if (w != OdysseyLayout.W || h != OdysseyLayout.H || l != OdysseyLayout.L) {
                throw new IOException("interior.gz is " + w + "x" + h + "x" + l + ", OdysseyLayout says otherwise: rerun generate_odyssey.py");
            }
            int n = Integer.parseInt(in.readLine().split(" ")[1]);
            d.palette = new BlockState[n];
            for (int i = 0; i < n; i++) d.palette[i] = parse(in.readLine(), d.problems);
            in.readLine(); // SLICES
            d.slices = new int[l][];
            for (int z = 0; z < l; z++) {
                int[] cells = new int[w * h];
                int i = 0;
                for (String run : in.readLine().split(" ")) {
                    int star = run.indexOf('*');
                    int idx = Integer.parseInt(star < 0 ? run : run.substring(0, star));
                    int count = star < 0 ? 1 : Integer.parseInt(run.substring(star + 1));
                    for (int k = 0; k < count; k++) cells[i++] = idx;
                }
                if (i != cells.length) throw new IOException("slice " + z + " has " + i + " cells");
                d.slices[z] = cells;
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Odyssey interior data could not be read", e);
        }
        return d;
    }

    private static BlockState parse(String text, List<String> problems) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (Exception e) {
            problems.add(text + ": " + e.getMessage());
            Starhaven.LOG.error("[odyssey] unknown block state in the interior design: {}", text);
            return Blocks.AIR.defaultBlockState();
        }
    }
}
