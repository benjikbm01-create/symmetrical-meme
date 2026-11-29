package com.starboundfrontier.spacecraft;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Optional;

/**
 * Installation rules enforced by the Shipyard Console. Kept free of block/menu code so they can be unit-tested and
 * evaluated identically on client (for previews) and server (authoritative).
 */
public final class ShipyardRules {

    /** Energy (Ad Astra energy units) per installation or removal. */
    public static final long GROUND_OPERATION_ENERGY = 5_000;
    public static final long ORBITAL_OPERATION_ENERGY = 20_000;
    public static final long CONSOLE_ENERGY_CAPACITY = 100_000;

    private ShipyardRules() {}

    public static long energyCost(Item component) {
        ComponentStats stats = SpacecraftComponents.stats(component);
        if (stats == null) return 0;
        return stats.installClass() == ComponentStats.InstallClass.ORBITAL ? ORBITAL_OPERATION_ENERGY : GROUND_OPERATION_ENERGY;
    }

    /** Is loadout slot {@code slot} (0 = engine) usable on a hull of this tier? */
    public static boolean slotAvailable(int slot, int tier) {
        return slot == 0 || slot <= HullClass.forTier(tier).moduleSlots();
    }

    /** @return empty if allowed, otherwise the reason it is refused */
    public static Optional<Component> canInstall(ItemStack stack, int slot, int tier, boolean inOrbit, long energy) {
        ComponentStats stats = SpacecraftComponents.stats(stack.getItem());
        if (stats == null) return Optional.of(Component.translatable("shipyard.starbound_frontier.not_component"));
        if (!slotAvailable(slot, tier)) return Optional.of(Component.translatable("shipyard.starbound_frontier.slot_locked"));
        boolean engineSlot = slot == 0;
        if (engineSlot != (stats.slot() == ComponentStats.Slot.ENGINE)) {
            return Optional.of(Component.translatable(engineSlot ? "shipyard.starbound_frontier.engine_only" : "shipyard.starbound_frontier.module_only"));
        }
        if (tier < stats.minTier()) return Optional.of(Component.translatable("shipyard.starbound_frontier.tier_low", stats.minTier()));
        if (stats.installClass() == ComponentStats.InstallClass.ORBITAL && !inOrbit) {
            return Optional.of(Component.translatable("shipyard.starbound_frontier.needs_orbit"));
        }
        if (energy < energyCost(stack.getItem())) return Optional.of(Component.translatable("shipyard.starbound_frontier.no_energy"));
        return Optional.empty();
    }

    /**
     * @param fuelMb         fuel currently in the rocket
     * @param loadoutAfter   loadout after the removal
     */
    public static Optional<Component> canRemove(Item component, int tier, boolean inOrbit, long energy, long fuelMb, SpacecraftLoadout loadoutAfter) {
        ComponentStats stats = SpacecraftComponents.stats(component);
        if (stats == null || component == Items.AIR) return Optional.empty();
        if (stats.installClass() == ComponentStats.InstallClass.ORBITAL && !inOrbit) {
            return Optional.of(Component.translatable("shipyard.starbound_frontier.needs_orbit"));
        }
        if (energy < energyCost(component)) return Optional.of(Component.translatable("shipyard.starbound_frontier.no_energy"));
        long capacityAfter = SpacecraftStats.compute(tier, loadoutAfter, 0).fuelCapacity();
        if (fuelMb > capacityAfter) return Optional.of(Component.translatable("shipyard.starbound_frontier.drain_first"));
        return Optional.empty();
    }
}
