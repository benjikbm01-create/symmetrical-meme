package com.starhaven.power;

import com.starhaven.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Finds and caches grids. A grid is every power block and conductor (cables, habitat hull) touching each other. Any
 * conductor being placed or removed bumps the level's version, and grids are rebuilt lazily on their next use: no
 * per-tick network reconstruction.
 */
public final class PowerGrids {

    /** Upper bound for one grid's flood fill (a large habitat has a few thousand hull blocks). */
    public static final int MAX_BLOCKS = 12_000;

    private static final Map<Level, PowerGrids> BY_LEVEL = new WeakHashMap<>();

    private final Map<BlockPos, PowerGrid> byNode = new HashMap<>();
    private int version;

    private PowerGrids() {}

    public static PowerGrids of(Level level) {
        return BY_LEVEL.computeIfAbsent(level, l -> new PowerGrids());
    }

    /** A conductor or power block changed at {@code pos}: every grid in the level is rebuilt on next use. */
    public static void invalidate(Level level) {
        if (level.isClientSide()) return;
        PowerGrids grids = of(level);
        grids.version++;
        grids.byNode.clear();
    }

    public static boolean conducts(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModTags.POWER_CONDUCTORS);
    }

    public PowerGrid gridAt(ServerLevel level, BlockPos node) {
        PowerGrid grid = byNode.get(node);
        if (grid != null && grid.version == version) return grid;
        grid = build(level, node);
        for (BlockPos pos : grid.nodes()) byNode.put(pos, grid);
        byNode.put(node.immutable(), grid);
        return grid;
    }

    private PowerGrid build(ServerLevel level, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> nodes = new ArrayList<>();
        queue.add(start.immutable());
        seen.add(start.immutable());
        while (!queue.isEmpty() && seen.size() < MAX_BLOCKS) {
            BlockPos pos = queue.poll();
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PowerNode) nodes.add(pos);
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                if (seen.contains(next) || !level.isLoaded(next) || !conducts(level, next)) continue;
                seen.add(next);
                queue.add(next);
            }
        }
        return new PowerGrid(level, nodes, version);
    }
}
