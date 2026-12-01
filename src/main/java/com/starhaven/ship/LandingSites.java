package com.starhaven.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/** Picks a safe, level landing spot. */
public final class LandingSites {

    private LandingSites() {}

    /**
     * Prefers the previous landing site on that planet (your pad); otherwise searches outward from the same x/z as the
     * departure point for a flat, solid 5x5 area. Generates at most a handful of chunks, behind the transit screen.
     */
    public static BlockPos find(ServerLevel level, @Nullable BlockPos previous, BlockPos departure) {
        if (previous != null) {
            level.getChunk(previous);
            if (clear(level, previous)) return previous;
        }
        int bx = departure.getX(), bz = departure.getZ();
        BlockPos best = null;
        int bestSpread = Integer.MAX_VALUE;
        for (int r = 0; r <= 64; r += 8) {
            for (int dx = -r; dx <= r; dx += 8) {
                for (int dz = -r; dz <= r; dz += 8) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = bx + dx, z = bz + dz;
                    level.getChunk(x >> 4, z >> 4);
                    int spread = spread(level, x, z);
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    if (y <= level.getMinBuildHeight() + 1) continue;
                    if (!level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) continue;
                    if (level.getBlockState(new BlockPos(x, y - 1, z)).is(com.starhaven.registry.ModBlocks.LIQUID_METHANE)) continue;
                    if (spread < bestSpread) {
                        bestSpread = spread;
                        best = new BlockPos(x, y, z);
                    }
                    if (spread <= 1) return best;
                }
            }
        }
        if (best != null) return best;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        return new BlockPos(bx, Math.max(y, level.getMinBuildHeight() + 2), bz);
    }

    private static int spread(ServerLevel level, int x, int z) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dz = -2; dz <= 2; dz += 2) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
        }
        return max - min;
    }

    private static boolean clear(ServerLevel level, BlockPos pos) {
        for (int y = 0; y < 4; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = pos.offset(dx, y, dz);
                    if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return false;
                }
            }
        }
        return true;
    }
}
