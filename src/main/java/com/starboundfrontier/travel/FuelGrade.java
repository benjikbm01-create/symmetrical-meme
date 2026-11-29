package com.starboundfrontier.travel;

import earth.terrarium.adastra.common.registry.ModFluids;
import earth.terrarium.adastra.common.tags.ModFluidTags;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Energy density of each rocket fuel relative to Ad Astra's standard {@code ad_astra:fuel}.
 * <p>
 * Ad Astra's own "efficient fuel" (cryo fuel) launches for a third of the cost. Starbound Frontier keeps cryo fuel
 * clearly better but not overwhelmingly so (x1.6), so fuel quantity still matters at every tier.
 */
public final class FuelGrade {

    public static final double STANDARD = 1.0;
    public static final double CRYOGENIC = 1.6;
    /** Foreign fuels accepted by Ad Astra's {@code #ad_astra:fuel} tag (diesel, biodiesel...). */
    public static final double FOREIGN = 0.85;

    private FuelGrade() {}

    public static double density(FluidResource resource) {
        if (resource == null || resource.isBlank()) return STANDARD;
        if (resource.is(ModFluidTags.EFFICIENT_FUEL)) return CRYOGENIC;
        if (resource.isOf(ModFluids.FUEL.get())) return STANDARD;
        return FOREIGN;
    }

    public static double density(Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) return STANDARD;
        return density(FluidResource.of(fluid));
    }
}
