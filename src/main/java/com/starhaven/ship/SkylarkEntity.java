package com.starhaven.ship;

import com.starhaven.Starhaven;
import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.space.Destination;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Stations;
import com.starhaven.space.Travel;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * A crewed shuttle you sit in: the Skylark (Stage 1) and the Kestrel exploration shuttle (same behaviour, its own
 * class stats and model). Right-click to sit in the cockpit (the cockpit screen opens); press jump while seated to
 * reopen it, sneak to climb out. Flights are automatic: ascent, transit, descent and landing or docking.
 * <p>
 * State lives on this entity only (fuel, cargo, upgrades, hull, landing sites), so it can never be duplicated; when it
 * travels to another dimension the old entity is removed and a single copy continues there.
 */
public class SkylarkEntity extends Entity implements MenuProvider, CockpitVehicle, com.starhaven.oxygen.OxygenReservoir {

    /** Stage 1 constant kept for compatibility: the Skylark's base fuel capacity. */
    public static final int FUEL_CAPACITY = 1_000;
    /** Storage behind the cargo hold: enough for the largest hold (Kestrel with a cargo pod). */
    public static final int CARGO_SLOTS = 36;
    public static final int UPGRADE_SLOTS = 3;
    public static final int ASCENT_TICKS = 110;
    public static final int DESCENT_TICKS = 150;
    public static final double ARRIVAL_HEIGHT = 90;

