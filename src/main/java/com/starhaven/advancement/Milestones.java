package com.starhaven.advancement;

import com.starhaven.Starhaven;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * Starhaven advancements that are reached by doing something rather than by holding an item (founding a station,
 * pressurising a Martian habitat, sitting out a dust storm...). Each is {@code data/starhaven/advancement/<id>.json}
 * with a single {@code minecraft:impossible} criterion named "done", granted here. They guide; none is required.
 */
public final class Milestones {

    private Milestones() {}

    public static void award(ServerPlayer player, String id) {
        AdvancementHolder holder = player.server.getAdvancements().get(Starhaven.id(id));
        if (holder != null && !player.getAdvancements().getOrStartProgress(holder).isDone()) {
            player.getAdvancements().award(holder, "done");
        }
    }

    /**
     * The first-habitat guide (Stage 5): steps of a working life-support loop, each an advancement plus a hint that
     * names the next step. Machines call this every few seconds for the players near them; done steps cost nothing.
     */
    public static void lifeSupport(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, String step) {
        if ((level.getGameTime() + pos.asLong()) % 40 != 0) return;
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(pos).inflate(12))) {
            lifeSupport(p, step);
        }
    }

    public static void lifeSupport(ServerPlayer player, String step) {
        AdvancementHolder holder = player.server.getAdvancements().get(Starhaven.id(step));
        if (holder == null || player.getAdvancements().getOrStartProgress(holder).isDone()) return;
        player.getAdvancements().award(holder, "done");
        com.starhaven.guide.Hints.show(player, step);
    }
}
