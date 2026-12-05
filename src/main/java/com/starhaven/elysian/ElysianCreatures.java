package com.starhaven.elysian;

import com.starhaven.Starhaven;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.Species;
import com.starhaven.creature.Species.Habitat;
import com.starhaven.creature.Species.Medium;
import com.starhaven.creature.Species.Sound;
import com.starhaven.creature.Species.Trait;
import com.starhaven.world.Planets;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Elysian system's wildlife (Stage 6E): ten original species on three worlds, defined as data on the shared
 * creature architecture (see docs/CREATURES.md and docs/STAGE6_ELYSIAN.md).
 *
 * <ul>
 *   <li>Zephyria (floating landmasses): Windrays sailing between the levels, Puffkin flocks bobbing among the cloud
 *       banks and flowers, Plumehorn herds on the high meadows;</li>
 *   <li>Aurora (glowing forests): Shimmerhorn herds, curious Glimmerkits that come to look at a lamp, Nightwisps
 *       gliding from fern to fern after dark, and the rare territorial Thornmaw, which rattles a warning first;</li>
 *   <li>Pelagia (tropical ocean): Pearlbacks grazing the lagoons, Sunskipper shoals over the reefs, Shore Striders
 *       wading at the water's edge.</li>
 * </ul>
 *
 * Every one is harmless except the Thornmaw's single, announced nip. Block predicates are lambdas, so this class can
 * load before the Elysian blocks are used. Entity types are registered by {@link #init()} (before natural spawning
 * is wired by {@code CreatureSpawning.init()}).
 */
public final class ElysianCreatures {

    private static ResourceKey<Biome> biome(String id) {
        return ResourceKey.create(Registries.BIOME, Starhaven.id(id));
    }

    public static final ResourceKey<Biome> ZEPHYRIA_HIGHMEADOWS = biome("zephyria_highmeadows");
    public static final ResourceKey<Biome> ZEPHYRIA_CASCADE_VALES = biome("zephyria_cascade_vales");
    public static final ResourceKey<Biome> ZEPHYRIA_CLOUDVEIL = biome("zephyria_cloudveil");
    public static final ResourceKey<Biome> AURORA_GLOWWOOD = biome("aurora_glowwood");
    public static final ResourceKey<Biome> AURORA_PRISM_MEADOWS = biome("aurora_prism_meadows");
    public static final ResourceKey<Biome> AURORA_MISTVALES = biome("aurora_mistvales");
    public static final ResourceKey<Biome> PELAGIA_ISLES = biome("pelagia_isles");
    public static final ResourceKey<Biome> PELAGIA_SHALLOWS = biome("pelagia_shallows");
    public static final ResourceKey<Biome> PELAGIA_DEEP = biome("pelagia_deep");

    private static final List<ResourceKey<Biome>> ZEPHYRIA = List.of(ZEPHYRIA_HIGHMEADOWS, ZEPHYRIA_CASCADE_VALES, ZEPHYRIA_CLOUDVEIL);

