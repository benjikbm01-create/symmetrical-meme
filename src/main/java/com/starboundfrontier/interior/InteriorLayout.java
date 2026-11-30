package com.starboundfrontier.interior;

import net.minecraft.core.BlockPos;

/**
 * Size and key positions of an interior, relative to its plot origin. Front (cockpit) is low z, back (airlock) is high
 * z. The usable volume is strictly inside the hull shell.
 */
public record InteriorLayout(String id, int width, int height, int length, BlockPos spawn, float spawnYaw) {

    public static final InteriorLayout SHUTTLE = new InteriorLayout("shuttle", 7, 5, 13, new BlockPos(3, 1, 10), 180);
    public static final InteriorLayout FREIGHTER = new InteriorLayout("freighter", 9, 6, 17, new BlockPos(4, 1, 14), 180);

    public static InteriorLayout byId(String id) {
        return "freighter".equals(id) ? FREIGHTER : SHUTTLE;
    }

    /** True if the relative position is inside the hull (where players may build and decorate). */
    public boolean insideHull(int x, int y, int z) {
        return x > 0 && x < width - 1 && y > 0 && y < height - 1 && z > 0 && z < length - 1;
    }
}
