package com.starboundfrontier.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.starboundfrontier.registry.SBDataComponents;
import com.starboundfrontier.spacecraft.SpacecraftHolder;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.items.vehicles.RocketItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * When a rocket item is placed on a launch pad, transfer its loadout and name onto the new entity <em>before</em>
 * Ad Astra moves the item's fuel into the rocket, so a large tank is never truncated to the stock capacity.
 */
@Mixin(value = RocketItem.class, remap = false)
public abstract class RocketItemMixin {

    @WrapOperation(method = "useOn",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true),
        remap = true)
    private boolean sbf$applyLoadout(Level level, Entity entity, Operation<Boolean> original, @Local ItemStack stack) {
        if (entity instanceof Rocket rocket) {
            SpacecraftLoadout loadout = stack.getOrDefault(SBDataComponents.LOADOUT, SpacecraftLoadout.EMPTY);
            SpacecraftHolder.of(rocket).sbf$setLoadout(loadout);
            var name = stack.get(DataComponents.CUSTOM_NAME);
            if (name != null) rocket.setCustomName(name);
        }
        return original.call(level, entity);
    }
}
