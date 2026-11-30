package com.starhaven.item;

import com.starhaven.space.ShipClass;
import com.starhaven.space.Upgrade;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A spacecraft upgrade module: its tooltip says exactly what it does and where it fits. */
public class UpgradeItem extends Item {

    public UpgradeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Upgrade u = Upgrade.of(stack);
        if (u == null) return;
        tooltip.add(u.effect().copy().withStyle(ChatFormatting.AQUA));
        StringBuilder fits = new StringBuilder();
        for (ShipClass c : ShipClass.values()) {
            if (!u.fits(c)) continue;
            if (!fits.isEmpty()) fits.append(", ");
            fits.append(c.displayName().getString());
        }
        tooltip.add(Component.translatable("tooltip.starhaven.upgrade_fits", fits.toString()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.starhaven.upgrade_install").withStyle(ChatFormatting.DARK_GRAY));
    }
}
