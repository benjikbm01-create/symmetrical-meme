package com.starhaven.registry;

import com.starhaven.Starhaven;
import com.starhaven.item.EmergencyBeaconItem;
import com.starhaven.item.HabitatBuilderItem;
import com.starhaven.item.HintItem;
import com.starhaven.item.OxygenTankItem;
import com.starhaven.item.PdaItem;
import com.starhaven.item.ScannerItem;
import com.starhaven.item.SkylarkKitItem;
import com.starhaven.item.SpacesuitItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

public final class ModItems {

    private static final List<Item> TAB_ORDER = new ArrayList<>();
    /** Ids kept registered for old saves but no longer part of play (not in the creative tab, no recipe). The three
     *  radiation items were retired when radiation was removed (DECISIONS 111; see {@code survival.RadiationRetired}). */
    private static final java.util.Set<String> RETIRED = java.util.Set.of("emergency_beacon",
        "suit_radiation_shielding", "upgrade_radiation_shielding", "habitat_radiation_lining");

    public static final Holder<ArmorMaterial> SPACESUIT_MATERIAL = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL,
        Starhaven.id("spacesuit"), new ArmorMaterial(defense(), 9, SoundEvents.ARMOR_EQUIP_IRON,
            () -> Ingredient.of(Items.IRON_INGOT), List.of(new ArmorMaterial.Layer(Starhaven.id("spacesuit"))), 0.0f, 0.0f));

    // Tools and equipment
    public static final Item PDA = register("pda", new PdaItem(new Item.Properties().stacksTo(1)));
    public static final Item SCANNER = register("scanner", new ScannerItem(new Item.Properties().stacksTo(1)));
    public static final Item HABITAT_BUILDER = register("habitat_builder", new HabitatBuilderItem(new Item.Properties().stacksTo(1)));
    public static final Item SPACESUIT_HELMET = register("spacesuit_helmet", suit(ArmorItem.Type.HELMET));
    public static final Item SPACESUIT_CHESTPLATE = register("spacesuit_chestplate", suit(ArmorItem.Type.CHESTPLATE));
    public static final Item SPACESUIT_LEGGINGS = register("spacesuit_leggings", suit(ArmorItem.Type.LEGGINGS));
    public static final Item SPACESUIT_BOOTS = register("spacesuit_boots", suit(ArmorItem.Type.BOOTS));
    public static final Item OXYGEN_TANK = register("oxygen_tank", new OxygenTankItem(new Item.Properties().stacksTo(1)));
    public static final Item HIGH_CAPACITY_OXYGEN_TANK = register("high_capacity_oxygen_tank",
        new OxygenTankItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item EMERGENCY_BEACON = register("emergency_beacon", new EmergencyBeaconItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // Machines and habitat
    public static final Item FABRICATOR = block(ModBlocks.FABRICATOR);
    public static final Item FUEL_REFINERY = block(ModBlocks.FUEL_REFINERY);
    public static final Item SOLAR_PANEL = block(ModBlocks.SOLAR_PANEL);
    public static final Item BATTERY = block(ModBlocks.BATTERY);
    public static final Item OXYGEN_GENERATOR = block(ModBlocks.OXYGEN_GENERATOR);
    public static final Item POWER_CABLE = block(ModBlocks.POWER_CABLE);

    // Materials
    public static final Item CIRCUIT_BOARD = simple("circuit_board");
    public static final Item STRUCTURAL_PANEL = simple("structural_panel");
    public static final Item FUEL_CANISTER = simple("fuel_canister", new Item.Properties().stacksTo(16));
    public static final Item RAW_ILMENITE = simple("raw_ilmenite");
    public static final Item TITANIUM_INGOT = simple("titanium_ingot");
    public static final Item LUNAR_ICE_CRYSTAL = simple("lunar_ice_crystal");

    // Spacecraft
    public static final Item ROCKET_ENGINE = simple("rocket_engine");
    public static final Item FUEL_TANK = simple("fuel_tank");
    public static final Item COCKPIT_MODULE = simple("cockpit_module");
    public static final Item LANDING_GEAR = simple("landing_gear");
    public static final Item SKYLARK_KIT = register("skylark_kit", new SkylarkKitItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Stage 2: stations, docks, ships
    public static final Item STATION_KIT = register("station_kit", new HintItem("station_kit", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Item DOCKING_PORT = block(ModBlocks.DOCKING_PORT);
    public static final Item FUEL_STORAGE_TANK = block(ModBlocks.FUEL_STORAGE_TANK);
    public static final Item SHIPYARD_CONSOLE = block(ModBlocks.SHIPYARD_CONSOLE);
    public static final Item UPGRADE_FUEL_POD = upgrade("upgrade_fuel_pod");
    public static final Item UPGRADE_EFFICIENT_ENGINE = upgrade("upgrade_efficient_engine");
    public static final Item UPGRADE_CARGO_POD = upgrade("upgrade_cargo_pod");
    public static final Item UPGRADE_HEAT_SHIELD = upgrade("upgrade_heat_shield");
    public static final Item UPGRADE_BATTERY_PACK = upgrade("upgrade_battery_pack");
    public static final Item REPAIR_KIT = register("repair_kit", new HintItem("repair_kit", new Item.Properties().stacksTo(8)));

    // Stage 2: science and power
    public static final Item RESEARCH_STATION = block(ModBlocks.RESEARCH_STATION);
    public static final Item ORBITAL_CRYSTALLIZER = block(ModBlocks.ORBITAL_CRYSTALLIZER);
    public static final Item TELESCOPE = block(ModBlocks.TELESCOPE);
    public static final Item ADVANCED_SOLAR_PANEL = block(ModBlocks.ADVANCED_SOLAR_PANEL);
    public static final Item PHOTONIC_CRYSTAL = simple("photonic_crystal", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item SALVAGED_COMPONENTS = simple("salvaged_components");
    public static final Item PROBE_DATA_CORE = simple("probe_data_core", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Item ROVER_DRIVE_UNIT = simple("rover_drive_unit", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Item OUTPOST_RESEARCH_LOG = simple("outpost_research_log", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    // Stage 2: suit modules
    public static final Item SUIT_OXYGEN_RESERVE = suitModule("suit_oxygen_reserve");
    public static final Item SUIT_THERMAL_LINING = suitModule("suit_thermal_lining");
    public static final Item SUIT_RADIATION_SHIELDING = suitModule("suit_radiation_shielding");
    public static final Item SUIT_MANEUVERING_UNIT = suitModule("suit_maneuvering_unit");
    public static final Item SUIT_HELMET_LAMP = suitModule("suit_helmet_lamp");

    // Stage 2: living
    public static final Item HYDROPONIC_TRAY = block(ModBlocks.HYDROPONIC_TRAY);
    public static final Item BUNK = block(ModBlocks.BUNK);
    public static final Item LOCKER = block(ModBlocks.LOCKER);
    public static final Item CHAIR = block(ModBlocks.CHAIR);
    public static final Item TABLE = block(ModBlocks.TABLE);
    public static final Item WALL_LAMP = block(ModBlocks.WALL_LAMP);
    public static final Item STATUS_DISPLAY = block(ModBlocks.STATUS_DISPLAY);

    // Lunar blocks
    public static final Item LUNAR_REGOLITH = block(ModBlocks.LUNAR_REGOLITH);
    public static final Item LUNAR_BASALT = block(ModBlocks.LUNAR_BASALT);
    public static final Item LUNAR_ROCK = block(ModBlocks.LUNAR_ROCK);
    public static final Item ILMENITE_ORE = block(ModBlocks.ILMENITE_ORE);
    public static final Item LUNAR_ICE = block(ModBlocks.LUNAR_ICE);
    public static final Item ANORTHOSITE = block(ModBlocks.ANORTHOSITE);
    public static final Item WEATHERED_HULL = block(ModBlocks.WEATHERED_HULL);

    // Stage 3: Mars
    public static final Item MARS_REGOLITH = block(ModBlocks.MARS_REGOLITH);
    public static final Item MARS_DUST = block(ModBlocks.MARS_DUST);
    public static final Item MARS_ROCK = block(ModBlocks.MARS_ROCK);
    public static final Item LAYERED_SEDIMENT = block(ModBlocks.LAYERED_SEDIMENT);
    public static final Item MARS_BASALT = block(ModBlocks.MARS_BASALT);
    public static final Item VOLCANIC_CINDER = block(ModBlocks.VOLCANIC_CINDER);
    public static final Item POLAR_ICE = block(ModBlocks.POLAR_ICE);
    public static final Item SUBSURFACE_ICE = block(ModBlocks.SUBSURFACE_ICE);
    public static final Item HEMATITE_ORE = block(ModBlocks.HEMATITE_ORE);
    public static final Item FERRIC_CLAY = block(ModBlocks.FERRIC_CLAY);
    public static final Item RAW_HEMATITE = simple("raw_hematite");
    public static final Item CERAMIC_COMPOSITE = simple("ceramic_composite");
    public static final Item HEMATITE_CONCRETION = simple("hematite_concretion", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item SAMPLE_CANISTER = register("sample_canister", new com.starhaven.science.SampleCanisterItem(new Item.Properties().stacksTo(16)));
    public static final Item ATMOSPHERIC_SAMPLE = simple("atmospheric_sample", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Item SURVEY_RECORDS = simple("survey_records", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Item VEHICLE_BAY_SCHEMATICS = simple("vehicle_bay_schematics", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Item EXOSUIT_ACTUATOR_DATA = simple("exosuit_actuator_data", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Item WATER_CANISTER = register("water_canister", new com.starhaven.item.WaterCanisterItem(new Item.Properties().stacksTo(1)));

    // Stage 3: infrastructure
    public static final Item WATER_EXTRACTOR = block(ModBlocks.WATER_EXTRACTOR);
    public static final Item ATMOSPHERIC_PROCESSOR = block(ModBlocks.ATMOSPHERIC_PROCESSOR);
    public static final Item FUEL_CELL_GENERATOR = block(ModBlocks.FUEL_CELL_GENERATOR);
    public static final Item BATTERY_BANK = block(ModBlocks.BATTERY_BANK);
    public static final Item VEHICLE_CHARGING_PAD = block(ModBlocks.VEHICLE_CHARGING_PAD);
    public static final Item GARAGE_CONSOLE = block(ModBlocks.GARAGE_CONSOLE);
    public static final Item SURVEY_BEACON = block(ModBlocks.SURVEY_BEACON);
    public static final Item LAB_BENCH = block(ModBlocks.LAB_BENCH);
    public static final Item EQUIPMENT_RACK = block(ModBlocks.EQUIPMENT_RACK);

    // Stage 3: vehicles
    public static final Item PATHFINDER_ROVER_KIT = register("pathfinder_rover_kit", new com.starhaven.vehicle.VehicleKitItem(
        () -> ModEntities.ROVER, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item STRIDER_EXOSUIT_KIT = register("strider_exosuit_kit", new com.starhaven.vehicle.VehicleKitItem(
        () -> ModEntities.EXOSUIT, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item PACKED_ROVER = register("packed_rover", new com.starhaven.vehicle.PackedVehicleItem(
        () -> ModEntities.ROVER, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Item PACKED_EXOSUIT = register("packed_exosuit", new com.starhaven.vehicle.PackedVehicleItem(
        () -> ModEntities.EXOSUIT, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Item ROVER_BATTERY_CELL = vehicleUpgrade("rover_battery_cell");
    // Stage 4: the Selkie Submersible
    public static final Item SELKIE_SUBMERSIBLE_KIT = register("selkie_submersible_kit", new com.starhaven.vehicle.VehicleKitItem(
        () -> ModEntities.SUBMERSIBLE, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item PACKED_SUBMERSIBLE = register("packed_submersible", new com.starhaven.vehicle.PackedVehicleItem(
        () -> ModEntities.SUBMERSIBLE, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Item SUB_BATTERY_CELL = vehicleUpgrade("sub_battery_cell");
    public static final Item SUB_OXYGEN_TANK = vehicleUpgrade("sub_oxygen_tank");
    public static final Item SUB_PRESSURE_HULL = vehicleUpgrade("sub_pressure_hull");
    public static final Item SUB_CARGO_POD = vehicleUpgrade("sub_cargo_pod");
    public static final Item SUB_FLOODLIGHTS = vehicleUpgrade("sub_floodlights");
    public static final Item SUB_SONAR = vehicleUpgrade("sub_sonar");
    public static final Item SUB_EFFICIENT_THRUSTERS = vehicleUpgrade("sub_efficient_thrusters");
    public static final Item ROVER_CARGO_RACK = vehicleUpgrade("rover_cargo_rack");
    public static final Item TORQUE_MOTORS = vehicleUpgrade("torque_motors");
    public static final Item ROVER_FLOODLIGHTS = vehicleUpgrade("rover_floodlights");
    public static final Item SCANNER_MAST = vehicleUpgrade("scanner_mast");
    public static final Item DRILL_ARM = vehicleUpgrade("drill_arm");
    public static final Item JUMP_JETS = vehicleUpgrade("jump_jets");
    public static final Item STORAGE_PODS = vehicleUpgrade("storage_pods");
    public static final Item THERMAL_PLATING = vehicleUpgrade("thermal_plating");
    public static final Item EXOSUIT_BATTERY = vehicleUpgrade("exosuit_battery");
    public static final Item PORTABLE_POWER_CELL = register("portable_power_cell", new com.starhaven.vehicle.PowerCellItem(new Item.Properties().stacksTo(8)));

    // Stage 3: exploration equipment
    public static final Item RESOURCE_DETECTOR = register("resource_detector", new com.starhaven.explore.ResourceDetectorItem(24,
        new Item.Properties().stacksTo(1)));
    public static final Item ADVANCED_RESOURCE_DETECTOR = register("advanced_resource_detector", new com.starhaven.explore.ResourceDetectorItem(48,
        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item EMERGENCY_SHELTER_PACK = register("emergency_shelter_pack", new com.starhaven.explore.ShelterPackItem(
        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item JETPACK = suitModule("jetpack");

    // Stage 4: finite oxygen
    public static final Item OXYGEN_PIPE = block(ModBlocks.OXYGEN_PIPE);
    public static final Item OXYGEN_STORAGE_TANK = block(ModBlocks.OXYGEN_STORAGE_TANK);
    public static final Item LARGE_OXYGEN_STORAGE_TANK = block(ModBlocks.LARGE_OXYGEN_STORAGE_TANK);
    public static final Item OXYGEN_DISTRIBUTOR = block(ModBlocks.OXYGEN_DISTRIBUTOR);
    public static final Item OXYGEN_REFILL_STATION = block(ModBlocks.OXYGEN_REFILL_STATION);
    public static final Item SUIT_LIFE_SUPPORT = suitModule("suit_life_support");
    public static final Item UPGRADE_OXYGEN_TANKS = upgrade("upgrade_oxygen_tanks");
    public static final Item UPGRADE_THERMAL_SHIELDING = upgrade("upgrade_thermal_shielding");
    public static final Item UPGRADE_RADIATION_SHIELDING = upgrade("upgrade_radiation_shielding");
    public static final Item UPGRADE_PRESSURE_HULL = upgrade("upgrade_pressure_hull");
    public static final Item UPGRADE_DEEP_SPACE_DRIVE = upgrade("upgrade_deep_space_drive");
    public static final Item UPGRADE_ION_DRIVE = upgrade("upgrade_ion_drive");
    public static final Item UPGRADE_INTERSTELLAR_DRIVE = upgrade("upgrade_interstellar_drive");
    // Stage 4: destinations
    public static final Item MERCURY_REGOLITH = block(ModBlocks.MERCURY_REGOLITH);
    public static final Item MERCURY_ROCK = block(ModBlocks.MERCURY_ROCK);
    public static final Item MERCURY_HOLLOWS = block(ModBlocks.MERCURY_HOLLOWS);
    public static final Item IMPACT_GLASS = block(ModBlocks.IMPACT_GLASS);
    public static final Item VENUS_REGOLITH = block(ModBlocks.VENUS_REGOLITH);
    public static final Item VENUS_BASALT = block(ModBlocks.VENUS_BASALT);
    public static final Item SULFUR_CRUST = block(ModBlocks.SULFUR_CRUST);
    public static final Item VENUS_TESSERA = block(ModBlocks.VENUS_TESSERA);
    public static final Item ASTEROID_ROCK = block(ModBlocks.ASTEROID_ROCK);
    public static final Item METALLIC_ASTEROID = block(ModBlocks.METALLIC_ASTEROID);
    public static final Item IRIDIUM_ORE = block(ModBlocks.IRIDIUM_ORE);
    public static final Item ASTEROID_ICE = block(ModBlocks.ASTEROID_ICE);
    public static final Item EUROPA_ICE = block(ModBlocks.EUROPA_ICE);
    public static final Item EUROPA_CHAOS_ICE = block(ModBlocks.EUROPA_CHAOS_ICE);
    public static final Item EUROPA_FROST = block(ModBlocks.EUROPA_FROST);
    public static final Item EUROPA_SILT = block(ModBlocks.EUROPA_SILT);
    public static final Item VENT_ROCK = block(ModBlocks.VENT_ROCK);
    public static final Item HYDROTHERMAL_VENT = block(ModBlocks.HYDROTHERMAL_VENT);
    public static final Item VENT_SULFIDE_ORE = block(ModBlocks.VENT_SULFIDE_ORE);
    public static final Item RING_ICE = block(ModBlocks.RING_ICE);
    public static final Item THOLIN_SAND = block(ModBlocks.THOLIN_SAND);
    public static final Item TITAN_BEDROCK_ICE = block(ModBlocks.TITAN_BEDROCK_ICE);
    public static final Item TITAN_PEBBLES = block(ModBlocks.TITAN_PEBBLES);
    public static final Item ENCELADUS_SNOW = block(ModBlocks.ENCELADUS_SNOW);
    public static final Item ENCELADUS_ICE = block(ModBlocks.ENCELADUS_ICE);
    public static final Item TIGER_STRIPE_ICE = block(ModBlocks.TIGER_STRIPE_ICE);
    public static final Item GEYSER_VENT = block(ModBlocks.GEYSER_VENT);
    public static final Item ASTEROID_DRILL = block(ModBlocks.ASTEROID_DRILL);
    public static final Item METHANE_HARVESTER = block(ModBlocks.METHANE_HARVESTER);
    // Stage 5: planetary power and industry
    public static final Item VENT_GENERATOR = block(ModBlocks.VENT_GENERATOR);
    public static final Item GEOTHERMAL_GENERATOR = block(ModBlocks.GEOTHERMAL_GENERATOR);
    public static final Item WIND_TURBINE = block(ModBlocks.WIND_TURBINE);
    public static final Item GEYSER_TAP = block(ModBlocks.GEYSER_TAP);
    public static final Item ARC_FURNACE = block(ModBlocks.ARC_FURNACE);
    public static final Item REGOLITH_PROCESSOR = block(ModBlocks.REGOLITH_PROCESSOR);
    public static final Item ATMOSPHERIC_COLLECTOR = block(ModBlocks.ATMOSPHERIC_COLLECTOR);
    public static final Item CRYO_CONDENSER = block(ModBlocks.CRYO_CONDENSER);
    public static final Item SURVEY_SCANNER = block(ModBlocks.SURVEY_SCANNER);
    public static final Item DEEP_SPACE_RELAY = block(ModBlocks.DEEP_SPACE_RELAY);
    public static final Item HABITAT_ELEVATOR = block(ModBlocks.HABITAT_ELEVATOR);
    /** Stage 5 food: a sealed meal from your own harvest — filling, slow to spoil your appetite, stacks of 16. */
    public static final Item SPACE_RATION = register("space_ration", new Item(new Item.Properties().stacksTo(16)
        .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(10).saturationModifier(0.9f).build())));
    public static final Item INTERSTELLAR_NAV_ARRAY = block(ModBlocks.INTERSTELLAR_NAV_ARRAY);
    public static final Item LANDING_PAD = block(ModBlocks.LANDING_PAD);
    public static final Item LANDING_PAD_MARKING = block(ModBlocks.LANDING_PAD_MARKING);
    public static final Item LANDING_LIGHT = block(ModBlocks.LANDING_LIGHT);
    public static final Item CONDUCTIVE_ALLOY = register("conductive_alloy", new Item(new Item.Properties()));
    public static final Item PHOTOVOLTAIC_WAFER = register("photovoltaic_wafer", new Item(new Item.Properties()));
    public static final Item ADVANCED_POLYMER = register("advanced_polymer", new Item(new Item.Properties()));
    public static final Item SUPERCONDUCTOR = register("superconductor", new Item(new Item.Properties()));
    public static final Item ENERGY_CELL = register("energy_cell", new Item(new Item.Properties().stacksTo(16)));
    public static final Item RAW_IRIDIUM = simple("raw_iridium");
    public static final Item IRIDIUM_INGOT = simple("iridium_ingot");
    public static final Item SULFUR = simple("sulfur");
    public static final Item PRESSURE_CERAMIC = simple("pressure_ceramic");
    public static final Item VENT_MINERALS = simple("vent_minerals", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item THERMAL_SURVEY_DATA = simple("thermal_survey_data", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item PROBE_TELEMETRY = simple("probe_telemetry", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item MINING_SURVEY_LOG = simple("mining_survey_log", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item MAGNETOSPHERE_DATA = simple("magnetosphere_data", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item OCEAN_SAMPLES = simple("ocean_samples", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item RING_PARTICLE_DATA = simple("ring_particle_data", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item HYDROCARBON_SAMPLES = simple("hydrocarbon_samples", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item PLUME_CRYSTAL = simple("plume_crystal", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item SUIT_PRESSURE_LAYER = suitModule("suit_pressure_layer");
    public static final Item HABITAT_INSULATION = register("habitat_insulation", new com.starhaven.habitat.HabitatPlatingItem(
        com.starhaven.habitat.HabitatModule.Plating.INSULATION, new Item.Properties().stacksTo(16)));
    public static final Item HABITAT_RADIATION_LINING = register("habitat_radiation_lining", new com.starhaven.habitat.HabitatPlatingItem(
        com.starhaven.habitat.HabitatModule.Plating.RADIATION, new Item.Properties().stacksTo(16)));
    public static final Item HABITAT_PRESSURE_PLATING = register("habitat_pressure_plating", new com.starhaven.habitat.HabitatPlatingItem(
        com.starhaven.habitat.HabitatModule.Plating.PRESSURE, new Item.Properties().stacksTo(16)));
    public static final Item OXYGEN_CANDLE = register("oxygen_candle", new com.starhaven.item.OxygenCandleItem(new Item.Properties().stacksTo(8)));

    public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Starhaven.id("main"),
        FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starhaven.main"))
            .icon(() -> new ItemStack(SKYLARK_KIT))
            .displayItems((params, output) -> TAB_ORDER.forEach(item -> {
                ItemStack stack = new ItemStack(item);
                // Creative only: a full tank and shelter pack next to the empty ones survival crafting makes.
                if (com.starhaven.survival.Oxygen.capacity(stack) > 0) {
                    com.starhaven.survival.Oxygen.setStored(stack, 0);
                    output.accept(stack);
                    stack = stack.copy();
                    com.starhaven.survival.Oxygen.setStored(stack, com.starhaven.survival.Oxygen.capacity(stack));
                } else if (item instanceof com.starhaven.explore.ShelterPackItem) {
                    com.starhaven.explore.ShelterPackItem.setOxygen(stack, com.starhaven.explore.ShelterPackItem.capacity());
                }
                output.accept(stack);
            }))
            .build());

    private ModItems() {}

    private static EnumMap<ArmorItem.Type, Integer> defense() {
        EnumMap<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
        map.put(ArmorItem.Type.HELMET, 2);
        map.put(ArmorItem.Type.CHESTPLATE, 5);
        map.put(ArmorItem.Type.LEGGINGS, 4);
        map.put(ArmorItem.Type.BOOTS, 2);
        map.put(ArmorItem.Type.BODY, 5);
        return map;
    }

    private static Item suit(ArmorItem.Type type) {
        return new SpacesuitItem(SPACESUIT_MATERIAL, type, new Item.Properties().durability(type.getDurability(20)));
    }

    private static Item upgrade(String name) {
        return register(name, new com.starhaven.item.UpgradeItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    private static Item vehicleUpgrade(String name) {
        return register(name, new com.starhaven.vehicle.VehicleUpgradeItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    private static Item suitModule(String name) {
        return register(name, new com.starhaven.item.SuitModuleItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    private static Item simple(String name) {
        return simple(name, new Item.Properties());
    }

    private static Item simple(String name, Item.Properties properties) {
        return register(name, new HintItem(name, properties));
    }

    private static Item block(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return register(name, new com.starhaven.item.HintBlockItem(block, name, new Item.Properties()));
    }

    private static Item register(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        if (!RETIRED.contains(name)) TAB_ORDER.add(registered);
        return registered;
    }

    public static void init() {}
}
