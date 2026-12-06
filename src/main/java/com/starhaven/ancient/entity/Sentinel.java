package com.starhaven.ancient.entity;

import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * An ancient sentinel: a small mechanical guardian left in the ruins. It sits folded until a player comes close in
 * plain sight (or hits it), then hunts. Its one attack is a leap, always announced: it crouches, its lens flares and
 * it whines for {@value #CHARGE} ticks, tracking its target only for the first {@value #TRACK} — so a step aside in
 * the last moment makes it miss — then it leaps. A sentinel that misses lands stunned for {@value #STUN} ticks with
 * its armour open. Placed by the ruins only (never spawns on its own); it does not come back.
 */
public final class Sentinel extends Monster {

    public static final int DORMANT = 0, AWAKE = 1, CHARGING = 2, LEAPING = 3, STUNNED = 4;
    public static final int CHARGE = 18, TRACK = 10, LEAP = 14, STUN = 30, WAKE_RANGE = 7;
    public static final float LEAP_DAMAGE = 6.0f;

    public static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Sentinel.class, EntityDataSerializers.INT);
    private static final ResourceLocation OPEN = Starhaven.id("sentinel_open");

    private int timer, cooldown, lonely;
    private Vec3 aim;
    private boolean hitThisLeap;
    /** Client: when the state last changed (for the animation). */
    public int clientStateStart;

    public Sentinel(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ARMOR, 6).add(Attributes.MOVEMENT_SPEED, 0.26)
            .add(Attributes.ATTACK_DAMAGE, LEAP_DAMAGE).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STATE, DORMANT);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && level().isClientSide()) clientStateStart = tickCount;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    public int state() {
        return entityData.get(STATE);
    }

    private void setState(int s) {
        entityData.set(STATE, s);
        timer = 0;
        AttributeInstance armor = getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(OPEN);
            if (s == STUNNED) armor.addTransientModifier(new AttributeModifier(OPEN, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private Player findTarget(double range) {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(range), p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && hasLineOfSight(p))
            .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        timer++;
        if (cooldown > 0) cooldown--;
        ServerLevel level = (ServerLevel) level();
        switch (state()) {
            case DORMANT -> {
                getNavigation().stop();
                if (tickCount % 10 == 0 && findTarget(WAKE_RANGE) != null) wake();
            }
            case AWAKE -> {
                Player t = findTarget(20);
                if (t == null) {
                    if (++lonely > 200) setState(DORMANT);
                    return;
                }
                lonely = 0;
                getLookControl().setLookAt(t, 30, 30);
                double d = distanceTo(t);
                if (d <= 6 && cooldown == 0 && onGround()) {
                    setState(CHARGING);
                    aim = t.position();
                    getNavigation().stop();
                    playSound(AncientSounds.SENTINEL_CHARGE, 1.0f, 1.0f);
                } else if (d > 3 && tickCount % 10 == 0) {
                    getNavigation().moveTo(t, 1.0);
                }
            }
            case CHARGING -> {
                Player t = findTarget(20);
                if (t != null && timer <= TRACK) aim = t.position();
                if (aim != null) getLookControl().setLookAt(aim.x, aim.y + 1, aim.z);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.7, getZ(), 1, 0.2, 0.1, 0.2, 0.02);
                if (timer >= CHARGE) leap();
            }
            case LEAPING -> {
                if (!hitThisLeap) {
                    AABB reach = getBoundingBox().inflate(0.3);
                    for (Player p : level.getEntitiesOfClass(Player.class, reach, p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
                        doHurtTarget(p);
                        hitThisLeap = true;
                    }
                }
                if (hitThisLeap && onGround() && timer > 3) {
                    setState(AWAKE);
                    cooldown = 40;
                } else if (timer >= LEAP || (onGround() && timer > 4)) {
                    if (hitThisLeap) {
                        setState(AWAKE);
                        cooldown = 40;
                    } else {
                        setState(STUNNED);
                    }
                }
            }
            case STUNNED -> {
                getNavigation().stop();
                if (timer % 4 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.9, getZ(), 3, 0.3, 0.2, 0.3, 0.05);
                if (timer >= STUN) {
                    setState(AWAKE);
                    cooldown = 20;
                }
            }
            default -> setState(AWAKE);
        }
    }

    private void wake() {
        setState(AWAKE);
        playSound(AncientSounds.SENTINEL_WAKE, 1.0f, 1.0f);
    }

    private void leap() {
        setState(LEAPING);
        hitThisLeap = false;
        Vec3 to = aim == null ? getLookAngle() : aim.subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        double len = Math.max(0.01, flat.length());
        double speed = Math.min(1.05, 0.35 + len * 0.13);
        setDeltaMovement(flat.x / len * speed, 0.42, flat.z / len * speed);
        hasImpulse = true;
        playSound(AncientSounds.SENTINEL_LEAP, 1.0f, 1.0f);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && state() == DORMANT) wake();
        return hurt;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return state() == DORMANT ? null : AncientSounds.SENTINEL_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AncientSounds.SENTINEL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AncientSounds.SENTINEL_DEATH;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Awake", state() != DORMANT);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // a sentinel reloads folded (its hunt is not resumed)
        entityData.set(STATE, DORMANT);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
