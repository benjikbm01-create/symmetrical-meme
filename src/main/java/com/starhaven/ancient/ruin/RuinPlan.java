package com.starhaven.ancient.ruin;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * An ancient ruin as a plan: every block it consists of (air included: a plan carves its rooms out of the ground),
 * computed once and deterministically from its design, palette, origin, rotation and seed, then placed chunk by chunk
 * by its structure piece ({@link RuinPiece}). Designs are written in a local frame — x across (right), y up, z along
 * (forward) — which the plan turns by its rotation; block states turn with it.
 *
 * <p>Besides blocks a plan holds: loot containers, block-entity set-ups (puzzle mechanisms, guardian cores, the
 * reliquaries), foundations (a column filled down to the ground under a block, so nothing floats on uneven land),
 * guardians to place, and its rooms: warded puzzle rooms and arenas, and ancient gravity fields ({@link Room}).
 */
public final class RuinPlan {

    /** What a room is for: a warded puzzle room, a warded guardian arena, or an ancient gravity field (in orbit). */
    public enum Kind { PUZZLE, ARENA, GRAVITY }

    /** A room of the plan in world coordinates; {@code controller} is its mechanism or guardian core (or null). */
    public record Room(String id, Kind kind, BoundingBox box, BlockPos controller, float gravity) {
        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("id", id);
            t.putString("kind", kind.name());
            t.putIntArray("box", new int[]{box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
            if (controller != null) t.putLong("controller", controller.asLong());
            t.putFloat("gravity", gravity);
            return t;
        }

        public static Room load(CompoundTag t) {
            int[] b = t.getIntArray("box");
            return new Room(t.getString("id"), Kind.valueOf(t.getString("kind")), new BoundingBox(b[0], b[1], b[2], b[3], b[4], b[5]),
                t.contains("controller") ? BlockPos.of(t.getLong("controller")) : null, t.getFloat("gravity"));
        }
    }

    /** A guardian placed with the ruin (entity id, world position). */
    public record Spawn(String entity, BlockPos pos) {}

    private final Long2ObjectLinkedOpenHashMap<BlockState> blocks = new Long2ObjectLinkedOpenHashMap<>();
    private final Long2ObjectOpenHashMap<ResourceKey<LootTable>> loot = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<CompoundTag> setups = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<BlockState> foundations = new Long2ObjectOpenHashMap<>();
    private final List<Spawn> spawns = new ArrayList<>();
    private final List<Room> rooms = new ArrayList<>();
    private final BlockPos origin;
    private final Rotation rotation;
    public final RandomSource random;
    private BoundingBox box;
    private int sx, sy, sz;

    public RuinPlan(BlockPos origin, Rotation rotation, long seed) {
        this.origin = origin;
        this.rotation = rotation;
        this.random = RandomSource.create(seed);
    }

    public BlockPos origin() {
        return origin;
    }

    public Rotation rotation() {
        return rotation;
    }

    // ------------------------------------------------------------------ the local frame

    /** Shifts the local frame (a part of a design built elsewhere: a room at the end of a corridor); 0,0,0 resets. */
    public void shift(int x, int y, int z) {
        sx = x;
        sy = y;
        sz = z;
    }

    public int shiftX() { return sx; }
    public int shiftY() { return sy; }
    public int shiftZ() { return sz; }

    public BlockPos world(int x, int y, int z) {
        return new BlockPos(x + sx, y + sy, z + sz).rotate(rotation).offset(origin);
    }

    /** A local horizontal direction turned into the world. */
    public Direction dir(Direction local) {
        return local.getAxis().isVertical() ? local : rotation.rotate(local);
    }

    // ------------------------------------------------------------------ building

    public void set(int x, int y, int z, BlockState s) {
        if (s == null) return;
        long p = world(x, y, z).asLong();
        loot.remove(p);
        setups.remove(p);
        blocks.put(p, s.rotate(rotation));
        box = null;
        byChunk = null;
    }

    public void set(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    /** Carves: the position becomes air (or water, below the water line of a sunken ruin). */
    public void air(int x, int y, int z) {
        set(x, y, z, Blocks.AIR.defaultBlockState());
    }

    /** Forgets a position: whatever the ground has there stays. */
    public void keep(int x, int y, int z) {
        long p = world(x, y, z).asLong();
        blocks.remove(p);
        loot.remove(p);
        setups.remove(p);
        foundations.remove(p);
        box = null;
        byChunk = null;
    }

    public boolean has(int x, int y, int z) {
        return blocks.containsKey(world(x, y, z).asLong());
    }

    /** Whether something solid (not air) is planned here. */
    public boolean solid(int x, int y, int z) {
        BlockState s = blocks.get(world(x, y, z).asLong());
        return s != null && !s.isAir();
    }

    public BlockState get(int x, int y, int z) {
        BlockState s = blocks.get(world(x, y, z).asLong());
        return s == null ? Blocks.AIR.defaultBlockState() : s;
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Supplier<BlockState> s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s.get());
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        fill(x0, y0, z0, x1, y1, z1, () -> s);
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        fill(x0, y0, z0, x1, y1, z1, b.defaultBlockState());
    }

    public void carve(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, Blocks.AIR.defaultBlockState());
    }

    /** A loot container with its loot table (filled when a player first opens it). */
    public void container(int x, int y, int z, BlockState s, ResourceKey<LootTable> table) {
        set(x, y, z, s);
        loot.put(world(x, y, z).asLong(), table);
    }

