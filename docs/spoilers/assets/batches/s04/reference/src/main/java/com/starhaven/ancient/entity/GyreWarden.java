package com.starhaven.ancient.entity;

import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.AncientSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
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
 * The third great guardian (a floating machine). Spoiler-free summary for code readers: it fires aimed shards one by
 * one after a visible charge (keep moving, or block), draws everyone in before a blast (get out of reach or behind
 * cover), and comes down to the floor to cool — its guard down — before a ring sweeps the floor (jump it). Full
 * description: docs/spoilers/STAGE7_SPOILERS.md.
 */
public final class GyreWarden extends AncientGuardian {

    public static final int DRIFT = 0, VOLLEY = 1, PULSE = 2, DESCEND = 3, COOL = 4, SWEEP = 5, RISE = 6, OPEN = 7;
    public static final int VOLLEY_WINDUP = 24, VOLLEY_GAP = 4, OPEN_TICKS = 30, PULSE_WINDUP = 36, DESCEND_TICKS = 20, COOL_TICKS = 50,
        SWEEP_WINDUP = 20, RISE_TICKS = 20;
    public static final double PULSE_RADIUS = 5.5, PULL_RADIUS = 12, HOVER = 5.0, SWEEP_SPEED = 0.55, SWEEP_MAX = 8;
    public static final float SHARD_DAMAGE = 6, PULSE_DAMAGE = 9, SWEEP_DAMAGE = 7;

    private int idleFor = 40, cycle;
    private final Set<UUID> sweepHit = new HashSet<>();

