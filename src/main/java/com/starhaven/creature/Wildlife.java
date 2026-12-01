package com.starhaven.creature;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the shared goals in {@link CreatureGoals} need from an animal, independent of how it moves. Aquatic species use
 * {@link AquaticCreature}; a land or flying base (Viridia's forests, Aetheris' crystal fields) implements the same
 * contract with its own movement, destination picking and habitat band, and gets flee, curiosity, schooling/flocking,
 * territory, hunting and wandering for free.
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

    /** Whether it is inside its habitat band right now; if not, {@link #bandFix()} says where to go. */
    boolean inBand();

    @Nullable Vec3 bandFix();

    /** Its home spot (where it spawned): territorial species stay near it. */
    BlockPos home();

    /** A 0..100 display value synced to clients (warning flash, feeding gape). */
    int display();

    void setDisplay(int value);
}
