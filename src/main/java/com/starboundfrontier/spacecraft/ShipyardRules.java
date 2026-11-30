package com.starboundfrontier.spacecraft;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Optional;

/**
 * Installation rules enforced by the Shipyard Console, independent of menus so client previews and server decisions
 * are identical and the rules can be tested directly.
 */
public final class ShipyardRules {

    /** Energy per installation or removal. */
    public static final long GROUND_OPERATION_ENERGY = 5_000;
    public static final long ORBITAL_OPERATION_ENERGY = 20_000;
    public static final long CONSOLE_ENERGY_CAPACITY = 100_000;
    /** Full overhaul (every component to 100 %): orbital shipyards only. */
    public static final long OVERHAUL_ENERGY = 40_000;
    public static final int OVERHAUL_KITS = 2;
    /** Condition restored per Spare Parts Kit in a minor repair. */
    public static final int KIT_REPAIR = 250;

    private ShipyardRules() {}

    public static long energyCost(Item component) {
        ComponentStats stats = SpacecraftComponents.stats(component);
        if (stats == null) return 0;
        return stats.installClass() == ComponentStats.InstallClass.ORBITAL ? ORBITAL_OPERATION_ENERGY : GROUND_OPERATION_ENERGY;
    }

    public static boolean slotAvailable(HullType hull, int slot) {
        return slot >= 0 && slot < hull.bays().size();
    }

    /** Legacy overload for basic rockets. */
    public static boolean slotAvailable(int slot, int tier) {
        return slotAvailable(HullType.forTier(tier), slot);
    }

    public static Optional<Component> canInstall(ItemStack stack, int slot, HullType hull, boolean inOrbit, long energy, SpacecraftLoadout current) {
        ComponentStats stats = SpacecraftComponents.stats(stack.getItem());
        if (stats == null) return Optional.of(Component.translatable("shipyard.starbound_frontier.not_component"));
        if (!slotAvailable(hull, slot)) return Optional.of(Component.translatable("shipyard.starbound_frontier.slot_locked"));
        ComponentCategory bay = hull.bays().get(slot);
        if (!bay.accepts(stats)) {
            if (stats.crewedOnly() && !hull.crewed()) return Optional.of(Component.translatable("shipyard.starbound_frontier.crewed_only"));
            return Optional.of(Component.translatable("shipyard.starbound_frontier.wrong_bay",
                Component.translatable(stats.category().translationKey()), Component.translatable(bay.translationKey())));
        }
        if (hull.rating() < stats.minTier()) return Optional.of(Component.translatable("shipyard.starbound_frontier.tier_low", stats.minTier()));
        if (stats.installClass() == ComponentStats.InstallClass.ORBITAL && !inOrbit) {
            return Optional.of(Component.translatable("shipyard.starbound_frontier.needs_orbit"));
        }
        double massAfter = SpacecraftStats.compute(hull, current.with(slot, stack.getItem()), 0).dryMass();
        if (massAfter > hull.maxMass()) {
            return Optional.of(Component.translatable("shipyard.starbound_frontier.too_heavy",
                String.format("%.1f", massAfter), String.format("%.0f", hull.maxMass())));
        }
        if (energy < energyCost(stack.getItem())) return Optional.of(Component.translatable("shipyard.starbound_frontier.no_energy"));
        return Optional.empty();
    }

    /** Legacy overload (Stage 1 tests and basic rockets). */
    public static Optional<Component> canInstall(ItemStack stack, int slot, int tier, boolean inOrbit, long energy) {
        return canInstall(stack, slot, HullType.forTier(tier), inOrbit, energy, SpacecraftLoadout.EMPTY);
    }

    public static Optional<Component> canRemove(Item component, int slot, HullType hull, boolean inOrbit, long energy, ShipTarget target) {
        ComponentStats stats = SpacecraftComponents.stats(component);
        if (stats == null || component == Items.AIR) return Optional.empty();
        if (stats.installClass() == ComponentStats.InstallClass.ORBITAL && !inOrbit) {
            return Optional.of(Component.translatable("shipyard.starbound_frontier.needs_orbit"));
        }
        if (energy < energyCost(component)) return Optional.of(Component.translatable("shipyard.starbound_frontier.no_energy"));
        SpacecraftStats after = SpacecraftStats.compute(hull, target.loadout().with(slot, Items.AIR), 0);
        if (target.fuelMb() > after.fuelCapacity()) return Optional.of(Component.translatable("shipyard.starbound_frontier.drain_first"));
        if (!target.holdEmptyFrom(after.cargoSlots())) return Optional.of(Component.translatable("shipyard.starbound_frontier.empty_hold_first"));
        if (target.oxygenMb() > after.oxygenCapacity() && stats.oxygenCapacity() > 0) {
            return Optional.of(Component.translatable("shipyard.starbound_frontier.vent_oxygen_first"));
        }
        return Optional.empty();
    }
}
