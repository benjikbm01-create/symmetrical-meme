package com.starhaven.automation;

import com.starhaven.Starhaven;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.List;

/**
 * Stage 7G — industry and automation: moderate local automation for a base on Earth or anywhere else, after legitimate
 * progression (titanium from the Moon; the Excavator after Lunar Geology, the Auto-Fabricator after Orbital
 * Construction). Every machine draws power, works only while loaded (no catch-up), keeps one authoritative inventory,
 * reaches only the blocks it touches (or its visible work area) and has a Stage 7 screen. See
 * docs/STAGE7_AUTOMATION.md.
 */
public final class AutomationContent {

    public static BlockEntityType<CropHarvesterBlockEntity> CROP_HARVESTER_BE;
    public static BlockEntityType<ExcavatorBlockEntity> EXCAVATOR_BE;
    public static BlockEntityType<TransferNodeBlockEntity> TRANSFER_NODE_BE;
    public static BlockEntityType<SortingHubBlockEntity> SORTING_HUB_BE;
    public static BlockEntityType<StorageVaultBlockEntity> STORAGE_VAULT_BE;
    public static BlockEntityType<InductionFurnaceBlockEntity> INDUCTION_FURNACE_BE;
    public static BlockEntityType<AutoFabricatorBlockEntity> AUTO_FABRICATOR_BE;

    public static MenuType<AutoMenu> CROP_HARVESTER_MENU, EXCAVATOR_MENU, TRANSFER_NODE_MENU, SORTING_HUB_MENU, STORAGE_VAULT_MENU,
        INDUCTION_FURNACE_MENU, AUTO_FABRICATOR_MENU;

    // what each menu holds (shared by the server's and the client's menu)
    public static final AutoMenu.Spec HARVESTER_SPEC = new AutoMenu.Spec(CropHarvesterBlockEntity.SLOTS, 0, 3, (i, s) -> false);
    public static final AutoMenu.Spec EXCAVATOR_SPEC = new AutoMenu.Spec(ExcavatorBlockEntity.SLOTS, 0, 9, (i, s) -> false);
    public static final AutoMenu.Spec NODE_SPEC = new AutoMenu.Spec(0, TransferNodeBlockEntity.FILTER_SLOTS, 3, (i, s) -> false);
    public static final AutoMenu.Spec HUB_SPEC = new AutoMenu.Spec(SortingHubBlockEntity.BUFFER, SortingHubBlockEntity.PER_FACE * 6, 9, (i, s) -> true);
    public static final AutoMenu.Spec VAULT_SPEC = new AutoMenu.Spec(StorageVaultBlockEntity.SLOTS, StorageVaultBlockEntity.FILTER_SLOTS, 4, (i, s) -> true);
    public static final AutoMenu.Spec FURNACE_SPEC = new AutoMenu.Spec(2, 0, 2,
        (i, s) -> i == InductionFurnaceBlockEntity.INPUT, InductionFurnaceBlockEntity.OUTPUT);
    public static final AutoMenu.Spec AUTOFAB_SPEC = new AutoMenu.Spec(AutoFabricatorBlockEntity.INPUTS + AutoFabricatorBlockEntity.OUTPUTS, 0,
        2 + AutoFabricatorBlockEntity.MAX_PARTS, (i, s) -> i < AutoFabricatorBlockEntity.INPUTS);

    /** Blueprints: titanium means a trip to the Moon first; the bigger machines need research too. */
    public static final String BASIC = "ilmenite";
    public static final String EXCAVATOR_RESEARCH = "research_lunar_geology";
    public static final String AUTOFAB_RESEARCH = "research_orbital_construction";

    private AutomationContent() {}

