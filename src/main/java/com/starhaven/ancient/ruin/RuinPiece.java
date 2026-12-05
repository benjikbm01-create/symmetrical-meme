package com.starhaven.ancient.ruin;

import com.starhaven.ancient.AncientContent;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.List;

/**
 * The one piece of a ruin: it remembers how to rebuild the ruin's plan (design, palette, origin, rotation, seed — the
 * plan itself is never saved) and its rooms, and places the part of the plan inside each chunk as that chunk is
 * generated. Rooms are saved with the piece so the wards and gravity fields can be found from the chunk's structure
 * references without rebuilding the plan ({@link Wards}).
 */
public final class RuinPiece extends StructurePiece {

    /** World checks only: time spent placing ruins and the blocks placed ({@code -Dstarhaven.ruinstats=true}). */
    public static final java.util.concurrent.atomic.AtomicLong NANOS = new java.util.concurrent.atomic.AtomicLong();
    public static final java.util.concurrent.atomic.AtomicLong BLOCKS = new java.util.concurrent.atomic.AtomicLong();

    private final String design, palette;
    private final BlockPos origin;
    private final Rotation rotation;
    private final long seed;
    private final List<RuinPlan.Room> rooms;

    public RuinPiece(String design, String palette, BlockPos origin, Rotation rotation, long seed, RuinPlan plan) {
        super(AncientContent.RUIN_PIECE, 0, plan.box());
        this.design = design;
        this.palette = palette;
        this.origin = origin;
        this.rotation = rotation;
        this.seed = seed;
        this.rooms = List.copyOf(plan.rooms());
    }

    public RuinPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(AncientContent.RUIN_PIECE, tag);
        this.design = tag.getString("design");
        this.palette = tag.getString("palette");
        this.origin = BlockPos.of(tag.getLong("origin"));
        this.rotation = Rotation.values()[tag.getInt("rotation")];
        this.seed = tag.getLong("seed");
        List<RuinPlan.Room> rs = new ArrayList<>();
        ListTag list = tag.getList("rooms", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) rs.add(RuinPlan.Room.load(list.getCompound(i)));
        this.rooms = List.copyOf(rs);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("design", design);
        tag.putString("palette", palette);
        tag.putLong("origin", origin.asLong());
        tag.putInt("rotation", rotation.ordinal());
        tag.putLong("seed", seed);
        ListTag list = new ListTag();
        for (RuinPlan.Room r : rooms) list.add(r.save());
        tag.put("rooms", list);
    }

    public String design() {
        return design;
    }

    public String palette() {
        return palette;
    }

    public BlockPos origin() {
        return origin;
    }

    public long seed() {
        return seed;
    }

    public Rotation rotation() {
        return rotation;
    }

    public List<RuinPlan.Room> rooms() {
        return rooms;
    }

    /** The ruin's plan (rebuilt from the piece if the cache no longer holds it). */
    public RuinPlan plan() {
        return RuinPlans.plan(design, palette, origin, rotation, seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        long t0 = System.nanoTime();
        RuinPlan plan = plan();
        int water = RuinDesigns.get(design).mode() == RuinDesigns.Mode.UNDERWATER ? generator.getSeaLevel() - 1 : Integer.MIN_VALUE;
        int n = place(level, plan, chunkBox, water, seed);
        if (RuinStructure.STATS) {
            NANOS.addAndGet(System.nanoTime() - t0);
            BLOCKS.addAndGet(n);
        }
    }

    /**
     * Places the part of a plan inside a box (one chunk during world generation; anything in a GameTest): blocks
     * (carved air becomes water under the water line), loot tables, block-entity set-ups, foundations down to the
     * ground, guardians. Returns the number of blocks placed.
     */
    public static int place(WorldGenLevel level, RuinPlan plan, BoundingBox box, int water, long seed) {
        int n = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        LongArrayList list = plan.indexIn(box);
        for (int i = 0; i < list.size(); i++) {
            long p = list.getLong(i);
            m.set(p);
            if (!box.isInside(m)) continue;
            BlockState s = plan.blocks().get(p);
            if (m.getY() <= water) {
                if (s.isAir()) s = Blocks.WATER.defaultBlockState();
                else if (s.hasProperty(BlockStateProperties.WATERLOGGED)) s = s.setValue(BlockStateProperties.WATERLOGGED, true);
            }
            level.setBlock(m, s, Block.UPDATE_CLIENTS);
            n++;
            if (!s.getFluidState().isEmpty()) level.scheduleTick(m.immutable(), s.getFluidState().getType(), 0);
            // shapes (walls, stairs, vines) settle when the chunk finishes generating; a live level (tests placing a
            // plan) has no such pass and only logs a warning, so there the shapes stay as planned
            if (needsShape(s) && !(level instanceof net.minecraft.server.level.ServerLevel)) level.getChunk(m).markPosForPostprocessing(m.immutable());
            ResourceKey<LootTable> table = plan.lootMap().get(p);
            if (table != null && level.getBlockEntity(m) instanceof RandomizableContainer c) c.setLootTable(table, seed ^ p);
            CompoundTag setup = plan.setupMap().get(p);
            if (setup != null && level.getBlockEntity(m) instanceof RuinPlan.Configurable c) c.configure(setup.copy());
        }
        // foundations: fill down to the ground under blocks standing over a dip
        for (var e : plan.foundationMap().long2ObjectEntrySet()) {
            m.set(e.getLongKey());
            if (!box.isInside(m)) continue;
            BlockState f = e.getValue();
            for (int d = 1; d <= 16; d++) {
                m.move(0, -1, 0);
                if (m.getY() < box.minY() || m.getY() <= level.getMinBuildHeight()) break;
                BlockState here = level.getBlockState(m);
                if (!(here.isAir() || here.canBeReplaced() || !here.getFluidState().isEmpty())) break;
                if (plan.blocks().containsKey(m.asLong())) break;
                level.setBlock(m, f, Block.UPDATE_CLIENTS);
                n++;
            }
        }
        for (RuinPlan.Spawn sp : plan.spawns()) {
            if (!box.isInside(sp.pos())) continue;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(sp.entity()));
            var e = type.create(level.getLevel());
            if (!(e instanceof Mob mob)) continue;
            mob.moveTo(sp.pos().getX() + 0.5, sp.pos().getY(), sp.pos().getZ() + 0.5, (seed ^ sp.pos().asLong()) % 360, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(sp.pos()), MobSpawnType.STRUCTURE, null);
            mob.setPersistenceRequired();
            level.addFreshEntityWithPassengers(mob);
        }
        return n;
    }

    private static boolean needsShape(BlockState s) {
        Block b = s.getBlock();
        return b instanceof WallBlock || b instanceof StairBlock || b instanceof CrossCollisionBlock || s.is(Blocks.VINE);
    }

    /** For log lines. */
    @Override
    public String toString() {
        return "RuinPiece[" + design + "/" + palette + " at " + origin + "]";
    }
}
