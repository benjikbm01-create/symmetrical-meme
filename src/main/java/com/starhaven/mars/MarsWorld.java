package com.starhaven.mars;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import com.starhaven.survival.Suits;
import com.starhaven.world.MarsTerrain;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Optional;

/** Mars: registration of its world generation, its weather tick, and the environment rules that differ from the Moon. */
public final class MarsWorld {

    public static final ResourceKey<Biome> POLAR = biome("mars_polar");
    public static final ResourceKey<Biome> VOLCANIC = biome("mars_volcanic");
    public static final ResourceKey<Biome> CANYONS = biome("mars_canyons");

    private MarsWorld() {}

    private static ResourceKey<Biome> biome(String id) {
        return ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, Starhaven.id(id));
    }

    public static void init() {
        MarsTerrain.init();
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("mars_boulders"), new Boulders());
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("mars_site"), new MarsSites.SiteFeature());
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.dimension().equals(Planets.MARS_KEY)) MarsWeather.get(level).tick(level);
        });
    }

    /** The region (biome) a player stands in, if on Mars. */
    public static Optional<ResourceKey<Biome>> region(ServerPlayer player) {
        if (!player.level().dimension().equals(Planets.MARS_KEY)) return Optional.empty();
        return player.serverLevel().getBiome(player.blockPosition()).unwrapKey();
    }

    /**
     * Mars is cold: at night everywhere, and always on the polar caps (suit heaters double oxygen use unless the suit
     * has a Thermal Lining). Volcanic provinces stay warm from the ground.
     */
    public static boolean cold(ServerPlayer player) {
        Optional<ResourceKey<Biome>> r = region(player);
        if (r.isEmpty()) return false;
        if (r.get().equals(VOLCANIC)) return false;
        return r.get().equals(POLAR) || night(player.level());
    }

    /** Martian night, from the clock (the cached sky darkness lags a tick behind time changes). */
    public static boolean night(net.minecraft.world.level.Level level) {
        long t = level.getDayTime() % 24000;
        return t >= 12800 && t < 23200;
    }

    /** Radiation on the surface is weaker than in orbit (a thin atmosphere still helps): +1 dose every 2 s. */
    public static boolean irradiated(ServerPlayer player) {
        return player.level().dimension().equals(Planets.MARS_KEY);
    }

    public static boolean thermallyProtected(ServerPlayer player) {
        return Suits.has(player, Suits.THERMAL_LINING);
    }

    /** Loose boulders scattered on plains, highlands and volcanic ground (basalt there, rock elsewhere). */
    static final class Boulders extends Feature<NoneFeatureConfiguration> {
        Boulders() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            RandomSource random = context.random();
            BlockPos origin = context.origin();
            if (random.nextFloat() > 0.6f) return false;
            Holder<Biome> biome = level.getBiome(origin);
            BlockState rock = biome.is(VOLCANIC) ? ModBlocks.MARS_BASALT.defaultBlockState() : ModBlocks.MARS_ROCK.defaultBlockState();
            int size = 1 + random.nextInt(2);
            for (int dx = -size; dx <= size; dx++) {
                for (int dz = -size; dz <= size; dz++) {
                    for (int dy = 0; dy <= size; dy++) {
                        if (dx * dx + dz * dz + dy * dy * 2 > size * size + 1 || random.nextFloat() < 0.15f) continue;
                        BlockPos p = origin.offset(dx, dy, dz);
                        if (level.getBlockState(p).isAir()) level.setBlock(p, rock, 2);
                    }
                }
            }
            return true;
        }
    }

    @SuppressWarnings("unused")
    private static boolean isMars(ServerLevel level) {
        return Planets.isMars(level);
    }
}
