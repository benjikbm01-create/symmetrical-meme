package com.starboundfrontier.spacecraft;

import com.starboundfrontier.spacecraft.ComponentStats.InstallClass;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Stage 1 component catalogue. Each entry is deliberately a trade-off rather than a strict upgrade:
 * <ul>
 *     <li><b>Vacuum-Optimised Engine</b> &mdash; best for transfer burns and departures from stations, poor when
 *     climbing out of thick air. Orbital installation only.</li>
 *     <li><b>Heavy-Lift Booster</b> &mdash; cuts gravity losses on ascent (Earth, Venus) but wastes fuel in vacuum
 *     and is heavy.</li>
 *     <li><b>Auxiliary Fuel Tank</b> &mdash; more range, more mass. Fits any hull, installs anywhere.</li>
 *     <li><b>Orbital Cryotank</b> &mdash; a large tank that must be mated to the hull in zero gravity.</li>
 *     <li><b>Lattice Truss Frame</b> &mdash; trims hull mass by 15% at the cost of a module slot that could have
 *     held a tank.</li>
 *     <li><b>Guidance Computer</b> &mdash; Mercury photovoltaics; 12% cheaper transfer and docking burns.</li>
 *     <li><b>Ablative Heat Shield</b> &mdash; Mercury-tempered calorite; the atmosphere absorbs 60% more of each
 *     landing (Earth, Venus, Glacio; nothing on airless worlds), but it is heavy.</li>
 * </ul>
 */
public final class SpacecraftComponents {

    public static final ComponentStats VACUUM_ENGINE = ComponentStats.engine(1.0, 1.35, 0.70, 1.0, InstallClass.ORBITAL, 2);
    public static final ComponentStats HEAVY_LIFT_ENGINE = ComponentStats.engine(2.5, 0.90, 1.05, 0.70, InstallClass.GROUND, 2);
    public static final ComponentStats AUXILIARY_TANK = ComponentStats.tank(1.0, 2_500, InstallClass.GROUND, 1);
    public static final ComponentStats ORBITAL_CRYOTANK = ComponentStats.tank(3.0, 6_000, InstallClass.ORBITAL, 3);
    public static final ComponentStats LATTICE_FRAME = ComponentStats.structure(0.85, InstallClass.ORBITAL, 2);

    public static final ComponentStats GUIDANCE_COMPUTER = ComponentStats.avionics(0.3, 0.88, InstallClass.GROUND, 1);
    public static final ComponentStats HEAT_SHIELD = ComponentStats.heatShield(1.5, 1.6, InstallClass.GROUND, 2);

    private SpacecraftComponents() {}

    @Nullable
    public static ComponentStats stats(Item item) {
        return item instanceof SpacecraftComponentItem component ? component.stats() : null;
    }
}
