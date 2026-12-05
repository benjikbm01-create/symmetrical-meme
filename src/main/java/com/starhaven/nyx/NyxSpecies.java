package com.starhaven.nyx;

import com.starhaven.Starhaven;
import com.starhaven.creature.Species;
import com.starhaven.creature.Species.Habitat;
import com.starhaven.creature.Species.Medium;
import com.starhaven.creature.Species.Sound;
import com.starhaven.creature.Species.Trait;
import com.starhaven.world.Planets;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

/**
 * The Nyx system's wildlife (Stage 6G): seven original species on the shared creature architecture (see
 * docs/CREATURES.md and docs/STAGE6_NYX.md).
 * <ul>
 *   <li>Noctis: Lumenfly swarms over the ferns, Duskhorn herds that graze only at night and shy from lamps, the
 *       Gloomstalker (the one that warns: it flares its frill and rattles, and nips only someone who stays close in the
 *       dark), and the rare Nocturne drifting over the luminous lakes;</li>
 *   <li>Glacius: Rimeback herds on the snowfields, Icewisps around the cryo crystals and the warm vents;</li>
 *   <li>Umbra: the Voidskate, gliding on the currents of the gravity wells.</li>
 * </ul>
 * Block predicates are lambdas, so this class can load before the Nyx blocks register.
 */
public final class NyxSpecies {

    private static ResourceKey<Biome> biome(String id) {
        return ResourceKey.create(Registries.BIOME, Starhaven.id(id));
    }

    public static final ResourceKey<Biome> NOCTIS_GLOOMWOOD = biome("noctis_gloomwood");
    public static final ResourceKey<Biome> NOCTIS_LUMEN_VALLEY = biome("noctis_lumen_valley");
    public static final ResourceKey<Biome> NOCTIS_FUNGAL_REACH = biome("noctis_fungal_reach");
    public static final ResourceKey<Biome> GLACIUS_FROZEN_PLAINS = biome("glacius_frozen_plains");
    public static final ResourceKey<Biome> GLACIUS_ICE_PEAKS = biome("glacius_ice_peaks");
    public static final ResourceKey<Biome> GLACIUS_GEOTHERMAL_VALE = biome("glacius_geothermal_vale");
    public static final ResourceKey<Biome> UMBRA_SHADOW_PLAINS = biome("umbra_shadow_plains");
    public static final ResourceKey<Biome> UMBRA_RIFT_VALLEYS = biome("umbra_rift_valleys");
    public static final ResourceKey<Biome> UMBRA_DRIFT_FIELDS = biome("umbra_drift_fields");

    private static final List<ResourceKey<Biome>> NOCTIS = List.of(NOCTIS_GLOOMWOOD, NOCTIS_LUMEN_VALLEY, NOCTIS_FUNGAL_REACH);

    private NyxSpecies() {}

