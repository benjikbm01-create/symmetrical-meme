package com.starhaven.planetary;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/** Stage 7C items: the block items, and Helium-3 caught from the solar wind in lunar and Halcyon orbit. */
public final class PlanetaryItems {

    static final List<Item> TAB = new ArrayList<>();

    public static final Item ORBITAL_COLLECTOR = block(PlanetaryBlocks.ORBITAL_COLLECTOR);
    public static final Item PLUME_CRYSTAL_CLUSTER = block(PlanetaryBlocks.PLUME_CRYSTAL_CLUSTER);
    public static final Item SULFUR_CONCRETE = block(PlanetaryBlocks.SULFUR_CONCRETE);

    /**
     * Helium-3 from the solar wind (Orbital Collector in lunar or Halcyon orbit): fusion fuel in place of raw ilmenite,
     * and the coolant of a dilution refrigerator (a Cryogenic Core without Glacius).
     */
    public static final Item HELIUM3_CELL = simple("helium3_cell", new Item.Properties().rarity(Rarity.UNCOMMON));

    private PlanetaryItems() {}

    static void init() {}

    private static Item simple(String name, Item.Properties p) {
        return register(name, new HintItem(name, p));
    }

    private static Item block(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return register(name, new HintBlockItem(block, name, new Item.Properties()));
    }

    private static Item register(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        TAB.add(registered);
        return registered;
    }
}
