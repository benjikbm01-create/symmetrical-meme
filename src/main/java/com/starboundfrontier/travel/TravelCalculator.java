package com.starboundfrontier.travel;

import com.starboundfrontier.space.CelestialBodies;
import com.starboundfrontier.space.CelestialBody;
import com.starboundfrontier.spacecraft.ComponentStats;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The Starbound Frontier travel model: an accessible, delta-v based approximation of rocket flight.
 *
 * <h2>Delta-v (km/s)</h2>
 * A trip is split into up to four legs:
 * <ol>
 *     <li><b>Ascent</b> &mdash; surface to low orbit of the origin (skipped when departing from orbit/a station).
 *     Scaled by the engine's ascent multiplier.</li>
 *     <li><b>Transfer</b> &mdash; low orbit to low orbit. Moons add their {@code parent_transfer}. Planets in the
 *     same system add {@code 2.5 + 8 &times; |r1 - r2|} (radii in AU). Different systems add an interstellar leg
 *     of {@value #INTERSTELLAR_DV} km/s plus escape burns.</li>
 *     <li><b>Descent</b> &mdash; low orbit to the surface; thick atmospheres aerobrake away up to 85% of it.</li>
 *     Guidance modules scale transfer and docking legs; heat shields raise the aerobraking share of descents.
 *     <li><b>Docking</b> &mdash; a small rendezvous burn ({@value #DOCKING_DV} km/s) when arriving at a station or
 *     orbit.</li>
 * </ol>
 *
 * <h2>Fuel (millibuckets)</h2>
 * {@code fuel = K x mass(t) / fuelDensity x sum(leg dv / engine efficiency for that leg)} with
 * {@code K = }{@value #MB_PER_TONNE_KMS}. Legs that pass through atmosphere use an efficiency blended between the
 * engine's vacuum and atmospheric ratings by the atmosphere's density. Fuel mass is folded into {@code K} so the
 * formula stays linear and predictable for players.
 */
public final class TravelCalculator {

    public static final double MB_PER_TONNE_KMS = 25.0;
    public static final double INTERSTELLAR_DV = 30.0;
    public static final double ESCAPE_DV = 1.5;
    public static final double DOCKING_DV = 0.3;
    public static final double PLANET_TRANSFER_BASE = 2.5;
    public static final double PLANET_TRANSFER_PER_AU = 8.0;

    private TravelCalculator() {}

    /**
     * @param originBody   body the spacecraft is at
     * @param originOrbit  true when departing from that body's orbit (station), false from its surface
     * @param destBody     target body
     * @param destType     target site type
     * @param stats        spacecraft stats (mass, engine)
     * @param fuelDensity  {@link FuelGrade} density of the fuel that will be burned
     */
    public static TravelEstimate estimate(CelestialBody originBody, boolean originOrbit, CelestialBody destBody,
                                          Destination.Type destType, SpacecraftStats stats, double fuelDensity) {
        ComponentStats engine = stats.engine();

        double ascent = originOrbit ? 0 : originBody.ascent() * engine.ascentMultiplier();
        Transfer raw = transfer(originBody, destBody);
        Transfer transfer = new Transfer(raw.dv * stats.transferMultiplier(), raw.interstellar);
        boolean landing = destType == Destination.Type.SURFACE;
        double descent = landing ? destBody.descent(stats.aerobrakeMultiplier()) : 0;
        double docking = landing ? 0 : DOCKING_DV * stats.transferMultiplier();

        // Same body, same site: nothing to do (e.g. surface -> same surface is filtered by the navigation UI).
        double vac = engine.vacuumEfficiency();
        double ascentEff = blend(vac, engine.atmosphericEfficiency(), originBody.atmosphere());
        double descentEff = blend(vac, engine.atmosphericEfficiency(), destBody.atmosphere());

        double effectiveDv = ascent / ascentEff + transfer.dv / vac + docking / vac + descent / descentEff;
        long fuel = (long) Math.ceil(MB_PER_TONNE_KMS * stats.totalMass() * effectiveDv / fuelDensity);
        return new TravelEstimate(ascent, transfer.dv, descent, docking, transfer.interstellar, fuel);
    }

    private static double blend(double vacuum, double atmospheric, double density) {
        double t = Math.min(1.0, Math.max(0.0, density));
        return vacuum + (atmospheric - vacuum) * t;
    }

    record Transfer(double dv, boolean interstellar) {}

    static Transfer transfer(CelestialBody a, CelestialBody b) {
        if (a.dimension().equals(b.dimension())) return new Transfer(0, false);
        CelestialBody planetA = planetOf(a);
        CelestialBody planetB = planetOf(b);
        double local = localLeg(a) + localLeg(b);
        if (!a.system().equals(b.system())) {
            return new Transfer(local + ESCAPE_DV + INTERSTELLAR_DV + ESCAPE_DV, true);
        }
        if (planetA.dimension().equals(planetB.dimension())) {
            // Moon <-> its own parent, or between two moons of the same planet.
            return new Transfer(local, false);
        }
        double interplanetary = PLANET_TRANSFER_BASE + PLANET_TRANSFER_PER_AU * Math.abs(planetA.orbitRadius() - planetB.orbitRadius());
        return new Transfer(local + interplanetary, false);
    }

    private static double localLeg(CelestialBody body) {
        return body.isMoon() ? body.parentTransfer() : 0;
    }

    private static CelestialBody planetOf(CelestialBody body) {
        if (!body.isMoon()) return body;
        @Nullable CelestialBody parent = CelestialBodies.INSTANCE.get(body.parent().get());
        return parent != null ? parent : body;
    }

    /** Ticks spent in the travel state for a journey; longer trips feel longer without becoming tedious. */
    public static int transitTicks(TravelEstimate estimate) {
        if (estimate.interstellar()) return 20 * 30;
        double dv = estimate.transfer() + estimate.docking();
        return (int) Math.max(60, Math.min(400, 60 + dv * 24));
    }

    public static boolean sameBody(ResourceLocation a, ResourceLocation b) {
        return a.equals(b);
    }
}