    /** A sound from the shared creature kit ({@code starhaven:creature.<event>}), with a vanilla fallback. */
    private static Sound kit(String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + event, fallback, volume, pitch);
    }

    private static Sound own(String species, String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + species + "." + event, fallback, volume, pitch);
    }

    // ================================================================== Noctis

    /** Glowing insect analogue: drifting swarms that circle the duskferns and gather at lamps. */
    public static final Species LUMENFLY = Species.builder("lumenfly")
        .world("noctis", Planets.NOCTIS_KEY, NOCTIS)
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.SCHOOLING, Trait.LIGHT_ATTRACTED)
        .feeds(s -> s.is(NyxBlocks.DUSKFERN) || s.is(NyxBlocks.SHADEBLOOM), 8, 4, true)
        .perch(s -> s.is(NyxBlocks.DUSKFERN), false)
        .size(0.35f, 0.3f, 0.3f)
        .body(3, 0, 0.11, 14, 40)
        .spawns(MobCategory.AMBIENT, 12, 3, 6)
        .density(12, 20)
        .band(0, 0, 1, 7)
        .roam(20)
        .swim(0.9f, 0.25f)
        .sounds(kit("forest_critter.chirp", "minecraft:entity.bee.loop", 0.2f, 1.8f),
            kit("small.hurt", "minecraft:entity.bee.hurt", 0.4f, 1.6f), kit("small.death", "minecraft:entity.bee.death", 0.4f, 1.6f), 300)
        .build();

    /** Long-legged nocturnal grazer: comes out at night in small herds, crops the moss, backs away from bright lamps. */
    public static final Species DUSKHORN = Species.builder("duskhorn")
        .world("noctis", Planets.NOCTIS_KEY, List.of(NOCTIS_GLOOMWOOD, NOCTIS_LUMEN_VALLEY))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(NyxBlocks.NOCTIS_MOSS) || s.is(NyxBlocks.NOCTIS_SOIL))
        .traits(Trait.SCHOOLING, Trait.NOCTURNAL, Trait.LIGHT_REPELLED)
        .feeds(s -> s.is(NyxBlocks.NOCTIS_MOSS), 6, 2, false)
        .size(0.9f, 1.6f, 0.8f)
        .body(18, 2, 0.22, 10, 0)
        .spawns(MobCategory.CREATURE, 10, 2, 4)
        .density(6, 32)
        .roam(32)
        .swim(0.55f, 0.03f)
        .sounds(kit("herd_beast.grunt", "minecraft:entity.camel.ambient", 0.6f, 1.3f),
            kit("large.hurt", "minecraft:entity.camel.hurt", 0.7f, 1.2f), kit("large.death", "minecraft:entity.camel.death", 0.7f, 1.2f), 400)
        .temperament(Species.Temperament.NEUTRAL)
        .build();

    /**
     * The dark's hunter (Stage 7F: hostile; it was territorial): a low six-legged stalker of the forest floor. It goes for
     * anyone on foot it sees within 10 blocks in the dark, frill raised and rattling, and bites (3 damage) — but it is
     * light-shy: a lamp in hand or a helmet lamp keeps it away entirely and ends a chase at once. It never chases beyond
     * its range (home + 26 blocks) or for more than 15 s, and there are none on Peaceful.
     */
    public static final Species GLOOMSTALKER = Species.builder("gloomstalker")
        .world("noctis", Planets.NOCTIS_KEY, List.of(NOCTIS_GLOOMWOOD, NOCTIS_FUNGAL_REACH))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(NyxBlocks.NOCTIS_MOSS) || s.is(NyxBlocks.NOCTIS_SOIL) || s.is(NyxBlocks.NOCTIS_STONE))
        .traits(Trait.LIGHT_REPELLED)
        .feedsOn("duskhorn calves' fallen moss-ticks")
        .size(1.0f, 0.9f, 0.7f)
        .body(22, 3, 0.24, 12, 0)
        .spawns(MobCategory.MONSTER, 6, 1, 1)                  // Stage 7F: hostile (none on Peaceful)
        .density(1, 64)
        .roam(16)
        .swim(0.7f, 0.04f)
        .sounds(kit("predator.growl", "minecraft:entity.ravager.ambient", 0.5f, 1.6f),
            kit("large.hurt", "minecraft:entity.ravager.hurt", 0.6f, 1.5f), kit("large.death", "minecraft:entity.ravager.death", 0.6f, 1.5f), 500)
        .signal(own("gloomstalker", "rattle", "minecraft:entity.silverfish.ambient", 0.9f, 0.6f),
            kit("predator.bite", "minecraft:entity.fox.bite", 0.8f, 0.7f))
        .temperament(Species.Temperament.HOSTILE)
        .aggro(10)
        .build();

    /** The rare giant: a translucent drifting organism the size of a house that grazes the light over the lakes. */
    public static final Species NOCTURNE = Species.builder("nocturne")
        .world("noctis", Planets.NOCTIS_KEY, List.of(NOCTIS_LUMEN_VALLEY))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.DRIFTER, Trait.CURIOUS, Trait.RARE)
        .feeds(s -> s.is(NyxBlocks.STARWORT), 16, 30, true)
        .size(2.6f, 2.4f, 3.0f)
        .body(80, 0, 0.035, 2.0f, 15)
        .spawns(MobCategory.UNDERGROUND_WATER_CREATURE, 3, 1, 1)
        .density(1, 128)
        .band(0, 0, 5, 26)
        .rarity(8)
        .roam(48)
        .swim(0.06f, 0.03f)
        .sounds(kit("leviathan.call", "minecraft:entity.allay.ambient_without_item", 1.4f, 0.5f),
            kit("large.hurt", "minecraft:entity.allay.hurt", 1.0f, 0.5f), kit("large.death", "minecraft:entity.allay.death", 1.0f, 0.5f), 900)
        .build();

    // ================================================================== Glacius

    /** Shaggy four-legged herd grazer of the snowfields: crystal spines along its back, scrapes the snow for lichen. */
    public static final Species RIMEBACK = Species.builder("rimeback")
        .world("glacius", Planets.GLACIUS_KEY, List.of(GLACIUS_FROZEN_PLAINS, GLACIUS_ICE_PEAKS, GLACIUS_GEOTHERMAL_VALE))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(s -> s.is(NyxBlocks.RIME_SNOW) || s.is(NyxBlocks.GLACIAL_ICE) || s.is(NyxBlocks.GEOTHERMAL_ROCK))
        .traits(Trait.SCHOOLING)
        .feeds(s -> s.is(NyxBlocks.RIME_LICHEN) || s.is(NyxBlocks.FROSTBLOOM) || s.is(NyxBlocks.THERMAL_MOSS), 8, 2, false)
        .size(1.3f, 1.4f, 0.9f)
        .body(26, 3, 0.19, 9, 0)
        .spawns(MobCategory.CREATURE, 10, 2, 4)
        .density(6, 32)
        .roam(32)
        .swim(0.45f, 0.03f)
        .sounds(kit("herd_beast.grunt", "minecraft:entity.goat.ambient", 0.7f, 0.7f),
            kit("large.hurt", "minecraft:entity.goat.hurt", 0.8f, 0.7f), kit("large.death", "minecraft:entity.goat.death", 0.8f, 0.7f), 420)
        .temperament(Species.Temperament.NEUTRAL)
        .build();

    /** Small glowing ice-blue flier that dances around cryo crystals and the warm vents; drawn to lamps. */
    public static final Species ICEWISP = Species.builder("icewisp")
        .world("glacius", Planets.GLACIUS_KEY, List.of(GLACIUS_FROZEN_PLAINS, GLACIUS_ICE_PEAKS, GLACIUS_GEOTHERMAL_VALE))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.SCHOOLING, Trait.LIGHT_ATTRACTED)
        .feeds(s -> s.is(NyxBlocks.RIME_CRYSTAL) || s.is(NyxBlocks.THERMAL_MOSS) || s.is(NyxBlocks.FROSTBLOOM), 10, 6, true)
        .size(0.4f, 0.4f, 0.3f)
        .body(4, 0, 0.12, 12, 40)
        .spawns(MobCategory.AMBIENT, 10, 2, 4)
        .density(8, 24)
        .band(0, 6, 1, 9)
        .roam(24)
        .swim(0.8f, 0.2f)
        .sounds(kit("forest_critter.chirp", "minecraft:block.amethyst_block.chime", 0.3f, 1.6f),
            kit("small.hurt", "minecraft:entity.allay.hurt", 0.4f, 1.8f), kit("small.death", "minecraft:entity.allay.death", 0.4f, 1.8f), 320)
        .build();

    // ================================================================== Umbra

    /** Dark diamond-shaped glider with glowing violet wing seams; rides the gravity wells' currents, rests under the
     *  floating rocks. */
    public static final Species VOIDSKATE = Species.builder("voidskate")
        .world("umbra", Planets.UMBRA_KEY, List.of(UMBRA_DRIFT_FIELDS, UMBRA_RIFT_VALLEYS, UMBRA_SHADOW_PLAINS))
        .habitat(Medium.AIR, Habitat.AIRSPACE)
        .traits(Trait.GLIDER, Trait.SKITTISH)
        .feeds(s -> s.is(NyxBlocks.GRAVITON_CRYSTAL) || s.is(NyxBlocks.GRAVITY_WELL_CORE), 14, 16, true)
        .size(1.2f, 0.4f, 0.8f)
        .body(10, 0, 0.13, 6, 30)
        .spawns(MobCategory.AMBIENT, 8, 1, 3)
        .density(5, 32)
        .band(0, 12, 2, 18)
        .roam(40)
        .swim(0.3f, 0.08f)
        .sounds(kit("glider.whistle", "minecraft:entity.phantom.ambient", 0.35f, 1.5f),
            kit("small.hurt", "minecraft:entity.phantom.hurt", 0.5f, 1.4f), kit("small.death", "minecraft:entity.phantom.death", 0.5f, 1.4f), 400)
        .build();

    public static final List<Species> ALL = List.of(LUMENFLY, DUSKHORN, GLOOMSTALKER, NOCTURNE, RIMEBACK, ICEWISP, VOIDSKATE);
}
