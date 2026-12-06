package com.starhaven.fabricator;

import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Every Fabricator blueprint of Stage 1. Ingredients are ordinary survival materials (Earth) or lunar materials; no
 * long chains of intermediates — only the Circuit Board and the Structural Panel are shared parts.
 */
public final class FabricatorRecipes {

    private static final List<FabricatorRecipe> ALL = new ArrayList<>();

    private FabricatorRecipes() {}

    public static List<FabricatorRecipe> all() {
        if (ALL.isEmpty()) build();
        return ALL;
    }

    public static Optional<FabricatorRecipe> byId(String id) {
        return all().stream().filter(r -> r.id().equals(id)).findFirst();
    }

    private static void add(String id, Category category, Item result, int count, String discovery, Part... parts) {
        ALL.add(new FabricatorRecipe(id, category, result, count, List.of(parts), discovery));
    }

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static void build() {
        Part wool2 = Part.tag(ItemTags.WOOL, 2, Component.translatable("fabricator.starhaven.any_wool"));
        Part wool3 = Part.tag(ItemTags.WOOL, 3, Component.translatable("fabricator.starhaven.any_wool"));

        // Tools
        add("scanner", Category.TOOLS, ModItems.SCANNER, 1, null,
            p(Items.IRON_INGOT, 2), p(Items.COPPER_INGOT, 2), p(Items.GLASS_PANE, 1), p(Items.REDSTONE, 2));
        add("habitat_builder", Category.TOOLS, ModItems.HABITAT_BUILDER, 1, null,
            p(Items.IRON_INGOT, 3), p(Items.COPPER_INGOT, 2), p(Items.REDSTONE, 2), p(Items.GLASS_PANE, 1));
        add("pda", Category.TOOLS, ModItems.PDA, 1, null,
            p(Items.COPPER_INGOT, 2), p(Items.GLASS_PANE, 1), p(Items.REDSTONE, 1));

        // Equipment
        add("spacesuit_helmet", Category.EQUIPMENT, ModItems.SPACESUIT_HELMET, 1, null,
            p(Items.IRON_INGOT, 3), p(Items.GLASS, 2), wool2);
        add("spacesuit_chestplate", Category.EQUIPMENT, ModItems.SPACESUIT_CHESTPLATE, 1, null,
            p(Items.IRON_INGOT, 5), p(Items.COPPER_INGOT, 1), wool3);
        add("spacesuit_leggings", Category.EQUIPMENT, ModItems.SPACESUIT_LEGGINGS, 1, null,
            p(Items.IRON_INGOT, 4), wool3);
        add("spacesuit_boots", Category.EQUIPMENT, ModItems.SPACESUIT_BOOTS, 1, null,
            p(Items.IRON_INGOT, 2), wool2);
        add("oxygen_tank", Category.EQUIPMENT, ModItems.OXYGEN_TANK, 1, null,
            p(Items.IRON_INGOT, 3), p(Items.COPPER_INGOT, 2));
        add("high_capacity_oxygen_tank", Category.EQUIPMENT, ModItems.HIGH_CAPACITY_OXYGEN_TANK, 1, "ilmenite",
            p(ModItems.TITANIUM_INGOT, 3), p(Items.COPPER_INGOT, 2), p(ModItems.OXYGEN_TANK, 1));

        // Electronics
        add("circuit_board", Category.ELECTRONICS, ModItems.CIRCUIT_BOARD, 2, null,
            p(Items.COPPER_INGOT, 2), p(Items.REDSTONE, 2), p(Items.GOLD_NUGGET, 1));
        // Stage 6: salvage from wrecks is worth carrying home (unlocked by scanning wreckage)
        add("circuit_board_from_salvage", Category.ELECTRONICS, ModItems.CIRCUIT_BOARD, 2, "wreckage",
            p(ModItems.SALVAGED_COMPONENTS, 3));
        add("salvage_recycling", Category.ELECTRONICS, Items.IRON_INGOT, 3, "wreckage",
            p(ModItems.SALVAGED_COMPONENTS, 2));
        add("solar_panel", Category.ELECTRONICS, ModItems.SOLAR_PANEL, 1, null,
            p(Items.GLASS, 3), p(Items.COPPER_INGOT, 2), p(Items.IRON_INGOT, 1), p(ModItems.CIRCUIT_BOARD, 1));
        add("battery", Category.ELECTRONICS, ModItems.BATTERY, 1, null,
            p(Items.IRON_INGOT, 2), p(Items.COPPER_INGOT, 2), p(Items.REDSTONE, 4), p(ModItems.CIRCUIT_BOARD, 1));
        add("power_cable", Category.ELECTRONICS, ModItems.POWER_CABLE, 8, null,
            p(Items.COPPER_INGOT, 2), Part.tag(ItemTags.WOOL, 1, Component.translatable("fabricator.starhaven.any_wool")));
        add("fuel_refinery", Category.ELECTRONICS, ModItems.FUEL_REFINERY, 1, null,
            p(Items.IRON_INGOT, 6), p(Items.FURNACE, 1), p(Items.BUCKET, 1), p(Items.COPPER_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 1));
        add("oxygen_generator", Category.ELECTRONICS, ModItems.OXYGEN_GENERATOR, 1, null,
            p(Items.IRON_INGOT, 4), p(Items.COPPER_INGOT, 2), p(Items.GLASS, 1), p(ModItems.CIRCUIT_BOARD, 1));

        // Stage 4: oxygen infrastructure (early game: every part is made from Earth materials)
        add("oxygen_pipe", Category.ELECTRONICS, ModItems.OXYGEN_PIPE, 8, null,
            p(Items.COPPER_INGOT, 3), p(Items.IRON_INGOT, 1));
        add("oxygen_storage_tank", Category.ELECTRONICS, ModItems.OXYGEN_STORAGE_TANK, 1, null,
            p(Items.IRON_INGOT, 8), p(Items.COPPER_INGOT, 2), p(Items.GLASS, 1));
        add("large_oxygen_storage_tank", Category.ELECTRONICS, ModItems.LARGE_OXYGEN_STORAGE_TANK, 1, "ilmenite",
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.OXYGEN_STORAGE_TANK, 1), p(Items.COPPER_INGOT, 2));
        add("oxygen_distributor", Category.ELECTRONICS, ModItems.OXYGEN_DISTRIBUTOR, 1, null,
            p(Items.IRON_INGOT, 4), p(Items.COPPER_INGOT, 2), p(Items.REDSTONE, 2), p(ModItems.CIRCUIT_BOARD, 1));
        add("oxygen_refill_station", Category.ELECTRONICS, ModItems.OXYGEN_REFILL_STATION, 1, null,
            p(Items.IRON_INGOT, 4), p(Items.COPPER_INGOT, 3), p(Items.GLASS_PANE, 1), p(ModItems.CIRCUIT_BOARD, 1));
        add("oxygen_candle", Category.SURVIVAL, ModItems.OXYGEN_CANDLE, 2, null,
            p(Items.IRON_INGOT, 1), p(Items.GUNPOWDER, 1), p(Items.REDSTONE, 2));

