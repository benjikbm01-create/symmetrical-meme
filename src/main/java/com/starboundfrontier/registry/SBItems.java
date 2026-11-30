package com.starboundfrontier.registry;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.item.EmergencyBeaconItem;
import com.starboundfrontier.spacecraft.ComponentStats;
import com.starboundfrontier.spacecraft.SpacecraftComponentItem;
import com.starboundfrontier.spacecraft.SpacecraftComponents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;

public final class SBItems {

    private static final List<Item> TAB_ORDER = new ArrayList<>();

    public static final Item FUEL_DEPOT = register("fuel_depot", new BlockItem(SBBlocks.FUEL_DEPOT, new Item.Properties()));
    public static final Item SHIPYARD_CONSOLE = register("shipyard_console", new BlockItem(SBBlocks.SHIPYARD_CONSOLE, new Item.Properties()));

    public static final Item DOCKING_CLAMP = register("docking_clamp", new BlockItem(SBBlocks.DOCKING_CLAMP, new Item.Properties()));

    public static final Item EXPLORATION_SHUTTLE = register("exploration_shuttle",
        new com.starboundfrontier.item.SpacecraftItem(com.starboundfrontier.spacecraft.HullType.SHUTTLE, new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final Item INDUSTRIAL_FREIGHTER = register("industrial_freighter",
        new com.starboundfrontier.item.SpacecraftItem(com.starboundfrontier.spacecraft.HullType.FREIGHTER, new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final Item VACUUM_ENGINE = component("vacuum_engine", SpacecraftComponents.VACUUM_ENGINE, Rarity.UNCOMMON);
    public static final Item HEAVY_LIFT_ENGINE = component("heavy_lift_engine", SpacecraftComponents.HEAVY_LIFT_ENGINE, Rarity.UNCOMMON);
    public static final Item AUXILIARY_FUEL_TANK = component("auxiliary_fuel_tank", SpacecraftComponents.AUXILIARY_TANK, Rarity.COMMON);
    public static final Item ORBITAL_CRYOTANK = component("orbital_cryotank", SpacecraftComponents.ORBITAL_CRYOTANK, Rarity.RARE);
    public static final Item LATTICE_TRUSS_FRAME = component("lattice_truss_frame", SpacecraftComponents.LATTICE_FRAME, Rarity.UNCOMMON);
    public static final Item CRYOGENIC_ENGINE = component("cryogenic_engine", SpacecraftComponents.CRYOGENIC_ENGINE, Rarity.UNCOMMON);
    public static final Item CARGO_MODULE = component("cargo_module", SpacecraftComponents.CARGO_MODULE, Rarity.COMMON);
    public static final Item BATTERY_BANK = component("battery_bank", SpacecraftComponents.BATTERY_BANK, Rarity.COMMON);
    public static final Item SOLAR_ARRAY = component("solar_array", SpacecraftComponents.SOLAR_ARRAY, Rarity.UNCOMMON);
    public static final Item GUIDANCE_COMPUTER = component("guidance_computer", SpacecraftComponents.GUIDANCE_COMPUTER, Rarity.UNCOMMON);
    public static final Item LIFE_SUPPORT_MODULE = component("life_support_module", SpacecraftComponents.LIFE_SUPPORT_UNIT, Rarity.UNCOMMON);
    public static final Item ABLATIVE_HEAT_SHIELD = component("ablative_heat_shield", SpacecraftComponents.HEAT_SHIELD, Rarity.UNCOMMON);
    public static final Item RADIATION_SHIELDING = component("radiation_shielding", SpacecraftComponents.RADIATION_SHIELDING, Rarity.UNCOMMON);
    public static final Item LANDING_GEAR = component("landing_gear", SpacecraftComponents.LANDING_GEAR, Rarity.COMMON);

    public static final Item SPARE_PARTS_KIT = register("spare_parts_kit", new Item(new Item.Properties().stacksTo(16)));
    public static final Item FUEL_CANISTER = register("fuel_canister", new com.starboundfrontier.item.FuelCanisterItem(new Item.Properties().stacksTo(1)));
    public static final Item FIELD_GUIDE = register("field_guide", new com.starboundfrontier.item.FieldGuideItem(new Item.Properties().stacksTo(1)));

    public static final Item EMERGENCY_BEACON = register("emergency_beacon", new EmergencyBeaconItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, StarboundFrontier.id("main"),
        FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starbound_frontier.main"))
            .icon(() -> new ItemStack(VACUUM_ENGINE))
            .displayItems((params, output) -> TAB_ORDER.forEach(output::accept))
            .build());

    private static Item component(String name, ComponentStats stats, Rarity rarity) {
        return register(name, new SpacecraftComponentItem(stats, new Item.Properties().rarity(rarity)));
    }

    private static Item register(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, StarboundFrontier.id(name), item);
        TAB_ORDER.add(registered);
        return registered;
    }

    private SBItems() {}

    public static void init() {}
}
