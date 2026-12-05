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
        // Stage 7C: trees stand in groves round a centre, with open clearings between (a quarter of jungle chunks)
        int trees = highlands ? (r.nextInt(3) == 0 ? 1 : 0) : hollows ? r.nextInt(2) : r.nextInt(4) == 0 ? 0 : 1 + r.nextInt(3);
        int gx = 4 + r.nextInt(8), gz = 4 + r.nextInt(8);
        for (int i = 0; i < trees; i++) {
            int tx = Math.max(2, Math.min(13, gx + (int) Math.round(r.nextGaussian() * 3)));
            int tz = Math.max(2, Math.min(13, gz + (int) Math.round(r.nextGaussian() * 3)));
            BlockPos g = top(level, o.getX() + tx, o.getZ() + tz);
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

    /**
     * Parasol tree (Stage 7C: varied ages and silhouettes): a pale fibrous sporewood stem under a domed teal cap. A
     * quarter are young (3–5 tall, small caps), most are mature (7–12, gently curving stems), a few are giants (12–16)
     * whose stem forks into one or two side branches with their own smaller caps. Caps are lobed domes, not flat discs,
     * with an irregular drooping rim; no two trees share a height, lean or outline. Only new chunks get the new shape.
     */
    public static void parasolTree(WorldGenLevel level, BlockPos base, RandomSource r, double scale) {
        double age = r.nextDouble();
        int h, rad;
        if (age < 0.25) { h = 3 + r.nextInt(3); rad = 1 + r.nextInt(2); }
        else if (age < 0.85) { h = 7 + r.nextInt(6); rad = 3 + r.nextInt(3); }
        else { h = 12 + r.nextInt(5); rad = 4 + r.nextInt(3); }
        h = Math.max(3, (int) Math.round(h * scale));
        rad = Math.max(1, (int) Math.round(rad * scale));
        double ang = r.nextDouble() * Math.PI * 2;
        double bend = age < 0.25 ? 0.4 : 0.8 + r.nextDouble() * 2.0;
        BlockPos top = stem(level, base, h, ang, bend);
        if (top == null) return;
        if (age >= 0.25) {
            for (Direction d : Direction.Plane.HORIZONTAL) {   // roots flaring at the foot
                if (r.nextInt(3) == 0 && level.isEmptyBlock(base.relative(d))) {
                    set(level, base.relative(d), HalcyonBlocks.SPOREWOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS, d.getAxis()));
                }
            }
        }
        cap(level, top, rad, r);
        if (age >= 0.85) {   // giants fork: side branches with smaller caps lower down
            int branches = 1 + r.nextInt(2);
            for (int i = 0; i < branches; i++) {
                double ba = ang + Math.PI + (r.nextDouble() - 0.5) * 2.2 + i * 1.9;
                int from = (int) (h * (0.5 + 0.15 * r.nextDouble()));
                BlockPos start = base.above(from).offset((int) Math.round(Math.cos(ang) * bend * Math.pow(from / (double) h, 2)), 0,
                    (int) Math.round(Math.sin(ang) * bend * Math.pow(from / (double) h, 2)));
                BlockPos tip = branch(level, start, ba, 2 + r.nextInt(2), 2 + r.nextInt(3));
                if (tip != null) cap(level, tip, Math.max(2, rad - 1 - r.nextInt(2)), r);
            }
        }
    }

    /** A stem bending gently toward {@code ang} (offset = bend × t²); returns the block above its top, or null if blocked. */
    private static BlockPos stem(WorldGenLevel level, BlockPos base, int h, double ang, double bend) {
        BlockState wood = HalcyonBlocks.SPOREWOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        int px = 0, pz = 0;
        for (int y = 0; y < h; y++) {
            double t = y / (double) h;
            int ox = (int) Math.round(Math.cos(ang) * bend * t * t), oz = (int) Math.round(Math.sin(ang) * bend * t * t);
            BlockPos p = base.offset(ox, y, oz);
            if (!level.isEmptyBlock(p) && !level.getBlockState(p).canBeReplaced()) return y < 3 ? null : base.offset(px, y, pz);
            if (ox != px || oz != pz) {   // a kink: keep the stem connected
                BlockPos k = base.offset(ox, y - 1, oz);
                if (level.isEmptyBlock(k) || level.getBlockState(k).canBeReplaced()) set(level, k, wood);
            }
            set(level, p, wood);
            px = ox;
            pz = oz;
        }
        return base.offset(px, h, pz);
    }

    /** A side branch: out {@code out} blocks on the diagonal, then up {@code up}; returns the block above its tip. */
    private static BlockPos branch(WorldGenLevel level, BlockPos start, double ang, int out, int up) {
        double dx = Math.cos(ang), dz = Math.sin(ang);
        BlockPos p = start;
        Direction.Axis axis = Math.abs(dx) > Math.abs(dz) ? Direction.Axis.X : Direction.Axis.Z;
        for (int i = 1; i <= out; i++) {
            p = start.offset((int) Math.round(dx * i), i / 2, (int) Math.round(dz * i));
            if (!level.isEmptyBlock(p) && !level.getBlockState(p).is(HalcyonBlocks.PARASOL_CAP)) return null;
            set(level, p, HalcyonBlocks.SPOREWOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
        }
        for (int i = 1; i <= up; i++) {
            BlockPos q = p.above(i);
            if (!level.isEmptyBlock(q)) return null;
            set(level, q, HalcyonBlocks.SPOREWOOD.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
        return p.above(up + 1);
    }

    /** A lobed, domed cap: three soft lobes in the outline, a crown 1–2 blocks high, a rim that droops in places. */
    private static void cap(WorldGenLevel level, BlockPos top, int rad, RandomSource r) {
        BlockState cap = HalcyonBlocks.PARASOL_CAP.defaultBlockState();
        double phase = r.nextDouble() * Math.PI * 2;
        int lobes = 2 + r.nextInt(3);
        int dome = rad >= 4 ? 2 : 1;
        int droopSeed = r.nextInt(5);
        int ir = rad + 1;
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                double th = Math.atan2(dz, dx);
                double edge = rad * (1 + 0.16 * Math.sin(lobes * th + phase)) + 0.4;
                if (d > edge) continue;
                int crown = (int) Math.round(dome * (1 - (d / edge) * (d / edge)));
                for (int y = 0; y <= crown; y++) {
                    BlockPos p = top.offset(dx, y, dz);
                    if (level.isEmptyBlock(p)) set(level, p, cap);
                }
                int sector = (int) Math.floor((th + Math.PI) / (Math.PI / 4));
                if (d > edge - 1.0 && (sector + droopSeed) % 3 != 0) {   // a drooping rim, not all the way round
                    BlockPos p = top.offset(dx, -1, dz);
                    if (level.isEmptyBlock(p)) set(level, p, cap);
                    if (rad >= 5 && (sector + droopSeed) % 4 == 0 && level.isEmptyBlock(p.below())) set(level, p.below(), cap);
                }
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