    /** A block entity's configuration, handed to it when the block is placed ({@link Configurable}). */
    public void setup(int x, int y, int z, CompoundTag tag) {
        setups.put(world(x, y, z).asLong(), tag);
    }

    /** The configuration planned for a position (world coordinates), or null. */
    public CompoundTag setupAt(BlockPos p) {
        return setups.get(p.asLong());
    }

    /** Under this (planned) block, fill down with {@code s} until the ground is reached (at most 16 blocks). */
    public void foundation(int x, int y, int z, BlockState s) {
        foundations.put(world(x, y, z).asLong(), s);
    }

    public void spawn(String entity, int x, int y, int z) {
        spawns.add(new Spawn(entity, world(x, y, z)));
    }

    /** A room from two local corners (inclusive); its controller (mechanism, core) at local coordinates, or null. */
    public void room(String id, Kind kind, int x0, int y0, int z0, int x1, int y1, int z1, int[] controller, float gravity) {
        BlockPos a = world(x0, y0, z0), b = world(x1, y1, z1);
        BoundingBox bb = new BoundingBox(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
            Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        rooms.add(new Room(id, kind, bb, controller == null ? null : world(controller[0], controller[1], controller[2]), gravity));
    }

    public List<Room> rooms() {
        return rooms;
    }

    public List<Spawn> spawns() {
        return spawns;
    }

    public boolean chance(double p) {
        return random.nextDouble() < p;
    }

    public int between(int lo, int hi) {
        return lo + random.nextInt(hi - lo + 1);
    }

    // ------------------------------------------------------------------ queries

    public BoundingBox box() {
        if (box != null) return box;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (long p : blocks.keySet()) {
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            minX = Math.min(minX, x); minY = Math.min(minY, y); minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x); maxY = Math.max(maxY, y); maxZ = Math.max(maxZ, z);
        }
        if (!foundations.isEmpty()) minY -= 16;
        for (Room r : rooms) {
            minX = Math.min(minX, r.box().minX()); minY = Math.min(minY, r.box().minY()); minZ = Math.min(minZ, r.box().minZ());
            maxX = Math.max(maxX, r.box().maxX()); maxY = Math.max(maxY, r.box().maxY()); maxZ = Math.max(maxZ, r.box().maxZ());
        }
        box = blocks.isEmpty() ? new BoundingBox(origin) : new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
        return box;
    }

    public int size() {
        return blocks.size();
    }

    /** How many planned blocks are of this block. */
    public int count(Block b) {
        int n = 0;
        for (BlockState s : blocks.values()) if (s.is(b)) n++;
        return n;
    }

    /** Every planned position of a block (world coordinates). */
    public List<BlockPos> positions(Block b) {
        List<BlockPos> out = new ArrayList<>();
        for (var e : blocks.long2ObjectEntrySet()) if (e.getValue().is(b)) out.add(BlockPos.of(e.getLongKey()));
        return out;
    }

    /** The planned state at a world position, or null if the plan leaves it alone. */
    public BlockState at(BlockPos p) {
        return blocks.get(p.asLong());
    }

    public Map<BlockPos, ResourceKey<LootTable>> lootAt() {
        Map<BlockPos, ResourceKey<LootTable>> out = new LinkedHashMap<>();
        for (var e : loot.long2ObjectEntrySet()) out.put(BlockPos.of(e.getLongKey()), e.getValue());
        return out;
    }

    public Map<BlockPos, CompoundTag> setups() {
        Map<BlockPos, CompoundTag> out = new LinkedHashMap<>();
        for (var e : setups.long2ObjectEntrySet()) out.put(BlockPos.of(e.getLongKey()), e.getValue());
        return out;
    }

    /** Every planned position and state (tests and the world check walk it). */
    public Long2ObjectLinkedOpenHashMap<BlockState> blocks() {
        return blocks;
    }

    private it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<it.unimi.dsi.fastutil.longs.LongArrayList> byChunk;

    /** The planned positions in the chunks a box touches (indexed by chunk once). */
    public synchronized it.unimi.dsi.fastutil.longs.LongArrayList indexIn(BoundingBox b) {
        if (byChunk == null) {
            byChunk = new it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap<>();
            for (long p : blocks.keySet()) {
                long c = net.minecraft.world.level.ChunkPos.asLong(BlockPos.getX(p) >> 4, BlockPos.getZ(p) >> 4);
                byChunk.computeIfAbsent(c, k -> new it.unimi.dsi.fastutil.longs.LongArrayList()).add(p);
            }
        }
        it.unimi.dsi.fastutil.longs.LongArrayList out = new it.unimi.dsi.fastutil.longs.LongArrayList();
        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
            for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                var l = byChunk.get(net.minecraft.world.level.ChunkPos.asLong(cx, cz));
                if (l != null) out.addAll(l);
            }
        return out;
    }

    Long2ObjectOpenHashMap<ResourceKey<LootTable>> lootMap() {
        return loot;
    }

    Long2ObjectOpenHashMap<CompoundTag> setupMap() {
        return setups;
    }

    Long2ObjectOpenHashMap<BlockState> foundationMap() {
        return foundations;
    }

    /** A block entity that takes its configuration from the plan when the ruin is placed. */
    public interface Configurable {
        void configure(CompoundTag tag);
    }
}
