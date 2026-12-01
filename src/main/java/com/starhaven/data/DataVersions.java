package com.starhaven.data;

import com.starhaven.Starhaven;

/**
 * Versions of Starhaven's saved data. Every store that Starhaven writes (player data, habitats, space data, ships,
 * vehicles, oxygen items and blocks) records the version it was written with; loading older data runs the one-time
 * migrations in {@link Migrations} and then writes the current version. Never reuse or renumber a version.
 *
 * <ul>
 *   <li>0 — anything written before Stage 4 (no version field). Oxygen was counted in ticks of breathing.</li>
 *   <li>4 — Stage 4: finite oxygen in O₂ units (1 unit = 1 s of breathing); reservoirs on ships and vehicles.</li>
 * </ul>
 */
public final class DataVersions {

    /** No version field: written by Stage 1 – 3.5. */
    public static final int LEGACY = 0;
    /** Stage 4: finite oxygen. */
    public static final int FINITE_OXYGEN = 4;
    /** The version this build writes. */
    public static final int CURRENT = FINITE_OXYGEN;

    /** The NBT key used by every store for its version. */
    public static final String KEY = "StarhavenDataVersion";

    private DataVersions() {}

    public static int read(net.minecraft.nbt.CompoundTag tag) {
        return tag.contains(KEY) ? tag.getInt(KEY) : LEGACY;
    }

    public static void write(net.minecraft.nbt.CompoundTag tag) {
        tag.putInt(KEY, CURRENT);
    }

    /** Logs a migration once per store, so server owners can see exactly what changed. */
    public static void log(String store, int from, String what) {
        Starhaven.LOG.info("[migrate] {} v{} -> v{}: {}", store, from, CURRENT, what);
    }
}
