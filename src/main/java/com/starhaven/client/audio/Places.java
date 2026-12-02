package com.starhaven.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import java.util.Set;

/**
 * Places by dimension id string, so planned destinations (starhaven:viridia, neridia, aetheris, vulkar) work the day
 * their dimensions are added, without new code here.
 */
public final class Places {

    /** No air to carry sound: the vacuum filter applies outside (water still carries sound). */
    private static final Set<String> AIRLESS = Set.of("starhaven:moon", "starhaven:earth_orbit", "starhaven:lunar_orbit",
        "starhaven:mars_orbit", "starhaven:mercury", "starhaven:asteroid_belt", "starhaven:jupiter_orbit", "starhaven:europa",
        "starhaven:saturn_orbit", "starhaven:enceladus");

    private Places() {}

    public static String id(Level level) {
        return level == null ? "" : level.dimension().location().toString();
    }

    public static String current() {
        return id(Minecraft.getInstance().level);
    }

    public static boolean airless(String dim) {
        return AIRLESS.contains(dim) || dim.startsWith("starhaven:") && dim.endsWith("_orbit")
            || AudioHooks.site(dim, null) != null;                     // Stage 6 deep-space sites
    }

    public static boolean starhaven(String dim) {
        return dim.startsWith("starhaven:");
    }
}
