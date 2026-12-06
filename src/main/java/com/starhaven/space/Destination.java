package com.starhaven.space;

import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * Where a journey ends: a planet's surface (your last landing site there), a docking port, or a brand-new station
 * founded on arrival (needs an Orbital Station Kit in the cargo). Stage 7K adds a <em>region</em>: approximate
 * coordinates on the planet the ship is on (orbital repositioning); the ship lands on safe ground near them. A docking
 * port on the same planet as the ship is a landing-pad trip ({@link com.starhaven.ship.LocalTrips}).
 */
public record Destination(String planet, int dock, boolean newStation, @Nullable BlockPos region) {

    public Destination(String planet, int dock, boolean newStation) {
        this(planet, dock, newStation, null);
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

    public Planet planetOrEarth() {
        return Planets.byId(planet).orElse(Planets.EARTH);
    }

    public String encode() {
        String base = planet + "|" + dock + "|" + (newStation ? 1 : 0);
        return region == null ? base : base + "|" + region.getX() + "," + region.getY() + "," + region.getZ();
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
            return new Destination(a[0], Integer.parseInt(a[1]), a[2].equals("1"), region);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
