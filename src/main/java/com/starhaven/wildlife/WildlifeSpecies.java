package com.starhaven.wildlife;

import com.starhaven.Starhaven;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.LandCreature;
import com.starhaven.creature.Species;
import com.starhaven.creature.Species.Habitat;
import com.starhaven.creature.Species.Medium;
import com.starhaven.creature.Species.Sound;
import com.starhaven.creature.Species.Temperament;
import com.starhaven.creature.Species.Trait;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.nyx.NyxSpecies;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.obsidian.ObsidianPlanets;
import com.starhaven.obsidian.ObsidianSpecies;
import com.starhaven.world.Planets;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Stage 7F: the two hostile hunters added to the harshest worlds, on the shared creature architecture (see
 * docs/CREATURES.md and docs/STAGE7_WILDLIFE_FOOD.md). Both are vanilla-like monsters in behaviour: they spawn in the
 * monster category (so none on Peaceful), go for a person they see nearby, chase only within their range and give up.
 * <ul>
 *   <li><b>Scorchback</b> (Infernum's fissure fields and ash basins): a lean six-legged hunter armoured in basalt plates
 *       split by glowing slag seams; its bite burns. Pairs prowl near the magma fissures.</li>
 *   <li><b>Riftcrawler</b> (Umbra's rift valleys and shadow plains): a spindly long-legged ambusher with raptorial
 *       forelimbs and violet eyes, alone, waiting in the dark stone.</li>
 * </ul>
 */
public final class WildlifeSpecies {

    private WildlifeSpecies() {}

    private static Sound kit(String event, String fallback, float volume, float pitch) {
        return new Sound(Starhaven.MOD_ID + ":creature." + event, fallback, volume, pitch);
    }

    static boolean infernumGround(BlockState s) {
        return s.is(ObsidianBlocks.INFERNUM_BASALT) || s.is(ObsidianBlocks.PYROCLAST) || s.is(Blocks.OBSIDIAN);
    }

    static boolean umbraGround(BlockState s) {
        return s.is(NyxBlocks.UMBRA_STONE) || s.is(NyxBlocks.UMBRA_REGOLITH);
    }

    /** Infernum's hunter: comes for anyone it sees within 12 blocks near the fissures; its bite (4) sets them alight. */
    public static final Species SCORCHBACK = Species.builder("scorchback")
        .world("infernum", ObsidianPlanets.INFERNUM_KEY, List.of(ObsidianSpecies.INFERNUM_FISSURE_FIELDS, ObsidianSpecies.INFERNUM_ASH_BASINS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(WildlifeSpecies::infernumGround)
        .traits(Trait.HEAT_PROOF)
        .feeds(s -> s.is(ObsidianBlocks.MAGMA_FISSURE), 12, 3, true)
        .size(1.1f, 0.9f, 0.8f)
        .body(26, 4, 0.25, 12, 0)
        .spawns(MobCategory.MONSTER, 5, 1, 2)
        .density(2, 80)
        .roam(20)
        .swim(0.8f, 0.04f)
        .sounds(kit("lava_beast.rumble", "minecraft:entity.ravager.ambient", 0.6f, 0.9f),
            kit("large.hurt", "minecraft:entity.ravager.hurt", 0.7f, 1.2f), kit("large.death", "minecraft:entity.ravager.death", 0.7f, 1.2f), 420)
        .signal(kit("predator.growl", "minecraft:entity.wolf.growl", 0.9f, 0.7f), kit("predator.bite", "minecraft:entity.fox.bite", 0.9f, 0.6f))
        .temperament(Temperament.HOSTILE)
        .aggro(12)
        .burns(2)
        .build();

    /** Umbra's ambusher: goes for anyone it sees within 10 blocks in the rift valleys; a raking strike (3). */
    public static final Species RIFTCRAWLER = Species.builder("riftcrawler")
        .world("umbra", Planets.UMBRA_KEY, List.of(NyxSpecies.UMBRA_RIFT_VALLEYS, NyxSpecies.UMBRA_SHADOW_PLAINS))
        .habitat(Medium.LAND, Habitat.GROUND)
        .ground(WildlifeSpecies::umbraGround)
        .size(1.0f, 0.8f, 0.9f)
        .body(20, 3, 0.26, 14, 0)
        .spawns(MobCategory.MONSTER, 5, 1, 1)
        .density(1, 80)
        .roam(16)
        .swim(0.9f, 0.04f)
        .sounds(kit("predator.growl", "minecraft:entity.spider.ambient", 0.5f, 1.4f),
            kit("small.hurt", "minecraft:entity.spider.hurt", 0.6f, 1.1f), kit("large.death", "minecraft:entity.spider.death", 0.6f, 1.1f), 480)
        .signal(kit("predator.hiss", "minecraft:entity.cat.hiss", 0.8f, 0.6f), kit("predator.bite", "minecraft:entity.fox.bite", 0.8f, 0.8f))
        .temperament(Temperament.HOSTILE)
        .aggro(10)
        .build();

    public static final List<Species> ALL = List.of(SCORCHBACK, RIFTCRAWLER);

    public static EntityType<LandCreature> SCORCHBACK_TYPE;
    public static EntityType<LandCreature> RIFTCRAWLER_TYPE;

    /** Registers both entity types (before {@code CreatureSpawning.init} adds the spawners). */
    static void register() {
        SCORCHBACK_TYPE = Creatures.registerLand(SCORCHBACK);
        RIFTCRAWLER_TYPE = Creatures.registerLand(RIFTCRAWLER);
    }
}
