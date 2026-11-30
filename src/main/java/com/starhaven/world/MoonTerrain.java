package com.starhaven.world;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The lunar surface: rolling highlands and low dark maria (both from noise passed in by the datapack), pocked with
 * craters of every size — bowls with raised rims, small pits up to broad basins. Ice gathers in the floors of deep
 * craters (the {@link CraterIce} feature). Crater placement is deterministic per 48-block cell.
 */
public final class MoonTerrain {

    public static final double BASE_HEIGHT = 74;

    private MoonTerrain() {}

    public static void init() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("lunar_surface"), Surface.CODEC.codec());
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("crater_ice"), new CraterIce());
    }

    // ------------------------------------------------------------------ craters

    private static long hash(long x, long z, long salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    private static double unit(long h, int shift) {
        return ((h >>> shift) & 0xFFFF) / 65535.0;
    }

    /** Height change from all craters at (x, z): negative inside bowls, positive on rims. */
    public static double craterOffset(double x, double z) {
        return layer(x, z, 48, 0.6, 7, 22, 1) + layer(x, z, 16, 0.35, 2, 5, 2) + layer(x, z, 160, 0.5, 26, 40, 3);
    }

    /** Depth below the surrounding plain at (x, z) (positive inside craters), used to find crater floors. */
    public static double craterDepth(double x, double z) {
        return Math.max(0, -craterOffset(x, z));
    }

    private static double layer(double x, double z, int cell, double chance, double minR, double maxR, long salt) {
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double total = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt);
                if (unit(h, 0) > chance) continue;
                double r = minR + (maxR - minR) * Math.pow(unit(h, 16), 1.6);
                double px = (cx + dx + 0.15 + 0.7 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.15 + 0.7 * unit(h, 48)) * cell;
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                if (d < r) {
                    double t = d / r;
                    total -= r * 0.38 * (1 - t * t); // bowl
                    total += r * 0.10 * Math.max(0, t * t * t - 0.4); // inner slope rising to the rim
                } else if (d < r * 1.6) {
                    double t = (d - r) / (r * 0.6);
                    total += r * 0.12 * (1 - t) * (1 - t); // raised rim falling away outside
                }
            }
        }
        return total;
    }

    // ------------------------------------------------------------------ density function

    /** Solid below {@code BASE_HEIGHT + hills + maria + craters}. */
    public record Surface(DensityFunction hills, DensityFunction maria) implements DensityFunction {

        public static final KeyDispatchDataCodec<Surface> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("hills").forGetter(Surface::hills),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("maria").forGetter(Surface::maria)
        ).apply(i, Surface::new)));

        @Override
        public double compute(FunctionContext ctx) {
            double h = height(ctx);
            return Mth.clamp((h - ctx.blockY()) / 3.0, -1.0, 1.0);
        }

        private double height(FunctionContext ctx) {
            double hill = hills.compute(ctx);
            double mare = maria.compute(ctx);
            double lowland = mare < -0.15 ? Math.min(1, (-0.15 - mare) * 4) : 0;
            return BASE_HEIGHT + hill * 14 * (1 - 0.7 * lowland) - lowland * 9 + craterOffset(ctx.blockX(), ctx.blockZ());
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Surface(hills.mapAll(visitor), maria.mapAll(visitor)));
        }

        @Override
        public double minValue() {
            return -1;
        }

        @Override
        public double maxValue() {
            return 1;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    // ------------------------------------------------------------------ crater ice

    /** Patches of lunar ice in the shadowed floors of deeper craters (a few per chunk where craters are deep). */
    public static final class CraterIce extends Feature<NoneFeatureConfiguration> {

        public CraterIce() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            RandomSource random = context.random();
            BlockPos origin = context.origin();
            boolean placed = false;
            for (int i = 0; i < 6; i++) {
                int x = origin.getX() + random.nextInt(16);
                int z = origin.getZ() + random.nextInt(16);
                if (craterDepth(x, z) < 3.5) continue;
                int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dy = -2; dy <= 0; dy++) {
                            if (random.nextFloat() < 0.35f) continue;
                            BlockPos p = new BlockPos(x + dx, y + dy, z + dz);
                            BlockState s = level.getBlockState(p);
                            if (s.is(ModBlocks.LUNAR_REGOLITH) || s.is(ModBlocks.LUNAR_BASALT) || s.is(ModBlocks.LUNAR_ROCK)) {
                                level.setBlock(p, ModBlocks.LUNAR_ICE.defaultBlockState(), 2);
                                placed = true;
                            }
                        }
                    }
                }
            }
            return placed;
        }
    }
}
