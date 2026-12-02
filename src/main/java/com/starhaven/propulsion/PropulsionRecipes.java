package com.starhaven.propulsion;

import com.starhaven.elysian.ElysianItems;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.registry.ModItems;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Stage 6D Fabricator blueprints of the two new engines. Nothing is circular: the Fusion Drive needs Sol and Halcyon
 * materials (Halcyon is reached with the Stage 5 Interstellar Drive); the Fold Drive Mk II rebuilds an Interstellar
 * Drive with Zephyrian windglass, so it needs a second star charted and visited with the standard drive first.
 */
public final class PropulsionRecipes {

    /** Fusion Drive: Halcyon Survey research (any survey-probe wreck at Halcyon). */
    public static final String FUSION_RESEARCH = "research_halcyon_survey";
    /** Fold Drive Mk II: Zephyrian Aerology research (the Pathfinder site on Zephyria, Elysian system). */
    public static final String FOLD_RESEARCH = "research_zephyrian_aerology";

    /** A later material that can line the fusion torch instead of rhenium (see {@link #registerThermalLining}). */
    private record Lining(String id, Supplier<Item> material, int count, String research) {}

    private static final List<Lining> LININGS = new ArrayList<>();

    private PropulsionRecipes() {}

    /**
     * Hook for a later star system's thermal material (Obsidian's Infernum is the planned one): adds a second Fusion
     * Drive blueprint in which {@code count} of that material replace the four Rhenium Ingots, unlocked by its own
     * research. Call it from that system's {@code init()}, before the Fabricator's list is first read (recipes are built
     * lazily on first use). The Fusion Drive item and its effect stay the same; an improved <i>variant</i> would be a new
     * upgrade id appended to {@code Upgrade}, never a change to this one.
     */
    public static void registerThermalLining(String recipeId, Supplier<Item> material, int count, String research) {
        LININGS.add(new Lining(recipeId, material, count, research));
    }

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    public static void addTo(List<FabricatorRecipe> out) {
        out.add(new FabricatorRecipe("upgrade_fusion_drive", Category.SPACECRAFT, PropulsionContent.UPGRADE_FUSION_DRIVE, 1, List.of(
            p(HalcyonItems.RHENIUM_INGOT, 4), p(HalcyonItems.ABYSSAL_NODULE, 2), p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.ENERGY_CELL, 2),
            p(ModItems.ROCKET_ENGINE, 1), p(ModItems.CIRCUIT_BOARD, 4)), FUSION_RESEARCH));
        for (Lining l : LININGS) {
            out.add(new FabricatorRecipe(l.id(), Category.SPACECRAFT, PropulsionContent.UPGRADE_FUSION_DRIVE, 1, List.of(
                p(l.material().get(), l.count()), p(HalcyonItems.ABYSSAL_NODULE, 2), p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.ENERGY_CELL, 2),
                p(ModItems.ROCKET_ENGINE, 1), p(ModItems.CIRCUIT_BOARD, 4)), l.research()));
        }
        out.add(new FabricatorRecipe("upgrade_fold_drive", Category.SPACECRAFT, PropulsionContent.UPGRADE_FOLD_DRIVE, 1, List.of(
            p(ModItems.UPGRADE_INTERSTELLAR_DRIVE, 1), p(ElysianItems.WINDGLASS_SHARD, 6), p(HalcyonItems.AETHER_CRYSTAL, 4),
            p(ModItems.SUPERCONDUCTOR, 6), p(ModItems.ENERGY_CELL, 4), p(ModItems.PHOTONIC_CRYSTAL, 4)), FOLD_RESEARCH));
    }
}
