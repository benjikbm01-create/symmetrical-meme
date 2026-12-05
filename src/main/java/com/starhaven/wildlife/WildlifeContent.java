package com.starhaven.wildlife;

import com.starhaven.Starhaven;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Species;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Stage 7F — wildlife, farming and cooking (docs/STAGE7_WILDLIFE_FOOD.md): creature temperaments and drops (the goals
 * live in {@code creature.CreatureGoals}), the two hunters of Infernum and Umbra ({@link WildlifeSpecies}), alien plants
 * and trees at home ({@link AlienFlora}, {@link AlienSapling}), food and the Galley ({@link GalleyBlock},
 * {@link GalleyRecipes}), the alien potions ({@link WildPotions}, {@link WildEffects}) and the Discovery Log
 * ({@link DiscoveryLog}, {@link Encounters}, {@link Landforms}).
 */
public final class WildlifeContent {

    public static BlockEntityType<GalleyBlockEntity> GALLEY_BE;
    public static MenuType<GalleyMenu> GALLEY_MENU;

    private WildlifeContent() {}

    public static void init() {
        WildEffects.init();
        WildBlocks.init();
        WildItems.init();
        GALLEY_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("galley"),
            BlockEntityType.Builder.of(GalleyBlockEntity::new, WildBlocks.GALLEY).build(null));
        GALLEY_MENU = Registry.register(BuiltInRegistries.MENU, Starhaven.id("galley"), new MenuType<>(GalleyMenu::new, FeatureFlags.VANILLA_SET));
        WildPotions.init();
        WildlifeSpecies.register();
        AlienFlora.init();
        Encounters.init();
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> WildItems.TAB.forEach(entries::accept));
        // alien plants and the saplings compost like their vanilla kin (bone meal for the farm)
        for (var b : AlienFlora.plants().keySet()) {
            Item item = b.asItem();
            if (item != net.minecraft.world.item.Items.AIR) CompostingChanceRegistry.INSTANCE.add(item, 0.65f);
        }
        for (Item s : WildItems.SAPLINGS) CompostingChanceRegistry.INSTANCE.add(s, 0.3f);
        int[] counts = new int[Species.Temperament.values().length];
        for (Species sp : CreatureSpecies.ALL_WORLDS) counts[sp.temperament().ordinal()]++;
        Starhaven.LOG.info("Wildlife, farming and cooking ready: {} species ({} passive, {} neutral, {} territorial, {} hostile), "
                + "{} plants that spread at home, {} saplings, {} foods, {} galley recipes, {} brewing steps",
            CreatureSpecies.ALL_WORLDS.size(), counts[0], counts[1], counts[2], counts[3], AlienFlora.plants().size(),
            WildItems.SAPLINGS.size(), WildItems.FOODS.size(), GalleyRecipes.all().size(), WildPotions.MIXES.size());
    }
}
