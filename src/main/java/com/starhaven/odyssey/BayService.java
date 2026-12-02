package com.starhaven.odyssey;

import com.starhaven.machine.DockingPortBlockEntity;
import com.starhaven.registry.ModSounds;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Hangar bay service: while a bay's service is switched on, its docking port moves fuel and breathing air from the
 * Odyssey's reserves into the craft docked there, at {@link Odysseys#BAY_FUEL_PER_SECOND} fuel and
 * {@link Odysseys#BAY_OXYGEN_PER_SECOND} O₂ a second: moved, never made, never "full for free". A craft can also return
 * its fuel to the ship's tanks ("unload" at a bay without fuel tanks of its own).
 */
public final class BayService {

    /** What each bay delivered in its last second: dock id → {fuel, oxygen} (for the port screen). */
    private static final Map<Integer, int[]> LAST = new HashMap<>();

    private BayService() {}

    /** Once a second from the bay's docking port. Returns {fuel, oxygen} moved. */
    public static int[] tick(ServerLevel level, Dock dock) {
        VesselRecord v = SpaceData.get(level.getServer()).vessel(dock.vessel);
        int[] moved = {0, 0};
        if (v != null && v.bayService.contains(dock.bay)) {
            SkylarkEntity ship = Docks.shuttleAt(level, dock);
            if (ship != null) moved = service(v, ship);
            if (moved[0] + moved[1] > 0) SpaceData.get(level.getServer()).touch();
        }
        LAST.put(dock.id, moved);
        return moved;
    }

    /** One second of service into a docked craft (conserving: what leaves the record arrives in the craft). */
    public static int[] service(VesselRecord v, SkylarkEntity ship) {
        int fuel = Math.max(0, Math.min(Odysseys.BAY_FUEL_PER_SECOND, Math.min(v.fuel, ship.stats().fuelCapacity() - ship.fuel())));
        if (fuel > 0) {
            v.fuel -= fuel;
            ship.setFuel(ship.fuel() + fuel);
        }
        int want = Math.max(0, Math.min(Odysseys.BAY_OXYGEN_PER_SECOND, Math.min(v.oxygen, ship.oxygenRoom())));
        int air = ship.putOxygen(want);
        v.oxygen -= air;
        return new int[]{fuel, air};
    }

    public static CompoundTag tag(ServerPlayer player, Dock d, DockingPortBlockEntity port) {
        CompoundTag t = new CompoundTag();
        VesselRecord v = SpaceData.get(player.server).vessel(d.vessel);
        if (v == null) return t;
        t.putString("ship", v.name);
        t.putInt("number", d.bay);
        t.putInt("fuel", v.fuel);
        t.putInt("fuelCapacity", v.stats().fuelCapacity());
        t.putInt("oxygen", v.oxygen);
        t.putInt("oxygenCapacity", v.oxygenCapacity());
        t.putBoolean("service", v.bayService.contains(d.bay));
        t.putBoolean("crew", Odysseys.role(v, player.getUUID()).canModify());
        t.putString("state", v.state.name());
        int[] last = LAST.getOrDefault(d.id, new int[]{0, 0});
        t.putInt("lastFuel", last[0]);
        t.putInt("lastOxygen", last[1]);
        t.putInt("fuelRate", Odysseys.BAY_FUEL_PER_SECOND);
        t.putInt("oxygenRate", Odysseys.BAY_OXYGEN_PER_SECOND);
        OdysseyLayout.Bay b = Odysseys.bayLayout(d.bay);
        t.putInt("maxWidth", b == null ? 0 : b.maxWidth());
        return t;
    }

    /** Bay-specific port actions; null to let the ordinary docking port handle it. */
    @Nullable
    public static Component action(ServerPlayer player, Dock d, ServerLevel level, BlockPos pos, String action) {
        VesselRecord v = SpaceData.get(player.server).vessel(d.vessel);
        if (v == null) return null;
        switch (action) {
            case "access" -> {
                return Component.translatable("odyssey.starhaven.bay_access").withStyle(ChatFormatting.AQUA);
            }
            case "service" -> {
                if (!Odysseys.role(v, player.getUUID()).canModify()) return Component.translatable("odyssey.starhaven.crew_only").withStyle(ChatFormatting.GOLD);
                if (!v.bayService.remove(d.bay)) v.bayService.add(d.bay);
                SpaceData.get(player.server).touch();
                return Component.translatable(v.bayService.contains(d.bay) ? "odyssey.starhaven.service_on" : "odyssey.starhaven.service_off", d.bay)
                    .withStyle(ChatFormatting.GREEN);
            }
            case "unload" -> {
                if (!Docks.tanks(level, pos).isEmpty()) return null;   // the bay's own fuel tanks take it (ordinary port)
                SkylarkEntity ship = Docks.shuttleAt(level, d);
                if (ship == null) return Component.translatable("dock.starhaven.no_ship").withStyle(ChatFormatting.GOLD);
                int moved = Math.min(ship.fuel(), v.stats().fuelCapacity() - v.fuel);
                if (moved <= 0) return Component.translatable("dock.starhaven.tanks_full").withStyle(ChatFormatting.GOLD);
                ship.setFuel(ship.fuel() - moved);
                v.fuel += moved;
                SpaceData.get(player.server).touch();
                ModSounds.play(level, pos, ModSounds.REFUEL, 1f, 0.8f);
                return Component.translatable("odyssey.starhaven.unloaded_to_ship", moved, v.name).withStyle(ChatFormatting.GREEN);
            }
            default -> {
                return null;
            }
        }
    }
}
