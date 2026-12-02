package com.starhaven.elysian;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.halcyon.HalcyonFlora;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Every block of the Elysian system (Stage 6E): terrain, resources and plants of Zephyria (floating landmasses),
 * Aurora (glowing forests) and Pelagia (tropical ocean), and the Updraft Turbine and Wave Generator. Ids are a
 * contract (docs/STAGE6_ELYSIAN.md): never rename.
 */
public final class ElysianBlocks {

    // ---------------------------------------------------------------- Zephyria: the layered sky world
    public static final Block ZEPHYR_STONE = register("zephyr_stone", new Block(rock(MapColor.TERRACOTTA_WHITE, 1.4f).sound(SoundType.TUFF)));
    /** Porous, gas-filled rock: what keeps the landmasses up. Light, easy to cut, a building material. */
    public static final Block AEROLITH = register("aerolith", new Block(rock(MapColor.COLOR_LIGHT_BLUE, 0.9f).sound(SoundType.CALCITE)));
    public static final Block ZEPHYR_TURF = register("zephyr_turf", new Block(soft(MapColor.COLOR_LIGHT_GREEN, SoundType.GRASS)));
    public static final Block ZEPHYR_SOIL = register("zephyr_soil", new Block(soft(MapColor.TERRACOTTA_PINK, SoundType.ROOTED_DIRT)));
    public static final Block CLOUDWOOD = register("cloudwood", new RotatedPillarBlock(wood(MapColor.TERRACOTTA_WHITE)));
    public static final Block CLOUDWOOD_PLANKS = register("cloudwood_planks", new Block(wood(MapColor.SNOW)));
    public static final Block PLUME_LEAVES = register("plume_leaves", new ElysianFlora.Canopy(canopy(MapColor.COLOR_PINK).lightLevel(s -> 0)));
    /** Cloud bank: drifting cloud between the levels. No collision, but it slows a fall. */
    public static final Block ZEPHYR_CLOUD = register("zephyr_cloud", new ElysianFlora.Cloud(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
        .noCollission().strength(0.1f).sound(SoundType.WOOL).noLootTable().noOcclusion().replaceable().pushReaction(PushReaction.DESTROY)
        .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    /** Windglass: lightning-fused glass spires on the high meadows. Breaks into windglass shards. */
    public static final Block WINDGLASS = register("windglass", new DropExperienceBlock(UniformInt.of(1, 3),
        rock(MapColor.COLOR_LIGHT_BLUE, 1.8f).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 4)));
    public static final Block ZEPHYR_GRASS = register("zephyr_grass", new ElysianFlora.Plant(plant(MapColor.COLOR_LIGHT_GREEN), true, null, 1));
    public static final Block SKYBLOSSOM = register("skyblossom", new ElysianFlora.Plant(plant(MapColor.COLOR_PINK), false, null, 1));
    public static final Block GOSSAMER_PUFF = register("gossamer_puff", new ElysianFlora.Plant(plant(MapColor.SNOW), false,
        () -> ParticleTypes.WHITE_ASH, 4));
    public static final Block CASCADE_FERN = register("cascade_fern", new ElysianFlora.Plant(plant(MapColor.COLOR_CYAN), true, null, 1));
    public static final Block CLIFFBELL = register("cliffbell", new HalcyonFlora.Hanging(still(MapColor.COLOR_PURPLE).lightLevel(s -> 10)));
    public static final Block GOSSAMER_CROP = register("gossamer_crop", new ElysianFlora.Crop(crop(MapColor.SNOW), () -> ElysianItems.GOSSAMER_SEEDS).needs(ElysianFlora.Need.SKY));

    // ---------------------------------------------------------------- Aurora: the glowing forest world
    public static final Block AURORA_STONE = register("aurora_stone", new Block(rock(MapColor.COLOR_GRAY, 1.5f).sound(SoundType.DEEPSLATE)));
    public static final Block AURORA_TURF = register("aurora_turf", new Block(soft(MapColor.EMERALD, SoundType.GRASS)));
    public static final Block AURORA_SOIL = register("aurora_soil", new Block(soft(MapColor.COLOR_BROWN, SoundType.ROOTED_DIRT)));
    public static final Block GLOWWOOD = register("glowwood", new RotatedPillarBlock(wood(MapColor.COLOR_BLUE).lightLevel(s -> 3)));
    public static final Block GLOWWOOD_PLANKS = register("glowwood_planks", new Block(wood(MapColor.COLOR_BLUE)));
    public static final Block GLOWWOOD_LEAVES = register("glowwood_leaves", new ElysianFlora.Canopy(canopy(MapColor.COLOR_CYAN).lightLevel(s -> 7)));
    public static final Block DUSKBLOOM_LEAVES = register("duskbloom_leaves", new ElysianFlora.Canopy(canopy(MapColor.COLOR_MAGENTA).lightLevel(s -> 5)));
    public static final Block BIOLUME_LAMP = register("biolume_lamp", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
        .strength(0.4f).sound(SoundType.SHROOMLIGHT).lightLevel(s -> 15)));
    public static final Block PRISM_GRASS = register("prism_grass", new ElysianFlora.Plant(plant(MapColor.COLOR_LIGHT_GREEN), true, null, 1));
    public static final Block AURORA_LILY = register("aurora_lily", new ElysianFlora.Plant(plant(MapColor.COLOR_LIGHT_BLUE).lightLevel(s -> 4),
        false, null, 1));
    public static final Block LUMEN_FERN = register("lumen_fern", new ElysianFlora.Plant(plant(MapColor.COLOR_CYAN).lightLevel(s -> 9), true,
        () -> ParticleTypes.GLOW, 50));
    public static final Block MISTREED = register("mistreed", new ElysianFlora.Plant(plant(MapColor.COLOR_LIGHT_GRAY), true, null, 1));
    public static final Block GLOWCAP = register("glowcap", new ElysianFlora.Glowcap(plant(MapColor.COLOR_LIGHT_GREEN).lightLevel(s -> 11).randomTicks()));
    public static final Block VITALIS_CROP = register("vitalis_crop", new ElysianFlora.Crop(crop(MapColor.COLOR_RED), () -> ElysianItems.VITALIS_SEEDS));
    public static final Block SWEETGLOW_CROP = register("sweetglow_crop", new ElysianFlora.Crop(crop(MapColor.COLOR_YELLOW), () -> ElysianItems.SWEETGLOW_SEEDS).needs(ElysianFlora.Need.SHADE));

