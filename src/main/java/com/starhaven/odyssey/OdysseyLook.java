package com.starhaven.odyssey;

import com.starhaven.space.VesselRecord;
import net.minecraft.network.chat.Component;

/**
 * Stage 7H (§75) — the Odyssey's small look options, set by its owner or captain on the People page: the colour of the
 * cabin lights, of the hangar's lights and of the berths' lights. Colour only (the light level does not change), shared
 * by everyone aboard, kept in the vessel record ({@code Look}, absent = all white, which is how the ship looked before).
 * No upkeep, nothing breaks.
 */
public final class OdysseyLook {

    /** The zones a light can be in. */
    public static final int CABIN = 0, HANGAR = 1, BERTHS = 2;
    public static final String[] ZONES = {"cabin", "hangar", "berths"};
    /** The themes: white (as built), warm, cool, amber (night), green, violet. */
    public static final String[] THEMES = {"white", "warm", "cool", "amber", "green", "violet"};
    public static final int[] COLOURS = {0xFFFFFF, 0xFFDCA8, 0xB4D8FF, 0xFFB050, 0xB0F0B8, 0xD8B8FF};

    private OdysseyLook() {}

    /** The theme of one zone (0..THEMES-1). */
    public static int theme(int look, int zone) {
        int t = (look >> (zone * 4)) & 0xF;
        return t < THEMES.length ? t : 0;
    }

    /** The look with one zone moved on to its next theme. */
    public static int next(int look, int zone) {
        int t = (theme(look, zone) + 1) % THEMES.length;
        return (look & ~(0xF << (zone * 4))) | (t << (zone * 4));
    }

    /** The tint of a light at a local position inside an Odyssey cell (see {@link OdysseyLayout}). */
    public static int tint(int look, int x, int y, int z) {
        return COLOURS[theme(look, zoneAt(x, y, z))];
    }

    public static int zoneAt(int x, int y, int z) {
        return OdysseyLayout.roomAt(x, y, z).map(r -> switch (r.id()) {
            case "hangar", "hangar_prep", "vehicle_bay" -> HANGAR;
            case "quarters_starboard", "quarters_port" -> BERTHS;
            default -> CABIN;
        }).orElse(CABIN);
    }

    public static Component themeName(int look, int zone) {
        return Component.translatable("odyssey.starhaven.look.theme." + THEMES[theme(look, zone)]);
    }

    /** Owner/captain action: the next theme for a zone. */
    public static Component cycle(VesselRecord v, String zoneArg) {
        int zone;
        try {
            zone = Integer.parseInt(zoneArg);
        } catch (NumberFormatException e) {
            return Component.empty();
        }
        if (zone < 0 || zone >= ZONES.length) return Component.empty();
        v.look = next(v.look, zone);
        return Component.translatable("odyssey.starhaven.look.set", Component.translatable("odyssey.starhaven.look.zone." + ZONES[zone]),
            themeName(v.look, zone));
    }
}
