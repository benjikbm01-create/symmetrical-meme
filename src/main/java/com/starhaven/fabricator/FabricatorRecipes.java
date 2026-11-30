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

        // Habitat
        add("structural_panel", Category.HABITAT, ModItems.STRUCTURAL_PANEL, 2, null,
            p(Items.IRON_INGOT, 3));
        add("structural_panel_titanium", Category.HABITAT, ModItems.STRUCTURAL_PANEL, 4, "ilmenite",
            p(ModItems.TITANIUM_INGOT, 2));

        // Survival
        add("emergency_beacon", Category.SURVIVAL, ModItems.EMERGENCY_BEACON, 1, null,
            p(Items.IRON_INGOT, 4), p(Items.REDSTONE, 2), p(Items.ENDER_PEARL, 1));
        add("emergency_beacon_lunar", Category.SURVIVAL, ModItems.EMERGENCY_BEACON, 1, "lunar_ice",
            p(ModItems.TITANIUM_INGOT, 2), p(ModItems.LUNAR_ICE_CRYSTAL, 4), p(Items.REDSTONE, 2));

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
    }
}
