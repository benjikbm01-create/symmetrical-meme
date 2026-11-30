package com.starboundfrontier.util;

import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;

/** Fluid unit helpers. */
public final class FluidUnits {

    private FluidUnits() {}

    /**
     * Ad Astra 1.16.26 stores the fluid amounts of its refining and cryo-freezing recipes as raw platform units, which on
     * Fabric are droplets (1 mB = 81): its Fuel Refinery made 5 droplets of fuel per tick (~15 min per bucket, measured
     * by the {@code probeRefineryThroughput} GameTest) and an ice shard froze into 0.3 mB of cryo fuel. Amounts below one
     * millibucket's worth of platform units are therefore read as millibuckets. Idempotent: an amount already in
     * platform units (>= 1 mB) is left alone, so a corrected data pack or a future Ad Astra fix cannot double-scale it.
     */
    public static long legacyMillibuckets(long amount) {
        long perMb = FluidAmounts.toPlatformAmount(1);
        return amount > 0 && amount < perMb ? amount * perMb : amount;
    }
}
