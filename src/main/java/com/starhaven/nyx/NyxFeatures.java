package com.starhaven.nyx;

import com.starhaven.Starhaven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.function.Consumer;

/**
 * The living surface of the Nyx worlds, one decoration feature per world (listed by every biome of that world in the
 * same place, so the feature order stays global), plus Umbra's gravity wells:
 * <ul>
 * <li>Noctis: gloomwood trees with glowing seed pods and hanging lantern pods, giant glowing lumicaps, duskferns,
 *     shadeblooms and veilgrass, starwort carpeting the lake beds (the lakes glow) and glimmershrooms in the caverns;</li>
 * <li>Glacius: frostblooms and rime lichen on the snow, cryo crystals in the deep ice caves, and in the geothermal
 *     vales steaming lava pools ringed by warm rock and thermal moss (the world's power answer);</li>
 * <li>Umbra: voidblooms, thistles, graviton crystal clusters, floating rocks over the drift fields, and gravity wells
 *     (a glowing core with a column of weak gravity, often with floating rocks to reach).</li>
 * </ul>
 * Everything stays within the chunk and its direct neighbours (the decoration region).
 */
public final class NyxFeatures {

    private NyxFeatures() {}

    public static void init() {
        register("noctis_growth", NyxFeatures::noctis);
        register("glacius_growth", NyxFeatures::glacius);
        register("umbra_growth", NyxFeatures::umbra);
        register("umbra_gravity_well", NyxFeatures::gravityWell);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("nyx_site"), new NyxSites.SiteFeature());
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

    private static BlockPos floor(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
    }

