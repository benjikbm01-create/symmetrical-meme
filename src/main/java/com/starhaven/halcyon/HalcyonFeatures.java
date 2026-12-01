package com.starhaven.halcyon;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.function.Consumer;

/**
 * The living surface of the Halcyon worlds, one decoration feature per world (each biome of a world lists it in the
 * same place, so the feature order stays global): Viridia's parasol trees, glowing undergrowth, spirecane by the water
 * and wild crops; Neridia's methane seeps on the shores, glowing reefs in the shallows and vents in the trenches;
 * Aetheris' wind-combed island tops and the bells and vines hanging beneath them; Vulkar's ember plants by the lava.
 */
public final class HalcyonFeatures {

    private HalcyonFeatures() {}

    public static void init() {
        register("viridia_growth", HalcyonFeatures::viridia);
        register("neridia_growth", HalcyonFeatures::neridia);
        register("aetheris_growth", HalcyonFeatures::aetheris);
        register("vulkar_growth", HalcyonFeatures::vulkar);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("halcyon_probe_site"), new HalcyonSites.SiteFeature());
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

    private static BlockPos top(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
    }

    private static BlockPos floor(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
    }

    private static boolean biome(WorldGenLevel level, BlockPos pos, String path) {
        return level.getBiome(pos).unwrapKey().map(k -> k.location().getPath().equals(path)).orElse(false);
    }

    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
    }

    // ------------------------------------------------------------------ Viridia

    private static void viridia(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        boolean hollows = biome(level, o.offset(8, 64, 8), "viridia_spore_hollows");
        boolean highlands = biome(level, o.offset(8, 64, 8), "viridia_highlands");
        // an open canopy: parasol caps shade about a quarter of the jungle floor, so the glowing undergrowth shows
        int trees = highlands ? (r.nextInt(3) == 0 ? 1 : 0) : hollows ? r.nextInt(2) : 1 + (r.nextInt(3) == 0 ? 1 : 0);
        for (int i = 0; i < trees; i++) {
            BlockPos g = top(level, o.getX() + 2 + r.nextInt(12), o.getZ() + 2 + r.nextInt(12));
            if (level.getBlockState(g.below()).is(HalcyonBlocks.VIRIDIA_SOIL) && g.getY() > HalcyonTerrain.VIRIDIA_SEA + 1) {
                parasolTree(level, g, r, highlands ? 0.7 : 1.0);
            }
        }
        int fronds = highlands ? 3 : 7;
        for (int i = 0; i < fronds; i++) plant(level, o, r, HalcyonBlocks.GLOWFROND.defaultBlockState());
        int bells = hollows ? 10 : 1;
        for (int i = 0; i < bells; i++) plant(level, o, r, HalcyonBlocks.SPOREBELL.defaultBlockState());
        // spirecane in clumps on river banks and sea shores
        for (int i = 0; i < 6; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (!level.getBlockState(g.below()).is(HalcyonBlocks.VIRIDIA_SOIL) || !level.isEmptyBlock(g)) continue;
            if (!nearWater(level, g.below(), 3)) continue;
            int h = 2 + r.nextInt(3);
            for (int k = 0; k < h && level.isEmptyBlock(g.above(k)); k++) set(level, g.above(k), HalcyonBlocks.SPIRECANE.defaultBlockState());
        }
        // a patch of wild crops in about one chunk in four
        if (r.nextInt(4) == 0) {
            CropBlock crop = (CropBlock) (r.nextBoolean() ? HalcyonBlocks.SUNPOD_CROP : HalcyonBlocks.THREADLEAF_CROP);
            int cx = o.getX() + 4 + r.nextInt(8), cz = o.getZ() + 4 + r.nextInt(8);
            for (int i = 0; i < 6; i++) {
                BlockPos g = top(level, cx + r.nextInt(5) - 2, cz + r.nextInt(5) - 2);
                if (level.getBlockState(g.below()).is(HalcyonBlocks.VIRIDIA_SOIL) && level.isEmptyBlock(g)) {
                    set(level, g, crop.getStateForAge(crop.getMaxAge()));
                }
            }
        }
    }

    /** A soil plant at a random spot of the chunk, if the ground takes it. */
    private static void plant(WorldGenLevel level, BlockPos o, RandomSource r, BlockState plant) {
        BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
        if (level.isEmptyBlock(g) && plant.canSurvive(level, g)) set(level, g, plant);
    }

    private static boolean nearWater(WorldGenLevel level, BlockPos p, int reach) {
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                if (level.getFluidState(p.offset(dx, 0, dz)).is(FluidTags.WATER)) return true;
        return false;
    }

    /** Parasol tree: a pale fibrous sporewood stem (7–15 tall) under a broad domed teal cap with a drooping rim. */
    static void parasolTree(WorldGenLevel level, BlockPos base, RandomSource r, double scale) {
        int h = (int) Math.round((7 + r.nextInt(9)) * scale);
        int rad = (int) Math.round((3 + r.nextInt(4)) * scale);
        for (int y = 0; y < h; y++) {
            BlockPos p = base.above(y);
            if (!level.isEmptyBlock(p) && !level.getBlockState(p).canBeReplaced()) return;
            set(level, p, HalcyonBlocks.SPOREWOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
        // a few roots flaring at the foot
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (r.nextInt(3) == 0 && level.isEmptyBlock(base.relative(d))) {
                set(level, base.relative(d), HalcyonBlocks.SPOREWOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS, d.getAxis()));
            }
        }
        BlockState cap = HalcyonBlocks.PARASOL_CAP.defaultBlockState();
        BlockPos top = base.above(h);
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > rad + 0.4) continue;
                BlockPos p = top.offset(dx, 0, dz);
                if (level.isEmptyBlock(p)) set(level, p, cap);
                if (d < rad - 1.6 && level.isEmptyBlock(p.above())) set(level, p.above(), cap);
                if (d > rad - 0.8 && level.isEmptyBlock(p.below())) set(level, p.below(), cap);   // drooping rim
            }
        }
    }

    // ------------------------------------------------------------------ Neridia

    private static void neridia(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        int sea = HalcyonTerrain.NERIDIA_SEA;
        // methane seeps: fizzing hydrate crusts at the water's edge (shore sand from 4 below to 1 above the sea)
        for (int i = 0; i < 10; i++) {
            BlockPos f = floor(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16)).below();
            if (f.getY() < sea - 4 || f.getY() > sea + 1 || !level.getBlockState(f).is(HalcyonBlocks.NERIDIA_SAND)) continue;
            if (r.nextInt(3) != 0) continue;
            set(level, f, HalcyonBlocks.METHANE_SEEP.defaultBlockState());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (r.nextBoolean() && level.getBlockState(f.relative(d)).is(HalcyonBlocks.NERIDIA_SAND)) {
                    set(level, f.relative(d), HalcyonBlocks.METHANE_SEEP.defaultBlockState());
                }
            }
        }
        // reefs: glowing coral heads, lantern kelp and tide fans in the shallows (3–16 blocks deep)
        for (int i = 0; i < 12; i++) {
            BlockPos f = floor(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            int depth = sea - f.getY();
            if (depth < 3 || depth > 16 || !level.getFluidState(f).is(FluidTags.WATER)) continue;
            int k = r.nextInt(6);
            if (k < 2) {
                int h = 1 + r.nextInt(3);
                for (int y = 0; y < h && y < depth - 1; y++) set(level, f.above(y), HalcyonBlocks.GLOWCORAL.defaultBlockState());
                set(level, f.below(), HalcyonBlocks.REEFSTONE.defaultBlockState());
            } else if (k < 4) {
                set(level, f, HalcyonBlocks.LANTERN_KELP.defaultBlockState());
            } else {
                set(level, f, HalcyonBlocks.TIDEFAN.defaultBlockState());
            }
        }
        // brinebloom on the beaches
        for (int i = 0; i < 4; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (g.getY() >= sea + 1 && g.getY() <= sea + 6) plantAt(level, g, HalcyonBlocks.BRINEBLOOM.defaultBlockState());
        }
        // the trenches: a hydrothermal vent or two and exposed nodule beds on the deep floor
        if (r.nextInt(3) == 0) {
            BlockPos f = floor(level, o.getX() + 2 + r.nextInt(12), o.getZ() + 2 + r.nextInt(12));
            if (f.getY() < 12 && level.getFluidState(f).is(FluidTags.WATER)) {
                set(level, f, ModBlocks.VENT_ROCK.defaultBlockState());
                set(level, f.above(), ModBlocks.HYDROTHERMAL_VENT.defaultBlockState());
                for (int k = 0; k < 5; k++) {
                    BlockPos n = f.offset(r.nextInt(5) - 2, -1, r.nextInt(5) - 2);
                    if (level.getBlockState(n).is(HalcyonBlocks.NERIDIA_BASALT)) set(level, n, HalcyonBlocks.ABYSSAL_NODULES.defaultBlockState());
                }
            }
        }
    }

    private static void plantAt(WorldGenLevel level, BlockPos g, BlockState plant) {
        if (level.isEmptyBlock(g) && plant.canSurvive(level, g)) set(level, g, plant);
    }

    // ------------------------------------------------------------------ Aetheris

    private static void aetheris(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        boolean drifts = biome(level, o.offset(8, 100, 8), "aetheris_crystal_drifts");
        for (int i = 0; i < 8; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (g.getY() <= level.getMinBuildHeight() + 2 || !level.getBlockState(g.below()).is(HalcyonBlocks.AETHER_TURF)) continue;
            plantAt(level, g, (i % 3 == 0 ? HalcyonBlocks.AETHER_MOSS : HalcyonBlocks.WINDREED).defaultBlockState());
        }
        // beneath the islands: skybells and driftvines hanging from the underside, crystals at the rocky tip
        for (int i = 0; i < 14; i++) {
            int x = o.getX() + r.nextInt(16), z = o.getZ() + r.nextInt(16);
            int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            if (topY <= level.getMinBuildHeight() + 2) continue;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, topY, z);
            while (p.getY() > level.getMinBuildHeight() + 1 && !level.isEmptyBlock(p.below())) p.move(0, -1, 0);
            BlockPos under = p.below();
            if (!level.isEmptyBlock(under)) continue;
            if (drifts && r.nextInt(3) == 0 || r.nextInt(8) == 0) {
                set(level, p.immutable(), HalcyonBlocks.AETHER_CRYSTAL_ORE.defaultBlockState());
            } else if (r.nextInt(3) == 0) {
                set(level, under, HalcyonBlocks.SKYBELL.defaultBlockState());
            } else {
                int len = 2 + r.nextInt(5);
                for (int k = 0; k < len && level.isEmptyBlock(under.below(k)); k++) {
                    set(level, under.below(k), (k == len - 1 && r.nextBoolean() ? HalcyonBlocks.SKYBELL : HalcyonBlocks.DRIFTVINE).defaultBlockState());
                }
            }
        }
    }

    // ------------------------------------------------------------------ Vulkar

    private static void vulkar(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        boolean ash = biome(level, o.offset(8, 64, 8), "vulkar_ash_wastes");
        for (int i = 0; i < 10; i++) {
            BlockPos g = top(level, o.getX() + r.nextInt(16), o.getZ() + r.nextInt(16));
            if (!level.isEmptyBlock(g)) continue;
            boolean lava = nearLava(level, g.below(), 4);
            BlockState plant = lava ? (r.nextBoolean() ? HalcyonBlocks.EMBERBLOOM : HalcyonBlocks.EMBER_MOSS).defaultBlockState()
                : ash ? (r.nextInt(3) == 0 ? HalcyonBlocks.CINDERBRUSH : HalcyonBlocks.ASHCAP).defaultBlockState()
                : (r.nextInt(4) == 0 ? HalcyonBlocks.ASHCAP : HalcyonBlocks.CINDERBRUSH).defaultBlockState();
            if (!lava && r.nextInt(2) == 0) continue;
            plantAt(level, g, plant);
        }
    }

    private static boolean nearLava(WorldGenLevel level, BlockPos p, int reach) {
        for (int dx = -reach; dx <= reach; dx += 2)
            for (int dz = -reach; dz <= reach; dz += 2)
                for (int dy = -2; dy <= 0; dy++)
                    if (level.getFluidState(p.offset(dx, dy, dz)).is(FluidTags.LAVA)) return true;
        return false;
    }
}
