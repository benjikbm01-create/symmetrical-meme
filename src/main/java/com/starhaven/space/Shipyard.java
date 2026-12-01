package com.starhaven.space;

import com.starhaven.Starhaven;
import com.starhaven.discovery.Discoveries;
import com.starhaven.guide.Hints;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Shipyard Console: builds spacecraft onto the pad of a docking port within 16 blocks, installs and removes
 * upgrade modules on the ship docked there, and performs major repairs (overhauls).
 */
public final class Shipyard {

    public static final int RANGE = 16;

    public record Part(Item item, int count) {}

    /** What a buildable ship costs and needs. */
    public record Blueprint(ShipClass ship, String research, boolean orbitOnly, List<Part> parts) {}

    public static final List<Blueprint> BLUEPRINTS = List.of(
        new Blueprint(ShipClass.KESTREL, "research_rover_systems", false, List.of(
            new Part(ModItems.TITANIUM_INGOT, 16), new Part(ModItems.CIRCUIT_BOARD, 6), new Part(ModItems.ROCKET_ENGINE, 2),
            new Part(ModItems.FUEL_TANK, 1), new Part(ModItems.COCKPIT_MODULE, 1), new Part(ModItems.LANDING_GEAR, 2))),
        new Blueprint(ShipClass.WAYFARER, "research_deep_space", true, List.of(
            new Part(ModItems.TITANIUM_INGOT, 40), new Part(ModItems.CIRCUIT_BOARD, 12), new Part(ModItems.PHOTONIC_CRYSTAL, 4),
            new Part(ModItems.ROCKET_ENGINE, 3), new Part(ModItems.FUEL_TANK, 2), new Part(ModItems.COCKPIT_MODULE, 1),
            new Part(ModItems.LANDING_GEAR, 4), new Part(Items.GLASS, 16))),
        // Stage 5: the multiplayer dropship — built anywhere with a pad (surface or orbit), after Vehicle Logistics
        new Blueprint(ShipClass.CONDOR, "research_vehicle_logistics", false, List.of(
            new Part(ModItems.TITANIUM_INGOT, 28), new Part(ModItems.CIRCUIT_BOARD, 8), new Part(ModItems.ROCKET_ENGINE, 4),
            new Part(ModItems.FUEL_TANK, 2), new Part(ModItems.COCKPIT_MODULE, 1), new Part(ModItems.LANDING_GEAR, 4),
            new Part(Items.GLASS, 10))));

    private Shipyard() {}

    @Nullable
    public static Dock dockFor(ServerLevel level, BlockPos console) {
        Dock best = null;
        double bestD = RANGE * RANGE + 1;
        for (Dock d : SpaceData.get(level.getServer()).docks()) {
            if (!d.dimension.equals(level.dimension())) continue;
            double dd = d.pos.distSqr(console);
            if (dd < bestD) { bestD = dd; best = d; }
        }
        return best;
    }

    /** The spacecraft docked at this console's dock: a {@link SkylarkEntity} or a {@link VesselRecord}, or null. */
    @Nullable
    public static Object dockedShip(ServerLevel level, BlockPos console) {
        Dock d = dockFor(level, console);
        if (d == null) return null;
        VesselRecord v = Docks.vesselAt(level, d);
        if (v != null) return v;
        return Docks.shuttleAt(level, d);
    }

