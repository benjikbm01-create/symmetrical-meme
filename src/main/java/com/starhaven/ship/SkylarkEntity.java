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

    public enum State { LANDED, LAUNCHING, TRANSIT, ARRIVING }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE_TICKS = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DESTINATION = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> CONDITION = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    /** Breathing air in the cabin (O₂ units). Never refills by itself: docks, refill networks and poured tanks fill it. */
    private static final EntityDataAccessor<Integer> OXYGEN = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);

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
    }

    // ------------------------------------------------------------------ accessors

    public ShipClass shipClass() {
        return getType() == ModEntities.KESTREL ? ShipClass.KESTREL : ShipClass.SKYLARK;
    }

    public ShipStats stats() {
        SimpleContainer fitted = new SimpleContainer(shipClass().upgradeSlots);
        for (int i = 0; i < fitted.getContainerSize(); i++) fitted.setItem(i, upgrades.getItem(i));
        return ShipStats.of(shipClass(), fitted);
    }

    public State state() {
        return State.values()[Math.max(0, Math.min(3, entityData.get(STATE)))];
    }

    public int stateTicks() {
        return entityData.get(STATE_TICKS);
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
        return Planets.of(level().dimension()).orElse(Planets.EARTH);
    }

    @Nullable
    public Destination destination() {
        return Destination.decode(entityData.get(DESTINATION));
    }

    private void setState(State state) {
        entityData.set(STATE, state.ordinal());
        entityData.set(STATE_TICKS, 0);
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
        return new Travel.Ship(stats(), planet(), fuel(), condition(), hasStationKit(), dockedAt, deepSpace);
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
            if (state() != State.LANDED || !getPassengers().isEmpty()) return InteractionResult.PASS;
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
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false; // the shuttle cannot be destroyed (no softlocks, no lost cargo)
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof Player;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        // The seat inside the cockpit (generated with the model, see CockpitSeats). While the hull pitches nose-up on
        // the climb-out the seat pitches with it, so the pilot stays in the cabin instead of sinking into the floor.
        ShipClass c = shipClass();
        double up = c == ShipClass.KESTREL ? CockpitSeats.KESTREL_UP : CockpitSeats.SKYLARK_UP;
        double forward = c == ShipClass.KESTREL ? CockpitSeats.KESTREL_FORWARD : CockpitSeats.SKYLARK_FORWARD;
        double pitch = Math.toRadians(flightPitch(state(), stateTicks(), c.flightPitch()));
        double py = up - c.pitchPivot();
        double y = py * Math.cos(pitch) + forward * Math.sin(pitch) + c.pitchPivot();
        double z = forward * Math.cos(pitch) - py * Math.sin(pitch);
        return new Vec3(0, y, z).yRot(-getYRot() * Mth.DEG_TO_RAD);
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
        setCondition(condition() - stats().wear(planet()));
        if (dockedAt < 0) landingSites.put(planet().id(), blockPosition());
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

    private void tickLerp() {
        if (lerpSteps <= 0) return;
        setPos(lerpX, lerpY, lerpZ);
        setYRot(lerpYRot);
        lerpSteps = 0;
    }

    @Override
    public void tick() {
        if (level().isClientSide()) tickLerp();
        super.tick();
        if (level().isClientSide()) {
            clientEffects();
            return;
        }
        int t = stateTicks() + 1;
        entityData.set(STATE_TICKS, t);
        ServerLevel level = (ServerLevel) level();
        switch (state()) {
            case LANDED -> {
                if (!onSolidGround()) setPos(getX(), getY() - 0.25, getZ()); // settle if the ground was removed
            }
            case LAUNCHING -> {
                double speed = Math.min(2.2, 0.02 + t * 0.0016 * t / 10.0);
                setPos(getX(), getY() + speed, getZ());
                exhaust(level, 4);
                if (t % 40 == 1) level.playSound(null, blockPosition(), ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 3, 0.9f);
                ServerPlayer pilot = pilot();
                Destination dest = destination();
                if (t == ASCENT_TICKS - 40 && pilot != null && dest != null) {
                    ModNetwork.sendTransit(pilot, dest.planetOrEarth(), Travel.ticks(planet(), dest.planetOrEarth()) + 60);
                }
                if (t >= ASCENT_TICKS) travel(level);
            }
            case TRANSIT -> {
                if (t >= transitTicks) setState(State.ARRIVING);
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
        ServerPlayer pilot = pilot();
        if (state() != State.LANDED && pilot == null) {
            // Never leave the shuttle mid-flight: put a pilot who slipped out straight back into the seat.
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(4))) {
                p.startRiding(this, true);
                break;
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

    /** End of the ascent: continue the same shuttle (and pilot) at the destination. */
    private void travel(ServerLevel from) {
        Destination dest = destination();
        if (dest == null) dest = Destination.surface(planet());
        Planet to = dest.planetOrEarth();
        Travel.Arrival arrival = Travel.arrive(from.getServer(), dest, shipClass(), landingSites.get(to.id()), blockPosition(),
            getYRot(), this, foundingName.isEmpty() ? Stations.defaultName(SpaceData.get(from.getServer())) : foundingName);
        foundingName = "";
        ServerLevel target = arrival.level();
        ServerPlayer pilot = pilot();
        if (pilot != null) {
            pilot.stopRiding();
            if (arrival.note() != null) pilot.displayClientMessage(arrival.note().copy().withStyle(ChatFormatting.AQUA), false);
        }
        SkylarkEntity arrived = (SkylarkEntity) getType().create(target);
        if (arrived == null) throw new IllegalStateException("cannot create shuttle");
        arrived.restoreFrom(this);
        arrived.groundPos = arrival.ground();
        arrived.dockedAt = arrival.dock();
        arrived.moveTo(arrival.ground().x, arrival.ground().y + ARRIVAL_HEIGHT, arrival.ground().z, arrival.yaw(), 0);
        arrived.transitTicks = Travel.ticks(planet(), Planets.of(target.dimension()).orElse(to));
        arrived.setState(State.TRANSIT);
        this.discard();
        Travel.holdArrival(target, arrival.ground());
        target.addFreshEntity(arrived);
        if (pilot != null) {
            pilot.teleportTo(target, arrived.getX(), arrived.getY(), arrived.getZ(), pilot.getYRot(), pilot.getXRot());
            pilot.startRiding(arrived, true);
        }
        Starhaven.LOG.info("[flight] shuttle in transit to {} arriving at {} (dock {})", target.dimension().location(), arrival.ground(), arrival.dock());
    }

    private void touchDown(ServerLevel level) {
        setPos(groundPos);
        setState(State.LANDED);
        Planet here = planet();
        if (dockedAt < 0) landingSites.put(here.id(), blockPosition());
        level.playSound(null, blockPosition(), dockedAt >= 0 ? ModSounds.DOCKING_CLAMP : ModSounds.TOUCHDOWN, SoundSource.NEUTRAL, 2, 1f);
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
        State saved = State.values()[Math.max(0, Math.min(3, tag.getInt("State")))];
        // A flight interrupted by a save/quit finishes as a landing where the shuttle was heading.
        if (saved == State.LANDED || saved == State.LAUNCHING) {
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
    }

    @Override
    public boolean shouldBeSaved() {
        return !isRemoved();
    }
}
