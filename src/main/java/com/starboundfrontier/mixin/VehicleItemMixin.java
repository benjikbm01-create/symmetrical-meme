package com.starboundfrontier.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.starboundfrontier.registry.SBDataComponents;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.items.vehicles.RocketItem;
import earth.terrarium.adastra.common.items.vehicles.VehicleItem;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The rocket item's own fuel tank uses the spacecraft's real capacity (hull + installed tanks). */
@Mixin(value = VehicleItem.class, remap = false)
public abstract class VehicleItemMixin {

    @ModifyArg(method = "getFluids",
        at = @At(value = "INVOKE", target = "Learth/terrarium/common_storage_lib/fluid/impl/SimpleFluidStorage;<init>(Learth/terrarium/common_storage_lib/context/ItemContext;Lnet/minecraft/core/component/DataComponentType;IJ)V", remap = false),
        index = 3)
    private long sbf$rocketItemCapacity(long original, @Local(argsOnly = true) ItemStack stack) {
        if (!((Object) this instanceof RocketItem rocketItem)) return original;
        int tier = sbf$tierOf(rocketItem.type());
        SpacecraftLoadout loadout = stack.getOrDefault(SBDataComponents.LOADOUT, SpacecraftLoadout.EMPTY);
        return FluidAmounts.toPlatformAmount(SpacecraftStats.compute(tier, loadout, 0).fuelCapacity());
    }

    private static int sbf$tierOf(EntityType<?> type) {
        var props = Rocket.ROCKET_TO_PROPERTIES.get(type);
        return props == null ? 1 : props.tier();
    }
}
