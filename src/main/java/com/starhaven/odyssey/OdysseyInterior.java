package com.starhaven.odyssey;

import com.starhaven.registry.ModBlocks;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * STUB (workstream O-sys) — replaced at the merge by O-art's interior build, which keeps this public API.
 * <p>
 * Builds an Odyssey's walkable interior once, in its own cell of the interiors dimension: structure and decor first,
 * every {@link OdysseyLayout} anchor left as air, then {@link #FITOUT} once to place the functional blocks. This stub
 * builds a plain two-deck box (permanent vessel hull, floors, an open hangar at the stern, a ladder between decks) in
 * one go; the real build may spread over several ticks and sets {@code interiorBuilt} when it is done.
 */
public final class OdysseyInterior {

    /** Places the functional blocks at the anchors (set by {@link OdysseyFitout}; the origin is the cell origin). */
    public static BiConsumer<ServerLevel, BlockPos> FITOUT = (level, origin) -> {};

    private OdysseyInterior() {}

    /** Builds the interior if it was never built (never rebuilds: players' changes are theirs to keep). */
    public static void ensure(ServerLevel level, VesselRecord v) {
        if (v.interiorBuilt) return;
        BlockPos origin = v.cellOrigin();
        buildAt(level, origin);
        FITOUT.accept(level, origin);
        v.interiorBuilt = true;
        SpaceData.get(level.getServer()).touch();
    }

    /** The structure alone (no fit-out), at {@code origin}. */
    public static void buildAt(ServerLevel level, BlockPos origin) {
        int W = OdysseyLayout.W, H = OdysseyLayout.H, L = OdysseyLayout.L;
        for (int cx = origin.getX() >> 4; cx <= (origin.getX() + W) >> 4; cx++) {
            for (int cz = origin.getZ() >> 4; cz <= (origin.getZ() + L) >> 4; cz++) level.getChunk(cx, cz);
        }
        Set<Long> anchors = new HashSet<>();
        for (OdysseyLayout.Anchor a : all()) anchors.add(BlockPos.asLong(a.x(), a.y(), a.z()));
        BlockState hull = ModBlocks.VESSEL_HULL.defaultBlockState(), floor = ModBlocks.VESSEL_FLOOR.defaultBlockState();
        BlockState glass = ModBlocks.VESSEL_WINDOW.defaultBlockState(), light = ModBlocks.VESSEL_LIGHT.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        int upper = OdysseyLayout.DECK_FLOOR_Y[1];
        int hangarStart = 80;
        for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) for (int z = 0; z < L; z++) {
            boolean wall = x == 0 || x == W - 1 || z == 0 || z == L - 1;
            boolean hangar = z >= hangarStart;
            BlockState s;
            if (y == 0) s = floor;
            else if (y == H - 1) s = hangar && !wall ? air : (x % 6 == 3 && z % 8 == 4 ? light : hull);   // hangar: open to space
            else if (y == upper && !wall) s = hangar ? air : (x == 1 && z == 20 ? air : (z == hangarStart - 1 ? hull : floor));
            else if (wall) s = (y == 3 || y == 11) && z % 6 < 3 && !hangar ? glass : hull;
            else if (z == hangarStart - 1 && y < upper && !(x >= 22 && x <= 25 && y <= 3)) s = hull;    // hangar bulkhead, door
            else if (z == hangarStart - 1 && y > upper) s = hull;
            else s = air;
            if (anchors.contains(BlockPos.asLong(x, y, z))) s = air;
            level.setBlock(origin.offset(x, y, z), s, Block.UPDATE_CLIENTS);
        }
        // bow panorama
        for (int x = 14; x <= 33; x++) for (int y = upper + 2; y <= upper + 5; y++) level.setBlock(origin.offset(x, y, 0), glass, Block.UPDATE_CLIENTS);
        // ladder from the lower deck to the upper deck (starboard, z 20)
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int y = 1; y <= upper + 1; y++) level.setBlock(origin.offset(1, y, 20), ladder, Block.UPDATE_CLIENTS);
    }

    /** Every fit-out anchor (left as air by the build). */
    public static java.util.List<OdysseyLayout.Anchor> all() {
        java.util.List<OdysseyLayout.Anchor> out = new java.util.ArrayList<>();
        out.add(OdysseyLayout.HELM);
        out.add(OdysseyLayout.NAV_TABLE);
        out.add(OdysseyLayout.COMMS);
        out.add(OdysseyLayout.ENGINEERING);
        out.add(OdysseyLayout.LIFE_SUPPORT);
        out.add(OdysseyLayout.REACTOR);
        out.add(OdysseyLayout.LAB);
        out.add(OdysseyLayout.MEDICAL);
        out.addAll(OdysseyLayout.AIRLOCKS);
        out.addAll(OdysseyLayout.POWER_TAPS);
        out.addAll(OdysseyLayout.OXYGEN_TAPS);
        out.addAll(OdysseyLayout.STATUS_DISPLAYS);
        out.addAll(OdysseyLayout.VEHICLE_PADS);
        for (OdysseyLayout.Bay b : OdysseyLayout.BAYS) out.add(b.port());
        for (OdysseyLayout.Berth b : OdysseyLayout.BERTHS) {
            out.add(b.bunk());
            out.add(b.locker());
            out.add(b.plaque());
        }
        return out;
    }
}
