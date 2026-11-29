package com.starboundfrontier.block;

import com.starboundfrontier.registry.SBBlockEntities;
import com.starboundfrontier.travel.FuelDepotRegistry;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.registry.ModDataManagers;
import earth.terrarium.adastra.common.tags.ModFluidTags;
import earth.terrarium.common_storage_lib.fluid.impl.SimpleFluidStorage;
import earth.terrarium.common_storage_lib.fluid.util.FluidProvider;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import earth.terrarium.common_storage_lib.storage.impl.AutoUpdatingCommonStorage;
import earth.terrarium.common_storage_lib.storage.util.TransferUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Fuel Depot: a 64-bucket rocket-fuel tank that automatically refuels any grounded rocket within range.
 * <p>
 * Accepts any fluid in Ad Astra's {@code #ad_astra:fuel} tag (standard and cryo fuel), one fluid at a time. Fluid is
 * exposed through Common Storage Lib, so Ad Astra fluid pipes, the Fuel Refinery, Cryo Freezer and any Fabric Transfer
 * API pipe can fill or drain it. A redstone signal pauses automatic refuelling (use it as pure storage).
 * <p>
 * Performance: all work happens on one tick in ten, staggered by position. No work is done while unloaded; the
 * last known stock is kept in {@link FuelDepotRegistry} for navigation.
 */
public class FuelDepotBlockEntity extends BlockEntity implements AttachmentBacked, FluidProvider.BlockEntity {

    private boolean stale;

    public static final long CAPACITY_MB = 64_000;
    /** Transfer per operating cycle (every 10 ticks): 1,000 mB = 100 mB/tick, 2 buckets per second. */
    public static final long TRANSFER_PER_CYCLE_MB = 1_000;
    public static final double REFUEL_RANGE = 4.5;
    private static final int CYCLE = 10;
    private static final int REPORT_INTERVAL = 100;

    private final SimpleFluidStorage tank = new SimpleFluidStorage(this, ModDataManagers.FLUID_CONTENTS, 1,
        FluidAmounts.toPlatformAmount(CAPACITY_MB)).filter(0, f -> f.is(ModFluidTags.FUEL));

    /** Self-committing view for direct access from code (pipes get theirs from CSL's lookup). */
    private final CommonStorage<FluidResource> committing = new AutoUpdatingCommonStorage<>(tank);

    private long lastAmount = -1;
    /** Fuel delivered to rockets since placement (for status display / tests). */
    private long deliveredMb;
    @Nullable private String lastRocketName;

    public FuelDepotBlockEntity(BlockPos pos, BlockState state) {
        super(SBBlockEntities.FUEL_DEPOT, pos, state);
    }

    @Override
    public CommonStorage<FluidResource> getFluids(@Nullable Direction direction) {
        resync();
        return tank;
    }

    public CommonStorage<FluidResource> tank() {
        resync();
        return committing;
    }

    public long fuelMb() {
        resync();
        return FluidAmounts.toMillibuckets(tank.getAmount(0));
    }

    public FluidResource fuelResource() {
        resync();
        return tank.getResource(0);
    }

    public long deliveredMb() {
        return deliveredMb;
    }

    @Nullable
    public String lastRocketName() {
        return lastRocketName;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FuelDepotBlockEntity depot) {
        depot.resync();
        long phase = (level.getGameTime() + pos.asLong()) % CYCLE;
        if (phase == 0 && !level.hasNeighborSignal(pos)) depot.refuelNearbyRockets((ServerLevel) level);

        long amount = depot.tank.getAmount(0);
        if (amount != depot.lastAmount) {
            depot.lastAmount = amount;
            depot.setChanged();
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
        if ((level.getGameTime() + pos.asLong()) % REPORT_INTERVAL == 0) depot.report();
    }

    /** Moves fuel into every grounded rocket in range, sharing this cycle's transfer budget. */
    public void refuelNearbyRockets(ServerLevel level) {
        resync();
        if (tank.getAmount(0) <= 0) return;
        AABB area = new AABB(worldPosition).inflate(REFUEL_RANGE, 3, REFUEL_RANGE);
        List<Rocket> rockets = level.getEntitiesOfClass(Rocket.class, area,
            r -> r.isAlive() && !r.isLaunching() && !r.hasLaunched());
        long budget = FluidAmounts.toPlatformAmount(TRANSFER_PER_CYCLE_MB);
        for (Rocket rocket : rockets) {
            if (budget <= 0) break;
            FluidResource resource = tank.getResource(0);
            if (resource.isBlank()) break;
            CommonStorage<FluidResource> target = rocket.fluidContainer();
            long moved = TransferUtil.move(tank, target, resource, budget, false);
            if (moved > 0) {
                budget -= moved;
                deliveredMb += FluidAmounts.toMillibuckets(moved);
                lastRocketName = rocket.hasCustomName() ? rocket.getCustomName().getString() : rocket.getName().getString();
            }
        }
    }

    public void report() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        FluidResource resource = tank.getResource(0);
        FuelDepotRegistry.get(serverLevel.getServer()).report(serverLevel, worldPosition, fuelMb(),
            BuiltInRegistries.FLUID.getKey(resource.getType()));
    }

    public int comparatorSignal() {
        resync();
        long amount = tank.getAmount(0);
        if (amount <= 0) return 0;
        return 1 + (int) (14 * amount / FluidAmounts.toPlatformAmount(CAPACITY_MB));
    }

    /** Contents travel with the block item when broken (see the loot table's copy_components). */
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        resync();
        builder.set(ModDataManagers.FLUID_CONTENTS.componentType(), tank.createSnapshot());
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        earth.terrarium.common_storage_lib.fluid.util.FluidStorageData stored = input.get(ModDataManagers.FLUID_CONTENTS.componentType());
        if (stored != null) {
            tank.readSnapshot(stored);
            tank.update();
        }
    }

    @Override
    public void sbf$afterLoad() {
        stale = true;
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stale = true;
    }

    /** Re-reads Ad Astra's attachment once after loading (Fabric restores it at the end of loading). */
    private void resync() {
        if (stale) {
            stale = false;
            tank.readSnapshot(ModDataManagers.FLUID_CONTENTS.get(this));
        }
    }
}
