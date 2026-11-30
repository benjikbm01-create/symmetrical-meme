package com.starboundfrontier.ship;

import com.starboundfrontier.interior.Interiors;
import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import earth.terrarium.common_storage_lib.fluid.util.FluidProvider;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Parked exterior of a crewed spacecraft. It holds no authoritative state, only the id of its
 * {@link SpacecraftRecord}; if the record says the ship is elsewhere (or another exterior is current) this entity
 * removes itself, so a ship can never exist twice. Right-click boards through the airlock; sneak + right-click opens the
 * hatch panel (fuel, oxygen, cargo). Depots and pipes refuel it through {@link FluidProvider.Entity}.
 */
public class SpacecraftEntity extends Entity implements FluidProvider.Entity {

    public static final int PHASE_PARKED = 0;
    public static final int PHASE_DEPARTING = 1;
    public static final int PHASE_ARRIVING = 2;
    public static final int ANIMATION_TICKS = 80;
    public static final double ARRIVAL_HEIGHT = 36;

    private static final EntityDataAccessor<String> SHIP_ID = SynchedEntityData.defineId(SpacecraftEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> HULL = SynchedEntityData.defineId(SpacecraftEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(SpacecraftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(SpacecraftEntity.class, EntityDataSerializers.INT);
    /** Where the arrival animation ends; synced so clients animate towards the real landing site. */
    private static final EntityDataAccessor<org.joml.Vector3f> REST = SynchedEntityData.defineId(SpacecraftEntity.class, EntityDataSerializers.VECTOR3);

    private Vec3 restPos = Vec3.ZERO;

    public SpacecraftEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHIP_ID, "");
        builder.define(HULL, HullType.SHUTTLE.id());
        builder.define(PHASE, PHASE_PARKED);
        builder.define(PHASE_TICKS, 0);
        builder.define(REST, new org.joml.Vector3f());
    }

    public void bind(SpacecraftRecord record, int phase) {
        entityData.set(SHIP_ID, record.id().toString());
        entityData.set(HULL, record.hull().id());
        entityData.set(PHASE, phase);
        entityData.set(PHASE_TICKS, 0);
        setCustomName(record.displayName());
        setCustomNameVisible(false);
    }

    public Optional<UUID> shipId() {
        try {
            String raw = entityData.get(SHIP_ID);
            return raw.isEmpty() ? Optional.empty() : Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public HullType hull() {
        return HullType.byId(entityData.get(HULL)).orElse(HullType.SHUTTLE);
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    public int phaseTicks() {
        return entityData.get(PHASE_TICKS);
    }

    @Nullable
    public SpacecraftRecord record() {
        if (!(level() instanceof ServerLevel server)) return null;
        return shipId().map(id -> SpacecraftRegistry.get(server.getServer()).get(id)).orElse(null);
    }

    // ------------------------------------------------------------------ behaviour

    public void setRestPosition(Vec3 pos) {
        this.restPos = pos;
        entityData.set(REST, pos.toVector3f());
    }

    private Vec3 restPosition() {
        return level().isClientSide() ? new Vec3(entityData.get(REST)) : restPos;
    }

    /** True only for the record's current, parked exterior in this dimension (stale leftovers must not be used). */
    public boolean isCurrent(@Nullable SpacecraftRecord record) {
        return record != null && getUUID().equals(record.exteriorId()) && record.location().parked()
            && record.location().dimension().equals(level().dimension());
    }

    public void startDeparture() {
        entityData.set(PHASE, PHASE_DEPARTING);
        entityData.set(PHASE_TICKS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        int phase = phase();
        int t = phaseTicks();
        if (phase != PHASE_PARKED) entityData.set(PHASE_TICKS, t + 1);

        if (phase == PHASE_DEPARTING) {
            double speed = Math.min(1.2, 0.02 + t * 0.015);
            setPos(getX(), getY() + speed, getZ());
            if (level().isClientSide()) exhaust(3);
            if (!level().isClientSide() && t >= ANIMATION_TICKS) discard();
            return;
        }
        if (phase == PHASE_ARRIVING) {
            double progress = Math.min(1, (t + 1) / (double) ANIMATION_TICKS);
            double eased = 1 - Math.pow(1 - progress, 3);
            Vec3 rest = restPosition();
            setPos(rest.x, rest.y + ARRIVAL_HEIGHT * (1 - eased), rest.z);
            if (level().isClientSide()) exhaust(2);
            if (!level().isClientSide() && t >= ANIMATION_TICKS) {
                setPos(rest);
                entityData.set(PHASE, PHASE_PARKED);
            }
            return;
        }
        if (!level().isClientSide() && tickCount % 20 == 0) serverParkedTick((ServerLevel) level());
    }

    private void exhaust(int count) {
        for (int i = 0; i < count; i++) {
            level().addParticle(ParticleTypes.FLAME, getX() + (random.nextDouble() - 0.5) * 1.6, getY() - 0.2,
                getZ() + (random.nextDouble() - 0.5) * 1.6, 0, -0.25, 0);
            level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() + (random.nextDouble() - 0.5) * 2, getY() - 0.5,
                getZ() + (random.nextDouble() - 0.5) * 2, 0, 0.02, 0);
        }
    }

    /** Once a second while parked and loaded: verify identity, recharge from solar arrays. No work while unloaded. */
    private void serverParkedTick(ServerLevel level) {
        SpacecraftRecord record = record();
        if (record == null || !getUUID().equals(record.exteriorId()) || !record.location().parked()
            || !record.location().dimension().equals(level.dimension())) {
            discard(); // stale or duplicate exterior: the record is authoritative
            return;
        }
        SpacecraftStats stats = record.stats();
        if (stats.solarGeneration() > 0 && record.energy() < stats.batteryCapacity()
            && level.getDayTime() % 24000 < 12000 && level.canSeeSky(blockPosition().above(4))) {
            // Rated for Earth's sunlight (16): Mercury's 64 quadruples it, Venus' 8 halves it.
            long sunlight = earth.terrarium.adastra.api.planets.PlanetApi.API.getSolarPower(level);
            record.setEnergy(record.energy() + Math.max(1, stats.solarGeneration() * sunlight / 16));
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        SpacecraftRecord record = record();
        if (!(player instanceof ServerPlayer serverPlayer) || phase() != PHASE_PARKED) return InteractionResult.PASS;
        if (!isCurrent(record)) {
            discard(); // a stale leftover: the record lives elsewhere
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            ShipMenus.openHatch(serverPlayer, record);
        } else {
            Interiors.board(serverPlayer, record);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public CommonStorage<FluidResource> getFluids(@Nullable Direction direction) {
        SpacecraftRecord record = record();
        return record != null && (level().isClientSide() || isCurrent(record)) ? record.tank() : null;
    }

    // ------------------------------------------------------------------ entity plumbing

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false; // the exterior cannot be destroyed; the record is the spacecraft
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return phase() != PHASE_DEPARTING && super.shouldBeSaved();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(SHIP_ID, tag.getString("Ship"));
        entityData.set(HULL, tag.getString("Hull"));
        setRestPosition(new Vec3(tag.getDouble("RestX"), tag.getDouble("RestY"), tag.getDouble("RestZ")));
        if (tag.getInt("Phase") == PHASE_ARRIVING) {
            entityData.set(PHASE, PHASE_PARKED);
            setPos(restPos);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Ship", entityData.get(SHIP_ID));
        tag.putString("Hull", entityData.get(HULL));
        tag.putInt("Phase", phase());
        Vec3 rest = phase() == PHASE_ARRIVING ? restPos : position();
        tag.putDouble("RestX", rest.x);
        tag.putDouble("RestY", rest.y);
        tag.putDouble("RestZ", rest.z);
    }
}
