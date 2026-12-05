package com.starhaven.construction;

import com.starhaven.Starhaven;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.List;

/**
 * Stage 7H — habitats and orbital stations: hand-built sealed rooms of any shape (kept by an Atmosphere Controller and
 * joined to prefab modules through their ports), the hull pieces to build them, a few pieces of furniture that were
 * missing, room purposes and the station services they give, environmental events with their warnings and shelters
 * ({@code com.starhaven.environment}), and the Odyssey's look options. See docs/STAGE7_HABITATS.md.
 */
public final class ConstructionContent {

    public static BlockEntityType<AtmosphereControllerBlockEntity> ATMOSPHERE_CONTROLLER_BE;
    public static BlockEntityType<CabinetBlockEntity> STORAGE_CABINET_BE;
    public static BlockEntityType<DisplayCaseBlock.Entity> DISPLAY_CASE_BE;

    private ConstructionContent() {}

    public static void init() {
        ConstructionBlocks.init();
        ConstructionItems.init();
        ATMOSPHERE_CONTROLLER_BE = be("atmosphere_controller", AtmosphereControllerBlockEntity::new, ConstructionBlocks.ATMOSPHERE_CONTROLLER);
        STORAGE_CABINET_BE = be("storage_cabinet", CabinetBlockEntity::new, ConstructionBlocks.STORAGE_CABINET);
        DISPLAY_CASE_BE = be("display_case", DisplayCaseBlock.Entity::new, ConstructionBlocks.DISPLAY_CASE);
        // a wall of ordinary blocks broken by hand: the rooms it closed look again at once (otherwise within 2 s)
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (level instanceof ServerLevel server) pokeRooms(server, pos);
        });
        HabitatPanels.init();
        com.starhaven.environment.EnvironmentEvents.init();
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> ConstructionItems.TAB.forEach(entries::accept));
        Starhaven.LOG.info("Habitat construction ready: {} blocks", ConstructionItems.TAB.size());
    }

    private static <T extends BlockEntity> BlockEntityType<T> be(String id, BlockEntityType.BlockEntitySupplier<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id(id), BlockEntityType.Builder.of(factory, block).build(null));
    }

    /** A block of some room's wall or air changed: its controller looks again on its next tick. */
    public static void pokeRooms(ServerLevel level, BlockPos pos) {
        for (HabitatModule m : HabitatManager.get(level).roomsAt(pos)) {
            BlockPos c = m.room().controller;
            if (level.isLoaded(c) && level.getBlockEntity(c) instanceof AtmosphereControllerBlockEntity controller) controller.poke();
        }
    }

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static FabricatorRecipe r(String id, Item result, int count, Part... parts) {
        return new FabricatorRecipe(id, Category.HABITAT, result, count, List.of(parts), null);
    }

    /** The Stage 7H blueprints, appended to the Fabricator's list (all available from the start: building is early game). */
    public static void recipes(List<FabricatorRecipe> all) {
        Item panel = ModItems.STRUCTURAL_PANEL;
        all.add(r("atmosphere_controller", ConstructionItems.ATMOSPHERE_CONTROLLER, 1,
            p(panel, 2), p(ModItems.CIRCUIT_BOARD, 1), p(Items.GLASS_PANE, 1), p(Items.COPPER_INGOT, 2)));
        all.add(r("hull_panel", ConstructionItems.HULL_PANEL, 8, p(panel, 1), p(Items.IRON_INGOT, 2)));
        all.add(r("floor_panel", ConstructionItems.FLOOR_PANEL, 8, p(panel, 1), p(Items.IRON_INGOT, 2), p(Items.GRAY_DYE, 1)));
        all.add(r("ceiling_panel", ConstructionItems.CEILING_PANEL, 4, p(panel, 1), p(Items.GLOWSTONE_DUST, 2), p(Items.IRON_INGOT, 1)));
        all.add(r("structural_frame", ConstructionItems.STRUCTURAL_FRAME, 4, p(panel, 1), p(Items.IRON_INGOT, 3)));
        all.add(r("pressure_window", ConstructionItems.PRESSURE_WINDOW, 4, p(Items.GLASS, 4), p(Items.IRON_INGOT, 2)));
        all.add(r("airlock_hatch", ConstructionItems.AIRLOCK_HATCH, 1, p(panel, 2), p(Items.IRON_INGOT, 4), p(Items.REDSTONE, 1)));
        all.add(r("storage_cabinet", ConstructionItems.STORAGE_CABINET, 1, p(panel, 1), p(Items.IRON_INGOT, 2), p(Items.CHEST, 1)));
        all.add(r("science_desk", ConstructionItems.SCIENCE_DESK, 1, p(Items.IRON_INGOT, 3), p(Items.GLASS_PANE, 1), p(ModItems.CIRCUIT_BOARD, 1)));
        all.add(r("display_case", ConstructionItems.DISPLAY_CASE, 1, p(Items.GLASS, 3), p(Items.IRON_INGOT, 2), p(Items.GLOWSTONE_DUST, 1)));
    }
}
