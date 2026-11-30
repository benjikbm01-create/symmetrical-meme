package com.starhaven.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** One piece of the spacesuit; all four together seal you against vacuum. */
public class SpacesuitItem extends ArmorItem {

    public SpacesuitItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.spacesuit").withStyle(ChatFormatting.GRAY));
        if (getType() == Type.CHESTPLATE) {
            var modules = com.starhaven.survival.Suits.modules(stack);
            tooltip.add(Component.translatable("tooltip.starhaven.suit_modules", modules.size(), com.starhaven.survival.Suits.SLOTS)
                .withStyle(ChatFormatting.AQUA));
            for (String m : modules) {
                tooltip.add(Component.literal("  • ").append(Component.translatable("item.starhaven." + m)).withStyle(ChatFormatting.DARK_AQUA));
            }
        }
    }
}
