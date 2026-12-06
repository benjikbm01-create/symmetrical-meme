package com.starhaven.environment;

import com.starhaven.data.DataVersions;
import com.starhaven.environment.EnvironmentEvents.Kind;
import com.starhaven.environment.EnvironmentEvents.Phase;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * One world's environmental-event clock (Stage 7H): seconds with someone present ({@link #clock}), when the next event
 * is due on that clock, and the event in progress. Saved with the world ({@code starhaven_environment}), versioned
 * like every Starhaven store; a world from before 7H simply has none yet (it starts its clock on first visit).
 */
public final class EnvironmentState extends SavedData {

    private static final String NAME = "starhaven_environment";

    /** Seconds this world has had someone in it since the store was made. */
    long clock;
    /** {@link #clock} value at which the next event's warning begins (0 = not yet scheduled). */
    long nextAt;
    Kind kind = Kind.SOLAR_FLARE;
    Phase phase = Phase.NONE;
    /** Seconds left in the current phase. */
    int left;
    /** Events that reached their active phase here, and meteor impacts (for the records and tests). */
    int count, impacts;

    public static EnvironmentState get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(EnvironmentState::new, EnvironmentState::load, null), NAME);
    }

    public Kind kind() {
        return kind;
    }

    public Phase phase() {
        return phase;
    }

    public int left() {
        return left;
    }

    public long clock() {
        return clock;
    }

    /** Seconds of presence until the next warning (0 when one is under way). */
    public long untilNext() {
        return phase != Phase.NONE ? 0 : Math.max(0, nextAt - clock);
    }

    public int count() {
        return count;
    }

    public int impacts() {
        return impacts;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        DataVersions.write(tag);
        tag.putLong("Clock", clock);
        tag.putLong("NextAt", nextAt);
        tag.putInt("Kind", kind.ordinal());
        tag.putInt("Phase", phase.ordinal());
        tag.putInt("Left", left);
        tag.putInt("Count", count);
        tag.putInt("Impacts", impacts);
        return tag;
    }

    private static EnvironmentState load(CompoundTag tag, HolderLookup.Provider registries) {
        EnvironmentState s = new EnvironmentState();
        s.clock = tag.getLong("Clock");
        s.nextAt = tag.getLong("NextAt");
        s.kind = Kind.values()[Mth.clamp(tag.getInt("Kind"), 0, Kind.values().length - 1)];
        s.phase = Phase.values()[Mth.clamp(tag.getInt("Phase"), 0, Phase.values().length - 1)];
        s.left = tag.getInt("Left");
        s.count = tag.getInt("Count");
        s.impacts = tag.getInt("Impacts");
        return s;
    }
}
