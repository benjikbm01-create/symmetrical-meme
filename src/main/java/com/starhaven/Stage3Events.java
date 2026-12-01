package com.starhaven;

import com.starhaven.explore.Jetpack;
import com.starhaven.explore.ShelterPackItem;
import com.starhaven.explore.Waypoints;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.vehicle.ExosuitEntity;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Stage 3 hooks into vanilla events: exosuit mining, jetpack refuelling, waypoint tracking, Mars arrival. */
public final class Stage3Events {

    private Stage3Events() {}

    public static void init() {
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (player instanceof ServerPlayer sp && sp.getVehicle() instanceof ExosuitEntity exo) exo.afterMining(sp, pos);
        });
        UseItemCallback.EVENT.register((player, level, hand) -> Jetpack.refuel(player, player.getItemInHand(hand)));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Waypoints.tick(server);
            if (server.getTickCount() % 100 != 0) return;
            for (ServerLevel level : server.getAllLevels()) {
                if (Planets.of(level.dimension()).isEmpty()) continue;
                for (var e : level.getAllEntities()) {
                    if (e instanceof VehicleEntity v) {
                        Waypoints.get(level).track(v.getUUID(), v.blockPosition(), Waypoints.Kind.VEHICLE, v.getDisplayName().getString());
                    } else if (e instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED) {
                        Waypoints.get(level).track(s.getUUID(), s.blockPosition(), Waypoints.Kind.SHIP, s.getDisplayName().getString());
                    }
                }
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            // a vehicle packed into a crate (or a shuttle that left) is no longer anywhere here
            if ((entity instanceof VehicleEntity || entity instanceof SkylarkEntity) && entity.getRemovalReason() != null
                && entity.getRemovalReason().shouldDestroy()) {
                Waypoints.get(level).forget(entity.getUUID());
            }
        });
        // logging in on Mars: the HUD needs the weather now, not at the next periodic sync
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (handler.player.serverLevel().dimension().equals(Planets.MARS_KEY)) {
                server.execute(() -> com.starhaven.mars.MarsWeather.get(handler.player.serverLevel()).sync(handler.player.serverLevel()));
            }
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> {
            if (to.dimension().equals(Planets.MARS_KEY)) {
                com.starhaven.advancement.Milestones.award(player, "mars");
                com.starhaven.guide.Hints.show(player, "mars_arrival");
                com.starhaven.mars.MarsWeather.get(to).sync(to);
            }
            if (to.dimension().equals(Planets.MARS_ORBIT_KEY)) com.starhaven.advancement.Milestones.award(player, "mars_orbit");
            // Stage 4: one advancement and one arrival hint per destination
            Planets.of(to.dimension()).ifPresent(p -> {
                com.starhaven.discovery.Discoveries.unlock(player, "visited_" + p.id());
                String adv = switch (p.id()) {
                    case "jupiter_orbit" -> "jupiter";
                    case "saturn_orbit" -> "saturn";
                    case "mercury", "venus", "asteroid_belt", "europa", "titan", "enceladus" -> p.id();
                    default -> null;
                };
                if (adv != null) {
                    com.starhaven.advancement.Milestones.award(player, adv);
                    com.starhaven.guide.Hints.show(player, "arrive_" + p.id());
                }
            });
        });
    }

    /** Called each second from the survival tick for players in breathable air. (Stage 4: shelter packs no longer
     *  refill by themselves; they are charged at a Suit Refill Station.) */
    public static void breathable(ServerPlayer player) {
    }
}
