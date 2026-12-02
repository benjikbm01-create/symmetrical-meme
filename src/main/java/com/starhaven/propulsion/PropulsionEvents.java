package com.starhaven.propulsion;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.guide.Hints;
import com.starhaven.space.ShipStats;
import com.starhaven.world.Planet;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Stage 6D: what happens when a journey starts on a charged drive (messages, hints, the first-fusion advancement). */
public final class PropulsionEvents {

    private PropulsionEvents() {}

    static void init() {
        // nothing to subscribe yet: departures call departed() from the three launch paths (shuttle, Wayfarer, Odyssey)
    }

    /**
     * A journey began: everyone aboard hears which engine drives the cruise and what it took. The first lit fusion torch
     * earns "Star in a Bottle"; the first fold explains the Mk II.
     *
     * @param charge energy taken from the battery (0 for a ship that paid fuel instead)
     */
    public static void departed(List<ServerPlayer> aboard, ShipStats stats, Planet from, Planet to, int charge) {
        Propulsion.Engine e = Propulsion.cruiseEngine(stats, Propulsion.leg(from, to));
        if (e != Propulsion.Engine.FUSION && e != Propulsion.Engine.FOLD) return;
        int fuel = Propulsion.driveFuel(stats, from, to);
        for (ServerPlayer p : aboard) {
            if (e == Propulsion.Engine.FUSION) {
                p.displayClientMessage(Component.translatable(charge > 0 ? "propulsion.starhaven.fusion_lit" : "propulsion.starhaven.fusion_lit_fuel",
                    String.format("%,d", fuel), String.format("%,d", charge)).withStyle(ChatFormatting.AQUA), false);
                Milestones.award(p, "first_fusion_journey");
                Hints.show(p, "fusion_journey");
            } else {
                p.displayClientMessage(Component.translatable("propulsion.starhaven.fold_charged", String.format("%,d", charge),
                    String.format("%.0f", com.starhaven.world.Planets.lightYears(from, to))).withStyle(ChatFormatting.AQUA), false);
                Hints.show(p, "fold_journey");
            }
        }
        Starhaven.LOG.info("[propulsion] {} journey {} -> {} on {}: {} drive fuel, {} E charge, {} aboard", stats.ship().id(), from.id(), to.id(),
            e.id(), fuel, charge, aboard.size());
    }
}
