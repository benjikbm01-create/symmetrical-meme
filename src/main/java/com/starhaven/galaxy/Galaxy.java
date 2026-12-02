package com.starhaven.galaxy;

import com.starhaven.discovery.Discoveries;
import com.starhaven.space.Travel;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.world.entity.player.Player;

/**
 * What a player knows about the galaxy, the same on both sides (discoveries are synced to their own client):
 * <ul>
 *   <li><b>charted</b> — Sol (home), any star whose route the player knows, any star they have stood at;</li>
 *   <li><b>resolvable</b> — named on the map: charted, Halcyon (named since Stage 5, charted by the navigation array), or
 *       a star an observatory survey can now resolve for them;</li>
 *   <li>everything else is an unknown point of light.</li>
 * </ul>
 * Crossing figures are the standard drive's (no upgrades), with the server's {@code travel.time_percent}.
 */
public final class Galaxy {

    private Galaxy() {}

    public static boolean charted(Player player, Planets.Star star) {
        if (star.equals(Planets.SOL)) return true;
        if (Discoveries.knows(player, Travel.routeResearch(star))) return true;
        for (Planet p : Planets.aroundStar(star)) if (Discoveries.knows(player, "visited_" + p.id())) return true;
        return false;
    }

    public static boolean resolvable(Player player, Planets.Star star) {
        if (charted(player, star) || star.equals(Planets.HALCYON_STAR)) return true;
        return SurveyTargets.forStar(star.id()).map(t -> t.resolvable(player)).orElse(false);
    }

    /** Standard-drive crossing time between two stars, with the server's travel time scale. */
    public static int crossingTicks(Planets.Star from, Planets.Star to) {
        if (from.equals(to)) return 0;
        return (int) Math.max(60, Math.round(Planets.interstellarTicks(from, to) * com.starhaven.config.StarhavenConfig.TRAVEL_TIME_PERCENT.get() / 100.0));
    }

    /** Base crossing fuel (before a ship's own efficiency and drive upgrades). */
    public static int crossingFuel(Planets.Star from, Planets.Star to) {
        return from.equals(to) ? 0 : Planets.interstellarFuel(from, to);
    }

    /** Whether the player has stood on (or orbited) this place. Earth counts: everyone starts there. */
    public static boolean visited(Player player, Planet p) {
        return p == Planets.EARTH || Discoveries.knows(player, "visited_" + p.id());
    }
}
