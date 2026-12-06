package com.starhaven.creature;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the shared goals in {@link CreatureGoals} need from an animal, independent of how it moves. Aquatic species use
 * {@link AquaticCreature}, walkers {@link LandCreature}, fliers and floaters {@link FlyingCreature}: each implements
 * this contract with its own movement, destination picking and habitat band, and gets flee, curiosity,
 * schooling/herding/flocking, territory, hunting, feeding, perching, hiding and wandering from the same goals.
 */
public interface Wildlife {

    PathfinderMob self();

    Species species();

    /** Head toward a point at {@code factor} × the species' cruising speed (no pathfinding: direct steering). */
    void steer(Vec3 target, double factor);

    void stopSteering();

    /** True once the last steering target is reached (or there is none). */
    boolean arrived();

    /** A random reachable spot within {@code h} blocks horizontally and {@code v} vertically that suits the species. */
    @Nullable Vec3 randomSpot(int h, int v, @Nullable Vec3 around);

    /** Whether a point suits the species and is reachable in a straight line. */
    boolean canGo(Vec3 target);

    /**
     * Stage 7J: whether a point it is told to hold (a formation slot) lies in its habitat band, so following never
     * takes it out of the band (fliers: ground or an overhang near; everyone else: always).
     */
    default boolean bandAllows(Vec3 target) {
        return true;
    }

    /** Whether it is inside its habitat band right now; if not, {@link #bandFix()} says where to go. */
    boolean inBand();

    @Nullable Vec3 bandFix();

    /** Its home spot (where it spawned): territorial species stay near it. */
    BlockPos home();

    /** A 0..100 display value synced to clients (warning flash, feeding gape). */
    int display();

    void setDisplay(int value);

    /** Whether it is in its element right now (water for swimmers; on the ground or wading for walkers; airborne). */
    default boolean inMedium() {
        return true;
    }

    /** Client animation state (plain numbers; see {@link CreatureAnim}). */
    CreatureAnim anim();

    /** 0 = active, 1 = resting (perched, curled up), 2 = buried. Synced; only land and air animals rest. */
    default int restState() {
        return 0;
    }

    default void setRestState(int state) {}

    /**
     * Stage 7F: the one it is fighting because it was provoked or alerted by its group (see
     * {@link CreatureGoals.FightGoal}); null = nobody. Never saved.
     */
    @Nullable
    default net.minecraft.world.entity.LivingEntity foe() {
        return null;
    }

    default void setFoe(@Nullable net.minecraft.world.entity.LivingEntity foe) {}
}
