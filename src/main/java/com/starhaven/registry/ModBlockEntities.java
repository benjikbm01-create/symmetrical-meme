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
        Starhaven.id("locker"), BlockEntityType.Builder.of(com.starhaven.machine.LockerBlockEntity::new, ModBlocks.LOCKER, ModBlocks.EQUIPMENT_RACK).build(null));

    // Stage 3
    public static final BlockEntityType<com.starhaven.machine.WaterExtractorBlockEntity> WATER_EXTRACTOR = type("water_extractor",
        com.starhaven.machine.WaterExtractorBlockEntity::new, ModBlocks.WATER_EXTRACTOR);
    public static final BlockEntityType<com.starhaven.machine.AtmosphericProcessorBlockEntity> ATMOSPHERIC_PROCESSOR = type("atmospheric_processor",
        com.starhaven.machine.AtmosphericProcessorBlockEntity::new, ModBlocks.ATMOSPHERIC_PROCESSOR);
    public static final BlockEntityType<com.starhaven.machine.FuelCellBlockEntity> FUEL_CELL_GENERATOR = type("fuel_cell_generator",
        com.starhaven.machine.FuelCellBlockEntity::new, ModBlocks.FUEL_CELL_GENERATOR);
    public static final BlockEntityType<com.starhaven.machine.BatteryBlockEntity> BATTERY_BANK = type("battery_bank",
        com.starhaven.machine.BatteryBlockEntity::bank, ModBlocks.BATTERY_BANK);
    public static final BlockEntityType<com.starhaven.vehicle.ChargingPadBlockEntity> CHARGING_PAD = type("vehicle_charging_pad",
        com.starhaven.vehicle.ChargingPadBlockEntity::new, ModBlocks.VEHICLE_CHARGING_PAD);
    public static final BlockEntityType<com.starhaven.explore.SurveyBeaconBlockEntity> SURVEY_BEACON = type("survey_beacon",
        com.starhaven.explore.SurveyBeaconBlockEntity::new, ModBlocks.SURVEY_BEACON);
    public static final BlockEntityType<com.starhaven.explore.ShelterCoreBlockEntity> SHELTER_CORE = type("shelter_core",
        com.starhaven.explore.ShelterCoreBlockEntity::new, ModBlocks.SHELTER_CORE);

    // Stage 4: oxygen
    public static final BlockEntityType<com.starhaven.oxygen.OxygenStorageBlockEntity> OXYGEN_STORAGE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("oxygen_storage_tank"), BlockEntityType.Builder.of(com.starhaven.oxygen.OxygenStorageBlockEntity::new,
            ModBlocks.OXYGEN_STORAGE_TANK, ModBlocks.LARGE_OXYGEN_STORAGE_TANK).build(null));
    public static final BlockEntityType<com.starhaven.oxygen.OxygenDistributorBlockEntity> OXYGEN_DISTRIBUTOR = type("oxygen_distributor",
        com.starhaven.oxygen.OxygenDistributorBlockEntity::new, ModBlocks.OXYGEN_DISTRIBUTOR);
    public static final BlockEntityType<com.starhaven.oxygen.OxygenRefillStationBlockEntity> OXYGEN_REFILL_STATION = type("oxygen_refill_station",
        com.starhaven.oxygen.OxygenRefillStationBlockEntity::new, ModBlocks.OXYGEN_REFILL_STATION);

    public static final BlockEntityType<com.starhaven.destination.GeyserVentBlock.Entity> GEYSER_VENT = type("geyser_vent",
        com.starhaven.destination.GeyserVentBlock.Entity::new, ModBlocks.GEYSER_VENT);
    public static final BlockEntityType<com.starhaven.destination.AsteroidDrillBlockEntity> ASTEROID_DRILL = type("asteroid_drill",
        com.starhaven.destination.AsteroidDrillBlockEntity::new, ModBlocks.ASTEROID_DRILL);
    // Stage 5: planetary power and industry
    public static final BlockEntityType<com.starhaven.industry.EnvironmentGenerator> VENT_GENERATOR = type("vent_generator",
        com.starhaven.industry.EnvironmentGenerator::vent, ModBlocks.VENT_GENERATOR);
    public static final BlockEntityType<com.starhaven.industry.EnvironmentGenerator> GEOTHERMAL_GENERATOR = type("geothermal_generator",
        com.starhaven.industry.EnvironmentGenerator::geothermal, ModBlocks.GEOTHERMAL_GENERATOR);
    public static final BlockEntityType<com.starhaven.industry.EnvironmentGenerator> WIND_TURBINE = type("wind_turbine",
        com.starhaven.industry.EnvironmentGenerator::wind, ModBlocks.WIND_TURBINE);
    public static final BlockEntityType<com.starhaven.industry.EnvironmentGenerator> GEYSER_TAP = type("geyser_tap",
        com.starhaven.industry.EnvironmentGenerator::geyser, ModBlocks.GEYSER_TAP);
    public static final BlockEntityType<com.starhaven.industry.IndustryMachine> ARC_FURNACE = type("arc_furnace",
        com.starhaven.industry.IndustryMachine::arcFurnace, ModBlocks.ARC_FURNACE);
    public static final BlockEntityType<com.starhaven.industry.IndustryMachine> REGOLITH_PROCESSOR = type("regolith_processor",
        com.starhaven.industry.IndustryMachine::regolithProcessor, ModBlocks.REGOLITH_PROCESSOR);
    public static final BlockEntityType<com.starhaven.industry.IndustryMachine> ATMOSPHERIC_COLLECTOR = type("atmospheric_collector",
        com.starhaven.industry.IndustryMachine::atmosphericCollector, ModBlocks.ATMOSPHERIC_COLLECTOR);
    public static final BlockEntityType<com.starhaven.capstone.DeepSpaceRelay> DEEP_SPACE_RELAY = type("deep_space_relay",
        com.starhaven.capstone.DeepSpaceRelay::new, ModBlocks.DEEP_SPACE_RELAY);
    public static final BlockEntityType<com.starhaven.capstone.InterstellarNavArray> INTERSTELLAR_NAV_ARRAY = type("interstellar_nav_array",
        com.starhaven.capstone.InterstellarNavArray::new, ModBlocks.INTERSTELLAR_NAV_ARRAY);
    public static final BlockEntityType<com.starhaven.industry.SurveyScanner> SURVEY_SCANNER = type("survey_scanner",
        com.starhaven.industry.SurveyScanner::new, ModBlocks.SURVEY_SCANNER);
    public static final BlockEntityType<com.starhaven.industry.IndustryMachine> CRYO_CONDENSER = type("cryo_condenser",
        com.starhaven.industry.IndustryMachine::cryoCondenser, ModBlocks.CRYO_CONDENSER);
    public static final BlockEntityType<com.starhaven.destination.MethaneHarvesterBlockEntity> METHANE_HARVESTER = type("methane_harvester",
        com.starhaven.destination.MethaneHarvesterBlockEntity::new, ModBlocks.METHANE_HARVESTER);

    /** Stage 7: only so the client can draw the Fabricator's moving gantry (stores nothing). */
    public static final BlockEntityType<com.starhaven.fabricator.FabricatorBlockEntity> FABRICATOR = type("fabricator",
        com.starhaven.fabricator.FabricatorBlockEntity::new, ModBlocks.FABRICATOR);

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> BlockEntityType<T> type(String name,
            BlockEntityType.BlockEntitySupplier<T> factory, net.minecraft.world.level.block.Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id(name), BlockEntityType.Builder.of(factory, block).build(null));
    }

    private ModBlockEntities() {}

    public static void init() {}
}
