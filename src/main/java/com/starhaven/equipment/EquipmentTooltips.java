package com.starhaven.equipment;

import com.starhaven.survival.Suits;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The tooltip of every family item: what the family is for and where it belongs, then each ability, then (armour) the
 * per-piece and full-set effects and whether the piece is sealed for vacuum. Every line is a translation key in
 * {@code tooltip.starhaven.equipment.*} (tools/data/generate_stage7_equipment_data.py).
 */
public final class EquipmentTooltips {

    private EquipmentTooltips() {}

    public static void tool(FamilyItem item, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.starhaven.equipment." + item.family().id()).withStyle(ChatFormatting.GRAY));
        for (FamilyItem.Ability a : item.abilities()) {
            tooltip.add(Component.translatable("tooltip.starhaven.equipment.ability." + a.name().toLowerCase()).withStyle(ChatFormatting.AQUA));
        }
    }

    public static void armor(FamilyItem item, ArmorItem.Type type, ItemStack stack, List<Component> tooltip) {
        Family f = item.family();
        tooltip.add(Component.translatable("tooltip.starhaven.equipment." + f.id()).withStyle(ChatFormatting.GRAY));
        for (FamilyItem.Ability a : item.abilities()) {
            tooltip.add(Component.translatable("tooltip.starhaven.equipment.ability." + a.name().toLowerCase()).withStyle(ChatFormatting.AQUA));
        }
        if (f.hasFullSet()) {
            tooltip.add(Component.translatable("tooltip.starhaven.equipment." + f.id() + ".piece").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.starhaven.equipment." + f.id() + ".set").withStyle(ChatFormatting.DARK_AQUA));
        }
        if (SuitSeal.sealed(stack)) {
            tooltip.add(Component.translatable("tooltip.starhaven.equipment.sealed").withStyle(ChatFormatting.GREEN));
            if (type == ArmorItem.Type.CHESTPLATE) {
                var modules = Suits.modules(stack);
                tooltip.add(Component.translatable("tooltip.starhaven.suit_modules", modules.size(), Suits.SLOTS).withStyle(ChatFormatting.AQUA));
                for (String m : modules) {
                    tooltip.add(Component.literal("  • ").append(Component.translatable("item.starhaven." + m)).withStyle(ChatFormatting.DARK_AQUA));
                }
            }
        } else {
            tooltip.add(Component.translatable("tooltip.starhaven.equipment.unsealed").withStyle(ChatFormatting.GOLD));
        }
    }
}
