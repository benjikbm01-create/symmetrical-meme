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

    /** The rigid hull (generated with the model, {@link VehicleSeats}): {nose, tail, half width, height} in blocks. */
    protected abstract double[] hull();

    /**
     * Height above the entity position below which the hull may overhang an obstacle: what the vehicle can climb
     * (its step height) for ground vehicles; a hand's breadth for the submersible, which does not climb.
     */
    protected double hullClearance() {
        return maxUpStep() + 0.05;
    }

    /** Drawn vertical bob of the body at this partial tick, blocks (riders ride it, see {@link CockpitVehicle}). */
    public float riderLift(float partial) {
        return 0;
    }

    /** The hull probe stopped this tick's movement (client, driver): ground vehicles lose their speed. */
    protected void hullBlocked() {}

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
        // The generated seat, carried by the drawn body (Stage 7): on a client the rover's suspension and the exosuit's
        // stride tilt and lift the model about the entity position, and the seat goes with it, so the driver stays where
        // check_occupants put them in the cab. Values of this tick: the rider's own position is interpolated per frame.
        // (Servers draw nothing: there the tilt is 0 and this is exactly the generated seat.)
        float yawFrame = (180.0F - getYRot()) * Mth.DEG_TO_RAD;
        org.joml.Vector3f seat = new org.joml.Vector3f(0, (float) seatUp(), (float) -seatForward());
        new org.joml.Quaternionf().rotateX(riderPitch(1) * Mth.DEG_TO_RAD).rotateZ(riderRoll(1) * Mth.DEG_TO_RAD).transform(seat);
        seat.add(0, riderLift(1), 0).rotateY(yawFrame);
        return new Vec3(seat.x, seat.y, seat.z);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        // Turning the vehicle turns the driver with it (like a boat); the driver can still look around freely.
        passenger.setYRot(passenger.getYRot() + deltaYaw);
        passenger.setYHeadRot(passenger.getYHeadRot() + deltaYaw);
        faceTheNose(passenger);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        faceTheNose(passenger);
    }

    /**
     * The seated body keeps pointing at the nose, the way the seat is built (Stage 7, as in the spacecraft since 0.5.1);
     * only the head turns to look around. A body swinging after the head swept the legs through the dashboard and the
     * cab walls.
     */
    private void faceTheNose(Entity passenger) {
        if (passenger instanceof LivingEntity living) {
            living.setYBodyRot(getYRot());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // Beside the vehicle, then in front and behind, each at the nearest standing spot that is not inside a block or
        // this vehicle. Under water (the submersible) a spot with the head in air wins (the surface right above or
        // beside the sub); otherwise any free spot in the water will do (the suit and the air you came out with).
        float yaw = -getYRot() * Mth.DEG_TO_RAD;
        double side = getBbWidth() / 2 + 0.9;
        double[] h = hull();
        Vec3[] offsets = {new Vec3(side, 0, 0), new Vec3(-side, 0, 0), new Vec3(0, 0, h[0] + 0.7), new Vec3(0, 0, -h[1] - 0.7),
            new Vec3(side + 1, 0, 0), new Vec3(-side - 1, 0, 0)};
        Vec3 wet = null;
        boolean water = isInWater();
        for (Vec3 o : offsets) {
            Vec3 at = position().add(o.yRot(yaw));
            for (double dy : water ? new double[]{0, 1, 2, 3, 4, -1} : new double[]{0, 1, -1, 2}) {
                BlockPos pos = BlockPos.containing(at.x, at.y + dy, at.z);
                Vec3 safe = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), pos, true);
                if (safe == null && water) safe = new Vec3(at.x, pos.getY(), at.z);      // floating: no floor needed
                if (safe == null || !freeStandingSpot(passenger, safe)) continue;
                if (!water || !headUnderWater(passenger, safe)) return safe;
                if (wet == null) wet = safe;
            }
        }
        if (wet != null) return wet;
        for (int up = 0; up <= 6; up++) {                     // last resort: on top, never inside a ceiling
            Vec3 top = new Vec3(getX(), getBoundingBox().maxY + up, getZ());
            if (freeStandingSpot(passenger, top)) return top;
        }
        return new Vec3(getX(), getBoundingBox().maxY, getZ());
    }

    /** A standing player fits here: no block, not inside this vehicle. */
    public boolean freeStandingSpot(LivingEntity passenger, Vec3 at) {
        AABB box = passenger.getDimensions(Pose.STANDING).makeBoundingBox(at);
        return !box.intersects(getBoundingBox()) && level().noCollision(passenger, box);
    }

    private boolean headUnderWater(LivingEntity passenger, Vec3 at) {
        BlockPos eye = BlockPos.containing(at.x, at.y + passenger.getDimensions(Pose.STANDING).eyeHeight(), at.z);
        return level().getFluidState(eye).is(net.minecraft.tags.FluidTags.WATER);
    }

    // ------------------------------------------------------------------ hull probe

    /**
     * Would the rigid hull, placed at {@code pos} facing {@code yaw}, reach into a block outside the square hitbox?
     * The models are longer than the hitbox (the rover's nose is a block ahead of it, the submersible's bubble 1.4), so
     * vanilla collision alone let them drive their noses into walls (and the Selkie pilot's eye through them). Thin
     * columns along the nose and the tail are tested above {@link #hullClearance()}; where the ground just past the
     * hitbox is a step the vehicle will climb, the columns start that much higher, so steps and slopes still work.
     */
    public boolean hullHits(Vec3 pos, float yaw) {
        double[] h = hull();
        double half = getBbWidth() / 2.0, clear = hullClearance(), top = h[3];
        Vec3 fwd = Vec3.directionFromRotation(0, yaw), right = new Vec3(-fwd.z, 0, fwd.x);
        for (int end = -1; end <= 1; end += 2) {
            double reach = end > 0 ? h[0] : h[1];
            for (int k = -2; k <= 2; k++) {
                double lateral = k * (h[2] - 0.15) / 2;
                double rise = stepAhead(pos, fwd.scale(end), right.scale(lateral), half);
                double y0 = pos.y + clear + rise;
                if (y0 >= pos.y + top) continue;
                for (double depth : new double[]{reach - 0.1, reach - 0.6}) {
                    Vec3 p = pos.add(fwd.scale(end * depth)).add(right.scale(lateral));
                    if (Math.abs(p.x - pos.x) < half - 0.1 && Math.abs(p.z - pos.z) < half - 0.1) continue;   // the hitbox's job
                    AABB column = new AABB(p.x - 0.1, y0, p.z - 0.1, p.x + 0.1, pos.y + top, p.z + 0.1);
                    if (level().getBlockCollisions(this, column).iterator().hasNext()) return true;
                }
            }
        }
        return false;
    }

    /** How high the ground rises just past the hitbox (a step the vehicle will climb), 0 if it cannot be climbed. */
    private double stepAhead(Vec3 pos, Vec3 dir, Vec3 side, double half) {
        double step = maxUpStep();
        if (step <= 0) return 0;
        Vec3 p = pos.add(dir.scale(half + 0.3)).add(side);
        AABB probe = new AABB(p.x - 0.1, pos.y + 0.01, p.z - 0.1, p.x + 0.1, pos.y + step, p.z + 0.1);
        double rise = 0;
        for (var shape : level().getBlockCollisions(this, probe)) rise = Math.max(rise, shape.max(net.minecraft.core.Direction.Axis.Y) - pos.y);
        return rise <= step ? rise : 0;
    }

    /** Client, driver: drops the part of this tick's turn or movement that would put the hull into a wall. */
    private void keepHullOutOfWalls(float yawBefore) {
        if (hullHits(position(), yawBefore)) return;          // already touching (placed or pushed there): let it get out
        Vec3 m = getDeltaMovement();
        float yaw = getYRot();
        boolean blocked = false;
        if (yaw != yawBefore && hullHits(position(), yaw)) {
            setYRot(yaw = yawBefore);
            blocked = true;
        }
        if ((m.x != 0 || m.z != 0) && hullHits(position().add(m.x, 0, m.z), yaw)) {
            m = new Vec3(0, m.y, 0);
            blocked = true;
        }
        // vertically only upward (jump jets under an overhang) or for the submersible: a ground vehicle always falls,
        // it never hangs off a ledge by its overhang
        if ((m.y > 0 || m.y < 0 && maxUpStep() <= 0) && hullHits(position().add(m), yaw)) {
            m = new Vec3(m.x, 0, m.z);
            blocked = true;
        }
        if (blocked) {
            setDeltaMovement(m);
            hullBlocked();
        }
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
            keepHullOutOfWalls(yawBefore);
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
