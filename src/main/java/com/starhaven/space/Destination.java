package com.starhaven.space;

import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * Where a journey ends: a planet's surface (your last landing site there), a docking port, or a brand-new station
 * founded on arrival (needs an Orbital Station Kit in the cargo). Stage 7K adds a <em>region</em>: approximate
 * coordinates on the planet the ship is on (orbital repositioning); the ship lands on safe ground near them. A docking
 * port on the same planet as the ship is a landing-pad trip ({@link com.starhaven.ship.LocalTrips}). A <em>wreck</em>
 * (Stage 7K) is a derelict satellite the pilot has sighted in this orbit ({@link KnownWreck}): the region is then the
 * spot beside it where the ship keeps station.
 */
public record Destination(String planet, int dock, boolean newStation, @Nullable BlockPos region, int wreck) {

    public Destination(String planet, int dock, boolean newStation) {
        this(planet, dock, newStation, null, -1);
    }

    public Destination(String planet, int dock, boolean newStation, @Nullable BlockPos region) {
        this(planet, dock, newStation, region, -1);
    }

    public static Destination surface(Planet p) {
        return new Destination(p.id(), -1, false);
    }

    public static Destination dock(Dock d, Planet p) {
        return new Destination(p.id(), d.id, false);
    }

    public static Destination station(Planet orbit) {
        return new Destination(orbit.id(), -1, true);
    }

    /** Stage 7K: orbital repositioning to approximate coordinates on {@code p} (y is the surveyed ground, or 0). */
    public static Destination region(Planet p, BlockPos at) {
        return new Destination(p.id(), -1, false, at.immutable());
    }

    /** Stage 7K: a short hop to a sighted derelict satellite in orbit {@code p}, keeping station at {@code beside}. */
    public static Destination wreck(Planet p, KnownWreck w, BlockPos beside) {
        return new Destination(p.id(), -1, false, beside.immutable(), w.id);
    }

    /** The same destination with another region (the surveyed site, the spot beside a wreck). */
    public Destination withRegion(BlockPos at) {
        return new Destination(planet, dock, newStation, at.immutable(), wreck);
    }

    public Planet planetOrEarth() {
        return Planets.byId(planet).orElse(Planets.EARTH);
    }

    public String encode() {
        String base = planet + "|" + dock + "|" + (newStation ? 1 : 0);
        if (region == null) return base;
        String r = base + "|" + region.getX() + "," + region.getY() + "," + region.getZ();
        return wreck >= 0 ? r + "|w" + wreck : r;
    }

    public static Destination decode(String s) {
        if (s == null || s.isEmpty()) return null;
        String[] a = s.split("\\|");
        if (a.length < 3) return Planets.byId(s).map(Destination::surface).orElse(null); // Stage 1 saves: planet id only
        try {
            BlockPos region = null;
            if (a.length >= 4) {
                String[] c = a[3].split(",");
                if (c.length == 3) region = new BlockPos(Integer.parseInt(c[0].trim()), Integer.parseInt(c[1].trim()), Integer.parseInt(c[2].trim()));
                else if (c.length == 2) region = new BlockPos(Integer.parseInt(c[0].trim()), 0, Integer.parseInt(c[1].trim()));
                else return null;
            }
            int wreck = a.length >= 5 && a[4].startsWith("w") ? Integer.parseInt(a[4].substring(1)) : -1;
            return new Destination(a[0], Integer.parseInt(a[1]), a[2].equals("1"), region, wreck);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
