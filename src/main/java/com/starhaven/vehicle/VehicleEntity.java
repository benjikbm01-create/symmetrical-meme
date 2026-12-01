package com.starhaven.vehicle;

import com.starhaven.guide.Hints;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.CockpitVehicle;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * A planetary vehicle you sit inside: battery, cargo, upgrades, a sealed cab (air while the battery holds charge),
 * charging on a Vehicle Charging Pad, and the same cockpit standard as the spacecraft ({@link CockpitVehicle}).
 *
 * <p>Driving works like a vanilla boat: the driver's own client moves the vehicle from the ordinary movement keys and
 * the server accepts the movement (with the usual vehicle checks). Everything that matters for fairness — battery
 * drain, charging, cargo, upgrades — happens on the server. One entity, one authoritative copy: packing a vehicle into
 * a transport crate removes the entity and the crate carries its full state.
 */
public abstract class VehicleEntity extends Entity implements CockpitVehicle, HasCustomInventoryScreen, MenuProvider, com.starhaven.oxygen.OxygenReservoir {

    public static final int MAX_CARGO = 27;
    public static final int UPGRADE_SLOTS = 3;

    private static final EntityDataAccessor<Integer> ENERGY = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> UPGRADES = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LIGHTS = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CHARGING = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    /** Cab air (O₂ units): filled at a charging pad on an oxygen network or from a poured tank, never by itself. */
    private static final EntityDataAccessor<Integer> OXYGEN = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);

    protected final SimpleContainer cargo = new SimpleContainer(MAX_CARGO) {
        @Override
        public void setChanged() {
            super.setChanged();
        }
    };
    protected final SimpleContainer upgrades = new SimpleContainer(UPGRADE_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            refreshUpgrades();
        }
    };

    private Vec3 lastPos = Vec3.ZERO;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYRot;
    /** Driver input of the last client tick (client side only): for animation. */
    public float clientThrottle, clientSteer;
    protected float deltaYaw;

    protected VehicleEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    // ------------------------------------------------------------------ per-vehicle numbers

    public abstract int baseCapacity();

    public abstract int baseCargo();

    /** The vehicle's own screen kind (0 rover, 1 exosuit). */
    public abstract int kind();

    /** Seat surface (blocks) relative to the entity position: up, forward (generated with the model). */
    protected abstract double seatUp();

    protected abstract double seatForward();

    /** Client-side movement for the driver's input (only runs where the vehicle is controlled locally). */
    protected abstract void drive(VehicleControls.Input input);

    /** Energy drawn on the server this tick, given how far the vehicle moved (blocks). */
    protected abstract double energyUse(double moved, boolean occupied);

    // ------------------------------------------------------------------ data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ENERGY, 0);
        builder.define(UPGRADES, 0);
        builder.define(LIGHTS, true);
        builder.define(CHARGING, 0);
        builder.define(OXYGEN, 0);
    }

    /** Cab air capacity: rover 30 min, exosuit 20 min (server config). */
    public int baseOxygen() {
        return switch (kind()) {
            case 0 -> com.starhaven.config.StarhavenConfig.ROVER.get();
            case 2 -> com.starhaven.config.StarhavenConfig.SUBMARINE.get() * (has(VehicleUpgrade.SUB_OXYGEN_TANK) ? 3 : 2) / 2;
            default -> com.starhaven.config.StarhavenConfig.EXOSUIT.get();
        };
    }

    @Override
    public int oxygen() {
        return entityData.get(OXYGEN);
    }

    @Override
    public int oxygenCapacity() {
        return baseOxygen();
    }

    @Override
    public int takeOxygen(int amount) {
        int t = Math.max(0, Math.min(amount, oxygen()));
        if (t > 0) entityData.set(OXYGEN, oxygen() - t);
        return t;
    }

    @Override
    public int putOxygen(int amount) {
        int a = Math.max(0, Math.min(amount, oxygenCapacity() - oxygen()));
        if (a > 0) entityData.set(OXYGEN, oxygen() + a);
        return a;
    }

    public int energy() {
        return entityData.get(ENERGY);
    }

    public void setEnergy(int value) {
        entityData.set(ENERGY, Mth.clamp(value, 0, capacity()));
    }

    public int capacity() {
        boolean bigger = has(VehicleUpgrade.ROVER_BATTERY_CELL) || has(VehicleUpgrade.EXOSUIT_BATTERY) || has(VehicleUpgrade.SUB_BATTERY_CELL);
        return bigger ? baseCapacity() * 3 / 2 : baseCapacity();
    }

    public int cargoSlots() {
        return Math.min(MAX_CARGO, baseCargo() + (has(VehicleUpgrade.ROVER_CARGO_RACK) || has(VehicleUpgrade.STORAGE_PODS) || has(VehicleUpgrade.SUB_CARGO_POD) ? 9 : 0));
    }

    public boolean has(VehicleUpgrade u) {
        return (entityData.get(UPGRADES) & (1 << u.ordinal())) != 0;
    }

    public Set<VehicleUpgrade> installed() {
        Set<VehicleUpgrade> out = EnumSet.noneOf(VehicleUpgrade.class);
        for (VehicleUpgrade u : VehicleUpgrade.values()) if (has(u)) out.add(u);
        return out;
    }

    private void refreshUpgrades() {
        int mask = 0;
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            VehicleUpgrade u = VehicleUpgrade.of(upgrades.getItem(i));
            if (u != null) mask |= 1 << u.ordinal();
        }
        if (!level().isClientSide()) {
            entityData.set(UPGRADES, mask);
            if (energy() > capacity()) setEnergy(capacity());
        }
    }

    public boolean headlights() {
        return entityData.get(LIGHTS);
    }

    public void toggleHeadlights() {
        entityData.set(LIGHTS, !headlights());
    }

    /** True for a few ticks after a charging pad last delivered power. */
    public boolean charging() {
        return entityData.get(CHARGING) > 0;
    }

    public SimpleContainer cargo() {
        return cargo;
    }

    public SimpleContainer upgrades() {
        return upgrades;
    }

    /** Server: draws energy; returns false (and draws nothing) if there is not enough. */
    public boolean drain(int amount) {
        if (energy() < amount) return false;
        setEnergy(energy() - amount);
        return true;
    }

    /** Server: adds energy (a charging pad or a power cell); returns how much was accepted. */
    public int charge(int amount, boolean fromPad) {
        int add = Math.min(amount, capacity() - energy());
        if (add > 0) setEnergy(energy() + add);
        if (fromPad) entityData.set(CHARGING, 10);
        return add;
    }

    /** The cab holds air while the battery runs the fans and the reservoir has oxygen. */
    public boolean lifeSupport() {
        return energy() > 0 && oxygen() > 0;
    }

    @Nullable
    public Player driver() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (com.starhaven.survival.Oxygen.capacity(held) > 0 && !hasPassenger(player)) {
            int moved = com.starhaven.oxygen.OxygenTransfers.pour(held, this);
            if (moved > 0) com.starhaven.registry.ModSounds.play(level(), blockPosition(), com.starhaven.registry.ModSounds.OXYGEN_REFILL, 0.6f, 1.2f);
            player.displayClientMessage(Component.translatable(moved > 0 ? "message.starhaven.poured_vehicle" : "message.starhaven.poured_none",
                moved, String.format("%,d", oxygen()), String.format("%,d", oxygenCapacity())).withStyle(moved > 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (held.is(ModItems.PORTABLE_POWER_CELL)) {
            int added = charge(PowerCellItem.ENERGY, false);
            if (added > 0 && !player.getAbilities().instabuild) held.shrink(1);
            player.displayClientMessage(Component.translatable("message.starhaven.power_cell_used", added, energy(), capacity())
                .withStyle(added > 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (player.isSecondaryUseActive()) {
            player.openMenu(this);       // sneak-click from outside: the cargo
            return InteractionResult.CONSUME;
        }
        if (getPassengers().isEmpty()) {
            player.startRiding(this);
            if (player instanceof ServerPlayer sp) {
                Hints.show(sp, kind() == 0 ? "rover" : kind() == 2 ? "submersible" : "exosuit");
                boarded(sp);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    protected void boarded(ServerPlayer player) {}

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!level().isClientSide()) player.openMenu(this);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new VehicleMenu(id, inventory, this, Garage.near(player));
    }

    @Override
    public Component getDisplayName() {
        return hasCustomName() ? getCustomName() : getType().getDescription();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;     // vehicles cannot be destroyed (no lost cargo); pack them at a garage to move them
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof Player;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, net.minecraft.world.entity.EntityDimensions dimensions, float scale) {
        return new Vec3(0, seatUp(), seatForward()).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        // Turning the vehicle turns the driver with it (like a boat); the driver can still look around freely.
        passenger.setYRot(passenger.getYRot() + deltaYaw);
        passenger.setYHeadRot(passenger.getYHeadRot() + deltaYaw);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        float yaw = -getYRot() * Mth.DEG_TO_RAD;
        double side = getBbWidth() / 2 + 0.9;
        Vec3[] offsets = {new Vec3(side, 0, 0), new Vec3(-side, 0, 0), new Vec3(0, 0, -side - 0.6), new Vec3(0, 0, side + 0.6)};
        for (Vec3 o : offsets) {
            Vec3 at = position().add(o.yRot(yaw));
            for (double dy : new double[]{0, 1, -1, 2}) {
                Vec3 safe = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), BlockPos.containing(at.x, at.y + dy, at.z), true);
                if (safe == null) continue;
                AABB box = passenger.getDimensions(Pose.STANDING).makeBoundingBox(safe);
                if (!box.intersects(getBoundingBox()) && level().noCollision(passenger, box)) return safe;
            }
        }
        return new Vec3(getX(), getBoundingBox().maxY, getZ());
    }

    // ------------------------------------------------------------------ movement

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpSteps = 3;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpX : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpZ : getZ();
    }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps <= 0) return;
        double d = 1.0 / lerpSteps;
        setPos(getX() + (lerpX - getX()) * d, getY() + (lerpY - getY()) * d, getZ() + (lerpZ - getZ()) * d);
        setYRot(getYRot() + (float) Mth.wrapDegrees(lerpYRot - getYRot()) * (float) d);
        lerpSteps--;
    }

    @Override
    public void tick() {
        super.tick();
        tickLerp();
        float yawBefore = getYRot();
        if (isControlledByLocalInstance()) {
            VehicleControls.Input input = level().isClientSide() && getControllingPassenger() != null ? VehicleControls.input() : VehicleControls.Input.NONE;
            clientThrottle = input.forward();
            clientSteer = input.strafe();
            drive(input);
            move(MoverType.SELF, getDeltaMovement());
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
        deltaYaw = Mth.wrapDegrees(getYRot() - yawBefore);
        if (!level().isClientSide()) serverTick();
    }

    /**
     * Turns {@code current} toward {@code target} with a deadzone and a gradient (Stage 5): no turn while the view is
     * within {@code deadzone} degrees of the nose, then a turn rate rising smoothly to {@code max} degrees a tick when
     * the view is {@code full} degrees or more off the nose. Looking around the cabin no longer swings the vehicle.
     */
    public static float steerToward(float current, float target, float deadzone, float full, float max) {
        float delta = Mth.wrapDegrees(target - current);
        float off = Math.abs(delta);
        if (off <= deadzone) return current;
        float t = Mth.clamp((off - deadzone) / Math.max(1f, full - deadzone), 0f, 1f);
        float rate = max * t * t * (3 - 2 * t);           // smoothstep: gentle near the deadzone, full at the edge
        rate = Math.max(rate, 0.15f);
        return current + Math.signum(delta) * Math.min(rate, off - deadzone);
    }

    /** A pitch with a deadzone around level, rescaled so the full range is still reachable. */
    public static float pitchWithDeadzone(float pitch, float deadzone, float limit) {
        float p = Mth.clamp(pitch, -limit, limit);
        float off = Math.abs(p);
        if (off <= deadzone) return 0f;
        return Math.signum(p) * (off - deadzone) * limit / (limit - deadzone);
    }

    /** Gravity of the place (vehicles fall slower on Mars and the Moon). */
    protected double gravity() {
        return 0.08 * Planets.gravity(level());
    }

    private void serverTick() {
        if (entityData.get(CHARGING) > 0) entityData.set(CHARGING, entityData.get(CHARGING) - 1);
        Vec3 here = position();
        double moved = lastPos == Vec3.ZERO ? 0 : here.subtract(lastPos).horizontalDistance();
        lastPos = here;
        double use = energyUse(moved, getFirstPassenger() != null);
        if (use > 0) {
            int whole = (int) use;
            if (random.nextDouble() < use - whole) whole++;
            if (whole > 0) setEnergy(energy() - whole);
        }
        if (tickCount % 20 == 0 && driver() instanceof ServerPlayer sp && energy() > 0 && energy() < capacity() / 10) {
            sp.displayClientMessage(Component.translatable("message.starhaven.vehicle_battery_low", energy() * 100 / Math.max(1, capacity()))
                .withStyle(ChatFormatting.GOLD), true);
        }
    }

    /**
     * Frees a stuck vehicle: moves it to the nearest open spot (up to 12 blocks up or 6 around) where it fits on solid
     * ground. Costs a tenth of the battery; refused with an explanation if nothing is free.
     */
    public boolean recover(ServerPlayer player) {
        if (energy() < capacity() / 10) {
            player.displayClientMessage(Component.translatable("message.starhaven.recover_no_power").withStyle(ChatFormatting.GOLD), false);
            return false;
        }
        for (int r = 0; r <= 6; r++) {
            for (int dy = 0; dy <= 12; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        Vec3 at = position().add(dx, dy, dz);
                        AABB box = getDimensions(Pose.STANDING).makeBoundingBox(at);
                        if (!level().noCollision(this, box)) continue;
                        if (level().noCollision(this, box.move(0, -0.5, 0))) continue;   // must stand on something
                        setPos(at);
                        setEnergy(energy() - capacity() / 10);
                        player.displayClientMessage(Component.translatable("message.starhaven.recovered").withStyle(ChatFormatting.GREEN), false);
                        return true;
                    }
                }
            }
        }
        player.displayClientMessage(Component.translatable("message.starhaven.recover_failed").withStyle(ChatFormatting.GOLD), false);
        return false;
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        NonNullList<ItemStack> list = NonNullList.withSize(MAX_CARGO, ItemStack.EMPTY);
        readSlots(tag.getList("Cargo", Tag.TAG_COMPOUND), list);
        for (int i = 0; i < MAX_CARGO; i++) cargo.setItem(i, list.get(i));
        NonNullList<ItemStack> ups = NonNullList.withSize(UPGRADE_SLOTS, ItemStack.EMPTY);
        readSlots(tag.getList("Upgrades", Tag.TAG_COMPOUND), ups);
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades.setItem(i, ups.get(i));
        refreshUpgrades();
        setEnergy(tag.getInt("Energy"));
        if (tag.contains("Lights")) entityData.set(LIGHTS, tag.getBoolean("Lights"));
        if (com.starhaven.data.DataVersions.read(tag) < com.starhaven.data.DataVersions.FINITE_OXYGEN) {
            entityData.set(OXYGEN, oxygenCapacity() / 2);   // cabs had endless air before Stage 4: half full, once
            com.starhaven.data.DataVersions.log("vehicle " + getUUID(), 0, "cab reservoir initialised to " + oxygen() + " O2");
        } else {
            entityData.set(OXYGEN, Math.max(0, tag.getInt("Oxygen")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Cargo", writeSlots(cargo));
        tag.put("Upgrades", writeSlots(upgrades));
        tag.putInt("Energy", energy());
        tag.putBoolean("Lights", headlights());
        tag.putInt("Oxygen", oxygen());
        com.starhaven.data.DataVersions.write(tag);
    }

    private ListTag writeSlots(SimpleContainer c) {
        ListTag list = new ListTag();
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty()) continue;
            CompoundTag t = new CompoundTag();
            t.putInt("Slot", i);
            t.put("Item", s.save(registryAccess()));
            list.add(t);
        }
        return list;
    }

    private void readSlots(ListTag list, NonNullList<ItemStack> into) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            int slot = t.getInt("Slot");
            if (slot >= 0 && slot < into.size()) into.set(slot, ItemStack.parse(registryAccess(), t.getCompound("Item")).orElse(ItemStack.EMPTY));
        }
    }
}
