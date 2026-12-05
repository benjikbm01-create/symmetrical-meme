package com.starhaven.automation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Whether the Excavator may dig a block (Stage 7G). It digs <b>only natural ground</b> and never anything built:
 * <ol>
 *   <li>the block is natural ground ({@code #starhaven:excavatable}) or ground cover it clears on the way
 *       ({@code #starhaven:excavator_clears}) — never cobblestone, bricks, planks, glass, machines…;</li>
 *   <li>nobody placed it ({@link PlacedBlocks}) and nothing built touches it: no neighbour was placed by someone and
 *       no neighbour has a block entity (a chest, a furnace, a machine), so nothing attached to it falls off;</li>
 *   <li>it has no block entity itself, can be broken at all (not bedrock, not unbreakable) and is not fluid-logged;</li>
 *   <li>no fluid touches it on any side (the pit stops at water and lava instead of flooding: the block stays as a
 *       wall) and it is inside the world border;</li>
 *   <li>no protection registered with {@link #protect} covers it (Stage 7E's ancient ruins and arenas register one;
 *       any mod or later workstream can).</li>
 * </ol>
 */
public final class ExcavationRules {

    /** Why a block was left (for the status screen and the check's numbers). */
    public enum Verdict { DIG, CLEAR, AIR, NOT_NATURAL, BUILT, PROTECTED, FLUID, UNBREAKABLE }

    /** A protected area: return true where nothing may be dug. */
    @FunctionalInterface
    public interface Protection {
        boolean covers(ServerLevel level, BlockPos pos);
    }

    private static final List<Protection> PROTECTIONS = new CopyOnWriteArrayList<>();

    private ExcavationRules() {}

    /** Registers a protected area (e.g. an ancient arena): the Excavator never digs where it says so. */
    public static void protect(Protection p) {
        PROTECTIONS.add(p);
    }

    public static boolean protectedAt(ServerLevel level, BlockPos pos) {
        for (Protection p : PROTECTIONS) if (p.covers(level, pos)) return true;
        return false;
    }

    public static Verdict judge(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return Verdict.AIR;
        if (!state.getFluidState().isEmpty()) return Verdict.FLUID;
        boolean clear = state.is(AutomationTags.EXCAVATOR_CLEARS);
        if (!clear && !state.is(AutomationTags.EXCAVATABLE)) return Verdict.NOT_NATURAL;
        if (state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0) return Verdict.UNBREAKABLE;
        if (!level.getWorldBorder().isWithinBounds(pos)) return Verdict.PROTECTED;
        if (PlacedBlocks.isPlaced(level, pos)) return Verdict.BUILT;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (!level.isLoaded(n)) return Verdict.PROTECTED;
            BlockState ns = level.getBlockState(n);
            if (!ns.getFluidState().isEmpty()) return Verdict.FLUID;
            if (ns.hasBlockEntity() || PlacedBlocks.isPlaced(level, n)) return Verdict.BUILT;
        }
        if (protectedAt(level, pos)) return Verdict.PROTECTED;
        return clear ? Verdict.CLEAR : Verdict.DIG;
    }
}
