package com.starboundfrontier.item;

import earth.terrarium.adastra.common.registry.ModDataManagers;
import earth.terrarium.adastra.common.tags.ModFluidTags;
import earth.terrarium.adastra.common.utils.FluidUtils;
import earth.terrarium.common_storage_lib.context.ItemContext;
import earth.terrarium.common_storage_lib.fluid.impl.SimpleFluidStorage;
import earth.terrarium.common_storage_lib.fluid.util.FluidProvider;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Portable emergency fuel supply (4 buckets of any rocket fuel). Fill it at a Fuel Depot, carry it, and pour it into a
 * spacecraft's hatch fuel slot or an Ad Astra rocket's fuel slot. It moves real fuel; it never creates any.
 */
public class FuelCanisterItem extends Item implements FluidProvider.Item {

    public static final long CAPACITY_MB = 4_000;

    public FuelCanisterItem(Properties properties) {
        super(properties);
    }

    @Override
    public CommonStorage<FluidResource> getFluids(ItemStack stack, ItemContext context) {
        return new SimpleFluidStorage(context, ModDataManagers.FLUID_CONTENTS.componentType(), 1, FluidAmounts.toPlatformAmount(CAPACITY_MB))
            .filter(0, f -> f.is(ModFluidTags.FUEL));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return FluidUtils.hasFluid(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13.0 * FluidUtils.getTank(stack).amount() / FluidAmounts.toPlatformAmount(CAPACITY_MB));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xF2B33D;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var tank = FluidUtils.getTank(stack);
        long mb = FluidAmounts.toMillibuckets(tank.amount());
        Component fluid = tank.resource().isBlank() ? Component.translatable("message.starbound_frontier.depot.empty")
            : tank.resource().getType().defaultFluidState().createLegacyBlock().getBlock().getName();
        tooltip.add(Component.translatable("tooltip.starbound_frontier.canister", String.format("%,d", mb), String.format("%,d", CAPACITY_MB), fluid)
            .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.starbound_frontier.canister.use").withStyle(ChatFormatting.GRAY));
    }
}
