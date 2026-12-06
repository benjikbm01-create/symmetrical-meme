package com.starhaven.ancient.entity;

import com.starhaven.ancient.AncientContent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A guardian's projectile: slow enough to see coming and dodge, and a shield blocks it like an arrow. Two kinds: an
 * arcing glob (it falls a little and slows its target for two seconds) and a straight shard.
 */
public final class AncientBolt extends Projectile {

    public static final int ACID = 0, SHARD = 1;
    public static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(AncientBolt.class, EntityDataSerializers.INT);

    private float damage = 5;
    private int life;

    public AncientBolt(EntityType<? extends AncientBolt> type, Level level) {
        super(type, level);
    }

    public static AncientBolt shoot(Level level, LivingEntity owner, int kind, Vec3 from, Vec3 velocity, float damage) {
        AncientBolt b = new AncientBolt(AncientContent.BOLT, level);
        b.setOwner(owner);
        b.entityData.set(KIND, kind);
        b.damage = damage;
        b.setPos(from);
        b.setDeltaMovement(velocity);
        level.addFreshEntity(b);
        return b;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, ACID);
    }

    public int kind() {
        return entityData.get(KIND);
    }

    @Override
    public void tick() {
        super.tick();
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) hitTargetOrDeflectSelf(hit);
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.5f);
        if (kind() == ACID) setDeltaMovement(v.x * 0.99, v.y - 0.018, v.z * 0.99);
        if (level().isClientSide()) {
            level().addParticle(kind() == ACID ? ParticleTypes.ITEM_SLIME : ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
        } else if (++life > 120) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !(e instanceof AncientGuardian) && !(e instanceof Sentinel);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!(level() instanceof ServerLevel)) return;
        Entity target = result.getEntity();
        Entity owner = getOwner();
        boolean landed = target.hurt(damageSources().mobProjectile(this, owner instanceof LivingEntity l ? l : null), damage);
        if (landed && target instanceof LivingEntity living) {
            if (kind() == ACID) living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
            if (owner instanceof AncientGuardian g && target instanceof net.minecraft.world.entity.player.Player p) g.onHitPlayer(p, damage);
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(kind() == ACID ? ParticleTypes.ITEM_SLIME : ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.05);
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }
}
