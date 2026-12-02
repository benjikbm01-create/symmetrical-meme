package com.starhaven.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 6 items of the Odyssey (workstream O-sys): the Flagship Yard and the six fabricated flagship components it is
 * built from (Fabricator recipes in {@code FabricatorRecipes}, from Sol and Halcyon materials only).
 */
public final class OdysseyItems {

    static final List<Item> TAB_ORDER = new ArrayList<>();

    public static final Item FLAGSHIP_YARD = register("flagship_yard", new HintBlockItem(OdysseyBlocks.FLAGSHIP_YARD, "flagship_yard",
        new Item.Properties().rarity(Rarity.RARE)));
    public static final Item STRUCTURAL_TRUSS = component("structural_truss", 64);
    public static final Item FLAGSHIP_HULL_PLATING = component("flagship_hull_plating", 64);
    public static final Item REACTOR_CORE = component("reactor_core", 4);
    public static final Item LIFE_SUPPORT_MODULE = component("life_support_module", 8);
    public static final Item FLAGSHIP_DRIVE_ASSEMBLY = component("flagship_drive_assembly", 4);
    public static final Item HANGAR_SYSTEMS = component("hangar_systems", 8);

    public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Starhaven.id("odyssey"),
        FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starhaven.odyssey"))
            .icon(() -> new ItemStack(FLAGSHIP_YARD))
            .displayItems((params, out) -> TAB_ORDER.forEach(out::accept))
            .build());

    private OdysseyItems() {}

    private static Item component(String name, int stack) {
        return register(name, new HintItem(name, new Item.Properties().stacksTo(stack).rarity(Rarity.UNCOMMON)));
    }

    private static Item register(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        TAB_ORDER.add(registered);
        return registered;
    }

    public static void init() {}
}
