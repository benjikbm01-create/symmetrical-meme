package com.starboundfrontier.spacecraft;

import java.util.EnumSet;
import java.util.Set;

/** What kind of bay a component needs. Hulls declare an ordered list of bay categories. */
public enum ComponentCategory {
    ENGINE,
    TANK,
    CARGO,
    POWER,
    SYSTEMS,
    SHIELDING,
    STRUCTURE,
    /** Bay type only: Ad Astra rockets' generic bays (Stage 1 compatible). */
    UNIVERSAL;

    /** Component categories a {@link #UNIVERSAL} bay accepts. */
    public static final Set<ComponentCategory> UNIVERSAL_ACCEPTS = EnumSet.of(TANK, SYSTEMS, SHIELDING, STRUCTURE);

    public boolean accepts(ComponentStats stats) {
        if (this == UNIVERSAL) return UNIVERSAL_ACCEPTS.contains(stats.category()) && !stats.crewedOnly();
        return this == stats.category();
    }

    public String translationKey() {
        return "category.starbound_frontier." + name().toLowerCase();
    }
}