    /**
     * FLYING (Stage 5): manual local flight, moved by the pilot's client (like a boat) with the server checking speed
     * and charging fuel. DESCENDING: a server-driven slow descent (out of fuel, or "L" = land / auto-land on a pad).
     * Ordinals are saved: append only.
     */
    public enum State { LANDED, LAUNCHING, TRANSIT, ARRIVING, FLYING, DESCENDING }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE_TICKS = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DESTINATION = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> CONDITION = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    /** Breathing air in the cabin (O₂ units). Never refills by itself: docks, refill networks and poured tanks fill it. */
    private static final EntityDataAccessor<Integer> OXYGEN = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    /** Stage 6 (journey sky): while crossing the lane, "place left|length of the crossing in ticks", for the sky
     *  the crew sees (the origin receding, the destination approaching). Empty otherwise. */
    private static final EntityDataAccessor<String> JOURNEY = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.STRING);

    private final SimpleContainer cargo = new SimpleContainer(CARGO_SLOTS);
    private final SimpleContainer upgrades = new SimpleContainer(UPGRADE_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            setFuel(fuel()); // clamp to the (possibly smaller) capacity
        }
    };
    /** Last landing position on each planet: you return to the same pad. */
    private final Map<String, BlockPos> landingSites = new HashMap<>();
    private Vec3 groundPos = Vec3.ZERO;
    private int transitTicks;
    /** Docking port the shuttle is parked at, or -1. */
    private int dockedAt = -1;
    /** Name for the station this flight founds (its kit was loaded at launch). */
    private String foundingName = "";

    public SkylarkEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, State.LANDED.ordinal());
        builder.define(STATE_TICKS, 0);
        builder.define(FUEL, 0);
        builder.define(DESTINATION, "");
        builder.define(CONDITION, 100);
        builder.define(OXYGEN, 0);
        builder.define(JOURNEY, "");
    }

    // ------------------------------------------------------------------ accessors

    public ShipClass shipClass() {
        return getType() == ModEntities.KESTREL ? ShipClass.KESTREL : getType() == ModEntities.CONDOR ? ShipClass.CONDOR : ShipClass.SKYLARK;
    }

    public ShipStats stats() {
        SimpleContainer fitted = new SimpleContainer(shipClass().upgradeSlots);
        for (int i = 0; i < fitted.getContainerSize(); i++) fitted.setItem(i, upgrades.getItem(i));
        return ShipStats.of(shipClass(), fitted);
    }

    public State state() {
        return State.values()[Math.max(0, Math.min(State.values().length - 1, entityData.get(STATE)))];
    }

    public int stateTicks() {
        return entityData.get(STATE_TICKS);
    }

    /** The place this shuttle left, while it crosses the transit lane ("" otherwise; also known on the client). */
    public String journeyFrom() {
        String j = entityData.get(JOURNEY);
        int bar = j.indexOf('|');
        return bar < 0 ? "" : j.substring(0, bar);
    }

    /** Length of the current crossing in ticks (also known on the client; 0 when not crossing). */
    public int journeyTicks() {
        String j = entityData.get(JOURNEY);
        int bar = j.indexOf('|');
        try {
            return bar < 0 ? 0 : Integer.parseInt(j.substring(bar + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public int fuel() {
        return entityData.get(FUEL);
    }

    public void setFuel(int value) {
        entityData.set(FUEL, Math.max(0, Math.min(stats().fuelCapacity(), value)));
    }

    public int condition() {
        return entityData.get(CONDITION);
    }

    // ------------------------------------------------------------------ cabin air

    @Override
    public int oxygen() {
        return entityData.get(OXYGEN);
    }

    @Override
    public int oxygenCapacity() {
        return stats().oxygenCapacity();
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

    public void setCondition(int value) {
        entityData.set(CONDITION, Math.max(0, Math.min(100, value)));
    }

    public SimpleContainer cargo() {
        return cargo;
    }

    public SimpleContainer upgrades() {
        return upgrades;
    }

    public int dockedAt() {
        return dockedAt;
    }

    public Planet planet() {
        if (!transitFrom.isEmpty() && Planets.isInterior(level())) {
            for (Planet p : Planets.ALL) if (p.id().equals(transitFrom)) return p;
        }
        // Stage 6: in an Odyssey's hangar the shuttle is wherever the Odyssey is
        if (Planets.isInterior(level()) && level() instanceof ServerLevel sl) {
            var carrier = com.starhaven.odyssey.Odysseys.at(sl, blockPosition());
            if (carrier != null) return carrier.planet();
        }
        return Planets.of(level().dimension()).orElse(Planets.EARTH);
    }

    /** Length of the current crossing in ticks. */
    public int transitTicks() {
        return transitTicks;
    }

    /** Seats: the Skylark is a one-person shuttle, the Kestrel carries a pilot and a passenger, the Condor five. */
    public int seats() {
        return 1 + passengerSeats(shipClass()).length;
    }

    /** Passenger seats {up, forward, side} of a class, generated with its model (see {@link CockpitSeats}). */
    static double[][] passengerSeats(ShipClass c) {
        return switch (c) { case KESTREL -> CockpitSeats.KESTREL_SEATS; case CONDOR -> CockpitSeats.CONDOR_SEATS; default -> new double[0][]; };
    }

    /** Planet id the ship left while it crosses the transit lane (empty otherwise). */
    private String transitFrom = "";
    /** Where the ship lifted off: arrival sites are searched near the same coordinates (never near the lane). */
    private BlockPos departure = BlockPos.ZERO;
    /** Everyone aboard at departure: put back into a seat if they slip out mid-flight. */
    private final java.util.Set<java.util.UUID> crew = new java.util.HashSet<>();

    @Nullable
    public Destination destination() {
        return Destination.decode(entityData.get(DESTINATION));
    }

    private void setState(State state) {
        State old = state();
        entityData.set(STATE, state.ordinal());
        entityData.set(STATE_TICKS, 0);
        // Local flight hands control of the ship between the pilot's client (FLYING) and the server (everything
        // else). At every hand-over the server's position is the truth: tell the pilot's client at once, or the two
        // copies drift apart and fight (a shaking camera and lag until a relog).
        if (old != state && (old == State.FLYING || state == State.FLYING) && !level().isClientSide()) {
            syncPilot();
            // Hotfix 0.5.1: every client's position base for the ship is stale after manual flight (see TrackerSync);
            // the tracker's next update sends the absolute position, before the new state, so both sides agree again
            TrackerSync.absoluteNext(this);
        }
    }

    /** Sends the ship's exact server position to everyone aboard (applied by a client that is steering it). */
    private void syncPilot() {
        if (level().isClientSide()) return;
        for (Entity e : getPassengers()) {
            if (e instanceof ServerPlayer p) p.connection.send(new net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket(this));
        }
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        // client: leaving manual flight, the ship stops where the server says - no left-over flight momentum
        if (key == STATE && level().isClientSide() && state() != State.FLYING) {
            setDeltaMovement(Vec3.ZERO);
            landRequestedAt = -1;
        }
    }

    /** Client tick the pilot pressed "land" (-1: not asked). Until the server takes over, the ship holds still. */
    private int landRequestedAt = -1;

    /**
     * Client, the pilot's own: "land" was just sent. The ship stops where it is, so the last position the server gets
     * from this client before the command is exactly where the descent starts (no jump back by the network delay).
     */
    public void landingRequested() {
        if (level().isClientSide() && state() == State.FLYING && isControlledByLocalInstance()) {
            landRequestedAt = tickCount;
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Nullable
    public ServerPlayer pilot() {
        return getFirstPassenger() instanceof ServerPlayer p ? p : null;
    }

    public boolean hasStationKit() {
        return cargo.countItem(ModItems.STATION_KIT) > 0;
    }

    public Travel.Ship travelInfo() {
        ServerPlayer pilot = level().isClientSide() ? null : pilot();
        boolean deepSpace = pilot != null && com.starhaven.discovery.Discoveries.knows(pilot, com.starhaven.science.Research.DEEP_SPACE.id());
        return new Travel.Ship(stats(), planet(), fuel(), condition(), hasStationKit(), dockedAt, deepSpace, pilot);
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (com.starhaven.survival.Oxygen.capacity(held) > 0 && !hasPassenger(player)) {
            int moved = com.starhaven.oxygen.OxygenTransfers.pour(held, this);
            if (moved > 0) ModSounds.play(level(), blockPosition(), ModSounds.OXYGEN_REFILL, 0.6f, 1.2f);
            player.displayClientMessage(Component.translatable(moved > 0 ? "message.starhaven.poured_ship" : "message.starhaven.poured_none",
                moved, String.format("%,d", oxygen()), String.format("%,d", oxygenCapacity())).withStyle(moved > 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (held.is(ModItems.REPAIR_KIT) && state() == State.LANDED) {
            if (condition() >= 100) {
                player.displayClientMessage(Component.translatable("message.starhaven.hull_full").withStyle(ChatFormatting.GREEN), true);
            } else {
                setCondition(condition() + 30);
                if (!player.getAbilities().instabuild) held.shrink(1);
                ModSounds.play(level(), blockPosition(), ModSounds.BUILD_MODULE, 0.7f, 1.3f);
                player.displayClientMessage(Component.translatable("message.starhaven.hull_repaired", condition()).withStyle(ChatFormatting.GREEN), true);
            }
            return InteractionResult.CONSUME;
        }
        if (player.isSecondaryUseActive() && state() == State.LANDED && !hasPassenger(player)) {
            player.openMenu(this); // sneak-click from outside: just load cargo/fuel
            return InteractionResult.CONSUME;
        }
        if (!hasPassenger(player)) {
            if (state() != State.LANDED) return InteractionResult.PASS;
            if (!getPassengers().isEmpty()) {
                // a pilot is aboard: take a passenger seat if there is one (the cockpit screen stays the pilot's)
                if (getPassengers().size() >= seats()) {
                    player.displayClientMessage(Component.translatable("message.starhaven.no_free_seat", seats()).withStyle(ChatFormatting.GOLD), true);
                    return InteractionResult.CONSUME;
                }
                player.startRiding(this);
                player.displayClientMessage(Component.translatable("message.starhaven.boarded_passenger",
                    getFirstPassenger() == null ? "" : getFirstPassenger().getName().getString()).withStyle(ChatFormatting.AQUA), true);
                return InteractionResult.CONSUME;
            }
            player.startRiding(this);
            if (player instanceof ServerPlayer sp) {
                Hints.show(sp, "cockpit");
                sp.displayClientMessage(Component.translatable("message.starhaven.boarded").withStyle(ChatFormatting.AQUA), true);
            }
        }
        player.openMenu(this);
        return InteractionResult.CONSUME;
    }

    @Override
    public Component getDisplayName() {
        return hasCustomName() ? getCustomName() : getType().getDescription();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CockpitMenu(id, inventory, this);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && state() != State.TRANSIT;
    }

    @Override
    public boolean canBeCollidedWith() {
        return state() == State.LANDED;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false; // the shuttle cannot be destroyed (no softlocks, no lost cargo)
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().size() < seats();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        // The seat inside the cockpit (generated with the model, see CockpitSeats). While the hull pitches nose-up on
        // the climb-out the seat pitches with it, so the pilot stays in the cabin instead of sinking into the floor.
        ShipClass c = shipClass();
        double up = c == ShipClass.KESTREL ? CockpitSeats.KESTREL_UP : c == ShipClass.CONDOR ? CockpitSeats.CONDOR_UP : CockpitSeats.SKYLARK_UP;
        double forward = c == ShipClass.KESTREL ? CockpitSeats.KESTREL_FORWARD : c == ShipClass.CONDOR ? CockpitSeats.CONDOR_FORWARD : CockpitSeats.SKYLARK_FORWARD;
        double side = 0;
        // Passengers sit in their own seats inside the cabin, generated with the model and checked there against the
        // whole seated body (check_occupants). Until 0.5.0 the Kestrel's passenger was put 1.1 blocks behind the
        // pilot, which is inside the hull behind its one-seat cockpit.
        int index = getPassengers().indexOf(passenger);
        double[][] seats = passengerSeats(c);
        if (index > 0 && seats.length > 0) {
            double[] seat = seats[Math.min(index - 1, seats.length - 1)];
            up = seat[0];
            forward = seat[1];
            side = -seat[2];   // + is starboard (the pilot's right), which is -x when facing +z
        }
        double pitch = Math.toRadians(flightPitch(state(), stateTicks(), c.flightPitch()));
        double py = up - c.pitchPivot();
        double y = py * Math.cos(pitch) + forward * Math.sin(pitch) + c.pitchPivot();
        double z = forward * Math.cos(pitch) - py * Math.sin(pitch);
        return new Vec3(side, y, z).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        faceTheNose(passenger);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        faceTheNose(passenger);
    }

    /**
     * Seated occupants keep their body (and legs) pointing at the nose, the way the seat is built; only the head turns
     * to look around. Otherwise a body swinging after the head would push the legs through the cabin walls.
     */
    private void faceTheNose(Entity passenger) {
        if (passenger instanceof LivingEntity living) {
            living.setYBodyRot(getYRot());
        }
    }

    /**
     * The climb-out pitch as drawn (Stage 7): the seats already pitch with it (getPassengerAttachmentPoint); now the
     * seated bodies and the first-person eye do too, so an upright body no longer leans 3 texels into the windshield.
     */
    @Override
    public float riderPitch(float partial) {
        return flightPitch(state(), stateTicks() + partial, shipClass().flightPitch());
    }

    /** Nose-up pitch in degrees for a flight phase (the renderer draws exactly this). */
    public static float flightPitch(State state, float ticks, double maxPitch) {
        if (state != State.LAUNCHING || maxPitch == 0) return 0;
        return (float) (maxPitch * Mth.clamp((ticks - 30) / 50.0, 0, 1));
    }

    @Override
    public double cameraDistance() {
        return shipClass().cameraDistance();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // Step out beside the hull: try both sides, then behind and in front, each at the nearest clear standing
        // spot (not inside a block, a docking port or this hull). On the pad itself as a last resort: never stuck.
        float yaw = -getYRot() * Mth.DEG_TO_RAD;
        double side = shipClass().width / 2.0 + 1.1, end = shipClass().length / 2.0 + 1.2;
        Vec3[] offsets = {new Vec3(side, 0, 0), new Vec3(-side, 0, 0), new Vec3(0, 0, -end), new Vec3(0, 0, end),
            new Vec3(side + 1.5, 0, 0), new Vec3(-side - 1.5, 0, 0)};
        for (Vec3 o : offsets) {
            Vec3 at = position().add(o.yRot(yaw));
            for (double dy : new double[]{0, 1, -1, 2}) {
                Vec3 q = Vec3.atBottomCenterOf(BlockPos.containing(at.x, at.y + dy, at.z));
                Vec3 safe = net.minecraft.world.entity.vehicle.DismountHelper.findSafeDismountLocation(passenger.getType(), level(),
                    BlockPos.containing(q), true);
                if (safe == null) continue;
                AABB box = passenger.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(safe);
                if (!box.intersects(getBoundingBox()) && level().noCollision(passenger, box)) return safe;
            }
        }
        return new Vec3(getX(), getBoundingBox().maxY, getZ());
    }

    // ------------------------------------------------------------------ flight

    /** Why a launch to {@code to} is impossible right now, or null if it is possible. */
    @Nullable
    public Component launchProblem(Destination to) {
        if (state() != State.LANDED) return Component.translatable("cockpit.starhaven.in_flight");
        if (!(level() instanceof ServerLevel server)) return null;
        Travel.Option option = Travel.validate(server.getServer(), travelInfo(), to);
        if (option == null) return Component.translatable("nav.starhaven.unavailable");
        if (option.problem() != null) return option.problem();
        Component sealed = com.starhaven.odyssey.Odysseys.hangarProblem(this);   // Stage 6: no launch while the Odyssey travels
        if (sealed != null) return sealed;
        BlockPos top = blockPosition().above(3);
        for (int dy = 0; dy < 24; dy++) {
            if (!level().getBlockState(top.above(dy)).getCollisionShape(level(), top.above(dy)).isEmpty()) {
                return Component.translatable("cockpit.starhaven.blocked_sky");
            }
        }
        return null;
    }

    /** Stage 1 API: launch to a planet's surface. */
    @Nullable
    public Component launchProblem(Planet to) {
        return launchProblem(Destination.surface(to));
    }

    /** Starts the automatic flight (server, already validated by the caller). */
    public void launch(Destination to) {
        Travel.Option option = level() instanceof ServerLevel server ? Travel.validate(server.getServer(), travelInfo(), to) : null;
        int cost = option == null ? 0 : option.fuel();
        setFuel(fuel() - cost);
        if (option != null) {   // Stage 6D: first fusion journey (a Condor pays its containment as fuel, already in the cost)
            java.util.List<net.minecraft.server.level.ServerPlayer> riders = new java.util.ArrayList<>();
            for (Entity e : getPassengers()) if (e instanceof net.minecraft.server.level.ServerPlayer p) riders.add(p);
            com.starhaven.propulsion.PropulsionEvents.departed(riders, stats(), planet(), to.planetOrEarth(), 0);
        }
        setCondition(condition() - stats().wear(planet()));
        if (dockedAt < 0 && !Planets.isInterior(level())) landingSites.put(planet().id(), blockPosition());
        if (level() instanceof ServerLevel sl) {   // Stage 6: leaving an Odyssey's hangar: the carrier tracks it as away
            var carrier = com.starhaven.odyssey.Odysseys.at(sl, blockPosition());
            if (carrier != null) com.starhaven.odyssey.Odysseys.shuttleLeft(this, carrier, sl.getGameTime());
        }
        if (to.newStation()) {
            // The kit leaves the cargo hold now: it becomes the station on arrival.
            for (int i = 0; i < cargo.getContainerSize(); i++) {
                ItemStack s = cargo.getItem(i);
                if (s.is(ModItems.STATION_KIT)) {
                    foundingName = s.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? s.getHoverName().getString()
                        : Stations.defaultName(SpaceData.get(((ServerLevel) level()).getServer()));
                    s.shrink(1);
                    break;
                }
            }
        }
        entityData.set(DESTINATION, to.encode());
        dockedAt = -1;
        groundPos = position();
        setState(State.LAUNCHING);
        // Nobody may keep the hold open while the shuttle leaves (it continues as a new copy in the other dimension).
        if (level() instanceof ServerLevel server) {
            for (ServerPlayer p : server.players()) {
                if (p.containerMenu instanceof CockpitMenu menu && menu.isFor(this)) p.closeContainer();
            }
        }
        level().playSound(null, blockPosition(), ModSounds.LAUNCH_IGNITION, SoundSource.NEUTRAL, 2.0f, 1.0f);
        Starhaven.LOG.info("[flight] {} launching {} -> {} ({} fuel left, hull {}%)", getUUID(), planet().id(), to.encode(), fuel(), condition());
    }

    /** Stage 1 API. */
    public void launch(Planet to) {
        launch(Destination.surface(to));
    }

    // Client-side smoothing of the server-driven flight. Vanilla's Entity.lerpTo snaps to each update before the
    // tick stores the old position, so the hull would jump while the seated pilot (who interpolates from the previous
    // seat position) trails up to a tick's climb behind - at lift-off the view sank into the dashboard. Applying each
    // update inside the tick, after the old position is stored, makes hull and pilot interpolate together.
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYRot;

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpSteps = 1;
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

    @Override
    public float lerpTargetYRot() {
        // a position-only update in the same tick keeps a pending turn (bunched packets lost the parking yaw)
        return lerpSteps > 0 ? lerpYRot : getYRot();
    }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            // the pilot's own client moves the ship in manual flight - but first take the server's last position
            // (sent just before it handed over control, e.g. the lift-off), so both start from the same place
            if (lerpSteps > 0) {
                setPos(lerpX, lerpY, lerpZ);
                setYRot(lerpYRot);
            }
            lerpSteps = 0;
            return;
        }
        if (lerpSteps <= 0) return;
        setPos(lerpX, lerpY, lerpZ);
        setYRot(lerpYRot);
        lerpSteps = 0;
    }

    // ------------------------------------------------------------------ local flight (Stage 5)

    /** Top speeds in blocks per tick, and fuel per second while hovering / at full speed (before the engine upgrade). */
    public double maxSpeed() {
        return switch (shipClass()) { case KESTREL -> 1.4; case CONDOR -> 1.1; default -> 1.0; };
    }

    public double hoverFuelPerSecond() {
        return (shipClass() == ShipClass.KESTREL ? 0.3 : shipClass() == ShipClass.CONDOR ? 0.45 : 0.25) * Math.max(0.15, Planets.gravity(level()) + 0.1);
    }

    public double speedFuelPerSecond() {
        return switch (shipClass()) { case KESTREL -> 0.6; case CONDOR -> 0.8; default -> 0.5; };
    }

    /** The pilot drives the ship's movement (on their own client) only during manual flight. */
    @Override
    public @Nullable net.minecraft.world.entity.LivingEntity getControllingPassenger() {
        return state() == State.FLYING && getFirstPassenger() instanceof Player p ? p : null;
    }

    /** Pad the assisted landing is heading for (synced so the pilot's HUD can show it), or -1. */
    private int autoLandDock = -1;
    private double fuelDebt;
    private int stillTicks;

    /** Client, the pilot's own: arcade flight. Mouse steers, W/S thrust, A/D slide, Space up, Shift down. */
    private void flyClient() {
        Player pilot = getFirstPassenger() instanceof Player p ? p : null;
        if (pilot == null) return;
        if (landRequestedAt >= 0 && tickCount - landRequestedAt < 60) {
            setDeltaMovement(Vec3.ZERO);   // waiting for the server to take over the landing
            return;
        }
        landRequestedAt = -1;
        com.starhaven.vehicle.VehicleControls.Input in = com.starhaven.vehicle.VehicleControls.input();
        setYRot(com.starhaven.vehicle.VehicleEntity.steerToward(getYRot(), pilot.getYRot(), 8f, 70f, 5f));
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 side = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
        boolean engines = fuel() > 0;
        Vec3 v = getDeltaMovement();
        double max = maxSpeed();
        Vec3 thrust = engines ? fwd.scale(in.forward()).add(side.scale(in.strafe() * 0.7)) : Vec3.ZERO;
        double vx = v.x * 0.93 + thrust.x * max * 0.07;
        double vz = v.z * 0.93 + thrust.z * max * 0.07;
        double up = !engines ? -0.6 : in.jump() ? 0.5 : in.sneak() ? -0.5 : 0;
        double vy = v.y * 0.85 + up * 0.15;
        // near the build ceiling the ship tops out (no leaving the world by flying)
        if (getY() > level().getMaxBuildHeight() - 12 && vy > 0) vy = 0;
        // The server refuses a move that takes the hull from free space into blocks (or another landed ship) and sends
        // the ship back: flying into the ground or a pad bounced the camera every tick. Stop at what is in the way
        // instead (the same rule as the server's: a hull that is already stuck may move freely until it is clear).
        Vec3 want = new Vec3(vx, vy, vz);
        Vec3 allowed = !level().noCollision(this, getBoundingBox().deflate(0.0625)) ? want
            : collideBoundingBox(this, want, getBoundingBox(), level(), level().getEntityCollisions(this, getBoundingBox().expandTowards(want)));
        setDeltaMovement(allowed.x == want.x ? vx : 0, allowed.y == want.y ? vy : 0, allowed.z == want.z ? vz : 0);
        move(net.minecraft.world.entity.MoverType.SELF, allowed);
        hangarClamp();
    }

    /** Stage 6: local flight inside an Odyssey's hangar stays inside the hangar (and the open field above it). */
    private void hangarClamp() {
        if (!Planets.isInterior(level()) || getX() < 0) return;
        BlockPos origin = new BlockPos(Math.floorDiv((int) Math.floor(getX()), 128) * 128, 64, 0);
        AABB box = com.starhaven.odyssey.Odysseys.flightBox(origin);
        double x = Mth.clamp(getX(), box.minX, box.maxX), y = Mth.clamp(getY(), box.minY, box.maxY), z = Mth.clamp(getZ(), box.minZ, box.maxZ);
        if (x != getX() || y != getY() || z != getZ()) {
            setPos(x, y, z);
            setDeltaMovement(getDeltaMovement().multiply(x != getX() ? 0 : 1, y != getY() ? 0 : 1, z != getZ() ? 0 : 1));
        }
    }

    /** Server: what flight costs, the no-fuel fallback, touching down. Runs every tick while FLYING. */
    private void flyServer(ServerLevel level) {
        if (Planets.isInterior(level)) {
            Vec3 before = position();
            hangarClamp();
            if (!before.equals(position())) syncPilot();
        }
        Vec3 moved = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        double speed = moved.horizontalDistance() + Math.abs(moved.y);
        double factor = stats().has(com.starhaven.space.Upgrade.EFFICIENT_ENGINE) ? 0.8 : 1.0;
        fuelDebt += (hoverFuelPerSecond() + speedFuelPerSecond() * Math.min(1, speed / maxSpeed())) * factor / 20.0;
        if (fuelDebt >= 1) {
            int whole = (int) fuelDebt;
            fuelDebt -= whole;
            setFuel(fuel() - whole);
        }
        if (fuel() <= 0) {
            setState(State.DESCENDING);
            for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("message.starhaven.flight_no_fuel").withStyle(ChatFormatting.RED), false);
            }
            return;
        }
        if (getFirstPassenger() == null) {   // nobody at the controls: set down gently
            setState(State.DESCENDING);
            return;
        }
        // touching down: resting on the ground for a second ends the flight
        stillTicks = onSolidGround() && speed < 0.05 ? stillTicks + 1 : 0;
        if (stillTicks >= 20) settle(level, -1);
        if (tickCount % 40 == 0) level.playSound(null, blockPosition(), ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 0.6f, 1.4f);
    }

    /** Server-driven descent: straight down, or towards the pad of an assisted landing. */
    private void descendServer(ServerLevel level) {
        Vec3 target = null;
        com.starhaven.space.Dock dock = autoLandDock >= 0 ? SpaceData.get(level.getServer()).dock(autoLandDock) : null;
        if (dock != null) target = com.starhaven.space.Docks.park(dock.pos, dock.facing, shipClass());
        Vec3 step;
        if (target != null) {
            Vec3 d = target.subtract(position());
            double h = d.horizontalDistance();
            // first line up above the pad, then come down onto it
            step = h > 0.3 ? new Vec3(d.x, Math.max(0, Math.min(0.2, 6 - (getY() - target.y))), d.z).normalize().scale(Math.min(0.6, h))
                : new Vec3(0, Math.max(-0.25, d.y), 0);
        } else {
            step = new Vec3(0, -0.25, 0);
        }
        Vec3 before = position();
        move(net.minecraft.world.entity.MoverType.SELF, step);
        boolean blocked = position().distanceToSqr(before) < 1e-4;
        if (target != null && position().distanceToSqr(target) < 0.05) {
            setPos(target);
            setYRot(com.starhaven.space.Docks.parkYaw(dock.facing));
            settle(level, dock.id);
        } else if (target != null && blocked && stateTicks() > 20) {
            autoLandDock = -1;   // something in the way: finish straight down where we are
            for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("message.starhaven.autoland_blocked").withStyle(ChatFormatting.GOLD), true);
            }
        } else if (target == null && (onSolidGround() || blocked)) {
            settle(level, -1);
        }
    }

    /** Ends a local flight on the ground (or on a pad). */
    private void settle(ServerLevel level, int dock) {
        setDeltaMovement(Vec3.ZERO);
        dockedAt = dock;
        autoLandDock = -1;
        setState(State.LANDED);
        if (dock < 0 && !Planets.isInterior(level)) landingSites.put(planet().id(), blockPosition());
        level.playSound(null, blockPosition(), dock >= 0 ? ModSounds.DOCKING_CLAMP : ModSounds.TOUCHDOWN, SoundSource.NEUTRAL, 1.5f, 1f);
        com.starhaven.odyssey.Odysseys.shuttleSettled(this, level, dock);
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) {
            var d = dock >= 0 ? SpaceData.get(level.getServer()).dock(dock) : null;
            p.displayClientMessage(Component.translatable(d != null ? "message.starhaven.flight_docked" : "message.starhaven.flight_landed",
                d == null ? "" : d.name, fuel()).withStyle(ChatFormatting.GREEN), true);
        }
    }

    /** A pilot's command from the keyboard ("takeoff" = G, "land" = L). Validated here, on the server. */
    /** Fuel the short autopilot hop from beside a pad onto it costs. */
    public static final int TAXI_FUEL = 5;

    /**
     * Stage 5: a ship that landed beside a pad hops onto it (asked from the pad's Docking Port). It lifts off, lines up
     * above the pad and settles onto it, like an assisted landing. Costs {@link #TAXI_FUEL} fuel.
     */
    @Nullable
    public Component taxiTo(com.starhaven.space.Dock dock) {
        if (state() != State.LANDED) return Component.translatable("dock.starhaven.taxi_not_landed");
        if (fuel() < TAXI_FUEL) return Component.translatable("dock.starhaven.taxi_no_fuel", TAXI_FUEL);
        setFuel(fuel() - TAXI_FUEL);
        dockedAt = -1;
        stillTicks = 0;
        autoLandDock = dock.id;
        setPos(getX(), getY() + 0.6, getZ());
        setState(State.DESCENDING);
        level().playSound(null, blockPosition(), ModSounds.LAUNCH_IGNITION, SoundSource.NEUTRAL, 0.8f, 1.5f);
        return null;
    }

    public void command(ServerPlayer player, String cmd) {
        if (getFirstPassenger() != player || !(level() instanceof ServerLevel level)) return;
        switch (cmd) {
            case "takeoff" -> {
                if (state() != State.LANDED) return;
                var carrier = com.starhaven.odyssey.Odysseys.at(level, blockPosition());
                Component why = Planets.isInterior(level) && carrier == null ? Component.translatable("message.starhaven.flight_not_here")
                    : carrier != null ? com.starhaven.odyssey.Odysseys.hangarProblem(this)   // Stage 6: hangar flight while parked
                    : null;
                if (why == null && fuel() < 10) why = Component.translatable("message.starhaven.flight_low_fuel", fuel());
                if (why != null) {
                    player.displayClientMessage(why.copy().withStyle(ChatFormatting.GOLD), true);
                    return;
                }
                dockedAt = -1;
                stillTicks = 0;
                setPos(getX(), getY() + 0.6, getZ());
                setState(State.FLYING);   // (after the lift, so the hand-over carries the lifted position)
                level.playSound(null, blockPosition(), ModSounds.LAUNCH_IGNITION, SoundSource.NEUTRAL, 1.2f, 1.3f);
                player.displayClientMessage(Component.translatable("message.starhaven.flight_started").withStyle(ChatFormatting.AQUA), true);
                Hints.show(player, "local_flight");
                com.starhaven.advancement.Milestones.award(player, "local_flight");
            }
            case "land" -> {
                if (state() != State.FLYING) return;
                // a registered pad you may use, free, within 48 blocks: assisted landing onto it
                com.starhaven.space.Dock best = null;
                double bestD = 48 * 48;
                var carrier = com.starhaven.odyssey.Odysseys.at(level, blockPosition());
                for (com.starhaven.space.Dock d : SpaceData.get(level.getServer()).docks()) {
                    if (!d.dimension.equals(level.dimension()) || !d.allows(player)) continue;
                    if (Planets.isInterior(level) && (carrier == null || d.vessel != carrier.id)) continue;   // only this hangar's bays
                    Vec3 park = com.starhaven.space.Docks.park(d.pos, d.facing, shipClass());
                    double dist = park.distanceToSqr(position());
                    if (dist < bestD && com.starhaven.space.Docks.padClear(level, d, shipClass(), this)) {
                        best = d;
                        bestD = dist;
                    }
                }
                autoLandDock = best == null ? -1 : best.id;
                setState(State.DESCENDING);
                player.displayClientMessage((best != null ? Component.translatable("message.starhaven.autoland", best.name)
                    : Component.translatable("message.starhaven.landing_here")).withStyle(ChatFormatting.AQUA), true);
            }
            default -> { }
        }
    }

    @Override
    public void tick() {
        if (level().isClientSide()) tickLerp();
        super.tick();
        if (level().isClientSide()) {
            if (state() == State.FLYING && isControlledByLocalInstance()) flyClient();
            clientEffects();
            return;
        }
        boolean anyoneAboard = getPassengers().stream().anyMatch(e -> e instanceof Player);
        // a journey only advances while someone aboard is online (no offline travel); everything else just runs
        int t = state() == State.TRANSIT && !anyoneAboard ? stateTicks() : stateTicks() + 1;
        entityData.set(STATE_TICKS, t);
        ServerLevel level = (ServerLevel) level();
        switch (state()) {
            case LANDED -> {
                if (!onSolidGround()) setPos(getX(), getY() - 0.25, getZ()); // settle if the ground was removed
            }
            case FLYING -> flyServer(level);
            case DESCENDING -> descendServer(level);
            case LAUNCHING -> {
                double speed = Math.min(2.2, 0.02 + t * 0.0016 * t / 10.0);
                setPos(getX(), getY() + speed, getZ());
                exhaust(level, 4);
                if (t % 40 == 1) level.playSound(null, blockPosition(), ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 3, 0.9f);
                if (t == 1) {
                    crew.clear();
                    for (Entity e : getPassengers()) crew.add(e.getUUID());
                }
                if (t >= ASCENT_TICKS) toLane(level);
            }
            case TRANSIT -> {
                if (Planets.isInterior(level)) {
                    setDeltaMovement(Vec3.ZERO);
                    if (t >= transitTicks) travel(level);
                } else if (t >= transitTicks) {
                    setState(State.ARRIVING);   // a Stage 4 save caught mid-transit above its destination
                }
            }
            case ARRIVING -> {
                float progress = Math.min(1f, t / (float) DESCENT_TICKS);
                double eased = 1 - Math.pow(1 - progress, 2.2);
                setPos(groundPos.x, groundPos.y + ARRIVAL_HEIGHT * (1 - eased), groundPos.z);
                exhaust(level, 3);
                if (t % 40 == 1) level.playSound(null, blockPosition(), ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 2.5f, 1.0f);
                if (t >= DESCENT_TICKS) touchDown(level);
            }
        }
        if (state() != State.LANDED && getPassengers().size() < seats()) {
            // Never leave the shuttle mid-flight: put anyone of the crew who slipped out straight back into a seat.
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(4))) {
                if (p.getVehicle() == null && (crew.isEmpty() ? getPassengers().isEmpty() : crew.contains(p.getUUID()))) {
                    p.startRiding(this, true);
                    if (getPassengers().size() >= seats()) break;
                }
            }
        }
    }

    private boolean onSolidGround() {
        BlockPos below = BlockPos.containing(getX(), getY() - 0.1, getZ());
        return !level().getBlockState(below).getCollisionShape(level(), below).isEmpty() || getY() <= level().getMinBuildHeight();
    }

    private void exhaust(ServerLevel level, int count) {
        Vec3 back = new Vec3(0, 0.6, -shipClass().length / 2.0).yRot(-getYRot() * Mth.DEG_TO_RAD);
        level.sendParticles(ParticleTypes.FLAME, getX() + back.x, getY() + back.y, getZ() + back.z, count, 0.25, 0.1, 0.25, 0.02);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() + back.x, getY() - 0.4, getZ() + back.z, count, 0.5, 0.2, 0.5, 0.01);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() - 0.2, getZ(), count / 2, 0.6, 0.05, 0.6, 0.01);
    }

    private void clientEffects() {
        State s = state();
        if (s == State.LAUNCHING || s == State.ARRIVING) {
            for (int i = 0; i < 3; i++) {
                level().addParticle(ParticleTypes.CLOUD, getX() + (random.nextDouble() - 0.5) * 3, getY() - 0.3,
                    getZ() + (random.nextDouble() - 0.5) * 3, 0, -0.05, 0);
            }
        }
    }

    /** The transit lane: a quiet spot in deep space (the void interiors dimension, far from every vessel cell). */
    public static Vec3 lanePosition(java.util.UUID id) {
        long h = id.getMostSignificantBits() ^ id.getLeastSignificantBits();
        int a = (int) Math.floorMod(h, 1024L), b = (int) Math.floorMod(h >>> 20, 1024L);
        return new Vec3(-3_000_000 - a * 320 + 0.5, 180, -3_000_000 - b * 320 + 0.5);
    }

    /** End of the ascent: the ship and everyone aboard cross deep space (see the stars through the canopy). */
    private void toLane(ServerLevel from) {
        Destination dest = destination();
        if (dest == null) dest = Destination.surface(planet());
        ServerLevel lane = from.getServer().getLevel(Planets.INTERIORS_KEY);
        if (lane == null) {   // no interiors dimension (should not happen): the Stage 4 way, straight to the destination
            transitTicks = 0;
            travel(from);
            return;
        }
        Planet to = dest.planetOrEarth();
        int ticks = Travel.ticks(planet(), to, stats());
        Vec3 at = lanePosition(getUUID());
        java.util.List<Entity> riders = new java.util.ArrayList<>(getPassengers());
        for (Entity e : riders) e.stopRiding();
        SkylarkEntity moved = (SkylarkEntity) getType().create(lane);
        if (moved == null) throw new IllegalStateException("cannot create shuttle");
        moved.restoreFrom(this);
        moved.transitFrom = planet().id();
        moved.departure = blockPosition();
        moved.dockedAt = -1;
        moved.crew.addAll(crew);
        moved.moveTo(at.x, at.y, at.z, getYRot(), 0);
        moved.transitTicks = ticks;
        moved.entityData.set(JOURNEY, moved.transitFrom + "|" + ticks);
        moved.setState(State.TRANSIT);
        this.discard();
        lane.addFreshEntity(moved);
        for (Entity e : riders) {
            if (e instanceof ServerPlayer p) {
                p.teleportTo(lane, at.x, at.y, at.z, p.getYRot(), p.getXRot());
                p.startRiding(moved, true);
                ModNetwork.sendTransit(p, to, ticks);
                p.displayClientMessage(Component.translatable("message.starhaven.transit_started", to.displayName(),
                    Travel.duration(ticks)).withStyle(ChatFormatting.AQUA), false);
            }
        }
        Starhaven.LOG.info("[flight] {} crossing to {} ({} s, {} aboard)", getUUID(), to.id(), ticks / 20, riders.size());
    }

    /** End of the crossing: continue the same shuttle (and everyone aboard) at the destination. */
    private void travel(ServerLevel from) {
        Destination dest = destination();
        if (dest == null) dest = Destination.surface(planet());
        Planet to = dest.planetOrEarth();
        BlockPos leftFrom = Planets.isInterior(from) ? departure : blockPosition();
        Travel.Arrival arrival = Travel.arrive(from.getServer(), dest, shipClass(), landingSites.get(to.id()), leftFrom,
            getYRot(), this, foundingName.isEmpty() ? Stations.defaultName(SpaceData.get(from.getServer())) : foundingName);
        foundingName = "";
        ServerLevel target = arrival.level();
        java.util.List<Entity> riders = new java.util.ArrayList<>(getPassengers());
        for (Entity e : riders) {
            e.stopRiding();
            if (e instanceof ServerPlayer p && arrival.note() != null) p.displayClientMessage(arrival.note().copy().withStyle(ChatFormatting.AQUA), false);
        }
        SkylarkEntity arrived = (SkylarkEntity) getType().create(target);
        if (arrived == null) throw new IllegalStateException("cannot create shuttle");
        arrived.restoreFrom(this);
        arrived.transitFrom = "";
        arrived.entityData.set(JOURNEY, "");
        arrived.crew.addAll(crew);
        arrived.groundPos = arrival.ground();
        arrived.dockedAt = arrival.dock();
        arrived.moveTo(arrival.ground().x, arrival.ground().y + ARRIVAL_HEIGHT, arrival.ground().z, arrival.yaw(), 0);
        arrived.setState(State.ARRIVING);
        this.discard();
        Travel.holdArrival(target, arrival.ground());
        target.addFreshEntity(arrived);
        for (Entity e : riders) {
            if (e instanceof ServerPlayer p) {
                p.teleportTo(target, arrived.getX(), arrived.getY(), arrived.getZ(), p.getYRot(), p.getXRot());
                p.startRiding(arrived, true);
                p.displayClientMessage(Component.translatable("message.starhaven.transit_arriving", to.displayName()).withStyle(ChatFormatting.GREEN), true);
            }
        }
        Starhaven.LOG.info("[flight] shuttle arriving in {} at {} (dock {})", target.dimension().location(), arrival.ground(), arrival.dock());
    }

    private void touchDown(ServerLevel level) {
        setPos(groundPos);
        setState(State.LANDED);
        Planet here = planet();
        if (dockedAt < 0 && !Planets.isInterior(level)) landingSites.put(here.id(), blockPosition());
        level.playSound(null, blockPosition(), dockedAt >= 0 ? ModSounds.DOCKING_CLAMP : ModSounds.TOUCHDOWN, SoundSource.NEUTRAL, 2, 1f);
        com.starhaven.odyssey.Odysseys.shuttleSettled(this, level, dockedAt);
        ServerPlayer pilot = pilot();
        if (pilot != null) {
            Component where = dockedAt >= 0 && SpaceData.get(level.getServer()).dock(dockedAt) != null
                ? Component.literal(SpaceData.get(level.getServer()).dock(dockedAt).name) : here.displayName();
            pilot.displayClientMessage(Component.translatable(dockedAt >= 0 ? "message.starhaven.docked" : "message.starhaven.landed", where)
                .withStyle(ChatFormatting.GREEN), false);
            Hints.show(pilot, here == Planets.MOON ? "landed_moon" : here.orbit() ? "orbit" : "landed_earth");
            if (dockedAt >= 0) Hints.show(pilot, "docking");
            int back = Travel.fuelCost(stats(), here, Planets.EARTH);
            if (here != Planets.EARTH && fuel() < back) Hints.show(pilot, "fuel_warning");
            if (condition() < 40) {
                pilot.displayClientMessage(Component.translatable("message.starhaven.hull_low", condition()).withStyle(ChatFormatting.GOLD), false);
            }
        }
        Starhaven.LOG.info("[flight] landed in {} at {} with {} fuel (dock {})", level.dimension().location(), blockPosition(), fuel(), dockedAt);
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(DESTINATION, tag.getString("Destination"));
        entityData.set(CONDITION, tag.contains("Condition") ? tag.getInt("Condition") : 100);
        landingSites.clear();
        CompoundTag sites = tag.getCompound("LandingSites");
        for (String key : sites.getAllKeys()) NbtUtils.readBlockPos(sites, key).ifPresent(p -> landingSites.put(key, p));
        readSlots(tag.getList("Cargo", 10), cargo);
        readSlots(tag.getList("Upgrades", 10), upgrades);
        setFuel(tag.getInt("Fuel")); // after the upgrades (capacity)
        if (com.starhaven.data.DataVersions.read(tag) < com.starhaven.data.DataVersions.FINITE_OXYGEN) {
            // Ships from before Stage 4 had no reservoir: start them half full, once (no fatal surprise mid-trip).
            entityData.set(OXYGEN, oxygenCapacity() / 2);
            com.starhaven.data.DataVersions.log("ship " + getUUID(), 0, "cabin reservoir initialised to " + oxygen() + " O2");
        } else {
            entityData.set(OXYGEN, Math.max(0, tag.getInt("Oxygen")));
        }
        groundPos = new Vec3(tag.getDouble("GroundX"), tag.getDouble("GroundY"), tag.getDouble("GroundZ"));
        transitTicks = tag.getInt("TransitTicks");
        dockedAt = tag.contains("DockedAt") ? tag.getInt("DockedAt") : -1;
        foundingName = tag.getString("FoundingName");
        transitFrom = tag.getString("TransitFrom");
        departure = NbtUtils.readBlockPos(tag, "Departure").orElse(BlockPos.ZERO);
        State saved = State.values()[Math.max(0, Math.min(State.values().length - 1, tag.getInt("State")))];
        if (saved == State.FLYING || saved == State.DESCENDING) saved = State.LANDED;   // settles onto the ground below
        if (saved == State.TRANSIT && !transitFrom.isEmpty()) {
            // crossing the lane: the journey continues where it was (it only advances while someone aboard is online)
            setState(State.TRANSIT);
            entityData.set(STATE_TICKS, Math.max(0, tag.getInt("StateTicks")));
            entityData.set(JOURNEY, transitFrom + "|" + transitTicks);
        } else if (saved == State.LANDED || saved == State.LAUNCHING) {
            // A flight interrupted by a save/quit finishes as a landing where the shuttle was heading.
            setState(State.LANDED);
            if (saved == State.LAUNCHING && groundPos != Vec3.ZERO) setPos(groundPos);
        } else {
            setState(State.ARRIVING);
        }
    }

    private void readSlots(ListTag list, SimpleContainer into) {
        into.clearContent();
        for (net.minecraft.nbt.Tag t : list) {
            CompoundTag item = (CompoundTag) t;
            int slot = item.getByte("Slot") & 255;
            if (slot < into.getContainerSize()) {
                into.setItem(slot, ItemStack.parse(level().registryAccess(), item).orElse(ItemStack.EMPTY));
            }
        }
    }

    private ListTag writeSlots(SimpleContainer from) {
        ListTag items = new ListTag();
        for (int i = 0; i < from.getContainerSize(); i++) {
            ItemStack stack = from.getItem(i);
            if (stack.isEmpty()) continue;
            CompoundTag item = (CompoundTag) stack.save(level().registryAccess(), new CompoundTag());
            item.putByte("Slot", (byte) i);
            items.add(item);
        }
        return items;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Fuel", fuel());
        tag.putInt("Oxygen", oxygen());
        com.starhaven.data.DataVersions.write(tag);
        tag.putString("Destination", entityData.get(DESTINATION));
        tag.putInt("Condition", condition());
        CompoundTag sites = new CompoundTag();
        landingSites.forEach((k, v) -> sites.put(k, NbtUtils.writeBlockPos(v)));
        tag.put("LandingSites", sites);
        tag.put("Cargo", writeSlots(cargo));
        tag.put("Upgrades", writeSlots(upgrades));
        tag.putDouble("GroundX", groundPos.x);
        tag.putDouble("GroundY", groundPos.y);
        tag.putDouble("GroundZ", groundPos.z);
        tag.putInt("TransitTicks", transitTicks);
        tag.putInt("State", state().ordinal());
        tag.putInt("DockedAt", dockedAt);
        tag.putString("FoundingName", foundingName);
        tag.putString("TransitFrom", transitFrom);
        tag.put("Departure", NbtUtils.writeBlockPos(departure));
        tag.putInt("StateTicks", stateTicks());
    }

    @Override
    public boolean shouldBeSaved() {
        return !isRemoved();
    }
}
