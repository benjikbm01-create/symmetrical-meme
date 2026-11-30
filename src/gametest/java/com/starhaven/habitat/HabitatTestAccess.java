package com.starhaven.habitat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Test-only access to package internals of the habitat system (GameTests live in another package). */
public final class HabitatTestAccess {

    private HabitatTestAccess() {}

    /** Sets a block the way the builder does (no breach), e.g. to recreate a module as a Stage 1 world holds it. */
    public static void setQuietly(ServerLevel level, BlockPos pos, BlockState state) {
        HabitatManager manager = HabitatManager.get(level);
        manager.editing = true;
        try {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        } finally {
            manager.editing = false;
        }
    }

    /** Runs the builder's placement pass on a module (what repair and linking do). */
    public static void place(ServerLevel level, HabitatModule module) {
        HabitatManager manager = HabitatManager.get(level);
        manager.editing = true;
        try {
            HabitatBuilder.place(level, module);
        } finally {
            manager.editing = false;
        }
    }
}
