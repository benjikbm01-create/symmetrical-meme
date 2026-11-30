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
        Integer condition = stack.get(com.starboundfrontier.registry.SBDataComponents.CONDITION);
        if (condition != null) {
            tooltip.add(Component.translatable("tooltip.starbound_frontier.condition", condition / 10)
                .withStyle(condition >= 500 ? ChatFormatting.GREEN : condition >= 250 ? ChatFormatting.GOLD : ChatFormatting.RED));
        }
        tooltip.add(Component.translatable("tooltip.starbound_frontier.bay", Component.translatable(stats.category().translationKey()))
            .withStyle(ChatFormatting.GRAY));
        String key = "tooltip.starbound_frontier.desc." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath();
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        if (stats.mass() != 0) tooltip.add(stat("mass", String.format("%+.1f t", stats.mass()), stats.mass() < 0));
        if (stats.massMultiplier() != 1) tooltip.add(stat("hull_mass", pct(stats.massMultiplier()), stats.massMultiplier() < 1));
        if (stats.fuelCapacity() != 0) tooltip.add(stat("capacity", String.format("%+,d mB", stats.fuelCapacity()), true));
        if (stats.category() == ComponentCategory.ENGINE) {
            tooltip.add(stat("vacuum_efficiency", String.format("x%.2f", stats.vacuumEfficiency()), stats.vacuumEfficiency() >= 1));
            tooltip.add(stat("atmospheric_efficiency", String.format("x%.2f", stats.atmosphericEfficiency()), stats.atmosphericEfficiency() >= 1));
            if (stats.ascentMultiplier() != 1) tooltip.add(stat("ascent", pct(stats.ascentMultiplier()), stats.ascentMultiplier() < 1));
            tooltip.add(stat("lift", String.format("%.0f t @ 1 g", stats.liftCapacity()), true));
            if (stats.requiredFuel() != null) {
                tooltip.add(Component.translatable("tooltip.starbound_frontier.stat.fuel_only").withStyle(ChatFormatting.AQUA));
            }
        }
        if (stats.cargoSlots() != 0) tooltip.add(stat("cargo", String.format("%+d", stats.cargoSlots()), true));
        if (stats.batteryCapacity() != 0) tooltip.add(stat("battery", String.format("%+,d E", stats.batteryCapacity()), true));
        if (stats.solarGeneration() != 0) tooltip.add(stat("solar", String.format("%d E/s", stats.solarGeneration()), true));
        if (stats.oxygenCapacity() != 0) tooltip.add(stat("oxygen", String.format("%,d mB", stats.oxygenCapacity()), true));
        if (stats.transferMultiplier() != 1) tooltip.add(stat("transfer", pct(stats.transferMultiplier()), stats.transferMultiplier() < 1));
        if (stats.aerobrakeMultiplier() != 1) tooltip.add(stat("aerobrake", String.format("x%.1f", stats.aerobrakeMultiplier()), true));
        if (stats.heatProtection() != 0) tooltip.add(stat("heat", "+" + stats.heatProtection(), true));
        if (stats.radiationProtection() != 0) tooltip.add(stat("radiation", "+" + stats.radiationProtection(), true));
        if (stats.landingGear()) tooltip.add(Component.translatable("tooltip.starbound_frontier.stat.landing_gear").withStyle(ChatFormatting.GREEN));
        if (stats.launchEnergy() != 0) tooltip.add(stat("launch_energy", String.format("%,d E", stats.launchEnergy()), false));
        if (stats.wearPerLaunch() + stats.wearPerLanding() > 0) {
            tooltip.add(Component.translatable("tooltip.starbound_frontier.wears").withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.starbound_frontier.min_tier", stats.minTier()).withStyle(ChatFormatting.DARK_GRAY));
        if (stats.crewedOnly()) tooltip.add(Component.translatable("tooltip.starbound_frontier.crewed_only").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.starbound_frontier.install." + stats.installClass().name().toLowerCase())
            .withStyle(stats.installClass() == ComponentStats.InstallClass.ORBITAL ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.DARK_AQUA));
    }

    private static String pct(double multiplier) {
        return String.format("%+d%%", Math.round((multiplier - 1) * 100));
    }

    private static Component stat(String key, String value, boolean good) {
        return Component.translatable("tooltip.starbound_frontier.stat." + key)
            .withStyle(ChatFormatting.GRAY)
            .append(Component.literal(" " + value).withStyle(good ? ChatFormatting.GREEN : ChatFormatting.RED));
    }
}
