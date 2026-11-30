package com.starhaven.registry;

import com.starhaven.Starhaven;
import com.starhaven.block.AirlockDoorBlock;
import com.starhaven.block.BatteryBlock;
import com.starhaven.block.FabricatorBlock;
import com.starhaven.block.HabitatBlock;
import com.starhaven.block.HabitatGlassBlock;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.PowerCableBlock;
import com.starhaven.block.SolarPanelBlock;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.machine.SolarPanelBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {

    // Habitat (only the Habitat Builder removes these; see HabitatBlock)
    public static final Block HABITAT_HULL = register("habitat_hull", new HabitatBlock(hull(MapColor.SNOW)));
    public static final Block HABITAT_FLOOR = register("habitat_floor", new HabitatBlock(hull(MapColor.COLOR_GRAY)));
    public static final Block HABITAT_LIGHT = register("habitat_light", new HabitatBlock(hull(MapColor.SNOW).lightLevel(s -> 15)));
    public static final Block HABITAT_PORT = register("habitat_port", new HabitatBlock(hull(MapColor.COLOR_CYAN)));
    public static final Block HABITAT_GLASS = register("habitat_glass", new HabitatGlassBlock(hull(MapColor.NONE)
        .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).sound(SoundType.GLASS)));
    public static final Block AIRLOCK_DOOR = register("airlock_door", new AirlockDoorBlock(hull(MapColor.SNOW).noOcclusion()));

    // Machines
    public static final Block FABRICATOR = register("fabricator", new FabricatorBlock(machine()));
    public static final Block FUEL_REFINERY = register("fuel_refinery", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0),
        FuelRefineryBlockEntity::new, () -> ModBlockEntities.FUEL_REFINERY));
    public static final Block OXYGEN_GENERATOR = register("oxygen_generator", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 6 : 0),
        OxygenGeneratorBlockEntity::new, () -> ModBlockEntities.OXYGEN_GENERATOR));
    public static final Block BATTERY = register("battery", new BatteryBlock(machine(), BatteryBlockEntity::new, () -> ModBlockEntities.BATTERY));
    public static final Block SOLAR_PANEL = register("solar_panel", new SolarPanelBlock(machine().noOcclusion(),
        SolarPanelBlockEntity::new, () -> ModBlockEntities.SOLAR_PANEL));
    public static final Block POWER_CABLE = register("power_cable", new PowerCableBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_GRAY).strength(0.5f).sound(SoundType.WOOL).noOcclusion()));

    // The Moon
    public static final Block LUNAR_REGOLITH = register("lunar_regolith", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.6f).sound(SoundType.SAND)));
    public static final Block LUNAR_BASALT = register("lunar_basalt", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_GRAY).strength(0.7f).sound(SoundType.SAND)));
    public static final Block LUNAR_ROCK = register("lunar_rock", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.STONE).strength(1.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block ILMENITE_ORE = register("ilmenite_ore", new DropExperienceBlock(UniformInt.of(1, 3),
        BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3f, 3f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block LUNAR_ICE = register("lunar_ice", new DropExperienceBlock(UniformInt.of(0, 2),
        BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(1.2f).requiresCorrectToolForDrops().sound(SoundType.GLASS)));

    private ModBlocks() {}

    /** Habitat parts: tough, removed by the Habitat Builder (creative players can still break them). */
    private static BlockBehaviour.Properties hull(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 1200.0f).sound(SoundType.METAL)
            .pushReaction(PushReaction.BLOCK).noLootTable();
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2.5f, 6f).requiresCorrectToolForDrops()
            .sound(SoundType.METAL);
    }

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }

    public static void init() {}
}
