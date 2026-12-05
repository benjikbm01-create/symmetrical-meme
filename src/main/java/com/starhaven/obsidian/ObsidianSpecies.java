package com.starhaven.obsidian;

import com.starhaven.Starhaven;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.FlyingCreature;
import com.starhaven.creature.LandCreature;
import com.starhaven.creature.Species;
import com.starhaven.creature.Species.Habitat;
import com.starhaven.creature.Species.Medium;
import com.starhaven.creature.Species.Sound;
import com.starhaven.creature.Species.Trait;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * The Obsidian system's wildlife (Stage 6F): six original species on three harsh worlds, defined as data on the
 * shared creature architecture (docs/CREATURES.md). All harmless.
 * <ul>
 *   <li>Ferrus: Ore Grazer herds licking the metal lichen; Ferrowings that cling to the magnetite formations;</li>
 *   <li>Tempest: Storm Skimmer flocks riding the wind over the plains; Coil Snails that pull into their copper shells;</li>
 *   <li>Infernum: Slag Beetles warming themselves at the fissures; Ember Rays soaring in the fissures' thermals.</li>
 * </ul>
 * Block predicates are lambdas, so this class can load before the Obsidian blocks register.
 */
public final class ObsidianSpecies {

    private static ResourceKey<Biome> biome(String id) {
        return ResourceKey.create(Registries.BIOME, Starhaven.id(id));
    }

    public static final ResourceKey<Biome> FERRUS_RUST_DUNES = biome("ferrus_rust_dunes");
    public static final ResourceKey<Biome> FERRUS_IRON_MOUNTAINS = biome("ferrus_iron_mountains");
    public static final ResourceKey<Biome> FERRUS_DARK_PLAINS = biome("ferrus_dark_plains");
    public static final ResourceKey<Biome> TEMPEST_STORM_PLAINS = biome("tempest_storm_plains");
    public static final ResourceKey<Biome> TEMPEST_HIGHLANDS = biome("tempest_highlands");
    public static final ResourceKey<Biome> TEMPEST_VALLEYS = biome("tempest_valleys");
    public static final ResourceKey<Biome> INFERNUM_VOLCANIC_PEAKS = biome("infernum_volcanic_peaks");
    public static final ResourceKey<Biome> INFERNUM_FISSURE_FIELDS = biome("infernum_fissure_fields");
    public static final ResourceKey<Biome> INFERNUM_ASH_BASINS = biome("infernum_ash_basins");