    public static void init() {
        AutomationBlocks.init();
        AutomationItems.init();
        CROP_HARVESTER_BE = be("crop_harvester", CropHarvesterBlockEntity::new, AutomationBlocks.CROP_HARVESTER);
        EXCAVATOR_BE = be("excavator", ExcavatorBlockEntity::new, AutomationBlocks.EXCAVATOR);
        TRANSFER_NODE_BE = be("transfer_node", TransferNodeBlockEntity::new, AutomationBlocks.TRANSFER_NODE);
        SORTING_HUB_BE = be("sorting_hub", SortingHubBlockEntity::new, AutomationBlocks.SORTING_HUB);
        STORAGE_VAULT_BE = be("storage_vault", StorageVaultBlockEntity::new, AutomationBlocks.STORAGE_VAULT);
        INDUCTION_FURNACE_BE = be("induction_furnace", InductionFurnaceBlockEntity::new, AutomationBlocks.INDUCTION_FURNACE);
        AUTO_FABRICATOR_BE = be("auto_fabricator", AutoFabricatorBlockEntity::new, AutomationBlocks.AUTO_FABRICATOR);
        CROP_HARVESTER_MENU = menu("crop_harvester", HARVESTER_SPEC);
        EXCAVATOR_MENU = menu("excavator", EXCAVATOR_SPEC);
        TRANSFER_NODE_MENU = menu("transfer_node", NODE_SPEC);
        SORTING_HUB_MENU = menu("sorting_hub", HUB_SPEC);
        STORAGE_VAULT_MENU = menu("storage_vault", VAULT_SPEC);
        INDUCTION_FURNACE_MENU = menu("induction_furnace", FURNACE_SPEC);
        AUTO_FABRICATOR_MENU = menu("auto_fabricator", AUTOFAB_SPEC);
        PlacedBlocks.init();
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> AutomationItems.TAB.forEach(entries::accept));
        Starhaven.LOG.info("Automation ready: {} machines", AutomationItems.TAB.size());
    }

    private static <T extends BlockEntity> BlockEntityType<T> be(String id, BlockEntityType.BlockEntitySupplier<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id(id), BlockEntityType.Builder.of(factory, block).build(null));
    }

    private static MenuType<AutoMenu> menu(String id, AutoMenu.Spec spec) {
        MenuType<AutoMenu>[] holder = new MenuType[1];
        holder[0] = Registry.register(BuiltInRegistries.MENU, Starhaven.id(id),
            new MenuType<>((cid, inv) -> new AutoMenu(holder[0], cid, inv, spec), FeatureFlags.VANILLA_SET));
        return holder[0];
    }

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static FabricatorRecipe r(String id, Item result, int count, String research, Part... parts) {
        return new FabricatorRecipe(id, Category.ELECTRONICS, result, count, List.of(parts), research);
    }

    /** The Stage 7G blueprints, appended to the Fabricator's list. */
    public static void recipes(List<FabricatorRecipe> all) {
        all.add(r("induction_furnace", AutomationItems.INDUCTION_FURNACE, 1, BASIC,
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 2), p(Items.FURNACE, 1), p(Items.COPPER_INGOT, 6)));
        all.add(r("transfer_node", AutomationItems.TRANSFER_NODE, 2, BASIC,
            p(ModItems.TITANIUM_INGOT, 1), p(Items.HOPPER, 1), p(ModItems.CIRCUIT_BOARD, 1), p(Items.IRON_INGOT, 2)));
        all.add(r("sorting_hub", AutomationItems.SORTING_HUB, 1, BASIC,
            p(ModItems.TITANIUM_INGOT, 4), p(Items.HOPPER, 2), p(Items.COMPARATOR, 1), p(ModItems.CIRCUIT_BOARD, 2)));
        all.add(r("storage_vault", AutomationItems.STORAGE_VAULT, 1, BASIC,
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.STRUCTURAL_PANEL, 4), p(Items.CHEST, 4), p(ModItems.CIRCUIT_BOARD, 1)));
        all.add(r("crop_harvester", AutomationItems.CROP_HARVESTER, 1, BASIC,
            p(ModItems.TITANIUM_INGOT, 4), p(ModItems.CIRCUIT_BOARD, 2), p(Items.IRON_HOE, 1), p(Items.SHEARS, 1), p(Items.HOPPER, 1)));
        all.add(r("excavator", AutomationItems.EXCAVATOR, 1, EXCAVATOR_RESEARCH,
            p(ModItems.TITANIUM_INGOT, 8), p(ModItems.CIRCUIT_BOARD, 4), p(Items.DIAMOND_PICKAXE, 1), p(ModItems.STRUCTURAL_PANEL, 4),
            p(Items.HOPPER, 1)));
        all.add(r("auto_fabricator", AutomationItems.AUTO_FABRICATOR, 1, AUTOFAB_RESEARCH,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 6), p(ModItems.STRUCTURAL_PANEL, 2), p(Items.CRAFTER, 1),
            p(Items.HOPPER, 1)));
    }
}
