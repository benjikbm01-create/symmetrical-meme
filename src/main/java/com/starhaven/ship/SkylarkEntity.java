package com.starhaven.ship;

import com.starhaven.Starhaven;
import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * The Skylark: a small crewed shuttle. Right-click to sit in the cockpit (the cockpit screen opens); press jump while
 * seated to reopen it, sneak to climb out. Flights are automatic: ascent, transit, descent and landing.
 * <p>
 * State lives on this entity only (fuel, cargo, landing sites), so it can never be duplicated; when it travels to
 * another dimension the old entity is removed and a single copy continues there.
 */
public class SkylarkEntity extends Entity implements MenuProvider {

    public static final int FUEL_CAPACITY = 1_000;
    public static final int CARGO_SLOTS = 18;
    public static final int ASCENT_TICKS = 110;
    public static final int DESCENT_TICKS = 150;
    public static final double ARRIVAL_HEIGHT = 90;

    public enum State { LANDED, LAUNCHING, TRANSIT, ARRIVING }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE_TICKS = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DESTINATION = SynchedEntityData.defineId(SkylarkEntity.class, EntityDataSerializers.STRING);

    private final SimpleContainer cargo = new SimpleContainer(CARGO_SLOTS);
    /** Last landing position on each planet: you return to the same pad. */
    private final Map<String, BlockPos> landingSites = new HashMap<>();
    private Vec3 groundPos = Vec3.ZERO;
    private int transitTicks;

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
    }

    // ------------------------------------------------------------------ accessors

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
        entityData.set(FUEL, Math.max(0, Math.min(FUEL_CAPACITY, value)));
    }

    public SimpleContainer cargo() {
        return cargo;
    }

    public Planet planet() {
        return Planets.of(level().dimension()).orElse(Planets.EARTH);
    }

    @Nullable
    public Planet destination() {
        return Planets.byId(entityData.get(DESTINATION)).orElse(null);
    }

    private void setState(State state) {
        entityData.set(STATE, state.ordinal());
        entityData.set(STATE_TICKS, 0);
    }

    @Nullable
    public ServerPlayer pilot() {
        return getFirstPassenger() instanceof ServerPlayer p ? p : null;
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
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
        return hasCustomName() ? getCustomName() : Component.translatable("entity.starhaven.skylark");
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
        // The cockpit sits near the nose, which points along the entity's yaw.
        return new Vec3(0, 1.05, 1.45).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 side = new Vec3(2.6, 0, 0).yRot(-getYRot() * Mth.DEG_TO_RAD);
        return position().add(side);
    }

    // ------------------------------------------------------------------ flight

    /** Why a launch to {@code to} is impossible right now, or null if it is possible. */
    @Nullable
    public Component launchProblem(Planet to) {
        int cost = Planets.fuelCost(planet(), to);
        if (cost < 0) return Component.translatable("cockpit.starhaven.already_here");
        if (state() != State.LANDED) return Component.translatable("cockpit.starhaven.in_flight");
        if (fuel() < cost) return Component.translatable("cockpit.starhaven.need_fuel", cost - fuel());
        BlockPos top = blockPosition().above(3);
        for (int dy = 0; dy < 24; dy++) {
            if (!level().getBlockState(top.above(dy)).getCollisionShape(level(), top.above(dy)).isEmpty()) {
                return Component.translatable("cockpit.starhaven.blocked_sky");
            }
        }
        return null;
    }

    /** Starts the automatic flight (server, already validated by the caller). */
    public void launch(Planet to) {
        setFuel(fuel() - Planets.fuelCost(planet(), to));
        landingSites.put(planet().id(), blockPosition());
        entityData.set(DESTINATION, to.id());
        groundPos = position();
        setState(State.LAUNCHING);
        // Nobody may keep the hold open while the shuttle leaves (it continues as a new copy in the other dimension).
        if (level() instanceof ServerLevel server) {
            for (ServerPlayer p : server.players()) {
                if (p.containerMenu instanceof CockpitMenu menu && menu.isFor(this)) p.closeContainer();
            }
        }
        level().playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.5f, 0.5f);
        Starhaven.LOG.info("[flight] {} launching {} -> {} ({} fuel left)", getUUID(), planet().id(), to.id(), fuel());
    }

    @Override
    public void tick() {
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
                if (t % 20 == 1) level.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundSource.NEUTRAL, 3, 0.4f);
                ServerPlayer pilot = pilot();
                if (t == ASCENT_TICKS - 40 && pilot != null && destination() != null) {
                    ModNetwork.sendTransit(pilot, destination(), Planets.transitTicks(planet(), destination()) + 60);
                }
                if (t >= ASCENT_TICKS) travel(level);
            }
            case TRANSIT -> {
                if (t >= transitTicks) {
                    setState(State.ARRIVING);
                }
            }
            case ARRIVING -> {
                float progress = Math.min(1f, t / (float) DESCENT_TICKS);
                double eased = 1 - Math.pow(1 - progress, 2.2);
                setPos(groundPos.x, groundPos.y + ARRIVAL_HEIGHT * (1 - eased), groundPos.z);
                exhaust(level, 3);
                if (t % 20 == 1) level.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundSource.NEUTRAL, 2.5f, 0.5f);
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
        Vec3 back = new Vec3(0, 0.6, -2.4).yRot(-getYRot() * Mth.DEG_TO_RAD);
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

    /** End of the ascent: continue the same shuttle (and pilot) in the destination dimension. */
    private void travel(ServerLevel from) {
        Planet to = destination();
        ServerLevel target = to == null ? null : from.getServer().getLevel(to.dimension());
        if (target == null) {
            Starhaven.LOG.error("[flight] destination {} missing, landing again", to);
            groundPos = new Vec3(getX(), from.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ()), getZ());
            setState(State.ARRIVING);
            return;
        }
        BlockPos site = LandingSites.find(target, landingSites.get(to.id()), blockPosition());
        ServerPlayer pilot = pilot();
        if (pilot != null) pilot.stopRiding();

        SkylarkEntity arrived = ModEntities.SKYLARK.create(target);
        if (arrived == null) throw new IllegalStateException("cannot create shuttle");
        arrived.restoreFrom(this);
        arrived.groundPos = Vec3.atBottomCenterOf(site);
        arrived.moveTo(site.getX() + 0.5, site.getY() + ARRIVAL_HEIGHT, site.getZ() + 0.5, getYRot(), 0);
        arrived.transitTicks = Planets.transitTicks(planet(), to);
        arrived.setState(State.TRANSIT);
        this.discard();
        target.addFreshEntity(arrived);
        if (pilot != null) {
            pilot.teleportTo(target, arrived.getX(), arrived.getY(), arrived.getZ(), pilot.getYRot(), pilot.getXRot());
            pilot.startRiding(arrived, true);
        }
        Starhaven.LOG.info("[flight] shuttle in transit to {} landing at {}", to.id(), site);
    }

    private void touchDown(ServerLevel level) {
        setPos(groundPos);
        setState(State.LANDED);
        Planet here = planet();
        landingSites.put(here.id(), blockPosition());
        level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.NEUTRAL, 2, 0.5f);
        level.playSound(null, blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.NEUTRAL, 1, 0.6f);
        ServerPlayer pilot = pilot();
        if (pilot != null) {
            pilot.displayClientMessage(Component.translatable("message.starhaven.landed", here.displayName()).withStyle(ChatFormatting.GREEN), false);
            Hints.show(pilot, here == Planets.MOON ? "landed_moon" : "landed_earth");
            int back = Planets.fuelCost(here, Planets.EARTH);
            if (here != Planets.EARTH && fuel() < back) Hints.show(pilot, "fuel_warning");
        }
        Starhaven.LOG.info("[flight] landed on {} at {} with {} fuel", here.id(), blockPosition(), fuel());
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setFuel(tag.getInt("Fuel"));
        entityData.set(DESTINATION, tag.getString("Destination"));
        landingSites.clear();
        CompoundTag sites = tag.getCompound("LandingSites");
        for (String key : sites.getAllKeys()) NbtUtils.readBlockPos(sites, key).ifPresent(p -> landingSites.put(key, p));
        cargo.clearContent();
        for (net.minecraft.nbt.Tag t : tag.getList("Cargo", 10)) {
            CompoundTag item = (CompoundTag) t;
            int slot = item.getByte("Slot") & 255;
            if (slot < cargo.getContainerSize()) {
                cargo.setItem(slot, net.minecraft.world.item.ItemStack.parse(level().registryAccess(), item).orElse(net.minecraft.world.item.ItemStack.EMPTY));
            }
        }
        groundPos = new Vec3(tag.getDouble("GroundX"), tag.getDouble("GroundY"), tag.getDouble("GroundZ"));
        transitTicks = tag.getInt("TransitTicks");
        State saved = State.values()[Math.max(0, Math.min(3, tag.getInt("State")))];
        // A flight interrupted by a save/quit finishes as a landing where the shuttle was heading.
        if (saved == State.LANDED || saved == State.LAUNCHING) {
            setState(State.LANDED);
            if (saved == State.LAUNCHING && groundPos != Vec3.ZERO) setPos(groundPos);
        } else {
            setState(State.ARRIVING);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Fuel", fuel());
        tag.putString("Destination", entityData.get(DESTINATION));
        CompoundTag sites = new CompoundTag();
        landingSites.forEach((k, v) -> sites.put(k, NbtUtils.writeBlockPos(v)));
        tag.put("LandingSites", sites);
        net.minecraft.nbt.ListTag items = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < cargo.getContainerSize(); i++) {
            net.minecraft.world.item.ItemStack stack = cargo.getItem(i);
            if (stack.isEmpty()) continue;
            CompoundTag item = (CompoundTag) stack.save(level().registryAccess(), new CompoundTag());
            item.putByte("Slot", (byte) i);
            items.add(item);
        }
        tag.put("Cargo", items);
        tag.putDouble("GroundX", groundPos.x);
        tag.putDouble("GroundY", groundPos.y);
        tag.putDouble("GroundZ", groundPos.z);
        tag.putInt("TransitTicks", transitTicks);
        tag.putInt("State", state().ordinal());
    }

    @Override
    public boolean shouldBeSaved() {
        return !isRemoved();
    }
}
