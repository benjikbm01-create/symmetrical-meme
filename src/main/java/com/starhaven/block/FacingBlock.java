package com.starhaven.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** A horizontally facing block with a shape given for "facing north" and rotated for the other directions. */
public class FacingBlock extends HorizontalDirectionalBlock {

    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public FacingBlock(Properties properties, VoxelShape north) {
        super(properties);
        for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d, rotate(north, d));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public FacingBlock(Properties properties) {
        this(properties, Shapes.block());
    }

    /** Rotates a north-facing shape about the block centre to face {@code to}. */
    public static VoxelShape rotate(VoxelShape north, Direction to) {
        VoxelShape out = Shapes.empty();
        int turns = switch (to) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; };
        for (AABB b : north.toAabbs()) {
            double x1 = b.minX, z1 = b.minZ, x2 = b.maxX, z2 = b.maxZ;
            for (int i = 0; i < turns; i++) {
                double nx1 = 1 - z2, nz1 = x1, nx2 = 1 - z1, nz2 = x2;
                x1 = nx1; z1 = nz1; x2 = nx2; z2 = nz2;
            }
            out = Shapes.or(out, Shapes.box(x1, b.minY, z1, x2, b.maxY, z2));
        }
        return out.optimize();
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }
}