        // Habitat
        add("structural_panel", Category.HABITAT, ModItems.STRUCTURAL_PANEL, 2, null,
            p(Items.IRON_INGOT, 3));
        add("structural_panel_titanium", Category.HABITAT, ModItems.STRUCTURAL_PANEL, 4, "ilmenite",
            p(ModItems.TITANIUM_INGOT, 2));

        // Survival
        // (the Emergency Recovery Beacon was retired in Stage 5: no recipe; old ones salvage into their parts)

        // Spacecraft
        add("rocket_engine", Category.SPACECRAFT, ModItems.ROCKET_ENGINE, 1, null,
            p(Items.IRON_INGOT, 6), p(Items.COPPER_INGOT, 2), p(Items.FURNACE, 1), p(ModItems.CIRCUIT_BOARD, 1));
        add("fuel_tank", Category.SPACECRAFT, ModItems.FUEL_TANK, 1, null,
            p(Items.IRON_INGOT, 6), p(Items.BUCKET, 1), p(Items.COPPER_INGOT, 1));
        add("cockpit_module", Category.SPACECRAFT, ModItems.COCKPIT_MODULE, 1, null,
            p(Items.GLASS, 4), p(Items.IRON_INGOT, 3), p(ModItems.CIRCUIT_BOARD, 2));
        add("landing_gear", Category.SPACECRAFT, ModItems.LANDING_GEAR, 1, null,
            p(Items.IRON_INGOT, 4), p(Items.PISTON, 1));
        add("skylark_kit", Category.SPACECRAFT, ModItems.SKYLARK_KIT, 1, null,
            p(ModItems.ROCKET_ENGINE, 1), p(ModItems.FUEL_TANK, 1), p(ModItems.COCKPIT_MODULE, 1),
            p(ModItems.LANDING_GEAR, 2), p(ModItems.STRUCTURAL_PANEL, 8));

