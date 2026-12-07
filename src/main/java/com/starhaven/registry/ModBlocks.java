package com.starhaven.registry;

import com.starhaven.Starhaven;
import com.starhaven.block.AirlockDoorBlock;
import com.starhaven.block.BatteryBlock;
import com.starhaven.block.FabricatorBlock;
import com.starhaven.block.HabitatBlock;
import com.starhaven.block.HabitatGlassBlock;
import com.starhaven.block.HabitatStyleBlocks;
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
    public static final Block HABITAT_PORT = register("habitat_port", new HabitatStyleBlocks.Port(hull(MapColor.COLOR_CYAN)));
    public static final Block HABITAT_GLASS = register("habitat_glass", new HabitatGlassBlock(glass()));
    public static final Block AIRLOCK_DOOR = register("airlock_door", new AirlockDoorBlock(hull(MapColor.SNOW).noOcclusion()));

    // Stage 3.5: hull variants chosen per position by ModuleLayout.style (same rules as the blocks above)
    public static final Block HABITAT_HULL_EDGE = register("habitat_hull_edge", new HabitatStyleBlocks.Edge(hull(MapColor.SNOW)
        .noOcclusion().lightLevel(s -> s.getValue(HabitatStyleBlocks.Edge.TRIM) == com.starhaven.habitat.ModuleLayout.Trim.LIGHT ? 8 : 0)));
    public static final Block HABITAT_RIB = register("habitat_rib", new HabitatStyleBlocks.Rib(hull(MapColor.COLOR_GRAY)));
    public static final Block HABITAT_WALL_PANEL = register("habitat_wall_panel", new HabitatStyleBlocks.Panel(hull(MapColor.SNOW)));
    public static final Block HABITAT_COLLAR = register("habitat_collar", new HabitatStyleBlocks.Collar(hull(MapColor.COLOR_GRAY)));
    public static final Block HABITAT_HAZARD_FRAME = register("habitat_hazard_frame", new HabitatStyleBlocks.Hazard(hull(MapColor.COLOR_YELLOW)
        .lightLevel(s -> s.getValue(HabitatStyleBlocks.Hazard.PART) == com.starhaven.habitat.ModuleLayout.Ring.TOP ? 11 : 0)));
    public static final Block HABITAT_BASE = register("habitat_base", new HabitatStyleBlocks.Base(hull(MapColor.COLOR_GRAY)));
    public static final Block HABITAT_FLOOR_TRIM = register("habitat_floor_trim", new HabitatStyleBlocks.FloorTrim(hull(MapColor.COLOR_GRAY)));
    public static final Block HABITAT_ROOF = register("habitat_roof", new HabitatStyleBlocks.Hull(hull(MapColor.SNOW)));
    public static final Block HABITAT_CEILING_LIGHT = register("habitat_ceiling_light", new HabitatStyleBlocks.Hull(hull(MapColor.SNOW)
        .lightLevel(s -> 15)));
    public static final Block HABITAT_WINDOW = register("habitat_window", new HabitatStyleBlocks.Window(glass()));
    public static final Block HABITAT_DOME_GLASS = register("habitat_dome_glass", new HabitatStyleBlocks.Dome(glass()
        .lightLevel(s -> s.getValue(HabitatStyleBlocks.Dome.SHAPE).lamp() ? 15 : 0)));

    // Machines
    public static final Block FABRICATOR = register("fabricator", new FabricatorBlock(machine().noOcclusion()));
    public static final Block FUEL_REFINERY = register("fuel_refinery", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0),
        FuelRefineryBlockEntity::new, () -> ModBlockEntities.FUEL_REFINERY));
    public static final Block OXYGEN_GENERATOR = register("oxygen_generator", new com.starhaven.block.OxygenGeneratorBlock(machine().noOcclusion().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 6 : 0),
        OxygenGeneratorBlockEntity::new, () -> ModBlockEntities.OXYGEN_GENERATOR));
    public static final Block BATTERY = register("battery", new BatteryBlock(machine().noOcclusion(), BatteryBlockEntity::new, () -> ModBlockEntities.BATTERY));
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

    // Stage 2: stations, docks, fuel and ships
    public static final Block DOCKING_PORT = register("docking_port", new com.starhaven.block.DockingPortBlock(
        machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 10 : 3)));
    public static final Block FUEL_STORAGE_TANK = register("fuel_storage_tank", new com.starhaven.block.FuelTankBlock(machine()));
    public static final Block SHIPYARD_CONSOLE = register("shipyard_console", new com.starhaven.block.PanelMachineBlock(
        machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 9 : 4), com.starhaven.machine.ShipyardBlockEntity::new,
        () -> ModBlockEntities.SHIPYARD, (p, pos, st) -> com.starhaven.space.Panels.openShipyard(p, pos)));
    public static final Block RESEARCH_STATION = register("research_station", new MachineBlock(
        machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 9 : 3), com.starhaven.machine.ResearchStationBlockEntity::new,
        () -> ModBlockEntities.RESEARCH_STATION));
    public static final Block ORBITAL_CRYSTALLIZER = register("orbital_crystallizer", new MachineBlock(
        machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 11 : 2), com.starhaven.machine.CrystallizerBlockEntity::new,
        () -> ModBlockEntities.CRYSTALLIZER));
    public static final Block TELESCOPE = register("telescope", com.starhaven.block.InteractiveBlocks.telescope(furniture().noOcclusion()));
    public static final Block ADVANCED_SOLAR_PANEL = register("advanced_solar_panel", new SolarPanelBlock(machine().noOcclusion(),
        com.starhaven.machine.SolarPanelBlockEntity::advanced, () -> ModBlockEntities.ADVANCED_SOLAR_PANEL));

    // Stage 2: living
    public static final Block HYDROPONIC_TRAY = register("hydroponic_tray", new com.starhaven.block.HydroponicTrayBlock(
        BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.0f).sound(SoundType.METAL).randomTicks()));
    public static final Block BUNK = register("bunk", com.starhaven.block.InteractiveBlocks.bunk(furniture().noOcclusion()));
    public static final Block LOCKER = register("locker", new com.starhaven.block.LockerBlock(furniture()));
    public static final Block CHAIR = register("chair", com.starhaven.block.InteractiveBlocks.chair(furniture().noOcclusion()));
    public static final Block TABLE = register("table", new com.starhaven.block.InteractiveBlocks.Table(furniture().noOcclusion()));
    public static final Block WALL_LAMP = register("wall_lamp", com.starhaven.block.InteractiveBlocks.wallLamp(
        furniture().noOcclusion().lightLevel(s -> 14)));
    public static final Block STATUS_DISPLAY = register("status_display", com.starhaven.block.InteractiveBlocks.statusDisplay(
        furniture().noOcclusion().lightLevel(s -> 6)));

    // Stage 2: lunar discoveries
    public static final Block ANORTHOSITE = register("anorthosite", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.QUARTZ).strength(1.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block SALVAGE_DEBRIS = register("salvage_debris", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.METAL).strength(2f, 6f).sound(SoundType.METAL).noOcclusion()));
    public static final Block DATA_TERMINAL = register("data_terminal", new com.starhaven.block.InteractiveBlocks.DataTerminal(
        BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0f, 1200f).sound(SoundType.METAL).noOcclusion()
            .lightLevel(s -> s.getValue(com.starhaven.block.InteractiveBlocks.DataTerminal.LOOTED) ? 0 : 5)));
    public static final Block WEATHERED_HULL = register("weathered_hull", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_WHITE).strength(3f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final Block DECK_PLATING = register("deck_plating", new HabitatBlock(hull(MapColor.COLOR_GRAY)));

    // Stage 2: the Wayfarer's interior (placed by the vessel, never by hand)
    public static final Block VESSEL_HULL = register("vessel_hull", new Block(vessel(MapColor.SNOW)));
    public static final Block VESSEL_FLOOR = register("vessel_floor", new Block(vessel(MapColor.COLOR_BLUE)));
    public static final Block VESSEL_WINDOW = register("vessel_window", new HabitatGlassBlock(vessel(MapColor.NONE)
        .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).sound(SoundType.GLASS)));
    public static final Block VESSEL_LIGHT = register("vessel_light", new Block(vessel(MapColor.SNOW).lightLevel(s -> 15)));
    public static final Block HELM_CONSOLE = register("helm_console", com.starhaven.block.InteractiveBlocks.helm(
        vessel(MapColor.COLOR_BLUE).noOcclusion().lightLevel(s -> 7)));
    public static final Block ENGINEERING_CONSOLE = register("engineering_console", com.starhaven.block.InteractiveBlocks.engineering(
        vessel(MapColor.COLOR_GRAY).lightLevel(s -> 5)));
    public static final Block VESSEL_HATCH = register("vessel_hatch", com.starhaven.block.InteractiveBlocks.hatch(vessel(MapColor.SNOW)));

    // Stage 3: Mars terrain
    public static final Block MARS_REGOLITH = register("mars_regolith", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.6f).sound(SoundType.SAND)));
    public static final Block MARS_DUST = register("mars_dust", new net.minecraft.world.level.block.ColoredFallingBlock(
        new net.minecraft.util.ColorRGBA(0xD9A47A), BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PINK).strength(0.5f)
            .sound(SoundType.SAND)));
    public static final Block MARS_ROCK = register("mars_rock", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_RED).strength(1.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block LAYERED_SEDIMENT = register("layered_sediment", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_YELLOW).strength(1.2f, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block MARS_BASALT = register("mars_basalt", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_BLACK).strength(1.8f, 6f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));
    public static final Block VOLCANIC_CINDER = register("volcanic_cinder", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_BROWN).strength(0.7f).sound(SoundType.GRAVEL)));
    public static final Block POLAR_ICE = register("polar_ice", new DropExperienceBlock(UniformInt.of(0, 1),
        BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.0f).requiresCorrectToolForDrops().sound(SoundType.GLASS)));
    public static final Block SUBSURFACE_ICE = register("subsurface_ice", new DropExperienceBlock(UniformInt.of(0, 2),
        BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(1.6f).requiresCorrectToolForDrops().sound(SoundType.GLASS)));
    public static final Block HEMATITE_ORE = register("hematite_ore", new DropExperienceBlock(UniformInt.of(1, 3),
        BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).strength(3f, 3f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final Block FERRIC_CLAY = register("ferric_clay", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_RED).strength(0.8f).sound(SoundType.GRAVEL)));

    // Stage 3: Mars infrastructure
    public static final Block WATER_EXTRACTOR = register("water_extractor", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 7 : 0),
        com.starhaven.machine.WaterExtractorBlockEntity::new, () -> ModBlockEntities.WATER_EXTRACTOR));
    public static final Block ATMOSPHERIC_PROCESSOR = register("atmospheric_processor", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0),
        com.starhaven.machine.AtmosphericProcessorBlockEntity::new, () -> ModBlockEntities.ATMOSPHERIC_PROCESSOR));
    public static final Block FUEL_CELL_GENERATOR = register("fuel_cell_generator", new MachineBlock(machine().noOcclusion().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 10 : 0),
        com.starhaven.machine.FuelCellBlockEntity::new, () -> ModBlockEntities.FUEL_CELL_GENERATOR));
    public static final Block BATTERY_BANK = register("battery_bank", new BatteryBlock(machine().noOcclusion(),com.starhaven.machine.BatteryBlockEntity::bank,
        () -> ModBlockEntities.BATTERY_BANK));
    public static final Block VEHICLE_CHARGING_PAD = register("vehicle_charging_pad", new com.starhaven.vehicle.ChargingPadBlock(
        machine().noOcclusion().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 6 : 0)));
    public static final Block GARAGE_CONSOLE = register("garage_console", com.starhaven.vehicle.Garage.consoleBlock(
        furniture().noOcclusion().lightLevel(s -> 6)));
    public static final Block SURVEY_BEACON = register("survey_beacon", new com.starhaven.explore.SurveyBeaconBlock(
        BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.0f, 6f).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 9)));
    public static final Block LAB_BENCH = register("lab_bench", new com.starhaven.block.FacingBlock(furniture().noOcclusion()));
    public static final Block EQUIPMENT_RACK = register("equipment_rack", new com.starhaven.block.LockerBlock(furniture()));
    public static final Block SHELTER_WALL = register("shelter_wall", new HabitatGlassBlock(hull(MapColor.COLOR_ORANGE)
        .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).sound(SoundType.WOOL)));
    public static final Block SHELTER_CORE = register("shelter_core", new com.starhaven.explore.ShelterCoreBlock(
        BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1.0f, 1200f).sound(SoundType.METAL).noOcclusion()
            .lightLevel(s -> 12).noLootTable()));

    /** Every block the Habitat Builder places as part of a module (see {@link #isHabitatPart}). */
    private static final java.util.Set<Block> HABITAT_PARTS = java.util.Set.of(HABITAT_HULL, HABITAT_FLOOR, HABITAT_LIGHT, HABITAT_PORT,
        HABITAT_GLASS, AIRLOCK_DOOR, DECK_PLATING, HABITAT_HULL_EDGE, HABITAT_RIB, HABITAT_WALL_PANEL, HABITAT_COLLAR,
        HABITAT_HAZARD_FRAME, HABITAT_BASE, HABITAT_FLOOR_TRIM, HABITAT_ROOF, HABITAT_CEILING_LIGHT, HABITAT_WINDOW, HABITAT_DOME_GLASS);

    // Stage 4: oxygen infrastructure
    public static final Block OXYGEN_PIPE = register("oxygen_pipe", new com.starhaven.oxygen.OxygenPipeBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.5f).sound(SoundType.METAL).noOcclusion()));
    // batch b03: shaped models (not full cubes; airtight in room walls through #starhaven:airtight)
    public static final Block OXYGEN_STORAGE_TANK = register("oxygen_storage_tank", new com.starhaven.oxygen.OxygenStorageBlock(machine().noOcclusion()));
    public static final Block LARGE_OXYGEN_STORAGE_TANK = register("large_oxygen_storage_tank", new com.starhaven.oxygen.OxygenStorageBlock(machine().noOcclusion()));
    public static final Block OXYGEN_DISTRIBUTOR = register("oxygen_distributor", new MachineBlock(machine().noOcclusion().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 7 : 0),
        com.starhaven.oxygen.OxygenDistributorBlockEntity::new, () -> ModBlockEntities.OXYGEN_DISTRIBUTOR));
    public static final Block OXYGEN_REFILL_STATION = register("oxygen_refill_station", new com.starhaven.oxygen.OxygenRefillStationBlock(
        machine().noOcclusion().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 2)));

    // Stage 4: destinations
    private static BlockBehaviour.Properties rock(MapColor c, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(hardness, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties soft(MapColor c, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(0.6f).sound(sound);
    }

    // Mercury
    public static final Block MERCURY_REGOLITH = register("mercury_regolith", new Block(soft(MapColor.COLOR_GRAY, SoundType.SAND)));
    public static final Block MERCURY_ROCK = register("mercury_rock", new Block(rock(MapColor.COLOR_BROWN, 1.8f)));
    public static final Block MERCURY_HOLLOWS = register("mercury_hollows", new Block(rock(MapColor.ICE, 1.2f).sound(SoundType.CALCITE)));
    public static final Block IMPACT_GLASS = register("impact_glass", new Block(rock(MapColor.COLOR_BLACK, 1.5f).sound(SoundType.GLASS)));
    // Venus
    public static final Block VENUS_REGOLITH = register("venus_regolith", new Block(soft(MapColor.TERRACOTTA_BROWN, SoundType.GRAVEL)));
    public static final Block VENUS_BASALT = register("venus_basalt", new Block(rock(MapColor.COLOR_BLACK, 2.0f).sound(SoundType.BASALT)));
    public static final Block SULFUR_CRUST = register("sulfur_crust", new DropExperienceBlock(UniformInt.of(0, 2), rock(MapColor.COLOR_YELLOW, 1.0f)
        .sound(SoundType.CALCITE)));
    public static final Block VENUS_TESSERA = register("venus_tessera", new Block(rock(MapColor.TERRACOTTA_LIGHT_GRAY, 2.2f)));
    // Asteroid belt
    public static final Block ASTEROID_ROCK = register("asteroid_rock", new Block(rock(MapColor.COLOR_BLACK, 1.6f).sound(SoundType.DEEPSLATE)));
    public static final Block METALLIC_ASTEROID = register("metallic_asteroid", new Block(rock(MapColor.METAL, 3.0f).sound(SoundType.METAL)));
    public static final Block IRIDIUM_ORE = register("iridium_ore", new DropExperienceBlock(UniformInt.of(2, 4), rock(MapColor.METAL, 4.0f)
        .sound(SoundType.METAL)));
    public static final Block ASTEROID_ICE = register("asteroid_ice", new DropExperienceBlock(UniformInt.of(0, 1), rock(MapColor.ICE, 1.0f)
        .sound(SoundType.GLASS)));
    // Europa
    public static final Block EUROPA_ICE = register("europa_ice", new Block(rock(MapColor.SNOW, 1.4f).sound(SoundType.GLASS)));
    public static final Block EUROPA_CHAOS_ICE = register("europa_chaos_ice", new Block(rock(MapColor.TERRACOTTA_ORANGE, 1.4f).sound(SoundType.GLASS)));
    public static final Block EUROPA_FROST = register("europa_frost", new Block(soft(MapColor.SNOW, SoundType.SNOW).strength(0.3f)));
    public static final Block EUROPA_SILT = register("europa_silt", new Block(soft(MapColor.COLOR_GRAY, SoundType.MUD)));
    public static final Block VENT_ROCK = register("vent_rock", new Block(rock(MapColor.COLOR_BLACK, 1.8f).sound(SoundType.BASALT)));
    public static final Block HYDROTHERMAL_VENT = register("hydrothermal_vent", new com.starhaven.destination.VentBlock(
        com.starhaven.destination.VentBlock.Kind.HYDROTHERMAL, rock(MapColor.COLOR_ORANGE, 1.8f).sound(SoundType.BASALT).lightLevel(s -> 8)));
    public static final Block VENT_SULFIDE_ORE = register("vent_sulfide_ore", new DropExperienceBlock(UniformInt.of(1, 3), rock(MapColor.GOLD, 2.5f)
        .sound(SoundType.BASALT)));
    // Saturn orbit
    public static final Block RING_ICE = register("ring_ice", new DropExperienceBlock(UniformInt.of(0, 1), rock(MapColor.ICE, 0.9f).sound(SoundType.GLASS)));
    // Titan
    public static final Block THOLIN_SAND = register("tholin_sand", new net.minecraft.world.level.block.ColoredFallingBlock(
        new net.minecraft.util.ColorRGBA(0x6B4220), soft(MapColor.TERRACOTTA_BROWN, SoundType.SAND).strength(0.5f)));
    public static final Block TITAN_BEDROCK_ICE = register("titan_bedrock_ice", new Block(rock(MapColor.COLOR_LIGHT_BLUE, 2.2f).sound(SoundType.GLASS)));
    public static final Block TITAN_PEBBLES = register("titan_pebbles", new Block(soft(MapColor.TERRACOTTA_BROWN, SoundType.GRAVEL)));
    public static final Block LIQUID_METHANE = register("liquid_methane", new com.starhaven.destination.LiquidMethaneBlock(
        BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).strength(100f).noLootTable().noOcclusion().replaceable()
            .sound(SoundType.EMPTY).isViewBlocking((st, l, p) -> false).isSuffocating((st, l, p) -> false)));
    // Enceladus
    public static final Block ENCELADUS_SNOW = register("enceladus_snow", new Block(soft(MapColor.SNOW, SoundType.SNOW).strength(0.3f)));
    public static final Block ENCELADUS_ICE = register("enceladus_ice", new Block(rock(MapColor.ICE, 1.3f).sound(SoundType.GLASS)));
    public static final Block TIGER_STRIPE_ICE = register("tiger_stripe_ice", new Block(rock(MapColor.COLOR_BLUE, 1.5f).sound(SoundType.GLASS)));
    public static final Block GEYSER_VENT = register("geyser_vent", new com.starhaven.destination.GeyserVentBlock(
        rock(MapColor.COLOR_BLUE, 1.5f).sound(SoundType.GLASS).lightLevel(s -> 3)));
    // Stage 4 machines
    public static final Block ASTEROID_DRILL = register("asteroid_drill", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 9 : 0),
        com.starhaven.destination.AsteroidDrillBlockEntity::new, () -> ModBlockEntities.ASTEROID_DRILL));
    public static final Block METHANE_HARVESTER = register("methane_harvester", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0),
        com.starhaven.destination.MethaneHarvesterBlockEntity::new, () -> ModBlockEntities.METHANE_HARVESTER));

    // Stage 5: planetary power (environment-powered generators) and industry
    public static final Block VENT_GENERATOR = register("vent_generator", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 9 : 0),
        com.starhaven.industry.EnvironmentGenerator::vent, () -> ModBlockEntities.VENT_GENERATOR));
    public static final Block GEOTHERMAL_GENERATOR = register("geothermal_generator", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 10 : 0),
        com.starhaven.industry.EnvironmentGenerator::geothermal, () -> ModBlockEntities.GEOTHERMAL_GENERATOR));
    /** Stage 7: a 1 x 3 x 1 multi-block (foundation, mast, nacelle; the rotor is drawn by the client); old ones stay compact. */
    public static final Block WIND_TURBINE = register("wind_turbine", new com.starhaven.block.MultiblockMachineBlock(machine().noOcclusion()
        .lightLevel(s -> s.getValue(MachineBlock.LIT) ? 5 : 0), com.starhaven.industry.EnvironmentGenerator::wind,
        () -> ModBlockEntities.WIND_TURBINE, com.starhaven.block.MachineForms.WIND, null));
    public static final Block WIND_TURBINE_PART = register("wind_turbine_part", new com.starhaven.block.MachinePartBlock(machine().noOcclusion(),
        () -> com.starhaven.block.MachineForms.WIND));
    public static final Block GEYSER_TAP = register("geyser_tap", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 7 : 0),
        com.starhaven.industry.EnvironmentGenerator::geyser, () -> ModBlockEntities.GEYSER_TAP));
    public static final Block ARC_FURNACE = register("arc_furnace", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 12 : 0),
        com.starhaven.industry.IndustryMachine::arcFurnace, () -> ModBlockEntities.ARC_FURNACE));
    public static final Block REGOLITH_PROCESSOR = register("regolith_processor", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 7 : 0),
        com.starhaven.industry.IndustryMachine::regolithProcessor, () -> ModBlockEntities.REGOLITH_PROCESSOR));
    public static final Block ATMOSPHERIC_COLLECTOR = register("atmospheric_collector", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 7 : 0),
        com.starhaven.industry.IndustryMachine::atmosphericCollector, () -> ModBlockEntities.ATMOSPHERIC_COLLECTOR));
    /** Stage 5: Elevator Pad — jump to ride up to the next pad in the column, sneak to ride down. */
    public static final Block HABITAT_ELEVATOR = register("habitat_elevator", new Block(BlockBehaviour.Properties.of()
        .mapColor(net.minecraft.world.level.material.MapColor.SNOW).strength(3.0f, 6.0f).requiresCorrectToolForDrops()
        .sound(net.minecraft.world.level.block.SoundType.METAL).lightLevel(s -> 6)));
    /** Stage 5 capstones: the Deep-Space Relay (Saturn orbit) and the Interstellar Navigation Array (any orbit). */
    public static final Block DEEP_SPACE_RELAY = register("deep_space_relay", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 10 : 2),
        com.starhaven.capstone.DeepSpaceRelay::new, () -> ModBlockEntities.DEEP_SPACE_RELAY) {
        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, net.minecraft.world.level.block.state.BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(com.starhaven.capstone.DeepSpaceRelay.MODE);   // Stage 7J: aligning sweep / locked on (default 0)
        }
    });
    public static final Block INTERSTELLAR_NAV_ARRAY = register("interstellar_nav_array", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 10 : 2),
        com.starhaven.capstone.InterstellarNavArray::new, () -> ModBlockEntities.INTERSTELLAR_NAV_ARRAY));
    public static final Block SURVEY_SCANNER = register("survey_scanner", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 2),
        com.starhaven.industry.SurveyScanner::new, () -> ModBlockEntities.SURVEY_SCANNER));
    // Stage 5 landing pads: deck plates and markings to build the pad, and always-on landing lights
    public static final Block LANDING_PAD = register("landing_pad", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
        .strength(2.0f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final Block LANDING_PAD_MARKING = register("landing_pad_marking", new net.minecraft.world.level.block.HorizontalDirectionalBlock(
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL)) {
        @Override protected com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.block.HorizontalDirectionalBlock> codec() {
            return simpleCodec(p -> this);
        }
        @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, net.minecraft.world.level.block.state.BlockState> b) {
            b.add(FACING);
        }
        @Override public net.minecraft.world.level.block.state.BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
        }
    });
    public static final Block LANDING_LIGHT = register("landing_light", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
        .strength(1.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.GLASS).lightLevel(s -> 15)));
    public static final Block CRYO_CONDENSER = register("cryo_condenser", new MachineBlock(machine().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0),
        com.starhaven.industry.IndustryMachine::cryoCondenser, () -> ModBlockEntities.CRYO_CONDENSER));

    private ModBlocks() {}

    /** A block of a habitat module: Stage 1 hull family or one of its Stage 3.5 variants. */
    public static boolean isHabitatPart(net.minecraft.world.level.block.state.BlockState state) {
        return HABITAT_PARTS.contains(state.getBlock());
    }

    private static BlockBehaviour.Properties glass() {
        return hull(MapColor.NONE).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).sound(SoundType.GLASS);
    }

    private static BlockBehaviour.Properties furniture() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.5f, 6f).sound(SoundType.METAL);
    }

    /** Vessel interior structure: as permanent as the vessel itself. */
    private static BlockBehaviour.Properties vessel(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3_600_000f).sound(SoundType.METAL)
            .pushReaction(PushReaction.BLOCK).noLootTable();
    }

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
