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
}
