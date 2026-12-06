package com.starhaven.space;

import com.starhaven.discovery.Discoveries;
import com.starhaven.guide.Hints;
import com.starhaven.machine.DockingPortBlockEntity;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Server side of the station/ship screens that are not inventories: navigation, docking port, shipyard and the
 * vessel's engineering console. The server sends the screen's data as NBT; the client sends back named actions,
 * which are validated here (distance, seat, aboard).
 */
public final class Panels {

    public static final String NAV = "nav", DOCK = "dock", SHIPYARD = "shipyard", ENGINEERING = "engineering", CREW = "crew";

    private Panels() {}

    private static String json(ServerPlayer p, Component c) {
        return Component.Serializer.toJson(c, p.registryAccess());
    }

    // ------------------------------------------------------------------ opening

    public static void openDock(ServerPlayer player, BlockPos pos) {
        CompoundTag ref = new CompoundTag();
        ref.put("pos", NbtUtils.writeBlockPos(pos));
        send(player, DOCK, ref, true);
        Hints.show(player, "docking_port");
    }

    public static void openShipyard(ServerPlayer player, BlockPos pos) {
        CompoundTag ref = new CompoundTag();
        ref.put("pos", NbtUtils.writeBlockPos(pos));
        send(player, SHIPYARD, ref, true);
        Hints.show(player, "shipyard");
    }

