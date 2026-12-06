package com.starhaven.creature;

import com.starhaven.creature.Species.Trait;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The flying and floating base (Viridia's gliders and moths, Aetheris' sky jellies and crystal fliers). It has no
 * gravity and no falling AI: {@link FlightControl} turns and pitches toward the wanted point and {@link #travel}
 * thrusts along the heading against air drag, like the swimmers.
 *
 * <p>The band: ground within the species' floor band below it, or an overhang (an island's underside, a canopy) within
 * its ceiling band above, and within {@code roam} blocks of home. Every spot it picks (wandering, fleeing, feeding,
 * perching) must be in that band and in a clear line of sight. Two hard guards keep it from ever drifting into a void:
 * when it finds neither ground nor overhang near it ("lost", checked every 10 ticks with a bounded probe) or sinks
 * more than {@code floorMax + 8} blocks below home, it may only climb, and the band goal flies it home.
 */
public class FlyingCreature extends WildCreature {

    /** Lowest a flier may go: this many blocks plus its floor band below home. */
    public static final int SINK_LIMIT = 8;

    private boolean lost;

    public FlyingCreature(EntityType<? extends FlyingCreature> type, Level level, Species species) {
        super(type, level, species);
        setNoGravity(true);
        this.moveControl = new FlightControl(this);
        this.lookControl = new LookControl(this) {
            @Override
            public void tick() {
                // heading and pitch come from FlightControl
            }
        };
        addGoals();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    protected float animSpeed() {
        return (float) species.speed();
    }

    // ------------------------------------------------------------------ Wildlife

    @Override
    public boolean inMedium() {
        return !isInWater() && !isInLava();
    }

    @Override
    public void steer(Vec3 target, double factor) {
        moveControl.setWantedPosition(target.x, target.y, target.z, factor);
    }

    @Override
    public void stopSteering() {
        moveControl.setWantedPosition(getX(), getY(), getZ(), 0);
    }

    @Override
    public boolean arrived() {
        return !moveControl.hasWanted() || moveControl.getSpeedModifier() <= 0;
    }

    @Override
    public boolean canGo(Vec3 target) {
        BlockPos p = BlockPos.containing(target);
        if (!level().isLoaded(p) || !fits(p) || !withinRoam(target.x, target.z, 1)) return false;
        if (!bandOk(probe(p), 1)) return false;
        return clear(position().add(0, getBbHeight() / 2, 0), target);
    }

    @Override
    @Nullable
    public Vec3 randomSpot(int h, int v, @Nullable Vec3 around) {
        Vec3 base = around != null ? around : position();
        for (int i = 0; i < 8; i++) {
            BlockPos p = BlockPos.containing(base.x + random.nextInt(2 * h + 1) - h, base.y + random.nextInt(2 * v + 1) - v,
                base.z + random.nextInt(2 * h + 1) - h);
            if (!level().isLoaded(p) || !fits(p) || !withinRoam(p.getX() + 0.5, p.getZ() + 0.5, 0)) continue;
            if (!bandOk(probe(p), 0)) continue;
            Vec3 c = Vec3.atBottomCenterOf(p).add(0, 0.2, 0);
            if (!clear(position().add(0, getBbHeight() / 2, 0), c.add(0, getBbHeight() / 2, 0))) continue;
            return c;
        }
        return null;
    }

    @Override
    public boolean bandAllows(Vec3 target) {
        BlockPos p = BlockPos.containing(target);
        return level().isLoaded(p) && fits(p) && bandOk(probe(p), 0);
    }

    @Override
    public boolean inBand() {
        if (!withinRoam(getX(), getZ(), 4)) return false;
        return bandOk(probe(blockPosition()), 3);
    }

    @Override
    @Nullable
    public Vec3 bandFix() {
        Vec3 homeAt = Vec3.atCenterOf(home());
        if (!withinRoam(getX(), getZ(), 4)) return homeAt;
        CreatureSpawning.Column col = probe(blockPosition());
        if (col.floor() < 0 && col.ceiling() < 0) return homeAt;
        int dy = 0;
        if (col.floor() >= 0 && col.floor() < species.floorMin()) dy = species.floorMin() - col.floor() + 1;
        else if (col.floor() > species.floorMax()) dy = Math.min(-2, species.floorMax() - col.floor());
        else if (col.floor() < 0) return homeAt;           // only an overhang above, and too far from it
        if (dy == 0) return null;
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        return position().add(look.x * 3, dy, look.z * 3);
    }

    /** The column through {@code p}: air below to the ground and above to an overhang, within the band's reach. */
    CreatureSpawning.Column probe(BlockPos p) {
        return CreatureSpawning.probeAir(level(), p, Math.max(species.ceilingMax(), 2) + SINK_LIMIT, species.floorMax() + SINK_LIMIT);
    }

    boolean bandOk(CreatureSpawning.Column col, int slack) {
        return CreatureSpawning.airBandOk(species, col, slack);
    }

    /** Air at the spot (and above it, for the big ones). */
    private boolean fits(BlockPos p) {
        if (!level().getBlockState(p).isAir()) return false;
        if (species.height() > 1.0f && !level().getBlockState(p.above()).isAir()) return false;
        if (species.width() > 1.0f) {
            return level().getBlockState(p.east()).isAir() && level().getBlockState(p.west()).isAir()
                && level().getBlockState(p.north()).isAir() && level().getBlockState(p.south()).isAir();
        }
        return true;
    }

    private boolean clear(Vec3 from, Vec3 to) {
        HitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        return hit.getType() == HitResult.Type.MISS;
    }

    /** Whether it must not descend: lost over a void, or too far below home. */
    public boolean mustClimb() {
        return lost || getY() < home().getY() - species.floorMax() - SINK_LIMIT;
    }

    public boolean lost() {
        return lost;
    }

    // ------------------------------------------------------------------ flight

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (tickCount + getId()) % 10 == 0) {
            CreatureSpawning.Column col = probe(blockPosition());
            lost = col.floor() < 0 && col.ceiling() < 0;
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance()) {
            super.travel(input);
            return;
        }
        Vec3 v = getDeltaMovement();
        if (isInWater() || isInLava()) {
            v = v.add(0, 0.05, 0);                          // bob back out
        } else if (restState() != 0) {
            v = v.scale(0.5);                               // perched: hold still
        } else {
            Vec3 dir = Vec3.directionFromRotation(getXRot(), getYRot());
            if (moveControl.hasWanted()) {
                Vec3 to = new Vec3(moveControl.getWantedX() - getX(), moveControl.getWantedY() - getY(), moveControl.getWantedZ() - getZ());
                // drifters push straight toward the point; everyone hovers in over the last couple of blocks
                if ((species.has(Trait.DRIFTER) || to.lengthSqr() < 6.25) && to.lengthSqr() > 1e-4) dir = to.normalize();
            }
            v = v.add(dir.scale(getSpeed() * 0.1));
            if (species.has(Trait.DRIFTER)) v = v.add(0, 0.0012 * Mth.sin(tickCount * 0.05f + getId()), 0);   // a slow bob
        }
        if (mustClimb() && v.y < 0.02) v = new Vec3(v.x, 0.02, v.z);
        setDeltaMovement(v);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.9));
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, BlockPos pos) {
        // fliers never fall
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    /**
     * Turns toward the wanted point at the species' turn rate (yaw and pitch) and sets the thrust: full when lined up,
     * less while turning, easing off near the target. Drifters pulse; gliders climb at reduced thrust.
     */
    static final class FlightControl extends MoveControl {
        private final FlyingCreature c;

        FlightControl(FlyingCreature c) {
            super(c);
            this.c = c;
        }

        @Override
        public void tick() {
            Species sp = c.species;
            if (operation != Operation.MOVE_TO || speedModifier <= 0 || c.restState() != 0) {
                c.setSpeed(c.getSpeed() * 0.8f);
                c.setXRot(rotlerp(c.getXRot(), 0, 2f));
                return;
            }
            double dx = wantedX - c.getX(), dy = wantedY - c.getY(), dz = wantedZ - c.getZ();
            double h = Math.sqrt(dx * dx + dz * dz), dist = Math.sqrt(h * h + dy * dy);
            if (dist < Math.max(0.3, sp.width() * 0.4)) {
                operation = Operation.WAIT;
                c.setSpeed(0);
                return;
            }
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
            float turnRate = sp.turnRate() * (float) Math.min(1.6, Math.max(1, speedModifier));
            if (h > 0.05) {
                float ny = rotlerp(c.getYRot(), yaw, turnRate);
                c.setYRot(ny);
                c.yBodyRot = ny;
                c.yHeadRot = ny;
            }
            float pitch = Mth.clamp((float) -(Mth.atan2(dy, h) * Mth.RAD_TO_DEG), -sp.maxPitch(), sp.maxPitch());
            c.setXRot(rotlerp(c.getXRot(), pitch, turnRate * 0.7f));
            float off = Mth.degreesDifferenceAbs(c.getYRot(), yaw);
            float align = sp.has(Trait.DRIFTER) || h < 0.6 ? 1 : Mth.clamp(Mth.cos(off * Mth.DEG_TO_RAD), 0.15f, 1);
            float ease = (float) Mth.clamp(dist / 2.0, 0.3, 1);
            float pulse = 1;
            if (sp.has(Trait.DRIFTER)) pulse = 0.15f + 0.85f * Math.max(0, Mth.sin(c.tickCount * sp.beat() + c.getId()));
            if (sp.has(Trait.GLIDER)) pulse *= dy > 0.5 ? 0.65f : 1.1f;
            c.setSpeed((float) (sp.speed() * speedModifier * align * ease * pulse));
        }
    }
}
