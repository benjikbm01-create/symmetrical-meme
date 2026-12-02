package com.starhaven.propulsion;

import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Upgrade;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Stage 6D propulsion: how a spacecraft's engines turn the standard journey ({@link Planets#transitTicks}) into its own
 * time, fuel and energy. One rule set for every class (shuttles, the Wayfarer and the Odyssey); {@code Travel.ticks}
 * and {@link ShipStats#fuelCost} delegate here.
 *
 * <p>A journey has a <b>phase</b> part (climb out, approach; every hop inside a planetary system is only phase) and a
 * <b>cruise</b> part (deep space between planets, or the whole crossing between stars). Each part runs on the best
 * installed engine that works there; engines never multiply. The progression (no tier makes an earlier one useless,
 * and no engine is best everywhere):
 * <table>
 *   <tr><th>engine</th><th>time</th><th>fuel</th><th>cost of running it</th></tr>
 *   <tr><td>chemical (no module)</td><td>standard</td><td>standard</td><td>nothing; no upgrade slot</td></tr>
 *   <tr><td>Efficient Engine</td><td>—</td><td>×0.8 on every journey</td><td>a slot</td></tr>
 *   <tr><td>Deep-Space Drive</td><td>×0.75 between planets</td><td>×0.75 between planets</td><td>needed for Jupiter/Saturn</td></tr>
 *   <tr><td>Ion Drive</td><td>×0.55 everywhere (hops too), ×0.8 between stars</td><td>—</td><td>nothing</td></tr>
 *   <tr><td>Fusion Drive</td><td>cruise ×0.35 between planets only</td><td>+250 ignition (× ship factor)</td><td>containment
 *       energy per second of cruise (battery; the Condor pays fuel)</td></tr>
 *   <tr><td>Interstellar Drive</td><td>needed between stars</td><td>×0.4 between stars</td><td>vessels only</td></tr>
 *   <tr><td>Fold Drive Mk II</td><td>×0.65 between stars</td><td>×0.3 between stars</td><td>fold charge per light year
 *       (battery); vessels only</td></tr>
 * </table>
 * The Stage 2–5 modules keep exactly their effects (GameTest {@code PropulsionGameTests.existingEnginesKeepTheirEffects}).
 * Energy and fuel are only moved, never made: the containment and fold charges come out of the battery when the
 * journey starts (the vessel's generator, the Odyssey's reactor or a powered dock put it there).
 */
public final class Propulsion {

    private Propulsion() {}

    /** The kind of journey, by what separates the two places. */
    public enum Leg {
        /** the same place (a short repositioning hop) */
        HOP,
        /** inside one planetary system (surface ↔ orbit, Earth ↔ Moon, a giant ↔ its moons, another star's worlds) */
        LOCAL,
        /** between planetary systems around one star */
        INTERPLANETARY,
        /** between stars */
        INTERSTELLAR
    }

    public static Leg leg(Planet from, Planet to) {
        if (from.equals(to)) return Leg.HOP;
        if (Planets.interstellar(from, to)) return Leg.INTERSTELLAR;
        if (from.body().equals(to.body()) || from.system().equals(to.system())) return Leg.LOCAL;
        return Leg.INTERPLANETARY;
    }

    // ------------------------------------------------------------------ the numbers (documented in STAGE6_PROPULSION.md)

    /** Ion Drive: every part of every journey inside a star system; between stars. (Stage 5, unchanged.) */
    public static final double ION = 0.55, ION_INTERSTELLAR = 0.8;
    /** Deep-Space Drive: time and fuel between planets. (Stage 4, unchanged.) */
    public static final double DEEP_SPACE = 0.75;
    /** Efficient Engine: fuel on every journey. (Stage 2, unchanged.) */
    public static final double EFFICIENT_FUEL = 0.8;
    /** Interstellar Drive: fuel between stars. (Stage 5, unchanged.) */
    public static final double INTERSTELLAR_FUEL = 0.4;
    /** Fusion Drive: the cruise between planets. */
    public static final double FUSION_CRUISE = 0.35;
    /** Fusion Drive: ignition fuel per journey between planets, before the ship's own fuel factor. */
    public static final int FUSION_IGNITION = 250;
    /** Fold Drive Mk II: time and fuel between stars. */
    public static final double FOLD = 0.65, FOLD_FUEL = 0.3;
    /** Energy per unit of fuel: the Wayfarer's auxiliary generator and the Odyssey's reactor (both 200 E per fuel). */
    public static final int ENERGY_PER_FUEL = 200;

    /** Containment power of a lit fusion torch, E per second of cruise: scales with the hull it pushes. */
    public static int fusionPower(ShipClass c) {
        return c == ShipClass.ODYSSEY ? 400 : 100;
    }

    /** Fold charge per light year crossed with the Fold Drive Mk II. */
    public static int foldEnergyPerLy(ShipClass c) {
        return c == ShipClass.ODYSSEY ? 3000 : 600;
    }

    // ------------------------------------------------------------------ engines

    /** Every propulsion option, in progression order (chemical = the hull's own engines, no module). */
    public enum Engine {
        CHEMICAL(null), EFFICIENT(Upgrade.EFFICIENT_ENGINE), DEEP_SPACE(Upgrade.DEEP_SPACE_DRIVE), ION(Upgrade.ION_DRIVE),
        FUSION(Upgrade.FUSION_DRIVE), INTERSTELLAR(Upgrade.INTERSTELLAR_DRIVE), FOLD(Upgrade.FOLD_DRIVE);

        @Nullable
        public final Upgrade upgrade;

        Engine(@Nullable Upgrade upgrade) {
            this.upgrade = upgrade;
        }

        public String id() {
            return name().toLowerCase();
        }

        public boolean fits(ShipClass c) {
            return upgrade == null || upgrade.fits(c);
        }

        public boolean installed(ShipStats s) {
            return upgrade == null || s.has(upgrade);
        }

        /** The engine's short name ("Fusion Drive"; the item is "Ship Upgrade: Fusion Drive"). */
        public Component displayName() {
            return Component.translatable("propulsion.starhaven.engine." + id());
        }

        @Nullable
        public static Engine of(Upgrade u) {
            for (Engine e : values()) if (e.upgrade == u) return e;
            return null;
        }
    }

    /** Time factor on the phase part (climb out and approach) of a journey. */
    public static double phaseFactor(@Nullable ShipStats s, Leg leg) {
        if (s == null) return 1.0;
        return switch (leg) {
            case HOP, INTERSTELLAR -> 1.0;
            case LOCAL -> s.has(Upgrade.ION_DRIVE) ? ION : 1.0;
            case INTERPLANETARY -> Math.min(s.has(Upgrade.ION_DRIVE) ? ION : 1.0, s.has(Upgrade.DEEP_SPACE_DRIVE) ? DEEP_SPACE : 1.0);
        };
    }

    /** The engine that drives the cruise of this leg (the fastest installed one that works there). */
    public static Engine cruiseEngine(@Nullable ShipStats s, Leg leg) {
        if (s == null) return Engine.CHEMICAL;
        return switch (leg) {
            case HOP, LOCAL -> s.has(Upgrade.ION_DRIVE) ? Engine.ION : Engine.CHEMICAL;
            case INTERPLANETARY -> s.has(Upgrade.FUSION_DRIVE) ? Engine.FUSION : s.has(Upgrade.ION_DRIVE) ? Engine.ION
                : s.has(Upgrade.DEEP_SPACE_DRIVE) ? Engine.DEEP_SPACE : Engine.CHEMICAL;
            case INTERSTELLAR -> s.has(Upgrade.FOLD_DRIVE) ? Engine.FOLD : s.has(Upgrade.ION_DRIVE) ? Engine.ION
                : s.has(Upgrade.INTERSTELLAR_DRIVE) ? Engine.INTERSTELLAR : Engine.CHEMICAL;
        };
    }

    /** Time factor on the cruise part. */
    public static double cruiseFactor(@Nullable ShipStats s, Leg leg) {
        Engine e = cruiseEngine(s, leg);
        return switch (leg) {
            case HOP, LOCAL -> e == Engine.ION ? ION : 1.0;
            case INTERPLANETARY -> switch (e) {
                case FUSION -> FUSION_CRUISE;
                case ION -> ION;
                case DEEP_SPACE -> DEEP_SPACE;
                default -> 1.0;
            };
            case INTERSTELLAR -> e == Engine.FOLD ? FOLD : e == Engine.ION ? ION_INTERSTELLAR : 1.0;
        };
    }

    /**
     * Journey ticks for this ship: phase and cruise at their engines' factors, then the server's time scale (percent),
     * never under 3 s. Same place: the fixed 3-second hop.
     */
    public static int ticks(Planet from, Planet to, @Nullable ShipStats s, int timePercent) {
        if (from.equals(to)) return 60;
        Leg leg = leg(from, to);
        int total = Planets.transitTicks(from, to), cruise = Planets.cruiseTicks(from, to);
        double raw = (total - cruise) * phaseFactor(s, leg) + cruise * cruiseFactor(s, leg);
        return (int) Math.max(60, Math.round(raw * timePercent / 100.0));
    }

    /**
     * The charge a drive takes for this journey, in energy: the fusion torch's containment for its cruise between
     * planets (power × cruise seconds at fusion speed, independent of the server's time scale), or the Fold Drive Mk II's
     * fold charge per light year. 0 for every other engine.
     */
    public static int driveCharge(ShipStats s, Planet from, Planet to) {
        Leg leg = leg(from, to);
        Engine e = cruiseEngine(s, leg);
        if (e == Engine.FUSION) {
            double seconds = Planets.cruiseTicks(from, to) * FUSION_CRUISE / 20.0;
            return (int) Math.round(fusionPower(s.ship()) * seconds);
        }
        if (e == Engine.FOLD) return (int) Math.round(foldEnergyPerLy(s.ship()) * Planets.lightYears(from, to));
        return 0;
    }

    /** What the battery gives at departure (ships with a battery: the Wayfarer, the Odyssey). */
    public static int batteryEnergy(ShipStats s, Planet from, Planet to) {
        return s.energyCapacity() > 0 ? driveCharge(s, from, to) : 0;
    }

    /**
     * Extra fuel a drive burns on this journey: the fusion torch's ignition (× the ship's fuel factor), and for a ship
     * without a battery (the Condor) the containment charge as fuel at {@link #ENERGY_PER_FUEL}.
     */
    public static int driveFuel(ShipStats s, Planet from, Planet to) {
        Leg leg = leg(from, to);
        if (cruiseEngine(s, leg) != Engine.FUSION) return 0;
        int fuel = (int) Math.ceil(FUSION_IGNITION * s.fuelFactor() - 1e-6);
        if (s.energyCapacity() <= 0) fuel += (driveCharge(s, from, to) + ENERGY_PER_FUEL - 1) / ENERGY_PER_FUEL;
        return fuel;
    }

    /** Fuel factor on the main burn of a leg for these stats (the drives' share; {@link ShipStats#fuelCost} applies it). */
    public static double legFuelFactor(ShipStats s, Planet from, Planet to) {
        double factor = s.fuelFactor();
        if (Planets.interstellar(from, to)) {
            if (s.has(Upgrade.FOLD_DRIVE)) factor *= FOLD_FUEL;
            else if (s.has(Upgrade.INTERSTELLAR_DRIVE)) factor *= INTERSTELLAR_FUEL;
        } else if (s.has(Upgrade.DEEP_SPACE_DRIVE) && !from.system().equals(to.system())) {
            factor *= DEEP_SPACE;
        }
        if (s.has(Upgrade.FUEL_RECYCLER)) factor *= com.starhaven.infra.Projects.RECYCLER_FUEL;   // Stage 6I
        return factor;
    }

    /** Whether this ship can drive a crossing between stars at all (an Interstellar Drive or the Fold Drive Mk II). */
    public static boolean hasStarDrive(ShipStats s) {
        return s.has(Upgrade.INTERSTELLAR_DRIVE) || s.has(Upgrade.FOLD_DRIVE);
    }

    /**
     * Energy a vessel needs in its battery to depart: the drive's charge, and for the Wayfarer (whose life support
     * draws on the same battery during the journey) what the crossing's life support will use on top. 0 when the drive
     * takes nothing (a journey without a charged drive is never held back by this).
     */
    public static int departureEnergy(ShipStats s, Planet from, Planet to, int timePercent) {
        int charge = batteryEnergy(s, from, to);
        if (charge <= 0) return 0;
        if (s.ship() == ShipClass.WAYFARER) {
            charge += com.starhaven.space.Vessels.LIFE_SUPPORT_PER_TICK * ticks(from, to, s, timePercent);
        }
        return charge;
    }
}
