package com.starboundfrontier.spacecraft;

/**
 * Baseline characteristics of each Ad Astra rocket tier when treated as a spacecraft hull.
 * <p>
 * Ad Astra's tier remains the hull's <em>environmental rating</em> (which destinations it is certified for). Starbound
 * Frontier adds mass, tankage and component slots. Heavier hulls carry more fuel and more modules but pay for every
 * kilogram on every burn, so a light Tier 1 hull stays the cheapest Earth&ndash;Moon shuttle for the whole game.
 *
 * @param tier        Ad Astra rocket tier (1&ndash;4)
 * @param dryMass     tonnes, including the stock chemical engine
 * @param baseTank    built-in fuel capacity in millibuckets
 * @param moduleSlots utility/module slots (the engine slot is always present)
 */
public record HullClass(int tier, double dryMass, long baseTank, int moduleSlots) {

    public static final HullClass TIER_1 = new HullClass(1, 6.0, 4_000, 1);
    public static final HullClass TIER_2 = new HullClass(2, 9.0, 6_000, 2);
    public static final HullClass TIER_3 = new HullClass(3, 13.0, 8_000, 3);
    public static final HullClass TIER_4 = new HullClass(4, 18.0, 10_000, 4);

    /** Largest module count of any hull; sizes the loadout list. */
    public static final int MAX_MODULE_SLOTS = 4;

    public static HullClass forTier(int tier) {
        return switch (tier) {
            case 1 -> TIER_1;
            case 2 -> TIER_2;
            case 3 -> TIER_3;
            default -> tier >= 4 ? TIER_4 : TIER_1;
        };
    }
}
