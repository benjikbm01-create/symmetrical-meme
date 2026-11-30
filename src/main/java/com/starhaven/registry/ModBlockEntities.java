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

    public static final BlockEntityType<com.starhaven.machine.SolarPanelBlockEntity> ADVANCED_SOLAR_PANEL = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("advanced_solar_panel"),
        BlockEntityType.Builder.of(com.starhaven.machine.SolarPanelBlockEntity::advanced, ModBlocks.ADVANCED_SOLAR_PANEL).build(null));
    public static final BlockEntityType<com.starhaven.machine.FuelTankBlockEntity> FUEL_TANK = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("fuel_storage_tank"), BlockEntityType.Builder.of(com.starhaven.machine.FuelTankBlockEntity::new, ModBlocks.FUEL_STORAGE_TANK).build(null));
    public static final BlockEntityType<com.starhaven.machine.DockingPortBlockEntity> DOCKING_PORT = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("docking_port"), BlockEntityType.Builder.of(com.starhaven.machine.DockingPortBlockEntity::new, ModBlocks.DOCKING_PORT).build(null));
    public static final BlockEntityType<com.starhaven.machine.ShipyardBlockEntity> SHIPYARD = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("shipyard_console"), BlockEntityType.Builder.of(com.starhaven.machine.ShipyardBlockEntity::new, ModBlocks.SHIPYARD_CONSOLE).build(null));
    public static final BlockEntityType<com.starhaven.machine.ResearchStationBlockEntity> RESEARCH_STATION = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("research_station"), BlockEntityType.Builder.of(com.starhaven.machine.ResearchStationBlockEntity::new, ModBlocks.RESEARCH_STATION).build(null));
    public static final BlockEntityType<com.starhaven.machine.CrystallizerBlockEntity> CRYSTALLIZER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("orbital_crystallizer"), BlockEntityType.Builder.of(com.starhaven.machine.CrystallizerBlockEntity::new, ModBlocks.ORBITAL_CRYSTALLIZER).build(null));
    public static final BlockEntityType<com.starhaven.machine.LockerBlockEntity> LOCKER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("locker"), BlockEntityType.Builder.of(com.starhaven.machine.LockerBlockEntity::new, ModBlocks.LOCKER).build(null));

    private ModBlockEntities() {}

    public static void init() {}
}
