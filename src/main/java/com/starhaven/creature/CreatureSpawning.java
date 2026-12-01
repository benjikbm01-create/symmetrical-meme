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
 *   <li>the right world (natural spawns only happen in the species' dimension; biome spawners only list its biomes);
 *       night-time for nocturnal land and air animals;</li>
 *   <li>Europa: a solid ceiling over the water: nothing spawns on the open surface or in a lead open to the sky;</li>
 *   <li>its habitat band: water depth under the ceiling (or the surface) and above the floor, near a vent, enclosed
 *       cave water, open deep water, a dark spot for cave drifters; on land its own ground with free air above and no
 *       fluid at its feet (never in lava); in the air ground or an overhang close by (never over an empty void);</li>
 *   <li>near its feed for species that need it (reef blocks, lantern kelp, seeps, lava, crystals, glowfronds);</li>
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
        for (Species sp : Creatures.all()) {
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
        boolean natural = reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION;
        if (natural && !level.getLevel().dimension().equals(sp.dimension())) return false;
        if (natural && !timeAllows(sp, level.getLevel())) return false;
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

    /** Nocturnal land and air animals only come out at night (water species ignore the sky). */
    public static boolean timeAllows(Species sp, net.minecraft.world.level.Level level) {
        return !sp.has(Trait.NOCTURNAL) || sp.medium() == Species.Medium.WATER || !level.isDay();
    }

    /** Habitat rules alone (no dimension, time, rarity or density): used by the predicate and by the GameTests. */
    public static boolean habitatAllows(Species sp, LevelReader level, BlockPos pos) {
        return switch (sp.medium()) {
            case LAND -> LandCreature.standable(level, pos, sp) && feedNear(sp, level, pos);
            case AIR -> airAllows(sp, level, pos);
            case WATER -> sp.habitat().underCeiling() ? underCeilingAllows(sp, level, pos) : openWaterAllows(sp, level, pos);
        };
    }

    /** A spot in the air with ground or an overhang in the band, near its feed if it needs it. */
    static boolean airAllows(Species sp, LevelReader level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir()) return false;
        if (sp.height() > 1.0f && !level.getBlockState(pos.above()).isAir()) return false;
        Column col = probeAir(level, pos, Math.max(sp.ceilingMax(), 0) + 1, sp.floorMax() + 1);
        return airBandOk(sp, col, 0) && feedNear(sp, level, pos);
    }

    /** Neridia's seas: water depth below the surface and height above the floor in the band; big ones need room. */
    static boolean openWaterAllows(Species sp, LevelReader level, BlockPos pos) {
        if (!isWater(level, pos)) return false;
        Column col = probe(level, pos, sp.ceilingMax() + 1, Math.min(96, sp.floorMax() + 1));
        if (col.ceiling() < 0 || col.ceiling() < sp.ceilingMin() || col.ceiling() > sp.ceilingMax()) return false;
        if (col.floor() < 0 ? sp.floorMax() < 64 : col.floor() < sp.floorMin() || col.floor() > sp.floorMax()) return false;
        if (sp.width() >= 2 && !(openAround(level, pos, 6) && openAround(level, pos.above(), 6))) return false;
        return feedNear(sp, level, sp.has(Trait.BOTTOM_DWELLER) ? pos.below(Math.max(0, col.floor())) : pos);
    }

    /** Whether a species that needs its feed nearby has it (bounded, palette-first search). */
    static boolean feedNear(Species sp, LevelReader level, BlockPos pos) {
        if (!sp.feedRequired() || sp.feed() == null) return true;
        return nearestBlock(level, pos, sp.feedH(), sp.feedV(), sp.feed()) != null;
    }

    /**
     * The air column through {@code pos}: blocks of air above it to the first non-air block (an overhang) and below it
     * to the first non-air block (ground, plants, water); -1 = none within the probe.
     */
    public static Column probeAir(BlockGetter level, BlockPos pos, int up, int down) {
        int ceiling = -1, floor = -1;
        boolean solid = false;
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 1; i <= up; i++) {
            m.setY(pos.getY() + i);
            BlockState s = level.getBlockState(m);
            if (!s.isAir()) {
                ceiling = i - 1;
                solid = s.isSolid();
                break;
            }
        }
        for (int i = 1; i <= down; i++) {
            m.setY(pos.getY() - i);
            if (!level.getBlockState(m).isAir()) {
                floor = i - 1;
                break;
            }
        }
        return new Column(ceiling, solid, floor);
    }

    /** In the air band: ground in the floor band below, or an overhang within the ceiling band above. */
    public static boolean airBandOk(Species sp, Column col, int slack) {
        boolean floorOk = col.floor() >= 0 && col.floor() >= sp.floorMin() - slack && col.floor() <= sp.floorMax() + slack;
        boolean ceilingOk = sp.ceilingMax() > 0 && col.ceiling() >= 0 && col.ceiling() >= sp.ceilingMin() - slack
            && col.ceiling() <= sp.ceilingMax() + slack;
        return floorOk || ceilingOk;
    }

    /** Europa: water under a solid ceiling (the ice), in the band, with the habitat's specifics. */
    static boolean underCeilingAllows(Species sp, LevelReader level, BlockPos pos) {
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
            default -> true;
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

    /** The nearest hydrothermal vent within {@code h} blocks horizontally and {@code v} vertically. */
    public static BlockPos nearestVent(LevelReader level, BlockPos pos, int h, int v) {
        return nearestBlock(level, pos, h, v, s -> s.is(ModBlocks.HYDROTHERMAL_VENT));
    }

    /**
     * The nearest block matching {@code what} within {@code h} blocks horizontally and {@code v} vertically. Chunk
     * sections whose block palette cannot hold such a block are skipped without reading a block, so where there is
     * none this costs a handful of palette checks; unloaded chunks are skipped.
     */
    public static BlockPos nearestBlock(LevelReader level, BlockPos pos, int h, int v, java.util.function.Predicate<BlockState> what) {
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
                    if (section.hasOnlyAir() || !section.maybeHas(what)) continue;
                    int x0 = Math.max(lo.getX(), cx << 4), x1 = Math.min(hi.getX(), (cx << 4) + 15);
                    int z0 = Math.max(lo.getZ(), cz << 4), z1 = Math.min(hi.getZ(), (cz << 4) + 15);
                    int y0 = Math.max(lo.getY(), sy << 4), y1 = Math.min(hi.getY(), (sy << 4) + 15);
                    for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                        if (what.test(section.getBlockState(x & 15, y & 15, z & 15))) {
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
