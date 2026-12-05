package com.starhaven.item;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** A block item that explains itself in its tooltip ({@code tooltip.starhaven.<id>}, when that text exists). */
public class HintBlockItem extends BlockItem {

    private final String key;

    public HintBlockItem(Block block, String id, Properties properties) {
        super(block, properties);
        this.key = "tooltip.starhaven." + id;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (Language.getInstance().has(key)) tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        // Stage 7: multi-block machines say how much room they take
        if (Language.getInstance().has(key + ".size")) tooltip.add(Component.translatable(key + ".size").withStyle(ChatFormatting.AQUA));
        Integer fuel = stack.get(com.starhaven.registry.ModDataComponents.FUEL);
        if (fuel != null) tooltip.add(Component.translatable("tooltip.starhaven.stored_fuel", fuel).withStyle(ChatFormatting.GOLD));
    }
}