        // ---- Stage 2 ----
        String orbital = "research_orbital_construction", geology = "research_lunar_geology", rover = "research_rover_systems",
            life = "research_life_support", deep = "research_deep_space";
        // Spacecraft infrastructure
        add("docking_port", Category.SPACECRAFT, ModItems.DOCKING_PORT, 1, null,
            p(Items.IRON_INGOT, 6), p(Items.COPPER_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 2));
        add("fuel_storage_tank", Category.SPACECRAFT, ModItems.FUEL_STORAGE_TANK, 1, null,
            p(Items.IRON_INGOT, 6), p(Items.BUCKET, 1), p(Items.COPPER_INGOT, 2));
        add("station_kit", Category.SPACECRAFT, ModItems.STATION_KIT, 1, orbital,
            p(ModItems.STRUCTURAL_PANEL, 16), p(ModItems.TITANIUM_INGOT, 4), p(ModItems.DOCKING_PORT, 1), p(ModItems.CIRCUIT_BOARD, 2));
        add("shipyard_console", Category.SPACECRAFT, ModItems.SHIPYARD_CONSOLE, 1, rover,
            p(ModItems.TITANIUM_INGOT, 8), p(ModItems.CIRCUIT_BOARD, 4), p(Items.GLASS, 2));
        add("upgrade_fuel_pod", Category.SPACECRAFT, ModItems.UPGRADE_FUEL_POD, 1, rover,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.FUEL_TANK, 1));
        add("upgrade_efficient_engine", Category.SPACECRAFT, ModItems.UPGRADE_EFFICIENT_ENGINE, 1, rover,
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.ROCKET_ENGINE, 1), p(ModItems.CIRCUIT_BOARD, 2));
        add("upgrade_cargo_pod", Category.SPACECRAFT, ModItems.UPGRADE_CARGO_POD, 1, rover,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.CHEST, 2));
        add("upgrade_heat_shield", Category.SPACECRAFT, ModItems.UPGRADE_HEAT_SHIELD, 1, rover,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.LUNAR_BASALT, 4));
        add("upgrade_battery_pack", Category.SPACECRAFT, ModItems.UPGRADE_BATTERY_PACK, 1, deep,
            p(ModItems.BATTERY, 2), p(ModItems.TITANIUM_INGOT, 2), p(ModItems.PHOTONIC_CRYSTAL, 1));
        // Science and power
        add("research_station", Category.ELECTRONICS, ModItems.RESEARCH_STATION, 1, null,
            p(Items.IRON_INGOT, 4), p(Items.GLASS, 2), p(ModItems.CIRCUIT_BOARD, 2), p(Items.COPPER_INGOT, 1));
        add("telescope", Category.ELECTRONICS, ModItems.TELESCOPE, 1, orbital,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.GLASS, 3), p(ModItems.CIRCUIT_BOARD, 1));
        add("orbital_crystallizer", Category.ELECTRONICS, ModItems.ORBITAL_CRYSTALLIZER, 1, geology,
            p(ModItems.TITANIUM_INGOT, 6), p(Items.FURNACE, 1), p(ModItems.CIRCUIT_BOARD, 2), p(Items.GLASS, 2));
        add("advanced_solar_panel", Category.ELECTRONICS, ModItems.ADVANCED_SOLAR_PANEL, 1, geology,
            p(ModItems.PHOTONIC_CRYSTAL, 1), p(ModItems.TITANIUM_INGOT, 2), p(Items.GLASS, 2), p(ModItems.CIRCUIT_BOARD, 1));
        // Equipment: suit modules
        add("suit_oxygen_reserve", Category.EQUIPMENT, ModItems.SUIT_OXYGEN_RESERVE, 1, life,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.COPPER_INGOT, 2), p(ModItems.OXYGEN_TANK, 1));
        add("suit_life_support", Category.EQUIPMENT, ModItems.SUIT_LIFE_SUPPORT, 1, "research_cryogenics",
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.PLUME_CRYSTAL, 1), p(ModItems.HIGH_CAPACITY_OXYGEN_TANK, 1), p(ModItems.CIRCUIT_BOARD, 2));
        add("upgrade_oxygen_tanks", Category.SPACECRAFT, ModItems.UPGRADE_OXYGEN_TANKS, 1, life,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.OXYGEN_TANK, 2), p(Items.COPPER_INGOT, 4));
        add("suit_thermal_lining", Category.EQUIPMENT, ModItems.SUIT_THERMAL_LINING, 1, geology,
            Part.tag(ItemTags.WOOL, 6, Component.translatable("fabricator.starhaven.any_wool")), p(ModItems.TITANIUM_INGOT, 2), p(Items.COPPER_INGOT, 2));
        // (Suit Module: Radiation Shielding was retired with radiation: no recipe; old ones salvage into their parts)
        add("suit_maneuvering_unit", Category.EQUIPMENT, ModItems.SUIT_MANEUVERING_UNIT, 1, orbital,
            p(ModItems.TITANIUM_INGOT, 3), p(ModItems.CIRCUIT_BOARD, 2), p(ModItems.FUEL_CANISTER, 1));
        add("suit_helmet_lamp", Category.EQUIPMENT, ModItems.SUIT_HELMET_LAMP, 1, life,
            p(ModItems.CIRCUIT_BOARD, 1), p(Items.COPPER_INGOT, 2), p(Items.GLASS_PANE, 1));
        add("repair_kit", Category.SURVIVAL, ModItems.REPAIR_KIT, 1, rover,
            p(ModItems.TITANIUM_INGOT, 2), p(Items.IRON_INGOT, 2), p(Items.COPPER_INGOT, 1));
        // Living
        add("hydroponic_tray", Category.HABITAT, ModItems.HYDROPONIC_TRAY, 1, life,
            p(Items.IRON_INGOT, 2), p(Items.DIRT, 2), p(Items.GLASS_PANE, 1));
        add("bunk", Category.HABITAT, ModItems.BUNK, 1, null, p(Items.IRON_INGOT, 2), wool3);
        add("locker", Category.HABITAT, ModItems.LOCKER, 1, null, p(Items.IRON_INGOT, 4), p(Items.CHEST, 1));
        add("chair", Category.HABITAT, ModItems.CHAIR, 1, null, p(Items.IRON_INGOT, 2), Part.tag(ItemTags.WOOL, 1, Component.translatable("fabricator.starhaven.any_wool")));
        add("table", Category.HABITAT, ModItems.TABLE, 1, null, p(Items.IRON_INGOT, 3));
        add("wall_lamp", Category.HABITAT, ModItems.WALL_LAMP, 2, null, p(Items.IRON_INGOT, 1), p(Items.GLASS, 1), p(Items.COPPER_INGOT, 1));
        add("status_display", Category.HABITAT, ModItems.STATUS_DISPLAY, 1, null,
            p(ModItems.CIRCUIT_BOARD, 1), p(Items.GLASS_PANE, 1), p(Items.IRON_INGOT, 1));
        // ---- Stage 3: Mars, vehicles, exploration ----
        String marsGeo = "research_martian_geology", water = "research_water_prospecting", atmo = "research_atmospheric_chemistry",
            logistics = "research_vehicle_logistics", exo = "research_exosuit_engineering";
        // Tools and exploration gear (basic ones need no research)
        add("resource_detector", Category.TOOLS, ModItems.RESOURCE_DETECTOR, 1, null,
            p(Items.IRON_INGOT, 2), p(Items.COPPER_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 1), p(Items.GLASS_PANE, 1));
        add("advanced_resource_detector", Category.TOOLS, ModItems.ADVANCED_RESOURCE_DETECTOR, 1, marsGeo,
            p(ModItems.RESOURCE_DETECTOR, 1), p(ModItems.CERAMIC_COMPOSITE, 2), p(ModItems.CIRCUIT_BOARD, 2), p(Items.GOLD_INGOT, 1));
        add("survey_beacon", Category.TOOLS, ModItems.SURVEY_BEACON, 2, null,
            p(Items.IRON_INGOT, 2), p(Items.GLASS, 1), p(Items.REDSTONE, 1), p(Items.COPPER_INGOT, 1));
        add("sample_canister", Category.TOOLS, ModItems.SAMPLE_CANISTER, 2, null,
            p(Items.GLASS, 2), p(Items.IRON_INGOT, 1));
        add("water_canister", Category.TOOLS, ModItems.WATER_CANISTER, 1, null,
            p(Items.IRON_INGOT, 3), p(Items.BUCKET, 1));
        // Equipment
        add("jetpack", Category.EQUIPMENT, ModItems.JETPACK, 1, atmo,
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.ROCKET_ENGINE, 1), p(ModItems.FUEL_TANK, 1), p(ModItems.CIRCUIT_BOARD, 1));
        add("emergency_shelter_pack", Category.SURVIVAL, ModItems.EMERGENCY_SHELTER_PACK, 1, life,
            Part.tag(ItemTags.WOOL, 8, Component.translatable("fabricator.starhaven.any_wool")), p(ModItems.OXYGEN_TANK, 1),
            p(ModItems.TITANIUM_INGOT, 2), p(Items.GLASS, 2));
        // Infrastructure
        add("water_extractor", Category.ELECTRONICS, ModItems.WATER_EXTRACTOR, 1, water,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.IRON_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 2), p(Items.BUCKET, 1));
        add("atmospheric_processor", Category.ELECTRONICS, ModItems.ATMOSPHERIC_PROCESSOR, 1, atmo,
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.CERAMIC_COMPOSITE, 2), p(ModItems.CIRCUIT_BOARD, 3), p(ModItems.FUEL_TANK, 1));
        add("fuel_cell_generator", Category.ELECTRONICS, ModItems.FUEL_CELL_GENERATOR, 1, atmo,
            p(Items.IRON_INGOT, 6), p(Items.COPPER_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 2), p(Items.GOLD_INGOT, 1));
        add("battery_bank", Category.ELECTRONICS, ModItems.BATTERY_BANK, 1, marsGeo,
            p(ModItems.BATTERY, 3), p(ModItems.CERAMIC_COMPOSITE, 2), p(ModItems.TITANIUM_INGOT, 2));
        add("lab_bench", Category.HABITAT, ModItems.LAB_BENCH, 1, null, p(Items.IRON_INGOT, 3), p(Items.GLASS_PANE, 2));
        add("equipment_rack", Category.HABITAT, ModItems.EQUIPMENT_RACK, 1, null, p(Items.IRON_INGOT, 4), p(Items.CHEST, 1));
        // Vehicles
        add("pathfinder_rover_kit", Category.VEHICLES, ModItems.PATHFINDER_ROVER_KIT, 1, rover,
            p(ModItems.TITANIUM_INGOT, 12), p(ModItems.CIRCUIT_BOARD, 4), p(ModItems.BATTERY, 2), p(ModItems.COCKPIT_MODULE, 1), p(Items.GLASS, 4));
        add("vehicle_charging_pad", Category.VEHICLES, ModItems.VEHICLE_CHARGING_PAD, 1, rover,
            p(Items.IRON_INGOT, 4), p(Items.COPPER_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 1));
        add("garage_console", Category.VEHICLES, ModItems.GARAGE_CONSOLE, 1, rover,
            p(Items.IRON_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 2), p(Items.GLASS_PANE, 1));
        add("portable_power_cell", Category.VEHICLES, ModItems.PORTABLE_POWER_CELL, 1, rover,
            p(Items.COPPER_INGOT, 3), p(Items.REDSTONE, 6), p(Items.IRON_INGOT, 1));
        add("rover_battery_cell", Category.VEHICLES, ModItems.ROVER_BATTERY_CELL, 1, rover,
            p(ModItems.BATTERY, 2), p(ModItems.TITANIUM_INGOT, 2));
        add("torque_motors", Category.VEHICLES, ModItems.TORQUE_MOTORS, 1, rover,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 1));
        add("rover_floodlights", Category.VEHICLES, ModItems.ROVER_FLOODLIGHTS, 1, rover,
            p(Items.GLOWSTONE_DUST, 4), p(Items.GLASS, 2), p(Items.IRON_INGOT, 2));
        add("rover_cargo_rack", Category.VEHICLES, ModItems.ROVER_CARGO_RACK, 1, logistics,
            p(ModItems.TITANIUM_INGOT, 3), p(Items.CHEST, 2));
        add("scanner_mast", Category.VEHICLES, ModItems.SCANNER_MAST, 1, logistics,
            p(ModItems.RESOURCE_DETECTOR, 1), p(ModItems.TITANIUM_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 2));
        add("strider_exosuit_kit", Category.VEHICLES, ModItems.STRIDER_EXOSUIT_KIT, 1, exo,
            p(ModItems.TITANIUM_INGOT, 16), p(ModItems.CIRCUIT_BOARD, 6), p(ModItems.BATTERY, 2), p(Items.PISTON, 4), p(Items.GLASS, 4));
        add("drill_arm", Category.VEHICLES, ModItems.DRILL_ARM, 1, exo,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.DIAMOND, 1), p(ModItems.CIRCUIT_BOARD, 1));
        add("jump_jets", Category.VEHICLES, ModItems.JUMP_JETS, 1, exo,
            p(ModItems.ROCKET_ENGINE, 1), p(ModItems.TITANIUM_INGOT, 2));
        add("storage_pods", Category.VEHICLES, ModItems.STORAGE_PODS, 1, exo,
            p(ModItems.TITANIUM_INGOT, 3), p(Items.CHEST, 2));
        add("thermal_plating", Category.VEHICLES, ModItems.THERMAL_PLATING, 1, marsGeo,
            p(ModItems.CERAMIC_COMPOSITE, 4), p(ModItems.TITANIUM_INGOT, 2));
        add("exosuit_battery", Category.VEHICLES, ModItems.EXOSUIT_BATTERY, 1, exo,
            p(ModItems.BATTERY, 2), p(ModItems.TITANIUM_INGOT, 2));

        // ---- Stage 4: the solar system ----
        String extreme = "research_extreme_environments", pressure = "research_pressure_engineering", mining = "research_asteroid_mining",
            propulsion = "research_deep_space_propulsion", jovian = "research_jovian_radiation", ocean = "research_oceanography",
            rings = "research_ring_dynamics", hydrocarbons = "research_hydrocarbon_chemistry";
        // ship upgrades: the way out
        add("upgrade_thermal_shielding", Category.SPACECRAFT, ModItems.UPGRADE_THERMAL_SHIELDING, 1, marsGeo,
            p(ModItems.CERAMIC_COMPOSITE, 8), p(ModItems.TITANIUM_INGOT, 4), p(Items.GOLD_INGOT, 2));
        add("upgrade_pressure_hull", Category.SPACECRAFT, ModItems.UPGRADE_PRESSURE_HULL, 1, extreme,
            p(ModItems.IRIDIUM_INGOT, 4), p(ModItems.TITANIUM_INGOT, 8), p(ModItems.CERAMIC_COMPOSITE, 4));
        add("upgrade_deep_space_drive", Category.SPACECRAFT, ModItems.UPGRADE_DEEP_SPACE_DRIVE, 1, propulsion,
            p(ModItems.IRIDIUM_INGOT, 6), p(ModItems.PHOTONIC_CRYSTAL, 2), p(ModItems.ROCKET_ENGINE, 1), p(ModItems.CIRCUIT_BOARD, 4));
        // (Ship Upgrade: Radiation Shielding was retired with radiation: no recipe; old ones salvage into their parts)
        // suit, habitat specialisations, materials
        add("suit_pressure_layer", Category.EQUIPMENT, ModItems.SUIT_PRESSURE_LAYER, 1, extreme,
            p(ModItems.CERAMIC_COMPOSITE, 6), p(ModItems.TITANIUM_INGOT, 4), p(Items.LEATHER, 2));
        add("pressure_ceramic", Category.HABITAT, ModItems.PRESSURE_CERAMIC, 2, pressure,
            p(ModItems.CERAMIC_COMPOSITE, 2), p(ModItems.SULFUR, 2), p(ModItems.VENUS_BASALT, 2));
        add("habitat_insulation", Category.HABITAT, ModItems.HABITAT_INSULATION, 2, extreme,
            p(Items.GOLD_INGOT, 1), p(Items.WHITE_WOOL, 4), p(ModItems.STRUCTURAL_PANEL, 2));
        // (Habitat Radiation Lining was retired with radiation: no recipe; old ones salvage into their parts.) The Jovian
        // research (id research_jovian_radiation, now "Jovian Magnetosphere") unlocks a magnetometer-wound Energy Cell
        // recipe instead: Jupiter's sulfur and an iridium winding (DECISIONS 111).
        add("energy_cell_jovian", Category.ELECTRONICS, ModItems.ENERGY_CELL, 2, jovian,
            p(ModItems.IRIDIUM_INGOT, 1), p(ModItems.SULFUR, 2), p(ModItems.BATTERY, 1));
        add("habitat_pressure_plating", Category.HABITAT, ModItems.HABITAT_PRESSURE_PLATING, 2, pressure,
            p(ModItems.PRESSURE_CERAMIC, 2), p(ModItems.TITANIUM_INGOT, 2));
        // destination machines
        add("asteroid_drill", Category.ELECTRONICS, ModItems.ASTEROID_DRILL, 1, mining,
            p(ModItems.TITANIUM_INGOT, 6), p(Items.DIAMOND, 1), p(ModItems.CIRCUIT_BOARD, 2), p(Items.PISTON, 1));
        add("methane_harvester", Category.ELECTRONICS, ModItems.METHANE_HARVESTER, 1, hydrocarbons,
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.FUEL_TANK, 1), p(ModItems.CIRCUIT_BOARD, 2), p(Items.BUCKET, 1));
        add("large_oxygen_storage_tank_iridium", Category.ELECTRONICS, ModItems.LARGE_OXYGEN_STORAGE_TANK, 2, rings,
            p(ModItems.IRIDIUM_INGOT, 2), p(ModItems.OXYGEN_STORAGE_TANK, 2), p(ModItems.RING_ICE, 4));
        // the Selkie Submersible and its upgrades
        add("selkie_submersible_kit", Category.VEHICLES, ModItems.SELKIE_SUBMERSIBLE_KIT, 1, pressure,
            p(ModItems.TITANIUM_INGOT, 12), p(ModItems.PRESSURE_CERAMIC, 4), p(Items.GLASS, 6), p(ModItems.CIRCUIT_BOARD, 4), p(ModItems.BATTERY, 1));
        add("sub_pressure_hull", Category.VEHICLES, ModItems.SUB_PRESSURE_HULL, 1, pressure,
            p(ModItems.PRESSURE_CERAMIC, 6), p(ModItems.IRIDIUM_INGOT, 2));
        add("sub_battery_cell", Category.VEHICLES, ModItems.SUB_BATTERY_CELL, 1, ocean,
            p(ModItems.BATTERY, 2), p(ModItems.TITANIUM_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 1));
        add("sub_oxygen_tank", Category.VEHICLES, ModItems.SUB_OXYGEN_TANK, 1, ocean,
            p(ModItems.HIGH_CAPACITY_OXYGEN_TANK, 1), p(ModItems.TITANIUM_INGOT, 2));
        add("sub_cargo_pod", Category.VEHICLES, ModItems.SUB_CARGO_POD, 1, ocean,
            p(ModItems.TITANIUM_INGOT, 4), p(net.minecraft.world.item.Items.CHEST, 2));
        add("sub_floodlights", Category.VEHICLES, ModItems.SUB_FLOODLIGHTS, 1, ocean,
            p(Items.GLOWSTONE_DUST, 4), p(Items.GLASS, 2), p(ModItems.TITANIUM_INGOT, 1));
        add("sub_sonar", Category.VEHICLES, ModItems.SUB_SONAR, 1, ocean,
            p(ModItems.VENT_MINERALS, 2), p(ModItems.CIRCUIT_BOARD, 2), p(Items.COPPER_INGOT, 4));
        add("sub_efficient_thrusters", Category.VEHICLES, ModItems.SUB_EFFICIENT_THRUSTERS, 1, ocean,
            p(ModItems.IRIDIUM_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 2), p(Items.COPPER_INGOT, 2));

        // ---- Stage 5: planetary power and industry ----
        String cryo = "research_cryogenics";
        add("vent_generator", Category.ELECTRONICS, ModItems.VENT_GENERATOR, 1, ocean,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.PRESSURE_CERAMIC, 2), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 2));
        add("geothermal_generator", Category.ELECTRONICS, ModItems.GEOTHERMAL_GENERATOR, 1, pressure,
            p(ModItems.PRESSURE_CERAMIC, 4), p(Items.IRON_INGOT, 8), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 2));
        add("wind_turbine", Category.ELECTRONICS, ModItems.WIND_TURBINE, 1, atmo,
            p(ModItems.STRUCTURAL_PANEL, 4), p(Items.IRON_INGOT, 6), p(Items.COPPER_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 1));
        add("geyser_tap", Category.ELECTRONICS, ModItems.GEYSER_TAP, 1, cryo,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.IRIDIUM_INGOT, 1), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 2));
        add("arc_furnace", Category.ELECTRONICS, ModItems.ARC_FURNACE, 1, extreme,
            p(ModItems.TITANIUM_INGOT, 8), p(Items.COPPER_INGOT, 12), p(ModItems.CERAMIC_COMPOSITE, 4), p(ModItems.CIRCUIT_BOARD, 3));
        add("regolith_processor", Category.ELECTRONICS, ModItems.REGOLITH_PROCESSOR, 1, life,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.IRON_INGOT, 6), p(Items.HOPPER, 1), p(ModItems.CIRCUIT_BOARD, 2));
        add("atmospheric_collector", Category.ELECTRONICS, ModItems.ATMOSPHERIC_COLLECTOR, 1, extreme,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.CERAMIC_COMPOSITE, 2), p(Items.GLASS, 4), p(ModItems.CIRCUIT_BOARD, 2));
        add("cryo_condenser", Category.ELECTRONICS, ModItems.CRYO_CONDENSER, 1, cryo,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.IRIDIUM_INGOT, 2), p(Items.COPPER_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 3));
        add("energy_cell", Category.ELECTRONICS, ModItems.ENERGY_CELL, 1, extreme,
            p(ModItems.BATTERY, 1), p(ModItems.CONDUCTIVE_ALLOY, 2), p(ModItems.PHOTOVOLTAIC_WAFER, 1));
        add("survey_scanner", Category.SPACECRAFT, ModItems.SURVEY_SCANNER, 1, orbital,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.PHOTONIC_CRYSTAL, 2), p(ModItems.CIRCUIT_BOARD, 4), p(Items.GLASS, 2));
        add("landing_pad", Category.SPACECRAFT, ModItems.LANDING_PAD, 8, null,
            p(Items.IRON_INGOT, 4), p(Items.STONE, 4));
        add("landing_pad_marking", Category.SPACECRAFT, ModItems.LANDING_PAD_MARKING, 4, null,
            p(ModItems.LANDING_PAD, 4), p(Items.WHITE_DYE, 1));
        add("landing_light", Category.SPACECRAFT, ModItems.LANDING_LIGHT, 4, null,
            p(Items.GLOWSTONE_DUST, 2), p(Items.IRON_INGOT, 1), p(Items.GLASS, 1));
        add("upgrade_ion_drive", Category.SPACECRAFT, ModItems.UPGRADE_ION_DRIVE, 1, cryo,
            p(ModItems.SUPERCONDUCTOR, 2), p(ModItems.ENERGY_CELL, 2), p(ModItems.ROCKET_ENGINE, 1), p(ModItems.CIRCUIT_BOARD, 4));
        // ---- Stage 5 habitat living: elevators and food ----
        add("habitat_elevator", Category.HABITAT, ModItems.HABITAT_ELEVATOR, 2, null,
            p(ModItems.STRUCTURAL_PANEL, 2), p(Items.IRON_INGOT, 2), p(Items.REDSTONE, 2), p(Items.ENDER_PEARL, 1));
        add("space_ration", Category.SURVIVAL, ModItems.SPACE_RATION, 2, null,
            p(Items.WHEAT, 3), p(Items.POTATO, 1), p(Items.CARROT, 1));
        // ---- Stage 5 capstones: the road to Halcyon ----
        add("deep_space_relay", Category.SPACECRAFT, ModItems.DEEP_SPACE_RELAY, 1, "research_ring_dynamics",
            p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.ENERGY_CELL, 4), p(ModItems.PHOTONIC_CRYSTAL, 4), p(ModItems.TITANIUM_INGOT, 16),
            p(ModItems.CIRCUIT_BOARD, 8));
        add("interstellar_nav_array", Category.SPACECRAFT, ModItems.INTERSTELLAR_NAV_ARRAY, 1, "research_deep_space_propulsion",
            p(ModItems.PHOTONIC_CRYSTAL, 8), p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.CIRCUIT_BOARD, 12), p(ModItems.ADVANCED_POLYMER, 4),
            p(Items.GLASS, 4));
        // Stage 6D: the Deep-Space Observatory charts the routes to further stars (same research as the array)
        add("deep_space_observatory", Category.SPACECRAFT, com.starhaven.galaxy.GalaxyContent.DEEP_SPACE_OBSERVATORY_ITEM, 1,
            "research_deep_space_propulsion", p(ModItems.PHOTONIC_CRYSTAL, 6), p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.TITANIUM_INGOT, 12),
            p(ModItems.CIRCUIT_BOARD, 10), p(ModItems.ENERGY_CELL, 2), p(Items.GLASS, 8));
        add("upgrade_interstellar_drive", Category.SPACECRAFT, ModItems.UPGRADE_INTERSTELLAR_DRIVE, 1, cryo,
            p(ModItems.SUPERCONDUCTOR, 8), p(ModItems.ENERGY_CELL, 6), p(ModItems.IRIDIUM_INGOT, 6), p(ModItems.ROCKET_ENGINE, 2),
            p(ModItems.PHOTONIC_CRYSTAL, 4));
        // the new materials also make existing things better
        add("advanced_solar_panel_wafer", Category.ELECTRONICS, ModItems.ADVANCED_SOLAR_PANEL, 2, extreme,
            p(ModItems.PHOTOVOLTAIC_WAFER, 2), p(ModItems.TITANIUM_INGOT, 2), p(Items.GLASS, 2));
        add("habitat_pressure_plating_polymer", Category.HABITAT, ModItems.HABITAT_PRESSURE_PLATING, 4, pressure,
            p(ModItems.ADVANCED_POLYMER, 2), p(ModItems.TITANIUM_INGOT, 2));
        add("battery_bank_cells", Category.ELECTRONICS, ModItems.BATTERY_BANK, 1, extreme,
            p(ModItems.ENERGY_CELL, 2), p(ModItems.STRUCTURAL_PANEL, 2), p(Items.COPPER_INGOT, 4));

        // ---- Stage 5D: the Halcyon system (research: Halcyon Survey, from any survey-probe wreck there) ----
        String halcyon = "research_halcyon_survey";
        add("tidal_generator", Category.ELECTRONICS, com.starhaven.halcyon.HalcyonItems.TIDAL_GENERATOR, 1, halcyon,
            p(ModItems.TITANIUM_INGOT, 4), p(com.starhaven.halcyon.HalcyonItems.ABYSSAL_NODULE, 3), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 2));
        add("advanced_solar_panel_aether", Category.ELECTRONICS, ModItems.ADVANCED_SOLAR_PANEL, 3, halcyon,
            p(com.starhaven.halcyon.HalcyonItems.AETHER_CRYSTAL, 2), p(Items.GLASS, 3), p(ModItems.TITANIUM_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 1));
        add("energy_cell_aether", Category.ELECTRONICS, ModItems.ENERGY_CELL, 2, halcyon,
            p(com.starhaven.halcyon.HalcyonItems.AETHER_CRYSTAL, 1), p(com.starhaven.halcyon.HalcyonItems.ABYSSAL_NODULE, 2), p(ModItems.BATTERY, 1));
        add("upgrade_thermal_shielding_rhenium", Category.SPACECRAFT, ModItems.UPGRADE_THERMAL_SHIELDING, 1, halcyon,
            p(com.starhaven.halcyon.HalcyonItems.RHENIUM_INGOT, 3), p(ModItems.CERAMIC_COMPOSITE, 2), p(ModItems.TITANIUM_INGOT, 2));
        add("rocket_engine_rhenium", Category.SPACECRAFT, ModItems.ROCKET_ENGINE, 2, halcyon,
            p(com.starhaven.halcyon.HalcyonItems.RHENIUM_INGOT, 2), p(Items.IRON_INGOT, 4), p(Items.FURNACE, 1), p(ModItems.CIRCUIT_BOARD, 1));
        add("habitat_insulation_fibre", Category.HABITAT, ModItems.HABITAT_INSULATION, 2, null,
            p(com.starhaven.halcyon.HalcyonItems.THREADLEAF_FIBRE, 6), p(ModItems.STRUCTURAL_PANEL, 2));

        // ---- Stage 6: the Odyssey flagship (Flagship Yard and its six components; Sol and Halcyon materials only) ----
        String flagship = com.starhaven.odyssey.FlagshipYard.RESEARCH;
        add("flagship_yard", Category.SPACECRAFT, com.starhaven.odyssey.OdysseyItems.FLAGSHIP_YARD, 1, flagship,
            p(ModItems.TITANIUM_INGOT, 16), p(ModItems.CIRCUIT_BOARD, 8), p(ModItems.STRUCTURAL_PANEL, 8), p(ModItems.DOCKING_PORT, 1));
        add("structural_truss", Category.SPACECRAFT, com.starhaven.odyssey.OdysseyItems.STRUCTURAL_TRUSS, 2, flagship,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.IRON_INGOT, 4), p(ModItems.STRUCTURAL_PANEL, 2));
        add("flagship_hull_plating", Category.SPACECRAFT, com.starhaven.odyssey.OdysseyItems.FLAGSHIP_HULL_PLATING, 2, flagship,
            p(ModItems.TITANIUM_INGOT, 3), p(ModItems.CERAMIC_COMPOSITE, 2), p(ModItems.ADVANCED_POLYMER, 1));
        add("reactor_core", Category.SPACECRAFT, com.starhaven.odyssey.OdysseyItems.REACTOR_CORE, 1, flagship,
            p(ModItems.ENERGY_CELL, 4), p(ModItems.SUPERCONDUCTOR, 2), p(ModItems.IRIDIUM_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 4));
        add("life_support_module", Category.SPACECRAFT, com.starhaven.odyssey.OdysseyItems.LIFE_SUPPORT_MODULE, 1, flagship,
            p(ModItems.OXYGEN_GENERATOR, 1), p(ModItems.OXYGEN_STORAGE_TANK, 1), p(ModItems.ADVANCED_POLYMER, 2), p(ModItems.CIRCUIT_BOARD, 2));
        add("flagship_drive_assembly", Category.SPACECRAFT, com.starhaven.odyssey.OdysseyItems.FLAGSHIP_DRIVE_ASSEMBLY, 1, flagship,
            p(ModItems.ROCKET_ENGINE, 2), p(ModItems.SUPERCONDUCTOR, 4), p(com.starhaven.halcyon.HalcyonItems.RHENIUM_INGOT, 4),
            p(com.starhaven.halcyon.HalcyonItems.AETHER_CRYSTAL, 2));
        add("hangar_systems", Category.SPACECRAFT, com.starhaven.odyssey.OdysseyItems.HANGAR_SYSTEMS, 1, flagship,
            p(ModItems.DOCKING_PORT, 1), p(ModItems.CONDUCTIVE_ALLOY, 4), p(ModItems.TITANIUM_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 3));
        // ---- Stage 6E: the Elysian system (com.starhaven.elysian.ElysianRecipes)
        com.starhaven.elysian.ElysianRecipes.addTo(ALL);
        com.starhaven.propulsion.PropulsionRecipes.addTo(ALL); // Stage 6D: Fusion Drive, Fold Drive Mk II
        com.starhaven.odyssey.OdysseyDecor.recipes(ALL); // Stage 6: Odyssey decor (workstream O-art)
        // ---- Stage 6F: the Obsidian system (com.starhaven.obsidian.ObsidianScience) ----
        com.starhaven.obsidian.ObsidianScience.recipes(ALL);
        // ---- Stage 6G: the Nyx system (com.starhaven.nyx.NyxContent) ----
        ALL.addAll(com.starhaven.nyx.NyxContent.fabricatorRecipes());
        // ---- Stage 6I: infrastructure (com.starhaven.infra.InfraContent) ----
        com.starhaven.infra.InfraContent.recipes(ALL);
        // ---- Stage 6H: deep space (com.starhaven.deepspace.DeepSpaceContent) ----
        ALL.addAll(com.starhaven.deepspace.DeepSpaceContent.fabricatorRecipes());
        // ---- Stage 7D: equipment (the families themselves are vanilla crafting recipes) ----
        // Suit Seal Kit: fuses family armour with a spacesuit piece at a Smithing Table (com.starhaven.equipment.SuitSeal)
        add("suit_seal_kit", Category.EQUIPMENT, com.starhaven.equipment.EquipmentItems.SUIT_SEAL_KIT, 1, null,
            p(ModItems.TITANIUM_INGOT, 1), p(Items.COPPER_INGOT, 1), wool2);
        // ---- Stage 7C: planetary purposes (com.starhaven.planetary.PlanetaryContent) ----
        com.starhaven.planetary.PlanetaryContent.recipes(ALL);
        // ---- Stage 7G: industry and automation (com.starhaven.automation.AutomationContent) ----
        com.starhaven.automation.AutomationContent.recipes(ALL);
        // ---- Stage 7H: habitats and stations (com.starhaven.construction.ConstructionContent) ----
        com.starhaven.construction.ConstructionContent.recipes(ALL);
    }
}
