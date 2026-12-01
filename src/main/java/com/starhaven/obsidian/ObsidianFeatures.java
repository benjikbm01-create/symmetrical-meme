package com.starhaven.obsidian;

import com.starhaven.Starhaven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.function.Consumer;

/**
 * The surfaces of the Obsidian worlds, one decoration feature per world (each biome of a world lists it in the same
 * place, so the feature order stays global): Ferrus' lichen, rustcaps and wireweed, its magnetite formations and the
 * lode outcrops (on the surface and on the floors of the deep caverns); Tempest's storm grass and conductive spires
 * with lightning-fused fulgurite at their feet; Infernum's glowing magma fissures, basalt and obsidian formations and
 * the heat-loving plants beside the fissures.
 */
public final class ObsidianFeatures {

    /** Nothing dangerous or tall is placed this close to a world's origin (where ships land). */
    public static final int HOME_CLEAR = 24;

    private ObsidianFeatures() {}

    public static void init() {
        register("ferrus_growth", ObsidianFeatures::ferrus);
        register("tempest_growth", ObsidianFeatures::tempest);
        register("infernum_growth", ObsidianFeatures::infernum);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("obsidian_salvage_site"), new ObsidianSites.SiteFeature());
    }

    private static void register(String name, Consumer<FeaturePlaceContext<NoneFeatureConfiguration>> body) {
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id(name), new Feature<>(NoneFeatureConfiguration.CODEC) {
            @Override
            public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
                body.accept(context);
                return true;
            }
        });
    }

    static BlockPos top(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
    }

    static boolean biome(WorldGenLevel level, BlockPos pos, String path) {
        return level.getBiome(pos).unwrapKey().map(k -> k.location().getPath().equals(path)).orElse(false);
    }

    static boolean nearHome(BlockPos p, int r) {
        return (long) p.getX() * p.getX() + (long) p.getZ() * p.getZ() < (long) r * r;
    }

    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }

    private static void plantAt(WorldGenLevel level, BlockPos g, BlockState plant) {
        if (level.isEmptyBlock(g) && plant.canSurvive(level, g)) set(level, g, plant);
    }

    private static void plant(WorldGenLevel level, BlockPos o, RandomSource r, BlockState plant) {
        plantAt(level, top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16)), plant);
    }

    // ------------------------------------------------------------------ Ferrus

    private static void ferrus(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockPos mid = top(level, o.getX() + 8, o.getZ() + 8);
        boolean dunes = biome(level, mid, "ferrus_rust_dunes");
        boolean mountains = biome(level, mid, "ferrus_iron_mountains");
        // metal lichen creeps over bare rock
        for (int i = 0; i < (dunes ? 2 : 9); i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            BlockState below = level.getBlockState(g.below());
            if (level.isEmptyBlock(g) && (below.is(ObsidianBlocks.FERRUS_ROCK) || below.is(ObsidianBlocks.IRONSTONE))) {
                for (int k = 0; k < 4; k++) {
                    BlockPos q = top(level, g.getX() + r.nextInt(5) - 2, g.getZ() + r.nextInt(5) - 2);
                    BlockState b2 = level.getBlockState(q.below());
                    if (level.isEmptyBlock(q) && (b2.is(ObsidianBlocks.FERRUS_ROCK) || b2.is(ObsidianBlocks.IRONSTONE))) {
                        set(level, q, ObsidianBlocks.METAL_LICHEN.defaultBlockState());
                    }
                }
            }
        }
        for (int i = 0; i < (mountains ? 1 : 3); i++) plant(level, o, r, ObsidianBlocks.RUSTCAP.defaultBlockState());
        for (int i = 0; i < (dunes ? 5 : 2); i++) plant(level, o, r, ObsidianBlocks.WIREWEED.defaultBlockState());
        // magnetite formations: black metallic pillars with side spikes, on the dark plains (and a few elsewhere)
        if (r.nextInt(dunes ? 14 : mountains ? 9 : 7) == 0) {
            BlockPos g = top(level, o.getX() + 3 + r.nextInt(10), o.getZ() + 3 + r.nextInt(10));
            if (!nearHome(g, HOME_CLEAR) && !level.getBlockState(g.below()).isAir()) formation(level, g, r);
        }
        // lode outcrops: a seam of rich rock breaking the surface, ringed with magnetite
        if (r.nextInt(mountains ? 4 : 6) == 0) {
            BlockPos g = top(level, o.getX() + 4 + r.nextInt(8), o.getZ() + 4 + r.nextInt(8)).below();
            if (!nearHome(g, HOME_CLEAR) && level.getBlockState(g).isSolid()) lode(level, g, r, true);
        }
        // the deep caverns: lode seams on their floors (y -50..30)
        if (r.nextInt(3) == 0) {
            int x = o.getX() + 2 + r.nextInt(12), z = o.getZ() + 2 + r.nextInt(12);
            for (int y = 30; y > -50; y--) {
                BlockPos p = new BlockPos(x, y, z);
                if (level.isEmptyBlock(p) && level.getBlockState(p.below()).is(ObsidianBlocks.FERRUS_ROCK)) {
                    lode(level, p.below(), r, false);
                    break;
                }
            }
        }
    }

    static void formation(WorldGenLevel level, BlockPos g, RandomSource r) {
        int h = 3 + r.nextInt(6);
        BlockState mag = ObsidianBlocks.MAGNETITE.defaultBlockState();
        for (int y = -1; y < h; y++) {
            set(level, g.above(y), mag);
            if (y < h / 3) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (r.nextInt(3) != 0) set(level, g.above(y).relative(d), ObsidianBlocks.IRONSTONE.defaultBlockState());
                }
            }
            if (y > 1 && y < h - 1 && r.nextInt(4) == 0) {
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                set(level, g.above(y).relative(d), mag);
                if (r.nextBoolean()) set(level, g.above(y + 1).relative(d), mag);
            }
        }
    }

    static void lode(WorldGenLevel level, BlockPos g, RandomSource r, boolean surface) {
        BlockState lode = ObsidianBlocks.FERRUS_LODE.defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) + Math.abs(dz) == 2 && r.nextBoolean()) continue;
                for (int dy = 0; dy >= -2; dy--) {
                    BlockPos p = g.offset(dx, dy, dz);
                    if (level.getBlockState(p).isSolid()) set(level, p, lode);
                }
            }
        }
        if (surface) {
            for (int i = 0; i < 4; i++) {
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                BlockPos p = g.relative(d, 2).above();
                if (level.isEmptyBlock(p) && level.getBlockState(p.below()).isSolid()) set(level, p, ObsidianBlocks.MAGNETITE.defaultBlockState());
            }
        }
    }

    // ------------------------------------------------------------------ Tempest

    private static void tempest(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockPos mid = top(level, o.getX() + 8, o.getZ() + 8);
        boolean highlands = biome(level, mid, "tempest_highlands");
        boolean valley = biome(level, mid, "tempest_valleys") || mid.getY() < ObsidianTerrain.TEMPEST_VALLEY_FLOOR + 8;
        for (int i = 0; i < (valley ? 16 : 11); i++) plant(level, o, r, ObsidianBlocks.STORM_GRASS.defaultBlockState());
        for (int i = 0; i < (valley ? 6 : 1); i++) plant(level, o, r, ObsidianBlocks.ION_REED.defaultBlockState());
        for (int i = 0; i < (highlands ? 3 : 2); i++) plant(level, o, r, ObsidianBlocks.STATIC_BLOOM.defaultBlockState());
        // conductive spires: tall copper-veined needles the lightning seeks (none in the valleys)
        if (!valley && r.nextInt(highlands ? 2 : 4) == 0) {
            BlockPos g = top(level, o.getX() + 3 + r.nextInt(10), o.getZ() + 3 + r.nextInt(10));
            if (!nearHome(g, HOME_CLEAR) && level.getBlockState(g.below()).isSolid()) spire(level, g, r, highlands);
        }
        // fulgurite: glassy tubes where earlier storms struck the open turf
        if (!valley && r.nextInt(4) == 0) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16)).below();
            for (int k = 0; k < 5; k++) {
                BlockPos p = g.offset(r.nextInt(3) - 1, -r.nextInt(2), r.nextInt(3) - 1);
                if (level.getBlockState(p).is(ObsidianBlocks.TEMPEST_TURF) || level.getBlockState(p).is(ObsidianBlocks.TEMPEST_STONE)) {
                    set(level, p, ObsidianBlocks.FULGURITE.defaultBlockState());
                    if (!level.getBlockState(p.above()).isSolid() && !level.isEmptyBlock(p.above())) set(level, p.above(), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    static void spire(WorldGenLevel level, BlockPos g, RandomSource r, boolean tall) {
        int h = (tall ? 14 : 10) + r.nextInt(tall ? 14 : 10);
        BlockState rock = ObsidianBlocks.SPIRE_ROCK.defaultBlockState();
        for (int y = -2; y < h; y++) {
            set(level, g.above(y), rock);
            if (y < h / 3) {
                for (Direction d : Direction.Plane.HORIZONTAL) set(level, g.above(y).relative(d), rock);
            } else if (y < h / 2 && r.nextBoolean()) {
                set(level, g.above(y).relative(Direction.Plane.HORIZONTAL.getRandomDirection(r)), rock);
            }
        }
        for (int i = 0; i < 6; i++) {
            BlockPos p = g.offset(r.nextInt(7) - 3, -1, r.nextInt(7) - 3);
            if (level.getBlockState(p).is(ObsidianBlocks.TEMPEST_TURF)) set(level, p, ObsidianBlocks.FULGURITE.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ Infernum

    private static void infernum(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockPos mid = top(level, o.getX() + 8, o.getZ() + 8);
        boolean fields = biome(level, mid, "infernum_fissure_fields");
        boolean basins = biome(level, mid, "infernum_ash_basins");
        int fissures = fields ? 1 + r.nextInt(2) : r.nextInt(4) == 0 ? 1 : 0;
        for (int i = 0; i < fissures; i++) {
            BlockPos g = top(level, o.getX() + 2 + r.nextInt(12), o.getZ() + 2 + r.nextInt(12)).below();
            if (!nearHome(g, HOME_CLEAR + 8)) fissure(level, g, r);
        }
        // dark formations: basalt and obsidian columns
        if (r.nextInt(fields || basins ? 2 : 4) == 0) {
            BlockPos g = top(level, o.getX() + 3 + r.nextInt(10), o.getZ() + 3 + r.nextInt(10));
            if (!nearHome(g, HOME_CLEAR) && level.getBlockState(g.below()).isSolid()) column(level, g, r);
        }
        for (int i = 0; i < (basins ? 4 : 2); i++) plant(level, o, r, ObsidianBlocks.GLASS_THORN.defaultBlockState());
        // the heat-lovers grow only beside the fissures
        for (int i = 0; i < 10; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (!level.isEmptyBlock(g) || !nearFissure(level, g.below(), 4)) continue;
            plantAt(level, g, (r.nextInt(3) == 0 ? ObsidianBlocks.THERMAL_BLOOM : ObsidianBlocks.PYRE_CAP).defaultBlockState());
        }
    }

    /** A meandering crack 6–16 blocks long, two deep, glowing. */
    static void fissure(WorldGenLevel level, BlockPos start, RandomSource r) {
        int len = 6 + r.nextInt(11);
        double ang = r.nextDouble() * Math.PI * 2;
        double x = start.getX() + 0.5, z = start.getZ() + 0.5;
        BlockState f = ObsidianBlocks.MAGMA_FISSURE.defaultBlockState();
        for (int i = 0; i < len; i++) {
            BlockPos t = top(level, (int) Math.floor(x), (int) Math.floor(z)).below();
            BlockState here = level.getBlockState(t);
            if (here.is(ObsidianBlocks.INFERNUM_BASALT) || here.is(ObsidianBlocks.PYROCLAST)) {
                set(level, t, f);
                if (level.getBlockState(t.below()).isSolid()) set(level, t.below(), f);
                // scorched rims
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos side = t.relative(d);
                    if (r.nextInt(4) == 0 && level.getBlockState(side).is(ObsidianBlocks.PYROCLAST)) set(level, side, ObsidianBlocks.INFERNUM_BASALT.defaultBlockState());
                }
            }
            ang += (r.nextDouble() - 0.5) * 0.9;
            x += Math.cos(ang);
            z += Math.sin(ang);
        }
    }

    static void column(WorldGenLevel level, BlockPos g, RandomSource r) {
        int h = 3 + r.nextInt(8);
        BlockState basalt = ObsidianBlocks.INFERNUM_BASALT.defaultBlockState(), obs = Blocks.OBSIDIAN.defaultBlockState();
        boolean wide = r.nextInt(3) == 0;
        for (int y = 0; y < h; y++) {
            set(level, g.above(y), y > h - 3 && r.nextBoolean() ? obs : basalt);
            if (wide && y < h - 2) set(level, g.above(y).east(), basalt);
            if (wide && y < h / 2) set(level, g.above(y).south(), obs);
        }
    }

    static boolean nearFissure(WorldGenLevel level, BlockPos p, int reach) {
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                for (int dy = -1; dy <= 1; dy++)
                    if (level.getBlockState(p.offset(dx, dy, dz)).is(ObsidianBlocks.MAGMA_FISSURE)) return true;
        return false;
    }
}
