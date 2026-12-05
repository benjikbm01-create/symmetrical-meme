package com.starhaven.construction;

import com.starhaven.block.AirlockDoorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Airlock Hatch: a pressure door for hand-built rooms. Closed it seals like a wall ({@code #starhaven:airtight_when_closed});
 * open, the air goes wherever the doorway leads. Two hatches with a small chamber between them make an airlock by
 * themselves: with the inner one closed, opening the outer one loses only the chamber's air. Opens by hand or by
 * redstone like any door; every change makes the rooms it closes look again at once.
 */
public class AirlockHatchBlock extends DoorBlock {

    public AirlockHatchBlock(Properties properties) {
        super(AirlockDoorBlock.AIRLOCK, properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this) || old.getValue(OPEN) != state.getValue(OPEN)) ConductingBlock.changed(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) ConductingBlock.changed(level, pos);
        super.onRemove(state, level, pos, newState, moved);
    }
}
