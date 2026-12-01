package com.starhaven.nyx;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.halcyon.HalcyonFlora;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Every block of the Nyx system (Stage 6G): terrain, resources and plants of Noctis, Glacius and Umbra, the gravity
 * well core, the Bioluminescent Lamp and the two machines. Ids are a contract (docs/STAGE6_NYX.md): never rename.
 */
public final class NyxBlocks {

    // ---------------------------------------------------------------- Noctis: the dark, glowing world
    public static final Block NOCTIS_MOSS = register("noctis_moss", new Block(soft(MapColor.COLOR_PURPLE, SoundType.MOSS).strength(0.6f)));
    public static final Block NOCTIS_SOIL = register("noctis_soil", new Block(soft(MapColor.TERRACOTTA_BLACK, SoundType.ROOTED_DIRT).strength(0.5f)));
    public static final Block NOCTIS_STONE = register("noctis_stone", new Block(rock(MapColor.COLOR_BLACK, 1.5f).sound(SoundType.DEEPSLATE)));
    public static final Block GLOOMWOOD_LOG = register("gloomwood_log", new RotatedPillarBlock(wood(MapColor.COLOR_BLACK)));
    public static final Block GLOOMWOOD_PLANKS = register("gloomwood_planks", new Block(wood(MapColor.TERRACOTTA_PURPLE)));
    /** The dense, dark crown of a gloomwood: soft, flammable, a few glowing seed pods (light 4). */
    public static final Block GLOOMWOOD_CANOPY = register("gloomwood_canopy", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_PURPLE).strength(0.4f).sound(SoundType.AZALEA_LEAVES).lightLevel(s -> 4).ignitedByLava()));
    /** The glowing cap of a giant lumicap fungus: Noctis' main light (12) and the source of Biolume Gel. */
    public static final Block LUMICAP = register("lumicap", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
        .strength(0.8f).sound(SoundType.WART_BLOCK).lightLevel(s -> 12)));
    public static final Block LUMICAP_STEM = register("lumicap_stem", new RotatedPillarBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_WHITE).strength(0.8f).sound(SoundType.STEM)));
    public static final Block LUMENFERN = register("lumenfern", new NyxFlora.Plant(plant(MapColor.COLOR_CYAN).lightLevel(s -> 7), true,
        () -> ParticleTypes.GLOW, 50, false));
    public static final Block SHADEBLOOM = register("shadebloom", new NyxFlora.Plant(plant(MapColor.COLOR_MAGENTA).lightLevel(s -> 5), false,
        null, 1, false));
    public static final Block GLIMMERSHROOM = register("glimmershroom", new NyxFlora.Plant(plant(MapColor.COLOR_LIGHT_BLUE).lightLevel(s -> 9),
        false, () -> ParticleTypes.GLOW, 70, true));
    public static final Block VEILGRASS = register("veilgrass", new NyxFlora.Plant(plant(MapColor.COLOR_PURPLE), true, null, 1, false));
    public static final Block LANTERN_POD = register("lantern_pod", new HalcyonFlora.Hanging(still(MapColor.GOLD).lightLevel(s -> 13)));
    public static final Block STARWORT = register("starwort", new HalcyonFlora.Underwater(waterPlant(MapColor.COLOR_LIGHT_BLUE).lightLevel(s -> 11)));
    /** Bioluminescent Lamp: crafted from Biolume Gel; the brightest light Starhaven has (15), cool and steady. */
    public static final Block BIOLUME_LAMP = register("biolume_lamp", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
        .strength(0.5f).sound(SoundType.GLASS).lightLevel(s -> 15)));

    // ---------------------------------------------------------------- Glacius: the frozen world
    public static final Block RIME_SNOW = register("rime_snow", new Block(soft(MapColor.SNOW, SoundType.SNOW).strength(0.4f)));
    public static final Block GLACIAL_ICE = register("glacial_ice", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.ICE)
        .strength(1.2f).friction(0.85f).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
    public static final Block DEEP_ICE = register("deep_ice", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
        .strength(1.8f).friction(0.85f).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
    public static final Block GLACIUS_ROCK = register("glacius_rock", new Block(rock(MapColor.COLOR_LIGHT_GRAY, 1.5f)));
    /** Cryo crystals grown in the deep cold: glow faintly (6); drop Cryo Crystal. Needs an iron pickaxe. */
    public static final Block RIME_CRYSTAL = register("rime_crystal", new DropExperienceBlock(UniformInt.of(2, 5),
        rock(MapColor.DIAMOND, 2.5f).sound(SoundType.AMETHYST).lightLevel(s -> 6)));
    /** Warm basalt around Glacius' geothermal pools: frost never settles on it. */
    public static final Block GEOTHERMAL_ROCK = register("geothermal_rock", new NyxFlora.Steaming(rock(MapColor.TERRACOTTA_BROWN, 2.0f)
        .sound(SoundType.BASALT).lightLevel(s -> 3)));
    public static final Block FROSTBLOOM = register("frostbloom", new NyxFlora.Plant(plant(MapColor.ICE).lightLevel(s -> 3), false,
        () -> ParticleTypes.SNOWFLAKE, 40, false));
    public static final Block RIME_LICHEN = register("rime_lichen", new CarpetBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
        .strength(0.1f).sound(SoundType.MOSS_CARPET).pushReaction(PushReaction.DESTROY)));
    public static final Block THERMAL_MOSS = register("thermal_moss", new CarpetBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
        .strength(0.1f).sound(SoundType.MOSS_CARPET).lightLevel(s -> 5).pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- Umbra: the world of strange gravity
    public static final Block UMBRA_REGOLITH = register("umbra_regolith", new Block(soft(MapColor.COLOR_GRAY, SoundType.SAND).strength(0.5f)));
    public static final Block UMBRA_STONE = register("umbra_stone", new Block(rock(MapColor.COLOR_BLACK, 1.6f).sound(SoundType.TUFF)));
    /** Graviton crystal: violet light (9); drops Graviton Shards. Needs an iron pickaxe. */
    public static final Block GRAVITON_CRYSTAL = register("graviton_crystal", new DropExperienceBlock(UniformInt.of(3, 6),
        rock(MapColor.COLOR_PURPLE, 3.0f).sound(SoundType.AMETHYST).lightLevel(s -> 9)));
    /** The source of a gravity well (light 15): weak gravity in a bounded column above it. Can be mined and moved. */
    public static final Block GRAVITY_WELL_CORE = register("gravity_well_core", new GravityWells.CoreBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_PURPLE).strength(5f, 9f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> 15)
        .instrument(NoteBlockInstrument.CHIME)));
    public static final Block VOIDBLOOM = register("voidbloom", new NyxFlora.Plant(plant(MapColor.COLOR_PURPLE).lightLevel(s -> 6), false,
        () -> ParticleTypes.REVERSE_PORTAL, 30, false));
    public static final Block UMBRAL_THISTLE = register("umbral_thistle", new NyxFlora.Plant(plant(MapColor.COLOR_GRAY), true, null, 1, false));
    public static final Block DRIFT_MOSS = register("drift_moss", new CarpetBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
        .strength(0.1f).sound(SoundType.MOSS_CARPET).lightLevel(s -> 2).pushReaction(PushReaction.DESTROY)));

    // ---------------------------------------------------------------- machines
    /** Deep Cryo Plant: only in Glacius' deep cold (see {@link DeepCryoPlant}). */
    public static final Block DEEP_CRYO_PLANT = register("deep_cryo_plant", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0),
        DeepCryoPlant::new, () -> NyxContent.DEEP_CRYO_PLANT_BE));
    /** Gravimetric Generator: power from a gravity well's tidal flux (see {@link GravimetricGenerator}). */
    public static final Block GRAVIMETRIC_GENERATOR = register("gravimetric_generator", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0),
        GravimetricGenerator::new, () -> NyxContent.GRAVIMETRIC_GENERATOR_BE));

    private NyxBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL);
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
}
