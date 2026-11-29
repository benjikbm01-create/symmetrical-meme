package com.starboundfrontier.block;

import com.starboundfrontier.menu.ShipyardMenu;
import com.starboundfrontier.registry.SBBlockEntities;
import com.starboundfrontier.spacecraft.ShipyardRules;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.planets.AdAstraData;
import earth.terrarium.adastra.common.registry.ModDataManagers;
import earth.terrarium.common_storage_lib.energy.EnergyProvider;
import earth.terrarium.common_storage_lib.energy.impl.SimpleValueStorage;
import earth.terrarium.common_storage_lib.storage.base.ValueStorage;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Shipyard Console: services the spacecraft standing on a nearby launch pad.
 * <p>
 * Planetside it can fit ground-class components. In an orbital dimension (zero-gravity assembly) it can also fit and
 * remove orbital-class components &mdash; the reason to build and power an orbital shipyard. Every operation draws
 * energy from the console's buffer, supplied by Ad Astra cables, solar panels or generators.
 */
public class ShipyardConsoleBlockEntity extends BlockEntity implements AttachmentBacked, EnergyProvider.BlockEntity,
    ExtendedScreenHandlerFactory<ShipyardMenu.OpenData> {

    private boolean stale;

    public static final double SERVICE_RANGE = 6.0;

    private final SimpleValueStorage energy = new SimpleValueStorage(this, ModDataManagers.VALUE_CONTENT,
        ShipyardRules.CONSOLE_ENERGY_CAPACITY);

    /** External view: accepts energy, never gives it back (so cables cannot drain the console). */
    private final ValueStorage inputOnly = new InputOnly();
    private final ValueStorage committingEnergy = new earth.terrarium.common_storage_lib.energy.impl.AutoUpdatingValueStorage(energy);

    private final class InputOnly implements ValueStorage, earth.terrarium.common_storage_lib.storage.base.UpdateManager<Long> {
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

    @Nullable private Rocket pendingRocket;

    public ShipyardConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(SBBlockEntities.SHIPYARD_CONSOLE, pos, state);
    }

    @Override
    public ValueStorage getEnergy(@Nullable Direction direction) {
        resync();
        return inputOnly;
    }

    /** Self-committing view of the energy buffer for internal use (charges for refits persist immediately). */
    public ValueStorage energy() {
        resync();
        return committingEnergy;
    }

    public boolean inOrbit() {
        return level != null && AdAstraData.isSpace(level.dimension());
    }

    /** Nearest grounded, unoccupied rocket within service range. */
    @Nullable
    public Rocket findRocket() {
        if (level == null) return null;
        return level.getEntitiesOfClass(Rocket.class, new AABB(worldPosition).inflate(SERVICE_RANGE),
                r -> r.isAlive() && !r.isLaunching() && !r.hasLaunched() && !r.isVehicle())
            .stream()
            .min(Comparator.comparingDouble(r -> r.distanceToSqr(worldPosition.getCenter())))
            .orElse(null);
    }

    public void prepareOpen(Rocket rocket) {
        this.pendingRocket = rocket;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.starbound_frontier.shipyard_console");
    }

    @Override
    public ShipyardMenu.OpenData getScreenOpeningData(ServerPlayer player) {
        Rocket rocket = pendingRocket;
        return new ShipyardMenu.OpenData(worldPosition, rocket == null ? -1 : rocket.getId(),
            rocket == null ? 1 : rocket.tier(), inOrbit());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        Rocket rocket = pendingRocket;
        if (rocket == null) return null;
        return ShipyardMenu.server(id, inventory, this, rocket);
    }

    /** Contents travel with the block item when broken (see the loot table's copy_components). */
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        resync();
        builder.set(ModDataManagers.VALUE_CONTENT.componentType(), energy.createSnapshot());
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        Long stored = input.get(ModDataManagers.VALUE_CONTENT.componentType());
        if (stored != null) {
            energy.readSnapshot(stored);
            energy.update();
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
            energy.readSnapshot(ModDataManagers.VALUE_CONTENT.get(this));
        }
    }
}
