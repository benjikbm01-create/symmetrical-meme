package com.starhaven.space;

import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;
import java.util.Set;

/** A ship's effective numbers: class base values changed by its installed upgrades. */
public record ShipStats(ShipClass ship, Set<Upgrade> upgrades) {

    public static ShipStats of(ShipClass ship, Container upgradeSlots) {
        Set<Upgrade> set = EnumSet.noneOf(Upgrade.class);
        for (int i = 0; i < upgradeSlots.getContainerSize(); i++) {
            ItemStack s = upgradeSlots.getItem(i);
            Upgrade u = Upgrade.of(s);
            if (u != null && u.fits(ship)) set.add(u);
        }
        return new ShipStats(ship, set);
    }

    public boolean has(Upgrade u) {
        return upgrades.contains(u);
    }

    public int fuelCapacity() {
        return has(Upgrade.FUEL_POD) ? ship.fuelCapacity * 3 / 2 : ship.fuelCapacity;
    }

    public int cargoSlots() {
        return ship.cargoSlots == 0 ? 0 : Math.min(36, ship.cargoSlots + (has(Upgrade.CARGO_POD) ? 9 : 0));
    }

    public int energyCapacity() {
        return has(Upgrade.BATTERY_PACK) ? ship.energyCapacity * 3 / 2 : ship.energyCapacity;
    }

    public double fuelFactor() {
        return ship.fuelFactor * (has(Upgrade.EFFICIENT_ENGINE) ? 0.8 : 1.0);
    }

    /** Fuel a journey costs, or -1 for no route. */
    public int fuelCost(Planet from, Planet to) {
        int base = Planets.fuelCost(from, to);
        return base < 0 ? -1 : (int) Math.ceil(base * fuelFactor() - 1e-6);
    }

    /** Hull integrity lost by departing from {@code from}. */
    public int wear(Planet from) {
        int w = from.orbit() ? 1 : ship.surfaceWear;
        return has(Upgrade.HEAT_SHIELD) ? (w + 1) / 2 - (w == 1 ? 1 : 0) : w;
    }
}
