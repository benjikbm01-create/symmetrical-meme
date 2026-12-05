package com.starhaven.geology;

import com.starhaven.Starhaven;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Adds the Stage 7C features ({@link GeologyTable}) to their biomes through Fabric's biome API, in one modification and
 * in the table's single global order, so every biome lists them in the same relative order at the end of their step
 * (the cross-biome feature order stays acyclic: GameTest {@code marsBiomeFeatureOrder}). The biome JSON files of the
 * older stages are not touched. Only chunks generated from now on get the features.
 */
public final class GeologyWorldgen {

    private GeologyWorldgen() {}

    public static void init() {
        registerFeatures();
        // world checks compare a world generated with and without the Stage 7C features (same seed): -Dstarhaven.geology=off
        if ("off".equals(System.getProperty("starhaven.geology"))) {
            Starhaven.LOG.warn("Stage 7C geology features are switched off (-Dstarhaven.geology=off)");
            return;
        }
        BiomeModifications.create(Starhaven.id("stage7_geology")).add(ModificationPhase.ADDITIONS,
            sel -> sel.getBiomeKey().location().getNamespace().equals(Starhaven.MOD_ID),
            (sel, mod) -> {
                String biome = sel.getBiomeKey().location().getPath();
                for (GeologyTable.Entry e : GeologyTable.ALL) {
                    if (!e.biomes().contains(biome)) continue;
                    mod.getGenerationSettings().addFeature(e.step(), ResourceKey.create(Registries.PLACED_FEATURE, Starhaven.id(e.id())));
                }
            });
    }

    private static void registerFeatures() {
        GeologyFeatures.init();
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.FEATURE, Starhaven.id("orbital_wreck"), OrbitalWreck.FEATURE);
    }

    /** The placed-feature key of a table entry. */
    public static ResourceKey<PlacedFeature> key(GeologyTable.Entry e) {
        return ResourceKey.create(Registries.PLACED_FEATURE, Starhaven.id(e.id()));
    }
}
