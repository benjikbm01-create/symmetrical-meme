package com.starhaven.automation;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/** Stage 7G items: the machines' block items (each explains itself in its tooltip). */
public final class AutomationItems {

    static final List<Item> TAB = new ArrayList<>();

    public static final Item CROP_HARVESTER = block(AutomationBlocks.CROP_HARVESTER);
    public static final Item EXCAVATOR = block(AutomationBlocks.EXCAVATOR);
    public static final Item TRANSFER_NODE = block(AutomationBlocks.TRANSFER_NODE);
    public static final Item SORTING_HUB = block(AutomationBlocks.SORTING_HUB);
    public static final Item STORAGE_VAULT = block(AutomationBlocks.STORAGE_VAULT);
    public static final Item INDUCTION_FURNACE = block(AutomationBlocks.INDUCTION_FURNACE);
    public static final Item AUTO_FABRICATOR = block(AutomationBlocks.AUTO_FABRICATOR);

    private AutomationItems() {}

    static void init() {}

    private static Item block(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        Item item = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), new HintBlockItem(block, name, new Item.Properties()));
        TAB.add(item);
        return item;
    }
}
