package com.starhaven.oxygen;

import com.starhaven.config.StarhavenConfig;
import com.starhaven.explore.ShelterPackItem;
import com.starhaven.survival.Oxygen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Conserving transfers between reservoirs, networks, suits and items (each one takes, puts, and returns any rest). */
public final class OxygenTransfers {

    private OxygenTransfers() {}

    /** Reservoir → suit and tanks, at most {@code max}. Returns what moved. */
    public static int toPlayer(OxygenReservoir from, ServerPlayer player, int max) {
        int want = Math.min(max, Oxygen.room(player));
        if (want <= 0) return 0;
        int taken = from.takeOxygen(want);
        int accepted = Oxygen.fill(player, taken);
        if (accepted < taken) from.putOxygen(taken - accepted);
        return accepted;
    }

    /** Network → suit, tanks and shelter packs. Returns what moved. */
    public static int toPlayer(OxygenGrid grid, ServerPlayer player, int max) {
        int moved = 0;
        int want = Math.min(max, Oxygen.room(player));
        if (want > 0) {
            int taken = grid.draw(want);
            int accepted = Oxygen.fill(player, taken);
            if (accepted < taken) grid.give(taken - accepted);
            moved += accepted;
        }
        for (ItemStack s : player.getInventory().items) {
            if (moved >= max || !(s.getItem() instanceof ShelterPackItem)) continue;
            int room = ShelterPackItem.capacity() - ShelterPackItem.oxygen(s);
            if (room <= 0) continue;
            int taken = grid.draw(Math.min(room, max - moved));
            ShelterPackItem.setOxygen(s, ShelterPackItem.oxygen(s) + taken);
            moved += taken;
        }
        return moved;
    }

    /** Network → reservoir (docks, charging pads), at most {@code max}. Returns what moved. */
    public static int toReservoir(OxygenGrid grid, OxygenReservoir to, int max) {
        int want = Math.min(max, to.oxygenRoom());
        if (want <= 0) return 0;
        int taken = grid.draw(want);
        int accepted = to.putOxygen(taken);
        if (accepted < taken) grid.give(taken - accepted);
        return accepted;
    }

    /** A portable tank poured into a reservoir (a ship or a vehicle). Returns what moved. */
    public static int pour(ItemStack tank, OxygenReservoir to) {
        int want = Math.min(Oxygen.stored(tank), to.oxygenRoom());
        if (want <= 0) return 0;
        int accepted = to.putOxygen(want);
        Oxygen.setStored(tank, Oxygen.stored(tank) - accepted);
        return accepted;
    }

    public static int refillRate() {
        return StarhavenConfig.REFILL_RATE.get();
    }
}
