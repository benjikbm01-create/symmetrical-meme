package com.starhaven.machine;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Stage 7J: one-off moments of a machine sent to watching clients as vanilla block events ({@code level.blockEvent}, the
 * way a chest sends its lid), so an animation can play exactly when it happened: a lightning strike captured, a suit
 * refilled, a vault sorted, the number of players with a screen open. Each event is one small packet to players within
 * 64 blocks, only when it happens; nothing is saved. A block entity keeps one clock and forwards
 * {@link BlockEntity#triggerEvent} to {@link #trigger}; renderers read {@link #ticksSince} and {@link #param}.
 */
public final class BlockEventClock {

    /** A moment: a strike captured (Lightning Harvester), a refill (Oxygen Refill Station), a sort (Storage Vault). */
    public static final int FLASH = 1;
    /** How many players have the screen open (the parameter; Storage Vault drawers). */
    public static final int OPENERS = 2;
    private static final int COUNT = 3;

    private final long[] at = new long[COUNT];
    private final int[] param = new int[COUNT];

    public BlockEventClock() {
        java.util.Arrays.fill(at, Long.MIN_VALUE / 2);
    }

    /** Sends event {@code id} with {@code param} to the clients watching {@code be} (server side; also recorded here). */
    public static void fire(BlockEntity be, int id, int param) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide()) return;
        level.blockEvent(be.getBlockPos(), be.getBlockState().getBlock(), id, param);
    }

    /** Records an event (on the server, which then broadcasts it, and on each client). Returns whether the id is ours. */
    public boolean trigger(Level level, int id, int value) {
        if (id < 1 || id >= COUNT) return false;
        at[id] = level == null ? 0 : level.getGameTime();
        param[id] = value;
        return true;
    }

    /** Game ticks since event {@code id} last happened here (very large if never). */
    public long ticksSince(Level level, int id) {
        return level == null ? Long.MAX_VALUE / 2 : level.getGameTime() - at[id];
    }

    /** The parameter of the last event {@code id} (0 if none). */
    public int param(int id) {
        return param[id];
    }
}
