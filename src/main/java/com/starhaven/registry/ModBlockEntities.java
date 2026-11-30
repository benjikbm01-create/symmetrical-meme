package com.starhaven.registry;

import com.starhaven.Starhaven;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.machine.SolarPanelBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {

    public static final BlockEntityType<FuelRefineryBlockEntity> FUEL_REFINERY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("fuel_refinery"), BlockEntityType.Builder.of(FuelRefineryBlockEntity::new, ModBlocks.FUEL_REFINERY).build(null));
    public static final BlockEntityType<OxygenGeneratorBlockEntity> OXYGEN_GENERATOR = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("oxygen_generator"), BlockEntityType.Builder.of(OxygenGeneratorBlockEntity::new, ModBlocks.OXYGEN_GENERATOR).build(null));
    public static final BlockEntityType<BatteryBlockEntity> BATTERY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("battery"), BlockEntityType.Builder.of(BatteryBlockEntity::new, ModBlocks.BATTERY).build(null));
    public static final BlockEntityType<SolarPanelBlockEntity> SOLAR_PANEL = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("solar_panel"), BlockEntityType.Builder.of(SolarPanelBlockEntity::new, ModBlocks.SOLAR_PANEL).build(null));

    private ModBlockEntities() {}

    public static void init() {}
}
