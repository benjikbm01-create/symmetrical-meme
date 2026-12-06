package com.starhaven.elysian;

import com.starhaven.Starhaven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

import java.util.function.Consumer;

/**
 * The living surface of the Elysian worlds, one decoration feature per world (each biome of a world lists it in the
 * same place, so the feature order stays global) plus Aurora's cave life:
 * <ul>
 *   <li>Zephyria: plume trees, meadow flowers and gossamer on the landmasses; windglass spires; waterfalls spilling
 *       over the landmasses' rims down to the valleys; cliffbells under the overhangs; ferns by the canyon lakes; cloud
 *       banks drifting between the levels;</li>
 *   <li>Aurora: enormous glowwood trees and duskblooms, glowing ferns, prism grass and lilies, mistreed along the
 *       rivers, wild crops in the meadows; glowcap colonies in the caves;</li>
 *   <li>Pelagia: spiral palms and sunfronds on the islands; sunlit reefs of sunreef coral, tideblooms, brightkelp,
 *       seagrass and wild seagrape in the shallows and lagoons.</li>
 * </ul>
 * Every placement is bounded (a few dozen block reads per attempt) and stays within the neighbouring chunks.
 */
public final class ElysianFeatures {

    private ElysianFeatures() {}

    public static void init() {
        register("zephyria_growth", ElysianFeatures::zephyria);
        register("aurora_growth", ElysianFeatures::aurora);
        register("aurora_cave_life", ElysianFeatures::auroraCaves);
        register("pelagia_growth", ElysianFeatures::pelagia);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("elysian_site"), new ElysianSites.SiteFeature());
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

    static BlockPos floor(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
    }

    static boolean biome(WorldGenLevel level, BlockPos pos, String path) {
        return level.getBiome(pos).unwrapKey().map(k -> k.location().getPath().equals(path)).orElse(false);
    }

