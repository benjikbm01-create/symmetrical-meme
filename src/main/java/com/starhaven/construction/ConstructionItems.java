package com.starhaven.construction;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/** Stage 7H items: the blocks' items (each explains itself in its tooltip). */
public final class ConstructionItems {

    static final List<Item> TAB = new ArrayList<>();

    public static final Item ATMOSPHERE_CONTROLLER = block(ConstructionBlocks.ATMOSPHERE_CONTROLLER);
    public static final Item HULL_PANEL = block(ConstructionBlocks.HULL_PANEL);
    public static final Item FLOOR_PANEL = block(ConstructionBlocks.FLOOR_PANEL);
    public static final Item CEILING_PANEL = block(ConstructionBlocks.CEILING_PANEL);
    public static final Item STRUCTURAL_FRAME = block(ConstructionBlocks.STRUCTURAL_FRAME);
    public static final Item PRESSURE_WINDOW = block(ConstructionBlocks.PRESSURE_WINDOW);
    public static final Item AIRLOCK_HATCH = register("airlock_hatch", new DoubleHighBlockItem(ConstructionBlocks.AIRLOCK_HATCH, new Item.Properties()) {
        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            tooltip.add(Component.translatable("tooltip.starhaven.airlock_hatch").withStyle(ChatFormatting.GRAY));
        }
    });
    public static final Item STORAGE_CABINET = block(ConstructionBlocks.STORAGE_CABINET);
    public static final Item SCIENCE_DESK = block(ConstructionBlocks.SCIENCE_DESK);
    public static final Item DISPLAY_CASE = block(ConstructionBlocks.DISPLAY_CASE);

    private ConstructionItems() {}

    static void init() {}

    private static Item block(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return register(name, new HintBlockItem(block, name, new Item.Properties()));
    }

    private static Item register(String name, Item item) {
        Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        TAB.add(item);
        return item;
    }
}
