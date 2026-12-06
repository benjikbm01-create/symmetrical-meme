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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The first great guardian (a walking machine). Spoiler-free summary for code readers: four announced attacks — an
 * aimed slam on a marked spot (step out of the ring), a ring along the floor (jump it), a close spin (block it or keep
 * your distance), and once, when half broken, a call for help — and an armour that opens after its slam and its ring.
 * Full description: docs/spoilers/STAGE7_SPOILERS.md.
 */
public final class BastionEngine extends AncientGuardian {

    public static final int IDLE = 0, SLAM = 1, WAVE = 2, SPIN = 3, CALL = 4, STUCK = 5, VENT = 6;
    public static final int SLAM_WINDUP = 24, STUCK_TICKS = 34, WAVE_WINDUP = 30, VENT_TICKS = 24, SPIN_WINDUP = 16, CALL_WINDUP = 24;
    public static final double SLAM_RADIUS = 2.6, WAVE_SPEED = 0.6, WAVE_MAX = 14, SPIN_RADIUS = 4.6;
    public static final float SLAM_DAMAGE = 14, WAVE_DAMAGE = 8, SPIN_DAMAGE = 9;

    private Vec3 slamAt;
    private int idleFor = 40, slams;
    private boolean called;
    private final Set<UUID> waveHit = new HashSet<>();
    private final List<UUID> helpers = new ArrayList<>();

