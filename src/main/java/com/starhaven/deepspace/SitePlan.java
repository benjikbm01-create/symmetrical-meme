package com.starhaven.deepspace;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.Supplier;

/**
 * A deep-space site as a plan: every block it consists of, computed once (deterministically from the site and the world
 * seed) and then placed chunk by chunk by the place's feature, so a structure may be far larger than the area a single
 * feature may touch. Designs are written in a local frame — x across (right), y up, z along (forward) — which the plan
 * turns by the site's rotation; block states turn with it.
 */
public final class SitePlan {

    private final Long2ObjectLinkedOpenHashMap<BlockState> blocks = new Long2ObjectLinkedOpenHashMap<>();
    private final Long2ObjectOpenHashMap<ResourceKey<LootTable>> loot = new Long2ObjectOpenHashMap<>();
    private Long2ObjectOpenHashMap<LongArrayList> byChunk;
    private BoundingBox box;
    private final BlockPos origin;
    private final Rotation rotation;
    public final RandomSource random;

    public SitePlan(BlockPos origin, Rotation rotation, long seed) {
        this.origin = origin;
        this.rotation = rotation;
        this.random = RandomSource.create(seed);
    }

    // ------------------------------------------------------------------ building (local coordinates)

    private int sx, sy, sz;

    /** Shifts the local frame (a part of a design built displaced, e.g. a broken-off stern); (0, 0, 0) to reset. */
    public void shift(int x, int y, int z) {
        sx = x;
        sy = y;
        sz = z;
    }

    public BlockPos world(int x, int y, int z) {
        return new BlockPos(x + sx, y + sy, z + sz).rotate(rotation).offset(origin);
    }

    /** A local horizontal direction turned into the world. */
    public Direction dir(Direction local) {
        return rotation.rotate(local);
    }

    public void set(int x, int y, int z, BlockState s) {
        if (s == null) return;
        long p = world(x, y, z).asLong();
        loot.remove(p);         // whatever stood here (a container too) is replaced
        if (s.isAir()) blocks.remove(p);
        else blocks.put(p, s.rotate(rotation));
        byChunk = null;
    }

    public void set(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    public void remove(int x, int y, int z) {
        set(x, y, z, Blocks.AIR.defaultBlockState());
    }

    public boolean has(int x, int y, int z) {
        return blocks.containsKey(world(x, y, z).asLong());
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

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        BlockState s = b.defaultBlockState();
        fill(x0, y0, z0, x1, y1, z1, () -> s);
    }

    public void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, Blocks.AIR::defaultBlockState);
    }

    /** A loot container (a locker, barrel...) with a loot table, filled when a player first opens it. */
    public void container(int x, int y, int z, BlockState s, ResourceKey<LootTable> table) {
        set(x, y, z, s);
        loot.put(world(x, y, z).asLong(), table);
    }

    public boolean chance(double p) {
        return random.nextDouble() < p;
    }

    /**
     * Tears a ragged hole (radius {@code r}, jittered) out of everything planned, blackening the rim, and scatters some of
     * the torn plating as drifting debris outward. Returns how many blocks were removed.
     */
    public int tear(int cx, int cy, int cz, double r, int dx, int dz, Supplier<BlockState> debris) {
        int removed = 0;
        int ri = (int) Math.ceil(r + 1.5);
        for (int x = -ri; x <= ri; x++) for (int y = -ri; y <= ri; y++) for (int z = -ri; z <= ri; z++) {
            double d = Math.sqrt(x * x + y * y * 1.3 + z * z) + (random.nextDouble() - 0.5) * 1.4;
            if (!has(cx + x, cy + y, cz + z)) continue;
            if (loot.containsKey(world(cx + x, cy + y, cz + z).asLong())) continue;     // a tear never takes a container
            if (d <= r) {
                remove(cx + x, cy + y, cz + z);
                removed++;
            } else if (d <= r + 1.3 && get(cx + x, cy + y, cz + z).isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                set(cx + x, cy + y, cz + z, DeepSpaceBlocks.SCORCHED_HULL);
            }
        }
        for (int i = 0; i < removed / 6; i++) {
            int x = cx + dx * (4 + random.nextInt(10)) + random.nextInt(7) - 3;
            int y = cy + random.nextInt(9) - 4;
            int z = cz + dz * (4 + random.nextInt(10)) + random.nextInt(7) - 3;
            if (!has(x, y, z)) set(x, y, z, debris.get());
        }
        return removed;
    }

    // ------------------------------------------------------------------ placing

    private synchronized void index() {
        if (byChunk != null) return;
        Long2ObjectOpenHashMap<LongArrayList> idx = new Long2ObjectOpenHashMap<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (long p : blocks.keySet()) {
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            idx.computeIfAbsent(ChunkPos.asLong(x >> 4, z >> 4), k -> new LongArrayList()).add(p);
            minX = Math.min(minX, x); minY = Math.min(minY, y); minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x); maxY = Math.max(maxY, y); maxZ = Math.max(maxZ, z);
        }
        box = blocks.isEmpty() ? new BoundingBox(origin) : new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
        byChunk = idx;
    }

    /** The world box the plan occupies. */
    public BoundingBox box() {
        index();
        return box;
    }

    public int size() {
        return blocks.size();
    }

    /** How many planned blocks are of this block (tests, world check). */
    public int count(Block b) {
        int n = 0;
        for (BlockState s : blocks.values()) if (s.is(b)) n++;
        return n;
    }

    public int containers() {
        return loot.size();
    }

    /** Every planned position of a block, in world coordinates. */
    public java.util.List<BlockPos> positions(Block b) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (var e : blocks.long2ObjectEntrySet()) if (e.getValue().is(b)) out.add(BlockPos.of(e.getLongKey()));
        return out;
    }

    /** Where each container stands (world position) and its loot table (tests, world check). */
    public java.util.Map<BlockPos, ResourceKey<LootTable>> lootAt() {
        java.util.Map<BlockPos, ResourceKey<LootTable>> out = new java.util.LinkedHashMap<>();
        for (var e : loot.long2ObjectEntrySet()) out.put(BlockPos.of(e.getLongKey()), e.getValue());
        return out;
    }

    /** The loot tables of the containers (tests). */
    public java.util.Collection<ResourceKey<LootTable>> lootTables() {
        return loot.values();
    }

    /** Places the part of the plan inside one chunk. Returns the number of blocks placed. */
    public int placeIn(WorldGenLevel level, ChunkPos chunk, long seed) {
        index();
        LongArrayList list = byChunk.get(chunk.toLong());
        if (list == null) return 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < list.size(); i++) {
            long p = list.getLong(i);
            m.set(p);
            level.setBlock(m, blocks.get(p), Block.UPDATE_CLIENTS);
            ResourceKey<LootTable> table = loot.get(p);
            if (table != null && level.getBlockEntity(m) instanceof RandomizableContainer c) c.setLootTable(table, seed ^ p);
        }
        return list.size();
    }
}
