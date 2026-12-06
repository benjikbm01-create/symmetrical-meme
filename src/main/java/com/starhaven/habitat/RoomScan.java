package com.starhaven.habitat;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stage 7H: the flood fill behind hand-built rooms. Starting from the block of air in front of an Atmosphere
 * Controller it walks through every block that does not seal, up to {@link RoomShape#MAX_VOLUME} blocks and
 * {@link RoomShape#MAX_SPAN} blocks away. If it runs out of room first, the room is open and the walk's way out
 * (a shortest path, so it goes straight through the gap) is the leak trail. Prefab modules are walls to it; when it
 * touches one of their free ports, or another hand-built room through an open hatch, those are recorded so the room
 * joins them (shared air, one habitat).
 *
 * <p>What seals: any full, solid block (stone, concrete, glass, hull panels — build with what you like), the blocks
 * in {@code #starhaven:airtight} (pressure windows, the controller), and a block in {@code #starhaven:airtight_when_closed}
 * (the Airlock Hatch) while it is closed. Never: a block in {@code #starhaven:not_airtight} (leaves), fluids, or
 * anything that is not a full cube (slabs, stairs, panes, ordinary doors and trapdoors).
 */
public final class RoomScan {

    public static final TagKey<Block> AIRTIGHT = TagKey.create(Registries.BLOCK, Starhaven.id("airtight"));
    public static final TagKey<Block> AIRTIGHT_WHEN_CLOSED = TagKey.create(Registries.BLOCK, Starhaven.id("airtight_when_closed"));
    public static final TagKey<Block> NOT_AIRTIGHT = TagKey.create(Registries.BLOCK, Starhaven.id("not_airtight"));

    public enum Kind {
        /** Closed: every block of air is known. */
        SEALED,
        /** Open to the outside (or bigger than one controller can keep): see the leak trail. */
        OPEN,
        /** Smaller than {@link RoomShape#MIN_VOLUME}. */
        TOO_SMALL,
        /** The controller faces a wall or another module: there is no room in front of it. */
        BLOCKED,
        /** Part of the room is in a chunk that is not loaded: nothing is decided. */
        UNLOADED,
        /** Aboard a vessel: its interior keeps its own air, so a controller there has nothing to do. */
        VESSEL
    }

    /**
     * @param air   the room's air (SEALED; for OPEN only what was reached)
     * @param leak  the gap the air escapes through (OPEN), best guess from the trail
     * @param path  the trail from the controller out through the gap (OPEN)
     * @param rooms other hand-built rooms touching this one's air (through an open hatch)
     * @param ports prefab module ports this room's air touches: {module id, port index}
     */
    public record Result(Kind kind, LongOpenHashSet air, @Nullable BlockPos leak, List<BlockPos> path, IntSet rooms, List<int[]> ports) {}

    private RoomScan() {}

    /** Whether this block keeps air in. */
    public static boolean seals(BlockGetter level, BlockPos pos, BlockState s) {
        if (s.isAir()) return false;
        if (s.is(NOT_AIRTIGHT)) return false;
        if (s.is(AIRTIGHT_WHEN_CLOSED)) return !s.hasProperty(BlockStateProperties.OPEN) || !s.getValue(BlockStateProperties.OPEN);
        if (s.is(AIRTIGHT) || ModBlocks.isHabitatPart(s)) return true;
        if (!s.getFluidState().isEmpty()) return false;
        return s.isCollisionShapeFullBlock(level, pos);
    }

    public static Result scan(ServerLevel level, BlockPos start, int self, HabitatManager manager) {
        LongOpenHashSet air = new LongOpenHashSet();
        IntSet rooms = new IntOpenHashSet();
        List<int[]> ports = new ArrayList<>();
        if (!level.isLoaded(start)) return new Result(Kind.UNLOADED, air, null, List.of(), rooms, ports);
        // modules near enough to matter (a prefab's box is a wall; another room's air is its own)
        AABB reach = new AABB(start).inflate(RoomShape.MAX_SPAN + 2);
        List<HabitatModule> near = new ArrayList<>();
        for (HabitatModule m : manager.modules()) if (m.id != self && m.box().intersects(reach)) near.add(m);
        if (blocked(level, start, near)) return new Result(Kind.BLOCKED, air, null, List.of(), rooms, ports);

        Long2LongOpenHashMap parent = new Long2LongOpenHashMap();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        LongOpenHashSet walls = new LongOpenHashSet();
        long s0 = start.asLong();
        air.add(s0);
        queue.enqueue(s0);
        BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty()) {
            long c = queue.dequeueLong();
            for (Direction d : Direction.values()) {
                long nl = BlockPos.offset(c, d);
                if (air.contains(nl) || walls.contains(nl)) continue;
                n.set(nl);
                if (Math.abs(n.getX() - start.getX()) > RoomShape.MAX_SPAN || Math.abs(n.getY() - start.getY()) > RoomShape.MAX_SPAN
                    || Math.abs(n.getZ() - start.getZ()) > RoomShape.MAX_SPAN || n.getY() < level.getMinBuildHeight()
                    || n.getY() >= level.getMaxBuildHeight()) {
                    return open(level, parent, c, s0, air, rooms, ports);
                }
                if (!level.isLoaded(n)) return new Result(Kind.UNLOADED, air, null, List.of(), rooms, ports);
                HabitatModule m = owner(near, n);
                if (m != null) {
                    walls.add(nl);
                    if (m.room != null) {
                        rooms.add(m.id);
                    } else {
                        int port = HabitatBuilder.portAt(m, n);
                        if (port >= 0 && (m.link(port) < 0 || m.link(port) == self) && !has(ports, m.id, port)) ports.add(new int[]{m.id, port});
                    }
                    continue;
                }
                if (seals(level, n, level.getBlockState(n))) {
                    walls.add(nl);
                    continue;
                }
                air.add(nl);
                parent.put(nl, c);
                if (air.size() > RoomShape.MAX_VOLUME) return open(level, parent, nl, s0, air, rooms, ports);
                queue.enqueue(nl);
            }
        }
        if (air.size() < RoomShape.MIN_VOLUME) return new Result(Kind.TOO_SMALL, air, null, List.of(), rooms, ports);
        return new Result(Kind.SEALED, air, null, List.of(), rooms, ports);
    }

    private static boolean has(List<int[]> ports, int id, int port) {
        for (int[] p : ports) if (p[0] == id && p[1] == port) return true;
        return false;
    }

    /** The module (prefab box, or another room's air) that owns a block, or null. */
    @Nullable
    private static HabitatModule owner(List<HabitatModule> near, BlockPos pos) {
        HabitatModule room = null;
        for (HabitatModule m : near) {
            if (m.room == null) {
                if (m.contains(pos)) return m;
            } else if (room == null && m.room.interior(pos)) {
                room = m;
            }
        }
        return room;
    }

    private static boolean blocked(ServerLevel level, BlockPos start, List<HabitatModule> near) {
        return seals(level, start, level.getBlockState(start)) || owner(near, start) != null;
    }

    /** The air escaped at {@code far}: the trail back to the controller, and the likeliest gap on it. */
    private static Result open(ServerLevel level, Long2LongOpenHashMap parent, long far, long start, LongOpenHashSet air,
                               IntSet rooms, List<int[]> ports) {
        List<BlockPos> path = new ArrayList<>();
        long c = far;
        int guard = 0;
        while (guard++ < 4096) {
            path.add(BlockPos.of(c));
            if (c == start || !parent.containsKey(c)) break;
            c = parent.get(c);
        }
        Collections.reverse(path);
        // The gap: the cell on the way out with the most sealing blocks round it (a hole in a wall has its edges on
        // every side; open ground or the middle of a room has few). The first such cell from the controller wins.
        BlockPos leak = null;
        int best = -1;
        for (int i = 1; i < path.size(); i++) {
            BlockPos p = path.get(i);
            if (!level.isLoaded(p)) break;
            int around = 0;
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (level.isLoaded(q) && seals(level, q, level.getBlockState(q))) around++;
            }
            if (around > best) {
                best = around;
                leak = p;
            }
        }
        if (path.size() > 64) path = new ArrayList<>(path.subList(0, 64));
        return new Result(Kind.OPEN, air, leak, path, rooms, ports);
    }
}