    public BastionEngine(EntityType<? extends Monster> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 300).add(Attributes.ARMOR, 12).add(Attributes.ARMOR_TOUGHNESS, 4)
            .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 48)
            .add(Attributes.ATTACK_DAMAGE, SPIN_DAMAGE).add(Attributes.STEP_HEIGHT, 1.5);
    }

    public Vec3 slamTarget() {
        return slamAt;
    }

    @Override
    protected void brain() {
        ServerLevel level = (ServerLevel) level();
        Player t = nearestFighter();
        entityData.set(PHASE, getHealth() <= getMaxHealth() * 0.5f ? 2 : 1);
        boolean two = phase() == 2;
        switch (attack()) {
            case IDLE -> {
                if (t == null) {
                    getNavigation().stop();
                    return;
                }
                getLookControl().setLookAt(t, 20, 20);
                if (attackTicks % 10 == 1 && distanceTo(t) > 3) getNavigation().moveTo(t, 1.0);
                if (attackTicks % 16 == 0 && getNavigation().isInProgress()) playSound(AncientSounds.BASTION_STEP, 1.2f, 1.0f);
                if (attackTicks < idleFor) return;
                getNavigation().stop();
                if (two && !called) startAttack(CALL);
                else if (distanceTo(t) < SPIN_RADIUS - 0.5 && lastAttack() != SPIN) startAttack(SPIN);
                else if (slams >= 2) startAttack(WAVE);
                else startAttack(SLAM);
            }
            case SLAM -> {
                if (attackTicks == 1) {
                    slamAt = t != null ? t.position() : position();
                    slamAt = new Vec3(slamAt.x, floorAt(slamAt), slamAt.z);
                    playSound(AncientSounds.BASTION_WINDUP, 2.0f, 1.0f);
                }
                getLookControl().setLookAt(slamAt.x, slamAt.y, slamAt.z);
                if (attackTicks % 2 == 0) ring(slamAt, SLAM_RADIUS, dust(0xFF5A3C, 1.6f), 18);
                if (attackTicks >= SLAM_WINDUP) {
                    playSound(AncientSounds.BASTION_SLAM, 3.0f, 1.0f);
                    var floor = level.getBlockState(BlockPos.containing(slamAt).below());
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), slamAt.x, slamAt.y + 0.2, slamAt.z, 60, SLAM_RADIUS / 2, 0.2, SLAM_RADIUS / 2, 0.3);
                    level.sendParticles(ParticleTypes.EXPLOSION, slamAt.x, slamAt.y + 0.5, slamAt.z, 2, 0.5, 0.2, 0.5, 0);
                    for (Player p : fighters()) {
                        if (flat(slamAt, p) <= SLAM_RADIUS && Math.abs(p.getY() - slamAt.y) < 2.5) {
                            hit(p, damage(AncientContent.CRUSH), SLAM_DAMAGE, new Vec3(0, 0.55, 0));
                        }
                    }
                    slams++;
                    startAttack(STUCK);
                    setExposed(true);
                }
            }
            case STUCK -> {
                if (attackTicks % 4 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, slamAt.x, slamAt.y + 0.8, slamAt.z, 4, 0.4, 0.3, 0.4, 0.05);
                if (attackTicks >= (two ? STUCK_TICKS - 8 : STUCK_TICKS)) {
                    setExposed(false);
                    toIdle(two ? 20 : 34);
                }
            }
            case WAVE -> {
                if (attackTicks == 1) playSound(AncientSounds.BASTION_CHARGE, 2.5f, 1.0f);
                Vec3 c = new Vec3(getX(), floorAt(position()), getZ());
                if (attackTicks < WAVE_WINDUP) {
                    if (attackTicks % 3 == 0) ring(c, 1.2 + attackTicks * 0.03, ParticleTypes.ELECTRIC_SPARK, 12);
                    return;
                }
                if (attackTicks == WAVE_WINDUP) {
                    playSound(AncientSounds.BASTION_SHOCKWAVE, 3.0f, 1.0f);
                    waveHit.clear();
                }
                double r = 1.5 + (attackTicks - WAVE_WINDUP) * WAVE_SPEED;
                ring(c, r, dust(0x6FE8FF, 1.8f), (int) (r * 7));
                for (Player p : fighters()) {
                    if (waveHit.contains(p.getUUID())) continue;
                    double d = flat(c, p);
                    if (Math.abs(d - r) < 0.75 && grounded(p) && Math.abs(p.getY() - c.y) < 1.2) {
                        waveHit.add(p.getUUID());
                        Vec3 out = p.position().subtract(c).multiply(1, 0, 1).normalize().scale(1.1);
                        hit(p, damage(AncientContent.SHOCKWAVE), WAVE_DAMAGE, new Vec3(out.x, 0.35, out.z));
                    }
                }
                if (r >= WAVE_MAX) {
                    slams = 0;
                    startAttack(VENT);
                    setExposed(true);
                }
            }
            case VENT -> {
                if (attackTicks % 3 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 2.4, getZ(), 3, 0.6, 0.2, 0.6, 0.03);
                if (attackTicks >= VENT_TICKS) {
                    setExposed(false);
                    toIdle(two ? 16 : 28);
                }
            }
            case SPIN -> {
                if (attackTicks == 1) playSound(AncientSounds.BASTION_SPIN, 2.0f, 1.0f);
                if (attackTicks % 2 == 0) ring(new Vec3(getX(), floorAt(position()), getZ()), SPIN_RADIUS, dust(0xFFB040, 1.2f), 20);
                if (attackTicks >= SPIN_WINDUP) {
                    DamageSource src = damageSources().mobAttack(this);
                    for (Player p : fighters()) {
                        if (flat(position(), p) <= SPIN_RADIUS && Math.abs(p.getY() - getY()) < 3.5) {
                            Vec3 out = p.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.2);
                            hit(p, src, SPIN_DAMAGE, new Vec3(out.x, 0.3, out.z));
                        }
                    }
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.5, getZ(), 8, 2, 0.3, 2, 0);
                    toIdle(two ? 14 : 24);
                }
            }
            case CALL -> {
                if (attackTicks == 1) playSound(AncientSounds.GUARDIAN_WAKE, 2.0f, 1.4f);
                List<Vec3> spots = helperSpots();
                for (Vec3 s : spots) level.sendParticles(ParticleTypes.ENCHANT, s.x, s.y + 1, s.z, 4, 0.4, 0.6, 0.4, 0.5);
                if (attackTicks >= CALL_WINDUP) {
                    for (Vec3 s : spots) {
                        Sentinel helper = AncientContent.SENTINEL.create(level);
                        if (helper == null) continue;
                        helper.moveTo(s.x, s.y, s.z, getYRot(), 0);
                        level.addFreshEntity(helper);
                        helpers.add(helper.getUUID());
                    }
                    called = true;
                    toIdle(20);
                }
            }
            default -> toIdle(20);
        }
    }

    private List<Vec3> helperSpots() {
        if (home == null) return List.of();
        return List.of(new Vec3(home.getX() + 7.5, home.getY(), home.getZ() + 0.5), new Vec3(home.getX() - 6.5, home.getY(), home.getZ() + 0.5));
    }

    private void toIdle(int ticks) {
        idleFor = ticks;
        startAttack(IDLE);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel sl) {
            for (UUID u : helpers) {
                Entity e = sl.getEntity(u);
                if (e != null && reason != RemovalReason.UNLOADED_TO_CHUNK) e.discard();
            }
        }
        super.remove(reason);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AncientSounds.BASTION_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AncientSounds.BASTION_DEATH;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
