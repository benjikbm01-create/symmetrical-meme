package com.starhaven.space;

import com.starhaven.world.Planet;
import com.starhaven.world.Planets;

/**
 * Where a journey ends: a planet's surface (your last landing site there), a docking port, or a brand-new station
 * founded on arrival (needs an Orbital Station Kit in the cargo).
 */
public record Destination(String planet, int dock, boolean newStation) {

    public static Destination surface(Planet p) {
        return new Destination(p.id(), -1, false);
    }

    public static Destination dock(Dock d, Planet p) {
        return new Destination(p.id(), d.id, false);
    }

    public static Destination station(Planet orbit) {
        return new Destination(orbit.id(), -1, true);
    }

    public Planet planetOrEarth() {
        return Planets.byId(planet).orElse(Planets.EARTH);
    }

    public String encode() {
        return planet + "|" + dock + "|" + (newStation ? 1 : 0);
    }

    public static Destination decode(String s) {
        if (s == null || s.isEmpty()) return null;
        String[] a = s.split("\\|");
        if (a.length < 3) return Planets.byId(s).map(Destination::surface).orElse(null); // Stage 1 saves: planet id only
        try {
            return new Destination(a[0], Integer.parseInt(a[1]), a[2].equals("1"));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