    static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }

    static void plantAt(WorldGenLevel level, BlockPos g, BlockState plant) {
        if (level.isEmptyBlock(g) && plant.canSurvive(level, g)) set(level, g, plant);
    }

    static BlockState log(Block b, Direction.Axis axis) {
        return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    static boolean replaceable(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty() || s.getBlock() instanceof ElysianFlora.Canopy
            || s.is(ElysianBlocks.ZEPHYR_CLOUD);
    }

    static void leaf(WorldGenLevel level, BlockPos p, BlockState leaves) {
        if (level.isEmptyBlock(p) || level.getBlockState(p).is(ElysianBlocks.ZEPHYR_CLOUD)) set(level, p, leaves);
    }

    // ------------------------------------------------------------------ Zephyria

    /** The first ground below {@code fromY} in a column (the top of the solid under air), or null. */
    static BlockPos groundBelow(WorldGenLevel level, int x, int z, int fromY, int minY) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, fromY, z);
        boolean air = false;
        for (int y = fromY; y > minY; y--) {
            m.setY(y);
            BlockState s = level.getBlockState(m);
            if (s.isAir() || s.is(ElysianBlocks.ZEPHYR_CLOUD)) air = true;
            else if (air) return m.above().immutable();
        }
        return null;
    }

    private static void zephyria(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockState turf = ElysianBlocks.ZEPHYR_TURF.defaultBlockState();
        // ---- the high meadows on the landmasses and islets (y >= 86)
        for (int i = 0; i < 16; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (g.getY() < 86 || !level.getBlockState(g.below()).is(ElysianBlocks.ZEPHYR_TURF)) continue;
            int k = r.nextInt(16);
            BlockState plant = (k < 9 ? ElysianBlocks.ZEPHYR_GRASS : k < 13 ? ElysianBlocks.SKYBLOSSOM : ElysianBlocks.GOSSAMER_PUFF).defaultBlockState();
            plantAt(level, g, plant);
        }
        if (r.nextInt(3) != 0) {
            BlockPos g = top(level, o.getX() + 4 + r.nextInt(8), o.getZ() + 4 + r.nextInt(8));
            if (g.getY() >= 86 && level.getBlockState(g.below()).is(ElysianBlocks.ZEPHYR_TURF) && flatAround(level, g, 2)) plumeTree(level, g, r, 1.0);
        }
        if (r.nextInt(9) == 0) {
            BlockPos g = top(level, o.getX() + 4 + r.nextInt(8), o.getZ() + 4 + r.nextInt(8));
            if (g.getY() >= 100 && level.getBlockState(g.below()).is(ElysianBlocks.ZEPHYR_TURF)) windglassSpire(level, g, r);
        }
        if (r.nextInt(5) == 0) {   // a patch of wild gossamer
            int cx = o.getX() + 4 + r.nextInt(8), cz = o.getZ() + 4 + r.nextInt(8);
            CropBlock crop = (CropBlock) ElysianBlocks.GOSSAMER_CROP;
            for (int i = 0; i < 6; i++) {
                BlockPos g = top(level, cx + r.nextInt(5) - 2, cz + r.nextInt(5) - 2);
                if (g.getY() >= 86 && level.getBlockState(g.below()).is(ElysianBlocks.ZEPHYR_TURF) && level.isEmptyBlock(g)) {
                    set(level, g, crop.getStateForAge(crop.getMaxAge()));
                }
            }
        }
        // ---- waterfalls: a spring at the rim of a landmass spills over the edge and falls to the valleys
        if (r.nextInt(2) == 0) {
            for (int i = 0; i < 8; i++) {
                int x = o.getX() + 2 + r.nextInt(12), z = o.getZ() + 2 + r.nextInt(12);
                BlockPos g = top(level, x, z).below();
                if (g.getY() < 100 || !level.getBlockState(g).is(ElysianBlocks.ZEPHYR_TURF)) continue;
                Direction out = null;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos n = g.relative(d);
                    if (level.isEmptyBlock(n) && level.isEmptyBlock(n.below(2)) && level.isEmptyBlock(n.below(8))) {
                        out = d;
                        break;
                    }
                }
                if (out == null) continue;
                BlockPos back = g.relative(out.getOpposite());
                Direction side = out.getClockWise();
                for (BlockPos p : new BlockPos[]{g, back, g.relative(side), g.relative(side.getOpposite()), back.relative(side),
                        back.relative(side.getOpposite())}) {
                    if (!level.getBlockState(p).is(ElysianBlocks.ZEPHYR_TURF) && !level.getBlockState(p).is(ElysianBlocks.ZEPHYR_SOIL)) continue;
                    set(level, p, Blocks.WATER.defaultBlockState());
                    level.scheduleTick(p, Fluids.WATER, 0);
                    if (!level.isEmptyBlock(p.above())) set(level, p.above(), Blocks.AIR.defaultBlockState());
                }
                // a little rim of turf so the spring spills only forward
                for (BlockPos edge : new BlockPos[]{back.relative(side, 2), back.relative(side.getOpposite(), 2), g.relative(side, 2),
                        g.relative(side.getOpposite(), 2), back.relative(out.getOpposite())}) {
                    if (level.isEmptyBlock(edge) && !level.isEmptyBlock(edge.below())) set(level, edge, turf);
                }
                break;
            }
        }
        // ---- under the overhangs: cliffbells hanging from the aerolith
        for (int i = 0; i < 10; i++) {
            int x = o.getX() + r.nextInt(16), z = o.getZ() + r.nextInt(16);
            int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            if (topY < 90) continue;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, topY, z);
            int steps = 0;
            while (p.getY() > 86 && !level.isEmptyBlock(p.below()) && steps++ < 60) p.move(0, -1, 0);
            BlockPos under = p.below();
            if (!level.isEmptyBlock(under) || p.getY() <= 86) continue;
            int len = 1 + r.nextInt(3);
            for (int k = 0; k < len && level.isEmptyBlock(under.below(k)); k++) set(level, under.below(k), ElysianBlocks.CLIFFBELL.defaultBlockState());
        }
        // ---- the valleys and canyon shores (the ground level, below the landmasses)
        boolean veil = biome(level, new BlockPos(o.getX() + 8, 60, o.getZ() + 8), "zephyria_cloudveil");
        for (int i = 0; i < 14; i++) {
            int x = o.getX() + r.nextInt(16), z = o.getZ() + r.nextInt(16);
            BlockPos g = groundBelow(level, x, z, Math.min(ElysianTerrain.GROUND_MAX, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)), 20);
            if (g == null || !level.getBlockState(g.below()).is(ElysianBlocks.ZEPHYR_TURF)) continue;
            boolean wet = nearWater(level, g.below(), 3);
            int k = r.nextInt(10);
            BlockState plant = (wet && k < 6 ? ElysianBlocks.CASCADE_FERN : k < 7 ? ElysianBlocks.ZEPHYR_GRASS
                : k < 9 ? ElysianBlocks.SKYBLOSSOM : ElysianBlocks.GOSSAMER_PUFF).defaultBlockState();
            plantAt(level, g, plant);
        }
        if (r.nextInt(veil ? 2 : 4) == 0) {
            int x = o.getX() + 4 + r.nextInt(8), z = o.getZ() + 4 + r.nextInt(8);
            int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            BlockPos g = surf > ElysianTerrain.GROUND_MAX ? null : groundBelow(level, x, z, surf, 30);
            if (g != null && level.getBlockState(g.below()).is(ElysianBlocks.ZEPHYR_TURF) && flatAround(level, g, 1)) plumeTree(level, g, r, 0.8);
        }
        // ---- cloud banks: thick over the cloud-veiled valleys, a few drifting among the landmasses
        if (veil ? r.nextInt(3) != 0 : r.nextInt(7) == 0) {
            int y = veil ? 70 + r.nextInt(24) : 104 + r.nextInt(40);
            cloud(level, new BlockPos(o.getX() + 8, y, o.getZ() + 8), r);
        }
    }

    static boolean flatAround(WorldGenLevel level, BlockPos g, int reach) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos n = g.relative(d, reach);
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, n.getX(), n.getZ());
            if (Math.abs(y - g.getY()) > 2 && g.getY() > ElysianTerrain.GROUND_MAX) return false;
        }
        return true;
    }

    static boolean nearWater(WorldGenLevel level, BlockPos p, int reach) {
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                if (level.getFluidState(p.offset(dx, 0, dz)).is(FluidTags.WATER)) return true;
        return false;
    }

    /** A puffy cloud bank: an irregular ellipsoid of cloud blocks in open air (radii 4-7 x 2-3). */
    static void cloud(WorldGenLevel level, BlockPos centre, RandomSource r) {
        int rx = 4 + r.nextInt(4), ry = 2 + r.nextInt(2), rz = 4 + r.nextInt(4);
        BlockState cl = ElysianBlocks.ZEPHYR_CLOUD.defaultBlockState();
        // three overlapping puffs make the outline lumpy rather than an egg
        int[][] puffs = {{0, 0, 0}, {r.nextInt(5) - 2, 1, r.nextInt(5) - 2}, {r.nextInt(7) - 3, 0, r.nextInt(7) - 3}};
        for (int[] pf : puffs) {
            double sx = rx * (pf == puffs[0] ? 1.0 : 0.65), sy = ry * (pf == puffs[0] ? 1.0 : 0.8), sz = rz * (pf == puffs[0] ? 1.0 : 0.65);
            for (int dx = -rx; dx <= rx; dx++) for (int dy = -ry; dy <= ry + 1; dy++) for (int dz = -rz; dz <= rz; dz++) {
                double q = sq((dx - pf[0]) / sx) + sq((dy - pf[1]) / sy) + sq((dz - pf[2]) / sz);
                if (q > 1) continue;
                BlockPos p = centre.offset(dx, dy, dz);
                if (level.isEmptyBlock(p)) set(level, p, cl);
            }
        }
    }

    static double sq(double v) {
        return v * v;
    }

    /**
     * Plume tree: a slim pale cloudwood trunk (6-11 tall, the top leaning a little) under a tiered plume of coral-pink
     * foliage with drooping tips.
     */
    public static void plumeTree(WorldGenLevel level, BlockPos base, RandomSource r, double scale) {
        int h = (int) Math.round((6 + r.nextInt(6)) * scale);
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        BlockPos p = base;
        for (int y = 0; y < h; y++) {
            if (!replaceable(level, p)) return;
            set(level, p, log(ElysianBlocks.CLOUDWOOD, Direction.Axis.Y));
            p = p.above();
            if (y == h * 2 / 3) p = p.relative(lean);
        }
        BlockState leaves = ElysianBlocks.PLUME_LEAVES.defaultBlockState();
        int[] radii = {3, 3, 2, 2, 1, 0};
        BlockPos crown = p.below(3);
        for (int t = 0; t < radii.length; t++) {
            int rad = radii[t];
            for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
                if (dx * dx + dz * dz > rad * rad + 1) continue;
                leaf(level, crown.offset(dx, t, dz), leaves);
            }
        }
        // drooping tips under the widest tier
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos tip = crown.relative(d, 3);
            leaf(level, tip.below(), leaves);
            if (r.nextBoolean()) leaf(level, tip.below(2), leaves);
            BlockPos diag = crown.relative(d, 2).relative(d.getClockWise(), 2);
            if (r.nextBoolean()) leaf(level, diag.below(), leaves);
        }
    }

    /** Windglass spire: a jagged column of lightning-fused glass with side spurs (4-9 tall). */
    static void windglassSpire(WorldGenLevel level, BlockPos base, RandomSource r) {
        int h = 4 + r.nextInt(6);
        BlockState g = ElysianBlocks.WINDGLASS.defaultBlockState();
        for (int y = -1; y < h; y++) {
            set(level, base.above(y), g);
            if (y < h / 2 && r.nextInt(3) == 0) {
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                if (replaceable(level, base.above(y).relative(d))) set(level, base.above(y).relative(d), g);
            }
        }
        if (r.nextBoolean()) {
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            BlockPos s = base.relative(d);
            for (int y = 0; y < h / 2; y++) if (replaceable(level, s.above(y))) set(level, s.above(y), g);
        }
    }

    // ------------------------------------------------------------------ Aurora

    private static void aurora(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockPos mid = top(level, o.getX() + 8, o.getZ() + 8);
        boolean forest = biome(level, mid, "aurora_glowwood");
        boolean meadow = biome(level, mid, "aurora_prism_meadows");
        // trees: a giant glowwood in about one forest chunk in three, duskblooms around
        if (forest && r.nextInt(3) == 0) {
            BlockPos g = top(level, o.getX() + 6 + r.nextInt(4), o.getZ() + 6 + r.nextInt(4));
            if (soil(level, g.below()) && g.getY() > ElysianTerrain.AURORA_SEA + 1) giantGlowwood(level, g, r);
        }
        int dusk = forest ? 1 + r.nextInt(2) : meadow ? (r.nextInt(4) == 0 ? 1 : 0) : (r.nextInt(3) == 0 ? 1 : 0);
        for (int i = 0; i < dusk; i++) {
            BlockPos g = top(level, o.getX() + 3 + r.nextInt(10), o.getZ() + 3 + r.nextInt(10));
            if (soil(level, g.below()) && g.getY() > ElysianTerrain.AURORA_SEA + 1) duskbloom(level, g, r);
        }
        int grass = meadow ? 22 : forest ? 6 : 8;
        for (int i = 0; i < grass; i++) plant(level, o, r, ElysianBlocks.PRISM_GRASS.defaultBlockState());
        int lilies = meadow ? 6 : 1;
        for (int i = 0; i < lilies; i++) plant(level, o, r, ElysianBlocks.AURORA_LILY.defaultBlockState());
        int ferns = forest ? 9 : 2;
        for (int i = 0; i < ferns; i++) plant(level, o, r, ElysianBlocks.LUMEN_FERN.defaultBlockState());
        if (forest) for (int i = 0; i < 2; i++) plant(level, o, r, ElysianBlocks.GLOWCAP.defaultBlockState());
        // mistreed along the rivers and lakes
        for (int i = 0; i < 8; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (!soil(level, g.below()) || !nearWater(level, g.below(), 2)) continue;
            plantAt(level, g, ElysianBlocks.MISTREED.defaultBlockState());
        }
        // a patch of wild vitalis or sweetglow in about one meadow chunk in four
        if (meadow && r.nextInt(4) == 0 || !meadow && r.nextInt(14) == 0) {
            CropBlock crop = (CropBlock) (r.nextBoolean() ? ElysianBlocks.VITALIS_CROP : ElysianBlocks.SWEETGLOW_CROP);
            int cx = o.getX() + 4 + r.nextInt(8), cz = o.getZ() + 4 + r.nextInt(8);
            for (int i = 0; i < 6; i++) {
                BlockPos g = top(level, cx + r.nextInt(5) - 2, cz + r.nextInt(5) - 2);
                if (level.getBlockState(g.below()).is(ElysianBlocks.AURORA_TURF) && level.isEmptyBlock(g)) {
                    set(level, g, crop.getStateForAge(crop.getMaxAge()));
                }
            }
        }
    }

    static boolean soil(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.is(ElysianBlocks.AURORA_TURF) || s.is(ElysianBlocks.AURORA_SOIL);
    }

    static void plant(WorldGenLevel level, BlockPos o, RandomSource r, BlockState plant) {
        BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
        plantAt(level, g, plant);
    }

    /**
     * Giant glowwood: a 2x2 trunk 20-30 tall with flaring buttress roots, three or four limbs reaching out from its
     * upper third, each carrying a broad flat canopy pad of luminous leaves, and a crown pad on top.
     */
    public static void giantGlowwood(WorldGenLevel level, BlockPos base, RandomSource r) {
        int h = 20 + r.nextInt(11);
        BlockState trunk = log(ElysianBlocks.GLOWWOOD, Direction.Axis.Y);
        for (int y = -1; y < h; y++) {
            for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) {
                BlockPos p = base.offset(dx, y, dz);
                if (y >= 0 && !replaceable(level, p)) return;
                set(level, p, trunk);
            }
        }
        // buttress roots
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int len = 1 + r.nextInt(3);
            BlockPos start = base.offset(d.getStepX() > 0 ? 1 : 0, 0, d.getStepZ() > 0 ? 1 : 0);
            for (int k = 1; k <= len; k++) {
                BlockPos p = start.relative(d, k);
                int tall = len - k + 1;
                for (int y = -1; y < tall; y++) if (replaceable(level, p.above(y)) || y < 0) set(level, p.above(y), log(ElysianBlocks.GLOWWOOD, d.getAxis()));
            }
        }
        BlockState leaves = ElysianBlocks.GLOWWOOD_LEAVES.defaultBlockState();
        BlockPos top = base.above(h);
        canopyPad(level, top.offset(0, 0, 0), 6 + r.nextInt(2), leaves, r);
        int limbs = 3 + r.nextInt(2);
        double start = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < limbs; i++) {
            double ang = start + i * Math.PI * 2 / limbs + (r.nextDouble() - 0.5) * 0.6;
            int y0 = h * 2 / 3 + r.nextInt(Math.max(1, h / 4));
            int len = 5 + r.nextInt(3);
            BlockPos end = base;
            for (int k = 1; k <= len; k++) {
                int x = (int) Math.round(0.5 + Math.cos(ang) * k), z = (int) Math.round(0.5 + Math.sin(ang) * k);
                end = base.offset(x, y0 + k / 2, z);
                if (replaceable(level, end)) {
                    set(level, end, log(ElysianBlocks.GLOWWOOD, Math.abs(Math.cos(ang)) > Math.abs(Math.sin(ang)) ? Direction.Axis.X : Direction.Axis.Z));
                }
            }
            canopyPad(level, end.above(), 4 + r.nextInt(2), leaves, r);
        }
    }

    /** A flat, round canopy pad: two layers, the upper one smaller, with leaves trailing under the rim. */
    static void canopyPad(WorldGenLevel level, BlockPos centre, int rad, BlockState leaves, RandomSource r) {
        for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > rad + 0.3) continue;
            leaf(level, centre.offset(dx, 0, dz), leaves);
            if (d < rad - 1.5) leaf(level, centre.offset(dx, 1, dz), leaves);
            if (d < rad - 3.5) leaf(level, centre.offset(dx, 2, dz), leaves);
            if (d > rad - 1 && r.nextInt(3) == 0) leaf(level, centre.offset(dx, -1, dz), leaves);
        }
    }

    /** Duskbloom: a smaller glowwood (5-8 tall) under a round crown of magenta blossoms. */
    public static void duskbloom(WorldGenLevel level, BlockPos base, RandomSource r) {
        int h = 5 + r.nextInt(4);
        for (int y = 0; y < h; y++) {
            if (!replaceable(level, base.above(y))) return;
            set(level, base.above(y), log(ElysianBlocks.GLOWWOOD, Direction.Axis.Y));
        }
        BlockState leaves = ElysianBlocks.DUSKBLOOM_LEAVES.defaultBlockState();
        BlockPos c = base.above(h);
        int rad = 2 + r.nextInt(2);
        for (int dx = -rad; dx <= rad; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -rad; dz <= rad; dz++) {
            double q = sq(dx / (rad + 0.5)) + sq(dy / 2.3) + sq(dz / (rad + 0.5));
            if (q <= 1) leaf(level, c.offset(dx, dy, dz), leaves);
        }
    }

    /** Aurora's biological caves: glowcap colonies on cave floors (well below the surface). */
    private static void auroraCaves(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        BlockState cap = ElysianBlocks.GLOWCAP.defaultBlockState();
        for (int i = 0; i < 8; i++) {
            int x = o.getX() + r.nextInt(16), z = o.getZ() + r.nextInt(16);
            int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, 0, z);
            for (int y = surface - 8; y > 30; y--) {          // the carver's caves lie between y 50 and 100
                m.setY(y);
                if (!level.isEmptyBlock(m) || level.isEmptyBlock(m.below())) continue;
                if (!level.getBlockState(m.below()).isFaceSturdy(level, m.below(), Direction.UP)) continue;
                // a colony of 3-6 caps around this spot
                BlockPos at = m.immutable();
                for (int k = 0; k < 3 + r.nextInt(4); k++) {
                    BlockPos p = at.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
                    for (int dy = 1; dy >= -1; dy--) {
                        BlockPos q = p.above(dy);
                        if (level.isEmptyBlock(q) && cap.canSurvive(level, q)) {
                            set(level, q, cap);
                            break;
                        }
                    }
                }
                break;
            }
        }
    }

    // ------------------------------------------------------------------ Pelagia

    private static void pelagia(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        int sea = ElysianTerrain.PELAGIA_SEA;
        // islands: spiral palms and sunfronds
        int palms = r.nextInt(3);
        for (int i = 0; i < palms; i++) {
            BlockPos g = top(level, o.getX() + 3 + r.nextInt(10), o.getZ() + 3 + r.nextInt(10));
            BlockState below = level.getBlockState(g.below());
            if (g.getY() > sea + 1 && (below.is(ElysianBlocks.PELAGIA_SAND) || below.is(ElysianBlocks.PELAGIA_SOIL))) spiralPalm(level, g, r);
        }
        for (int i = 0; i < 6; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (g.getY() > sea) plantAt(level, g, ElysianBlocks.SUNFROND.defaultBlockState());
        }
        // the shallows and lagoons: sunlit reef life, 2..14 blocks deep
        for (int i = 0; i < 16; i++) {
            BlockPos f = floor(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            int depth = sea - f.getY();
            if (depth < 2 || depth > 14 || !level.getFluidState(f).is(FluidTags.WATER) || !level.getBlockState(f).is(Blocks.WATER)) continue;
            int k = r.nextInt(10);
            if (k < 3) {
                int h = 1 + r.nextInt(Math.min(3, depth - 1));
                set(level, f.below(), ElysianBlocks.CORALSTONE.defaultBlockState());
                for (int y = 0; y < h; y++) set(level, f.above(y), ElysianBlocks.SUNREEF_CORAL.defaultBlockState());
                if (r.nextBoolean()) {
                    Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                    if (level.getBlockState(f.relative(d)).is(Blocks.WATER)) set(level, f.relative(d), ElysianBlocks.SUNREEF_CORAL.defaultBlockState());
                }
            } else if (k < 5) {
                set(level, f, ElysianBlocks.TIDEBLOOM.defaultBlockState());
            } else if (k < 7) {
                set(level, f, ElysianBlocks.BRIGHTKELP.defaultBlockState());
            } else if (k < 9) {
                set(level, f, Blocks.SEAGRASS.defaultBlockState());
            } else if (depth <= 8 && r.nextInt(2) == 0) {
                set(level, f, ((ElysianFlora.WaterCrop) ElysianBlocks.SEAGRAPE_CROP).ripe());
            }
        }
    }

    /**
     * Spiral palm: a ringed trunk 6-10 tall that curves away from the island's centre, crowned by fronds radiating in
     * six directions (each three or four long, drooping at the tip) around a seed cluster.
     */
    public static void spiralPalm(WorldGenLevel level, BlockPos base, RandomSource r) {
        int h = 6 + r.nextInt(5);
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        BlockPos p = base;
        for (int y = 0; y < h; y++) {
            if (!replaceable(level, p)) return;
            set(level, p, log(ElysianBlocks.SPIRALPALM, Direction.Axis.Y));
            p = p.above();
            if (y == h / 2 || y == h * 3 / 4) p = p.relative(lean);
        }
        BlockState fronds = ElysianBlocks.SPIRALPALM_FRONDS.defaultBlockState();
        BlockPos crown = p.below();
        leaf(level, crown.above(), fronds);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
        for (int[] d : dirs) {
            if (r.nextInt(5) == 0) continue;
            int len = 3 + r.nextInt(2);
            for (int k = 1; k <= len; k++) {
                int drop = k >= len - 1 ? (k == len ? 2 : 1) : 0;
                leaf(level, crown.offset(d[0] * k, 1 - drop, d[1] * k), fronds);
            }
        }
    }
}
