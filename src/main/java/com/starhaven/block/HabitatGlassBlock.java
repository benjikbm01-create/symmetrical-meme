package com.starhaven.block;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.power.PowerGrids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Large habitat window: part of the hull (conducts power, breach if destroyed), but you can see through it. */
public class HabitatGlassBlock extends TransparentBlock {

    public HabitatGlassBlock(Properties properties) {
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
