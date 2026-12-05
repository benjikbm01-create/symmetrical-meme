package com.starhaven.geology;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Counters for the world checks only ({@code -Dstarhaven.geologystats=true}; off and free otherwise): per feature
 * configuration, how often it was tried and placed, the time spent in it and the first few places it went.
 */
public final class GeologyStats {

    public static final boolean ENABLED = Boolean.getBoolean("starhaven.geologystats");

    public static final class Stat {
        public int tried, placed;
        public long nanos;
        public final List<BlockPos> where = new ArrayList<>();
    }

    private static final Map<Object, Stat> BY_CONFIG = Collections.synchronizedMap(new IdentityHashMap<>());

    private GeologyStats() {}

    static void record(Object config, BlockPos at, long nanos, boolean placed) {
        if (!ENABLED) return;
        synchronized (BY_CONFIG) {
            Stat s = BY_CONFIG.computeIfAbsent(config, k -> new Stat());
            s.tried++;
            s.nanos += nanos;
            if (placed) {
                s.placed++;
                if (s.where.size() < 6) s.where.add(at.immutable());
            }
        }
    }

    /** The counters of one feature configuration (null if it never ran). */
    public static Stat of(Object config) {
        synchronized (BY_CONFIG) {
            return BY_CONFIG.get(config);
        }
    }
}
