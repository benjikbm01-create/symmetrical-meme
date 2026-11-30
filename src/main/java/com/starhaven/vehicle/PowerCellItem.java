package com.starhaven.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Portable Power Cell: a single-use emergency charge for a rover or exosuit (right-click the vehicle). */
public class PowerCellItem extends Item {

    public static final int ENERGY = 8_000;

    public PowerCellItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.power_cell", ENERGY).withStyle(ChatFormatting.GRAY));
    }
}
