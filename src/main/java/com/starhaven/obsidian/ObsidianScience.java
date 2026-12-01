package com.starhaven.obsidian;

import com.starhaven.discovery.Discovery;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Science and blueprints of the Obsidian system (Stage 6F).
 * <ul>
 * <li><b>Scan targets</b> ({@link #DISCOVERIES}): three per world — Ferrus' ferrite seams, magnetite formations and
 *     lodes; Tempest's fulgurite, conductive spires and static blooms; Infernum's magma fissures, infernite and pyre
 *     caps. Filed under each world in the PDA (the wildlife adds its own {@code creature_<id>} entries).</li>
 * <li><b>Research</b> (samples from the salvage sites' recorders): Ferrus Metallurgy (Mining Rig Log), Storm Electrics
 *     (Storm Station Log), Thermal Engineering (Thermal Probe Core) — enum entries in {@code science.Research}.</li>
 * <li><b>Blueprints</b> ({@link #recipes}): the machines that use each world, and the new materials put to work now in
 *     ordinary things (structural panels, rocket engines, thermal shielding, batteries).</li>
 * </ul>
 */
public final class ObsidianScience {

    public static final String FERRUS_RESEARCH = "research_ferrus_metallurgy";
    public static final String TEMPEST_RESEARCH = "research_storm_electrics";
    public static final String INFERNUM_RESEARCH = "research_thermal_engineering";
    /** Radiant Heat Shield: from Halcyon's rhenium — available before the first trip to Infernum. */
    public static final String HALCYON_RESEARCH = "research_halcyon_survey";

    public static final List<Discovery> DISCOVERIES = List.of(
        new Discovery("ferrite_seam", "ferrus", ObsidianItems.RAW_FERRITE, s -> s.is(ObsidianBlocks.FERRITE_ORE)),
        new Discovery("magnetite_formation", "ferrus", ObsidianItems.MAGNETITE, s -> s.is(ObsidianBlocks.MAGNETITE)),
        new Discovery("ferrus_lode", "ferrus", ObsidianItems.FERRUS_LODE, s -> s.is(ObsidianBlocks.FERRUS_LODE)),
        new Discovery("fulgurite", "tempest", ObsidianItems.FULGURITE_SHARD, s -> s.is(ObsidianBlocks.FULGURITE)),
        new Discovery("conductive_spire", "tempest", ObsidianItems.SPIRE_ROCK, s -> s.is(ObsidianBlocks.SPIRE_ROCK)),
        new Discovery("static_bloom", "tempest", ObsidianItems.STATIC_BLOOM, s -> s.is(ObsidianBlocks.STATIC_BLOOM)),
        new Discovery("magma_fissure", "infernum", ObsidianItems.PYRE_CAP, s -> s.is(ObsidianBlocks.MAGMA_FISSURE)),
        new Discovery("infernite", "infernum", ObsidianItems.RAW_INFERNITE, s -> s.is(ObsidianBlocks.INFERNITE_ORE)),
        new Discovery("pyre_cap", "infernum", ObsidianItems.PYRE_CAP, s -> s.is(ObsidianBlocks.PYRE_CAP)));

    /** The PDA icon of an Obsidian species (by its world), or null for other worlds. */
    public static Item creatureIcon(String planet) {
        return switch (planet) {
            case "ferrus" -> ObsidianItems.METAL_LICHEN;
            case "tempest" -> ObsidianItems.STORM_GRASS;
            case "infernum" -> ObsidianItems.PYRE_CAP;
            default -> null;
        };
    }

    private ObsidianScience() {}

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static void add(List<FabricatorRecipe> out, String id, Category category, Item result, int count, String research, Part... parts) {
        out.add(new FabricatorRecipe(id, category, result, count, List.of(parts), research));
    }

    /** The Obsidian blueprints, appended to the Fabricator's list by {@code FabricatorRecipes}. */
    public static void recipes(List<FabricatorRecipe> out) {
        // ---- Ferrus: structural alloy and high-volume extraction
        add(out, "deep_drill", Category.ELECTRONICS, ObsidianItems.DEEP_DRILL, 1, FERRUS_RESEARCH,
            p(ObsidianItems.FERRITE_INGOT, 6), p(ModItems.TITANIUM_INGOT, 4), p(Items.DIAMOND, 2), p(ModItems.CIRCUIT_BOARD, 2));
        add(out, "ferrite_plating", Category.HABITAT, ObsidianItems.FERRITE_PLATING, 8, FERRUS_RESEARCH,
            p(ObsidianItems.FERRITE_INGOT, 2), p(ModItems.STRUCTURAL_PANEL, 1));
        add(out, "structural_panel_ferrite", Category.HABITAT, ModItems.STRUCTURAL_PANEL, 6, FERRUS_RESEARCH,
            p(ObsidianItems.FERRITE_INGOT, 1), p(Items.IRON_INGOT, 2));
        // ---- Tempest: lightning, conductors and storage
        add(out, "arc_coil", Category.ELECTRONICS, ObsidianItems.ARC_COIL, 2, TEMPEST_RESEARCH,
            p(ObsidianItems.FULGURITE_SHARD, 3), p(Items.COPPER_INGOT, 4), p(ModItems.CONDUCTIVE_ALLOY, 1));
        add(out, "lightning_harvester", Category.ELECTRONICS, ObsidianItems.LIGHTNING_HARVESTER, 1, TEMPEST_RESEARCH,
            p(ObsidianItems.ARC_COIL, 2), p(Items.COPPER_INGOT, 6), p(Items.LIGHTNING_ROD, 1), p(ModItems.CIRCUIT_BOARD, 2));
        add(out, "storm_cell", Category.ELECTRONICS, ObsidianItems.STORM_CELL, 1, TEMPEST_RESEARCH,
            p(ObsidianItems.FULGURITE_SHARD, 2), p(ModItems.ENERGY_CELL, 1), p(Items.REDSTONE, 4));
        add(out, "storm_capacitor", Category.ELECTRONICS, ObsidianItems.STORM_CAPACITOR, 1, TEMPEST_RESEARCH,
            p(ObsidianItems.STORM_CELL, 4), p(ObsidianItems.FERRITE_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 1));
        add(out, "battery_bank_storm", Category.ELECTRONICS, ModItems.BATTERY_BANK, 2, TEMPEST_RESEARCH,
            p(ObsidianItems.STORM_CELL, 1), p(ModItems.STRUCTURAL_PANEL, 2), p(Items.COPPER_INGOT, 4));
        // ---- Infernum: refractory metal, propulsion, geothermal
        add(out, "fissure_tap", Category.ELECTRONICS, ObsidianItems.FISSURE_TAP, 1, INFERNUM_RESEARCH,
            p(ObsidianItems.INFERNITE_INGOT, 4), p(ModItems.CONDUCTIVE_ALLOY, 2), p(ModItems.TITANIUM_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 2));
        add(out, "thermal_nozzle", Category.SPACECRAFT, ObsidianItems.THERMAL_NOZZLE, 1, INFERNUM_RESEARCH,
            p(ObsidianItems.INFERNITE_INGOT, 3), p(ModItems.CERAMIC_COMPOSITE, 1));
        add(out, "rocket_engine_nozzle", Category.SPACECRAFT, ModItems.ROCKET_ENGINE, 3, INFERNUM_RESEARCH,
            p(ObsidianItems.THERMAL_NOZZLE, 1), p(Items.IRON_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 1));
        add(out, "upgrade_thermal_shielding_infernite", Category.SPACECRAFT, ModItems.UPGRADE_THERMAL_SHIELDING, 1, INFERNUM_RESEARCH,
            p(ObsidianItems.INFERNITE_INGOT, 2), p(ModItems.TITANIUM_INGOT, 1));
        // ---- preparation for Infernum: the shield is made from Halcyon's rhenium, before you go
        add(out, "suit_radiant_shield", Category.EQUIPMENT, ObsidianItems.SUIT_RADIANT_SHIELD, 1, HALCYON_RESEARCH,
            p(com.starhaven.halcyon.HalcyonItems.RHENIUM_INGOT, 3), p(ModItems.CERAMIC_COMPOSITE, 2), p(Items.GOLD_INGOT, 2));
    }
}
