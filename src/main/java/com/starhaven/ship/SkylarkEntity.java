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
    /** Climb after lift-off (Stage 7K: the hold-down while thrust builds comes first, see {@link #HOLD_TICKS}). */
    public static final int ASCENT_TICKS = 110;
    /** Stage 7K: the countdown before ignition (five seconds; the pilot can abort until it reaches zero). */
    public static final int COUNTDOWN_TICKS = 100;
    /** Stage 7K: engines lit, clamps holding, thrust building before the ship rises. */
    public static final int HOLD_TICKS = 30;
    public static final int DESCENT_TICKS = 150;
    public static final double ARRIVAL_HEIGHT = 90;

    /**
     * FLYING (Stage 5 manual local flight) is retired since Stage 7K: never entered, and a ship saved in it is set down
     * on load. DESCENDING: a server-driven set-down (end of ground maneuvering, the Docking Port's hop onto its pad, a
     * ship from an older world that was flying). COUNTDOWN (7K): the launch countdown, the pilot may abort. MANEUVER
     * (7K): ground maneuvering, a slow server-driven hover near the landing spot. Ordinals are saved: append only.
     */
    public enum State { LANDED, LAUNCHING, TRANSIT, ARRIVING, FLYING, DESCENDING, COUNTDOWN, MANEUVER }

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
    /** Stage 7K: the centre of the ground-maneuvering area (the last real landing spot), for the pilot's HUD. */
    private static final EntityDataAccessor<BlockPos> ANCHOR = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.BLOCK_POS);
    /** Stage 7K: why the last maneuvering move was refused (a {@link Maneuvering.Limit} ordinal), for the HUD. */
    private static final EntityDataAccessor<Integer> LIMIT = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    /** Stage 7J: clamped at a station dock or an Odyssey bay (dockedAt is server data), for the docking clamps. */
    private static final EntityDataAccessor<Boolean> DOCKED = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.BOOLEAN);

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
        builder.define(ANCHOR, BlockPos.ZERO);
        builder.define(LIMIT, 0);
        builder.define(DOCKED, false);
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

    /** Ticks after touchdown that count as the {@link FlightPhase#TOUCHDOWN} phase (gear settling, dust). */
    public static final int TOUCHDOWN_TICKS = 20;

    /**
     * Stage 7K: the visible flight phase, for animations, effects and sound (the ship asset spec refers to these names).
     * Derived from the synced {@link State} and its synced tick count, so the server and every client agree; with
     * {@link #phaseProgress} (0..1 through the phase). Names are a contract: do not rename.
     * <ul>
     *   <li>PARKED: on the ground, a pad or station-keeping in an orbit; engines off.</li>
     *   <li>COUNTDOWN: the launch countdown ({@link #COUNTDOWN_TICKS}); the pilot may abort; igniters vent in the last second.</li>
     *   <li>IGNITION: engines lit, clamps holding the ship down while thrust builds ({@link #HOLD_TICKS}).</li>
     *   <li>LIFTOFF: the climb ({@link #ASCENT_TICKS}): slow at first, accelerating, gear retracting, the gentle pitch-over.</li>
     *   <li>CRUISE: crossing the transit lane (journeys and local trips alike); progress over the crossing.</li>
     *   <li>DESCENT_BURN: the automated landing ({@link #DESCENT_TICKS}): braking burn from 90 blocks, gear out, dust near the ground.</li>
     *   <li>TOUCHDOWN: the first {@link #TOUCHDOWN_TICKS} on the ground after a landing (gear compressing, dust burst).</li>
     *   <li>HOVER: ground maneuvering, a low hover on light thrust, gear out.</li>
     *   <li>SETTLING: setting down from a hover (or onto a pad), slow and straight.</li>
     * </ul>
     */
    public enum FlightPhase { PARKED, COUNTDOWN, IGNITION, LIFTOFF, CRUISE, DESCENT_BURN, TOUCHDOWN, HOVER, SETTLING }

    public FlightPhase flightPhase() {
        int t = stateTicks();
        return switch (state()) {
            case LANDED -> t < TOUCHDOWN_TICKS && tickCount > t + 5 ? FlightPhase.TOUCHDOWN : FlightPhase.PARKED;
            case COUNTDOWN -> FlightPhase.COUNTDOWN;
            case LAUNCHING -> t < HOLD_TICKS ? FlightPhase.IGNITION : FlightPhase.LIFTOFF;
            case TRANSIT -> FlightPhase.CRUISE;
            case ARRIVING -> FlightPhase.DESCENT_BURN;
            case MANEUVER -> FlightPhase.HOVER;
            case DESCENDING, FLYING -> FlightPhase.SETTLING;
        };
    }

    /** How far through its {@link #flightPhase()} the ship is, 0..1 (HOVER, SETTLING and PARKED: always 0). */
    public float phaseProgress(float partial) {
        float t = stateTicks() + partial;
        float p = switch (flightPhase()) {
            case COUNTDOWN -> t / COUNTDOWN_TICKS;
            case IGNITION -> t / HOLD_TICKS;
            case LIFTOFF -> (t - HOLD_TICKS) / ASCENT_TICKS;
            case CRUISE -> t / Math.max(1, journeyTicks());
            case DESCENT_BURN -> t / DESCENT_TICKS;
            case TOUCHDOWN -> t / TOUCHDOWN_TICKS;
            default -> 0f;
        };
        return Mth.clamp(p, 0f, 1f);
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

    /** Clamped at a dock (on clients from the synced flag; the server keeps it in step with dockedAt every tick). */
    public boolean docked() {
        return level().isClientSide() ? entityData.get(DOCKED) : dockedAt >= 0;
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
    /** Stage 7K: ticks after a reload during which crew members who come back (not riding) are seated again. */
    private int reboard;
    private final java.util.Set<java.util.UUID> reboarding = new java.util.HashSet<>();

    @Nullable
    public Destination destination() {
        return Destination.decode(entityData.get(DESTINATION));
    }

    private void setState(State state) {
        State old = state();
        entityData.set(STATE, state.ordinal());
        entityData.set(STATE_TICKS, 0);
        // Stage 7K: the server moves the ship in every state (ground maneuvering included: the pilot's client only
        // sends the held keys), so control is never handed to a client and no client keeps a stale position base.
        // Entering and leaving maneuvering still sends the absolute position once (Hotfix 0.5.1, see TrackerSync),
        // so every copy starts and ends the hover from exactly the server's spot. FLYING is a retired Stage 5 state.
        boolean hover = old == State.FLYING || state == State.FLYING || old == State.MANEUVER || state == State.MANEUVER;
        if (old != state && hover && !level().isClientSide()) {
            syncPilot();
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
        if (key == STATE && level().isClientSide()) {
            // the server moves the ship in every state (7K): no client momentum, ever
            setDeltaMovement(Vec3.ZERO);
            State now = state();
            if (now == State.LANDED && (lastClientState == State.ARRIVING || lastClientState == State.DESCENDING)) {
                touchdownAt = tickCount;
                touchdownDust();
            }
            lastClientState = now;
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
        forward -= c.drawnOffset();       // Stage 7J: the hull is drawn centred on the pad, the seats move with it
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

    /** Nose-up pitch in degrees for a flight phase (the renderer draws exactly this): a gentle pitch-over after lift-off. */
    public static float flightPitch(State state, float ticks, double maxPitch) {
        return flightPitch(state, ticks, maxPitch, HOLD_TICKS);
    }

    /** The launch pitch-over after a hold-down of {@code hold} ticks (a Wayfarer shell has none). */
    public static float flightPitch(State state, float ticks, double maxPitch, int hold) {
        if (state != State.LAUNCHING || maxPitch == 0) return 0;
        // a gentle pitch-over: it starts once the ship is clear of the ground and eases in and out
        float k = Mth.clamp((ticks - hold - 30) / 60f, 0, 1);
        return (float) (maxPitch * k * k * (3 - 2 * k));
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
        return departureProblem(to);
    }

    /** What it costs to leave for {@code to} (a local trip's or a journey's fuel; 0 if it is not a valid choice). */
    public int departureCost(Destination to) {
        if (!(level() instanceof ServerLevel server)) return 0;
        LocalTrips.Trip trip = LocalTrips.trip(this, to);
        if (trip != null) return trip.fuel();
        Travel.Option option = Travel.validate(server.getServer(), travelInfo(), to);
        return option == null ? 0 : option.fuel();
    }

    /** Why the ship cannot leave for {@code to} from where it stands (the countdown checks again at zero), or null. */
    @Nullable
    public Component departureProblem(Destination to) {
        if (!(level() instanceof ServerLevel server)) return null;
        LocalTrips.Trip trip = LocalTrips.trip(this, to);
        if (trip != null) {
            if (trip.problem() != null) return trip.problem();
        } else {
            if (to.region() != null) return Component.translatable("trip.starhaven.region_not_here");
            Travel.Option option = Travel.validate(server.getServer(), travelInfo(), to);
            if (option == null) return Component.translatable("nav.starhaven.unavailable");
            if (option.problem() != null) return option.problem();
        }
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
        LocalTrips.Kind local = LocalTrips.kind(this, to);
        LocalTrips.Trip trip = local == null ? null : LocalTrips.trip(this, to);
        Travel.Option option = trip == null && level() instanceof ServerLevel server ? Travel.validate(server.getServer(), travelInfo(), to) : null;
        int cost = trip != null ? trip.fuel() : option == null ? 0 : option.fuel();
        tripTicks = trip != null ? trip.ticks() : 0;
        tripKind = local == null ? 0 : switch (local) { case PAD -> 1; case REGION -> 2; case WRECK -> 3; };
        setFuel(fuel() - cost);
        launchFuel = cost;
        if (option != null) {   // Stage 6D: first fusion journey (a Condor pays its containment as fuel, already in the cost)
            java.util.List<net.minecraft.server.level.ServerPlayer> riders = new java.util.ArrayList<>();
            for (Entity e : getPassengers()) if (e instanceof net.minecraft.server.level.ServerPlayer p) riders.add(p);
            com.starhaven.propulsion.PropulsionEvents.departed(riders, stats(), planet(), to.planetOrEarth(), 0);
        }
        setCondition(condition() - (local == LocalTrips.Kind.PAD || local == LocalTrips.Kind.WRECK ? 1 : stats().wear(planet())));   // a short hop barely wears the hull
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
        reservedFuel = 0;
        groundPos = position();
        if (crew.isEmpty()) for (Entity e : getPassengers()) crew.add(e.getUUID());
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

    // ------------------------------------------------------------------ Stage 7K: countdown, ground maneuvering, set-down

    /** Fuel held back for the launch the countdown leads to (given back if it is aborted, or the world closes). */
    private int reservedFuel;
    /** The last real landing spot (a journey's, a trip's or the first touchdown): maneuvering stays near it. */
    @Nullable private Vec3 parkAnchor;
    /** Lane time of a local trip (landing-pad trip or repositioning); 0 for an ordinary journey. */
    private int tripTicks;
    /** 0 an ordinary journey, 1 a landing-pad trip, 2 orbital repositioning (for the arrival's advancement). */
    private int tripKind;
    /** Fuel this launch spent, until the ship reaches the lane: a lift-off cut short by a restart gives it back. */
    private int launchFuel;
    /** The pilot's held keys while maneuvering (server), and the game time they were last heard. */
    private float inForward, inStrafe, inTurn;
    private long inputAt = -100;
    private Vec3 maneuverVelocity = Vec3.ZERO;
    /** Where a ship from an older world that was airborne sets down (dry ground found on its first tick), or null. */
    @Nullable private Vec3 settleTarget;
    private boolean needsSafeSite;
    private double fuelDebt;
    /** Pad a set-down (or the Docking Port's hop) lines up with, or -1. */
    private int autoLandDock = -1;
    /** Client: tick of the last touchdown (a short camera thump), and the state seen last. */
    private int touchdownAt = -100;
    private State lastClientState = State.LANDED;

    /** Fuel the short autopilot hop from beside a pad onto it costs (asked from the pad's Docking Port). */
    public static final int TAXI_FUEL = 5;

    /** Where ground maneuvering is centred (synced for the HUD). */
    public BlockPos maneuverAnchor() {
        return entityData.get(ANCHOR);
    }

    /** Why the last maneuvering move was refused (synced for the HUD). */
    public Maneuvering.Limit maneuverLimit() {
        int i = entityData.get(LIMIT);
        return Maneuvering.Limit.values()[Math.max(0, Math.min(Maneuvering.Limit.values().length - 1, i))];
    }

    /** Planet id of the lane crossing (for {@link LocalTrips}; empty when not crossing). */
    String transitFromForTrips() {
        return transitFrom;
    }

    /** The countdown or the flight it leads to has begun (for tests and the HUD). */
    public boolean departing() {
        return state() == State.COUNTDOWN || state() == State.LAUNCHING;
    }

    /** Fuel held back by a running countdown (for tests). */
    public int reservedFuel() {
        return reservedFuel;
    }

    /** Server: the last real landing spot, or null if the ship has not landed since it was built. */
    @Nullable
    public Vec3 parkAnchor() {
        return parkAnchor;
    }

    /**
     * Camera shake strength (0..1) felt aboard or near the ship this frame: building through the hold-down, easing off
     * through the climb, the descent burn, the touchdown thump. The client scales it by the reduced-motion setting.
     */
    public float shake(float partial) {
        float t = stateTicks() + partial;
        return switch (state()) {
            case COUNTDOWN -> t > COUNTDOWN_TICKS - 12 ? 0.08f : 0f;
            case LAUNCHING -> t < HOLD_TICKS ? 0.15f + 0.65f * t / HOLD_TICKS : (float) Math.max(0.15, 0.8 - (t - HOLD_TICKS) / 120.0);
            case ARRIVING -> t > DESCENT_TICKS - 40 ? 0.3f : 0.1f;
            case MANEUVER, DESCENDING -> 0.03f;
            case LANDED -> {
                float a = tickCount + partial - touchdownAt;
                yield a >= 0 && a < 10 ? 0.6f * (1 - a / 10f) : 0f;
            }
            default -> 0f;
        };
    }

    /** Server, from the pilot's client: the keys held for ground maneuvering (forward, slide, turn; each -1..1). */
    public void maneuverInput(ServerPlayer player, float forward, float strafe, float turn) {
        if (getFirstPassenger() != player || state() != State.MANEUVER) return;
        inForward = Mth.clamp(forward, -1, 1);
        inStrafe = Mth.clamp(strafe, -1, 1);
        inTurn = Mth.clamp(turn, -1, 1);
        inputAt = level().getGameTime();
    }

    /** Why ground maneuvering cannot start now, or null. */
    @Nullable
    public Component maneuverProblem() {
        if (state() != State.LANDED) return Component.translatable("cockpit.starhaven.in_flight");
        if (!(level() instanceof ServerLevel level)) return null;
        if (Planets.isInterior(level)) {
            var carrier = transitFrom.isEmpty() ? com.starhaven.odyssey.Odysseys.at(level, blockPosition()) : null;
            if (carrier == null) return Component.translatable("message.starhaven.maneuver_not_here");
            Component sealed = com.starhaven.odyssey.Odysseys.hangarProblem(this);
            if (sealed != null) return sealed;
        }
        if (fuel() < Maneuvering.MIN_FUEL) return Component.translatable("message.starhaven.maneuver_low_fuel", fuel());
        return null;
    }

    /** Server: lift a little and start ground maneuvering (the pilot's "maneuver" key). Returns why not, or null. */
    @Nullable
    public Component startManeuver(@Nullable ServerPlayer player) {
        Component why = maneuverProblem();
        if (why != null) return why;
        // the area is centred on the last real landing; a ship never landed since it was built starts one here
        if (parkAnchor == null || position().distanceToSqr(parkAnchor.x, getY(), parkAnchor.z) > 4.0 * Maneuvering.RADIUS * Maneuvering.RADIUS) {
            parkAnchor = position();
        }
        entityData.set(ANCHOR, BlockPos.containing(parkAnchor));
        entityData.set(LIMIT, 0);
        maneuverVelocity = Vec3.ZERO;
        inputAt = -100;
        autoLandDock = -1;
        settleTarget = null;
        dockedAt = -1;
        setState(State.MANEUVER);
        level().playSound(null, blockPosition(), ModSounds.SHIP_ENGINE_START, SoundSource.NEUTRAL, 1.0f, 1.2f);
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.starhaven.maneuver_started",
                Component.keybind("key.starhaven.takeoff")).withStyle(ChatFormatting.AQUA), true);
            Hints.show(player, "local_flight");
            com.starhaven.advancement.Milestones.award(player, "local_flight");
        }
        return null;
    }

    /** Server: one tick of ground maneuvering (see {@link Maneuvering} for every rule). */
    private void maneuverTick(ServerLevel level) {
        if (pilot() == null) {   // nobody at the controls: set down where it is
            setDown(null);
            return;
        }
        if (fuel() <= 0) {
            for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("message.starhaven.flight_no_fuel").withStyle(ChatFormatting.RED), false);
            }
            setDown(null);
            return;
        }
        Vec3 anchor = parkAnchor == null ? position() : parkAnchor;
        boolean fresh = level.getGameTime() - inputAt <= 6;
        float f = fresh ? inForward : 0, st = fresh ? inStrafe : 0, turn = fresh ? inTurn : 0;
        boolean orbit = Planets.isOrbit(level);
        ShipClass c = shipClass();
        double[] groundNow = orbit ? null : Maneuvering.ground(level, position(), getYRot(), c, getY() + 0.5);
        Maneuvering.Limit limit = Maneuvering.Limit.NONE;
        if (turn != 0) {
            float yaw = getYRot() - turn * Maneuvering.TURN;
            Maneuvering.Limit l = Maneuvering.check(this, position(), yaw, groundNow, anchor);
            if (l == Maneuvering.Limit.NONE) setYRot(yaw);
            else limit = l;
        }
        float r = getYRot() * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(r), 0, Mth.cos(r)), side = new Vec3(Mth.cos(r), 0, Mth.sin(r));
        Vec3 want = fwd.scale(f).add(side.scale(st));
        if (want.lengthSqr() > 1) want = want.normalize();
        Vec3 v = maneuverVelocity.scale(0.7).add(want.scale(Maneuvering.SPEED * 0.3));
        if (v.lengthSqr() < 1e-6) v = Vec3.ZERO;
        double nx = getX(), nz = getZ();
        if (v.x != 0) {
            Maneuvering.Limit l = Maneuvering.check(this, new Vec3(nx + v.x, getY(), nz), getYRot(), groundNow, anchor);
            if (l == Maneuvering.Limit.NONE) nx += v.x;
            else {
                limit = l;
                v = new Vec3(0, 0, v.z);
            }
        }
        if (v.z != 0) {
            Maneuvering.Limit l = Maneuvering.check(this, new Vec3(nx, getY(), nz + v.z), getYRot(), groundNow, anchor);
            if (l == Maneuvering.Limit.NONE) nz += v.z;
            else {
                limit = l;
                v = new Vec3(v.x, 0, 0);
            }
        }
        maneuverVelocity = v;
        double ny = getY();
        if (!orbit) {   // the height follows the ground under the hull: no free vertical movement
            double[] g = Maneuvering.ground(level, new Vec3(nx, ny, nz), getYRot(), c, Math.max(ny, groundNow == null ? ny : groundNow[0]) + 0.5);
            if (g != null && g[0] > Double.NEGATIVE_INFINITY) {
                double target = g[0] + Maneuvering.HOVER;
                ny += Mth.clamp(target - ny, -0.08, 0.1);
                ny = Mth.clamp(ny, g[0] + 0.15, g[0] + Maneuvering.MAX_HOVER);
            }
        }
        setPos(nx, ny, nz);
        hangarClamp();
        if (entityData.get(LIMIT) != limit.ordinal() && (limit != Maneuvering.Limit.NONE || want.lengthSqr() > 0 || turn != 0)) {
            entityData.set(LIMIT, limit.ordinal());
        }
        double moved = Math.sqrt((getX() - xo) * (getX() - xo) + (getZ() - zo) * (getZ() - zo));
        double factor = stats().has(com.starhaven.space.Upgrade.EFFICIENT_ENGINE) ? 0.8 : 1.0;
        fuelDebt += (Maneuvering.HOVER_FUEL_PER_SECOND + Maneuvering.MOVE_FUEL_PER_SECOND * Math.min(1, moved / Maneuvering.SPEED)) * factor / 20.0;
        if (fuelDebt >= 1) {
            int whole = (int) fuelDebt;
            fuelDebt -= whole;
            setFuel(fuel() - whole);
        }
        if (tickCount % 40 == 0) level.playSound(null, blockPosition(), ModSounds.SHIP_HOVER, SoundSource.NEUTRAL, 0.6f, 1.0f);
    }

    /** Stage 6: a ship moving inside an Odyssey's hangar stays inside the hangar (and the open field above it). */
    private void hangarClamp() {
        if (!Planets.isInterior(level()) || getX() < 0) return;
        BlockPos origin = new BlockPos(Math.floorDiv((int) Math.floor(getX()), 128) * 128, 64, 0);
        AABB box = com.starhaven.odyssey.Odysseys.flightBox(origin);
        double x = Mth.clamp(getX(), box.minX, box.maxX), y = Mth.clamp(getY(), box.minY, box.maxY), z = Mth.clamp(getZ(), box.minZ, box.maxZ);
        if (x != getX() || y != getY() || z != getZ()) setPos(x, y, z);
    }

    /**
     * Server: end ground maneuvering. Over a pad you may use (within 2.5 blocks of its parking spot) the ship lines up
     * and docks on it precisely; anywhere else it settles straight down.
     */
    public void setDown(@Nullable ServerPlayer by) {
        if (state() != State.MANEUVER || !(level() instanceof ServerLevel level)) return;
        com.starhaven.space.Dock best = null;
        double bestD = 2.5 * 2.5;
        var carrier = Planets.isInterior(level) ? com.starhaven.odyssey.Odysseys.at(level, blockPosition()) : null;
        for (com.starhaven.space.Dock d : SpaceData.get(level.getServer()).docks()) {
            if (!d.dimension.equals(level.dimension()) || (by != null && !d.allows(by))) continue;
            if (Planets.isInterior(level) && (carrier == null || d.vessel != carrier.id)) continue;
            Vec3 park = com.starhaven.space.Docks.park(d.pos, d.facing, shipClass());
            double dx = park.x - getX(), dz = park.z - getZ(), dist = dx * dx + dz * dz;
            if (dist < bestD && Math.abs(park.y - getY()) < 4 && com.starhaven.space.Docks.padClear(level, d, shipClass(), this)) {
                best = d;
                bestD = dist;
            }
        }
        autoLandDock = best == null ? -1 : best.id;
        settleTarget = null;
        maneuverVelocity = Vec3.ZERO;
        setState(State.DESCENDING);
        if (by != null) {
            by.displayClientMessage((best != null ? Component.translatable("message.starhaven.autoland", best.name)
                : Component.translatable("message.starhaven.landing_here")).withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** Server-driven set-down: onto a pad (lined up and turned to its parking direction), to safe ground, or straight down. */
    private void descendServer(ServerLevel level) {
        if (needsSafeSite) {
            needsSafeSite = false;
            findSafeSite(level);
        }
        Vec3 target = settleTarget;
        float targetYaw = getYRot();
        com.starhaven.space.Dock dock = autoLandDock >= 0 ? SpaceData.get(level.getServer()).dock(autoLandDock) : null;
        if (dock != null) {
            target = com.starhaven.space.Docks.park(dock.pos, dock.facing, shipClass());
            targetYaw = com.starhaven.space.Docks.parkYaw(dock.facing);
        }
        if (target == null && Planets.isOrbit(level)) {   // no ground in an orbit: hold position here
            settle(level, -1);
            return;
        }
        if (target != null) {
            Vec3 d = target.subtract(position());
            double h = d.horizontalDistance();
            setYRot(Mth.approachDegrees(getYRot(), targetYaw, 4f));
            if (h > 0.05) {
                // line up above the spot (a hop from further away climbs a little to clear the ground), then come down
                double climb = h > 3 ? Math.max(0, Math.min(0.2, target.y + 6 - getY())) : 0;
                Vec3 step = new Vec3(d.x, 0, d.z).normalize().scale(Math.min(h, Mth.clamp(h * 0.2, 0.06, 0.6)));
                setPos(getX() + step.x, getY() + climb, getZ() + step.z);
            } else {
                double dy = target.y - getY();
                setPos(target.x, getY() + Mth.clamp(dy, -0.1, 0.1), target.z);
                if (Math.abs(dy) <= 0.1 && Math.abs(Mth.wrapDegrees(getYRot() - targetYaw)) < 0.5) {
                    setPos(target);
                    setYRot(targetYaw);
                    settle(level, dock == null ? -1 : dock.id);
                }
            }
            return;
        }
        // straight down: quickly from high up, gently for the last blocks
        double g = Maneuvering.groundBelow(level, getX(), getZ(), getY());
        if (onSolidGround() || getY() <= level.getMinBuildHeight()) {
            if (Double.isFinite(g) && getY() > g && getY() - g < 0.5) setPos(getX(), g, getZ());   // rest on it, no gap
            settle(level, -1);
            return;
        }
        double above = Double.isFinite(g) ? getY() - g : 99;
        double ny = getY() - (above > 4 ? 0.25 : 0.08);
        if (Double.isFinite(g) && ny <= g) {
            setPos(getX(), g, getZ());
            settle(level, -1);
            return;
        }
        setPos(getX(), ny, getZ());
    }

    /** A ship set down by the 7K migration: over water, lava or nothing, it first moves above dry ground nearby. */
    private void findSafeSite(ServerLevel level) {
        if (Planets.isOrbit(level) || Planets.isInterior(level)) return;
        int x = getBlockX(), z = getBlockZ();
        for (int y = getBlockY(); y >= level.getMinBuildHeight(); y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!level.getFluidState(p).isEmpty() || level.getBlockState(p).is(com.starhaven.registry.ModBlocks.LIQUID_METHANE)) break;
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return;   // dry ground below: straight down is safe
        }
        BlockPos site = LandingSites.find(level, null, blockPosition());
        settleTarget = Vec3.atBottomCenterOf(site);
        Starhaven.LOG.info("[flight] {} sets down on dry ground at {} (it was over water or empty space)", getUUID(), site.toShortString());
    }

    /** Ends a set-down on the ground (or on a pad). */
    private void settle(ServerLevel level, int dock) {
        setDeltaMovement(Vec3.ZERO);
        dockedAt = dock;
        autoLandDock = -1;
        settleTarget = null;
        entityData.set(LIMIT, 0);
        setState(State.LANDED);
        if (parkAnchor == null) parkAnchor = position();
        if (dock < 0 && !Planets.isInterior(level)) landingSites.put(planet().id(), blockPosition());
        level.playSound(null, blockPosition(), dock >= 0 ? ModSounds.DOCKING_CLAMP : ModSounds.TOUCHDOWN, SoundSource.NEUTRAL, 1.0f, 1.1f);
        com.starhaven.odyssey.Odysseys.shuttleSettled(this, level, dock);
        establishPad(level, dock);
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) {
            var d = dock >= 0 ? SpaceData.get(level.getServer()).dock(dock) : null;
            p.displayClientMessage(Component.translatable(d != null ? "message.starhaven.flight_docked" : "message.starhaven.flight_landed",
                d == null ? "" : d.name, fuel()).withStyle(ChatFormatting.GREEN), true);
        }
    }

    /** Landing on a planet's pad with players aboard establishes it for them (they have been there). */
    private void establishPad(ServerLevel level, int dock) {
        var d = dock >= 0 ? SpaceData.get(level.getServer()).dock(dock) : null;
        if (d == null || d.vessel >= 0 || Planets.isOrbit(level) || Planets.isInterior(level)) return;
        boolean changed = false;
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p && d.allows(p)) changed |= d.established.add(p.getUUID());
        if (changed) SpaceData.get(level.getServer()).touch();
    }

    /**
     * Stage 5: a ship that landed beside a pad hops onto it (asked from the pad's Docking Port). It lifts off, lines up
     * above the pad and settles onto it, like a set-down. Costs {@link #TAXI_FUEL} fuel.
     */
    @Nullable
    public Component taxiTo(com.starhaven.space.Dock dock) {
        if (state() != State.LANDED) return Component.translatable("dock.starhaven.taxi_not_landed");
        if (fuel() < TAXI_FUEL) return Component.translatable("dock.starhaven.taxi_no_fuel", TAXI_FUEL);
        setFuel(fuel() - TAXI_FUEL);
        dockedAt = -1;
        autoLandDock = dock.id;
        settleTarget = null;
        setPos(getX(), getY() + 0.6, getZ());
        setState(State.DESCENDING);
        level().playSound(null, blockPosition(), ModSounds.LAUNCH_IGNITION, SoundSource.NEUTRAL, 0.8f, 1.5f);
        return null;
    }

    /**
     * A pilot's ship key, validated here on the server. "maneuver" (G by default) starts ground maneuvering when landed,
     * sets the ship down while maneuvering and aborts a running countdown. Stage 5's "takeoff"/"land" (manual local
     * flight) no longer exist: an older client's request is ignored.
     */
    public void command(ServerPlayer player, String cmd) {
        if (getFirstPassenger() != player || !(level() instanceof ServerLevel)) return;
        switch (cmd) {
            case "maneuver" -> {
                switch (state()) {
                    case LANDED -> {
                        Component why = startManeuver(player);
                        if (why != null) player.displayClientMessage(why.copy().withStyle(ChatFormatting.GOLD), true);
                    }
                    case MANEUVER -> setDown(player);
                    case COUNTDOWN -> abortCountdown(Component.translatable("message.starhaven.countdown_aborted"));
                    default -> { }
                }
            }
            case "setdown" -> setDown(player);
            case "abort" -> {
                if (state() == State.COUNTDOWN) abortCountdown(Component.translatable("message.starhaven.countdown_aborted"));
            }
            default -> { }
        }
    }

    // ---- the launch countdown

    /**
     * Server: starts the countdown to a validated departure (Navigation's Launch). The fuel is held back now, so what
     * Navigation showed is what the trip costs; it is all given back if the countdown is aborted.
     */
    @Nullable
    public Component beginLaunch(Destination to) {
        Component problem = launchProblem(to);
        if (problem != null) return problem;
        if (!(level() instanceof ServerLevel level)) return null;
        if (to.wreck() >= 0) {   // a sighted derelict: the spot beside it comes from the server's record, not the client
            LocalTrips.Trip wreckTrip = LocalTrips.trip(this, to);
            if (wreckTrip != null) to = wreckTrip.destination();
        } else if (to.region() != null && Planets.isOrbit(level)) to = Destination.region(planet(), to.region().atY(getBlockY()));
        int cost = departureCost(to);
        setFuel(fuel() - cost);
        reservedFuel = cost;
        entityData.set(DESTINATION, to.encode());
        crew.clear();
        for (Entity e : getPassengers()) crew.add(e.getUUID());
        groundPos = position();
        if (to.region() != null && !Planets.isOrbit(level)) LocalTrips.prepareSurvey(level, to.region());
        setState(State.COUNTDOWN);
        for (ServerPlayer p : level.players()) {
            if (p.containerMenu instanceof CockpitMenu menu && menu.isFor(this)) p.closeContainer();
        }
        level.playSound(null, blockPosition(), ModSounds.SHIP_NAV_BEEP, SoundSource.NEUTRAL, 1.2f, 0.9f);
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) {
            p.displayClientMessage(Component.translatable("message.starhaven.countdown_started", COUNTDOWN_TICKS / 20,
                Component.keybind("key.starhaven.takeoff")).withStyle(ChatFormatting.AQUA), true);
            Hints.show(p, "launch_countdown");
        }
        Starhaven.LOG.info("[flight] {} countdown to {} ({} fuel held back)", getUUID(), to.encode(), cost);
        return null;
    }

    private void countdownTick(ServerLevel level, int t) {
        if (pilot() == null) {
            abortCountdown(Component.translatable("message.starhaven.countdown_no_pilot"));
            return;
        }
        if (t % 20 == 0 && t < COUNTDOWN_TICKS) {
            level.playSound(null, blockPosition(), ModSounds.SHIP_NAV_BEEP, SoundSource.NEUTRAL, 1.2f, 0.9f + t / 250f);
        }
        if (t == COUNTDOWN_TICKS - 12) level.playSound(null, blockPosition(), ModSounds.SHIP_ENGINE_START, SoundSource.NEUTRAL, 1.5f, 0.8f);
        if (t >= COUNTDOWN_TICKS) ignite(level);
    }

    /** Zero: the last checks (the repositioning survey included), then ignition - or an abort with nothing spent. */
    private void ignite(ServerLevel level) {
        Destination to = destination();
        setFuel(fuel() + reservedFuel);
        reservedFuel = 0;
        Component problem = to == null ? Component.translatable("nav.starhaven.unavailable") : departureProblem(to);
        if (problem == null && to.region() != null) {
            com.starhaven.space.KnownWreck wreck = to.wreck() >= 0 ? SpaceData.get(level.getServer()).wreck(to.wreck()) : null;
            BlockPos site = wreck != null ? Derelicts.parkSpot(level, wreck, shipClass(), this, position()) : null;
            if (site == null) site = LocalTrips.findSite(level, to.region(), shipClass(), this);
            if (site == null) problem = Component.translatable("trip.starhaven.no_site", to.region().getX(), to.region().getZ());
            else to = to.withRegion(site);
        }
        if (problem != null) {
            abortCountdown(problem);
            return;
        }
        launch(to);
    }

    /** Server: stop the countdown before ignition; the ship stays landed with every unit of fuel back in its tanks. */
    public void abortCountdown(Component why) {
        if (state() != State.COUNTDOWN) return;
        setFuel(fuel() + reservedFuel);
        reservedFuel = 0;
        entityData.set(DESTINATION, "");
        setState(State.LANDED);
        level().playSound(null, blockPosition(), ModSounds.SHIP_SHUTDOWN, SoundSource.NEUTRAL, 1.0f, 1.0f);
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) {
            p.displayClientMessage(why.copy().withStyle(ChatFormatting.GOLD), true);
        }
        Starhaven.LOG.info("[flight] {} countdown aborted: {}", getUUID(), why.getString());
    }

    @Override
    public void tick() {
        if (level().isClientSide()) tickLerp();
        super.tick();
        if (level().isClientSide()) {
            clientEffects();
            return;
        }
        entityData.set(DOCKED, dockedAt >= 0);              // Stage 7J: sent only when it changes
        boolean anyoneAboard = getPassengers().stream().anyMatch(e -> e instanceof Player);
        // a journey only advances while someone aboard is online (no offline travel); everything else just runs
        int t = state() == State.TRANSIT && !anyoneAboard ? stateTicks() : stateTicks() + 1;
        entityData.set(STATE_TICKS, t);
        ServerLevel level = (ServerLevel) level();
        switch (state()) {
            case LANDED -> {
                // settle if the ground was removed (in an orbit a ship keeps station where it is)
                if (!onSolidGround() && !Planets.isOrbit(level)) setPos(getX(), getY() - 0.25, getZ());
            }
            case FLYING -> {   // retired with Stage 7K (never entered): set down
                needsSafeSite = true;
                setState(State.DESCENDING);
            }
            case DESCENDING -> descendServer(level);
            case COUNTDOWN -> countdownTick(level, t);
            case MANEUVER -> maneuverTick(level);
            case LAUNCHING -> {
                if (t <= HOLD_TICKS) {
                    // ignition: engines lit, the clamps hold the ship while thrust builds
                    setPos(groundPos.x, groundPos.y, groundPos.z);
                    exhaust(level, 1 + t / 8);
                    if (t == 2) level.playSound(null, blockPosition(), ModSounds.AMBIENT_RUMBLE, SoundSource.NEUTRAL, 2.5f, 0.7f);
                    if (t == HOLD_TICKS) level.playSound(null, blockPosition(), ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 3, 0.85f);
                } else {
                    // lift-off: slow at first, then faster and faster
                    int a = t - HOLD_TICKS;
                    double speed = Math.min(2.2, 0.02 + a * 0.0016 * a / 10.0);
                    setPos(getX(), getY() + speed, getZ());
                    exhaust(level, 4);
                    if (a % 40 == 0) level.playSound(null, blockPosition(), ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 3, 0.9f);
                }
                if (t == 1 && crew.isEmpty()) {
                    for (Entity e : getPassengers()) crew.add(e.getUUID());
                }
                if (t >= HOLD_TICKS + ASCENT_TICKS) toLane(level);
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
                // the descent burn: fast high up, slowing all the way down to a gentle touchdown
                float progress = Math.min(1f, t / (float) DESCENT_TICKS);
                double eased = 1 - Math.pow(1 - progress, 2.2);
                setPos(groundPos.x, groundPos.y + ARRIVAL_HEIGHT * (1 - eased), groundPos.z);
                exhaust(level, t > DESCENT_TICKS - 50 ? 5 : 3);
                if (t % 40 == 1) level.playSound(null, blockPosition(), ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 2.5f, 1.0f);
                if (t == DESCENT_TICKS - 50) level.playSound(null, blockPosition(), ModSounds.SHIP_LANDING_GEAR, SoundSource.NEUTRAL, 1.5f, 1.0f);
                if (t >= DESCENT_TICKS) touchDown(level);
            }
        }
        State now = state();
        boolean underway = now == State.LAUNCHING || now == State.TRANSIT || now == State.ARRIVING || now == State.COUNTDOWN;
        if (reboard > 0) reboard--;
        if ((underway || reboard > 0) && getPassengers().size() < seats()) {
            // Never leave the shuttle mid-flight: put anyone of the crew who slipped out straight back into a seat. The
            // crew is saved with the ship (Stage 7K), so after a restart everyone who was aboard is seated again as they
            // log back in (pulled from where the server left them, up to 128 blocks away: an interrupted lift-off).
            // A ship from an older save has no crew list: then whoever stands at it (in the lane: everyone there).
            boolean fallback = crew.isEmpty() && (now == State.TRANSIT || now == State.ARRIVING);
            double range = fallback ? 4 : 128;
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(range))) {
                if (p.getVehicle() != null || p.isSpectator()) continue;
                boolean mine = fallback ? getPassengers().isEmpty() || Planets.isInterior(level)
                    : underway ? crew.contains(p.getUUID()) : reboarding.contains(p.getUUID());   // landed: once each
                if (!mine) continue;
                reboarding.remove(p.getUUID());
                p.fallDistance = 0;
                if (p.distanceToSqr(this) > 16) p.teleportTo(level, getX(), getY() + 0.5, getZ(), p.getYRot(), p.getXRot());
                p.startRiding(this, true);
                if (getPassengers().size() >= seats()) break;
            }
        }
    }

    /**
     * A copy made for a change of dimension (restoreFrom goes through the save data) is not a reload: the crew is
     * seated on board already, so nobody who steps out after the landing is pulled back into a seat.
     */
    private void notReloaded() {
        reboard = 0;
        reboarding.clear();
    }

    private boolean onSolidGround() {
        BlockPos below = BlockPos.containing(getX(), getY() - 0.1, getZ());
        return !level().getBlockState(below).getCollisionShape(level(), below).isEmpty() || getY() <= level().getMinBuildHeight();
    }

    private void exhaust(ServerLevel level, int count) {
        Vec3 back = new Vec3(0, 0.6, -shipClass().length / 2.0).yRot(-getYRot() * Mth.DEG_TO_RAD);
        level.sendParticles(ParticleTypes.FLAME, getX() + back.x, getY() + back.y, getZ() + back.z, count, 0.25, 0.1, 0.25, 0.02);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() + back.x, getY() - 0.4, getZ() + back.z, count, 0.5, 0.2, 0.5, 0.01);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() - 0.2, getZ(), Math.max(1, count / 2), 0.6, 0.05, 0.6, 0.01);
    }

    /**
     * Client: the launch and landing sequences (7K). Vapour from the igniters at the end of the countdown; at ignition
     * smoke rolling out across the ground while the thrust builds and through the first seconds of the climb; on the
     * descent burn dust blown out from under the hull near the ground; a little dust under a hovering ship.
     */
    private void clientEffects() {
        State s = state();
        int t = stateTicks();
        double ground = Maneuvering.groundBelow(level(), getX(), getZ(), getY() + 0.5);
        double above = Double.isFinite(ground) ? getY() - ground : 99;
        double r = Math.max(shipClass().width, shipClass().length) / 2.0;
        if (s == State.COUNTDOWN && t > COUNTDOWN_TICKS - 25) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.CLOUD, getX() + (random.nextDouble() - 0.5) * r, getY() + 0.1,
                    getZ() + (random.nextDouble() - 0.5) * r, (random.nextDouble() - 0.5) * 0.05, 0.01, (random.nextDouble() - 0.5) * 0.05);
            }
        }
        if (s == State.LAUNCHING) {
            if (t < HOLD_TICKS + 70 && above < 40) {
                // smoke rolling out across the ground, thicker as the thrust builds
                int n = t < HOLD_TICKS ? 2 + t / 5 : 8;
                double gy = Double.isFinite(ground) ? ground + 0.2 : getY();
                for (int i = 0; i < n; i++) {
                    double a = random.nextDouble() * Math.PI * 2, d = r * (0.4 + random.nextDouble() * 0.6), v = 0.18 + random.nextDouble() * 0.2;
                    level().addParticle(i % 3 == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD,
                        getX() + Math.cos(a) * d, gy, getZ() + Math.sin(a) * d, Math.cos(a) * v, 0.01 + random.nextDouble() * 0.03, Math.sin(a) * v);
                }
            }
            if (t < HOLD_TICKS) {
                for (int i = 0; i < 2 + t / 6; i++) {
                    level().addParticle(ParticleTypes.FLAME, getX() + (random.nextDouble() - 0.5) * r, getY() + 0.1,
                        getZ() + (random.nextDouble() - 0.5) * r, 0, -0.02, 0);
                }
            }
            for (int i = 0; i < 3; i++) {
                level().addParticle(ParticleTypes.CLOUD, getX() + (random.nextDouble() - 0.5) * 3, getY() - 0.3,
                    getZ() + (random.nextDouble() - 0.5) * 3, 0, -0.05, 0);
            }
        }
        if (s == State.ARRIVING) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.CLOUD, getX() + (random.nextDouble() - 0.5) * 3, getY() - 0.3,
                    getZ() + (random.nextDouble() - 0.5) * 3, 0, -0.08, 0);
            }
            if (above < 12) dustRing((int) Math.round(10 - above * 0.6), ground, r, 0.12 + (12 - above) * 0.02);
        }
        if ((s == State.MANEUVER || s == State.DESCENDING) && above < 4 && tickCount % 2 == 0) dustRing(2, ground, r, 0.08);
    }

    /** Client: dust blown out from under the hull ({@code n} puffs at ground level). */
    private void dustRing(int n, double ground, double r, double speed) {
        if (!Double.isFinite(ground) || n <= 0) return;
        BlockPos below = BlockPos.containing(getX(), ground - 0.5, getZ());
        var state = level().getBlockState(below);
        for (int i = 0; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2, d = r * (0.6 + random.nextDouble() * 0.5);
            double x = getX() + Math.cos(a) * d, z = getZ() + Math.sin(a) * d;
            if (!state.isAir() && i % 2 == 0) {
                level().addParticle(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, state), x, ground + 0.1, z,
                    Math.cos(a) * speed * 4, 0.1, Math.sin(a) * speed * 4);
            } else {
                level().addParticle(ParticleTypes.POOF, x, ground + 0.15, z, Math.cos(a) * speed, 0.01, Math.sin(a) * speed);
            }
        }
    }

    /** Client: the burst of dust at touchdown. */
    private void touchdownDust() {
        double ground = Maneuvering.groundBelow(level(), getX(), getZ(), getY() + 0.5);
        dustRing(24, ground, Math.max(shipClass().width, shipClass().length) / 2.0, 0.2);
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
        int ticks = tripTicks > 0 ? tripTicks : Travel.ticks(planet(), to, stats());
        Component tripName = null;   // Stage 7K: a pad trip or a repositioning says where on this world it goes
        if (tripKind == 1 && dest.dock() >= 0) {
            var d = SpaceData.get(from.getServer()).dock(dest.dock());
            tripName = Component.translatable("trip.starhaven.hop_started", d == null ? to.displayName() : Component.literal(d.name), Travel.duration(ticks));
        } else if (tripKind == 2 && dest.region() != null) {
            tripName = Component.translatable("trip.starhaven.reposition_started", dest.region().getX(), dest.region().getZ(), Travel.duration(ticks));
        } else if (tripKind == 3) {
            tripName = Component.translatable("trip.starhaven.wreck_started", dest.wreck(), Travel.duration(ticks));
        }
        launchFuel = 0;   // under way now: a restart from here on resumes the crossing
        Vec3 at = lanePosition(getUUID());
        java.util.List<Entity> riders = new java.util.ArrayList<>(getPassengers());
        for (Entity e : riders) e.stopRiding();
        SkylarkEntity moved = (SkylarkEntity) getType().create(lane);
        if (moved == null) throw new IllegalStateException("cannot create shuttle");
        moved.restoreFrom(this);
        moved.notReloaded();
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
                p.displayClientMessage((tripName != null ? tripName : Component.translatable("message.starhaven.transit_started", to.displayName(),
                    Travel.duration(ticks))).copy().withStyle(ChatFormatting.AQUA), false);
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
        arrived.notReloaded();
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
        for (java.util.UUID id : crew) {   // a crew member offline in the lane comes back beside the ship (LaneReturns)
            if (riders.stream().noneMatch(e -> e.getUUID().equals(id))) LaneReturns.record(from.getServer(), id, target.dimension(), BlockPos.containing(arrival.ground()));
        }
        Starhaven.LOG.info("[flight] shuttle arriving in {} at {} (dock {})", target.dimension().location(), arrival.ground(), arrival.dock());
    }

    private void touchDown(ServerLevel level) {
        setPos(groundPos);
        setState(State.LANDED);
        Planet here = planet();
        if (dockedAt < 0 && !Planets.isInterior(level)) landingSites.put(here.id(), blockPosition());
        parkAnchor = groundPos;   // a real landing: the centre of ground maneuvering from now on
        entityData.set(ANCHOR, BlockPos.containing(groundPos));
        establishPad(level, dockedAt);
        int kind = tripKind;
        tripKind = 0;
        tripTicks = 0;
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) {
            if (kind == 1) com.starhaven.advancement.Milestones.award(p, "pad_trip");
            if (kind == 2) com.starhaven.advancement.Milestones.award(p, "orbital_reposition");
            if (kind == 3) p.displayClientMessage(Component.translatable("trip.starhaven.wreck_arrived").withStyle(ChatFormatting.AQUA), false);
        }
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
        tripTicks = tag.getInt("TripTicks");
        tripKind = tag.getInt("TripKind");
        parkAnchor = tag.contains("ParkAnchorX") ? new Vec3(tag.getDouble("ParkAnchorX"), tag.getDouble("ParkAnchorY"), tag.getDouble("ParkAnchorZ")) : null;
        if (parkAnchor != null) entityData.set(ANCHOR, BlockPos.containing(parkAnchor));
        reservedFuel = 0;
        crew.clear();
        for (net.minecraft.nbt.Tag id : tag.getList("Crew", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) crew.add(NbtUtils.loadUUID(id));
        int version = com.starhaven.data.DataVersions.read(tag);
        reboarding.clear();
        reboarding.addAll(crew);
        if (!crew.isEmpty()) reboard = 600;   // saved under way: seat the crew again as they come back
        State saved = State.values()[Math.max(0, Math.min(State.values().length - 1, tag.getInt("State")))];
        if (saved == State.FLYING || saved == State.DESCENDING || saved == State.MANEUVER) {
            // Airborne near the ground when saved: set down safely (over water, lava or nothing: on dry ground nearby).
            // Stage 7K retired manual local flight: a ship an older world saved in it converts once, here.
            if (version < com.starhaven.data.DataVersions.NO_LOCAL_FLIGHT && saved == State.FLYING) {
                com.starhaven.data.DataVersions.log("ship " + getUUID(), version, "was in manual local flight at "
                    + blockPosition().toShortString() + ": local flight is retired, it sets down safely (fuel " + fuel() + ")");
            }
            autoLandDock = -1;
            settleTarget = null;
            needsSafeSite = true;
            setState(State.DESCENDING);
        } else if (saved == State.COUNTDOWN) {
            // the countdown never reached ignition: nothing was spent (the held-back fuel was saved in the tanks)
            entityData.set(DESTINATION, "");
            setState(State.LANDED);
        } else if (saved == State.TRANSIT && !transitFrom.isEmpty()) {
            // crossing the lane: the journey continues where it was (it only advances while someone aboard is online)
            setState(State.TRANSIT);
            entityData.set(STATE_TICKS, Math.max(0, tag.getInt("StateTicks")));
            entityData.set(JOURNEY, transitFrom + "|" + transitTicks);
        } else if (saved == State.LANDED || saved == State.LAUNCHING) {
            // A lift-off interrupted by a save/quit: back on the ground where it started. Stage 7K: with the fuel it
            // had spent (and a station kit it was carrying up) returned - the ship never left, so nothing is lost.
            setState(State.LANDED);
            if (saved == State.LAUNCHING && groundPos != Vec3.ZERO) setPos(groundPos);
            int spent = tag.getInt("LaunchFuel");
            if (saved == State.LAUNCHING && spent > 0) {
                setFuel(fuel() + spent);
                Destination was = Destination.decode(tag.getString("Destination"));
                if (was != null && was.newStation()) {
                    ItemStack kit = new ItemStack(ModItems.STATION_KIT);
                    if (!foundingName.isEmpty()) kit.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal(foundingName));
                    cargo.addItem(kit);
                }
                entityData.set(DESTINATION, "");
                Starhaven.LOG.info("[flight] {} lift-off interrupted by a restart: back on the ground, {} fuel returned", getUUID(), spent);
            }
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
        tag.putInt("Fuel", fuel() + (state() == State.COUNTDOWN ? reservedFuel : 0));   // a countdown spends nothing yet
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
        tag.putInt("TripTicks", tripTicks);
        if (state() == State.LAUNCHING && launchFuel > 0) tag.putInt("LaunchFuel", launchFuel);
        tag.putInt("TripKind", tripKind);
        if (state() != State.LANDED && !crew.isEmpty()) {
            net.minecraft.nbt.ListTag ids = new net.minecraft.nbt.ListTag();
            for (java.util.UUID id : crew) ids.add(NbtUtils.createUUID(id));
            tag.put("Crew", ids);
        }
        if (parkAnchor != null) {
            tag.putDouble("ParkAnchorX", parkAnchor.x);
            tag.putDouble("ParkAnchorY", parkAnchor.y);
            tag.putDouble("ParkAnchorZ", parkAnchor.z);
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return !isRemoved();
    }
}
