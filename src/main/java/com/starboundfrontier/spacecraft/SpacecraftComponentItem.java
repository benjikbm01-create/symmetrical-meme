package com.starboundfrontier.spacecraft;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** An installable spacecraft component. Its numbers come from the attached {@link ComponentStats}. */
public class SpacecraftComponentItem extends Item {

    private final ComponentStats stats;

    public SpacecraftComponentItem(ComponentStats stats, Properties properties) {
        super(properties.stacksTo(1));
        this.stats = stats;
    }

    public ComponentStats stats() {
        return stats;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starbound_frontier.component." + stats.slot().name().toLowerCase())
            .withStyle(ChatFormatting.GRAY));
        if (stats.mass() != 0) {
            tooltip.add(stat("mass", String.format("%+.1f t", stats.mass()), stats.mass() < 0));
        }
        if (stats.massMultiplier() != 1) {
            tooltip.add(stat("hull_mass", String.format("%+d%%", Math.round((stats.massMultiplier() - 1) * 100)), stats.massMultiplier() < 1));
        }
        if (stats.fuelCapacity() != 0) {
            tooltip.add(stat("capacity", String.format("%+,d mB", stats.fuelCapacity()), true));
        }
        if (stats.slot() == ComponentStats.Slot.ENGINE) {
            tooltip.add(stat("vacuum_efficiency", String.format("x%.2f", stats.vacuumEfficiency()), stats.vacuumEfficiency() >= 1));
            tooltip.add(stat("atmospheric_efficiency", String.format("x%.2f", stats.atmosphericEfficiency()), stats.atmosphericEfficiency() >= 1));
            if (stats.ascentMultiplier() != 1) {
                tooltip.add(stat("ascent", String.format("%+d%%", Math.round((stats.ascentMultiplier() - 1) * 100)), stats.ascentMultiplier() < 1));
            }
        }
        if (stats.transferMultiplier() != 1) {
            tooltip.add(stat("transfer", String.format("%+d%%", Math.round((stats.transferMultiplier() - 1) * 100)), stats.transferMultiplier() < 1));
        }
        if (stats.aerobrakeMultiplier() != 1) {
            tooltip.add(stat("aerobrake", String.format("x%.1f", stats.aerobrakeMultiplier()), stats.aerobrakeMultiplier() > 1));
        }
        tooltip.add(Component.translatable("tooltip.starbound_frontier.min_tier", stats.minTier()).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.starbound_frontier.install." + stats.installClass().name().toLowerCase())
            .withStyle(stats.installClass() == ComponentStats.InstallClass.ORBITAL ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_AQUA));
    }

    private static Component stat(String key, String value, boolean good) {
        return Component.translatable("tooltip.starbound_frontier.stat." + key)
            .withStyle(ChatFormatting.GRAY)
            .append(Component.literal(" " + value).withStyle(good ? ChatFormatting.GREEN : ChatFormatting.RED));
    }
}
