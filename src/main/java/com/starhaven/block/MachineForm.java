package com.starhaven.block;

import com.starhaven.Starhaven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * The footprint of a multi-block machine (Stage 7): the controller cell (the machine's own block, with its block
 * entity, inventory and energy) plus part cells ({@link MachinePartBlock}, no data of their own) and clearance cells
 * that must stay free (a turbine's blade sweep). Cells are local: x to the machine's right as seen from its front
 * ({@code facing.getClockWise()}), y up, z away from its front ({@code facing.getOpposite()}). Cell 0 is the
 * controller; the part index of a part block is its cell index (the models are generated in the same order).
 *
 * <p>Old saves: a machine placed before Stage 7 is one block. It loads as the compact form ({@code assembled=false},
 * the default state) and keeps working exactly as before; on its first tick it is assembled if every cell is free
 * air (never replacing anything), else it stays compact for good. Nothing is ever deleted (docs/DECISIONS.md).
 */
public final class MachineForm {

    public final String name;
    /** Local cells; index 0 is the controller (0, 0, 0). */
    public final List<Vec3i> cells;
    /** Local cells that must be empty for the machine to work as a full machine (never occupied by parts). */
    public final List<Vec3i> clearance;
    private final Supplier<Block> part;
    /** Text shown when it does not fit ("needs a clear 2 x 2 x 2 space"). */
    public final String sizeKey;

    public MachineForm(String name, List<Vec3i> cells, List<Vec3i> clearance, Supplier<Block> part, String sizeKey) {
        this.name = name;
        this.cells = cells;
        this.clearance = clearance;
        this.part = part;
        this.sizeKey = sizeKey;
    }

    public Block part() {
        return part.get();
    }

    /** World position of a local cell of the machine whose controller is at {@code origin}, facing {@code facing}. */
    public static BlockPos world(BlockPos origin, Direction facing, Vec3i local) {
        Direction right = facing.getClockWise(), back = facing.getOpposite();
        return origin.offset(right.getStepX() * local.getX() + back.getStepX() * local.getZ(), local.getY(),
            right.getStepZ() * local.getX() + back.getStepZ() * local.getZ());
    }

    public BlockPos cell(BlockPos origin, Direction facing, int index) {
        return world(origin, facing, cells.get(index));
    }

    /** The controller of a part at {@code partPos} with part index {@code index} and the given facing. */
    public BlockPos controllerOf(BlockPos partPos, Direction facing, int index) {
        BlockPos rel = world(BlockPos.ZERO, facing, cells.get(index));
        return partPos.subtract(rel);
    }

    public enum Check { OK, BLOCKED_BY_BLOCK, BLOCKED_BY_ENTITY, OUT_OF_WORLD }

    /** Result of a space check: what, and the first cell in the way. */
    public record Fit(Check check, @Nullable BlockPos at) {
        public boolean ok() { return check == Check.OK; }
    }

    /**
     * Whether the part cells (and the clearance cells) around a controller at {@code origin} are free. When
     * {@code airOnly}, only air counts as free (old saves: never replace a flower, snow or water); otherwise anything
     * a block could be placed into ({@link BlockState#canBeReplaced()}).
     */
    public Fit fits(Level level, BlockPos origin, Direction facing, boolean airOnly) {
        for (int i = 1; i < cells.size(); i++) {
            BlockPos p = cell(origin, facing, i);
            Check c = free(level, p, airOnly, part().defaultBlockState().setValue(MachinePartBlock.FACING, facing)
                .setValue(MachinePartBlock.PART, i));
            if (c != Check.OK) return new Fit(c, p);
        }
        for (Vec3i v : clearance) {
            BlockPos p = world(origin, facing, v);
            if (!level.isInWorldBounds(p)) return new Fit(Check.OUT_OF_WORLD, p);
            BlockState s = level.getBlockState(p);
            if (!(airOnly ? s.isAir() : s.canBeReplaced())) return new Fit(Check.BLOCKED_BY_BLOCK, p);
        }
        return new Fit(Check.OK, null);
    }

    private static Check free(Level level, BlockPos p, boolean airOnly, BlockState partState) {
        if (!level.isInWorldBounds(p) || p.getY() >= level.getMaxBuildHeight() || p.getY() < level.getMinBuildHeight()) return Check.OUT_OF_WORLD;
        if (!level.isLoaded(p)) return Check.OUT_OF_WORLD;
        BlockState s = level.getBlockState(p);
        if (!(airOnly ? s.isAir() : s.canBeReplaced())) return Check.BLOCKED_BY_BLOCK;
        if (!level.isUnobstructed(partState, p, CollisionContext.empty())) return Check.BLOCKED_BY_ENTITY;
        return Check.OK;
    }

    /** Whether the clearance cells are still free (a turbine's blades can turn). */
    public boolean clear(Level level, BlockPos origin, Direction facing) {
        for (Vec3i v : clearance) {
            BlockPos p = world(origin, facing, v);
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && !s.canBeReplaced()) return false;
        }
        return true;
    }

    /** Places the part blocks (the controller must already be there, assembled). */
    public void placeParts(Level level, BlockPos origin, Direction facing) {
        for (int i = 1; i < cells.size(); i++) {
            level.setBlock(cell(origin, facing, i), part().defaultBlockState().setValue(MachinePartBlock.FACING, facing)
                .setValue(MachinePartBlock.PART, i), Block.UPDATE_ALL);
        }
    }

    /** Removes this machine's own part blocks (only cells that still hold its part with the right index). */
    public void removeParts(Level level, BlockPos origin, Direction facing) {
        for (int i = 1; i < cells.size(); i++) {
            BlockPos p = cell(origin, facing, i);
            if (isOwnPart(level.getBlockState(p), facing, i)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
    }

    public boolean isOwnPart(BlockState s, Direction facing, int index) {
        return s.is(part()) && s.getValue(MachinePartBlock.FACING) == facing && s.getValue(MachinePartBlock.PART) == index;
    }

    /** Number of part cells holding this machine's parts. */
    public int partsPresent(Level level, BlockPos origin, Direction facing) {
        int n = 0;
        for (int i = 1; i < cells.size(); i++) {
            if (isOwnPart(level.getBlockState(cell(origin, facing, i)), facing, i)) n++;
        }
        return n;
    }

    /** Positions of all cells (controller first), for footprint-wide rules such as the reactor's coolant sides. */
    public BlockPos[] worldCells(BlockPos origin, Direction facing) {
        BlockPos[] out = new BlockPos[cells.size()];
        for (int i = 0; i < out.length; i++) out[i] = cell(origin, facing, i);
        return out;
    }

    static void log(String what, BlockPos pos, String msg) {
        Starhaven.LOG.info("[migrate] {} at {}: {}", what, pos.toShortString(), msg);
    }
}
