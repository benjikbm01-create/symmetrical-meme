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

    /** One tooltip entry; a long one continues on a second line ({@code <key>.2}) so it never runs off the screen. */
    private static void line(List<Component> tooltip, String key, ChatFormatting style) {
        tooltip.add(Component.translatable(key).withStyle(style));
        if (net.minecraft.locale.Language.getInstance().has(key + ".2")) {
            tooltip.add(Component.translatable(key + ".2").withStyle(style));
        }
    }

    public static void tool(FamilyItem item, List<Component> tooltip) {
        line(tooltip, "tooltip.starhaven.equipment." + item.family().id(), ChatFormatting.GRAY);
        for (FamilyItem.Ability a : item.abilities()) {
            line(tooltip, "tooltip.starhaven.equipment.ability." + a.name().toLowerCase(), ChatFormatting.AQUA);
        }
    }

    public static void armor(FamilyItem item, ArmorItem.Type type, ItemStack stack, List<Component> tooltip) {
        Family f = item.family();
        line(tooltip, "tooltip.starhaven.equipment." + f.id(), ChatFormatting.GRAY);
        for (FamilyItem.Ability a : item.abilities()) {
            line(tooltip, "tooltip.starhaven.equipment.ability." + a.name().toLowerCase(), ChatFormatting.AQUA);
        }
        if (f.hasFullSet()) {
            line(tooltip, "tooltip.starhaven.equipment." + f.id() + ".piece", ChatFormatting.AQUA);
            line(tooltip, "tooltip.starhaven.equipment." + f.id() + ".set", ChatFormatting.DARK_AQUA);
        }
        if (SuitSeal.sealed(stack)) {
            line(tooltip, "tooltip.starhaven.equipment.sealed", ChatFormatting.GREEN);
            if (type == ArmorItem.Type.CHESTPLATE) {
                var modules = Suits.modules(stack);
                tooltip.add(Component.translatable("tooltip.starhaven.suit_modules", modules.size(), Suits.SLOTS).withStyle(ChatFormatting.AQUA));
                for (String m : modules) {
                    tooltip.add(Component.literal("  • ").append(Component.translatable("item.starhaven." + m)).withStyle(ChatFormatting.DARK_AQUA));
                }
            }
        } else {
            line(tooltip, "tooltip.starhaven.equipment.unsealed", ChatFormatting.GOLD);
        }
    }
}
