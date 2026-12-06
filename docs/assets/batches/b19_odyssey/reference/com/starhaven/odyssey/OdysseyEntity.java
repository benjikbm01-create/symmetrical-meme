package com.starhaven.odyssey;

import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The outside of an Odyssey, parked at a free point in an orbit. Like the Wayfarer's shell it holds no state of its
 * own: it shows the {@link VesselRecord}, and a shell that is not the record's current shell (left behind by a journey,
 * or a copy from an old save) removes itself the moment it ticks. Right-click from a spacewalk to go aboard; sneak-click
 * for the ship's status. It is never pushed and nothing collides with it (no one gets stuck on a hull this size).
 * Its box is the drawn hull ({@link Odysseys#drawnHullBox}), so a click anywhere on the hull reaches it; because the
 * hull spans many entity sections, {@code LevelEntityLookupMixin} adds loaded shells to entity look-ups by box.
 */
public class OdysseyEntity extends Entity {

    private static final EntityDataAccessor<Integer> VESSEL = SynchedEntityData.defineId(OdysseyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(OdysseyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE_TICKS = SynchedEntityData.defineId(OdysseyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> NAME = SynchedEntityData.defineId(OdysseyEntity.class, EntityDataSerializers.STRING);

    /** Loaded shells (both sides), for {@code LevelEntityLookupMixin}. At most a handful exist at a time. */
    public static final java.util.Set<OdysseyEntity> LOADED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public OdysseyEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VESSEL, -1);
        builder.define(STATE, 0);
        builder.define(STATE_TICKS, 0);
        builder.define(NAME, "");
    }

    public void bind(VesselRecord record) {
        entityData.set(VESSEL, record.id);
        entityData.set(NAME, record.name);
        entityData.set(STATE, record.state.ordinal());
    }

    public int vesselId() {
        return entityData.get(VESSEL);
    }

    /** The synced journey state for the renderer: 0 parked, 1 departing, 2 in transit, 3 arriving. */
    public int stateInt() {
        return entityData.get(STATE);
    }

    public int stateTicks() {
        return entityData.get(STATE_TICKS);
    }

    public String vesselName() {
        return entityData.get(NAME);
    }

    @Override
    protected AABB makeBoundingBox() {
        return Odysseys.drawnHullBox(position(), getYRot());
    }

    /** Joined to a level (a real callback) or taken out of it (the NULL callback): keeps {@link #LOADED} current. */
    @Override
    public void setLevelCallback(net.minecraft.world.level.entity.EntityInLevelCallback callback) {
        super.setLevelCallback(callback);
        if (callback == net.minecraft.world.level.entity.EntityInLevelCallback.NULL) LOADED.remove(this);
        else LOADED.add(this);
    }

    @Override
    public boolean ignoreExplosion(net.minecraft.world.level.Explosion explosion) {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        setBoundingBox(makeBoundingBox());   // the turn arrives separately from the position on clients
        if (level().isClientSide()) {
            int s = stateInt();
            if (s == 1 || s == 3) {
                Vec3 back = new Vec3(0, 4, -Odysseys.HULL_LENGTH / 2.0).yRot(-getYRot() * Mth.DEG_TO_RAD);
                for (int i = 0; i < 6; i++) {
                    level().addParticle(ParticleTypes.FLAME, getX() + back.x + (random.nextDouble() - 0.5) * 8, getY() + back.y + (random.nextDouble() - 0.5) * 6,
                        getZ() + back.z + (random.nextDouble() - 0.5) * 8, 0, 0, 0);
                }
            }
            return;
        }
        VesselRecord record = SpaceData.get(((ServerLevel) level()).getServer()).vessel(vesselId());
        if (record == null || record.shell == null || !record.shell.equals(getUUID()) || !record.dimension.equals(level().dimension())) {
            discard(); // a stale copy: the ship is elsewhere
            return;
        }
        entityData.set(STATE, record.state.ordinal());
        entityData.set(STATE_TICKS, record.stateTicks);
        entityData.set(NAME, record.name);
        Vec3 at = Odysseys.shellPosition(record);
        setYRot(record.yaw);
        setPos(at.x, at.y, at.z);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        VesselRecord record = SpaceData.get(sp.server).vessel(vesselId());
        if (record == null) return InteractionResult.PASS;
        if (player.isSecondaryUseActive()) {
            sp.displayClientMessage(Odysseys.statusLine(record), false);
            return InteractionResult.CONSUME;
        }
        if (record.state != VesselRecord.State.LANDED) {
            sp.displayClientMessage(Component.translatable("message.starhaven.vessel_in_flight").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        Odysseys.board(sp, record);
        return InteractionResult.CONSUME;
    }

    @Override
    public Component getDisplayName() {
        return vesselName().isEmpty() ? getType().getDescription() : Component.literal(vesselName());
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && stateInt() == 0;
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
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    /** The box covers the hull; the radiator wings and antenna reach a little beyond it. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(16, 8, 16);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 512 * 512;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(VESSEL, tag.getInt("Vessel"));
        entityData.set(NAME, tag.getString("VesselName"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Vessel", vesselId());
        tag.putString("VesselName", vesselName());
    }
}
