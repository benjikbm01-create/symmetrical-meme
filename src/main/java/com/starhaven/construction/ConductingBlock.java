package com.starhaven.construction;

import com.starhaven.power.PowerGrids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stage 7H hull construction blocks: placed and broken by hand like any block, they conduct power and oxygen through
 * a wall like the prefab hull does ({@code #starhaven:power_conductors}, {@code #starhaven:oxygen_conductors}), and a
 * change tells the rooms they close to look again at once.
 */
public class ConductingBlock extends Block {

    public ConductingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(state.getBlock())) changed(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) changed(level, pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    static void changed(Level level, BlockPos pos) {
        PowerGrids.invalidate(level);
        if (level instanceof ServerLevel server) ConstructionContent.pokeRooms(server, pos);
    }

    /** The structural frame: a beam or column (turned like a log), the corners and supports of a hand-built hull. */
    public static class Pillar extends RotatedPillarBlock {
        public Pillar(Properties properties) {
            super(properties);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            super.onPlace(state, level, pos, old, moved);
            if (!old.is(state.getBlock())) changed(level, pos);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.is(newState.getBlock())) changed(level, pos);
            super.onRemove(state, level, pos, newState, moved);
        }
    }
}
