package com.starhaven.halcyon;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Every block of the Halcyon system (Stage 5D): terrain, resources and plants of Viridia, Neridia, Aetheris and
 * Vulkar, and the Tidal Generator. Ids are a contract (docs/STAGE5_HALCYON_CONTENT in the report): never rename.
 */
public final class HalcyonBlocks {

    // ---------------------------------------------------------------- Viridia: the jungle world
    public static final Block VIRIDIA_SOIL = register("viridia_soil", new Block(soft(MapColor.COLOR_CYAN, SoundType.MOSS).strength(0.6f)));
    public static final Block VIRIDIA_LOAM = register("viridia_loam", new Block(soft(MapColor.COLOR_PURPLE, SoundType.ROOTED_DIRT).strength(0.5f)));
    public static final Block VIRIDIA_STONE = register("viridia_stone", new Block(rock(MapColor.WARPED_STEM, 1.5f)));
    public static final Block SPOREWOOD = register("sporewood", new RotatedPillarBlock(wood(MapColor.TERRACOTTA_WHITE)));
    public static final Block HALCYON_PLANKS = register("halcyon_planks", new Block(wood(MapColor.TERRACOTTA_PINK)));
    public static final Block PARASOL_CAP = register("parasol_cap", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_WART_BLOCK)
        .strength(0.8f).sound(SoundType.WART_BLOCK).lightLevel(s -> 5).ignitedByLava()));
    public static final Block GLOWFROND = register("glowfrond", new HalcyonFlora.Plant(plant(MapColor.COLOR_CYAN).lightLevel(s -> 9),
        true, () -> ParticleTypes.GLOW, 40));
    public static final Block SPOREBELL = register("sporebell", new HalcyonFlora.Plant(plant(MapColor.COLOR_MAGENTA).lightLevel(s -> 6),
        false, () -> ParticleTypes.SPORE_BLOSSOM_AIR, 3));
    public static final Block SPIRECANE = register("spirecane", new HalcyonFlora.Cane(still(MapColor.COLOR_YELLOW).sound(SoundType.BAMBOO)
        .strength(0.3f).randomTicks()));
    public static final Block SUNPOD_CROP = register("sunpod_crop", new HalcyonFlora.Crop(crop(MapColor.COLOR_YELLOW), () -> HalcyonItems.SUNPOD_SEEDS));
    public static final Block THREADLEAF_CROP = register("threadleaf_crop", new HalcyonFlora.Crop(crop(MapColor.COLOR_LIGHT_BLUE),
        () -> HalcyonItems.THREADLEAF_SEEDS));

    // ---------------------------------------------------------------- Neridia: the ocean world
    public static final Block NERIDIA_SAND = register("neridia_sand", new ColoredFallingBlock(new ColorRGBA(0xB7AFC4),
        soft(MapColor.TERRACOTTA_WHITE, SoundType.SAND).strength(0.5f)));
    public static final Block NERIDIA_BASALT = register("neridia_basalt", new Block(rock(MapColor.COLOR_BLACK, 1.8f).sound(SoundType.BASALT)));
    public static final Block REEFSTONE = register("reefstone", new Block(rock(MapColor.DIAMOND, 1.2f).sound(SoundType.CORAL_BLOCK)));
    public static final Block ABYSSAL_NODULES = register("abyssal_nodules", new DropExperienceBlock(UniformInt.of(2, 4),
        rock(MapColor.COLOR_PURPLE, 3.0f).sound(SoundType.DEEPSLATE)));
    public static final Block METHANE_SEEP = register("methane_seep", new HalcyonFlora.Seep(BlockBehaviour.Properties.of()
        .mapColor(MapColor.ICE).strength(0.8f).sound(SoundType.CALCITE).noLootTable().lightLevel(s -> 3)));
    public static final Block GLOWCORAL = register("glowcoral", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
        .strength(1.0f).sound(SoundType.CORAL_BLOCK).lightLevel(s -> 10)));
    public static final Block LANTERN_KELP = register("lantern_kelp", new HalcyonFlora.Underwater(waterPlant(MapColor.COLOR_LIGHT_GREEN).lightLevel(s -> 12)));
    public static final Block TIDEFAN = register("tidefan", new HalcyonFlora.Underwater(waterPlant(MapColor.COLOR_MAGENTA).lightLevel(s -> 5)));
    public static final Block BRINEBLOOM = register("brinebloom", new HalcyonFlora.Plant(plant(MapColor.COLOR_ORANGE), false, null, 1));

    // ---------------------------------------------------------------- Aetheris: the sky islands
    public static final Block SKYSTONE = register("skystone", new Block(rock(MapColor.TERRACOTTA_LIGHT_BLUE, 1.4f).sound(SoundType.CALCITE)));
    public static final Block AETHER_TURF = register("aether_turf", new Block(soft(MapColor.COLOR_LIGHT_BLUE, SoundType.MOSS).strength(0.6f)));
    public static final Block AETHER_CRYSTAL_ORE = register("aether_crystal_ore", new DropExperienceBlock(UniformInt.of(2, 5),
        rock(MapColor.COLOR_LIGHT_BLUE, 2.5f).sound(SoundType.AMETHYST).lightLevel(s -> 7)));
    public static final Block WINDREED = register("windreed", new HalcyonFlora.Plant(plant(MapColor.TERRACOTTA_WHITE), true, null, 1));
    public static final Block SKYBELL = register("skybell", new HalcyonFlora.Hanging(still(MapColor.COLOR_LIGHT_BLUE).lightLevel(s -> 12)));
    public static final Block DRIFTVINE = register("driftvine", new HalcyonFlora.Hanging(still(MapColor.COLOR_PURPLE)));
    public static final Block AETHER_MOSS = register("aether_moss", new CarpetBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
        .strength(0.1f).sound(SoundType.MOSS_CARPET).pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- Vulkar: the volcanic world
    public static final Block VULKAR_BASALT = register("vulkar_basalt", new Block(rock(MapColor.COLOR_BLACK, 2.0f).sound(SoundType.BASALT)));
    public static final Block VULKAR_ASH = register("vulkar_ash", new ColoredFallingBlock(new ColorRGBA(0x4A4440),
        soft(MapColor.COLOR_GRAY, SoundType.SAND).strength(0.5f)));
    public static final Block RHENIUM_ORE = register("rhenium_ore", new DropExperienceBlock(UniformInt.of(3, 6),
        rock(MapColor.METAL, 4.5f).sound(SoundType.DEEPSLATE)));
    public static final Block EMBERBLOOM = register("emberbloom", new HalcyonFlora.Plant(plant(MapColor.COLOR_ORANGE).lightLevel(s -> 10),
        false, () -> ParticleTypes.SMALL_FLAME, 30));
    public static final Block CINDERBRUSH = register("cinderbrush", new HalcyonFlora.Plant(plant(MapColor.COLOR_BLACK), true,
        () -> ParticleTypes.ASH, 6));
    public static final Block ASHCAP = register("ashcap", new HalcyonFlora.Plant(plant(MapColor.COLOR_GRAY), false, null, 1));
    public static final Block EMBER_MOSS = register("ember_moss", new CarpetBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
        .strength(0.1f).sound(SoundType.MOSS_CARPET).lightLevel(s -> 6).pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- machine
    /** Tidal Generator: in the sea, power from the tides (Neridia's two moons raise the strongest). */
    public static final Block TIDAL_GENERATOR = register("tidal_generator", new MachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
        .strength(2.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0),
        com.starhaven.industry.EnvironmentGenerator::tidal, () -> HalcyonContent.TIDAL_GENERATOR_BE));

    private HalcyonBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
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
