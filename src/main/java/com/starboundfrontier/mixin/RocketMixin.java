package com.starboundfrontier.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.starboundfrontier.registry.SBDataComponents;
import com.starboundfrontier.spacecraft.CapacityLimitedFluidStorage;
import com.starboundfrontier.spacecraft.SpacecraftHolder;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.travel.FlightController;
import com.starboundfrontier.travel.FlightPlan;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.entities.vehicles.Vehicle;
import earth.terrarium.adastra.common.registry.ModDataManagers;
import earth.terrarium.common_storage_lib.fluid.impl.SimpleFluidStorage;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Turns Ad Astra's rocket into a Starbound Frontier spacecraft:
 * <ul>
 *     <li>adds a persistent, client-synchronised component loadout and a persistent flight plan;</li>
 *     <li>replaces the fixed 3-bucket tank with a component-derived capacity;</li>
 *     <li>replaces the flat launch cost with the flight plan's delta-v based cost;</li>
 *     <li>replaces the "pick any planet" menu with the planned journey's travel state (survival players).</li>
 * </ul>
 */
@Mixin(value = Rocket.class, remap = false)
public abstract class RocketMixin extends Vehicle implements SpacecraftHolder {

    /** Physical tank size; the usable capacity is enforced by {@link CapacityLimitedFluidStorage}. */
    @Unique
    private static final long SBF_PHYSICAL_TANK_MB = 64_000;

    @Unique
    private static final EntityDataAccessor<CompoundTag> SBF_LOADOUT =
        SynchedEntityData.defineId(Rocket.class, EntityDataSerializers.COMPOUND_TAG);

    @Shadow(remap = false) @Final private Rocket.RocketProperties properties;

    @Shadow(remap = false) public abstract int tier();

    @Shadow(remap = false) public abstract boolean isLaunching();

    @Shadow(remap = false) public abstract boolean hasLaunched();

    @Unique @Nullable private FlightPlan sbf$plan;
    @Unique private int sbf$transitTicks = -1;
    @Unique @Nullable private SpacecraftLoadout sbf$cachedLoadout;
    @Unique @Nullable private CompoundTag sbf$cachedLoadoutTag;
    @Unique @Nullable private CapacityLimitedFluidStorage sbf$view;
    @Unique @Nullable private SimpleFluidStorage sbf$tank;
    /** Set when loaded from NBT; the tank re-reads Ad Astra's attachment on first access (after Fabric restored it). */
    @Unique private boolean sbf$stale;
    @Unique private long sbf$lastWarning;

    protected RocketMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    // ---------------------------------------------------------------- state

    @Override
    public SpacecraftLoadout sbf$getLoadout() {
        CompoundTag tag = this.entityData.get(SBF_LOADOUT);
        if (tag != sbf$cachedLoadoutTag) {
            sbf$cachedLoadoutTag = tag;
            sbf$cachedLoadout = SpacecraftLoadout.fromTag(tag);
        }
        return sbf$cachedLoadout;
    }

    @Override
    public void sbf$setLoadout(SpacecraftLoadout loadout) {
        this.entityData.set(SBF_LOADOUT, loadout.toTag());
    }

    @Override
    public @Nullable FlightPlan sbf$getFlightPlan() {
        return sbf$plan;
    }

    @Override
    public void sbf$setFlightPlan(@Nullable FlightPlan plan) {
        this.sbf$plan = plan;
    }

    @Override
    public int sbf$getTransitTicks() {
        return sbf$transitTicks;
    }

    @Override
    public void sbf$setTransitTicks(int ticks) {
        this.sbf$transitTicks = ticks;
    }

    @Override
    public long sbf$getFuelCapacity() {
        return SpacecraftStats.compute(tier(), sbf$getLoadout(), 0).fuelCapacity();
    }

    // ---------------------------------------------------------------- tank

    @Inject(method = "getFluids", at = @At("HEAD"), cancellable = true, remap = false)
    private void sbf$limitedTank(Direction direction, CallbackInfoReturnable<CommonStorage<FluidResource>> cir) {
        cir.setReturnValue(sbf$tankView());
    }

