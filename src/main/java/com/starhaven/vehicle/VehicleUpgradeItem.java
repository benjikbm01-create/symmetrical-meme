package com.starhaven.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A rover or exosuit upgrade module: its effect and where it is fitted, in the tooltip. */
public class VehicleUpgradeItem extends Item {

    public VehicleUpgradeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        VehicleUpgrade u = VehicleUpgrade.of(stack);
        if (u == null) return;
        tooltip.add(u.effect().copy().withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(u.kind == 0 ? "tooltip.starhaven.rover_upgrade" : u.kind == 2 ? "tooltip.starhaven.submersible_upgrade" : "tooltip.starhaven.exosuit_upgrade")
            .withStyle(ChatFormatting.GRAY));
    }
}
