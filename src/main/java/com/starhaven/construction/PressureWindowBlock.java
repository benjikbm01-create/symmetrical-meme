package com.starhaven.construction;

import com.mojang.serialization.MapCodec;
import com.starhaven.power.PowerGrids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Pressure Window: a full-block, airtight pane of reinforced glass set in a frame. Placed as a wall pane (facing the
 * way you look) or, looking up or down, as a skylight. Windows side by side in the same plane join into one large
 * pane: the frame is drawn only round the outside edge of the group, so a wall of them reads as one window.
 */
public class PressureWindowBlock extends HalfTransparentBlock {

    /** The axis the pane faces along (its normal): X or Z for a wall, Y for a skylight. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    public PressureWindowBlock(Properties properties) {
        super(properties);
        BlockState s = stateDefinition.any().setValue(AXIS, Direction.Axis.Z);
        for (Direction d : Direction.values()) s = s.setValue(frame(d), true);
        registerDefaultState(s);
    }

    @Override
    protected MapCodec<? extends HalfTransparentBlock> codec() {
        return MapCodec.unit(this);
    }

    public static BooleanProperty frame(Direction d) {
        return switch (d) {
            case NORTH -> BlockStateProperties.NORTH;
            case SOUTH -> BlockStateProperties.SOUTH;
            case EAST -> BlockStateProperties.EAST;
            case WEST -> BlockStateProperties.WEST;
            case UP -> BlockStateProperties.UP;
            case DOWN -> BlockStateProperties.DOWN;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, BlockStateProperties.NORTH, BlockStateProperties.SOUTH, BlockStateProperties.EAST, BlockStateProperties.WEST,
            BlockStateProperties.UP, BlockStateProperties.DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction look = context.getNearestLookingDirection();
        Direction.Axis axis = look.getAxis();
        // placing against the side of a neighbouring window continues that window's plane
        BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        if (against.is(this) && against.getValue(AXIS) != context.getClickedFace().getAxis()) axis = against.getValue(AXIS);
        return frames(defaultBlockState().setValue(AXIS, axis), context.getLevel(), context.getClickedPos());
    }

    /** Frame on every in-plane side whose neighbour is not a window in the same plane. */
    static BlockState frames(BlockState s, BlockGetter level, BlockPos pos) {
        Direction.Axis axis = s.getValue(AXIS);
        for (Direction d : Direction.values()) {
            boolean inPlane = d.getAxis() != axis;
            BlockState n = level.getBlockState(pos.relative(d));
            boolean joined = inPlane && n.is(s.getBlock()) && n.getValue(AXIS) == axis;
            s = s.setValue(frame(d), inPlane && !joined);
        }
        return s;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return frames(state, level, pos);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return adjacent.is(this) && adjacent.getValue(AXIS) == state.getValue(AXIS) || super.skipRendering(state, adjacent, side);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(state.getBlock())) ConductingBlock.changed(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) ConductingBlock.changed(level, pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0f;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
