package com.starhaven.wildlife;

import com.starhaven.creature.Species;
import com.starhaven.creature.Wildlife;
import com.starhaven.discovery.Discoveries;
import com.starhaven.guide.Hints;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * Stage 7F: the two quiet records behind the Discovery Log. Every 2 seconds per player (spread over the ticks), one
 * bounded box query: an animal within 12 blocks the player can see is recorded as met ({@code seen_<species>}); every
 * 5 seconds, a look through the inventory: an alien plant, crop seed or sapling carried is recorded as found
 * ({@code found_<item>}). Both are plain discovery ids (no new save data, no messages — scanning is still the way to
 * learn about an animal). Also shows the one-time hints about temperaments and alien farming.
 */
public final class Encounters {

    private Encounters() {}

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Encounters::tick);
    }

    private static void tick(MinecraftServer server) {
        int t = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) continue;
            int phase = t + p.getId();
            if (phase % 40 == 0) sightings(p);
            if (phase % 100 == 0) finds(p);
        }
    }

    /** Animals within 12 blocks in view. */
    public static void sightings(ServerPlayer p) {
        int n = 0;
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12), e -> e instanceof Wildlife && e.isAlive())) {
            if (++n > 16) break;
            Species sp = ((Wildlife) m).species();
            if (Discoveries.knows(p, DiscoveryLog.seenId(sp)) || !p.hasLineOfSight(m)) continue;
            Discoveries.unlock(p, DiscoveryLog.seenId(sp));
            Hints.show(p, "discovery_log");
            if (sp.temperament() != Species.Temperament.PASSIVE) Hints.show(p, "wildlife_temper");
        }
    }

    /** Alien plants, seeds and saplings in the inventory. */
    public static void finds(ServerPlayer p) {
        Map<Item, String> plants = DiscoveryLog.plantItems();
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !plants.containsKey(s.getItem())) continue;
            if (Discoveries.unlock(p, DiscoveryLog.foundId(s.getItem()))) {
                if (p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) Hints.show(p, "alien_farming");
            }
        }
    }
}
