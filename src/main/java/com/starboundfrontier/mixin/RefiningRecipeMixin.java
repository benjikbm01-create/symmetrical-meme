package com.starboundfrontier.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.starboundfrontier.util.FluidUnits;
import earth.terrarium.adastra.common.recipes.machines.RefiningRecipe;
import earth.terrarium.common_storage_lib.resources.ResourceStack;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.ingredient.SizedFluidIngredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Corrects the Fuel Refinery's Fabric fluid units at the recipe accessors every caller uses (see {@link FluidUnits}). */
@Mixin(value = RefiningRecipe.class, remap = false)
public abstract class RefiningRecipeMixin {

    @ModifyReturnValue(method = "input", at = @At("RETURN"), remap = false)
    private SizedFluidIngredient sbf$scaleInput(SizedFluidIngredient input) {
        long fixed = FluidUnits.legacyMillibuckets(input.getAmount());
        return fixed == input.getAmount() ? input : new SizedFluidIngredient(input.ingredient(), fixed);
    }

    @ModifyReturnValue(method = "result", at = @At("RETURN"), remap = false)
    private ResourceStack<FluidResource> sbf$scaleResult(ResourceStack<FluidResource> result) {
        long fixed = FluidUnits.legacyMillibuckets(result.amount());
        return fixed == result.amount() ? result : result.withCount(fixed);
    }
}
