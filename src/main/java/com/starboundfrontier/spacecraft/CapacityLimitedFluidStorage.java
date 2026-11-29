package com.starboundfrontier.spacecraft;

import earth.terrarium.common_storage_lib.fluid.impl.SimpleFluidStorage;
import earth.terrarium.common_storage_lib.fluid.util.FluidStorageData;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import earth.terrarium.common_storage_lib.storage.base.StorageSlot;
import earth.terrarium.common_storage_lib.storage.base.UpdateManager;

import java.util.function.LongSupplier;

/**
 * View over Ad Astra's rocket tank that enforces the spacecraft's component-derived capacity.
 * <p>
 * Ad Astra creates the rocket tank with a fixed limit. Starbound Frontier gives the underlying tank a generous
 * physical limit and routes every access (Ad Astra's own fuel slots, the fuel loader, pipes, Fabric transfer, depots)
 * through this view, which caps insertion at the current capacity. Every real change is committed with
 * {@code update()} so Common Storage Lib writes it to the entity's data attachment (and therefore to disk). Snapshot/update calls are delegated so Fabric
 * transfer transactions still roll back correctly (no duplication on aborted transfers).
 */
public final class CapacityLimitedFluidStorage implements CommonStorage<FluidResource>, UpdateManager<FluidStorageData> {

    private final SimpleFluidStorage delegate;
    private final LongSupplier capacity;
    private final Slot slot = new Slot();

    public CapacityLimitedFluidStorage(SimpleFluidStorage delegate, LongSupplier capacityPlatformUnits) {
        this.delegate = delegate;
        this.capacity = capacityPlatformUnits;
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public StorageSlot<FluidResource> get(int index) {
        return slot;
    }

    @Override
    public long insert(FluidResource resource, long amount, boolean simulate) {
        long room = Math.max(0, capacity.getAsLong() - delegate.getAmount(0));
        if (room <= 0) return 0;
        long inserted = delegate.insert(resource, Math.min(amount, room), simulate);
        if (!simulate && inserted > 0) delegate.update();
        return inserted;
    }

    @Override
    public long extract(FluidResource resource, long amount, boolean simulate) {
        long extracted = delegate.extract(resource, amount, simulate);
        if (!simulate && extracted > 0) delegate.update();
        return extracted;
    }

    @Override
    public FluidStorageData createSnapshot() {
        return delegate.createSnapshot();
    }

    @Override
    public void readSnapshot(FluidStorageData snapshot) {
        delegate.readSnapshot(snapshot);
        delegate.update();
    }

    @Override
    public void update() {
        delegate.update();
    }

    private final class Slot implements StorageSlot<FluidResource> {
        private StorageSlot<FluidResource> inner() {
            return delegate.get(0);
        }

        @Override
        public long getLimit(FluidResource resource) {
            return capacity.getAsLong();
        }

        @Override
        public boolean isResourceValid(FluidResource resource) {
            return inner().isResourceValid(resource);
        }

        @Override
        public FluidResource getResource() {
            return inner().getResource();
        }

        @Override
        public long getAmount() {
            return inner().getAmount();
        }

        @Override
        public long insert(FluidResource resource, long amount, boolean simulate) {
            return CapacityLimitedFluidStorage.this.insert(resource, amount, simulate);
        }

        @Override
        public long extract(FluidResource resource, long amount, boolean simulate) {
            return CapacityLimitedFluidStorage.this.extract(resource, amount, simulate);
        }
    }
}
