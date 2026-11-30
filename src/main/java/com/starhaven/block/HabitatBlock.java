package com.starhaven.block;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.power.PowerGrids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Habitat hull, floor, lights and ports. Only the Habitat Builder removes them (so a habitat cannot be dug open by
 * accident); they conduct power across the whole habitat. If one is destroyed anyway (explosion, creative), the module
 * reports a hull breach until it is repaired with the builder.
 */
public class HabitatBlock extends Block {

    public HabitatBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(state.getBlock())) PowerGrids.invalidate(level);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            PowerGrids.invalidate(level);
            if (level instanceof ServerLevel server) HabitatManager.get(server).onHullRemoved(pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