    private static Sound kit(String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + event, fallback, volume, pitch);
    }

    private static Sound own(String species, String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + species + "." + event, fallback, volume, pitch);
    }

    private static Sound smallHurt(float v, float p) {
        return kit("small.hurt", "minecraft:entity.rabbit.hurt", v, p);
    }

    private static Sound smallDeath(float v, float p) {
        return kit("small.death", "minecraft:entity.rabbit.death", v, p);
    }

    private static Sound largeHurt(float v, float p) {
        return kit("large.hurt", "minecraft:entity.cow.hurt", v, p);
    }

    private static Sound largeDeath(float v, float p) {
        return kit("large.death", "minecraft:entity.cow.death", v, p);
    }

    private static boolean zephyrGround(BlockState s) {
        return s.is(ElysianBlocks.ZEPHYR_TURF) || s.is(ElysianBlocks.ZEPHYR_SOIL);
    }

    private static boolean auroraGround(BlockState s) {
        return s.is(ElysianBlocks.AURORA_TURF) || s.is(ElysianBlocks.AURORA_SOIL);
    }

    // ================================================================== Zephyria

    /** A great sky manta that sails between the levels on the updrafts, under the landmasses and over the valleys. */
    public static final Species WINDRAY = Species.builder("windray")
        .world("zephyria", Planets.ZEPHYRIA_KEY, ZEPHYRIA)
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.GLIDER, Trait.CURIOUS)
        .size(2.2f, 0.7f, 1.8f)
        .body(24, 0, 0.06, 3, 20)
        .spawns(MobCategory.CREATURE, 5, 1, 2)
        .density(2, 64)
        .band(4, 30, 8, 40)                                 // 4..30 under a landmass, or 8..40 over the ground
        .roam(64)
        .swim(0.18f, 0.06f)
        .sounds(kit("glider.whistle", "minecraft:entity.phantom.ambient", 0.7f, 0.5f), largeHurt(0.8f, 1.2f),
            largeDeath(0.8f, 1.2f), 600)
        .build();

    /** Fist-sized floating gas-sac animals that bob in flocks over the flowers and among the cloud banks. */
    public static final Species PUFFKIN = Species.builder("puffkin")
        .world("zephyria", Planets.ZEPHYRIA_KEY, ZEPHYRIA)
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.SCHOOLING, Trait.DRIFTER, Trait.SKITTISH)
        .feeds(s -> s.is(ElysianBlocks.SKYBLOSSOM) || s.is(ElysianBlocks.GOSSAMER_PUFF) || s.is(ElysianBlocks.ZEPHYR_CLOUD), 10, 6, true)
        .size(0.5f, 0.5f, 0.4f)
        .body(3, 0, 0.05, 6, 30)
        .spawns(MobCategory.AMBIENT, 12, 3, 5)
        .density(10, 24)
        .band(0, 8, 1, 12)
        .roam(32)
        .swim(0.6f, 0.15f)
        .sounds(kit("forest_critter.chirp", "minecraft:entity.allay.ambient_without_item", 0.35f, 1.8f), smallHurt(0.4f, 1.8f),
            smallDeath(0.4f, 1.8f), 300)
        .signal(kit("forest_critter.chirp", "minecraft:entity.allay.ambient_without_item", 0.4f, 2.0f), Sound.NONE)
        .build();

    /** Nimble ringed-horn grazer of the high meadows; small herds crop the zephyr grass right to the rim. */
    public static final Species PLUMEHORN = Species.builder("plumehorn")
        .world("zephyria", Planets.ZEPHYRIA_KEY, List.of(ZEPHYRIA_HIGHMEADOWS, ZEPHYRIA_CASCADE_VALES))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(ElysianCreatures::zephyrGround)
        .traits(Trait.SCHOOLING, Trait.SKITTISH)
        .feeds(s -> s.is(ElysianBlocks.ZEPHYR_GRASS) || s.is(ElysianBlocks.SKYBLOSSOM), 8, 3, false)
        .size(0.9f, 1.2f, 0.7f)
        .body(14, 2, 0.24, 12, 0)
        .spawns(MobCategory.CREATURE, 10, 2, 4)
        .density(6, 32)
        .roam(28)
        .swim(0.6f, 0.04f)
        .sounds(kit("herd_beast.grunt", "minecraft:entity.goat.ambient", 0.6f, 1.4f), largeHurt(0.6f, 1.5f),
            largeDeath(0.6f, 1.5f), 400)
        .temperament(Species.Temperament.NEUTRAL)
        .build();

    // ================================================================== Aurora

    private static final List<ResourceKey<Biome>> AURORA = List.of(AURORA_GLOWWOOD, AURORA_PRISM_MEADOWS, AURORA_MISTVALES);

    /** Tall, gentle herd grazer with glowing antler-fronds; herds drift across the meadows and down to the rivers. */
    public static final Species SHIMMERHORN = Species.builder("shimmerhorn")
        .world("aurora", Planets.AURORA_KEY, List.of(AURORA_PRISM_MEADOWS, AURORA_MISTVALES))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(ElysianCreatures::auroraGround)
        .traits(Trait.SCHOOLING)
        .feeds(s -> s.is(ElysianBlocks.PRISM_GRASS) || s.is(ElysianBlocks.AURORA_TURF), 6, 2, false)
        .size(1.2f, 1.9f, 1.0f)
        .body(28, 3, 0.2, 9, 0)
        .spawns(MobCategory.CREATURE, 10, 2, 4)
        .density(6, 40)
        .roam(36)
        .swim(0.5f, 0.03f)
        .sounds(kit("herd_beast.grunt", "minecraft:entity.camel.ambient", 0.8f, 0.8f), largeHurt(0.8f, 0.9f),
            largeDeath(0.8f, 0.9f), 460)
        .temperament(Species.Temperament.NEUTRAL)
        .build();

    /** Small, bright-eyed and curious: it comes to sit and look at anyone carrying a light, and scampers off if chased. */
    public static final Species GLIMMERKIT = Species.builder("glimmerkit")
        .world("aurora", Planets.AURORA_KEY, List.of(AURORA_GLOWWOOD, AURORA_PRISM_MEADOWS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(ElysianCreatures::auroraGround)
        .traits(Trait.LIGHT_ATTRACTED)
        .feeds(s -> s.is(ElysianBlocks.LUMEN_FERN) || s.is(ElysianBlocks.AURORA_LILY), 8, 3, false)
        .size(0.45f, 0.45f, 0.35f)
        .body(6, 0, 0.27, 16, 0)
        .spawns(MobCategory.AXOLOTLS, 10, 1, 3)            // its own small cap (no axolotls on Aurora)
        .density(5, 24)
        .roam(20)
        .swim(1.0f, 0.06f)
        .sounds(kit("forest_critter.chirp", "minecraft:entity.fox.ambient", 0.4f, 1.6f), smallHurt(0.5f, 1.6f),
            smallDeath(0.5f, 1.6f), 320)
        .build();

    /** A night glider: veil-winged, glowing, it sails from fern to fern after dark and roosts in the canopy by day. */
    public static final Species NIGHTWISP = Species.builder("nightwisp")
        .world("aurora", Planets.AURORA_KEY, AURORA)
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.NOCTURNAL, Trait.GLIDER)
        .perch(s -> s.is(ElysianBlocks.GLOWWOOD_LEAVES) || s.is(ElysianBlocks.DUSKBLOOM_LEAVES), true)
        .feeds(s -> s.is(ElysianBlocks.LUMEN_FERN) || s.is(ElysianBlocks.AURORA_LILY), 10, 6, true)
        .size(0.7f, 0.35f, 0.6f)
        .body(5, 0, 0.1, 10, 35)
        .spawns(MobCategory.AMBIENT, 12, 2, 4)
        .density(10, 24)
        .band(0, 8, 1, 10)
        .roam(28)
        .swim(0.5f, 0.12f)
        .sounds(kit("glider.whistle", "minecraft:entity.allay.ambient_without_item", 0.3f, 1.6f), smallHurt(0.35f, 1.7f),
            smallDeath(0.35f, 1.7f), 500)
        .build();

    /**
     * Aurora's one predator: a low, quilled stalker of the forest edges and vales. It keeps a territory; come close and
     * it raises and rattles its glowing quills (and you are told); stay, and it lunges once (1 heart), then backs off.
     */
    public static final Species THORNMAW = Species.builder("thornmaw")
        .world("aurora", Planets.AURORA_KEY, List.of(AURORA_GLOWWOOD, AURORA_MISTVALES))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(ElysianCreatures::auroraGround)
        .traits(Trait.TERRITORIAL)
        .size(1.1f, 1.0f, 0.9f)
        .body(30, 2, 0.23, 10, 0)
        .spawns(MobCategory.CREATURE, 3, 1, 1)
        .density(1, 64)
        .roam(16)
        .swim(0.6f, 0.04f)
        .sounds(kit("predator.growl", "minecraft:entity.wolf.growl", 0.6f, 0.8f), largeHurt(0.8f, 1.1f),
            largeDeath(0.8f, 1.1f), 500)
        .signal(kit("predator.hiss", "minecraft:entity.cat.hiss", 0.7f, 0.8f), own("thornmaw", "bite", "minecraft:entity.fox.bite", 0.9f, 0.7f))
        .build();

    // ================================================================== Pelagia

    private static boolean reef(BlockState s) {
        return s.is(ElysianBlocks.SUNREEF_CORAL) || s.is(ElysianBlocks.TIDEBLOOM) || s.is(ElysianBlocks.BRIGHTKELP)
            || s.is(ElysianBlocks.SEAGRAPE_CROP) || s.is(Blocks.SEAGRASS);
    }

    /** A gentle shell-backed grazer of the lagoons and reef flats: cropping seagrape and seagrass, unhurried, curious. */
    public static final Species PEARLBACK = Species.builder("pearlback")
        .world("pelagia", Planets.PELAGIA_KEY, List.of(PELAGIA_SHALLOWS, PELAGIA_ISLES))
        .habitat(Medium.WATER, Habitat.OPEN_WATER)
        .traits(Trait.CURIOUS)
        .feeds(ElysianCreatures::reef, 8, 6, true)
        .size(1.0f, 0.5f, 0.8f)
        .body(20, 0, 0.05, 4, 25)
        .spawns(MobCategory.WATER_CREATURE, 6, 1, 2)
        .density(3, 32)
        .band(1, 12, 0, 8)
        .swim(0.3f, 0.08f)
        .sounds(kit("vent_grazer.click", "minecraft:entity.turtle.ambient_land", 0.4f, 0.8f), largeHurt(0.6f, 1.3f),
            largeDeath(0.6f, 1.3f), 480)
        .build();

    /** Shoaling surface fish of the sunlit reefs: quick, silver-gold, scattering in flashes. */
    public static final Species SUNSKIPPER = Species.builder("sunskipper")
        .world("pelagia", Planets.PELAGIA_KEY, List.of(PELAGIA_SHALLOWS, PELAGIA_ISLES))
        .habitat(Medium.WATER, Habitat.OPEN_WATER)
        .traits(Trait.SCHOOLING, Trait.SKITTISH)
        .feeds(ElysianCreatures::reef, 8, 8, true)
        .size(0.4f, 0.3f, 0.35f)
        .body(3, 0, 0.11, 15, 45)
        .spawns(MobCategory.WATER_AMBIENT, 25, 4, 8)
        .density(16, 16)
        .band(1, 8, 1, 14)
        .swim(1.0f, 0.3f)
        .sounds(kit("small_fish.bubbles", "minecraft:entity.fish.swim", 0.3f, 1.3f), smallHurt(0.45f, 1.6f),
            smallDeath(0.45f, 1.6f), 420)
        .signal(kit("small_fish.chirp", "minecraft:entity.fish.swim", 0.3f, 1.5f), Sound.NONE)
        .build();

    /** A stilt-legged wader of the beaches: picks along the water's edge, steps away from anyone who comes close. */
    public static final Species SHORE_STRIDER = Species.builder("shore_strider")
        .world("pelagia", Planets.PELAGIA_KEY, List.of(PELAGIA_ISLES, PELAGIA_SHALLOWS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(ElysianBlocks.PELAGIA_SAND) || s.is(ElysianBlocks.PELAGIA_SOIL))
        .traits(Trait.SKITTISH, Trait.AMPHIBIOUS)
        .feeds(s -> s.getFluidState().is(FluidTags.WATER), 5, 2, true)
        .size(0.6f, 1.3f, 0.6f)
        .body(8, 0, 0.25, 14, 0)
        .spawns(MobCategory.AMBIENT, 10, 1, 3)             // Pelagia has no fliers: the striders use the cap
        .density(6, 24)
        .roam(16)
        .swim(1.0f, 0.05f)
        .sounds(kit("forest_critter.chirp", "minecraft:entity.parrot.ambient", 0.45f, 1.2f), smallHurt(0.5f, 1.3f),
            smallDeath(0.5f, 1.3f), 360)
        .build();

    public static final List<Species> ALL = List.of(WINDRAY, PUFFKIN, PLUMEHORN, SHIMMERHORN, GLIMMERKIT, NIGHTWISP, THORNMAW,
        PEARLBACK, SUNSKIPPER, SHORE_STRIDER);

    /** The registered entity types (by species), filled by {@link #init()}. */
    public static final Map<Species, EntityType<? extends Mob>> TYPES = new LinkedHashMap<>();

    private ElysianCreatures() {}

    public static void init() {
        for (Species sp : ALL) {
            EntityType<? extends Mob> type = switch (sp.medium()) {
                case WATER -> Creatures.register(sp);
                case LAND -> Creatures.registerLand(sp);
                case AIR -> Creatures.registerFlying(sp);
            };
            TYPES.put(sp, type);
        }
    }
}
