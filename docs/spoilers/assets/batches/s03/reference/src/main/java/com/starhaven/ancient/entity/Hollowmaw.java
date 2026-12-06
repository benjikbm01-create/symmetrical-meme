package com.starhaven.ancient.entity;

import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.AncientSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The second great guardian (a living one). Spoiler-free summary for code readers: it sinks into the floor and bursts
 * out under a spot it marks first (move off the marked spot), spits slow globs in a fan (dodge or block), lunges at
 * anyone close (block, or sidestep), and lies dazed with its guard down after it bursts out. Full description:
 * docs/spoilers/STAGE7_SPOILERS.md. Never more than {@value #UNDER} ticks out of reach under the floor.
 */
public final class Hollowmaw extends AncientGuardian {

    public static final int IDLE = 0, BURROW = 1, SPIT = 2, LUNGE = 3, DAZED = 4;
    /** Burrow: sinking (still hittable), then under the floor (out of reach), the marked spot shown for {@value #MARK} ticks. */
    public static final int SINK = 16, UNDER = 30, MARK = 24, MARK_LOCK = 16, DAZE = 34;
    public static final int SPIT_WINDUP = 18, SPIT_RECOVER = 14, LUNGE_WINDUP = 12, LUNGE_LOCK = 8, LUNGE_DASH = 8, LUNGE_RECOVER = 16;
    public static final double ERUPT_RADIUS = 2.4;
    public static final float ERUPT_DAMAGE = 14, GLOB_DAMAGE = 6, LUNGE_DAMAGE = 12;

    private Vec3 mark, lungeDir;
    private int idleFor = 30, spits;
    private final Set<UUID> lungeHit = new HashSet<>();

    public Hollowmaw(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.GREEN);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 340).add(Attributes.ARMOR, 9).add(Attributes.ARMOR_TOUGHNESS, 2)
            .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.FOLLOW_RANGE, 48)
            .add(Attributes.ATTACK_DAMAGE, LUNGE_DAMAGE).add(Attributes.STEP_HEIGHT, 1.2);
    }

    /** Whether it is under the floor (out of reach) right now. */
    public boolean under() {
        if (attack() != BURROW) return false;
        return level().isClientSide() ? clientAttackTime(0) >= SINK : attackTicks >= SINK;
    }

    public Vec3 mark() {
        return mark;
    }

    @Override
    protected void brain() {
        ServerLevel level = (ServerLevel) level();
        Player t = nearestFighter();
        entityData.set(PHASE, getHealth() <= getMaxHealth() * 0.4f ? 2 : 1);
        boolean two = phase() == 2;
        switch (attack()) {
            case IDLE -> {
                if (t == null) {
                    getNavigation().stop();
                    return;
                }
                getLookControl().setLookAt(t, 30, 30);
                double d = distanceTo(t);
                if (attackTicks % 10 == 1 && d > 4) getNavigation().moveTo(t, 1.0);
                if (attackTicks < idleFor) return;
                getNavigation().stop();
                if (d < 5.5 && lastAttack() != LUNGE) startAttack(LUNGE);
                else if (spits >= (two ? 1 : 2)) startAttack(BURROW);
                else startAttack(SPIT);
            }
            case BURROW -> burrow(level, t, two);
            case DAZED -> {
                if (attackTicks % 5 == 0) level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.8, getZ(), 3, 0.5, 0.2, 0.5, 0.1);
                if (attackTicks >= DAZE) {
                    setExposed(false);
                    toIdle(two ? 14 : 24);
                }
            }
            case SPIT -> {
                if (attackTicks == 1) playSound(AncientSounds.MAW_RETCH, 2.0f, 1.0f);
                if (t != null) getLookControl().setLookAt(t, 30, 30);
                if (attackTicks == SPIT_WINDUP && t != null) {
                    int n = two ? 5 : 3;
                    Vec3 mouth = position().add(getLookAngle().scale(1.6)).add(0, 1.4, 0);
                    Vec3 to = t.getEyePosition().subtract(mouth);
                    double flat = Math.sqrt(to.x * to.x + to.z * to.z);
                    for (int i = 0; i < n; i++) {
                        double a = Math.toRadians((i - (n - 1) / 2.0) * 16);
                        double cos = Math.cos(a), sin = Math.sin(a);
                        Vec3 dir = new Vec3(to.x * cos - to.z * sin, 0, to.x * sin + to.z * cos).normalize();
                        double speed = 0.62;
                        // aim a little high: the glob falls on its way
                        double ticks = flat / speed;
                        double vy = (to.y + 0.009 * ticks * ticks) / Math.max(1, ticks);
                        AncientBolt.shoot(level, this, AncientBolt.ACID, mouth, new Vec3(dir.x * speed, vy, dir.z * speed), GLOB_DAMAGE);
                    }
                    playSound(AncientSounds.MAW_SPIT, 2.0f, 1.0f);
                    spits++;
                }
                if (attackTicks >= SPIT_WINDUP + SPIT_RECOVER) toIdle(two ? 10 : 16);
            }
            case LUNGE -> {
                if (attackTicks == 1) {
                    playSound(AncientSounds.MAW_SNAP, 1.5f, 0.8f);
                    lungeHit.clear();
                }
                if (attackTicks <= LUNGE_LOCK && t != null) {
                    lungeDir = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                    getLookControl().setLookAt(t, 30, 30);
                }
                if (attackTicks > LUNGE_WINDUP && attackTicks <= LUNGE_WINDUP + LUNGE_DASH && lungeDir != null) {
                    setDeltaMovement(lungeDir.x * 0.85, getDeltaMovement().y, lungeDir.z * 0.85);
                    hasImpulse = true;
                    DamageSource src = damageSources().mobAttack(this);
                    for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.6), pl -> pl.isAlive() && !pl.isCreative() && !pl.isSpectator())) {
                        if (lungeHit.add(p.getUUID())) {
                            if (attackTicks == LUNGE_WINDUP + 1) playSound(AncientSounds.MAW_SNAP, 2.0f, 1.0f);
                            hit(p, src, LUNGE_DAMAGE, new Vec3(lungeDir.x * 1.1, 0.35, lungeDir.z * 1.1));
                        }
                    }
                }
                if (attackTicks >= LUNGE_WINDUP + LUNGE_DASH + LUNGE_RECOVER) toIdle(two ? 8 : 14);
            }
            default -> toIdle(20);
        }
    }

    private void burrow(ServerLevel level, Player t, boolean two) {
        getNavigation().stop();
        BlockPos below = blockPosition().below();
        if (attackTicks == 1) playSound(AncientSounds.MAW_ROAR, 3.0f, 1.0f);
        if (attackTicks < SINK) {
            if (attackTicks % 3 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(below)), getX(), getY() + 0.2, getZ(), 20, 1.0, 0.1, 1.0, 0.15);
                playSound(AncientSounds.MAW_DIG, 1.5f, 1.0f);
            }
            return;
        }
        int erupt = SINK + UNDER;
        // under the floor: it picks its spot early, then the spot is marked until it bursts out there
        // the marked ring follows its quarry for the first part of the telegraph, then holds still for the last
        // MARK_LOCK ticks (0.8 s: walking off a 2.4-block ring takes about 0.55 s); standing still means being under it
        if (attackTicks >= erupt - MARK && attackTicks <= erupt - MARK_LOCK) {
            Vec3 at = t != null ? t.position() : mark != null ? mark : position();
            mark = new Vec3(at.x, floorAt(at), at.z);
        }
        if (mark != null && attackTicks > erupt - MARK && attackTicks < erupt) {
            var floor = level.getBlockState(BlockPos.containing(mark).below());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), mark.x, mark.y + 0.1, mark.z, 6, ERUPT_RADIUS / 2.5, 0.05, ERUPT_RADIUS / 2.5, 0.1);
            if (attackTicks % 2 == 0) ring(mark, ERUPT_RADIUS, dust(0x9CE04A, 1.4f), 16);
            if ((attackTicks - (erupt - MARK)) % 8 == 1) level.playSound(null, BlockPos.containing(mark), AncientSounds.MAW_RUMBLE,
                net.minecraft.sounds.SoundSource.HOSTILE, 2.0f, 1.0f);
        }
        if (attackTicks >= erupt && mark != null) {
            teleportTo(mark.x, mark.y, mark.z);
            playSound(AncientSounds.MAW_ERUPT, 3.0f, 1.0f);
            var floor = level.getBlockState(BlockPos.containing(mark).below());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), mark.x, mark.y + 0.5, mark.z, 80, 1.4, 0.8, 1.4, 0.3);
            for (Player p : fighters()) {
                if (flat(mark, p) <= ERUPT_RADIUS && Math.abs(p.getY() - mark.y) < 3) {
                    hit(p, damage(AncientContent.CRUSH), ERUPT_DAMAGE, new Vec3(0, 0.9, 0));
                }
            }
            spits = 0;
            mark = null;
            startAttack(DAZED);
            setExposed(true);
        }
    }

    private void toIdle(int ticks) {
        idleFor = ticks;
        startAttack(IDLE);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (under() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPickable() {
        return !under() && super.isPickable();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AncientSounds.MAW_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AncientSounds.MAW_DEATH;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
