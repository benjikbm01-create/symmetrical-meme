package com.starhaven.creature;

import com.starhaven.Starhaven;
import com.starhaven.creature.Species.Habitat;
import com.starhaven.creature.Species.Medium;
import com.starhaven.creature.Species.Sound;
import com.starhaven.creature.Species.Trait;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.registry.ModBlocks;
import com.starhaven.world.Planets;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * The Halcyon system's wildlife (Stage 5E): twelve original species on four worlds, each defined as data on the same
 * architecture as Europa's (see docs/CREATURES.md for behaviour, spawn rules and caps).
 *
 * <ul>
 *   <li>Viridia (breathable jungle): Mossback herds, Spore Crawlers in the hollows, Parasol Gliders under the caps,
 *       Glowmoths at night;</li>
 *   <li>Neridia (ocean): Reefdart shoals, Lantern Slugs in the kelp, the rare Deepwing in the trenches, Seep Crabs on
 *       the shores;</li>
 *   <li>Aetheris (sky islands): Cloudbells drifting around and under the islands, Shardwing flocks at the crystals;</li>
 *   <li>Vulkar (volcanic): Cinder Skinks basking by the lava, Ash Delvers in the ash wastes.</li>
 * </ul>
 *
 * Every one is harmless. Block predicates are lambdas, so this class can load before the Halcyon blocks register.
 */
public final class HalcyonSpecies {

    private static ResourceKey<Biome> biome(String id) {
        return ResourceKey.create(Registries.BIOME, Starhaven.id(id));
    }

    public static final ResourceKey<Biome> VIRIDIA_JUNGLE = biome("viridia_jungle");
    public static final ResourceKey<Biome> VIRIDIA_SPORE_HOLLOWS = biome("viridia_spore_hollows");
    public static final ResourceKey<Biome> VIRIDIA_HIGHLANDS = biome("viridia_highlands");
    public static final ResourceKey<Biome> NERIDIA_ISLES = biome("neridia_isles");
    public static final ResourceKey<Biome> NERIDIA_REEFS = biome("neridia_reefs");
    public static final ResourceKey<Biome> NERIDIA_DEEP = biome("neridia_deep");
    public static final ResourceKey<Biome> AETHERIS_SKYREACH = biome("aetheris_skyreach");
    public static final ResourceKey<Biome> AETHERIS_CRYSTAL_DRIFTS = biome("aetheris_crystal_drifts");
    public static final ResourceKey<Biome> VULKAR_BASALT_PLAINS = biome("vulkar_basalt_plains");
    public static final ResourceKey<Biome> VULKAR_ASH_WASTES = biome("vulkar_ash_wastes");

