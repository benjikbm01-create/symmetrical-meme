package com.starhaven.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * The controller block of a multi-block machine (Stage 7: Fusion Reactor, Wind Turbine). It is the machine: its block
 * entity holds the inventory, energy and state, it is what drops, and its id is unchanged from Stage 6. Placed by a
 * player it needs the whole footprint free ({@link MachineForm#fits}); the other cells get {@link MachinePartBlock}s.
 * Breaking the controller or any part breaks the whole machine once (one drop, the controller's loot table).
 *
 * <p>{@link #ASSEMBLED} is false by default, so a machine saved before Stage 7 (no such property in the save) loads as
 * the compact single-block form and works exactly as before; see {@link #migrate}.
 */
public class MultiblockMachineBlock extends MachineBlock {

    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("assembled");

    private final MachineForm form;
    private final @Nullable InteractiveBlocks.Use open;

    public MultiblockMachineBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory,
                                  Supplier<BlockEntityType<?>> type, MachineForm form, @Nullable InteractiveBlocks.Use open) {
        super(properties, factory, type);
        this.form = form;
        this.open = open;
        registerDefaultState(defaultBlockState().setValue(ASSEMBLED, false));
    }

    public MachineForm form() {
        return form;
    }

    public static boolean assembled(BlockState state) {
        return state.hasProperty(ASSEMBLED) && state.getValue(ASSEMBLED);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ASSEMBLED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) return null;
        Direction facing = state.getValue(FACING);
        MachineForm.Fit fit = form.fits(context.getLevel(), context.getClickedPos(), facing, false);
        if (!fit.ok()) {
            if (!context.getLevel().isClientSide() && context.getPlayer() instanceof ServerPlayer p) {
                p.displayClientMessage(blockedMessage(fit, form), true);
            }
            return null;
        }
        return state.setValue(ASSEMBLED, true);
    }

    /** "Needs a clear 2 x 2 x 2 space (extends right and back): blocked at x, y, z." */
    public static Component blockedMessage(MachineForm.Fit fit, MachineForm form) {
        String why = switch (fit.check()) {
            case BLOCKED_BY_ENTITY -> "machine.starhaven.blocked_entity";
            case OUT_OF_WORLD -> "machine.starhaven.blocked_world";
            default -> "machine.starhaven.blocked_block";
        };
        BlockPos at = fit.at();
        return Component.translatable(form.sizeKey).append(" ")
            .append(Component.translatable(why, at == null ? "" : at.getX() + ", " + at.getY() + ", " + at.getZ()))
            .withStyle(ChatFormatting.GOLD);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && assembled(state)) form.placeParts(level, pos, state.getValue(FACING));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide() && assembled(state) && (!newState.is(state.getBlock()) || !assembled(newState))) {
            form.removeParts(level, pos, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (open == null) return super.useWithoutItem(state, level, pos, player, hit);
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) open.use(sp, pos, state);
        return InteractionResult.CONSUME;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MachineShapes.get(form.name + (assembled(state) ? "/0" : "/compact"), state.getValue(FACING));
    }

    // ------------------------------------------------------------------ old saves and repair

    /**
     * Called from the controller's block entity on its first server tick after loading data written before Stage 7
     * (no form marker): assembles the full machine if every cell is free air, else keeps the compact form. Returns
     * true when it is done (false: try again later, e.g. a player is standing in a cell).
     */
    public static boolean migrate(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof MultiblockMachineBlock block) || assembled(state)) return true;
        MachineForm form = block.form;
        Direction facing = state.getValue(FACING);
        MachineForm.Fit fit = form.fits(level, pos, facing, true);
        if (fit.check() == MachineForm.Check.BLOCKED_BY_ENTITY) return false;
        if (!fit.ok()) {
            MachineForm.log(form.name, pos, "kept as the compact single-block form (" + fit.check() + " at "
                + (fit.at() == null ? "?" : fit.at().toShortString()) + "); contents and state unchanged");
            return true;
        }
        level.setBlock(pos, state.setValue(ASSEMBLED, true), Block.UPDATE_ALL);
        form.placeParts(level, pos, facing);
        MachineForm.log(form.name, pos, "assembled into the Stage 7 " + form.cells.size() + "-block form (free air around it)");
        return true;
    }

    /**
     * Periodic check by the controller's block entity: an assembled machine with missing parts (removed by a command
     * or a mod that bypasses breaking) gets them back if the cells are free, else becomes compact. Never deletes.
     */
    public static void repair(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof MultiblockMachineBlock block) || !assembled(state)) return;
        MachineForm form = block.form;
        Direction facing = state.getValue(FACING);
        if (form.partsPresent(level, pos, facing) == form.cells.size() - 1) return;
        for (int i = 1; i < form.cells.size(); i++) if (!level.isLoaded(form.cell(pos, facing, i))) return;
        boolean free = true;
        for (int i = 1; i < form.cells.size(); i++) {
            BlockPos p = form.cell(pos, facing, i);
            BlockState s = level.getBlockState(p);
            if (!form.isOwnPart(s, facing, i) && !s.isAir()) free = false;
        }
        if (free) {
            form.placeParts(level, pos, facing);
            MachineForm.log(form.name, pos, "missing parts restored");
        } else {
            level.setBlock(pos, state.setValue(ASSEMBLED, false), Block.UPDATE_ALL);
            MachineForm.log(form.name, pos, "parts missing and their cells taken: now the compact form");
        }
    }
}
