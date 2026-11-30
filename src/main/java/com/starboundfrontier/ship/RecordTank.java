package com.starboundfrontier.ship;

import earth.terrarium.adastra.common.tags.ModFluidTags;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import earth.terrarium.common_storage_lib.storage.base.StorageSlot;
import earth.terrarium.common_storage_lib.storage.base.UpdateManager;

/**
 * Common Storage Lib view of a crewed spacecraft's fuel tank, stored in its {@link SpacecraftRecord}. Depots, pipes,
 * buckets and Ad Astra fluid items work on it unchanged. Amounts cross the API in platform units and are stored in mB.
 * Snapshots make Fabric transfer rollbacks exact.
 */
public final class RecordTank implements CommonStorage<FluidResource>, StorageSlot<FluidResource>, UpdateManager<RecordTank.Snapshot> {

    public record Snapshot(FluidResource resource, long mb) {}

    private final SpacecraftRecord record;

    public RecordTank(SpacecraftRecord record) {
        this.record = record;
    }

    @Override public int size() { return 1; }
    @Override public StorageSlot<FluidResource> get(int index) { return this; }

    @Override
    public long getLimit(FluidResource resource) {
        return FluidAmounts.toPlatformAmount(record.fuelCapacity());
    }

    @Override
    public boolean isResourceValid(FluidResource resource) {
        return resource.is(ModFluidTags.FUEL);
    }

    @Override public FluidResource getResource() { return record.fuelMb() > 0 ? record.fuel() : FluidResource.BLANK; }
    @Override public long getAmount() { return FluidAmounts.toPlatformAmount(record.fuelMb()); }

    @Override
    public long insert(FluidResource resource, long amount, boolean simulate) {
        if (resource.isBlank() || !isResourceValid(resource)) return 0;
        if (record.fuelMb() > 0 && !record.fuel().equals(resource)) return 0;
        long roomMb = record.fuelCapacity() - record.fuelMb();
        long mb = Math.min(FluidAmounts.toMillibuckets(amount), roomMb);
        if (mb <= 0) return 0;
        if (!simulate) record.setFuel(resource, record.fuelMb() + mb);
        return FluidAmounts.toPlatformAmount(mb);
    }

    @Override
    public long extract(FluidResource resource, long amount, boolean simulate) {
        if (record.fuelMb() <= 0 || !record.fuel().equals(resource)) return 0;
        long mb = Math.min(FluidAmounts.toMillibuckets(amount), record.fuelMb());
        if (mb <= 0) return 0;
        if (!simulate) record.setFuel(resource, record.fuelMb() - mb);
        return FluidAmounts.toPlatformAmount(mb);
    }

    @Override public Snapshot createSnapshot() { return new Snapshot(record.fuel(), record.fuelMb()); }
    @Override public void readSnapshot(Snapshot s) { record.setFuel(s.resource(), s.mb()); }
    @Override public void update() { record.markDirty(); }
}
