package com.starboundfrontier.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.starboundfrontier.util.FluidUnits;
import earth.terrarium.adastra.common.recipes.machines.CryoFreezingRecipe;
import earth.terrarium.common_storage_lib.resources.ResourceStack;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Corrects the Cryo Freezer's Fabric fluid units at the recipe accessor every caller uses (see {@link FluidUnits}). */
@Mixin(value = CryoFreezingRecipe.class, remap = false)
public abstract class CryoFreezingRecipeMixin {

    @ModifyReturnValue(method = "result", at = @At("RETURN"), remap = false)
    private ResourceStack<FluidResource> sbf$scaleResult(ResourceStack<FluidResource> result) {
        long fixed = FluidUnits.legacyMillibuckets(result.amount());
        return fixed == result.amount() ? result : result.withCount(fixed);
    }
}
