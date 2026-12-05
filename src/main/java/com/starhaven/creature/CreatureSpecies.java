package com.starhaven.creature;

import com.starhaven.Starhaven;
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
import java.util.Optional;

/**
 * Europa's wildlife (Stage 5C). Five original species, each defined as data; see docs/CREATURES.md for the design
 * notes, spawn rules and caps. Sounds come from the shared creature kit ({@code starhaven:creature.small_fish.*},
 * {@code creature.leviathan.call}, ...) with the original vanilla placeholders as fallbacks.
 */
public final class CreatureSpecies {

    public static final ResourceKey<Biome> EUROPA_OCEAN = ResourceKey.create(Registries.BIOME, Starhaven.id("europa_ocean"));
    public static final ResourceKey<Biome> EUROPA_SURFACE = ResourceKey.create(Registries.BIOME, Starhaven.id("europa_surface"));
    /** Biomes under the shell: the ocean biome, and the surface biome where it reaches down into the top of the water. */
    private static final List<ResourceKey<Biome>> UNDER_SHELL = List.of(EUROPA_OCEAN, EUROPA_SURFACE);
    private static final List<ResourceKey<Biome>> OCEAN = List.of(EUROPA_OCEAN);

    private static Sound sound(String species, String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + species + "." + event, fallback, volume, pitch);
    }

    private static Sound kit(String event, String fallback, float volume, float pitch) {
        return HalcyonSpecies.kit(event, fallback, volume, pitch);
    }

    /** Small schooling fish just under the ice; glowing photophores; flees, but curious about lights. */
    public static final Species FROSTGLINT = Species.builder("frostglint")
        .world("europa", Planets.EUROPA_KEY, UNDER_SHELL)
        .habitat(Medium.WATER, Habitat.UNDER_ICE)
        .traits(Trait.SCHOOLING, Trait.SKITTISH, Trait.CURIOUS)
        .feedsOn("drifting ice algae")
        .size(0.5f, 0.4f, 0.4f)
        .body(3, 0, 0.11, 14, 55)
        .spawns(MobCategory.WATER_AMBIENT, 25, 4, 7)
        .density(14, 16)
        .band(1, 14, 2, 96)
        .swim(0.95f, 0.25f)
        .sounds(kit("small_fish.bubbles", "minecraft:entity.fish.swim", 0.25f, 1.3f),
            kit("small.hurt", "minecraft:entity.tropical_fish.hurt", 0.5f, 1.3f),
            kit("small.death", "minecraft:entity.tropical_fish.death", 0.5f, 1.3f), 400)
        .signal(kit("small_fish.chirp", "minecraft:entity.fish.swim", 0.25f, 1.6f), Sound.NONE)
        .build();

    /** Armoured grazer of the vent fields; walks the floor, shy of bright light. */
    public static final Species VENTSHELL = Species.builder("ventshell")
        .world("europa", Planets.EUROPA_KEY, OCEAN)
        .habitat(Medium.WATER, Habitat.VENT_FIELD)
        .traits(Trait.VENT_DWELLER, Trait.BOTTOM_DWELLER, Trait.LIGHT_REPELLED)
        .feedsOn("bacterial mats on vent rock")
        .feeds(s -> s.is(com.starhaven.registry.ModBlocks.HYDROTHERMAL_VENT), 10, 5, false)
        .size(1.0f, 0.55f, 0.6f)
        .body(14, 2, 0.035, 5, 30)
        .spawns(MobCategory.AXOLOTLS, 8, 1, 2)          // its own small cap (floor dwellers; no axolotls on Europa)
        .density(3, 24)
        .band(4, 96, 0, 8)                              // snapped to the floor when it spawns
        .swim(0.35f, 0.04f)
        .sounds(kit("vent_grazer.click", "minecraft:block.bubble_column.bubble_pop", 0.4f, 1.0f),
            kit("small.hurt", "minecraft:entity.turtle.hurt", 0.7f, 0.8f),
            kit("small.death", "minecraft:entity.turtle.death", 0.7f, 0.8f), 320)
        .temperament(Species.Temperament.NEUTRAL)
        .build();

    /** Translucent drifter of the flooded ice caves; drawn to lights. */
    public static final Species LANTERN_BELL = Species.builder("lantern_bell")
        .world("europa", Planets.EUROPA_KEY, UNDER_SHELL)
        .habitat(Medium.WATER, Habitat.ICE_CAVE_WATER)
        .traits(Trait.DRIFTER, Trait.LIGHT_ATTRACTED)
        .feedsOn("frost plankton")
        .size(0.75f, 1.6f, 0.5f)
        .body(6, 0, 0.03, 3, 30)
        .spawns(MobCategory.UNDERGROUND_WATER_CREATURE, 10, 1, 3)
        .density(5, 24)
        .band(1, 8, 1, 96)
        .swim(0.14f, 0.07f)
        .sounds(sound("lantern_bell", "ambient", "minecraft:entity.glow_squid.ambient", 0.35f, 1.4f),
            kit("small.hurt", "minecraft:entity.glow_squid.hurt", 0.6f, 1.3f),
            kit("small.death", "minecraft:entity.glow_squid.death", 0.6f, 1.3f), 360)
        .signal(kit("crystal_chime.chime", "minecraft:block.amethyst_block.chime", 0.3f, 1.4f), Sound.NONE)
        .build();

    /** Territorial mid-water eel: hunts frostglints, flashes at intruders and nips those who stay. */
    public static final Species RIBBONJAW = Species.builder("ribbonjaw")
        .world("europa", Planets.EUROPA_KEY, OCEAN)
        .habitat(Medium.WATER, Habitat.MID_WATER)
        .traits(Trait.TERRITORIAL, Trait.HUNTER)
        .feedsOn("frostglint")
        .size(1.0f, 0.6f, 1.6f)
        .body(16, 2, 0.075, 9, 40)
        .spawns(MobCategory.WATER_CREATURE, 4, 1, 1)
        .density(1, 64)
        .band(8, 96, 1, 10)
        .swim(0.5f, 0.12f)
        .sounds(kit("predator.growl", "minecraft:entity.axolotl.idle_water", 0.35f, 1.1f),
            kit("large.hurt", "minecraft:entity.cod.hurt", 0.8f, 1.2f),
            kit("large.death", "minecraft:entity.cod.death", 0.8f, 1.2f), 300)
        .signal(kit("predator.hiss", "minecraft:block.amethyst_block.resonate", 0.6f, 1.2f),
            sound("ribbonjaw", "bite", "minecraft:entity.fox.bite", 0.8f, 0.8f))
        .build();

    /** The rare giant: a slow filter feeder of the deep open water. One per large area at most. */
    public static final Species VEILWHALE = Species.builder("veilwhale")
        .world("europa", Planets.EUROPA_KEY, OCEAN)
        .habitat(Medium.WATER, Habitat.DEEP_OPEN_WATER)
        .traits(Trait.FILTER_FEEDER, Trait.CURIOUS, Trait.RARE)
        .feedsOn("drifting plankton")
        .size(3.0f, 2.0f, 4.0f)
        .body(120, 0, 0.05, 1.6f, 12)
        .spawns(MobCategory.WATER_CREATURE, 2, 1, 1)
        .density(1, 192)
        .band(16, 96, 6, 96)
        .rarity(40)
        .swim(0.09f, 0.04f)
        .sounds(kit("leviathan.call", "minecraft:entity.dolphin.ambient_water", 1.6f, 1.0f),
            kit("large.hurt", "minecraft:entity.dolphin.hurt", 1.2f, 0.6f),
            kit("large.death", "minecraft:entity.dolphin.death", 1.2f, 0.6f), 900)
        .signal(kit("leviathan.call", "minecraft:entity.dolphin.ambient", 2.0f, 0.85f), Sound.NONE)
        .build();

    public static final List<Species> ALL = List.of(FROSTGLINT, VENTSHELL, LANTERN_BELL, RIBBONJAW, VEILWHALE);

    /** Every species of every world (Europa, then Halcyon): what the PDA and the scanner know about. */
    public static final List<Species> ALL_WORLDS = java.util.stream.Stream.of(ALL, HalcyonSpecies.ALL,
        com.starhaven.elysian.ElysianCreatures.ALL,
        // Stage 6F: Obsidian
        com.starhaven.obsidian.ObsidianSpecies.ALL,
        // Stage 6G: Nyx
        com.starhaven.nyx.NyxSpecies.ALL,
        // Stage 7F: the hostile hunters of Infernum and Umbra
        com.starhaven.wildlife.WildlifeSpecies.ALL).flatMap(List::stream).toList();

    private CreatureSpecies() {}

    public static Optional<Species> byId(String id) {
        return ALL_WORLDS.stream().filter(s -> s.id().equals(id)).findFirst();
    }
}
