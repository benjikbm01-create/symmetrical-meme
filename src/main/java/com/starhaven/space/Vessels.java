package com.starhaven.space;

import com.starhaven.Starhaven;
import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Large vessels (the Wayfarer): flights, boarding and leaving, life support and the exterior shell. Flights run from
 * the vessel's record, so the crew can walk around inside while the vessel travels.
 */
public final class Vessels {

    /** Energy the life support and lights use per tick while someone is aboard. */
    public static final int LIFE_SUPPORT_PER_TICK = 1;

    private Vessels() {}

    // ------------------------------------------------------------------ creation

    /** A new vessel parked at a dock: shell outside, furnished interior, full battery, empty tanks. */
    public static VesselRecord create(MinecraftServer server, ServerLevel level, Dock dock, String name, ServerPlayer owner) {
        SpaceData data = SpaceData.get(server);
        VesselRecord v = data.createVessel(name, ShipClass.WAYFARER);
        v.owner = owner.getUUID();
        v.dimension = level.dimension();
        v.ground = Docks.park(dock.pos, dock.facing, ShipClass.WAYFARER);
        v.yaw = Docks.parkYaw(dock.facing);
        v.dockedAt = dock.id;
        v.energy = v.stats().energyCapacity();
        v.state = VesselRecord.State.LANDED;
        spawnShell(level, v);
        ServerLevel interiors = server.getLevel(Planets.INTERIORS_KEY);
        if (interiors != null) Interiors.ensure(interiors, v);
        data.touch();
        return v;
    }

    private static void spawnShell(ServerLevel level, VesselRecord v) {
        level.getChunk(BlockPos.containing(v.ground));
        WayfarerEntity shell = ModEntities.WAYFARER.create(level);
        if (shell == null) return;
        shell.bind(v);
        Vec3 at = shellPosition(v);
        shell.moveTo(at.x, at.y, at.z, v.yaw, 0);
        v.shell = shell.getUUID();
        level.addFreshEntity(shell);
    }

    private static void removeShell(MinecraftServer server, VesselRecord v) {
        if (v.shell == null) return;
        ServerLevel level = server.getLevel(v.dimension);
        Entity old = level == null ? null : level.getEntity(v.shell);
        if (old != null) old.discard();
        v.shell = null; // any copy still on disk removes itself when it loads
    }

    /** Where the shell should be right now (it rises on departure and descends on arrival). */
    public static Vec3 shellPosition(VesselRecord v) {
        return switch (v.state) {
            case LANDED, TRANSIT -> v.ground;
            case LAUNCHING -> {
                double t = v.stateTicks;
                yield v.ground.add(0, 0.0012 * t * t, 0);
            }
            case ARRIVING -> {
                float p = Math.min(1f, v.stateTicks / (float) VesselRecord.DESCENT_TICKS);
                double eased = 1 - Math.pow(1 - p, 2.2);
                yield v.ground.add(0, VesselRecord.ARRIVAL_HEIGHT * (1 - eased), 0);
            }
        };
    }

    // ------------------------------------------------------------------ boarding

    public static List<ServerPlayer> aboard(MinecraftServer server, VesselRecord v) {
        List<ServerPlayer> out = new ArrayList<>();
        ServerLevel interiors = server.getLevel(Planets.INTERIORS_KEY);
        if (interiors == null) return out;
        for (ServerPlayer p : interiors.players()) if (VesselRecord.cellOf(p.blockPosition()) == v.cell) out.add(p);
        return out;
    }

    @Nullable
    public static VesselRecord of(ServerPlayer player) {
        if (!Planets.isInterior(player.level())) return null;
        return SpaceData.get(player.server).vesselByCell(VesselRecord.cellOf(player.blockPosition()));
    }

