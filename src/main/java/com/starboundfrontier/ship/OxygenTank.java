package com.starboundfrontier.ship;

import earth.terrarium.adastra.common.registry.ModFluids;
import earth.terrarium.adastra.common.tags.ModFluidTags;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import earth.terrarium.common_storage_lib.storage.base.StorageSlot;
import earth.terrarium.common_storage_lib.storage.base.UpdateManager;

/** Fluid view of a crewed spacecraft's oxygen reserve (accepts any {@code #ad_astra:oxygen}); capacity from life support. */
public final class OxygenTank implements CommonStorage<FluidResource>, StorageSlot<FluidResource>, UpdateManager<Long> {

    private final SpacecraftRecord record;

    public OxygenTank(SpacecraftRecord record) {
        this.record = record;
    }

    @Override public int size() { return 1; }
    @Override public StorageSlot<FluidResource> get(int index) { return this; }
    @Override public long getLimit(FluidResource resource) { return FluidAmounts.toPlatformAmount(record.stats().oxygenCapacity()); }
    @Override public boolean isResourceValid(FluidResource resource) { return resource.is(ModFluidTags.OXYGEN); }
    @Override public FluidResource getResource() { return record.oxygenMb() > 0 ? FluidResource.of(ModFluids.OXYGEN.get()) : FluidResource.BLANK; }
    @Override public long getAmount() { return FluidAmounts.toPlatformAmount(record.oxygenMb()); }

    @Override
    public long insert(FluidResource resource, long amount, boolean simulate) {
        if (!isResourceValid(resource)) return 0;
        long room = record.stats().oxygenCapacity() - record.oxygenMb();
        long mb = Math.min(FluidAmounts.toMillibuckets(amount), room);
        if (mb <= 0) return 0;
        if (!simulate) record.setOxygen(record.oxygenMb() + mb);
        return FluidAmounts.toPlatformAmount(mb);
    }

    @Override
    public long extract(FluidResource resource, long amount, boolean simulate) {
        return 0; // oxygen is only consumed by life support
    }

    @Override public Long createSnapshot() { return record.oxygenMb(); }
    @Override public void readSnapshot(Long snapshot) { record.setOxygen(snapshot); }
    @Override public void update() { record.markDirty(); }
}
