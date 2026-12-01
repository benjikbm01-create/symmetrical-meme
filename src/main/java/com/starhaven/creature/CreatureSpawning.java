package com.starhaven.creature;

import com.starhaven.creature.Species.Trait;
import com.starhaven.registry.ModBlocks;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Where wildlife may appear. Vanilla natural spawning does the rest: the mob category caps (per player area), the
 * 24-block minimum distance from players and the despawn distances all apply as for fish. On top of that each species
 * has a placement predicate ({@link #canSpawn}) that checks, with bounded block probes:
 * <ul>
 *   <li>the right world (natural spawns only happen in the species' dimension; biome spawners only list Europa's);</li>
 *   <li>a solid ceiling over the water: nothing spawns on the open surface or in a lead open to the sky;</li>
 *   <li>its habitat band: water depth under the ceiling and above the floor, near a vent, enclosed cave water, open
 *       deep water, a dark spot for cave drifters;</li>
 *   <li>a density cap: at most N of the species within R blocks (e.g. one Veilwhale in 192 blocks);</li>
 *   <li>for rare species, one success in {@code rarity} otherwise-valid attempts.</li>
 * </ul>
 */
public final class CreatureSpawning {

    /** Water depth above (to the first non-water block) and below (to the floor); -1 = not found within the probe. */
    public record Column(int ceiling, boolean solidCeiling, int floor) {}

    private CreatureSpawning() {}

    /** Adds every species to its biomes' spawner lists (Fabric biome modification: no world data is changed). */
    public static void init() {
        for (Species sp : CreatureSpecies.ALL) {
            EntityType<?> type = Creatures.type(sp);
            BiomeModifications.addSpawn(BiomeSelectors.includeByKey(sp.biomes()), sp.category(), type, sp.weight(),
                sp.groupMin(), sp.groupMax());
        }
    }

    public static boolean isWater(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    /** Probes the column through {@code pos}: at most {@code up} blocks up and {@code down} blocks down. */
    public static Column probe(BlockGetter level, BlockPos pos, int up, int down) {
        int ceiling = -1, floor = -1;
        boolean solid = false;
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 1; i <= up; i++) {
            m.setY(pos.getY() + i);
            if (!isWater(level, m)) {
                ceiling = i - 1;
                BlockState s = level.getBlockState(m);
                solid = s.isSolid();
                break;
            }
        }
        for (int i = 1; i <= down; i++) {
            m.setY(pos.getY() - i);
            if (!isWater(level, m)) {
                floor = i - 1;
                break;
            }
        }
        return new Column(ceiling, solid, floor);
    }

    /** The placement predicate registered for each species' entity type. */
    public static boolean canSpawn(Species sp, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if ((reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION)
            && !level.getLevel().dimension().equals(sp.dimension())) return false;
        if (!habitatAllows(sp, level, pos)) return false;
        if (sp.has(Trait.RARE)) {
            if (!rareRegion(level.getLevel().getSeed(), pos)) return false;
            if (rareCoolingDown(sp, level.getLevel())) return false;
            if (sp.rarity() > 1 && random.nextInt(sp.rarity()) != 0) return false;
        }
        return densityAllows(sp, level, pos);
    }

    /** Ticks between two natural spawns of a rare species in one world (10 minutes). */
    public static final long RARE_COOLDOWN = 12_000;
    /** Last natural spawn of each rare species per world (memory only: a restart forgets it, nothing is saved). */
    private static final java.util.Map<String, Long> RARE_LAST = new java.util.concurrent.ConcurrentHashMap<>();

    private static String rareKey(Species sp, net.minecraft.world.level.Level level) {
        return level.dimension().location() + "|" + sp.id();
    }

    public static boolean rareCoolingDown(Species sp, net.minecraft.world.level.Level level) {
        Long last = RARE_LAST.get(rareKey(sp, level));
        long now = level.getGameTime();
        return last != null && now >= last && now - last < RARE_COOLDOWN;
    }

    /** Called when a rare animal really spawned naturally: starts the cooldown. */
    public static void noteRareSpawn(Species sp, net.minecraft.world.level.Level level) {
        RARE_LAST.put(rareKey(sp, level), level.getGameTime());
    }

    /**
     * Rare species only roam one in three 512×512 regions (fixed per world seed), so many dives meet none at all and
     * a sighting stays special.
     */
    public static boolean rareRegion(long seed, BlockPos pos) {
        long h = net.minecraft.util.Mth.getSeed(Math.floorDiv(pos.getX(), 512), (int) (seed ^ (seed >>> 32)), Math.floorDiv(pos.getZ(), 512));
        return Math.floorMod(h ^ (h >>> 17), 3) == 0;
    }

    /** Habitat rules alone (no dimension, rarity or density): used by the predicate and by the GameTests. */
    public static boolean habitatAllows(Species sp, LevelReader level, BlockPos pos) {
        if (!isWater(level, pos)) return false;
        Column col = probe(level, pos, Math.max(sp.ceilingMax(), 24) + 1, Math.min(96, sp.floorMax() + 1));
        // always under a solid ceiling (the ice): never on the open surface
        if (col.ceiling() < 0 || !col.solidCeiling()) return false;
        if (col.ceiling() < sp.ceilingMin() || col.ceiling() > sp.ceilingMax()) return false;
        if (col.floor() >= 0 && (col.floor() < sp.floorMin() || col.floor() > sp.floorMax())) return false;
        if (col.floor() < 0 && sp.floorMax() < 64) return false;
        return switch (sp.habitat()) {
            case UNDER_ICE, MID_WATER -> true;
            case ICE_CAVE_WATER -> enclosure(level, pos, 6) >= 2 && level.getBrightness(LightLayer.BLOCK, pos) <= 6;
            case VENT_FIELD -> nearVent(level, pos.below(Math.max(0, col.floor())), 8, 3);
            case DEEP_OPEN_WATER -> openAround(level, pos, 10) && openAround(level, pos.above(2), 10);
        };
    }

    /** No more than the species' cap within its density radius (loaded entities only). */
    public static boolean densityAllows(Species sp, LevelReader level, BlockPos pos) {
        return count(sp, level, pos, sp.densityRadius()) < sp.densityCap();
    }

    public static int count(Species sp, LevelReader level, BlockPos pos, double radius) {
        if (!(level instanceof net.minecraft.world.level.EntityGetter getter)) return 0;
        AABB box = new AABB(pos).inflate(radius, Math.min(radius, 64), radius);
        return getter.getEntitiesOfClass(Mob.class, box, m -> m instanceof Wildlife w && w.species() == sp).size();
    }

    /** How many of the four horizontal directions hit a solid block within {@code reach}. */
    static int enclosure(BlockGetter level, BlockPos pos, int reach) {
        int walls = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos.MutableBlockPos m = pos.mutable();
            for (int i = 1; i <= reach; i++) {
                m.move(d);
                if (!isWater(level, m)) {
                    if (level.getBlockState(m).isSolid()) walls++;
                    break;
                }
            }
        }
        return walls;
    }

    static boolean openAround(BlockGetter level, BlockPos pos, int reach) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos.MutableBlockPos m = pos.mutable();
            for (int i = 1; i <= reach; i += 2) {
                m.move(d, i == 1 ? 1 : 2);
                if (!isWater(level, m)) return false;
            }
        }
        return true;
    }

    /**
     * The nearest hydrothermal vent within {@code h} blocks horizontally and {@code v} vertically. Chunk sections whose
     * block palette cannot hold a vent are skipped without reading a block, so on most of the sea floor this costs a
     * handful of palette checks.
     */
    public static BlockPos nearestVent(LevelReader level, BlockPos pos, int h, int v) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos lo = pos.offset(-h, -v, -h), hi = pos.offset(h, v, h);
        for (int cx = lo.getX() >> 4; cx <= hi.getX() >> 4; cx++) {
            for (int cz = lo.getZ() >> 4; cz <= hi.getZ() >> 4; cz++) {
                var chunk = level.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (int sy = lo.getY() >> 4; sy <= hi.getY() >> 4; sy++) {
                    int index = chunk.getSectionIndexFromSectionY(sy);
                    if (index < 0 || index >= chunk.getSectionsCount()) continue;
                    var section = chunk.getSection(index);
                    if (section.hasOnlyAir() || !section.maybeHas(s -> s.is(ModBlocks.HYDROTHERMAL_VENT))) continue;
                    int x0 = Math.max(lo.getX(), cx << 4), x1 = Math.min(hi.getX(), (cx << 4) + 15);
                    int z0 = Math.max(lo.getZ(), cz << 4), z1 = Math.min(hi.getZ(), (cz << 4) + 15);
                    int y0 = Math.max(lo.getY(), sy << 4), y1 = Math.min(hi.getY(), (sy << 4) + 15);
                    for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                        if (section.getBlockState(x & 15, y & 15, z & 15).is(ModBlocks.HYDROTHERMAL_VENT)) {
                            BlockPos p = new BlockPos(x, y, z);
                            double d = p.distSqr(pos);
                            if (d < bestD) {
                                bestD = d;
                                best = p;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    static boolean nearVent(LevelReader level, BlockPos pos, int h, int v) {
        return nearestVent(level, pos, h, v) != null;
    }
}
