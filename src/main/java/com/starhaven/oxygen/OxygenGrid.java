package com.starhaven.oxygen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * One connected oxygen network: generators, storage tanks, distributors, refill stations, docking ports and charging
 * pads joined by oxygen pipes, habitat hull or by touching. Once a second the generators' output moves into the
 * tanks; consumers draw what they need (generator buffers first, then tanks). Nodes in unloaded chunks take no part.
 */
public final class OxygenGrid {

    private final ServerLevel level;
    private final List<BlockPos> nodes;
    final int version;
    private long stamp = Long.MIN_VALUE;

    OxygenGrid(ServerLevel level, List<BlockPos> nodes, int version) {
        this.level = level;
        this.nodes = List.copyOf(nodes);
        this.version = version;
    }

    public List<BlockPos> nodes() {
        return nodes;
    }

    private List<OxygenNode> loaded() {
        List<OxygenNode> out = new ArrayList<>(nodes.size());
        for (BlockPos pos : nodes) {
            if (!level.isLoaded(pos)) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof OxygenNode node && !be.isRemoved()) out.add(node);
        }
        return out;
    }

    /** Called by every node each tick; the first call of each second moves generator output into storage. */
    public void beginTick(long gameTime) {
        if (stamp == gameTime || gameTime % 20 != 0) return;
        stamp = gameTime;
        List<OxygenNode> all = loaded();
        for (OxygenNode producer : all) {
            if (!producer.o2Producer() || producer.o2Stored() <= 0) continue;
            for (OxygenNode tank : all) {
                if (tank.o2Producer() || tank.o2Capacity() <= 0) continue;
                int room = tank.o2Capacity() - tank.o2Stored();
                if (room <= 0) continue;
                int moved = producer.o2Take(Math.min(room, producer.o2Stored()));
                int accepted = tank.o2Put(moved);
                if (accepted < moved) producer.o2Put(moved - accepted);
                if (producer.o2Stored() <= 0) break;
            }
        }
    }

    /** Draws up to {@code amount}: generator buffers first, then storage tanks. Returns what was drawn. */
    public int draw(int amount) {
        if (amount <= 0) return 0;
        int missing = amount;
        List<OxygenNode> all = loaded();
        for (int pass = 0; pass < 2 && missing > 0; pass++) {
            for (OxygenNode node : all) {
                if (missing <= 0) break;
                if (node.o2Producer() != (pass == 0)) continue;
                missing -= node.o2Take(missing);
            }
        }
        return amount - missing;
    }

    /** Puts {@code amount} back into storage (for example what a suit could not take). Returns what was accepted. */
    public int give(int amount) {
        int left = amount;
        for (OxygenNode node : loaded()) {
            if (left <= 0) break;
            if (node.o2Capacity() > 0 && !node.o2Producer()) left -= node.o2Put(left);
        }
        for (OxygenNode node : loaded()) {
            if (left <= 0) break;
            if (node.o2Producer()) left -= node.o2Put(left);
        }
        return amount - left;
    }

    /** O₂ available on the network (tanks and generator buffers). */
    public int stored() {
        long sum = 0;
        for (OxygenNode node : loaded()) sum += node.o2Stored();
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    public int capacity() {
        long sum = 0;
        for (OxygenNode node : loaded()) sum += node.o2Capacity();
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    /** Storage tanks on the network (the HUD and screens say "no storage" when there are none). */
    public int tanks() {
        int n = 0;
        for (OxygenNode node : loaded()) if (!node.o2Producer() && node.o2Capacity() > 0) n++;
        return n;
    }
}
