package com.starhaven.power;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * One connected electrical grid. Each game tick the solar output of every generator goes into a shared pool; machines
 * draw from the pool first and then from batteries; whatever is left charges the batteries. Nodes in unloaded chunks
 * simply do not take part (no unloaded simulation).
 */
public final class PowerGrid {

    private final ServerLevel level;
    private final List<BlockPos> nodes;
    final int version;
    private long stamp = Long.MIN_VALUE;
    private long pool;
    private long used;
    private long lastGenerated;
    private long lastUsed;

    PowerGrid(ServerLevel level, List<BlockPos> nodes, int version) {
        this.level = level;
        this.nodes = List.copyOf(nodes);
        this.version = version;
    }

    public List<BlockPos> nodes() {
        return nodes;
    }

    private List<PowerNode> loaded() {
        List<PowerNode> out = new ArrayList<>(nodes.size());
        for (BlockPos pos : nodes) {
            if (!level.isLoaded(pos)) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PowerNode node && !be.isRemoved()) out.add(node);
        }
        return out;
    }

    /** Called by every node at the start of its own tick; only the first call per game tick does the work. */
    public void beginTick(long gameTime) {
        if (stamp == gameTime) return;
        List<PowerNode> all = loaded();
        // Last tick's surplus charges the batteries.
        long surplus = pool;
        for (PowerNode node : all) {
            if (surplus <= 0) break;
            surplus -= node.charge(surplus);
        }
        long generated = 0;
        PowerGrids grids = PowerGrids.of(level);
        for (BlockPos pos : nodes) {
            if (!level.isLoaded(pos) || grids.alreadyGenerated(pos, gameTime)) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PowerNode node && !be.isRemoved()) generated += node.generate();
        }
        lastGenerated = generated;
        lastUsed = used;
        pool = generated;
        used = 0;
        stamp = gameTime;
    }

    boolean stampedAt(long gameTime) {
        return stamp == gameTime;
    }

    /** Charges the batteries with whatever is left in the pool (before this grid is replaced by a rebuilt one). */
    void flush() {
        long surplus = pool;
        for (PowerNode node : loaded()) {
            if (surplus <= 0) break;
            surplus -= node.charge(surplus);
        }
        pool = 0;
    }

    /** Draws up to {@code amount}: from this tick's generation, then from batteries. */
    public long draw(long amount) {
        long fromPool = Math.min(pool, amount);
        pool -= fromPool;
        long missing = amount - fromPool;
        if (missing > 0) {
            for (PowerNode node : loaded()) {
                if (missing <= 0) break;
                missing -= node.discharge(missing);
            }
        }
        long taken = amount - missing;
        used += taken;
        return taken;
    }

    /** True if {@code amount} is available right now (pool + batteries), without drawing it. */
    public boolean canDraw(long amount) {
        return pool + stored() >= amount;
    }

    public long stored() {
        long sum = 0;
        for (PowerNode node : loaded()) sum += node.stored();
        return sum;
    }

    public long capacity() {
        long sum = 0;
        for (PowerNode node : loaded()) sum += node.capacity();
        return sum;
    }

    /** Generation during the last complete tick, in E/t. */
    public long generation() {
        return lastGenerated;
    }

    /** Consumption during the last complete tick, in E/t. */
    public long consumption() {
        return lastUsed;
    }
}
