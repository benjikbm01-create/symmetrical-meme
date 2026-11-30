package com.starhaven.vehicle;

import com.starhaven.block.MachineBlock;
import com.starhaven.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A flat pad you park a rover or exosuit on to charge it from the power grid it touches. */
public class ChargingPadBlock extends MachineBlock {

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

    public ChargingPadBlock(Properties properties) {
        super(properties, ChargingPadBlockEntity::new, () -> ModBlockEntities.CHARGING_PAD);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