    static boolean biome(WorldGenLevel level, BlockPos pos, String path) {
        return level.getBiome(pos).unwrapKey().map(k -> k.location().getPath().equals(path)).orElse(false);
    }

    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }

    private static boolean replaceable(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || (s.canBeReplaced() && s.getFluidState().isEmpty());
    }

    private static void plantAt(WorldGenLevel level, BlockPos g, BlockState plant) {
        if (level.isEmptyBlock(g) && plant.canSurvive(level, g)) set(level, g, plant);
    }

    private static void plant(WorldGenLevel level, BlockPos o, RandomSource r, BlockState plant) {
        plantAt(level, top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16)), plant);
    }

    // ------------------------------------------------------------------ Noctis

    private static void noctis(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockPos mid = top(level, o.getX() + 8, o.getZ() + 8);
        boolean valley = biome(level, mid, "noctis_lumen_valley");
        boolean fungal = biome(level, mid, "noctis_fungal_reach");
        boolean wood = !valley && !fungal;
        int trees = wood ? 2 + r.nextInt(2) : valley ? (r.nextInt(3) == 0 ? 1 : 0) : (r.nextInt(3) == 0 ? 1 : 0);
        for (int i = 0; i < trees; i++) {
            BlockPos g = top(level, o.getX() + 3 + r.nextInt(10), o.getZ() + 3 + r.nextInt(10));
            if (level.getBlockState(g.below()).is(NyxBlocks.NOCTIS_MOSS) && g.getY() > NyxTerrain.NOCTIS_SEA + 2) gloomwood(level, g, r);
        }
        int caps = fungal ? 2 + r.nextInt(2) : valley ? r.nextInt(2) : (r.nextInt(3) == 0 ? 1 : 0);
        for (int i = 0; i < caps; i++) {
            BlockPos g = top(level, o.getX() + 3 + r.nextInt(10), o.getZ() + 3 + r.nextInt(10));
            if (level.getBlockState(g.below()).is(NyxBlocks.NOCTIS_MOSS) && g.getY() > NyxTerrain.NOCTIS_SEA + 1) lumicap(level, g, r, fungal ? 1.0 : 0.7);
        }
        // the undergrowth: ferns light the forest floor, veilgrass between them, shadeblooms in the valleys
        int ferns = wood ? 9 : valley ? 10 : 6;
        for (int i = 0; i < ferns; i++) plant(level, o, r, NyxBlocks.DUSKFERN.defaultBlockState());
        int grass = wood ? 10 : 4;
        for (int i = 0; i < grass; i++) plant(level, o, r, NyxBlocks.VEILGRASS.defaultBlockState());
        int blooms = valley ? 7 : fungal ? 3 : 2;
        for (int i = 0; i < blooms; i++) plant(level, o, r, NyxBlocks.SHADEBLOOM.defaultBlockState());
        int shrooms = fungal ? 9 : 2;
        for (int i = 0; i < shrooms; i++) plant(level, o, r, NyxBlocks.GLIMMERSHROOM.defaultBlockState());
        // luminous lakes: starwort on the lake beds
        for (int i = 0; i < 14; i++) {
            BlockPos f = floor(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (!level.getFluidState(f).is(FluidTags.WATER) || !level.getFluidState(f.above()).is(FluidTags.WATER)) continue;
            if (NyxBlocks.STARWORT.defaultBlockState().canSurvive(level, f)) set(level, f, NyxBlocks.STARWORT.defaultBlockState());
        }
        // the caverns glow: glimmershrooms on cave floors (columns probed downward from below the surface)
        for (int i = 0; i < 10; i++) {
            int x = o.getX() + r.nextInt(16), z = o.getZ() + r.nextInt(16);
            int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 9;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, topY, z);
            for (int y = topY; y > NyxTerrain.NOCTIS_CAVE_MIN; y--) {
                p.setY(y);
                if (level.isEmptyBlock(p) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
                    BlockState s = (r.nextInt(4) == 0 ? NyxBlocks.DUSKFERN : NyxBlocks.GLIMMERSHROOM).defaultBlockState();
                    if (level.getBlockState(p.below()).is(NyxBlocks.NOCTIS_STONE) && s.is(NyxBlocks.DUSKFERN)) s = NyxBlocks.GLIMMERSHROOM.defaultBlockState();
                    plantAt(level, p.immutable(), s);
                    break;
                }
            }
        }
    }

    /** Gloomwood: a dark trunk (7-12) under a broad, layered, flat crown; lantern pods hang from its rim. */
    public static void gloomwood(WorldGenLevel level, BlockPos base, RandomSource r) {
        int h = 7 + r.nextInt(6);
        for (int y = 0; y < h; y++) {
            if (!replaceable(level, base.above(y))) return;
        }
        BlockState log = NyxBlocks.GLOOMWOOD_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int y = 0; y < h; y++) set(level, base.above(y), log);
        // two crown layers: a wide lower tier and a narrow upper one
        int[][] tiers = {{h - 2, 4}, {h, 3}, {h + 1, 1}};
        for (int[] t : tiers) {
            int rad = t[1] + (t[1] > 1 ? r.nextInt(2) : 0);
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > rad + 0.3) continue;
                BlockPos p = base.offset(dx, t[0], dz);
                if (replaceable(level, p)) set(level, p, NyxBlocks.GLOOMWOOD_CANOPY.defaultBlockState());
                if (t[1] == 4 && d > rad - 1.1 && r.nextInt(3) == 0 && level.isEmptyBlock(p.below())) {
                    set(level, p.below(), NyxBlocks.LANTERN_POD.defaultBlockState());     // the glowing pods hang from the rim
                }
            }
        }
        for (int y = h - 2; y <= h; y++) set(level, base.above(y), log);
    }

    /** A giant lumicap: a pale stem under a glowing domed cap with a drooping rim. */
    public static void lumicap(WorldGenLevel level, BlockPos base, RandomSource r, double scale) {
        int h = (int) Math.round((4 + r.nextInt(6)) * scale) + 1;
        int rad = Math.max(1, (int) Math.round((2 + r.nextInt(3)) * scale));
        for (int y = 0; y < h; y++) if (!replaceable(level, base.above(y))) return;
        BlockState stem = NyxBlocks.LUMICAP_STEM.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int y = 0; y < h; y++) set(level, base.above(y), stem);
        BlockState cap = NyxBlocks.LUMICAP.defaultBlockState();
        BlockPos top = base.above(h);
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > rad + 0.4) continue;
            BlockPos p = top.offset(dx, 0, dz);
            if (replaceable(level, p)) set(level, p, cap);
            if (d < rad - 1.2 && replaceable(level, p.above())) set(level, p.above(), cap);
            if (d > rad - 0.7 && rad > 1 && replaceable(level, p.below())) set(level, p.below(), cap);
        }
    }

    // ------------------------------------------------------------------ Glacius

    private static void glacius(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockPos mid = top(level, o.getX() + 8, o.getZ() + 8);
        boolean vale = biome(level, mid, "glacius_geothermal_vale");
        boolean peaks = biome(level, mid, "glacius_ice_peaks");
        for (int i = 0; i < (peaks ? 1 : 4); i++) plant(level, o, r, NyxBlocks.FROSTBLOOM.defaultBlockState());
        for (int i = 0; i < 5; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            BlockState below = level.getBlockState(g.below());
            if (level.isEmptyBlock(g) && (below.is(NyxBlocks.RIME_SNOW) || below.is(NyxBlocks.GLACIUS_ROCK)) && r.nextInt(2) == 0) {
                set(level, g, NyxBlocks.RIME_LICHEN.defaultBlockState());
            }
        }
        // cryo crystals in the deep ice caves (and a few on the high peaks)
        for (int i = 0; i < 8; i++) {
            int x = o.getX() + 1 + r.nextInt(14), z = o.getZ() + 1 + r.nextInt(14);
            int start = Math.min(level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 11, DeepCryoPlant.DEEP_COLD_Y + 6);
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, start, z);
            for (int y = start; y > -50; y--) {
                p.setY(y);
                if (!level.isEmptyBlock(p)) continue;
                BlockPos ceil = p.above(), fl = p.below();
                BlockState cs = level.getBlockState(ceil), fs = level.getBlockState(fl);
                if (fs.is(NyxBlocks.DEEP_ICE) || fs.is(NyxBlocks.GLACIAL_ICE) || fs.is(NyxBlocks.GLACIUS_ROCK)) {
                    crystalCluster(level, fl, r, NyxBlocks.RIME_CRYSTAL.defaultBlockState(), true);
                    break;
                }
                if (cs.is(NyxBlocks.DEEP_ICE) || cs.is(NyxBlocks.GLACIAL_ICE)) {
                    crystalCluster(level, ceil, r, NyxBlocks.RIME_CRYSTAL.defaultBlockState(), false);
                    break;
                }
            }
        }
        if (peaks && r.nextInt(4) == 0) {
            BlockPos g = top(level, o.getX() + 4 + r.nextInt(8), o.getZ() + 4 + r.nextInt(8));
            crystalCluster(level, g.below(), r, NyxBlocks.RIME_CRYSTAL.defaultBlockState(), true);
        }
        // the geothermal vales: steaming lava pools ringed by warm rock and thermal moss
        if (vale && r.nextInt(2) == 0) {
            BlockPos g = top(level, o.getX() + 5 + r.nextInt(6), o.getZ() + 5 + r.nextInt(6));
            lavaPool(level, g.below(), r);
        }
    }

    /** A cluster of crystal blocks growing up from a floor (or down from a ceiling). */
    static void crystalCluster(WorldGenLevel level, BlockPos anchor, RandomSource r, BlockState crystal, boolean up) {
        int n = 2 + r.nextInt(4);
        Direction dir = up ? Direction.UP : Direction.DOWN;
        for (int i = 0; i < n; i++) {
            BlockPos p = anchor.offset(r.nextInt(3) - 1, 0, r.nextInt(3) - 1);
            int len = 1 + r.nextInt(i == 0 ? 3 : 2);
            for (int k = 1; k <= len; k++) {
                BlockPos q = p.relative(dir, k);
                if (!level.isEmptyBlock(q)) break;
                set(level, q, crystal);
            }
        }
    }

    /** A steaming lava pool (radius 2-3, 2 deep) sealed in geothermal rock, thermal moss around it. Public for tests. */
    public static void lavaPool(WorldGenLevel level, BlockPos surface, RandomSource r) {
        int rad = 2 + r.nextInt(2);
        BlockState rock = NyxBlocks.GEOTHERMAL_ROCK.defaultBlockState();
        for (int dx = -rad - 2; dx <= rad + 2; dx++) for (int dz = -rad - 2; dz <= rad + 2; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            BlockPos s = surface.offset(dx, 0, dz);
            if (d <= rad) {
                for (int y = -3; y <= 0; y++) set(level, s.above(y), y >= -1 ? Blocks.LAVA.defaultBlockState() : rock);
                set(level, s.above(-4), rock);
                for (int y = 1; y <= 3; y++) set(level, s.above(y), Blocks.AIR.defaultBlockState());
            } else if (d <= rad + 1.5) {
                for (int y = -4; y <= 0; y++) set(level, s.above(y), rock);
                for (int y = 1; y <= 3; y++) if (!level.isEmptyBlock(s.above(y))) set(level, s.above(y), Blocks.AIR.defaultBlockState());
            } else if (d <= rad + 2.6 && r.nextInt(2) == 0) {
                BlockPos g = top(level, s.getX(), s.getZ());
                if (level.isEmptyBlock(g) && level.getBlockState(g.below()).isFaceSturdy(level, g.below(), Direction.UP)) {
                    set(level, g, NyxBlocks.THERMAL_MOSS.defaultBlockState());
                }
            }
        }
    }

    // ------------------------------------------------------------------ Umbra

    private static void umbra(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockPos mid = top(level, o.getX() + 8, o.getZ() + 8);
        boolean drift = biome(level, mid, "umbra_drift_fields");
        boolean rift = biome(level, mid, "umbra_rift_valleys");
        for (int i = 0; i < (drift ? 4 : 2); i++) plant(level, o, r, NyxBlocks.VOIDBLOOM.defaultBlockState());
        for (int i = 0; i < 4; i++) plant(level, o, r, NyxBlocks.UMBRAL_THISTLE.defaultBlockState());
        if (rift ? r.nextInt(2) == 0 : r.nextInt(drift ? 3 : 7) == 0) {
            BlockPos g = top(level, o.getX() + 3 + r.nextInt(10), o.getZ() + 3 + r.nextInt(10));
            crystalCluster(level, g.below(), r, NyxBlocks.GRAVITON_CRYSTAL.defaultBlockState(), true);
        }
        if (drift && r.nextInt(2) == 0) {
            BlockPos g = top(level, o.getX() + 5 + r.nextInt(6), o.getZ() + 5 + r.nextInt(6));
            floatingRock(level, g.above(12 + r.nextInt(26)), r, 3 + r.nextInt(3));
        }
    }

    /** A floating rock: a flat-topped lens of umbra stone with regolith on top, a crystal or drift moss beneath. */
    public static void floatingRock(WorldGenLevel level, BlockPos centre, RandomSource r, int rad) {
        int depth = rad + 1;
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz) / (rad + 0.4);
            if (d > 1) continue;
            int bottom = (int) Math.round(depth * Math.pow(1 - d, 0.7));
            for (int y = -bottom; y <= 0; y++) {
                BlockPos p = centre.offset(dx, y, dz);
                if (level.isEmptyBlock(p)) set(level, p, (y == 0 ? NyxBlocks.UMBRA_REGOLITH : NyxBlocks.UMBRA_STONE).defaultBlockState());
            }
            BlockPos under = centre.offset(dx, -bottom - 1, dz);
            if (level.isEmptyBlock(under)) {
                if (bottom == depth && r.nextInt(2) == 0) set(level, under, NyxBlocks.GRAVITON_CRYSTAL.defaultBlockState());
            }
            BlockPos above = centre.offset(dx, 1, dz);
            if (level.isEmptyBlock(above) && r.nextInt(5) == 0) set(level, above, NyxBlocks.DRIFT_MOSS.defaultBlockState());
        }
    }

    private static void gravityWell(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockPos mid = top(level, o.getX() + 8, o.getZ() + 8);
        boolean drift = biome(level, mid, "umbra_drift_fields");
        if (r.nextInt(drift ? 5 : 16) != 0) return;
        if (Math.abs(o.getX()) < 40 && Math.abs(o.getZ()) < 40) return;      // keep the landing ground calm
        BlockPos g = top(level, o.getX() + 6 + r.nextInt(4), o.getZ() + 6 + r.nextInt(4));
        well(level, g.below(), r);
    }

    /** A gravity well: the core set into the ground, a ring of graviton crystals, a floating rock or two beside the
     *  lift column to step onto. */
    public static void well(WorldGenLevel level, BlockPos ground, RandomSource r) {
        set(level, ground, NyxBlocks.GRAVITY_WELL_CORE.defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) set(level, ground.relative(d), NyxBlocks.UMBRA_STONE.defaultBlockState());
        set(level, ground.below(), NyxBlocks.UMBRA_STONE.defaultBlockState());
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + r.nextDouble() * 0.3;
            BlockPos p = top(level, ground.getX() + (int) Math.round(Math.cos(a) * 5), ground.getZ() + (int) Math.round(Math.sin(a) * 5));
            if (level.isEmptyBlock(p) && r.nextInt(3) != 0) set(level, p, NyxBlocks.GRAVITON_CRYSTAL.defaultBlockState());
        }
        int rocks = 1 + r.nextInt(2);
        for (int k = 0; k < rocks; k++) {
            // beside the column, overlapping its edge: ride the lift up, then step across onto the rock
            Direction side = Direction.from2DDataValue(r.nextInt(4));
            BlockPos at = ground.relative(side, 5).above(10 + k * 9 + r.nextInt(3));
            floatingRock(level, at, r, 2 + r.nextInt(2));
        }
    }
}