    public static void board(ServerPlayer player, VesselRecord v) {
        ServerLevel interiors = player.server.getLevel(Planets.INTERIORS_KEY);
        if (interiors == null) return;
        Interiors.ensure(interiors, v);
        Vec3 at = v.boardingPoint();
        player.teleportTo(interiors, at.x, at.y, at.z, 270, 0); // facing into the cabin (west)
        interiors.playSound(null, BlockPos.containing(at), ModSounds.HATCH, SoundSource.BLOCKS, 1, 1);
        Hints.show(player, "vessel_aboard");
        player.displayClientMessage(Component.translatable("message.starhaven.vessel_boarded", v.name).withStyle(ChatFormatting.AQUA), true);
    }

    /** Leaving through the hatch: you step out beside the vessel wherever it is now. */
    public static void exit(ServerPlayer player) {
        VesselRecord v = of(player);
        if (v == null) return;
        if (v.state != VesselRecord.State.LANDED) {
            player.displayClientMessage(Component.translatable("message.starhaven.hatch_sealed").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        ServerLevel level = player.server.getLevel(v.dimension);
        if (level == null) return;
        boolean odyssey = com.starhaven.odyssey.Odysseys.is(v);
        double out = odyssey ? com.starhaven.odyssey.Odysseys.HULL_WIDTH / 2.0 + 2 : ShipClass.WAYFARER.width / 2.0 + 1.5;
        Vec3 side = new Vec3(out, 0, 0).yRot(-v.yaw * Mth.DEG_TO_RAD);
        Vec3 at = v.ground.add(side).add(0, odyssey ? 6 : 0, 0);   // the Odyssey's airlock opens to space, mid-hull
        level.getChunk(BlockPos.containing(at));
        player.level().playSound(null, player.blockPosition(), ModSounds.HATCH, SoundSource.BLOCKS, 1, 1);
        player.teleportTo(level, at.x, at.y, at.z, v.yaw + 90, 0);
    }

    // ------------------------------------------------------------------ flight

    public static Travel.Ship travelInfo(VesselRecord v) {
        return travelInfo(v, null);
    }

    /** The vessel's journey context, with the player at the helm (their route knowledge and pad access count). */
    public static Travel.Ship travelInfo(VesselRecord v, @Nullable net.minecraft.server.level.ServerPlayer pilot) {
        return new Travel.Ship(v.stats(), v.planet(), v.fuel, v.condition, false, v.dockedAt, true, pilot, v.energy);
    }

    @Nullable
    public static Component launchProblem(MinecraftServer server, VesselRecord v, Destination to) {
        return launchProblem(server, v, to, null);
    }

    @Nullable
    public static Component launchProblem(MinecraftServer server, VesselRecord v, Destination to, @Nullable net.minecraft.server.level.ServerPlayer pilot) {
        if (v.state != VesselRecord.State.LANDED) return Component.translatable("cockpit.starhaven.in_flight");
        Travel.Option o = Travel.validate(server, travelInfo(v, pilot), to);
        if (o == null) return Component.translatable("nav.starhaven.unavailable");
        return o.problem();
    }

    public static void launch(MinecraftServer server, VesselRecord v, Destination to) {
        launch(server, v, to, null);
    }

    public static void launch(MinecraftServer server, VesselRecord v, Destination to, @Nullable net.minecraft.server.level.ServerPlayer pilot) {
        Travel.Option o = Travel.validate(server, travelInfo(v, pilot), to);
        if (o == null) return;
        v.fuel -= o.fuel();
        // Stage 6D: a fusion torch's containment or the fold drive's charge leaves the battery now (validated above)
        int charge = com.starhaven.propulsion.Propulsion.batteryEnergy(v.stats(), v.planet(), to.planetOrEarth());
        v.energy = Math.max(0, v.energy - charge);
        com.starhaven.propulsion.PropulsionEvents.departed(aboard(server, v), v.stats(), v.planet(), to.planetOrEarth(), charge);
        v.condition = Math.max(0, v.condition - v.stats().wear(v.planet()));
        if (v.dockedAt < 0) v.landingSites.put(v.planet().id(), BlockPos.containing(v.ground));
        v.destination = to;
        v.dockedAt = -1;
        v.state = VesselRecord.State.LAUNCHING;
        v.stateTicks = 0;
        SpaceData.get(server).touch();
        ServerLevel level = server.getLevel(v.dimension);
        if (level != null) WayfarerEntity.playAt(level, v.ground, ModSounds.LAUNCH_IGNITION, 3f);
        for (ServerPlayer p : aboard(server, v)) {
            p.playNotifySound(ModSounds.LAUNCH_IGNITION, SoundSource.NEUTRAL, 1f, 0.9f);
            p.displayClientMessage(Component.translatable("message.starhaven.vessel_departing", o.name()).withStyle(ChatFormatting.AQUA), false);
        }
        Starhaven.LOG.info("[vessel] {} departing {} -> {} ({} fuel left)", v.name, v.planet().id(), to.encode(), v.fuel);
    }

    /** Called every server tick. */
    public static void tick(MinecraftServer server) {
        SpaceData data = SpaceData.get(server);
        for (VesselRecord v : data.vessels()) tick(server, data, v);
    }

    private static void tick(MinecraftServer server, SpaceData data, VesselRecord v) {
        if (com.starhaven.odyssey.Odysseys.is(v)) {   // Stage 6: the flagship's own journeys and life support
            com.starhaven.odyssey.Odysseys.tick(server, data, v);
            return;
        }
        List<ServerPlayer> crew = server.getTickCount() % 20 == 0 || v.state != VesselRecord.State.LANDED ? aboard(server, v) : List.of();
        // a journey only advances while someone is aboard and online (no offline travel)
        if (v.state != VesselRecord.State.TRANSIT || !crew.isEmpty()) v.stateTicks++;
        switch (v.state) {
            case LANDED -> { }
            case LAUNCHING -> {
                if (v.stateTicks % 40 == 1) for (ServerPlayer p : crew) p.playNotifySound(ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 0.8f, 0.8f);
                Planet to = v.destination == null ? v.planet() : v.destination.planetOrEarth();
                if (v.stateTicks == VesselRecord.ASCENT_TICKS - 40) {
                    for (ServerPlayer p : crew) ModNetwork.sendTransit(p, to, Travel.ticks(v.planet(), to, v.stats()) + 60);
                }
                if (v.stateTicks >= VesselRecord.ASCENT_TICKS) depart(server, data, v);
            }
            case TRANSIT -> {
                if (v.stateTicks >= v.transitTicks) {
                    v.state = VesselRecord.State.ARRIVING;
                    v.stateTicks = 0;
                    data.touch();
                }
            }
            case ARRIVING -> {
                if (v.stateTicks % 40 == 1) for (ServerPlayer p : crew) p.playNotifySound(ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 0.6f, 1f);
                if (v.stateTicks >= VesselRecord.DESCENT_TICKS) arrive(server, data, v, crew);
            }
        }
        // Life support while anyone is aboard (nothing runs while the vessel is empty: no unattended production).
        if (server.getTickCount() % 20 == 0 && !crew.isEmpty()) {
            int before = v.energy;
            v.energy = Math.max(0, v.energy - LIFE_SUPPORT_PER_TICK * 20);
            if (before > 0 && v.energy == 0) {
                for (ServerPlayer p : crew) {
                    p.displayClientMessage(Component.translatable("message.starhaven.vessel_no_power").withStyle(ChatFormatting.RED), false);
                    p.playNotifySound(ModSounds.OXYGEN_CRITICAL, SoundSource.PLAYERS, 1f, 1f);
                }
            }
            electrolyse(v);
            int airBefore = v.oxygen;
            if (v.energy > 0) v.oxygen = Math.max(0, v.oxygen - crew.size());   // each person breathes 1 O₂ a second
            if (airBefore > 0 && v.oxygen == 0) {
                for (ServerPlayer p : crew) {
                    p.displayClientMessage(Component.translatable("message.starhaven.vessel_no_air").withStyle(ChatFormatting.RED), false);
                    p.playNotifySound(ModSounds.OXYGEN_CRITICAL, SoundSource.PLAYERS, 1f, 1f);
                }
            }
            for (ServerPlayer p : crew) ModNetwork.sendVesselStatus(p, v, data);
        }
        if (server.getTickCount() % 200 == 0) data.touch();
    }

    /** End of the ascent: the vessel leaves this place and appears high above its destination. */
    private static void depart(MinecraftServer server, SpaceData data, VesselRecord v) {
        Destination dest = v.destination == null ? Destination.surface(v.planet()) : v.destination;
        Planet from = v.planet();
        Planet to = dest.planetOrEarth();
        ServerLevel here = server.getLevel(v.dimension);
        removeShell(server, v);
        Travel.Arrival arrival = Travel.arrive(server, dest, ShipClass.WAYFARER, v.landingSites.get(to.id()),
            BlockPos.containing(v.ground), v.yaw, null, v.name);
        v.dimension = arrival.level().dimension();
        v.ground = arrival.ground();
        v.yaw = arrival.yaw();
        v.dockedAt = arrival.dock();
        v.transitTicks = Travel.ticks(from, Planets.of(v.dimension).orElse(to), v.stats());
        v.transitFrom = from.id();
        v.state = VesselRecord.State.TRANSIT;
        v.stateTicks = 0;
        spawnShell(arrival.level(), v);
        if (arrival.note() != null) for (ServerPlayer p : aboard(server, v)) p.displayClientMessage(arrival.note(), false);
        data.touch();
        if (here == null) Starhaven.LOG.warn("[vessel] departure level missing");
    }

    private static void arrive(MinecraftServer server, SpaceData data, VesselRecord v, List<ServerPlayer> crew) {
        v.state = VesselRecord.State.LANDED;
        v.stateTicks = 0;
        if (v.dockedAt < 0) v.landingSites.put(v.planet().id(), BlockPos.containing(v.ground));
        ServerLevel level = server.getLevel(v.dimension);
        if (level != null) WayfarerEntity.playAt(level, v.ground, v.dockedAt >= 0 ? ModSounds.DOCKING_CLAMP : ModSounds.TOUCHDOWN, 3f);
        Dock dock = v.dockedAt >= 0 ? data.dock(v.dockedAt) : null;
        Component where = dock != null ? Component.literal(dock.name) : v.planet().displayName();
        for (ServerPlayer p : crew) {
            p.playNotifySound(v.dockedAt >= 0 ? ModSounds.DOCKING_CLAMP : ModSounds.TOUCHDOWN, SoundSource.NEUTRAL, 1f, 1f);
            p.displayClientMessage(Component.translatable("message.starhaven.vessel_arrived", where).withStyle(ChatFormatting.GREEN), false);
        }
        data.touch();
        Starhaven.LOG.info("[vessel] {} arrived in {} at {} (dock {})", v.name, v.dimension.location(), v.ground, v.dockedAt);
    }

    // ------------------------------------------------------------------ maintenance

    public static Component statusLine(VesselRecord v) {
        return Component.translatable("status.starhaven.vessel", v.name, v.fuel, v.stats().fuelCapacity(),
            String.format("%,d", v.energy), String.format("%,d", v.stats().energyCapacity()), v.condition).withStyle(ChatFormatting.AQUA);
    }

    public static void repairWithKit(ServerPlayer player, VesselRecord v, ItemStack kit) {
        if (v.condition >= 100) {
            player.displayClientMessage(Component.translatable("message.starhaven.hull_full").withStyle(ChatFormatting.GREEN), true);
            return;
        }
        v.condition = Math.min(100, v.condition + 30);
        if (!player.getAbilities().instabuild) kit.shrink(1);
        player.level().playSound(null, player.blockPosition(), ModSounds.BUILD_MODULE, SoundSource.PLAYERS, 0.7f, 1.3f);
        player.displayClientMessage(Component.translatable("message.starhaven.hull_repaired", v.condition).withStyle(ChatFormatting.GREEN), true);
        SpaceData.get(player.server).touch();
    }

    /** Emergency power: the engineering console burns 50 fuel in the auxiliary generator for 10,000 E. */
    public static Component burnFuelForPower(VesselRecord v) {
        if (v.fuel < 50) return Component.translatable("message.starhaven.vessel_no_fuel_for_power").withStyle(ChatFormatting.GOLD);
        if (v.energy >= v.stats().energyCapacity()) return Component.translatable("message.starhaven.vessel_battery_full").withStyle(ChatFormatting.GREEN);
        v.fuel -= 50;
        v.energy = Math.min(v.stats().energyCapacity(), v.energy + 10_000);
        return Component.translatable("message.starhaven.vessel_generator", String.format("%,d", v.energy)).withStyle(ChatFormatting.GREEN);
    }

    /** Energy per O₂ unit made aboard, and the onboard electrolyser's rate (units a second). */
    public static final int ELECTROLYSIS_ENERGY = 40, ELECTROLYSIS_RATE = 10;

    /** The onboard electrolyser: water + energy into breathing air, a few units a second while crew is aboard. */
    private static void electrolyse(VesselRecord v) {
        int perWater = com.starhaven.config.StarhavenConfig.WATER_TO_OXYGEN.get();
        for (int i = 0; i < ELECTROLYSIS_RATE; i++) {
            if (v.oxygen >= v.oxygenCapacity() || v.energy < ELECTROLYSIS_ENERGY * 4) return;   // keep power for the fans
            if (v.waterLeft <= 0) {
                if (v.water <= 0) return;
                v.water--;
                v.waterLeft = perWater;
            }
            v.waterLeft--;
            v.energy -= ELECTROLYSIS_ENERGY;
            v.oxygen++;
        }
    }

    /** Engineering console: loads water from the player's inventory into the electrolyser's tank. */
    public static Component loadWater(ServerPlayer player, VesselRecord v) {
        int loaded = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.items.size() && v.water < v.waterCapacity(); i++) {
            ItemStack s = inv.items.get(i);
            while (v.water < v.waterCapacity()) {
                int value = com.starhaven.machine.OxygenGeneratorBlockEntity.waterValue(s);
                if (value <= 0 || v.water + value > v.waterCapacity()) break;
                if (s.is(ModItems.WATER_CANISTER)) {
                    com.starhaven.item.WaterCanisterItem.setWater(s, com.starhaven.item.WaterCanisterItem.water(s) - 1);
                } else if (s.is(net.minecraft.world.item.Items.WATER_BUCKET)) {
                    inv.items.set(i, new ItemStack(net.minecraft.world.item.Items.BUCKET));
                    s = inv.items.get(i);
                } else {
                    s.shrink(1);
                }
                v.water += value;
                loaded += value;
            }
        }
        if (loaded == 0) return Component.translatable("message.starhaven.vessel_no_water").withStyle(ChatFormatting.GOLD);
        SpaceData.get(player.server).touch();
        return Component.translatable("message.starhaven.vessel_water_loaded", loaded, v.water, v.waterCapacity()).withStyle(ChatFormatting.GREEN);
    }

    /** The upgrade slots read the vessel's capacity; keep fuel/energy inside it after a change. */
    public static void clamp(VesselRecord v) {
        v.fuel = Math.min(v.fuel, v.stats().fuelCapacity());
        v.energy = Math.min(v.energy, v.stats().energyCapacity());
    }

    static boolean isRepairKit(ItemStack s) {
        return s.is(ModItems.REPAIR_KIT);
    }
}
