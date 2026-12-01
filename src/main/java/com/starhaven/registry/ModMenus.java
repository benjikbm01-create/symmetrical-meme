package com.starhaven.registry;

import com.starhaven.Starhaven;
import com.starhaven.machine.OxygenGeneratorMenu;
import com.starhaven.machine.RefineryMenu;
import com.starhaven.ship.CockpitMenu;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {

    public static final MenuType<RefineryMenu> REFINERY = register("fuel_refinery", new MenuType<>(RefineryMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<OxygenGeneratorMenu> OXYGEN_GENERATOR = register("oxygen_generator", new MenuType<>(OxygenGeneratorMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<CockpitMenu> COCKPIT = register("cockpit", new MenuType<>(CockpitMenu::new, FeatureFlags.VANILLA_SET));

    public static final MenuType<com.starhaven.machine.ProcessMenu> RESEARCH_STATION = register("research_station", new MenuType<>(
        (id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.RESEARCH_STATION, id, inv, 1,
            s -> com.starhaven.science.Research.forSample(s) != null), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> CRYSTALLIZER = register("orbital_crystallizer", new MenuType<>(
        (id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.CRYSTALLIZER, id, inv, 2,
            com.starhaven.machine.CrystallizerBlockEntity::accepts), FeatureFlags.VANILLA_SET));

    public static final MenuType<com.starhaven.vehicle.VehicleMenu> VEHICLE = register("vehicle", new MenuType<>(
        com.starhaven.vehicle.VehicleMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> WATER_EXTRACTOR = register("water_extractor", new MenuType<>(
        (id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.WATER_EXTRACTOR, id, inv, 1,
            com.starhaven.machine.WaterExtractorBlockEntity::accepts), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> ATMOSPHERIC_PROCESSOR = register("atmospheric_processor", new MenuType<>(
        (id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.ATMOSPHERIC_PROCESSOR, id, inv, 2,
            com.starhaven.machine.AtmosphericProcessorBlockEntity::accepts), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> FUEL_CELL = register("fuel_cell_generator", new MenuType<>(
        (id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.FUEL_CELL, id, inv, 1,
            com.starhaven.machine.FuelCellBlockEntity::accepts), FeatureFlags.VANILLA_SET));

    public static final MenuType<com.starhaven.machine.ProcessMenu> ASTEROID_DRILL = register("asteroid_drill", new MenuType<>(
        (id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.ASTEROID_DRILL, id, inv, 1, s -> false), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> ARC_FURNACE = register("arc_furnace", new MenuType<>
        ((id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.ARC_FURNACE, id, inv, 2,
            s -> com.starhaven.industry.IndustryMachine.accepts(com.starhaven.industry.IndustryMachine.Kind.ARC_FURNACE, s)), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> REGOLITH_PROCESSOR = register("regolith_processor", new MenuType<>
        ((id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.REGOLITH_PROCESSOR, id, inv, 2,
            s -> com.starhaven.industry.IndustryMachine.accepts(com.starhaven.industry.IndustryMachine.Kind.REGOLITH_PROCESSOR, s)), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> ATMOSPHERIC_COLLECTOR = register("atmospheric_collector", new MenuType<>
        ((id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.ATMOSPHERIC_COLLECTOR, id, inv, 1, s -> false), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> DEEP_SPACE_RELAY = register("deep_space_relay", new MenuType<>
        ((id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.DEEP_SPACE_RELAY, id, inv, 1, s -> false), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> INTERSTELLAR_NAV_ARRAY = register("interstellar_nav_array", new MenuType<>
        ((id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.INTERSTELLAR_NAV_ARRAY, id, inv, 1, s -> false), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> SURVEY_SCANNER = register("survey_scanner", new MenuType<>
        ((id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.SURVEY_SCANNER, id, inv, 1, s -> false), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> CRYO_CONDENSER = register("cryo_condenser", new MenuType<>
        ((id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.CRYO_CONDENSER, id, inv, 2,
            s -> com.starhaven.industry.IndustryMachine.accepts(com.starhaven.industry.IndustryMachine.Kind.CRYO_CONDENSER, s)), FeatureFlags.VANILLA_SET));
    public static final MenuType<com.starhaven.machine.ProcessMenu> METHANE_HARVESTER = register("methane_harvester", new MenuType<>(
        (id, inv) -> new com.starhaven.machine.ProcessMenu(ModMenus.METHANE_HARVESTER, id, inv, 1, s -> false), FeatureFlags.VANILLA_SET));

    private ModMenus() {}

    private static <T extends net.minecraft.world.inventory.AbstractContainerMenu> MenuType<T> register(String name, MenuType<T> type) {
        return Registry.register(BuiltInRegistries.MENU, Starhaven.id(name), type);
    }

    public static void init() {}
}