    public static int have(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    /** Why this blueprint cannot be built here now, or null. */
    @Nullable
    public static Component blocker(ServerPlayer player, ServerLevel level, BlockPos console, Blueprint bp) {
        if (!player.getAbilities().instabuild && !Discoveries.knows(player, bp.research())) {
            return Component.translatable("shipyard.starhaven.needs_research", Component.translatable("research.starhaven." + bp.research()));
        }
        if (bp.orbitOnly() && !Planets.isOrbit(level)) return Component.translatable("shipyard.starhaven.orbit_only");
        Dock d = dockFor(level, console);
        if (d == null) return Component.translatable("shipyard.starhaven.no_dock");
        if (!Docks.padClear(level, d, bp.ship(), null)) return Component.translatable("shipyard.starhaven.pad_busy", bp.ship().displayName());
        if (!player.getAbilities().instabuild) {
            for (Part p : bp.parts()) if (have(player, p.item()) < p.count()) return Component.translatable("shipyard.starhaven.missing_parts");
        }
        return null;
    }

    public static Component build(ServerPlayer player, ServerLevel level, BlockPos console, ShipClass ship, String name) {
        Blueprint bp = BLUEPRINTS.stream().filter(b -> b.ship() == ship).findFirst().orElse(null);
        if (bp == null) return Component.literal("?");
        Component problem = blocker(player, level, console, bp);
        if (problem != null) return problem.copy().withStyle(ChatFormatting.RED);
        if (!player.getAbilities().instabuild) for (Part p : bp.parts()) take(player, p.item(), p.count());
        Dock d = dockFor(level, console);
        String shipName = name == null || name.isBlank() ? ship.displayName().getString() : name.trim();
        if (ship == ShipClass.WAYFARER) {
            Vessels.create(level.getServer(), level, d, shipName, player);
            Hints.show(player, "vessel_built");
        } else {
            SkylarkEntity e = (ship == ShipClass.CONDOR ? ModEntities.CONDOR : ModEntities.KESTREL).create(level);
            if (e == null) return Component.literal("?");
            Vec3 at = Docks.park(d.pos, d.facing, ship);
            e.moveTo(at.x, at.y, at.z, Docks.parkYaw(d.facing), 0);
            if (name != null && !name.isBlank()) e.setCustomName(Component.literal(name.trim()));
            level.addFreshEntity(e);
            Hints.show(player, ship == ShipClass.CONDOR ? "condor_built" : "kestrel_built");
        }
        ModSounds.play(level, d.pos, ModSounds.BUILD_MODULE, 1.2f, 0.8f);
        Starhaven.LOG.info("[shipyard] {} built {} '{}' at dock {}", player.getGameProfile().getName(), ship.id(), shipName, d.id);
        return Component.translatable("shipyard.starhaven.built", ship.displayName(), shipName).withStyle(ChatFormatting.GREEN);
    }

    // ------------------------------------------------------------------ upgrades and repairs

    /** Installs an upgrade module from the player's inventory into the docked ship. */
    public static Component install(ServerPlayer player, Object ship, Upgrade upgrade) {
        ShipClass c = classOf(ship);
        Container slots = upgradesOf(ship);
        if (!upgrade.fits(c)) return Component.translatable("shipyard.starhaven.upgrade_wrong_ship").withStyle(ChatFormatting.RED);
        int free = -1;
        for (int i = 0; i < c.upgradeSlots; i++) {
            if (Upgrade.of(slots.getItem(i)) == upgrade) return Component.translatable("shipyard.starhaven.upgrade_have").withStyle(ChatFormatting.GOLD);
            if (free < 0 && slots.getItem(i).isEmpty()) free = i;
        }
        if (free < 0) return Component.translatable("shipyard.starhaven.upgrade_full").withStyle(ChatFormatting.GOLD);
        if (have(player, upgrade.item()) < 1) return Component.translatable("shipyard.starhaven.upgrade_missing").withStyle(ChatFormatting.RED);
        take(player, upgrade.item(), 1);
        slots.setItem(free, new ItemStack(upgrade.item()));
        changed(player, ship);
        player.level().playSound(null, player.blockPosition(), ModSounds.BUILD_MODULE, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.2f);
        return Component.translatable("shipyard.starhaven.upgrade_installed", upgrade.item().getDescription(), upgrade.effect()).withStyle(ChatFormatting.GREEN);
    }

    public static Component remove(ServerPlayer player, Object ship, int slot) {
        ShipClass c = classOf(ship);
        Container slots = upgradesOf(ship);
        if (slot < 0 || slot >= c.upgradeSlots || slots.getItem(slot).isEmpty()) return Component.literal("");
        Upgrade u = Upgrade.of(slots.getItem(slot));
        // Taking out the fuel pod must not destroy fuel: refuse if the tanks hold more than the smaller capacity.
        if (u == Upgrade.FUEL_POD && fuelOf(ship) > c.fuelCapacity) {
            return Component.translatable("shipyard.starhaven.upgrade_fuel_over", fuelOf(ship) - c.fuelCapacity).withStyle(ChatFormatting.GOLD);
        }
        // Stage 6: the same for a vessel's battery pack (stored energy) and oxygen tanks (air): nothing may vanish
        if (u == Upgrade.BATTERY_PACK && ship instanceof VesselRecord v && v.energy > c.energyCapacity) {
            return Component.translatable("shipyard.starhaven.upgrade_energy_over", v.energy - c.energyCapacity).withStyle(ChatFormatting.GOLD);
        }
        if (u == Upgrade.OXYGEN_TANKS && ship instanceof VesselRecord v && v.oxygen > new ShipStats(c, java.util.Set.of()).oxygenCapacity()) {
            return Component.translatable("shipyard.starhaven.upgrade_air_over").withStyle(ChatFormatting.GOLD);
        }
        if (u == Upgrade.CARGO_POD && ship instanceof SkylarkEntity s) {
            for (int i = c.cargoSlots; i < SkylarkEntity.CARGO_SLOTS; i++) {
                if (!s.cargo().getItem(i).isEmpty()) return Component.translatable("shipyard.starhaven.upgrade_cargo_over").withStyle(ChatFormatting.GOLD);
            }
        }
        ItemStack out = slots.removeItemNoUpdate(slot);
        slots.setChanged();
        player.getInventory().placeItemBackInInventory(out);
        changed(player, ship);
        return Component.translatable("shipyard.starhaven.upgrade_removed", out.getHoverName()).withStyle(ChatFormatting.YELLOW);
    }

    /** Titanium and circuits for a full overhaul from the current hull integrity. */
    public static List<Part> overhaulCost(int condition) {
        int missing = 100 - condition;
        if (missing <= 0) return List.of();
        int titanium = (missing + 9) / 10;
        return missing > 50 ? List.of(new Part(ModItems.TITANIUM_INGOT, titanium), new Part(ModItems.CIRCUIT_BOARD, 1))
            : List.of(new Part(ModItems.TITANIUM_INGOT, titanium));
    }

    public static Component overhaul(ServerPlayer player, Object ship) {
        int condition = conditionOf(ship);
        List<Part> cost = overhaulCost(condition);
        if (cost.isEmpty()) return Component.translatable("message.starhaven.hull_full").withStyle(ChatFormatting.GREEN);
        if (!player.getAbilities().instabuild) {
            for (Part p : cost) if (have(player, p.item()) < p.count()) return Component.translatable("shipyard.starhaven.missing_parts").withStyle(ChatFormatting.RED);
            for (Part p : cost) take(player, p.item(), p.count());
        }
        if (ship instanceof SkylarkEntity s) s.setCondition(100);
        else if (ship instanceof VesselRecord v) v.condition = 100;
        changed(player, ship);
        player.level().playSound(null, player.blockPosition(), ModSounds.BUILD_MODULE, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
        return Component.translatable("shipyard.starhaven.overhauled").withStyle(ChatFormatting.GREEN);
    }

    public static ShipClass classOf(Object ship) {
        return ship instanceof SkylarkEntity s ? s.shipClass() : ((VesselRecord) ship).shipClass;
    }

    public static Container upgradesOf(Object ship) {
        return ship instanceof SkylarkEntity s ? s.upgrades() : ((VesselRecord) ship).upgrades;
    }

    public static int fuelOf(Object ship) {
        return ship instanceof SkylarkEntity s ? s.fuel() : ((VesselRecord) ship).fuel;
    }

    public static int conditionOf(Object ship) {
        return ship instanceof SkylarkEntity s ? s.condition() : ((VesselRecord) ship).condition;
    }

    public static ShipStats statsOf(Object ship) {
        return ship instanceof SkylarkEntity s ? s.stats() : ((VesselRecord) ship).stats();
    }

    private static void changed(ServerPlayer player, Object ship) {
        if (ship instanceof VesselRecord v) {
            Vessels.clamp(v);
            SpaceData.get(player.server).touch();
        } else if (ship instanceof SkylarkEntity s) {
            s.setFuel(s.fuel());
        }
    }

    static void take(ServerPlayer player, Item item, int count) {
        int left = count;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
    }
}
