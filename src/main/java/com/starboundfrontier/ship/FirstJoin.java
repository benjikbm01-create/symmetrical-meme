package com.starboundfrontier.ship;

import com.starboundfrontier.registry.SBItems;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Hands every player one Starbound Frontier Field Guide the first time they join a world.
 * <p>
 * The "already given" flag is a vanilla entity tag on the player, so it persists with the player data, survives
 * deaths (tags are copied on respawn) and costs nothing to store. Spectators are skipped without setting the flag, so
 * they receive the guide the first time they join in a playing game mode. A full inventory drops the guide at the
 * player's feet instead of losing it.
 */
public final class FirstJoin {

    public static final String GUIDE_GIVEN_TAG = "starbound_frontier.guide_given";

    private FirstJoin() {}

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> giveGuideOnce(handler.getPlayer()));
    }

    /** Gives the Field Guide unless this player already received one. Returns whether a guide was given. */
    public static boolean giveGuideOnce(ServerPlayer player) {
        if (player.isSpectator() || player.getTags().contains(GUIDE_GIVEN_TAG)) return false;
        if (!player.addTag(GUIDE_GIVEN_TAG)) return false; // tag limit reached: don't hand out a guide every join
        player.getInventory().placeItemBackInInventory(new ItemStack(SBItems.FIELD_GUIDE));
        return true;
    }
}