    /** Navigation for the shuttle the player sits in. */
    public static void openShuttleNav(ServerPlayer player) {
        if (!(player.getVehicle() instanceof SkylarkEntity ship)) {
            player.displayClientMessage(Component.translatable("cockpit.starhaven.sit_first").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        CompoundTag ref = new CompoundTag();
        ref.putInt("ship", ship.getId());
        send(player, NAV, ref, true);
        Hints.show(player, "navigation");
    }

    /** Navigation from a vessel's helm. */
    public static void openHelm(ServerPlayer player) {
        VesselRecord v = Vessels.of(player);
        if (v == null) return;
        if (com.starhaven.odyssey.Odysseys.is(v)) {   // Stage 6: the flagship's bridge (orbits only, departure check)
            com.starhaven.odyssey.OdysseyPanels.open(player, com.starhaven.odyssey.OdysseyPanels.BRIDGE);
            return;
        }
        CompoundTag ref = new CompoundTag();
        ref.putInt("vessel", v.id);
        send(player, NAV, ref, true);
        Hints.show(player, "navigation");
    }

    public static void openEngineering(ServerPlayer player) {
        VesselRecord v = Vessels.of(player);
        if (v == null) return;
        if (com.starhaven.odyssey.Odysseys.is(v)) {
            com.starhaven.odyssey.OdysseyPanels.open(player, com.starhaven.odyssey.OdysseyPanels.REACTOR);
            return;
        }
        CompoundTag ref = new CompoundTag();
        ref.putInt("vessel", v.id);
        send(player, ENGINEERING, ref, true);
    }

    private static void send(ServerPlayer player, String kind, CompoundTag ref, boolean open) {
        CompoundTag data = build(player, kind, ref);
        if (data == null) return;
        // A panel replaces whatever menu was open (e.g. Navigation from the cockpit): close that menu on the server
        // too, or it stays open there and is closed later, taking the panel (or the next screen) with it.
        if (open && player.containerMenu != player.inventoryMenu) player.closeContainer();
        data.put("ref", ref);
        ModNetwork.sendPanel(player, kind, data, open);
    }

    // ------------------------------------------------------------------ data

    /** The data a panel of this kind would show this player (null if it cannot be opened from here). */
    @Nullable
    public static CompoundTag build(ServerPlayer player, String kind, CompoundTag ref) {
        return switch (kind) {
            case NAV -> nav(player, ref);
            case DOCK -> dock(player, ref);
            case SHIPYARD -> shipyard(player, ref);
            case ENGINEERING -> engineering(player, ref);
            case CREW -> crew(player);
            case com.starhaven.odyssey.OdysseyPanels.KIND -> com.starhaven.odyssey.OdysseyPanels.build(player, ref);
            case com.starhaven.infra.InfraPanels.KIND -> com.starhaven.infra.InfraPanels.build(player, ref);   // Stage 6I
            case com.starhaven.construction.HabitatPanels.KIND -> com.starhaven.construction.HabitatPanels.build(player, ref);   // Stage 7H
            default -> null;
        };
    }

    /** Stage 5 crew panel: your crew, its members (online or not), your open invitations, players you can invite. */
    private static CompoundTag crew(ServerPlayer player) {
        var crews = com.starhaven.crew.Crews.get(player.server);
        CompoundTag t = new CompoundTag();
        var c = crews.crewOf(player.getUUID());
        if (c != null) {
            t.putString("crew", c.name);
            t.putBoolean("founder", player.getUUID().equals(c.founder));
            ListTag members = new ListTag();
            for (java.util.UUID u : c.members) {
                CompoundTag m = new CompoundTag();
                m.putString("uuid", u.toString());
                m.putString("name", c.names.getOrDefault(u, "?"));
                m.putBoolean("online", player.server.getPlayerList().getPlayer(u) != null);
                m.putBoolean("founder", u.equals(c.founder));
                members.add(m);
            }
            t.put("members", members);
            ListTag candidates = new ListTag();
            for (ServerPlayer p : player.server.getPlayerList().getPlayers()) {
                if (p == player || c.members.contains(p.getUUID()) || crews.crewOf(p.getUUID()) != null) continue;
                CompoundTag m = new CompoundTag();
                m.putString("uuid", p.getUUID().toString());
                m.putString("name", p.getGameProfile().getName());
                m.putBoolean("invited", c.invites.contains(p.getUUID()));
                candidates.add(m);
            }
            t.put("candidates", candidates);
        }
        ListTag invites = new ListTag();
        for (var inv : crews.invitesFor(player.getUUID())) {
            CompoundTag m = new CompoundTag();
            m.putInt("id", inv.id);
            m.putString("name", inv.name);
            m.putString("from", inv.names.getOrDefault(inv.founder, "?"));
            invites.add(m);
        }
        t.put("invites", invites);
        return t;
    }

    @Nullable
    private static Component crewAction(ServerPlayer player, String action, String arg) {
        var crews = com.starhaven.crew.Crews.get(player.server);
        try {
            return switch (action) {
                case "create" -> crews.create(player, arg);
                case "invite" -> {
                    ServerPlayer target = player.server.getPlayerList().getPlayer(java.util.UUID.fromString(arg));
                    yield target == null ? null : crews.invite(player, target);
                }
                case "accept" -> crews.accept(player, Integer.parseInt(arg));
                case "decline" -> crews.decline(player, Integer.parseInt(arg));
                case "leave" -> crews.leave(player);
                case "remove" -> crews.remove(player, java.util.UUID.fromString(arg));
                case "rename" -> crews.rename(player, arg);
                default -> null;
            };
        } catch (IllegalArgumentException e) {
            return null;   // a malformed id from a modified client: ignore
        }
    }

    @Nullable
    private static SkylarkEntity shuttle(ServerPlayer player, CompoundTag ref) {
        if (!ref.contains("ship")) return null;
        Entity e = player.level().getEntity(ref.getInt("ship"));
        return e instanceof SkylarkEntity s ? s : null;
    }

    @Nullable
    private static VesselRecord vessel(ServerPlayer player, CompoundTag ref) {
        if (!ref.contains("vessel")) return null;
        VesselRecord v = SpaceData.get(player.server).vessel(ref.getInt("vessel"));
        VesselRecord aboard = Vessels.of(player);
        return v != null && aboard == v ? v : null;
    }

    @Nullable
    private static BlockPos near(ServerPlayer player, CompoundTag ref) {
        BlockPos pos = NbtUtils.readBlockPos(ref, "pos").orElse(null);
        if (pos == null || player.distanceToSqr(pos.getCenter()) > 100) return null;
        return pos;
    }

    private static CompoundTag nav(ServerPlayer player, CompoundTag ref) {
        SkylarkEntity s = shuttle(player, ref);
        VesselRecord v = vessel(player, ref);
        if (s == null && v == null) return null;
        if (s == null && com.starhaven.odyssey.Odysseys.is(v)) return null;   // the flagship has its own bridge
        Travel.Ship ship = s != null ? s.travelInfo() : Vessels.travelInfo(v, player);
        CompoundTag t = new CompoundTag();
        t.putString("name", s != null ? s.getDisplayName().getString() : v.name);
        t.putString("class", ship.stats().ship().id());
        t.putString("here", ship.here().id());
        t.putInt("fuel", ship.fuel());
        t.putInt("capacity", ship.stats().fuelCapacity());
        t.putInt("condition", ship.condition());
        t.putBoolean("landed", s != null ? s.state() == SkylarkEntity.State.LANDED : v.state == VesselRecord.State.LANDED);
        t.putBoolean("seated", s == null || s.hasPassenger(player));
        ListTag options = new ListTag();
        for (Travel.Option o : Travel.options(player.server, ship)) {
            CompoundTag x = new CompoundTag();
            x.putString("dest", o.destination().encode());
            x.putString("kind", o.kind().name());
            x.putString("name", json(player, o.name()));
            x.putString("planet", o.planet());
            x.putInt("fuel", o.fuel());
            x.putInt("ticks", o.ticks());
            x.putLong("km", o.km());
            x.putInt("depot", o.depotFuel());
            if (o.problem() != null) x.putString("problem", json(player, o.problem()));
            com.starhaven.world.Planet dest = com.starhaven.world.Planets.byId(o.planet()).orElse(null);
            if (dest != null && !dest.system().equals(ship.here().system()) && !dest.system().equals("earth")) {
                // Going out is half the trip: say what the way home costs before anyone commits.
                int back = Travel.fuelCost(ship.stats(), dest, com.starhaven.world.Planets.EARTH_ORBIT);
                x.putString("note", json(player, net.minecraft.network.chat.Component.translatable(
                    dest.body().equals("mars") ? "nav.starhaven.mars_return" : "nav.starhaven.return_cost", back, dest.displayName())));
                if (dest.body().equals("mars")) com.starhaven.guide.Hints.show(player, "mars_prep");
            }
            options.add(x);
        }
        t.put("options", options);
        ListTag visited = new ListTag();
        for (com.starhaven.world.Planet pl : com.starhaven.world.Planets.ALL) {
            if (pl == com.starhaven.world.Planets.EARTH || com.starhaven.discovery.Discoveries.knows(player, "visited_" + pl.id())) {
                visited.add(net.minecraft.nbt.StringTag.valueOf(pl.id()));
            }
        }
        t.put("visited", visited);
        ListTag stations = new ListTag();
        for (Station st : SpaceData.get(player.server).stations()) {
            CompoundTag x = new CompoundTag();
            x.putString("name", st.name);
            x.putString("orbit", st.orbit);
            stations.add(x);
        }
        t.put("stations", stations);
        if (s != null) {
            CompoundTag local = local(player, s);
            if (local != null) t.put("local", local);
        }
        return t;
    }

    /**
     * Stage 7K, Navigation's Surface tab: the landing pads this pilot established on this world (or the Odyssey's bays
     * in its hangar) and the regions orbital repositioning can reach - eight directions at four distances from the ship.
     * Regions are only coordinates: nothing about what is there is looked up or sent (no ruins, ores or hidden sites).
     */
    @Nullable
    private static CompoundTag local(ServerPlayer player, SkylarkEntity s) {
        if (!com.starhaven.ship.LocalTrips.available(s)) return null;
        ServerLevel level = (ServerLevel) s.level();
        CompoundTag local = new CompoundTag();
        boolean interior = com.starhaven.world.Planets.isInterior(level), orbit = com.starhaven.world.Planets.isOrbit(level);
        local.putInt("x", s.getBlockX());
        local.putInt("z", s.getBlockZ());
        local.putBoolean("orbit", orbit);
        local.putBoolean("hangar", interior);
        int extra = SkylarkEntity.COUNTDOWN_TICKS + SkylarkEntity.HOLD_TICKS + SkylarkEntity.ASCENT_TICKS + SkylarkEntity.DESCENT_TICKS;
        ListTag pads = new ListTag();
        for (com.starhaven.ship.LocalTrips.Trip trip : com.starhaven.ship.LocalTrips.pads(s, player)) {
            CompoundTag x = tripTag(player, trip, extra);
            Dock d = SpaceData.get(player.server).dock(trip.destination().dock());
            if (d != null) {
                x.putInt("dx", d.pos.getX() - s.getBlockX());
                x.putInt("dz", d.pos.getZ() - s.getBlockZ());
            }
            pads.add(x);
        }
        local.put("pads", pads);
        // Stage 7K: in an orbit, the derelict satellites this pilot has sighted (never one nobody has seen)
        ListTag wrecks = new ListTag();
        for (com.starhaven.ship.LocalTrips.Trip trip : com.starhaven.ship.Derelicts.trips(s, player)) {
            CompoundTag x = tripTag(player, trip, extra);
            KnownWreck w = SpaceData.get(player.server).wreck(trip.destination().wreck());
            if (w != null) {
                x.putInt("dx", w.pos.getX() - s.getBlockX());
                x.putInt("dz", w.pos.getZ() - s.getBlockZ());
            }
            wrecks.add(x);
        }
        local.put("wrecks", wrecks);
        ListTag regions = new ListTag();
        int[] rings = orbit ? com.starhaven.ship.LocalTrips.ORBIT_RINGS : com.starhaven.ship.LocalTrips.SURFACE_RINGS;
        local.putIntArray("rings", rings);
        if (!interior) {
            for (int dir = 0; dir < 8; dir++) {
                double a = Math.toRadians(dir * 45);
                for (int dist : rings) {
                    int dx = (int) Math.round(Math.sin(a) * dist), dz = (int) Math.round(-Math.cos(a) * dist);   // 0 = north (-z)
                    CompoundTag x = tripTag(player, com.starhaven.ship.LocalTrips.regionTrip(s, s.getBlockX() + dx, s.getBlockZ() + dz), extra);
                    x.putInt("dir", dir);
                    x.putInt("dist", dist);
                    x.putInt("dx", dx);
                    x.putInt("dz", dz);
                    regions.add(x);
                }
            }
        }
        local.put("regions", regions);
        if (!regions.isEmpty()) com.starhaven.guide.Hints.show(player, "orbital_reposition");
        return local;
    }

    private static CompoundTag tripTag(ServerPlayer player, com.starhaven.ship.LocalTrips.Trip trip, int extra) {
        CompoundTag x = new CompoundTag();
        x.putString("dest", trip.destination().encode());
        x.putString("kind", trip.kind().name());
        x.putString("name", json(player, trip.name()));
        x.putInt("fuel", trip.fuel());
        x.putInt("ticks", trip.ticks() + extra);
        x.putInt("blocks", trip.distance());
        if (trip.problem() != null) x.putString("problem", json(player, trip.problem()));
        return x;
    }

    private static CompoundTag dock(ServerPlayer player, CompoundTag ref) {
        BlockPos pos = near(player, ref);
        if (pos == null || !(player.level().getBlockEntity(pos) instanceof DockingPortBlockEntity port)) return null;
        ServerLevel level = player.serverLevel();
        Dock d = port.ensureRegistered(null);
        CompoundTag t = new CompoundTag();
        t.putString("name", d.name);
        t.putString("owner", d.ownerName);
        t.putString("access", d.access.name().toLowerCase());
        t.putBoolean("manageable", d.manageable(player));
        // Stage 7K: a pad on a planet's surface becomes a landing-pad destination once you have been here and established it
        Component establish = Docks.establishProblem(level, d);
        t.putBoolean("surface", d.vessel < 0 && d.station < 0 && !com.starhaven.world.Planets.isOrbit(level) && !com.starhaven.world.Planets.isInterior(level));
        t.putBoolean("established", d.establishedFor(player.getUUID()));
        t.putBoolean("allowed", d.allows(player));
        if (establish != null) t.putString("establishProblem", json(player, establish));
        Station st = d.station >= 0 ? SpaceData.get(player.server).station(d.station) : null;
        t.putString("station", st == null ? "" : st.name);
        com.starhaven.world.Planet place = com.starhaven.odyssey.Odysseys.placeOf(player.server, d);
        t.putString("planet", place == null ? "earth" : place.id());
        if (d.vessel >= 0) t.put("bay", com.starhaven.odyssey.BayService.tag(player, d, port));
        var tanks = Docks.tanks(level, pos);
        int fuel = Docks.fuelIn(tanks), room = 0;
        for (FuelTankBlockEntity tank : tanks) room += tank.room();
        t.putInt("tanks", tanks.size());
        t.putInt("tankFuel", fuel);
        t.putInt("tankCapacity", tanks.size() * FuelTankBlockEntity.CAPACITY);
        t.putLong("gen", port.gridGeneration());
        t.putLong("use", port.gridUse());
        t.putBoolean("charging", port.charging());
        for (ShipClass c : ShipClass.values()) if (c != ShipClass.ODYSSEY) t.putBoolean("clear_" + c.id(), Docks.padClear(level, d, c, null));
        Object ship = Docks.vesselAt(level, d);
        if (ship == null) ship = Docks.shuttleAt(level, d);
        if (ship != null) t.put("ship", shipTag(player, ship));
        else {
            SkylarkEntity near = Docks.shuttleNear(level, d, 32);
            if (near != null) {
                CompoundTag n = new CompoundTag();
                n.putString("name", near.getDisplayName().getString());
                n.putInt("dist", (int) Math.round(Math.sqrt(near.distanceToSqr(Vec3.atCenterOf(d.pos)))));
                n.putBoolean("fits", Docks.padClear(level, d, near.shipClass(), near));
                n.putBoolean("allowed", d.allows(player));
                n.putInt("fuel", near.fuel());
                t.put("nearby", n);
            }
        }
        t.putInt("room", room);
        return t;
    }

    private static CompoundTag shipTag(ServerPlayer player, Object ship) {
        CompoundTag x = new CompoundTag();
        ShipStats stats = Shipyard.statsOf(ship);
        x.putString("class", stats.ship().id());
        x.putString("name", ship instanceof SkylarkEntity s ? s.getDisplayName().getString() : ((VesselRecord) ship).name);
        x.putInt("fuel", Shipyard.fuelOf(ship));
        x.putInt("capacity", stats.fuelCapacity());
        x.putInt("condition", Shipyard.conditionOf(ship));
        if (ship instanceof VesselRecord v) {
            x.putInt("energy", v.energy);
            x.putInt("energyCapacity", stats.energyCapacity());
        }
        ListTag ups = new ListTag();
        var slots = Shipyard.upgradesOf(ship);
        for (int i = 0; i < stats.ship().upgradeSlots; i++) {
            Upgrade u = Upgrade.of(slots.getItem(i));
            ups.add(net.minecraft.nbt.StringTag.valueOf(u == null ? "" : u.id()));
        }
        x.put("upgrades", ups);
        return x;
    }

    private static CompoundTag shipyard(ServerPlayer player, CompoundTag ref) {
        BlockPos pos = near(player, ref);
        if (pos == null) return null;
        ServerLevel level = player.serverLevel();
        Dock d = Shipyard.dockFor(level, pos);
        CompoundTag t = new CompoundTag();
        t.putString("dock", d == null ? "" : d.name);
        t.putBoolean("orbit", Planets.isOrbit(level));
        ListTag bps = new ListTag();
        for (Shipyard.Blueprint bp : Shipyard.BLUEPRINTS) {
            CompoundTag x = new CompoundTag();
            x.putString("class", bp.ship().id());
            x.putString("research", bp.research());
            x.putBoolean("researched", Discoveries.knows(player, bp.research()));
            x.putBoolean("orbitOnly", bp.orbitOnly());
            Component blocker = Shipyard.blocker(player, level, pos, bp);
            if (blocker != null) x.putString("problem", json(player, blocker));
            ListTag parts = new ListTag();
            for (Shipyard.Part p : bp.parts()) {
                CompoundTag pt = new CompoundTag();
                pt.putString("item", BuiltInRegistries.ITEM.getKey(p.item()).toString());
                pt.putInt("need", p.count());
                pt.putInt("have", Shipyard.have(player, p.item()));
                parts.add(pt);
            }
            x.put("parts", parts);
            bps.add(x);
        }
        t.put("blueprints", bps);
        Object ship = Shipyard.dockedShip(level, pos);
        if (ship != null) {
            CompoundTag st = shipTag(player, ship);
            ListTag cost = new ListTag();
            for (Shipyard.Part p : Shipyard.overhaulCost(Shipyard.conditionOf(ship))) {
                CompoundTag pt = new CompoundTag();
                pt.putString("item", BuiltInRegistries.ITEM.getKey(p.item()).toString());
                pt.putInt("need", p.count());
                pt.putInt("have", Shipyard.have(player, p.item()));
                cost.add(pt);
            }
            st.put("overhaul", cost);
            ListTag available = new ListTag();
            for (Upgrade u : Upgrade.values()) {
                if (!u.fits(Shipyard.classOf(ship))) continue;
                CompoundTag ut = new CompoundTag();
                ut.putString("id", u.id());
                ut.putString("item", BuiltInRegistries.ITEM.getKey(u.item()).toString());
                ut.putInt("have", Shipyard.have(player, u.item()));
                available.add(ut);
            }
            st.put("available", available);
            // Stage 6D: the engine page (every engine for this class, with real example journeys)
            st.put("propulsion", com.starhaven.propulsion.EngineSheet.sheet(player, Shipyard.statsOf(ship)));
            t.put("ship", st);
        }
        return t;
    }

    private static CompoundTag engineering(ServerPlayer player, CompoundTag ref) {
        VesselRecord v = vessel(player, ref);
        if (v == null) return null;
        CompoundTag t = shipTag(player, v);
        Dock d = v.dockedAt >= 0 ? SpaceData.get(player.server).dock(v.dockedAt) : null;
        t.putString("dock", d == null ? "" : d.name);
        t.putString("planet", v.planet().id());
        t.putString("state", v.state.name());
        t.putBoolean("lifeSupport", v.lifeSupportOnline());
        t.putInt("kits", Shipyard.have(player, ModItems.REPAIR_KIT));
        t.putInt("oxygen", v.oxygen);
        t.putInt("oxygenCapacity", v.oxygenCapacity());
        t.putInt("water", v.water);
        t.putInt("waterCapacity", v.waterCapacity());
        return t;
    }

    // ------------------------------------------------------------------ actions

    public static void act(ServerPlayer player, String kind, CompoundTag ref, String action, String arg) {
        if (kind.equals(com.starhaven.odyssey.OdysseyPanels.KIND)) {
            com.starhaven.odyssey.OdysseyPanels.act(player, ref, action, arg);
            return;
        }
        if (kind.equals(com.starhaven.infra.InfraPanels.KIND)) {   // Stage 6I: fusion reactor, hub, project consoles
            com.starhaven.infra.InfraPanels.act(player, ref, action, arg);
            return;
        }
        if (kind.equals(com.starhaven.construction.HabitatPanels.KIND)) {   // Stage 7H: the Habitat Overview
            com.starhaven.construction.HabitatPanels.act(player, ref, action, arg);
            return;
        }
        Component result = switch (kind) {
            case NAV -> navAction(player, ref, action, arg);
            case DOCK -> dockAction(player, ref, action, arg);
            case SHIPYARD -> shipyardAction(player, ref, action, arg);
            case ENGINEERING -> engineeringAction(player, ref, action);
            case CREW -> crewAction(player, action, arg);
            default -> null;
        };
        if (result != null && !result.getString().isEmpty()) player.displayClientMessage(result, true);
        if (kind.equals(CREW) && action.equals("open")) {
            send(player, kind, ref, true);
            return;
        }
        if (!(kind.equals(NAV) && action.equals("launch"))) send(player, kind, ref, false); // refresh the open screen
    }

    @Nullable
    private static Component navAction(ServerPlayer player, CompoundTag ref, String action, String arg) {
        if (!action.equals("launch")) return null;
        Destination dest = Destination.decode(arg);
        if (dest == null) return null;
        SkylarkEntity s = shuttle(player, ref);
        if (s != null) {
            if (!s.hasPassenger(player)) return Component.translatable("cockpit.starhaven.sit_first").withStyle(ChatFormatting.RED);
            if (s.pilot() != player) return Component.translatable("cockpit.starhaven.pilot_only").withStyle(ChatFormatting.RED);
            // Stage 7K: every launch starts with the countdown (cancellable with the ship key until ignition)
            Component problem = s.beginLaunch(dest);
            if (problem != null) return problem.copy().withStyle(ChatFormatting.RED);
            player.closeContainer();
            return null;
        }
        VesselRecord v = vessel(player, ref);
        if (v == null || com.starhaven.odyssey.Odysseys.is(v)) return null;
        Component problem = Vessels.launchProblem(player.server, v, dest, player);
        if (problem != null) return problem.copy().withStyle(ChatFormatting.RED);
        Vessels.launch(player.server, v, dest, player);
        return null;
    }

    @Nullable
    private static Component dockAction(ServerPlayer player, CompoundTag ref, String action, String arg) {
        BlockPos pos = near(player, ref);
        if (pos == null || !(player.level().getBlockEntity(pos) instanceof DockingPortBlockEntity port)) return null;
        ServerLevel level = player.serverLevel();
        Dock d = port.ensureRegistered(null);
        SpaceData data = SpaceData.get(player.server);
        if ((action.equals("rename") || action.equals("rename_station") || action.equals("access")) && !d.manageable(player)) {
            return Component.translatable("dock.starhaven.owner_only", d.ownerName).withStyle(ChatFormatting.GOLD);
        }
        if (d.vessel >= 0 && (action.equals("access") || action.equals("service") || action.equals("unload"))) {
            Component c = com.starhaven.odyssey.BayService.action(player, d, level, pos, action);
            if (c != null) return c;
        }
        switch (action) {
            case "access" -> {
                if (d.owner == null) {   // an ownerless (pre-Stage 5) pad: the first to set access becomes its owner
                    d.owner = player.getUUID();
                    d.ownerName = player.getGameProfile().getName();
                }
                d.access = Dock.Access.values()[(d.access.ordinal() + 1) % Dock.Access.values().length];
                data.touch();
                return Component.translatable("dock.starhaven.access_set", Component.translatable("dock.starhaven.access." + d.access.name().toLowerCase()))
                    .withStyle(ChatFormatting.GREEN);
            }
            case "rename" -> {
                if (arg.isBlank()) return null;
                d.name = arg.trim().substring(0, Math.min(32, arg.trim().length()));
                data.touch();
                return Component.translatable("message.starhaven.dock_renamed", d.name).withStyle(ChatFormatting.GREEN);
            }
            case "establish" -> {
                // Stage 7K: you stand at this pad: it becomes a destination of your landing-pad trips (and you may name it)
                if (!d.allows(player)) return Component.translatable("dock.starhaven.taxi_private", d.ownerName).withStyle(ChatFormatting.GOLD);
                Component why = Docks.establishProblem(level, d);
                if (why != null) return why.copy().withStyle(ChatFormatting.GOLD);
                String name = arg.trim();
                if (!name.isEmpty() && d.manageable(player)) d.name = name.substring(0, Math.min(32, name.length()));
                if (d.owner == null) {   // an ownerless (pre-Stage 5) pad: whoever establishes it first looks after it
                    d.owner = player.getUUID();
                    d.ownerName = player.getGameProfile().getName();
                }
                d.established.add(player.getUUID());
                data.touch();
                com.starhaven.guide.Hints.show(player, "pad_trips");
                com.starhaven.advancement.Milestones.award(player, "pad_established");
                return Component.translatable("trip.starhaven.established", d.name).withStyle(ChatFormatting.GREEN);
            }
            case "rename_station" -> {
                Station st = d.station >= 0 ? data.station(d.station) : null;
                if (st == null || arg.isBlank()) return null;
                data.renameStation(st, arg.trim().substring(0, Math.min(32, arg.trim().length())));
                return Component.translatable("message.starhaven.station_renamed", st.name).withStyle(ChatFormatting.GREEN);
            }
            case "taxi" -> {
                if (!d.allows(player)) return Component.translatable("dock.starhaven.taxi_private", d.ownerName).withStyle(ChatFormatting.GOLD);
                SkylarkEntity near = Docks.shuttleNear(level, d, 32);
                if (near == null) return Component.translatable("dock.starhaven.no_ship").withStyle(ChatFormatting.GOLD);
                if (!Docks.padClear(level, d, near.shipClass(), near)) {
                    return Component.translatable("dock.starhaven.taxi_blocked", near.shipClass().displayName()).withStyle(ChatFormatting.GOLD);
                }
                Component why = near.taxiTo(d);
                if (why != null) return why.copy().withStyle(ChatFormatting.GOLD);
                player.closeContainer();
                return Component.translatable("dock.starhaven.taxi_started", near.getDisplayName()).withStyle(ChatFormatting.AQUA);
            }
            case "refuel", "unload" -> {
                Object ship = Docks.vesselAt(level, d);
                if (ship == null) ship = Docks.shuttleAt(level, d);
                if (ship == null && Docks.shuttleNear(level, d, 32) != null) {
                    return Component.translatable("dock.starhaven.ship_beside").withStyle(ChatFormatting.GOLD);
                }
                if (ship == null) return Component.translatable("dock.starhaven.no_ship").withStyle(ChatFormatting.GOLD);
                List<FuelTankBlockEntity> tanks = Docks.tanks(level, pos);
                int fuel = Shipyard.fuelOf(ship), cap = Shipyard.statsOf(ship).fuelCapacity();
                if (action.equals("refuel")) {
                    int got = Docks.drain(tanks, cap - fuel);
                    if (got == 0) return Component.translatable(tanks.isEmpty() ? "dock.starhaven.no_tanks" : "dock.starhaven.tanks_empty").withStyle(ChatFormatting.GOLD);
                    setFuel(player, ship, fuel + got);
                    ModSounds.play(level, pos, ModSounds.REFUEL, 1f, 1f);
                    return Component.translatable("dock.starhaven.refuelled", got, fuel + got, cap).withStyle(ChatFormatting.GREEN);
                } else {
                    int moved = 0;
                    for (FuelTankBlockEntity tank : tanks) moved += tank.add(fuel - moved);
                    if (moved == 0) return Component.translatable("dock.starhaven.tanks_full").withStyle(ChatFormatting.GOLD);
                    setFuel(player, ship, fuel - moved);
                    ModSounds.play(level, pos, ModSounds.REFUEL, 1f, 0.8f);
                    return Component.translatable("dock.starhaven.unloaded", moved).withStyle(ChatFormatting.GREEN);
                }
            }
            default -> {
                return null;
            }
        }
    }

    private static void setFuel(ServerPlayer player, Object ship, int value) {
        if (ship instanceof SkylarkEntity s) s.setFuel(value);
        else if (ship instanceof VesselRecord v) {
            v.fuel = Math.max(0, Math.min(v.stats().fuelCapacity(), value));
            SpaceData.get(player.server).touch();
        }
    }

    @Nullable
    private static Component shipyardAction(ServerPlayer player, CompoundTag ref, String action, String arg) {
        BlockPos pos = near(player, ref);
        if (pos == null) return null;
        ServerLevel level = player.serverLevel();
        if (action.equals("build")) {
            String[] a = arg.split("\\|", 2);
            return Shipyard.build(player, level, pos, ShipClass.byId(a[0]), a.length > 1 ? a[1] : "");
        }
        Object ship = Shipyard.dockedShip(level, pos);
        if (ship == null) return Component.translatable("dock.starhaven.no_ship").withStyle(ChatFormatting.GOLD);
        return switch (action) {
            case "install" -> {
                for (Upgrade u : Upgrade.values()) if (u.id().equals(arg)) yield Shipyard.install(player, ship, u);
                yield null;
            }
            case "remove" -> {
                try {
                    yield Shipyard.remove(player, ship, Integer.parseInt(arg));
                } catch (NumberFormatException e) {
                    yield null;
                }
            }
            case "overhaul" -> Shipyard.overhaul(player, ship);
            default -> null;
        };
    }

    @Nullable
    private static Component engineeringAction(ServerPlayer player, CompoundTag ref, String action) {
        VesselRecord v = vessel(player, ref);
        if (v == null) return null;
        return switch (action) {
            case "generator" -> {
                Component c = Vessels.burnFuelForPower(v);
                SpaceData.get(player.server).touch();
                yield c;
            }
            case "water" -> Vessels.loadWater(player, v);
            case "repair" -> {
                for (ItemStack s : player.getInventory().items) {
                    if (s.is(ModItems.REPAIR_KIT)) {
                        Vessels.repairWithKit(player, v, s);
                        yield null;
                    }
                }
                yield Component.translatable("shipyard.starhaven.need_kit").withStyle(ChatFormatting.GOLD);
            }
            default -> null;
        };
    }
}