    public GyreWarden(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 280).add(Attributes.ARMOR, 14).add(Attributes.ARMOR_TOUGHNESS, 4)
            .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48)
            .add(Attributes.ATTACK_DAMAGE, SWEEP_DAMAGE).add(Attributes.FLYING_SPEED, 0.2);
    }

    private int volleySize() {
        return phase() == 2 ? 7 : 5;
    }

    /** Steers toward a point (no gravity: it floats). */
    private void steer(Vec3 to, double speed) {
        Vec3 d = to.subtract(position());
        double len = d.length();
        if (len < 0.05) {
            setDeltaMovement(getDeltaMovement().scale(0.5));
            return;
        }
        Vec3 v = d.scale(Math.min(speed, len) / len);
        setDeltaMovement(getDeltaMovement().scale(0.6).add(v.scale(0.4)));
        hasImpulse = true;
    }

    private Vec3 floorPoint() {
        return home == null ? position() : new Vec3(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
    }

    @Override
    protected void brain() {
        ServerLevel level = (ServerLevel) level();
        Player t = nearestFighter();
        entityData.set(PHASE, getHealth() <= getMaxHealth() * 0.5f ? 2 : 1);
        boolean two = phase() == 2;
        Vec3 floor = floorPoint();
        if (t != null) getLookControl().setLookAt(t, 20, 20);
        switch (attack()) {
            case DRIFT -> {
                // a slow orbit round the middle of the arena, above head height
                double a = tickCount * 0.02;
                steer(floor.add(Math.cos(a) * 4, HOVER, Math.sin(a) * 4), 0.12);
                if (attackTicks % 40 == 1) playSound(AncientSounds.GYRE_HUM, 1.5f, 1.0f);
                if (t == null || attackTicks < idleFor) return;
                int step = cycle++ % 4;
                startAttack(step == 1 ? PULSE : step == 3 ? DESCEND : VOLLEY);
            }
            case VOLLEY -> {
                setDeltaMovement(getDeltaMovement().scale(0.7));
                if (attackTicks == 1) playSound(AncientSounds.GYRE_CHARGE, 2.0f, 1.0f);
                int n = volleySize();
                for (int i = 0; i < n; i++) {
                    int fireAt = VOLLEY_WINDUP + i * VOLLEY_GAP;
                    if (attackTicks > fireAt) continue;
                    Vec3 p = shardPoint(i, n);
                    level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
                    if (attackTicks == fireAt && t != null) {
                        Vec3 v = t.getEyePosition().subtract(0, 0.3, 0).subtract(p).normalize().scale(1.0);
                        AncientBolt.shoot(level, this, AncientBolt.SHARD, p, v, SHARD_DAMAGE);
                        playSound(AncientSounds.GYRE_SHARD, 1.6f, 0.9f + 0.05f * i);
                    }
                }
                if (attackTicks >= VOLLEY_WINDUP + (n - 1) * VOLLEY_GAP + 2) {
                    startAttack(OPEN);
                    setExposed(true);
                }
            }
            case OPEN -> {
                setDeltaMovement(getDeltaMovement().scale(0.7));
                if (attackTicks % 4 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.5, getZ(), 4, 0.6, 0.6, 0.6, 0.05);
                if (attackTicks >= OPEN_TICKS) {
                    setExposed(false);
                    toDrift(two ? 18 : 30);
                }
            }
            case PULSE -> {
                setDeltaMovement(getDeltaMovement().scale(0.7));
                if (attackTicks == 1) playSound(AncientSounds.GYRE_PULL, 2.5f, 1.0f);
                Vec3 c = position().add(0, getBbHeight() / 2, 0);
                if (attackTicks < PULSE_WINDUP) {
                    for (Player p : fighters()) {
                        Vec3 to = c.subtract(p.position());
                        double d = to.length();
                        if (d > PULL_RADIUS || d < 1.5) continue;
                        Vec3 pull = to.multiply(1, 0, 1).normalize().scale(0.045);
                        p.push(pull.x, 0, pull.z);
                        p.hurtMarked = true;
                        if (attackTicks % 3 == 0) level.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 2, 0.3, 0.5, 0.3, 0.02);
                    }
                    if (attackTicks % 2 == 0) ring(new Vec3(getX(), floor.y, getZ()), PULSE_RADIUS, dust(0xC080FF, 1.5f), 22);
                    return;
                }
                playSound(AncientSounds.GYRE_BLAST, 3.0f, 1.0f);
                level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 60, 2, 2, 2, 0.4);
                for (Player p : fighters()) {
                    double d = p.position().add(0, 1, 0).distanceTo(c);
                    if (d > PULSE_RADIUS + 1.0 || covered(c, p.getEyePosition())) continue;
                    Vec3 out = p.position().subtract(c).multiply(1, 0, 1).normalize().scale(1.6);
                    hit(p, damage(AncientContent.SHOCKWAVE), PULSE_DAMAGE, new Vec3(out.x, 0.4, out.z));
                }
                toDrift(two ? 18 : 30);
            }
            case DESCEND -> {
                steer(floor.add(0, 0.6, 0), 0.22);
                if (attackTicks >= DESCEND_TICKS) {
                    startAttack(COOL);
                    setExposed(true);
                    playSound(AncientSounds.GUARDIAN_REST, 1.5f, 1.4f);
                }
            }
            case COOL -> {
                steer(floor.add(0, 0.6, 0), 0.1);
                if (attackTicks % 3 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.2, getZ(), 2, 1.0, 0.2, 1.0, 0.02);
                if (attackTicks >= COOL_TICKS) {
                    setExposed(false);
                    startAttack(SWEEP);
                    sweepHit.clear();
                    playSound(AncientSounds.GYRE_SWEEP, 2.5f, 1.0f);
                }
            }
            case SWEEP -> {
                steer(floor.add(0, 0.6, 0), 0.1);
                Vec3 c = new Vec3(getX(), floor.y, getZ());
                if (attackTicks < SWEEP_WINDUP) {
                    if (attackTicks % 2 == 0) ring(c, 1.6, dust(0xFFE070, 1.6f), 14);
                    return;
                }
                double r = 1.6 + (attackTicks - SWEEP_WINDUP) * SWEEP_SPEED;
                ring(c, r, dust(0xFFE070, 1.8f), (int) (r * 7));
                for (Player p : fighters()) {
                    if (sweepHit.contains(p.getUUID())) continue;
                    if (Math.abs(flat(c, p) - r) < 0.75 && grounded(p) && Math.abs(p.getY() - c.y) < 1.2) {
                        sweepHit.add(p.getUUID());
                        Vec3 out = p.position().subtract(c).multiply(1, 0, 1).normalize();
                        hit(p, damage(AncientContent.SHOCKWAVE), SWEEP_DAMAGE, new Vec3(out.x, 0.3, out.z));
                    }
                }
                if (r >= SWEEP_MAX) startAttack(RISE);
            }
            case RISE -> {
                steer(floor.add(0, HOVER, 0), 0.2);
                if (attackTicks >= RISE_TICKS) toDrift(two ? 14 : 26);
            }
            default -> toDrift(20);
        }
    }

    /** Where shard {@code i} of {@code n} gathers before it is fired: a ring round the guardian, turning. */
    public Vec3 shardPoint(int i, int n) {
        double a = i * Math.PI * 2 / n + tickCount * 0.05;
        return position().add(Math.cos(a) * 2.2, getBbHeight() / 2 + Math.sin(a * 2) * 0.4, Math.sin(a) * 2.2);
    }

    private void toDrift(int ticks) {
        idleFor = ticks;
        startAttack(DRIFT);
    }

    @Override
    public void travel(Vec3 input) {
        // floats: its own steering moves it (no gravity, little drag)
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.9));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AncientSounds.GYRE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AncientSounds.GYRE_DEATH;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {}

    @Override
    public boolean fireImmune() {
        return true;
    }

    static float wobble(float t) {
        return Mth.sin(t * 0.1f);
    }
}
