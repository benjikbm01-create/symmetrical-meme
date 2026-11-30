package com.starboundfrontier.dock;

import com.starboundfrontier.block.AttachmentBacked;
import com.starboundfrontier.registry.SBBlockEntities;
import com.starboundfrontier.ship.SpacecraftRecord;
import com.starboundfrontier.ship.SpacecraftRegistry;
import earth.terrarium.adastra.common.registry.ModDataManagers;
import earth.terrarium.adastra.common.tags.ModFluidTags;
import earth.terrarium.common_storage_lib.energy.EnergyProvider;
import earth.terrarium.common_storage_lib.energy.impl.SimpleValueStorage;
import earth.terrarium.common_storage_lib.fluid.impl.SimpleFluidStorage;
import earth.terrarium.common_storage_lib.fluid.util.FluidProvider;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import earth.terrarium.common_storage_lib.storage.base.UpdateManager;
import earth.terrarium.common_storage_lib.storage.base.ValueStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Docking Clamp service: once a second (only while loaded) it charges the docked spacecraft's battery from its own
 * energy buffer and tops up its oxygen from its oxygen tank. Both are filled by ordinary Ad Astra cables and pipes.
 */
public class DockingClampBlockEntity extends BlockEntity implements AttachmentBacked, EnergyProvider.BlockEntity, FluidProvider.BlockEntity {

    public static final long ENERGY_CAPACITY = 60_000;
    public static final long OXYGEN_CAPACITY_MB = 16_000;
    public static final long CHARGE_PER_SECOND = 600;
    public static final long OXYGEN_PER_SECOND_MB = 100;

    private final SimpleValueStorage energy = new SimpleValueStorage(this, ModDataManagers.VALUE_CONTENT, ENERGY_CAPACITY);
    private final SimpleFluidStorage oxygen = new SimpleFluidStorage(this, ModDataManagers.FLUID_CONTENTS, 1,
        FluidAmounts.toPlatformAmount(OXYGEN_CAPACITY_MB)).filter(0, f -> f.is(ModFluidTags.OXYGEN));
    private final ValueStorage energyInput = new InputOnly();
    private boolean stale;
    @Nullable private UUID owner;
    private String dockName = "";

    public DockingClampBlockEntity(BlockPos pos, BlockState state) {
        super(SBBlockEntities.DOCKING_CLAMP, pos, state);
    }

    public void setOwner(UUID owner, String name) {
        this.owner = owner;
        this.dockName = name;
        setChanged();
    }

    @Nullable public UUID owner() { return owner; }
    public String dockName() { return dockName; }

    private void resync() {
        if (stale) {
            stale = false;
            energy.readSnapshot(ModDataManagers.VALUE_CONTENT.get(this));
            oxygen.readSnapshot(ModDataManagers.FLUID_CONTENTS.get(this));
        }
    }

    public long energyStored() { resync(); return energy.getStoredAmount(); }
    public long oxygenMb() { resync(); return FluidAmounts.toMillibuckets(oxygen.getAmount(0)); }

    @Override
    public ValueStorage getEnergy(@Nullable Direction direction) {
        resync();
        return energyInput;
    }

    @Override
    public CommonStorage<FluidResource> getFluids(@Nullable Direction direction) {
        resync();
        return oxygen;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DockingClampBlockEntity clamp) {
        if ((level.getGameTime() + pos.asLong()) % 20 != 0) return;
        clamp.resync();
        DockRegistry.Dock dock = DockRegistry.get(level.getServer()).get(GlobalPos.of(level.dimension(), pos));
        if (dock == null || dock.occupant() == null) return;
        SpacecraftRecord ship = SpacecraftRegistry.get(level.getServer()).get(dock.occupant());
        if (ship == null || !ship.serviceable()) return;
        long cap = ship.stats().batteryCapacity();
        long charge = Math.min(Math.min(CHARGE_PER_SECOND, cap - ship.energy()), clamp.energy.getStoredAmount());
        if (charge > 0) {
            clamp.energy.extract(charge, false);
            clamp.energy.update();
            ship.setEnergy(ship.energy() + charge);
        }
        long o2cap = ship.stats().oxygenCapacity();
        long o2 = Math.min(Math.min(OXYGEN_PER_SECOND_MB, o2cap - ship.oxygenMb()), clamp.oxygenMb());
        if (o2 > 0) {
            clamp.oxygen.extract(clamp.oxygen.getResource(0), FluidAmounts.toPlatformAmount(o2), false);
            clamp.oxygen.update();
            ship.setOxygen(ship.oxygenMb() + o2);
        }
        if (charge > 0 || o2 > 0) clamp.setChanged();
    }

    // Breaking the clamp keeps its stored energy and oxygen on the item (like the Fuel Depot and Shipyard Console).
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        resync();
        builder.set(ModDataManagers.VALUE_CONTENT.componentType(), energy.createSnapshot());
        builder.set(ModDataManagers.FLUID_CONTENTS.componentType(), oxygen.createSnapshot());
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        Long storedEnergy = input.get(ModDataManagers.VALUE_CONTENT.componentType());
        if (storedEnergy != null) {
            energy.readSnapshot(storedEnergy);
            energy.update();
        }
        earth.terrarium.common_storage_lib.fluid.util.FluidStorageData storedOxygen = input.get(ModDataManagers.FLUID_CONTENTS.componentType());
        if (storedOxygen != null) {
            oxygen.readSnapshot(storedOxygen);
            oxygen.update();
        }
    }

    @Override
    public void sbf$afterLoad() {
        stale = true;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stale = true;
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        dockName = tag.getString("DockName");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("DockName", dockName);
    }

    private final class InputOnly implements ValueStorage, UpdateManager<Long> {
        @Override public long getStoredAmount() { return energy.getStoredAmount(); }
        @Override public long getCapacity() { return energy.getCapacity(); }
        @Override public boolean allowsInsertion() { return true; }
        @Override public boolean allowsExtraction() { return false; }
        @Override public long insert(long amount, boolean simulate) {
            long inserted = energy.insert(amount, simulate);
            if (!simulate && inserted > 0) { energy.update(); setChanged(); }
            return inserted;
        }
        @Override public long extract(long amount, boolean simulate) { return 0; }
        @Override public Long createSnapshot() { return energy.createSnapshot(); }
        @Override public void readSnapshot(Long snapshot) { energy.readSnapshot(snapshot); energy.update(); }
        @Override public void update() { energy.update(); }
    }
}
