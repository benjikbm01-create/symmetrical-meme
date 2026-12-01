package com.starhaven.oxygen;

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
 * Finds and caches oxygen networks, like {@link com.starhaven.power.PowerGrids}: a network is every oxygen block and
 * conductor (oxygen pipes, habitat hull) touching each other. Any conductor change invalidates the level's networks
 * (power and oxygen share the invalidation), which are rebuilt lazily with a bounded flood fill on next use.
 */
public final class OxygenGrids {

    public static final int MAX_BLOCKS = 12_000;

    private static final Map<Level, OxygenGrids> BY_LEVEL = new WeakHashMap<>();

    private final Map<BlockPos, OxygenGrid> byNode = new HashMap<>();
    private int version;

    private OxygenGrids() {}

    public static OxygenGrids of(Level level) {
        return BY_LEVEL.computeIfAbsent(level, l -> new OxygenGrids());
    }

    public static void invalidate(Level level) {
        if (level.isClientSide()) return;
        OxygenGrids grids = of(level);
        grids.version++;
        grids.byNode.clear();
    }

    public static boolean conducts(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModTags.OXYGEN_CONDUCTORS);
    }

    public OxygenGrid gridAt(ServerLevel level, BlockPos node) {
        OxygenGrid grid = byNode.get(node);
        if (grid != null && grid.version == version) return grid;
        grid = build(level, node);
        for (BlockPos pos : grid.nodes()) byNode.put(pos, grid);
        byNode.put(node.immutable(), grid);
        return grid;
    }

    private OxygenGrid build(ServerLevel level, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> nodes = new ArrayList<>();
        queue.add(start.immutable());
        seen.add(start.immutable());
        while (!queue.isEmpty() && seen.size() < MAX_BLOCKS) {
            BlockPos pos = queue.poll();
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof OxygenNode) nodes.add(pos);
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                if (seen.contains(next) || !level.isLoaded(next) || !conducts(level, next)) continue;
                seen.add(next);
                queue.add(next);
            }
        }
        return new OxygenGrid(level, nodes, version);
    }
}
