package com.starhaven.space;

import com.starhaven.registry.ModItems;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The outside of a Wayfarer deep-space vessel. It carries no state of its own: it shows the vessel described by its
 * {@link VesselRecord}, and a shell that is no longer the record's current shell (left behind by a journey) removes
 * itself the moment it loads. Right-click to go aboard through the airlock hatch.
 */
public class WayfarerEntity extends Entity {

    private static final EntityDataAccessor<Integer> VESSEL = SynchedEntityData.defineId(WayfarerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(WayfarerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE_TICKS = SynchedEntityData.defineId(WayfarerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> NAME = SynchedEntityData.defineId(WayfarerEntity.class, EntityDataSerializers.STRING);

    public WayfarerEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = true;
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
    }

    public int vesselId() {
        return entityData.get(VESSEL);
    }

    public VesselRecord.State state() {
        return VesselRecord.State.values()[Math.max(0, Math.min(3, entityData.get(STATE)))];
    }

    public int stateTicks() {
        return entityData.get(STATE_TICKS);
    }

    public String vesselName() {
        return entityData.get(NAME);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            VesselRecord.State s = state();
            if (s == VesselRecord.State.LAUNCHING || s == VesselRecord.State.ARRIVING) {
                for (int i = 0; i < 4; i++) {
                    level().addParticle(ParticleTypes.CLOUD, getX() + (random.nextDouble() - 0.5) * 6, getY() - 0.3,
                        getZ() + (random.nextDouble() - 0.5) * 6, 0, -0.05, 0);
                }
            }
            return;
        }
        VesselRecord record = SpaceData.get(((ServerLevel) level()).getServer()).vessel(vesselId());
        if (record == null || record.shell == null || !record.shell.equals(getUUID()) || !record.dimension.equals(level().dimension())) {
            discard(); // a stale copy: the vessel is elsewhere
            return;
        }
        entityData.set(STATE, record.state.ordinal());
        entityData.set(STATE_TICKS, record.stateTicks);
        entityData.set(NAME, record.name);
        Vec3 at = Vessels.shellPosition(record);
        setPos(at.x, at.y, at.z);
        setYRot(record.yaw);
        if (record.state == VesselRecord.State.LAUNCHING || record.state == VesselRecord.State.ARRIVING) {
            Vec3 back = new Vec3(0, 1.2, -7.5).yRot(-getYRot() * Mth.DEG_TO_RAD);
            ((ServerLevel) level()).sendParticles(ParticleTypes.FLAME, getX() + back.x, getY() + back.y, getZ() + back.z, 6, 0.6, 0.3, 0.6, 0.02);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        VesselRecord record = SpaceData.get(sp.server).vessel(vesselId());
        if (record == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.REPAIR_KIT)) {
            Vessels.repairWithKit(sp, record, held);
            return InteractionResult.CONSUME;
        }
        if (player.isSecondaryUseActive()) {
            sp.displayClientMessage(Vessels.statusLine(record), false);
            return InteractionResult.CONSUME;
        }
        if (record.state != VesselRecord.State.LANDED) {
            sp.displayClientMessage(Component.translatable("message.starhaven.vessel_in_flight").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        Vessels.board(sp, record);
        return InteractionResult.CONSUME;
    }

    @Override
    public Component getDisplayName() {
        return vesselName().isEmpty() ? getType().getDescription() : Component.literal(vesselName());
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && state() == VesselRecord.State.LANDED;
    }

    @Override
    public boolean canBeCollidedWith() {
        return state() == VesselRecord.State.LANDED;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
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

    public static void playAt(ServerLevel level, Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume) {
        level.playSound(null, at.x, at.y, at.z, sound, net.minecraft.sounds.SoundSource.NEUTRAL, volume, 1f);
    }
}
