package com.starhaven.block;

import com.mojang.serialization.MapCodec;
import com.starhaven.power.PowerGrids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * One cell of a multi-block machine other than its controller (Stage 7). It has no block entity and no data: it draws
 * its piece of the machine, collides as that piece, conducts power, passes right-clicks and hopper input on to the
 * controller, and breaking it breaks the whole machine through the controller (which drops once). It has no item and
 * no loot of its own; pick-block gives the machine.
 */
public class MachinePartBlock extends Block implements WorldlyContainerHolder {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Cell index in the machine's {@link MachineForm} (1 .. cells-1). */
    public static final IntegerProperty PART = IntegerProperty.create("part", 1, 7);

    private final Supplier<MachineForm> form;

    public MachinePartBlock(Properties properties, Supplier<MachineForm> form) {
        super(properties.pushReaction(PushReaction.BLOCK).noLootTable());
        this.form = form;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 1));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    public MachineForm form() {
        return form.get();
    }

    /** The controller position, or null if the controller is not there (an orphan part). */
    public @Nullable BlockPos controller(BlockGetter level, BlockPos pos, BlockState state) {
        MachineForm f = form.get();
        int index = state.getValue(PART);
        if (index >= f.cells.size()) return null;
        Direction facing = state.getValue(FACING);
        BlockPos c = f.controllerOf(pos, facing, index);
        BlockState cs = level.getBlockState(c);
        if (cs.getBlock() instanceof MultiblockMachineBlock mb && mb.form() == f && MultiblockMachineBlock.assembled(cs)
            && cs.getValue(MachineBlock.FACING) == facing) return c;
        return null;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MachineShapes.get(form.get().name + "/" + state.getValue(PART), state.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos c = controller(level, pos, state);
        if (c == null) return InteractionResult.PASS;
        return level.getBlockState(c).useWithoutItem(level, player, new BlockHitResult(hit.getLocation(), hit.getDirection(), c, hit.isInside()));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        BlockPos c = controller(level, pos, state);
        if (c == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return level.getBlockState(c).useItemOn(stack, level, player, hand, new BlockHitResult(hit.getLocation(), hit.getDirection(), c, hit.isInside()));
    }

    /** Breaking a part breaks the machine: the controller drops (if the player could harvest it) and removes the parts. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            BlockPos c = controller(level, pos, state);
            if (c != null) {
                BlockState cs = level.getBlockState(c);
                boolean drop = !player.isCreative() && player.hasCorrectToolForDrops(cs);
                level.destroyBlock(c, drop, player);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Any other removal (explosion, command, a mod) also takes the controller with it — and drops it once. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (!level.isClientSide()) {
                BlockPos c = controller(level, pos, state);
                if (c != null) level.destroyBlock(c, true);
            }
            PowerGrids.invalidate(level);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(state.getBlock())) PowerGrids.invalidate(level);
    }

    /** An orphan part (its controller gone without breaking, e.g. replaced by a command) disappears. */
    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (controller(level, pos, state) == null) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        BlockPos c = controller(level, pos, state);
        if (c != null) return level.getBlockState(c).getBlock().getCloneItemStack(level, c, level.getBlockState(c));
        return ItemStack.EMPTY;
    }

    /** Hoppers and pipes feeding a part feed the machine. */
    @Override
    public WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        BlockPos c = controller(level, pos, state);
        if (c != null && level.getBlockEntity(c) instanceof WorldlyContainer w) return w;
        return null;
    }
}