    /** A species-specific sound event (registered later by the audio work, or its vanilla fallback). */
    private static Sound own(String species, String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + species + "." + event, fallback, volume, pitch);
    }

    /** A sound from the shared creature kit ({@code starhaven:creature.<kit event>}), with a vanilla fallback. */
    static Sound kit(String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + event, fallback, volume, pitch);
    }

    static Sound smallHurt(float volume, float pitch) {
        return kit("small.hurt", "minecraft:entity.rabbit.hurt", volume, pitch);
    }

    static Sound smallDeath(float volume, float pitch) {
        return kit("small.death", "minecraft:entity.rabbit.death", volume, pitch);
    }

    static Sound largeHurt(float volume, float pitch) {
        return kit("large.hurt", "minecraft:entity.cow.hurt", volume, pitch);
    }

    static Sound largeDeath(float volume, float pitch) {
        return kit("large.death", "minecraft:entity.cow.death", volume, pitch);
    }

    // ================================================================== Viridia

    /** Placid six-legged herd grazer of the jungle and highlands; browses the moss of the soil, keeps together. */
    public static final Species MOSSBACK = Species.builder("mossback")
        .world("viridia", Planets.VIRIDIA_KEY, List.of(VIRIDIA_JUNGLE, VIRIDIA_HIGHLANDS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(HalcyonBlocks.VIRIDIA_SOIL) || s.is(HalcyonBlocks.VIRIDIA_LOAM))
        .traits(Trait.SCHOOLING)
        .feeds(s -> s.is(HalcyonBlocks.VIRIDIA_SOIL), 6, 2, false)
        .size(1.3f, 1.5f, 0.9f)
        .body(24, 3, 0.2, 10, 0)
        .spawns(MobCategory.CREATURE, 10, 2, 4)
        .density(6, 32)
        .roam(32)
        .swim(0.5f, 0.03f)
        .sounds(kit("herd_beast.grunt", "minecraft:entity.cow.ambient", 0.8f, 1.0f), largeHurt(0.8f, 1.1f),
            largeDeath(0.8f, 1.1f), 420)
        .temperament(Species.Temperament.NEUTRAL)
        .build();

    /** Slow puffball crawler of the spore hollows; curls up and puffs spores when someone comes close. */
    public static final Species SPORE_CRAWLER = Species.builder("spore_crawler")
        .world("viridia", Planets.VIRIDIA_KEY, List.of(VIRIDIA_SPORE_HOLLOWS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(HalcyonBlocks.VIRIDIA_SOIL) || s.is(HalcyonBlocks.VIRIDIA_LOAM))
        .traits(Trait.HIDES)
        .feeds(s -> s.is(HalcyonBlocks.SPOREBELL), 8, 3, true)
        .size(0.8f, 0.6f, 0.4f)
        .body(10, 0, 0.17, 8, 0)
        .spawns(MobCategory.AXOLOTLS, 10, 1, 3)            // its own small cap (no axolotls on Viridia)
        .density(5, 24)
        .roam(20)
        .swim(0.7f, 0.05f)
        .sounds(kit("forest_critter.chirp", "minecraft:entity.frog.ambient", 0.45f, 0.8f), smallHurt(0.6f, 1.1f),
            smallDeath(0.6f, 1.1f), 380)
        .signal(own("spore_crawler", "puff", "minecraft:entity.puffer_fish.blow_up", 0.5f, 1.3f), Sound.NONE)
        .build();

    /** Small membrane-winged glider that hangs under parasol caps and glides from cap to cap. */
    public static final Species PARASOL_GLIDER = Species.builder("parasol_glider")
        .world("viridia", Planets.VIRIDIA_KEY, List.of(VIRIDIA_JUNGLE, VIRIDIA_SPORE_HOLLOWS))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.PERCHER, Trait.GLIDER, Trait.SKITTISH)
        .perch(s -> s.is(HalcyonBlocks.PARASOL_CAP), true)
        .feeds(s -> s.is(HalcyonBlocks.PARASOL_CAP), 8, 10, true)
        .size(0.6f, 0.35f, 0.5f)
        .body(6, 0, 0.12, 9, 35)
        .spawns(MobCategory.UNDERGROUND_WATER_CREATURE, 10, 1, 3)   // its own cap of 5: the ambient cap is the moths'
        .density(6, 24)
        .band(0, 6, 2, 14)                                  // under a cap, or 2..14 blocks over the ground
        .roam(28)
        .swim(0.25f, 0.08f)
        .sounds(kit("forest_critter.chirp", "minecraft:entity.parrot.ambient", 0.4f, 1.4f), smallHurt(0.5f, 1.4f),
            smallDeath(0.5f, 1.4f), 360)
        .signal(kit("glider.whistle", "minecraft:entity.phantom.flap", 0.45f, 1.2f), Sound.NONE)
        .build();

    /** Night moth drawn to glowfronds and lamps; rests on the ground by day. */
    public static final Species GLOWMOTH = Species.builder("glowmoth")
        .world("viridia", Planets.VIRIDIA_KEY, List.of(VIRIDIA_JUNGLE, VIRIDIA_HIGHLANDS, VIRIDIA_SPORE_HOLLOWS))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.NOCTURNAL, Trait.LIGHT_ATTRACTED)
        .perch(s -> s.isSolid(), false)
        .feeds(s -> s.is(HalcyonBlocks.GLOWFROND), 8, 4, true)
        .size(0.45f, 0.35f, 0.4f)
        .body(3, 0, 0.09, 16, 50)
        .spawns(MobCategory.AMBIENT, 12, 2, 4)
        .density(10, 20)
        .band(0, 0, 0, 8)                                   // 0..8 blocks over the ground, no overhang band
        .roam(24)
        .swim(1.1f, 0.5f)
        .sounds(Sound.NONE, smallHurt(0.35f, 1.7f), smallDeath(0.35f, 1.7f), 400)
        .build();

    // ================================================================== Neridia

    private static boolean reef(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(HalcyonBlocks.GLOWCORAL) || s.is(HalcyonBlocks.LANTERN_KELP) || s.is(HalcyonBlocks.TIDEFAN)
            || s.is(HalcyonBlocks.REEFSTONE);
    }

    /** Shoaling reef fish of the shallows: tall, flat, banded; scatters from swimmers, curious about subs. */
    public static final Species REEFDART = Species.builder("reefdart")
        .world("neridia", Planets.NERIDIA_KEY, List.of(NERIDIA_REEFS, NERIDIA_ISLES))
        .habitat(Medium.WATER, Habitat.OPEN_WATER)
        .traits(Trait.SCHOOLING, Trait.SKITTISH, Trait.CURIOUS)
        .feeds(HalcyonSpecies::reef, 8, 6, true)
        .size(0.45f, 0.45f, 0.4f)
        .body(3, 0, 0.1, 14, 50)
        .spawns(MobCategory.WATER_AMBIENT, 25, 4, 8)
        .density(16, 16)
        .band(1, 16, 1, 12)                                 // 1..16 below the surface, 1..12 over the floor
        .swim(0.95f, 0.25f)
        .sounds(kit("small_fish.bubbles", "minecraft:entity.fish.swim", 0.3f, 1.2f), smallHurt(0.45f, 1.5f),
            smallDeath(0.45f, 1.5f), 420)
        .signal(kit("small_fish.chirp", "minecraft:entity.fish.swim", 0.3f, 1.4f), Sound.NONE)
        .build();

    /** Sea slug grazing the lantern kelp beds; its cerata store the kelp's light. */
    public static final Species LANTERN_SLUG = Species.builder("lantern_slug")
        .world("neridia", Planets.NERIDIA_KEY, List.of(NERIDIA_REEFS, NERIDIA_ISLES))
        .habitat(Medium.WATER, Habitat.OPEN_WATER)
        .traits(Trait.BOTTOM_DWELLER)
        .feeds(s -> s.is(HalcyonBlocks.LANTERN_KELP), 8, 4, true)
        .size(0.6f, 0.3f, 0.4f)
        .body(8, 0, 0.025, 4, 20)
        .spawns(MobCategory.AXOLOTLS, 10, 1, 2)            // its own small cap (floor dwellers)
        .density(4, 24)
        .band(2, 18, 0, 6)                                  // snapped to the floor when it spawns
        .swim(0.3f, 0.05f)
        .sounds(kit("vent_grazer.click", "minecraft:block.bubble_column.bubble_pop", 0.3f, 1.4f), smallHurt(0.5f, 1.2f),
            smallDeath(0.5f, 1.2f), 380)
        .build();

    /** The rare great ray of the trenches: slow wingbeats, drawn to the vents, curious about submersibles. */
    public static final Species DEEPWING = Species.builder("deepwing")
        .world("neridia", Planets.NERIDIA_KEY, List.of(NERIDIA_DEEP))
        .habitat(Medium.WATER, Habitat.OPEN_WATER)
        .traits(Trait.CURIOUS, Trait.RARE)
        .feeds(s -> s.is(ModBlocks.HYDROTHERMAL_VENT), 24, 12, false)
        .size(2.4f, 0.8f, 2.2f)
        .body(60, 0, 0.06, 2.5f, 18)
        .spawns(MobCategory.WATER_CREATURE, 3, 1, 1)
        .density(1, 128)
        .band(30, 96, 2, 16)                                // deep water: 30+ below the surface, near the floor
        .rarity(8)
        .swim(0.12f, 0.05f)
        .sounds(kit("leviathan.call", "minecraft:entity.dolphin.ambient_water", 1.2f, 1.5f), largeHurt(1.0f, 0.8f),
            largeDeath(1.0f, 0.8f), 700)
        .build();

    /** Shore crab picking at the methane seeps; scuttles sideways away from anyone who comes close. */
    public static final Species SEEP_CRAB = Species.builder("seep_crab")
        .world("neridia", Planets.NERIDIA_KEY, List.of(NERIDIA_ISLES, NERIDIA_REEFS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(HalcyonBlocks.NERIDIA_SAND) || s.is(HalcyonBlocks.METHANE_SEEP))
        .traits(Trait.SKITTISH, Trait.AMPHIBIOUS)
        .feeds(s -> s.is(HalcyonBlocks.METHANE_SEEP), 6, 3, true)
        .size(0.6f, 0.35f, 0.35f)
        .body(6, 1, 0.22, 14, 0)
        .spawns(MobCategory.AMBIENT, 10, 2, 4)             // Neridia has no ambient fliers: the crabs use the cap
        .density(6, 16)
        .roam(12)
        .swim(1.0f, 0.06f)
        .sounds(kit("vent_grazer.click", "minecraft:entity.silverfish.step", 0.4f, 1.6f), smallHurt(0.5f, 1.5f),
            smallDeath(0.5f, 1.5f), 300)
        .temperament(Species.Temperament.NEUTRAL)
        .build();

    // ================================================================== Aetheris

    /** Pearly gas-bladder jelly drifting around and under the islands, trailing lit tendrils. */
    public static final Species CLOUDBELL = Species.builder("cloudbell")
        .world("aetheris", Planets.AETHERIS_KEY, List.of(AETHERIS_SKYREACH, AETHERIS_CRYSTAL_DRIFTS))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.DRIFTER)
        .size(1.2f, 1.6f, 1.2f)
        .body(20, 0, 0.035, 3, 25)
        .spawns(MobCategory.CREATURE, 8, 1, 2)
        .density(3, 40)
        .band(2, 14, 3, 16)                                 // 2..14 under an island, or 3..16 over one
        .roam(40)
        .swim(0.12f, 0.05f)
        .sounds(kit("glider.whistle", "minecraft:entity.phantom.ambient", 0.5f, 0.55f), smallHurt(0.6f, 0.7f),
            largeDeath(0.7f, 1.3f), 500)
        .build();

    /** Crystal-winged flier that grazes the aether crystals in small flocks; chimes as it flies. */
    public static final Species SHARDWING = Species.builder("shardwing")
        .world("aetheris", Planets.AETHERIS_KEY, List.of(AETHERIS_SKYREACH, AETHERIS_CRYSTAL_DRIFTS))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.SCHOOLING, Trait.SKITTISH)
        .feeds(s -> s.is(HalcyonBlocks.AETHER_CRYSTAL_ORE), 16, 12, true)
        .size(0.6f, 0.4f, 0.5f)
        .body(5, 0, 0.13, 12, 45)
        .spawns(MobCategory.AMBIENT, 12, 3, 5)
        .density(10, 24)
        .band(0, 10, 1, 10)                                 // under an island, or 1..10 over one
        .roam(32)
        .swim(1.4f, 0.9f)
        .sounds(kit("crystal_chime.chime", "minecraft:block.amethyst_block.chime", 0.35f, 1.2f), smallHurt(0.45f, 1.5f),
            smallDeath(0.45f, 1.5f), 300)
        .signal(kit("crystal_chime.chime", "minecraft:block.amethyst_block.resonate", 0.45f, 1.6f), Sound.NONE)
        .build();

    // ================================================================== Vulkar

    /** Quick ember-seamed lizard basking at the lava's edge (never in it); darts away from anyone close. */
    public static final Species CINDER_SKINK = Species.builder("cinder_skink")
        .world("vulkar", Planets.VULKAR_KEY, List.of(VULKAR_BASALT_PLAINS, VULKAR_ASH_WASTES))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(HalcyonBlocks.VULKAR_BASALT) || s.is(HalcyonBlocks.VULKAR_ASH) || s.is(Blocks.OBSIDIAN)
            || s.is(Blocks.MAGMA_BLOCK))
        .traits(Trait.SKITTISH, Trait.HEAT_PROOF)
        .feeds(s -> s.getFluidState().is(FluidTags.LAVA), 6, 3, true)
        .size(0.7f, 0.35f, 0.5f)
        .body(8, 0, 0.26, 15, 0)
        .spawns(MobCategory.AMBIENT, 10, 1, 3)             // Vulkar has no fliers: the skinks use the ambient cap
        .density(6, 20)
        .roam(16)
        .swim(0.9f, 0.05f)
        .sounds(kit("lava_beast.rumble", "minecraft:block.lava.pop", 0.3f, 1.8f), smallHurt(0.5f, 1.2f),
            smallDeath(0.5f, 1.2f), 340)
        .build();

    /** Mole-like burrower of the ash wastes: surfaces in a spray of ash to sniff the air, then sinks back. */
    public static final Species ASH_DELVER = Species.builder("ash_delver")
        .world("vulkar", Planets.VULKAR_KEY, List.of(VULKAR_ASH_WASTES))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(HalcyonBlocks.VULKAR_ASH))
        .traits(Trait.HIDES, Trait.BURROWER, Trait.SKITTISH, Trait.HEAT_PROOF)
        .size(0.9f, 0.6f, 0.5f)
        .body(16, 0, 0.17, 8, 0)
        .spawns(MobCategory.AXOLOTLS, 8, 1, 2)             // its own small cap
        .density(3, 32)
        .roam(14)
        .swim(0.6f, 0.04f)
        .sounds(kit("lava_beast.rumble", "minecraft:entity.camel.ambient", 0.6f, 1.0f), smallHurt(0.6f, 0.7f),
            smallDeath(0.6f, 0.7f), 500)
        .signal(kit("lava_beast.rumble", "minecraft:block.sand.break", 0.7f, 0.8f), Sound.NONE)
        .build();

    public static final List<Species> ALL = List.of(MOSSBACK, SPORE_CRAWLER, PARASOL_GLIDER, GLOWMOTH, REEFDART, LANTERN_SLUG,
        DEEPWING, SEEP_CRAB, CLOUDBELL, SHARDWING, CINDER_SKINK, ASH_DELVER);

    private HalcyonSpecies() {}
}
