package com.starhaven.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A plain item whose tooltip explains what it is for ({@code tooltip.starhaven.<id>}). */
public class HintItem extends Item {

    private final String key;

    public HintItem(String id, Properties properties) {
        super(properties);
        this.key = "tooltip.starhaven." + id;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