    /**
     * Ad Astra's own tank is created with a fixed 3,000 mB limit. Instead of patching its constructor, a second
     * storage with a large physical limit is bound to the <em>same</em> Ad Astra data attachment, and every access
     * goes through a view capped at the component-derived capacity. Ad Astra only touches its original instance when
     * loading NBT, after which this one is re-synchronised (see {@link #sbf$afterLoad}).
     */
    @Unique
    private CapacityLimitedFluidStorage sbf$tankView() {
        if (sbf$view == null) {
            sbf$tank = new SimpleFluidStorage(this, ModDataManagers.FLUID_CONTENTS, 1, FluidAmounts.toPlatformAmount(SBF_PHYSICAL_TANK_MB))
                .filter(0, f -> f.is(properties.fuel()));
            sbf$view = new CapacityLimitedFluidStorage(sbf$tank, () -> FluidAmounts.toPlatformAmount(sbf$getFuelCapacity()));
        }
        if (sbf$stale) {
            sbf$stale = false;
            sbf$tank.readSnapshot(ModDataManagers.FLUID_CONTENTS.get(this));
        }
        return sbf$view;
    }

    // ---------------------------------------------------------------- persistence

    @Inject(method = "defineSynchedData", at = @At("TAIL"), remap = true)
    private void sbf$defineData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(SBF_LOADOUT, new CompoundTag());
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"), remap = true)
    private void sbf$save(CompoundTag tag, CallbackInfo ci) {
        CompoundTag data = new CompoundTag();
        data.put("Loadout", sbf$getLoadout().toTag());
        if (sbf$plan != null) data.put("FlightPlan", sbf$plan.toTag());
        data.putInt("TransitTicks", sbf$transitTicks);
        tag.put("StarboundFrontier", data);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"), remap = true)
    private void sbf$load(CompoundTag tag, CallbackInfo ci) {
        CompoundTag data = tag.getCompound("StarboundFrontier");
        sbf$setLoadout(SpacecraftLoadout.fromTag(data.getCompound("Loadout")));
        sbf$plan = data.contains("FlightPlan") ? FlightPlan.fromTag(data.getCompound("FlightPlan")).orElse(null) : null;
        sbf$transitTicks = data.contains("TransitTicks") ? data.getInt("TransitTicks") : -1;
        sbf$stale = true;
    }

    @Override
    public void sbf$afterLoad() {
        // Fabric restores data attachments at the end of load(); the order relative to other callbacks is not
        // guaranteed, so only mark the tank stale and re-read it on first access.
        sbf$stale = true;
    }

    /** The rocket item produced on landing / breaking carries the loadout and the ship's name. */
    @ModifyExpressionValue(method = "getDropStack",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;getDefaultInstance()Lnet/minecraft/world/item/ItemStack;", remap = true),
        remap = false)
    private ItemStack sbf$decorateDrop(ItemStack stack) {
        SpacecraftLoadout loadout = sbf$getLoadout();
        if (!loadout.isEmpty()) stack.set(SBDataComponents.LOADOUT, loadout);
        if (hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        return stack;
    }

    // ---------------------------------------------------------------- launch

    @Inject(method = "canLaunch", at = @At("HEAD"), cancellable = true, remap = false)
    private void sbf$requirePlan(CallbackInfoReturnable<Boolean> cir) {
        if (level().isClientSide() || isLaunching() || hasLaunched()) return;
        if (!passengerHasSpaceDown()) return;
        Player player = getControllingPassenger() instanceof Player p ? p : null;
        if (sbf$plan == null && FlightController.requiresFlightPlan(player)) {
            if (player != null && level().getGameTime() - sbf$lastWarning > 40) {
                sbf$lastWarning = level().getGameTime();
                player.displayClientMessage(Component.translatable("message.starbound_frontier.no_course")
                    .withStyle(ChatFormatting.GOLD), true);
            }
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "consumeFuel", at = @At("HEAD"), cancellable = true, remap = false)
    private void sbf$consumePlannedFuel(boolean simulate, CallbackInfoReturnable<Boolean> cir) {
        if (level().isClientSide()) return;
        if (sbf$plan != null) {
            cir.setReturnValue(FlightController.consumeFuelForPlan((Rocket) (Object) this, sbf$plan, simulate));
            return;
        }
        Player player = getControllingPassenger() instanceof Player p ? p : null;
        if (FlightController.requiresFlightPlan(player)) cir.setReturnValue(false);
        // Creative pilots without a plan fall through to Ad Astra's original flat cost.
    }

    @Inject(method = "openPlanetsScreen", at = @At("HEAD"), cancellable = true, remap = false)
    private void sbf$travel(ServerPlayer player, CallbackInfo ci) {
        if (FlightController.tickAboveAtmosphere((Rocket) (Object) this, player)) ci.cancel();
    }
}