    static Sound kit(String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + event, fallback, volume, pitch);
    }

    static Sound smallHurt(float v, float p) {
        return kit("small.hurt", "minecraft:entity.rabbit.hurt", v, p);
    }

    static Sound smallDeath(float v, float p) {
        return kit("small.death", "minecraft:entity.rabbit.death", v, p);
    }

    static Sound largeHurt(float v, float p) {
        return kit("large.hurt", "minecraft:entity.cow.hurt", v, p);
    }

    static Sound largeDeath(float v, float p) {
        return kit("large.death", "minecraft:entity.cow.death", v, p);
    }

    static boolean ferrusGround(BlockState s) {
        return s.is(ObsidianBlocks.RUST_SAND) || s.is(ObsidianBlocks.FERRUS_ROCK) || s.is(ObsidianBlocks.IRONSTONE)
            || s.is(ObsidianBlocks.METAL_LICHEN);
    }

    static boolean infernumGround(BlockState s) {
        return s.is(ObsidianBlocks.INFERNUM_BASALT) || s.is(ObsidianBlocks.PYROCLAST) || s.is(Blocks.OBSIDIAN);
    }

    // ================================================================== Ferrus

    /** Squat armoured herd grazer that licks the metal lichen off the rock; keeps together behind a leader. */
    public static final Species ORE_GRAZER = Species.builder("ore_grazer")
        .world("ferrus", ObsidianPlanets.FERRUS_KEY, List.of(FERRUS_DARK_PLAINS, FERRUS_RUST_DUNES, FERRUS_IRON_MOUNTAINS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(ObsidianSpecies::ferrusGround)
        .traits(Trait.SCHOOLING)
        .feeds(s -> s.is(ObsidianBlocks.METAL_LICHEN), 10, 3, true)
        .size(1.2f, 1.0f, 0.8f)
        .body(26, 4, 0.16, 8, 0)
        .spawns(MobCategory.CREATURE, 8, 2, 3)
        .density(6, 32)
        .roam(28)
        .swim(0.45f, 0.03f)
        .sounds(kit("herd_beast.grunt", "minecraft:entity.cow.ambient", 0.8f, 0.7f), largeHurt(0.8f, 0.8f),
            largeDeath(0.8f, 0.8f), 460)
        .temperament(Species.Temperament.NEUTRAL)
        .build();

    /** Iron-fringed flier that clings to the magnetite formations and flits between them. */
    public static final Species FERROWING = Species.builder("ferrowing")
        .world("ferrus", ObsidianPlanets.FERRUS_KEY, List.of(FERRUS_DARK_PLAINS, FERRUS_IRON_MOUNTAINS, FERRUS_RUST_DUNES))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.PERCHER, Trait.SKITTISH)
        .perch(s -> s.is(ObsidianBlocks.MAGNETITE), false)
        .feeds(s -> s.is(ObsidianBlocks.MAGNETITE), 12, 12, true)
        .size(0.55f, 0.35f, 0.45f)
        .body(5, 0, 0.12, 12, 45)
        .spawns(MobCategory.AMBIENT, 10, 2, 3)
        .density(8, 24)
        .band(0, 0, 1, 12)                                  // 1..12 blocks over the ground
        .roam(26)
        .swim(1.3f, 0.6f)
        .sounds(kit("crystal_chime.chime", "minecraft:block.chain.hit", 0.3f, 0.7f), smallHurt(0.45f, 1.3f),
            smallDeath(0.45f, 1.3f), 380)
        .build();

    // ================================================================== Tempest

    /** Kite-shaped glider of the storm plains; rides the wind in loose flocks, veins glowing with static. */
    public static final Species STORM_SKIMMER = Species.builder("storm_skimmer")
        .world("tempest", ObsidianPlanets.TEMPEST_KEY, List.of(TEMPEST_STORM_PLAINS, TEMPEST_HIGHLANDS))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.SCHOOLING, Trait.GLIDER, Trait.SKITTISH)
        .feeds(s -> s.is(ObsidianBlocks.STORM_GRASS) || s.is(ObsidianBlocks.STATIC_BLOOM), 12, 14, false)
        .size(0.9f, 0.3f, 0.7f)
        .body(6, 0, 0.14, 9, 30)
        .spawns(MobCategory.AMBIENT, 10, 3, 5)
        .density(10, 32)
        .band(0, 0, 3, 16)                                  // 3..16 blocks over the ground
        .roam(40)
        .swim(0.7f, 0.25f)
        .sounds(kit("glider.whistle", "minecraft:entity.phantom.flap", 0.35f, 1.5f), smallHurt(0.45f, 1.2f),
            smallDeath(0.45f, 1.2f), 340)
        .build();

    /** Large snail with a coiled copper-green shell; pulls into it when someone comes close. Grazes storm grass. */
    public static final Species COIL_SNAIL = Species.builder("coil_snail")
        .world("tempest", ObsidianPlanets.TEMPEST_KEY, List.of(TEMPEST_VALLEYS, TEMPEST_STORM_PLAINS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(ObsidianBlocks.TEMPEST_TURF) || s.is(ObsidianBlocks.TEMPEST_STONE))
        .traits(Trait.HIDES)
        .feeds(s -> s.is(ObsidianBlocks.STORM_GRASS) || s.is(ObsidianBlocks.ION_REED), 8, 3, true)
        .size(0.8f, 0.8f, 0.6f)
        .body(14, 0, 0.06, 5, 0)
        .spawns(MobCategory.AXOLOTLS, 10, 1, 2)            // its own small cap (no axolotls on Tempest)
        .density(4, 24)
        .roam(12)
        .swim(0.35f, 0.03f)
        .sounds(kit("vent_grazer.click", "minecraft:block.copper.step", 0.4f, 0.6f), smallHurt(0.5f, 0.8f),
            smallDeath(0.5f, 0.8f), 500)
        .build();

    // ================================================================== Infernum

    /** Black volcanic-glass beetle warming itself at the fissures; heat-proof, skittish. */
    public static final Species SLAG_BEETLE = Species.builder("slag_beetle")
        .world("infernum", ObsidianPlanets.INFERNUM_KEY, List.of(INFERNUM_FISSURE_FIELDS, INFERNUM_ASH_BASINS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(ObsidianSpecies::infernumGround)
        .traits(Trait.TERRITORIAL, Trait.HEAT_PROOF)
        .feeds(s -> s.is(ObsidianBlocks.MAGMA_FISSURE), 8, 3, true)
        .size(0.8f, 0.5f, 0.5f)
        .body(12, 2, 0.2, 12, 0)
        .spawns(MobCategory.AXOLOTLS, 10, 1, 3)            // its own small cap
        .density(6, 20)
        .roam(16)
        .swim(0.9f, 0.05f)
        .sounds(kit("lava_beast.rumble", "minecraft:block.basalt.step", 0.3f, 1.6f), smallHurt(0.5f, 1.0f),
            smallDeath(0.5f, 1.0f), 360)
        .temperament(Species.Temperament.TERRITORIAL)
        .burns(2)
        .build();

    /** Ray-shaped flier soaring in the hot updrafts over the fissures, wings glowing like embers. */
    public static final Species EMBER_RAY = Species.builder("ember_ray")
        .world("infernum", ObsidianPlanets.INFERNUM_KEY, List.of(INFERNUM_FISSURE_FIELDS, INFERNUM_VOLCANIC_PEAKS, INFERNUM_ASH_BASINS))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.DRIFTER, Trait.HEAT_PROOF)
        .feeds(s -> s.is(ObsidianBlocks.MAGMA_FISSURE), 16, 20, true)
        .size(1.4f, 0.4f, 1.1f)
        .body(14, 2, 0.05, 4, 20)
        .spawns(MobCategory.AMBIENT, 8, 1, 2)
        .density(4, 40)
        .band(0, 0, 3, 18)                                  // 3..18 blocks over the ground
        .roam(36)
        .swim(0.18f, 0.06f)
        .sounds(kit("glider.whistle", "minecraft:entity.blaze.burn", 0.35f, 0.6f), smallHurt(0.6f, 0.7f),
            largeDeath(0.6f, 1.2f), 520)
        .temperament(Species.Temperament.NEUTRAL)
        .burns(3)
        .build();

    public static final List<Species> ALL = List.of(ORE_GRAZER, FERROWING, STORM_SKIMMER, COIL_SNAIL, SLAG_BEETLE, EMBER_RAY);

    // ------------------------------------------------------------------ entity types (registered from ObsidianContent)

    public static EntityType<LandCreature> ORE_GRAZER_TYPE;
    public static EntityType<FlyingCreature> FERROWING_TYPE;
    public static EntityType<FlyingCreature> STORM_SKIMMER_TYPE;
    public static EntityType<LandCreature> COIL_SNAIL_TYPE;
    public static EntityType<LandCreature> SLAG_BEETLE_TYPE;
    public static EntityType<FlyingCreature> EMBER_RAY_TYPE;

    private static boolean registered;

    /** Registers the six entity types (before {@code CreatureSpawning.init} adds the spawners). */
    static void register() {
        if (registered) return;
        registered = true;
        ORE_GRAZER_TYPE = Creatures.registerLand(ORE_GRAZER);
        FERROWING_TYPE = Creatures.registerFlying(FERROWING);
        STORM_SKIMMER_TYPE = Creatures.registerFlying(STORM_SKIMMER);
        COIL_SNAIL_TYPE = Creatures.registerLand(COIL_SNAIL);
        SLAG_BEETLE_TYPE = Creatures.registerLand(SLAG_BEETLE);
        EMBER_RAY_TYPE = Creatures.registerFlying(EMBER_RAY);
    }

    private ObsidianSpecies() {}
}
