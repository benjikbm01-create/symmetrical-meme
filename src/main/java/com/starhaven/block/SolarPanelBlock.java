package com.starhaven.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/** A low solar panel slab. Output depends on sunlight: more on the Moon, nothing at night or under a roof. */
public class SolarPanelBlock extends MachineBlock {

    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 6, 16);

    public SolarPanelBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory, Supplier<BlockEntityType<?>> type) {
        super(properties, factory, type);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
