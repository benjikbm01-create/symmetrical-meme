package com.starhaven.planetary;

import com.starhaven.Starhaven;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.geology.GeologyTable;
import com.starhaven.geology.GeologyWorldgen;
import com.starhaven.infra.InfraContent;
import com.starhaven.infra.InfraItems;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.nyx.NyxItems;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.List;

/**
 * Stage 7C — planetary purposes: the Orbital Collector (every staging orbit has its own catch), Helium-3, Enceladus'
 * plume crystal clusters, sulfur concrete, the geology of the plainer worlds ({@link GeologyWorldgen}) and the
 * blueprints that give the planetary materials recurring uses. See docs/PLANETARY_PURPOSES.md and docs/STAGE7_MATERIALS.md.
 */
public final class PlanetaryContent {

    public static BlockEntityType<OrbitalCollector> ORBITAL_COLLECTOR_BE;
    public static MenuType<ProcessMenu> ORBITAL_COLLECTOR_MENU;

    public static final String COLLECTOR_RESEARCH = "research_orbital_construction";
    public static final String CRYO_RESEARCH = "research_cryogenics";

    private PlanetaryContent() {}

    public static void init() {
        PlanetaryBlocks.init();
        PlanetaryItems.init();
        ORBITAL_COLLECTOR_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("orbital_collector"),
            BlockEntityType.Builder.of(OrbitalCollector::new, PlanetaryBlocks.ORBITAL_COLLECTOR).build(null));
        ORBITAL_COLLECTOR_MENU = Registry.register(BuiltInRegistries.MENU, Starhaven.id("orbital_collector"), new MenuType<>(
            (id, inv) -> new ProcessMenu(PlanetaryContent.ORBITAL_COLLECTOR_MENU, id, inv, 1, s -> false), FeatureFlags.VANILLA_SET));
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> PlanetaryItems.TAB.forEach(entries::accept));
        GeologyWorldgen.init();
        Starhaven.LOG.info("Planetary purposes ready: {} orbital catches, {} geology features", OrbitalCollector.CATCHES.size(),
            GeologyTable.ALL.size());
    }

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static FabricatorRecipe r(String id, Category c, Item result, int count, String research, Part... parts) {
        return new FabricatorRecipe(id, c, result, count, List.of(parts), research);
    }

    /** The Stage 7C blueprints, appended to the Fabricator's list. */
    public static void recipes(List<FabricatorRecipe> all) {
        all.add(r("orbital_collector", Category.ELECTRONICS, PlanetaryItems.ORBITAL_COLLECTOR, 1, COLLECTOR_RESEARCH,
            p(ModItems.TITANIUM_INGOT, 3), p(ModItems.STRUCTURAL_PANEL, 2), p(ModItems.CIRCUIT_BOARD, 2), p(Items.COPPER_INGOT, 4)));
        // helium-3 from the solar wind: fusion fuel without lunar ilmenite, and dilution cooling for a Cryogenic Core
        // (Stage 7G, DECISIONS 80: one pellet per run and a Superconductor, as the ilmenite recipes)
        all.add(r("fusion_fuel_pellet_helium3", Category.ELECTRONICS, InfraItems.FUSION_FUEL_PELLET, 1, InfraContent.FUSION_RESEARCH,
            p(ModItems.LUNAR_ICE_CRYSTAL, 3), p(PlanetaryItems.HELIUM3_CELL, 1), p(ModItems.SUPERCONDUCTOR, 1)));
        all.add(r("cryo_fusion_pellet_helium3", Category.ELECTRONICS, InfraItems.CRYO_FUSION_PELLET, 1, InfraContent.CRYO_FUEL_RESEARCH,
            p(NyxItems.CRYO_CRYSTAL, 2), p(PlanetaryItems.HELIUM3_CELL, 1), p(ModItems.SUPERCONDUCTOR, 1)));
        all.add(r("cryogenic_core_helium3", Category.ELECTRONICS, NyxItems.CRYOGENIC_CORE, 1, CRYO_RESEARCH,
            p(PlanetaryItems.HELIUM3_CELL, 2), p(ModItems.SUPERCONDUCTOR, 2), p(ModItems.TITANIUM_INGOT, 2)));
        // Enceladus' plume crystals: the other home-system route to a Cryogenic Core
        all.add(r("cryogenic_core_plume", Category.ELECTRONICS, NyxItems.CRYOGENIC_CORE, 1, CRYO_RESEARCH,
            p(ModItems.PLUME_CRYSTAL, 2), p(ModItems.SUPERCONDUCTOR, 2), p(ModItems.TITANIUM_INGOT, 2)));
    }
}
