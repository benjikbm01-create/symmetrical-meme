package com.starhaven.destination;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.function.Consumer;

/**
 * Small Stage 4 decorations: hydrothermal vent chimneys on Europa's sea floor, geyser vents along Enceladus' tiger
 * stripes, and floating ring-ice debris far below the stations in Saturn orbit.
 */
public final class DestinationFeatures {

    private DestinationFeatures() {}

    public static void init() {
        register("vent_field", DestinationFeatures::ventField);
        register("geyser_field", DestinationFeatures::geyserField);
        register("ring_debris", DestinationFeatures::ringDebris);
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

    /** One chunk in four has a vent field: 2–5 chimneys of vent rock topped by a glowing vent, sulfide ore around. */
    private static void ventField(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        if (r.nextInt(4) != 0) return;
        BlockPos o = c.origin();
        int n = 2 + r.nextInt(4);
        for (int i = 0; i < n; i++) {
            int x = o.getX() + 2 + r.nextInt(12), z = o.getZ() + 2 + r.nextInt(12);
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            if (y > 28 || level.getFluidState(new BlockPos(x, y, z)).isEmpty()) continue;   // only deep, under water
            int h = 1 + r.nextInt(4);
            for (int k = 0; k < h; k++) level.setBlock(new BlockPos(x, y + k, z), ModBlocks.VENT_ROCK.defaultBlockState(), 2);
            level.setBlock(new BlockPos(x, y + h, z), ModBlocks.HYDROTHERMAL_VENT.defaultBlockState(), 2);
            for (int k = 0; k < 4; k++) {
                BlockPos p = new BlockPos(x + r.nextInt(3) - 1, y - 1, z + r.nextInt(3) - 1);
                if (level.getBlockState(p).is(ModBlocks.VENT_ROCK) || level.getBlockState(p).is(ModBlocks.EUROPA_SILT)) {
                    level.setBlock(p, ModBlocks.VENT_SULFIDE_ORE.defaultBlockState(), 2);
                }
            }
        }
    }

    /** Geyser vents on the floor of the tiger stripes (the fissure floors are tiger-stripe ice). */
    private static void geyserField(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        BlockPos o = c.origin();
        for (int i = 0; i < 3; i++) {
            int x = o.getX() + r.nextInt(16), z = o.getZ() + r.nextInt(16);
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p).is(ModBlocks.TIGER_STRIPE_ICE) && r.nextInt(3) == 0) {
                level.setBlock(p, ModBlocks.GEYSER_VENT.defaultBlockState(), 2);
                return;   // at most one per chunk: plumes stay distinct
            }
        }
    }

    /** Ring debris: a few lumps of ring ice drifting 40–80 blocks below station height in Saturn orbit. */
    private static void ringDebris(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel level = c.level();
        RandomSource r = c.random();
        if (r.nextInt(3) != 0) return;
        BlockPos o = c.origin();
        int x = o.getX() + r.nextInt(16), z = o.getZ() + r.nextInt(16), y = 0 + r.nextInt(40);
        int size = 1 + r.nextInt(3);
        for (int dx = -size; dx <= size; dx++)
            for (int dy = -size; dy <= size; dy++)
                for (int dz = -size; dz <= size; dz++)
                    if (dx * dx + dy * dy + dz * dz <= size * size + r.nextInt(2)) {
                        level.setBlock(new BlockPos(x + dx, y + dy, z + dz), ModBlocks.RING_ICE.defaultBlockState(), 2);
                    }
    }
}