    // ---------------------------------------------------------------- Pelagia: the tropical ocean world
    public static final Block PELAGIA_TUFF = register("pelagia_tuff", new Block(rock(MapColor.TERRACOTTA_GREEN, 1.5f).sound(SoundType.TUFF)));
    public static final Block PELAGIA_SAND = register("pelagia_sand", new ColoredFallingBlock(new ColorRGBA(0xF2D9C4),
        soft(MapColor.SAND, SoundType.SAND).strength(0.5f)));
    public static final Block PELAGIA_SOIL = register("pelagia_soil", new Block(soft(MapColor.TERRACOTTA_BROWN, SoundType.ROOTED_DIRT)));
    /** Coralstone: the reef's own limestone, porous and pale. Sets hard in sea water. */
    public static final Block CORALSTONE = register("coralstone", new Block(rock(MapColor.TERRACOTTA_WHITE, 1.2f).sound(SoundType.CORAL_BLOCK)));
    public static final Block CORALSTONE_BRICKS = register("coralstone_bricks", new Block(rock(MapColor.TERRACOTTA_WHITE, 2.0f)
        .explosionResistance(9f).sound(SoundType.CORAL_BLOCK)));
    public static final Block SUNREEF_CORAL = register("sunreef_coral", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
        .strength(1.0f).sound(SoundType.CORAL_BLOCK).lightLevel(s -> 3)));
    public static final Block SPIRALPALM = register("spiralpalm", new RotatedPillarBlock(wood(MapColor.TERRACOTTA_ORANGE)));
    public static final Block SPIRALPALM_FRONDS = register("spiralpalm_fronds", new ElysianFlora.Canopy(canopy(MapColor.COLOR_GREEN)));
    public static final Block SUNFROND = register("sunfrond", new ElysianFlora.Plant(plant(MapColor.COLOR_YELLOW), true, null, 1));
    public static final Block TIDEBLOOM = register("tidebloom", new ElysianFlora.Stinging(waterPlant(MapColor.COLOR_PINK).lightLevel(s -> 8)));
    public static final Block BRIGHTKELP = register("brightkelp", new ElysianFlora.Spreading(waterPlant(MapColor.COLOR_YELLOW).lightLevel(s -> 5).randomTicks()));
    public static final Block SEAGRAPE_CROP = register("seagrape_crop", new ElysianFlora.WaterCrop(waterPlant(MapColor.COLOR_PURPLE).randomTicks()));

    // ---------------------------------------------------------------- machines
    /** Updraft Turbine: power from the thermals rising out of deep drops (Zephyria's cliffs and valleys). */
    public static final Block UPDRAFT_TURBINE = register("updraft_turbine", new MachineBlock(machine(),
        com.starhaven.industry.EnvironmentGenerator::updraft, () -> ElysianContent.UPDRAFT_TURBINE_BE));
    /** Wave Generator: power from the swell on an open sea surface (Pelagia's trade winds raise the best). */
    public static final Block WAVE_GENERATOR = register("wave_generator", new MachineBlock(machine(),
        com.starhaven.industry.EnvironmentGenerator::wave, () -> ElysianContent.WAVE_GENERATOR_BE));

    private ElysianBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL)
            .lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0);
    }

    private static BlockBehaviour.Properties rock(MapColor c, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(hardness, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE)
            .instrument(NoteBlockInstrument.BASEDRUM);
    }

    private static BlockBehaviour.Properties soft(MapColor c, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(0.6f).sound(sound);
    }

    private static BlockBehaviour.Properties wood(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(2.0f).sound(SoundType.WOOD).instrument(NoteBlockInstrument.BASS).ignitedByLava();
    }

    private static BlockBehaviour.Properties canopy(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(0.2f).sound(SoundType.AZALEA_LEAVES).noOcclusion().ignitedByLava()
            .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
            .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties plant(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().sound(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ)
            .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties still(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties waterPlant(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties crop(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).noCollission().randomTicks().instabreak().sound(SoundType.CROP)
            .pushReaction(PushReaction.DESTROY);
    }
}
