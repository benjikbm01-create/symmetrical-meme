package com.starhaven.item;

import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Oxygen Tank: carry it anywhere in your inventory; your spacesuit breathes from it after its own supply. */
public class OxygenTankItem extends Item {

    public OxygenTankItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * Oxygen.stored(stack) / Math.max(1, Oxygen.capacity(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x5BC8F5;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.oxygen", Oxygen.seconds(Oxygen.stored(stack)), Oxygen.seconds(Oxygen.capacity(stack)))
            .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.oxygen_tank.use").withStyle(ChatFormatting.GRAY));
    }
}
