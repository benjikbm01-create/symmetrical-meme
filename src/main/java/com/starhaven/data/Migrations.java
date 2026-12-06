package com.starhaven.data;

import com.starhaven.registry.ModAttachments;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.PlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * One-time upgrades of player data (block entities, entities and saved data upgrade themselves as they load, see
 * {@link DataVersions}). Each step runs once per player and records the new version, so it can never be repeated for
 * profit; each keeps the player safe (no instantly fatal state after an update).
 */
public final class Migrations {

    private Migrations() {}

    /** Called on join and before every breathing tick; cheap when there is nothing to do. */
    public static void player(ServerPlayer player) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        if (data.dataVersion() >= DataVersions.CURRENT) return;
        int from = data.dataVersion();
        if (from >= DataVersions.FINITE_OXYGEN) {
            // v4 -> v7 (Stage 7K) changed only spacecraft data: nothing in player data to convert, just record it
            // (never re-run the suit conversion below: that would hand out free air)
            player.setAttached(ModAttachments.PLAYER, data.migrated(data.suitOxygen()));
            return;
        }
        // v0 -> v4: the suit held ticks of breathing (45 s full). Keep the same fraction of the new supply, and never
        // less than half of it: before Stage 4 any breathable air refilled the suit for free, so a player standing in
        // a base with an "empty" suit must not step outside into a surprise.
        int capacity = Oxygen.suitCapacity(player);
        double fraction = Math.min(1.0, data.suitOxygen() / (45.0 * 20.0));
        int units = Math.max((int) Math.round(capacity * fraction), capacity / 2);
        player.setAttached(ModAttachments.PLAYER, data.migrated(units));
        int tanks = 0;
        for (ItemStack stack : player.getInventory().items) if (Oxygen.migrate(stack)) tanks++;
        if (Oxygen.migrate(player.getOffhandItem())) tanks++;
        DataVersions.log("player " + player.getGameProfile().getName(), from,
            "suit " + data.suitOxygen() + " ticks -> " + units + " O2, " + tanks + " tank(s) converted");
        com.starhaven.guide.Hints.show(player, "finite_oxygen");
    }
}
