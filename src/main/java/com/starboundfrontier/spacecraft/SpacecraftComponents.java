package com.starboundfrontier.spacecraft;

import earth.terrarium.adastra.common.tags.ModFluidTags;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import static com.starboundfrontier.spacecraft.ComponentCategory.*;

/**
 * The component catalogue. Every entry is a trade-off rather than a strict upgrade; ids are stable save data.
 *
 * <table>
 *   <tr><th>Component</th><th>Bay</th><th>Purpose / trade-off</th></tr>
 *   <tr><td>Vacuum-Optimised Engine</td><td>engine</td><td>best in space, weak in air, low lift; orbital fit</td></tr>
 *   <tr><td>Heavy-Lift Booster</td><td>engine</td><td>huge lift, cheaper ascents, wasteful in vacuum, heavy</td></tr>
 *   <tr><td>Cryogenic Engine</td><td>engine</td><td>efficient all-rounder, burns <b>only cryo fuel</b></td></tr>
 *   <tr><td>Auxiliary Fuel Tank</td><td>tank</td><td>+2,500 mB, +1 t</td></tr>
 *   <tr><td>Orbital Cryotank</td><td>tank</td><td>+6,000 mB, +3 t; orbital fit</td></tr>
 *   <tr><td>Cargo Module</td><td>cargo</td><td>+12 hold slots, +1.5 t (cargo itself also has mass)</td></tr>
 *   <tr><td>Battery Bank</td><td>power</td><td>+30,000 E storage</td></tr>
 *   <tr><td>Solar Array</td><td>power</td><td>recharges while parked in daylight, small storage</td></tr>
 *   <tr><td>Guidance Computer</td><td>systems</td><td>-12 % transfer/docking burns, costs power per launch</td></tr>
 *   <tr><td>Life Support Unit</td><td>systems</td><td>breathable interior while powered and supplied with oxygen</td></tr>
 *   <tr><td>Ablative Heat Shield</td><td>shielding</td><td>landings on Venus; cheaper atmospheric landings; wears out</td></tr>
 *   <tr><td>Radiation Shielding</td><td>shielding</td><td>landings on Mercury; heavy</td></tr>
 *   <tr><td>Lattice Truss Frame</td><td>structure</td><td>-15 % hull mass; orbital fit</td></tr>
 *   <tr><td>Landing Gear</td><td>structure</td><td>land on open ground without a Docking Clamp</td></tr>
 * </table>
 */
public final class SpacecraftComponents {

    public static final ComponentStats VACUUM_ENGINE = ComponentStats.builder(ENGINE)
        .mass(1.0).efficiency(1.35, 0.70).lift(14).orbital().minTier(2).wear(40, 0).build();
    public static final ComponentStats HEAVY_LIFT_ENGINE = ComponentStats.builder(ENGINE)
        .mass(2.5).efficiency(0.90, 1.05).ascent(0.70).lift(80).minTier(2).wear(50, 0).build();
    public static final ComponentStats CRYOGENIC_ENGINE = ComponentStats.builder(ENGINE)
        .mass(1.5).efficiency(1.20, 1.00).lift(36).fuel(ModFluidTags.EFFICIENT_FUEL).minTier(2).wear(35, 0).build();

    public static final ComponentStats AUXILIARY_TANK = ComponentStats.builder(TANK).mass(1.0).tank(2_500).build();
    public static final ComponentStats ORBITAL_CRYOTANK = ComponentStats.builder(TANK).mass(3.0).tank(6_000).orbital().minTier(3).build();

    public static final ComponentStats CARGO_MODULE = ComponentStats.builder(CARGO).mass(1.5).cargo(12).crewedOnly().build();

    public static final ComponentStats BATTERY_BANK = ComponentStats.builder(POWER).mass(0.8).battery(30_000).crewedOnly().build();
    public static final ComponentStats SOLAR_ARRAY = ComponentStats.builder(POWER).mass(0.6).battery(4_000).solar(20).crewedOnly().build();

    public static final ComponentStats GUIDANCE_COMPUTER = ComponentStats.builder(SYSTEMS)
        .mass(0.3).transfer(0.88).launchEnergy(1_500).wear(10, 0).build();
    public static final ComponentStats LIFE_SUPPORT_UNIT = ComponentStats.builder(SYSTEMS)
        .mass(1.2).oxygen(12_000).crewedOnly().build();

    public static final ComponentStats HEAT_SHIELD = ComponentStats.builder(SHIELDING)
        .mass(1.5).aerobrake(1.6).heat(1).minTier(2).wear(0, 60).build();
    public static final ComponentStats RADIATION_SHIELDING = ComponentStats.builder(SHIELDING)
        .mass(2.5).radiation(1).minTier(2).build();

    public static final ComponentStats LATTICE_FRAME = ComponentStats.builder(STRUCTURE).hullMass(0.85).orbital().minTier(2).build();
    public static final ComponentStats LANDING_GEAR = ComponentStats.builder(STRUCTURE).mass(0.8).landingGear().crewedOnly().wear(0, 15).build();

    private SpacecraftComponents() {}

    @Nullable
    public static ComponentStats stats(Item item) {
        return item instanceof SpacecraftComponentItem component ? component.stats() : null;
    }
}
