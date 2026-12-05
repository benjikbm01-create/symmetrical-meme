package com.starhaven.geology;

import com.starhaven.planetary.PlanetaryBlocks;
import com.starhaven.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Stage 7C, Enceladus: the plumes freeze out round their vents. In a chunk with a geyser vent (placed earlier in the
 * same step by {@code geyser_field}), 3–7 Plume Crystal Clusters grow on the ice within four blocks of it — the natural,
 * finite source of plume crystals (before 7C they came only from the one sample at each research site).
 */
public final class PlumeFrost extends Feature<NoneFeatureConfiguration> {

    public static final PlumeFrost FEATURE = new PlumeFrost();

    private PlumeFrost() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        long t0 = System.nanoTime();
        boolean ok = body(ctx);
        GeologyStats.record(ctx.config(), ctx.origin(), System.nanoTime() - t0, ok);
        return ok;
    }

    private boolean body(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        BlockPos vent = null;
        for (int x = 0; x < 16 && vent == null; x++)
            for (int z = 0; z < 16 && vent == null; z++) {
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x0 + x, z0 + z) - 1;
                BlockPos p = new BlockPos(x0 + x, y, z0 + z);
                if (level.getBlockState(p).is(ModBlocks.GEYSER_VENT)) vent = p;
            }
        if (vent == null) return false;
        BlockState cluster = PlanetaryBlocks.PLUME_CRYSTAL_CLUSTER.defaultBlockState();
        int n = 3 + r.nextInt(5), placed = 0;
        for (int i = 0; i < n * 4 && placed < n; i++) {
            int x = vent.getX() + r.nextInt(9) - 4, z = vent.getZ() + r.nextInt(9) - 4;
            if (x == vent.getX() && z == vent.getZ()) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            BlockPos p = new BlockPos(x, y, z);
            BlockState below = level.getBlockState(p.below());
            if (!level.isEmptyBlock(p) || !(below.is(ModBlocks.TIGER_STRIPE_ICE) || below.is(ModBlocks.ENCELADUS_ICE)
                || below.is(ModBlocks.ENCELADUS_SNOW))) continue;
            level.setBlock(p, GeologyFeatures.facing(cluster, Direction.UP), 2);
            placed++;
        }
        return placed > 0;
    }
}
