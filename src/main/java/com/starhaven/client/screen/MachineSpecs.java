package com.starhaven.client.screen;

import com.starhaven.deepspace.DeepSpaceItems;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.nyx.NyxItems;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.obsidian.ObsidianItems;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.science.Research;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What each one-input machine takes and makes, for its Stage 7 screen (the picture of the process and the item icons
 * on either side). Client-side description only: the machines' rules live in their block entities and are unchanged.
 *
 * <p>{@code inSlot}/{@code outSlot}: which machine slot is drawn as the input or the output (-1: none; slot 0 of a
 * no-input machine is left out of the screen). {@code from}: what it draws from instead of an input slot (the ground's
 * ice, the air, a lode); {@code product}: what it makes instead of an output slot (power, water in a canister, sites on
 * the map), with an icon.
 */
public final class MachineSpecs {

    public enum Picture { DRILL, ARC, OVEN, PUMP, CHEMISTRY, FUEL_CELL, COOLER, COLLECTOR, CRYSTAL, LAB, DISH, SCANNER, CHART }

    public record Spec(String key, Picture picture, int inSlot, int outSlot, List<ItemStack> takes, List<ItemStack> makes,
                       List<ItemStack> from, @Nullable String productIcon) {}

    private static final Map<String, Spec> SPECS = new HashMap<>();

    private MachineSpecs() {}

    private static List<ItemStack> items(ItemLike... items) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemLike i : items) {
            Item it = i.asItem();
            if (it != Items.AIR) out.add(new ItemStack(it));
        }
        return out;
    }

    private static ItemStack n(ItemLike item, int count) {
        return new ItemStack(item, count);
    }

    private static void put(Spec s) {
        SPECS.put(s.key(), s);
    }

    static {
        put(new Spec("research", Picture.LAB, 0, -1, researchSamples(), List.of(), List.of(), "flask"));
        put(new Spec("crystallizer", Picture.CRYSTAL, 0, 1, items(ModItems.ANORTHOSITE), items(ModItems.PHOTONIC_CRYSTAL), List.of(), null));
        put(new Spec("water_extractor", Picture.PUMP, 0, -1, items(ModItems.WATER_CANISTER), items(ModItems.WATER_CANISTER),
            items(ModBlocks.LUNAR_ICE, ModBlocks.POLAR_ICE, ModBlocks.SUBSURFACE_ICE), "drop"));
        put(new Spec("atmospheric_processor", Picture.CHEMISTRY, 0, 1, items(ModItems.LUNAR_ICE_CRYSTAL, ModItems.WATER_CANISTER),
            items(ModItems.FUEL_CANISTER), List.of(), null));
        put(new Spec("fuel_cell_generator", Picture.FUEL_CELL, 0, -1, items(ModItems.FUEL_CANISTER), List.of(), List.of(), "bolt"));
        put(new Spec("asteroid_drill", Picture.DRILL, -1, 0, List.of(), items(ModItems.RAW_IRIDIUM, Items.RAW_IRON),
            items(ModBlocks.IRIDIUM_ORE, ModBlocks.METALLIC_ASTEROID), null));
        put(new Spec("methane_harvester", Picture.PUMP, -1, 0, List.of(), items(ModItems.FUEL_CANISTER), items(ModBlocks.LIQUID_METHANE), null));
        put(new Spec("arc_furnace", Picture.ARC, 0, 1, List.of(n(ModItems.IRIDIUM_INGOT, 1), n(ModItems.IMPACT_GLASS, 2)),
            List.of(n(ModItems.CONDUCTIVE_ALLOY, 3), n(ModItems.PHOTOVOLTAIC_WAFER, 1)), List.of(), null));
        put(new Spec("regolith_processor", Picture.OVEN, 0, 1, items(ModItems.LUNAR_REGOLITH), items(ModItems.RAW_ILMENITE), List.of(), "o2"));
        put(new Spec("atmospheric_collector", Picture.COLLECTOR, -1, 0, List.of(), items(ModItems.SULFUR, ModItems.ADVANCED_POLYMER), List.of(), null));
        put(new Spec("cryo_condenser", Picture.COOLER, 0, 1, List.of(n(ModItems.CONDUCTIVE_ALLOY, 2)), items(ModItems.SUPERCONDUCTOR), List.of(), null));
        put(new Spec("survey_scanner", Picture.SCANNER, -1, -1, List.of(), List.of(), List.of(), "map"));
        put(new Spec("deep_space_relay", Picture.DISH, -1, -1, List.of(), List.of(), List.of(), "antenna"));
        put(new Spec("interstellar_nav_array", Picture.CHART, -1, -1, List.of(), List.of(), List.of(), "route"));
        put(new Spec("deep_drill", Picture.DRILL, -1, 0, List.of(), List.of(n(Items.RAW_IRON, 1), n(ObsidianItems.RAW_FERRITE, 1),
            n(Items.RAW_GOLD, 1), n(Items.RAW_COPPER, 1)), items(ObsidianBlocks.FERRUS_LODE), null));
        put(new Spec("nebula_gas_collector", Picture.COLLECTOR, 0, 1, items(ModItems.SAMPLE_CANISTER), items(DeepSpaceItems.NEBULAR_GAS), List.of(), null));
        put(new Spec("horizon_array", Picture.DISH, 0, 1, List.of(n(ModItems.PHOTONIC_CRYSTAL, 2)), items(DeepSpaceItems.SINGULARITY_DATASET),
            List.of(), null));
        // Stage 7C: each orbit has its own catch (the status names it); the slot is its output
        put(new Spec("orbital_collector", Picture.COLLECTOR, -1, 0, List.of(), items(ModItems.SALVAGED_COMPONENTS,
            com.starhaven.planetary.PlanetaryItems.HELIUM3_CELL, Items.COAL, ModItems.SULFUR, ModItems.LUNAR_ICE_CRYSTAL, ObsidianItems.RAW_FERRITE,
            NyxItems.CRYO_CRYSTAL), List.of(), null));
        put(new Spec("deep_cryo_plant", Picture.COOLER, 0, 1, List.of(n(NyxItems.CRYO_CRYSTAL, 3), n(ModItems.CONDUCTIVE_ALLOY, 2)),
            List.of(n(NyxItems.CRYOGENIC_CORE, 1), n(ModItems.SUPERCONDUCTOR, 2)), items(NyxBlocks.GLACIAL_ICE), null));
    }

    private static List<ItemStack> researchSamples() {
        List<ItemStack> out = new ArrayList<>();
        List<Item> seen = new ArrayList<>();
        for (Research r : Research.values()) {
            if (seen.contains(r.sample())) continue;
            seen.add(r.sample());
            out.add(new ItemStack(r.sample()));
        }
        return out;
    }

    public static Spec get(String key) {
        return SPECS.getOrDefault(key, new Spec(key, Picture.LAB, 0, -1, List.of(), List.of(), List.of(), null));
    }
}
