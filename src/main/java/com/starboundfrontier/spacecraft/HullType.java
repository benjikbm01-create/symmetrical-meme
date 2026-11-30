package com.starboundfrontier.spacecraft;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.starboundfrontier.spacecraft.ComponentCategory.*;

/**
 * A spacecraft hull: its bay layout and structural numbers.
 * <p>
 * <b>Basic</b> hulls are Ad Astra's Tier 1&ndash;4 rockets: a stock engine, generic bays, Ad Astra's own flight and
 * lander. <b>Crewed</b> hulls are Starbound Frontier spacecraft with walkable interiors, record-backed state and typed
 * bays; they have no stock engine and must be fitted before flight.
 *
 * @param id          stable id (stored in saves; never rename)
 * @param crewed      crewed spacecraft (record-backed, interior) vs basic Ad Astra rocket
 * @param rating      destination rating (equivalent to Ad Astra's rocket tier)
 * @param dryMass     tonnes without components
 * @param baseTank    built-in fuel capacity (mB)
 * @param baseCargo   built-in cargo slots
 * @param baseBattery built-in battery (energy)
 * @param maxMass     structural limit (t) for dry mass + cargo
 * @param bays        bay categories; index 0 is always the engine mount
 * @param interior    interior layout id, or empty for no interior
 */
public record HullType(String id, boolean crewed, int rating, double dryMass, long baseTank, int baseCargo,
                       long baseBattery, double maxMass, List<ComponentCategory> bays, Optional<String> interior) {

    /** Engine mount + 8 bays: the largest layout; sizes {@link SpacecraftLoadout}. */
    public static final int MAX_BAYS = 9;

    private static final Map<String, HullType> BY_ID = new LinkedHashMap<>();

    public static final HullType BASIC_1 = register(new HullType("basic_1", false, 1, 6.0, 4_000, 8, 0, 14, List.of(ENGINE, UNIVERSAL), Optional.empty()));
    public static final HullType BASIC_2 = register(new HullType("basic_2", false, 2, 9.0, 6_000, 8, 0, 20, List.of(ENGINE, UNIVERSAL, UNIVERSAL), Optional.empty()));
    public static final HullType BASIC_3 = register(new HullType("basic_3", false, 3, 13.0, 8_000, 8, 0, 28, List.of(ENGINE, UNIVERSAL, UNIVERSAL, UNIVERSAL), Optional.empty()));
    public static final HullType BASIC_4 = register(new HullType("basic_4", false, 4, 18.0, 10_000, 8, 0, 36, List.of(ENGINE, UNIVERSAL, UNIVERSAL, UNIVERSAL, UNIVERSAL), Optional.empty()));

    /** Efficient expedition craft: Moon, Mars, Venus, Mercury (with the right shielding). */
    public static final HullType SHUTTLE = register(new HullType("exploration_shuttle", true, 3, 10.0, 5_000, 9, 12_000, 26,
        List.of(ENGINE, TANK, TANK, CARGO, POWER, SYSTEMS, SYSTEMS, SHIELDING, STRUCTURE), Optional.of("shuttle")));
    /** Heavy hauler between established bases: huge hold, thirsty, needs strong engines to leave deep wells. */
    public static final HullType FREIGHTER = register(new HullType("industrial_freighter", true, 2, 18.0, 9_000, 18, 16_000, 70,
        List.of(ENGINE, TANK, TANK, CARGO, CARGO, CARGO, POWER, SYSTEMS, STRUCTURE), Optional.of("freighter")));

    private static HullType register(HullType type) {
        if (type.bays.isEmpty() || type.bays.getFirst() != ENGINE || type.bays.size() > MAX_BAYS) {
            throw new IllegalArgumentException("bad hull layout " + type.id);
        }
        BY_ID.put(type.id, type);
        return type;
    }

    public static HullType forTier(int tier) {
        return switch (tier) {
            case 1 -> BASIC_1;
            case 2 -> BASIC_2;
            case 3 -> BASIC_3;
            default -> tier >= 4 ? BASIC_4 : BASIC_1;
        };
    }

    public static Optional<HullType> byId(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static Iterable<HullType> all() {
        return BY_ID.values();
    }

    /** Bays excluding the engine mount (kept for Stage 1 callers). */
    public int moduleSlots() {
        return bays.size() - 1;
    }

    /** Basic rockets have a built-in stock engine; crewed hulls need an engine component. */
    public boolean hasStockEngine() {
        return !crewed;
    }

    public String translationKey() {
        return "hull.starbound_frontier." + id;
    }
}
