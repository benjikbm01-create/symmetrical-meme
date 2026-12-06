package com.starhaven.fabricator;

import com.starhaven.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stage 7: the Fabricator's block entity exists only so the client can draw its moving gantry; it stores nothing
 * (a Fabricator from an older save simply gets one the first time it is needed). {@link #workUntil} is the game time
 * the current work cycle ends (server only, not saved: a reload simply ends the cycle).
 */
public class FabricatorBlockEntity extends BlockEntity {

    public long workUntil;
    /** Client only (renderer): the game time the part on the bed began to grow, -1 while idle. Never saved. */
    public long printStart = -1;

    public FabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FABRICATOR, pos, state);
    }
}
