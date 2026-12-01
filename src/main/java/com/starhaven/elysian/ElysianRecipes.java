package com.starhaven.elysian;

import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Fabricator blueprints of the Elysian system. Each world's research (from its Pathfinder site) unlocks what that
 * world is good for; the machines need only Sol and Halcyon materials beside the world's own, so nothing here is
 * circular. Added to the Fabricator's list by one line in {@code FabricatorRecipes}.
 */
public final class ElysianRecipes {

    public static final String AEROLOGY = "research_zephyrian_aerology";
    public static final String BIOLOGY = "research_aurora_biology";
    public static final String ECOLOGY = "research_pelagic_ecology";

    private ElysianRecipes() {}

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static void add(List<FabricatorRecipe> out, String id, Category c, Item result, int count, String research, Part... parts) {
        out.add(new FabricatorRecipe(id, c, result, count, List.of(parts), research));
    }

    public static void addTo(List<FabricatorRecipe> out) {
        // ---- Zephyria: atmospheric energy, aerospace parts, lightweight construction
        add(out, "updraft_turbine", Category.ELECTRONICS, ElysianItems.UPDRAFT_TURBINE, 1, AEROLOGY,
            p(ModItems.TITANIUM_INGOT, 4), p(ElysianItems.GOSSAMER_SILK, 4), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 2));
        add(out, "gossamer_glider", Category.EQUIPMENT, ElysianItems.GOSSAMER_GLIDER, 1, AEROLOGY,
            p(ElysianItems.GOSSAMER_SILK, 8), p(ElysianItems.WINDGLASS_SHARD, 2), p(Items.STRING, 4));
        add(out, "structural_panel_aerolith", Category.HABITAT, ModItems.STRUCTURAL_PANEL, 6, AEROLOGY,
            p(ElysianItems.AEROLITH, 4), p(Items.IRON_INGOT, 2));
        add(out, "rocket_engine_windglass", Category.SPACECRAFT, ModItems.ROCKET_ENGINE, 2, AEROLOGY,
            p(ElysianItems.WINDGLASS_SHARD, 4), p(Items.IRON_INGOT, 4), p(Items.FURNACE, 1), p(ModItems.CIRCUIT_BOARD, 1));
        // ---- Aurora: biotechnology
        add(out, "vitalis_salve", Category.SURVIVAL, ElysianItems.VITALIS_SALVE, 2, BIOLOGY,
            p(ElysianItems.VITALIS_ROOT, 3), p(ElysianItems.BIOLUME, 1), p(Items.GLASS_BOTTLE, 2));
        add(out, "hydroponic_tray_biolume", Category.HABITAT, ModItems.HYDROPONIC_TRAY, 3, BIOLOGY,
            p(ElysianItems.GLOWWOOD_PLANKS, 4), p(ElysianItems.BIOLUME, 2), p(Items.IRON_INGOT, 1));
        // ---- Pelagia: marine energy, aquatic medicine, underwater construction
        add(out, "wave_generator", Category.ELECTRONICS, ElysianItems.WAVE_GENERATOR, 1, ECOLOGY,
            p(ModItems.TITANIUM_INGOT, 4), p(ElysianItems.CORALSTONE_BRICKS, 4), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 2));
        add(out, "reef_tonic", Category.SURVIVAL, ElysianItems.REEF_TONIC, 2, ECOLOGY,
            p(ElysianItems.BRIGHTKELP, 3), p(ElysianItems.SEAGRAPE, 1), p(Items.GLASS_BOTTLE, 2));
        add(out, "habitat_pressure_plating_coralstone", Category.HABITAT, ModItems.HABITAT_PRESSURE_PLATING, 4, ECOLOGY,
            p(ElysianItems.CORALSTONE_BRICKS, 4), p(ModItems.TITANIUM_INGOT, 1));
    }
}
