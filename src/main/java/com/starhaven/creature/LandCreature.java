package com.starhaven.creature;

import com.starhaven.creature.Species.Trait;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The walking base (Viridia's herds and crawlers, Neridia's shore crabs, Vulkar's lava-field animals). Movement is
 * vanilla ground navigation over short paths (the goals only ever ask for spots a few blocks away, and a path is not
 * recomputed while the animal is already heading to about the same place), so it climbs steps, avoids drops and never
 * paths into lava (lava stays forbidden even for heat-proof species; they only lose their fear of standing beside it).
 *
 * <p>Its band is its ground: spots it picks stand on the species' {@code ground} blocks, with free air at its height
 * and no fluid at its feet, within {@code roam} blocks of home; outside that it walks home.
 */
public class LandCreature extends WildCreature {

    @Nullable private Vec3 target;

    public LandCreature(EntityType<? extends LandCreature> type, Level level, Species species) {
        super(type, level, species);
        if (species.has(Trait.HEAT_PROOF)) {
            setPathfindingMalus(PathType.DANGER_FIRE, 0);
            setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
        }
        if (species.has(Trait.AMPHIBIOUS)) setPathfindingMalus(PathType.WATER, 4);
        if (!level.isClientSide) goalSelector.addGoal(0, new FloatGoal(this));
        addGoals();
    }

    @Override
    protected float animSpeed() {
        double s = species.speed();
        return (float) Math.max(0.02, 1.5 * s * s);
    }

    // ------------------------------------------------------------------ Wildlife

    @Override
    public boolean inMedium() {
        return onGround() || isInWater();
    }

    @Override
    public void steer(Vec3 to, double factor) {
        Vec3 t = snap(to);
        if (t == null) return;
        double f = Mth.clamp(factor, 0.5, 1.8);
        if (target != null && !getNavigation().isDone() && target.distanceToSqr(t) < 2.25) {
            getNavigation().setSpeedModifier(f);
            return;
        }
        target = t;
        // no path = no move: walking straight could lead over a cliff or into lava
        getNavigation().moveTo(t.x, t.y, t.z, f);
    }

    @Override
    public void stopSteering() {
        getNavigation().stop();
        target = null;
    }

    @Override
    public boolean arrived() {
        return getNavigation().isDone();
    }

    @Override
    @Nullable
    public Vec3 randomSpot(int h, int v, @Nullable Vec3 around) {
        Vec3 base = around != null ? around : position();
        for (int i = 0; i < 10; i++) {
            int x = Mth.floor(base.x) + random.nextInt(2 * h + 1) - h;
            int z = Mth.floor(base.z) + random.nextInt(2 * h + 1) - h;
            if (!withinRoam(x + 0.5, z + 0.5, 0)) continue;
            BlockPos p = stand(x, Mth.floor(base.y) + v, z, 2 * v + 1);
            if (p != null) return Vec3.atBottomCenterOf(p);
        }
        return null;
    }

    @Override
    public boolean canGo(Vec3 to) {
        return withinRoam(to.x, to.z, 2) && snap(to) != null;
    }

    @Override
    public boolean inBand() {
        return withinRoam(getX(), getZ(), 4);
    }

    @Override
    @Nullable
    public Vec3 bandFix() {
        return Vec3.atBottomCenterOf(home());
    }

    // ------------------------------------------------------------------ ground

    /** A standing spot in the column at (x, z), scanning down from {@code top} at most {@code span} blocks. */
    @Nullable
    BlockPos stand(int x, int top, int z, int span) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, top, z);
        for (int k = 0; k < span; k++) {
            m.setY(top - k);
            if (!level().isLoaded(m)) return null;
            if (standable(level(), m, species)) return m.immutable();
        }
        return null;
    }

    /** The standing spot nearest a point (3 up to 3 down), or null. */
    @Nullable
    Vec3 snap(Vec3 to) {
        BlockPos p = stand(Mth.floor(to.x), Mth.floor(to.y) + 3, Mth.floor(to.z), 7);
        return p == null ? null : Vec3.atBottomCenterOf(p);
    }

    /**
     * Whether a land animal of this species can stand at {@code pos}: its ground below (sturdy on top, not lava),
     * nothing solid and no fluid where its body goes. Also the spawn rule's ground test.
     */
    public static boolean standable(BlockGetter level, BlockPos pos, Species sp) {
        BlockState below = level.getBlockState(pos.below());
        if (!below.isFaceSturdy(level, pos.below(), Direction.UP) || below.getFluidState().is(FluidTags.LAVA)) return false;
        if (sp.ground() != null && !sp.ground().test(below)) return false;
        int tall = Math.max(1, Mth.ceil(sp.height()));
        for (int k = 0; k < tall; k++) {
            BlockPos p = pos.above(k);
            BlockState s = level.getBlockState(p);
            if (!s.getFluidState().isEmpty() || !s.getCollisionShape(level, p).isEmpty()) return false;
        }
        return true;
    }
}
