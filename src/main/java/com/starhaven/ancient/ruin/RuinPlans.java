package com.starhaven.ancient.ruin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Plans of the ruins being generated, built on first use and kept in a small cache (world generation asks for the same
 * ruin once per chunk it touches, from several threads). A plan is a pure function of its key, so an evicted plan is
 * simply rebuilt.
 */
public final class RuinPlans {

    private static final Map<String, RuinPlan> CACHE = new LinkedHashMap<>(32, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, RuinPlan> e) {
            return size() > 24;
        }
    };

    private RuinPlans() {}

    public static RuinPlan plan(String design, String palette, BlockPos origin, Rotation rotation, long seed) {
        String key = design + "|" + palette + "|" + origin.asLong() + "|" + rotation.ordinal() + "|" + seed;
        synchronized (CACHE) {
            RuinPlan p = CACHE.get(key);
            if (p != null) return p;
        }
        RuinPlan p = build(design, palette, origin, rotation, seed);
        synchronized (CACHE) {
            RuinPlan prior = CACHE.putIfAbsent(key, p);
            return prior != null ? prior : p;
        }
    }

    /** A fresh plan (not cached): tests build designs with this. */
    public static RuinPlan build(String design, String palette, BlockPos origin, Rotation rotation, long seed) {
        RuinPlan p = new RuinPlan(origin, rotation, seed);
        RuinDesigns.Design d = RuinDesigns.get(design);
        d.builder().accept(new Build(p, Palette.of(palette), d, palette));
        p.box();
        return p;
    }
}
