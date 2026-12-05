package com.starhaven.infra;

import com.starhaven.Starhaven;
import com.starhaven.elysian.ElysianItems;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.nyx.NyxItems;
import com.starhaven.obsidian.ObsidianItems;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Stage 6I (workstream Infrastructure): advanced projects that reward a network of bases and keep earlier worlds
 * useful — the Fusion Reactor (power for big habitats and shipyards), orbital transportation hubs (Hub Console: a
 * flagship mooring beside a station, service from the station's own tanks, facilities), the long-term scientific
 * projects (Project Console) with their rewards (Gene-Therapy Kit, Fuel Recycler), and the owner's ship name on the
 * Odyssey's People page. Details: docs/STAGE6_INFRA.md. Called once from {@link Starhaven#onInitialize()}.
 */
public final class InfraContent {

    /** Blocks that cool a Fusion Reactor face (water counts as well). */
    public static final TagKey<Block> FUSION_COOLANT = TagKey.create(Registries.BLOCK, Starhaven.id("fusion_coolant"));
    /** Seats that make a hub's meeting area. */
    public static final TagKey<Block> HUB_SEATS = TagKey.create(Registries.BLOCK, Starhaven.id("hub_seats"));

    /** Research that unlocks the reactor and its standard fuel (Infernum's Thermal Engineering), the cryo fuel (Glacius). */
    public static final String FUSION_RESEARCH = "research_thermal_engineering", CRYO_FUEL_RESEARCH = "research_glacial_cryogeology";
    /** Hubs and projects belong to the deep-space era (the Flagship Yard's research). */
    public static final String HUB_RESEARCH = "research_deep_space_propulsion";

    private InfraContent() {}

    public static void init() {
        InfraBlocks.init();
        InfraItems.init();
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> InfraItems.TAB.forEach(entries::accept));
        InfraPanels.init();
        Starhaven.LOG.info("Infrastructure ready: fusion, {} hub service rates, {} science projects", 3, Projects.ALL.size());
    }

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static FabricatorRecipe r(String id, Category c, Item result, int count, String research, Part... parts) {
        return new FabricatorRecipe(id, c, result, count, List.of(parts), research);
    }

    /** The Stage 6I blueprints, appended to the Fabricator's list. */
    public static void recipes(List<FabricatorRecipe> all) {
        all.add(r("fusion_reactor", Category.ELECTRONICS, InfraItems.FUSION_REACTOR, 1, FUSION_RESEARCH,
            p(ObsidianItems.FERRITE_INGOT, 6), p(NyxItems.CRYOGENIC_CORE, 2), p(ModItems.SUPERCONDUCTOR, 4),
            p(ObsidianItems.INFERNITE_INGOT, 2), p(ModItems.CIRCUIT_BOARD, 4)));
        // Stage 7G (DECISIONS 81): one pellet per run, contained in a Superconductor (a Cryo Condenser step) — was two
        // pellets from the ice and ilmenite alone, which made late-game energy (and fuel made from it) nearly free
        all.add(r("fusion_fuel_pellet", Category.ELECTRONICS, InfraItems.FUSION_FUEL_PELLET, 1, FUSION_RESEARCH,
            p(ModItems.LUNAR_ICE_CRYSTAL, 3), p(ModItems.RAW_ILMENITE, 1), p(ModItems.SUPERCONDUCTOR, 1)));
        all.add(r("cryo_fusion_pellet", Category.ELECTRONICS, InfraItems.CRYO_FUSION_PELLET, 1, CRYO_FUEL_RESEARCH,
            p(NyxItems.CRYO_CRYSTAL, 2), p(ModItems.RAW_ILMENITE, 1), p(ModItems.SUPERCONDUCTOR, 1)));
        all.add(r("hub_console", Category.SPACECRAFT, InfraItems.HUB_CONSOLE, 1, HUB_RESEARCH,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 4), p(ModItems.CONDUCTIVE_ALLOY, 2), p(Items.GLASS_PANE, 2)));
        all.add(r("project_console", Category.ELECTRONICS, InfraItems.PROJECT_CONSOLE, 1, HUB_RESEARCH,
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 4), p(ModItems.SUPERCONDUCTOR, 2), p(Items.GLASS_PANE, 2)));
        all.add(r("gene_therapy_kit", Category.SURVIVAL, InfraItems.GENE_THERAPY_KIT, 1, Projects.GENOME_REWARD,
            p(ElysianItems.VITALIS_ROOT, 2), p(ElysianItems.REEF_TONIC, 1), p(NyxItems.LUMICAP_GEL, 2), p(HalcyonItems.SUNPOD, 1)));
        all.add(r("upgrade_fuel_recycler", Category.SPACECRAFT, InfraItems.UPGRADE_FUEL_RECYCLER, 1, Projects.PROPULSION_REWARD,
            p(NyxItems.GRAVITON_LATTICE, 1), p(ObsidianItems.THERMAL_NOZZLE, 1), p(ObsidianItems.INFERNITE_INGOT, 2),
            p(ModItems.SUPERCONDUCTOR, 2), p(ModItems.CIRCUIT_BOARD, 2)));
    }
}
