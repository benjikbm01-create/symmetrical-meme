package com.starhaven.obsidian;

import com.starhaven.Starhaven;
import com.starhaven.block.BatteryBlock;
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
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Every block of the Obsidian system (Stage 6F): terrain, resources and plants of Ferrus, Tempest and Infernum, the
 * structural Ferrite Plating and the four machines (Deep Drill, Lightning Harvester, Storm Capacitor, Fissure Tap).
 * Ids are a contract (docs/STAGE6_OBSIDIAN.md): never rename.
 */
public final class ObsidianBlocks {

    // ---------------------------------------------------------------- Ferrus: the metallic world
    public static final Block RUST_SAND = register("rust_sand", new ColoredFallingBlock(new ColorRGBA(0x9A4A26),
        soft(MapColor.COLOR_ORANGE, SoundType.SAND).strength(0.6f)));
    public static final Block FERRUS_ROCK = register("ferrus_rock", new Block(rock(MapColor.TERRACOTTA_BROWN, 2.0f)));
    public static final Block IRONSTONE = register("ironstone", new Block(rock(MapColor.METAL, 3.0f).sound(SoundType.NETHERITE_BLOCK)));
    public static final Block MAGNETITE = register("magnetite", new Block(rock(MapColor.COLOR_BLACK, 3.5f).sound(SoundType.METAL)));
    public static final Block FERRITE_ORE = register("ferrite_ore", new DropExperienceBlock(UniformInt.of(2, 5),
        rock(MapColor.TERRACOTTA_BROWN, 4.0f).sound(SoundType.DEEPSLATE)));
    /** An exposed lode: a seam of iron-rich rock a Deep Drill can work for ever (mined by hand it is just rich ore). */
    public static final Block FERRUS_LODE = register("ferrus_lode", new Block(rock(MapColor.RAW_IRON, 8.0f).sound(SoundType.NETHERITE_BLOCK)
        .lightLevel(s -> 3)));
    /** Structural Ferrite Plating: tough, blast-resistant construction block (Stage 6 big builds). */
    public static final Block FERRITE_PLATING = register("ferrite_plating", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
        .strength(8.0f, 1200f).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).instrument(NoteBlockInstrument.IRON_XYLOPHONE)));
    public static final Block METAL_LICHEN = register("metal_lichen", new CarpetBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
        .strength(0.1f).sound(SoundType.MOSS_CARPET).pushReaction(PushReaction.DESTROY)));
    public static final Block RUSTCAP = register("rustcap", new ObsidianFlora.Plant(plant(MapColor.COLOR_ORANGE), false, null, 1));
    public static final Block WIREWEED = register("wireweed", new ObsidianFlora.Plant(plant(MapColor.COLOR_LIGHT_GRAY).sound(SoundType.CHAIN),
        true, null, 1));

    // ---------------------------------------------------------------- Tempest: the storm world
    public static final Block TEMPEST_TURF = register("tempest_turf", new Block(soft(MapColor.COLOR_CYAN, SoundType.GRASS).strength(0.6f)));
    public static final Block TEMPEST_STONE = register("tempest_stone", new Block(rock(MapColor.COLOR_GRAY, 1.6f)));
    /** The conductive spires: copper-veined rock that lightning seeks. */
    public static final Block SPIRE_ROCK = register("spire_rock", new Block(rock(MapColor.WARPED_NYLIUM, 2.5f).sound(SoundType.COPPER)));
    /** Lightning-fused sand glass. Forms where the storms strike open turf. */
    public static final Block FULGURITE = register("fulgurite", new DropExperienceBlock(UniformInt.of(1, 3),
        rock(MapColor.COLOR_LIGHT_BLUE, 1.2f).sound(SoundType.GLASS).lightLevel(s -> 4)));
    public static final Block STORM_GRASS = register("storm_grass", new ObsidianFlora.Plant(plant(MapColor.COLOR_CYAN), true, null, 1));
    public static final Block STATIC_BLOOM = register("static_bloom", new ObsidianFlora.StaticBloom(plant(MapColor.COLOR_LIGHT_BLUE).lightLevel(s -> 6)));
    public static final Block ION_REED = register("ion_reed", new ObsidianFlora.Plant(plant(MapColor.COLOR_PURPLE), true, null, 1));

    // ---------------------------------------------------------------- Infernum: the furnace world
    public static final Block INFERNUM_BASALT = register("infernum_basalt", new Block(rock(MapColor.COLOR_BLACK, 2.2f).sound(SoundType.BASALT)));
    public static final Block PYROCLAST = register("pyroclast", new ColoredFallingBlock(new ColorRGBA(0x3A2A26),
        soft(MapColor.COLOR_BROWN, SoundType.GRAVEL).strength(0.7f)));
    public static final Block MAGMA_FISSURE = register("magma_fissure", new ObsidianFlora.Fissure(BlockBehaviour.Properties.of()
        .mapColor(MapColor.FIRE).strength(-1.0f, 3_600_000f).noLootTable().lightLevel(s -> 15).sound(SoundType.BASALT)
        .isValidSpawn((s, l, p, t) -> t.fireImmune()).emissiveRendering((s, l, p) -> true)));
    public static final Block INFERNITE_ORE = register("infernite_ore", new DropExperienceBlock(UniformInt.of(3, 6),
        rock(MapColor.COLOR_RED, 4.5f).sound(SoundType.NETHER_GOLD_ORE).lightLevel(s -> 5)));
    public static final Block PYRE_CAP = register("pyre_cap", new ObsidianFlora.Plant(plant(MapColor.COLOR_ORANGE).lightLevel(s -> 11), true,
        () -> ParticleTypes.SMALL_FLAME, 24));
    public static final Block GLASS_THORN = register("glass_thorn", new ObsidianFlora.Thorn(plant(MapColor.COLOR_BLACK).sound(SoundType.GLASS)));
    public static final Block THERMAL_BLOOM = register("thermal_bloom", new ObsidianFlora.Plant(plant(MapColor.COLOR_YELLOW).lightLevel(s -> 7),
        false, () -> ParticleTypes.WHITE_ASH, 6));

    // ---------------------------------------------------------------- machines
    /** Deep Drill: on Ferrus, over a lode, power in → raw metal out (pauses when unloaded). */
    public static final Block DEEP_DRILL = register("deep_drill", new MachineBlock(machine(), DeepDrill::new, () -> ObsidianContent.DEEP_DRILL_BE));
    /** Lightning Harvester: stores the energy of strikes that hit the rod or spire above it. */
    public static final Block LIGHTNING_HARVESTER = register("lightning_harvester", new BatteryBlock(machine(), LightningHarvester::new,
        () -> ObsidianContent.LIGHTNING_HARVESTER_BE));   // Stage 7J: a battery-style block, its `charge` 0-4 shows the store
    /** Storm Capacitor: a high-capacity bank of storm cells (400,000 E). */
    public static final Block STORM_CAPACITOR = register("storm_capacitor", new BatteryBlock(machine(), StormCapacitor::new,
        () -> ObsidianContent.STORM_CAPACITOR_BE));
    /** Fissure Tap: on or beside an Infernum magma fissure, strong geothermal power (only there). */
    public static final Block FISSURE_TAP = register("fissure_tap", new MachineBlock(machine(), FissureTap::new, () -> ObsidianContent.FISSURE_TAP_BE));

    private ObsidianBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(3.0f, 8f).requiresCorrectToolForDrops().sound(SoundType.METAL)
            .lightLevel(s -> s.hasProperty(MachineBlock.LIT) && s.getValue(MachineBlock.LIT) ? 8 : 0);
    }

    private static BlockBehaviour.Properties rock(MapColor c, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(hardness, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE)
            .instrument(NoteBlockInstrument.BASEDRUM);
    }

    private static BlockBehaviour.Properties soft(MapColor c, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(0.6f).sound(sound);
    }

    private static BlockBehaviour.Properties plant(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().sound(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ)
            .pushReaction(PushReaction.DESTROY);
    }
}
