package com.starhaven.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModSounds;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Odyssey flagship's systems (Stage 6, workstream O-sys): creation and parking, boarding and roles, journeys with
 * a departure check, life support and the reactor, hangar bays, berths and the protections of its interior cell.
 * <p>
 * Everything runs from the ship's single {@link VesselRecord} (the authority); the shell outside and the interior
 * cell only show and use it. Nothing here makes fuel, power or air: the reactor turns fuel into energy at a stated
 * rate, the electrolyser water and energy into air, and the taps and bay ports only move what is there.
 */
public final class Odysseys {

    /** Exterior hull size (blocks) used for parking clearance and culling. */
    public static final int HULL_WIDTH = 30, HULL_LENGTH = 110, HULL_HEIGHT = 24;
    /** Ships park this high in an orbit (well inside the spacewalk band of {@code SpaceData.STATION_Y}). */
    public static final int PARK_Y = 140;
    /** Departure burn and arrival glide, in ticks. */
    public static final int DEPART_TICKS = 100, ARRIVE_TICKS = 140;
    /** The arrival glide starts this far behind the parking point (inside the arrival's held chunks). */
    public static final double ARRIVE_GLIDE = 24;
    /** Life support: base load and per person (energy per second) while anyone is aboard; one O₂ per person a second. */
    public static final int LIFE_SUPPORT_BASE = 60, LIFE_SUPPORT_PER_PERSON = 20;
    /** The electrolyser: energy per O₂ and O₂ a second (while it keeps a reserve of power for the fans). */
    public static final int ELECTROLYSIS_ENERGY = 40, ELECTROLYSIS_RATE = 20;
    /** The reactor: fuel a second at full burn and energy per unit of fuel (the Wayfarer's generator ratio). */
    public static final int REACTOR_FUEL_PER_SECOND = 2, ENERGY_PER_FUEL = 200;
    /** Bay service: what a bay port moves from the ship's reserves into a docked craft each second, when switched on. */
    public static final int BAY_FUEL_PER_SECOND = 10, BAY_OXYGEN_PER_SECOND = 60;
    /** Medical station: energy per health point healed. */
    public static final int MEDICAL_ENERGY_PER_HP = 250;
    /** Energy the yard's reactor cores leave in the battery at commissioning (a quarter; the Wayfarer starts full). */
    public static final double COMMISSION_CHARGE = 0.25;

    private Odysseys() {}

    // ------------------------------------------------------------------ lookup

    public static boolean is(@Nullable VesselRecord v) {
        return v != null && v.shipClass == ShipClass.ODYSSEY;
    }

    /** The Odyssey whose interior cell holds {@code pos} (interiors dimension only), or null. */
    @Nullable
    public static VesselRecord at(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel s) || !Planets.isInterior(level)) return null;
        VesselRecord v = SpaceData.get(s.getServer()).vesselByCell(VesselRecord.cellOf(pos));
        return is(v) ? v : null;
    }

    @Nullable
    public static VesselRecord of(ServerPlayer player) {
        VesselRecord v = Vessels.of(player);
        return is(v) ? v : null;
    }

    public static List<VesselRecord> all(MinecraftServer server) {
        List<VesselRecord> out = new ArrayList<>();
        for (VesselRecord v : SpaceData.get(server).vessels()) if (is(v)) out.add(v);
        return out;
    }

    /** Is {@code pos} inside the cell's interior box (where anchors are)? */
    public static BlockPos local(VesselRecord v, BlockPos pos) {
        return pos.subtract(v.cellOrigin());
    }

    public static BlockPos world(VesselRecord v, OdysseyLayout.Anchor a) {
        return v.cellOrigin().offset(a.x(), a.y(), a.z());
    }

    // ------------------------------------------------------------------ roles

    /** Someone's standing aboard: their role, or GUEST for a visitor. */
    public static Role role(VesselRecord v, UUID player) {
        Role r = v.role(player);
        return r == null ? Role.GUEST : r;
    }

    public static boolean mayBoard(VesselRecord v, UUID player) {
        return v.role(player) != null || v.publicBoarding;
    }

    /** Who may land a shuttle in this ship's bays (and see them in navigation): anyone who may board. */
    public static boolean mayUseBays(MinecraftServer server, int vesselId, UUID player) {
        VesselRecord v = SpaceData.get(server).vessel(vesselId);
        return v != null && mayBoard(v, player);
    }

    /**
     * Changes {@code target}'s role (null removes it). The owner's role never changes; captains manage everyone below
     * captain; only the owner names captains. Returns the message to show.
     */
    public static Component setRole(MinecraftServer server, VesselRecord v, ServerPlayer actor, UUID target, @Nullable Role role, String name) {
        Role mine = role(v, actor.getUUID());
        if (!mine.canManage() && !actor.hasPermissions(2)) return Component.translatable("odyssey.starhaven.captain_only").withStyle(ChatFormatting.GOLD);
        if (target.equals(v.owner)) return Component.translatable("odyssey.starhaven.owner_fixed").withStyle(ChatFormatting.GOLD);
        Role current = v.roles.get(target);
        boolean ownerActs = actor.getUUID().equals(v.owner) || actor.hasPermissions(2);
        if (!ownerActs && ((current != null && current.ordinal() >= Role.CAPTAIN.ordinal()) || (role != null && role.ordinal() >= Role.CAPTAIN.ordinal()))) {
            return Component.translatable("odyssey.starhaven.owner_only").withStyle(ChatFormatting.GOLD);
        }
        if (role == Role.OWNER) return Component.translatable("odyssey.starhaven.owner_fixed").withStyle(ChatFormatting.GOLD);
        if (role == null) {
            v.roles.remove(target);
            releaseBerth(v, target);
        } else {
            v.roles.put(target, role);
        }
        if (name != null && !name.isEmpty()) v.names.put(target, name);
        SpaceData.get(server).touch();
        ServerPlayer t = server.getPlayerList().getPlayer(target);
        String shown = v.names.getOrDefault(target, name == null ? "?" : name);
        if (t != null && t != actor) {
            t.displayClientMessage((role == null ? Component.translatable("odyssey.starhaven.role_removed_you", v.name)
                : Component.translatable("odyssey.starhaven.role_given_you", role.displayName(), v.name)).withStyle(ChatFormatting.AQUA), false);
        }
        return (role == null ? Component.translatable("odyssey.starhaven.role_removed", shown)
            : Component.translatable("odyssey.starhaven.role_set", shown, role.displayName())).withStyle(ChatFormatting.GREEN);
    }

    /** One click: everyone in the actor's crew (Stage 5 crews) who has no higher role becomes crew of this ship. */
    public static Component grantCrew(MinecraftServer server, VesselRecord v, ServerPlayer actor) {
        if (!role(v, actor.getUUID()).canManage()) return Component.translatable("odyssey.starhaven.captain_only").withStyle(ChatFormatting.GOLD);
        var crews = com.starhaven.crew.Crews.get(server);
        var crew = crews.crewOf(actor.getUUID());
        if (crew == null) return Component.translatable("odyssey.starhaven.no_crew").withStyle(ChatFormatting.GOLD);
        int n = 0;
        for (UUID m : crew.members) {
            if (m.equals(v.owner)) continue;
            Role r = v.roles.get(m);
            if (r != null && r.ordinal() >= Role.CREW.ordinal()) continue;
            v.roles.put(m, Role.CREW);
            v.names.put(m, crew.names.getOrDefault(m, "?"));
            n++;
        }
        SpaceData.get(server).touch();
        return Component.translatable("odyssey.starhaven.crew_granted", n, crew.name).withStyle(ChatFormatting.GREEN);
    }

    // ------------------------------------------------------------------ creation and parking

    /** The drawn hull, in blocks from the bottom centre (tools/art/generate_odyssey_exterior.py): bow, engines, beam to the docking ports, roof. */
    public static final double DRAWN_FORE = 60, DRAWN_AFT = 74.5, DRAWN_BEAM = 37, DRAWN_TOP = 24;

    /**
     * The box around the hull as it is drawn (main body, sponsons and docking ports; not the radiator wings or the
     * antenna), turned to {@code yaw}. This is what a player clicks to go aboard: the parking box ({@link #hullBox}) is
     * far smaller than the model.
     */
    public static AABB drawnHullBox(Vec3 at, float yaw) {
        double r = yaw * Mth.DEG_TO_RAD, fx = -Math.sin(r), fz = Math.cos(r);   // the nose
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (double f : new double[] {DRAWN_FORE, -DRAWN_AFT}) {
            for (double b : new double[] {DRAWN_BEAM, -DRAWN_BEAM}) {
                double x = fx * f + fz * b, z = fz * f - fx * b;
                minX = Math.min(minX, x); maxX = Math.max(maxX, x); minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z);
            }
        }
        return new AABB(at.x + minX, at.y, at.z + minZ, at.x + maxX, at.y + DRAWN_TOP, at.z + maxZ);
    }

    /**
     * Where the airlock lets you out: two blocks off the forward docking port (model X 36..37, Y 10..13, 26..30 blocks
     * forward), facing the port, so you float beside the hull and can click it to come back in.
     */
    public static Vec3 airlockPoint(VesselRecord v) {
        return v.ground.add(new Vec3(DRAWN_BEAM + 2, 10, 28).yRot(-v.yaw * Mth.DEG_TO_RAD));
    }

    /** The hull's box when parked at {@code at} (bottom centre) with its nose along {@code yaw}. */
    public static AABB hullBox(Vec3 at, float yaw) {
        boolean alongX = Direction.fromYRot(yaw).getAxis() == Direction.Axis.X;
        double hx = (alongX ? HULL_LENGTH : HULL_WIDTH) / 2.0, hz = (alongX ? HULL_WIDTH : HULL_LENGTH) / 2.0;
        return new AABB(at.x - hx, at.y, at.z - hz, at.x + hx, at.y + HULL_HEIGHT, at.z + hz);
    }

    /**
     * Whether the ship fits at {@code at}: no blocks (stations, player builds) within 8 blocks of the hull, no other
     * parked Odyssey overlapping, inside the orbit's spacewalk band. Loads (generates) the chunks it checks.
     */
    public static boolean clear(ServerLevel level, Vec3 at, float yaw, @Nullable VesselRecord self) {
        if (at.y < SpaceData.STATION_Y - 100 || at.y + HULL_HEIGHT > SpaceData.STATION_Y + 140) return false;
        AABB box = hullBox(at, yaw).inflate(8);
        for (int cx = Mth.floor(box.minX) >> 4; cx <= Mth.floor(box.maxX) >> 4; cx++) {
            for (int cz = Mth.floor(box.minZ) >> 4; cz <= Mth.floor(box.maxZ) >> 4; cz++) level.getChunk(cx, cz);
        }
        if (!level.noCollision(box)) return false;
        for (VesselRecord o : all(level.getServer())) {
            if (o == self || !o.dimension.equals(level.dimension()) || o.state == VesselRecord.State.TRANSIT || o.state == VesselRecord.State.LAUNCHING) continue;
            if (hullBox(o.ground, o.yaw).inflate(8).intersects(box)) return false;
        }
        return true;
    }

    /** A free parking point at or near {@code preferred} (spiralling outwards 160 blocks a step), or null. */
    @Nullable
    public static Vec3 findParking(ServerLevel level, Vec3 preferred, float yaw, @Nullable VesselRecord self) {
        if (clear(level, preferred, yaw, self)) return preferred;
        int[][] dirs = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
        for (int ring = 1; ring <= 6; ring++) {
            for (int[] d : dirs) {
                Vec3 p = preferred.add(d[0] * 160.0 * ring, 0, d[1] * 160.0 * ring);
                if (clear(level, p, yaw, self)) return p;
            }
        }
        return null;
    }

    /** Where this ship parks in an orbit it travels to: its own lane, away from the station slots (z = 0). */
    public static Vec3 arrivalPoint(VesselRecord v) {
        return new Vec3(1024 + v.id * 320.5, PARK_Y, 6144.5);
    }

    /** Commissions a new Odyssey at a free point in an orbit (the Flagship Yard's last step). */
    public static VesselRecord create(MinecraftServer server, ServerLevel orbit, Vec3 at, float yaw, String name, UUID owner, String ownerName) {
        SpaceData data = SpaceData.get(server);
        VesselRecord v = data.createVessel(name, ShipClass.ODYSSEY);
        v.owner = owner;
        v.names.put(owner, ownerName);
        v.dimension = orbit.dimension();
        v.ground = at;
        v.yaw = yaw;
        v.state = VesselRecord.State.LANDED;
        v.energy = (int) (v.stats().energyCapacity() * COMMISSION_CHARGE);
        spawnShell(orbit, v);
        ServerLevel interiors = server.getLevel(Planets.INTERIORS_KEY);
        if (interiors != null) OdysseyInterior.ensure(interiors, v);
        data.touch();
        Starhaven.LOG.info("[odyssey] '{}' commissioned in {} at {} for {} (cell {})", name, orbit.dimension().location(), BlockPos.containing(at), ownerName, v.cell);
        return v;
    }

    static void spawnShell(ServerLevel level, VesselRecord v) {
        level.getChunk(BlockPos.containing(v.ground));
        OdysseyEntity shell = OdysseyEntities.ODYSSEY.create(level);
        if (shell == null) return;
        shell.bind(v);
        // added at the parking point (a loaded, held chunk); its own tick then draws the glide in
        shell.moveTo(v.ground.x, v.ground.y, v.ground.z, v.yaw, 0);
        v.shell = shell.getUUID();
        level.addFreshEntity(shell);
    }

    /**
     * Stage 6I: moves a parked Odyssey to another free point of the same orbit (a hub's mooring): the record changes,
     * the shell is replaced at the new point. Nothing else moves (the interior, its people and shuttles stay put).
     */
    public static void relocate(ServerLevel level, VesselRecord v, Vec3 at, float yaw) {
        removeShell(level.getServer(), v);
        v.ground = at;
        v.yaw = yaw;
        Travel.holdArrival(level, at);
        spawnShell(level, v);
        SpaceData.get(level.getServer()).touch();
        level.playSound(null, at.x, at.y, at.z, ModSounds.DOCKING_CLAMP, SoundSource.NEUTRAL, 4f, 0.6f);
    }

    static void removeShell(MinecraftServer server, VesselRecord v) {
        if (v.shell == null) return;
        ServerLevel level = server.getLevel(v.dimension);
        Entity old = level == null ? null : level.getEntity(v.shell);
        if (old != null) old.discard();
        v.shell = null;   // any copy still on disk removes itself when it loads
    }

    /** Where the shell is drawn now: parked, accelerating away (departure) or gliding in from behind (arrival). */
    public static Vec3 shellPosition(VesselRecord v) {
        Vec3 nose = Vec3.directionFromRotation(0, v.yaw);
        return switch (v.state) {
            case LANDED, TRANSIT -> v.ground;
            case LAUNCHING -> v.ground.add(nose.scale(0.006 * v.stateTicks * v.stateTicks));
            case ARRIVING -> {
                float p = Math.min(1f, v.stateTicks / (float) ARRIVE_TICKS);
                double eased = 1 - Math.pow(1 - p, 2.4);
                yield v.ground.subtract(nose.scale(ARRIVE_GLIDE * (1 - eased)));
            }
        };
    }

    // ------------------------------------------------------------------ boarding

    /** Through the airlock from a spacewalk (or the yard): into the boarding hall, if this person may come aboard. */
    public static void board(ServerPlayer player, VesselRecord v) {
        if (!mayBoard(v, player.getUUID())) {
            player.displayClientMessage(Component.translatable("odyssey.starhaven.not_invited", v.name).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        ServerLevel interiors = player.server.getLevel(Planets.INTERIORS_KEY);
        if (interiors == null) return;
        OdysseyInterior.ensure(interiors, v);
        if (!v.interiorBuilt) {
            player.displayClientMessage(Component.translatable("odyssey.starhaven.fitting_out").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        v.names.put(player.getUUID(), player.getGameProfile().getName());
        Vec3 at = v.boardingPoint();
        float facing = OdysseyLayout.BOARDING.facing().toYRot();
        player.teleportTo(interiors, at.x, at.y, at.z, facing, 0);
        interiors.playSound(null, BlockPos.containing(at), ModSounds.HATCH, SoundSource.BLOCKS, 1, 1);
        Hints.show(player, "odyssey_aboard");
        if (v.oxygen <= 0) Hints.show(player, "odyssey_life_support");
        player.displayClientMessage(Component.translatable("odyssey.starhaven.boarded", v.name, role(v, player.getUUID()).displayName())
            .withStyle(ChatFormatting.AQUA), true);
        SpaceData.get(player.server).touch();
    }

    public static List<ServerPlayer> aboard(MinecraftServer server, VesselRecord v) {
        return Vessels.aboard(server, v);
    }

    // ------------------------------------------------------------------ journeys

    /** One destination on the bridge: an orbit, what it costs this ship, and the fuel depots there. */
    public record Route(Planet planet, int fuel, int ticks, long km, int depotFuel, int depots, @Nullable Component problem) {}

    /** The orbits this ship can be ordered to (it never lands), cheapest problems first explained. */
    public static List<Route> routes(MinecraftServer server, VesselRecord v, @Nullable ServerPlayer pilot) {
        List<Route> out = new ArrayList<>();
        Travel.Ship ship = Vessels.travelInfo(v, pilot);
        SpaceData data = SpaceData.get(server);
        for (Planet p : Planets.ALL) {
            if (!p.orbit() || p.equals(v.planet())) continue;
            if (!com.starhaven.deepspace.DeepSpacePlaces.visibleTo(pilot, p)) continue;   // Stage 6H: deep space, once discovered
            int cost = Travel.fuelCost(ship.stats(), v.planet(), p);
            Component problem = Travel.routeProblem(ship, p, Travel.Kind.SURFACE, cost);
            if (problem == null) problem = Travel.shipProblem(ship, cost);
            int depot = 0, depots = 0;
            for (Dock d : data.docks()) {
                if (d.vessel < 0 && d.dimension.equals(p.dimension()) && d.fuelSeen > 0) {
                    depot += d.fuelSeen;
                    depots++;
                }
            }
            out.add(new Route(p, cost, Travel.ticks(v.planet(), p, ship.stats()), Planets.distanceKm(v.planet(), p), depot, depots, problem));
        }
        return out;
    }

    /** What the bridge shows before a departure (the departure policy): who is where and whether the reserves suffice. */
    public record Check(Route route, List<String> aboard, List<String> crewAway, List<String> shuttlesAway, List<String> docked,
                        boolean fuelOk, boolean energyOk, boolean oxygenOk, int energyNeeded, int oxygenNeeded, boolean needsConfirm,
                        @Nullable Component problem) {}

    public static Check check(MinecraftServer server, VesselRecord v, Planet to, @Nullable ServerPlayer pilot) {
        Route route = routes(server, v, pilot).stream().filter(r -> r.planet().equals(to)).findFirst().orElse(null);
        if (route == null) route = new Route(to, 0, 0, 0, 0, 0, Component.translatable("nav.starhaven.unavailable"));
        List<ServerPlayer> here = aboard(server, v);
        List<String> aboard = new ArrayList<>();
        for (ServerPlayer p : here) aboard.add(p.getGameProfile().getName());
        // everyone with a role who is not aboard (crew and up, and invited guests): where they are right now
        List<String> away = new ArrayList<>();
        Map<UUID, String> people = new LinkedHashMap<>();
        if (v.owner != null) people.put(v.owner, v.names.getOrDefault(v.owner, "?"));
        v.roles.forEach((u, r) -> people.put(u, v.names.getOrDefault(u, "?")));
        for (Map.Entry<UUID, String> e : people.entrySet()) {
            if (here.stream().anyMatch(p -> p.getUUID().equals(e.getKey()))) continue;
            ServerPlayer online = server.getPlayerList().getPlayer(e.getKey());
            String where = online == null ? "offline" : online.level().dimension().location().getPath();
            away.add(e.getValue() + "|" + where);
        }
        List<String> shuttles = new ArrayList<>();
        v.away.forEach((u, a) -> shuttles.add(a.name() + "|" + a.where()));
        List<String> docked = new ArrayList<>();
        ServerLevel interiors = server.getLevel(Planets.INTERIORS_KEY);
        if (interiors != null) {
            for (Dock d : bays(server, v)) {
                SkylarkEntity s = interiors.isLoaded(d.pos) ? Docks.shuttleAt(interiors, d) : null;
                if (s != null) docked.add(d.bay + "|" + s.getDisplayName().getString());
            }
        }
        int seconds = (route.ticks() + DEPART_TICKS + ARRIVE_TICKS) / 20;
        int people0 = Math.max(1, here.size());
        // Stage 6D: plus the drive's charge (fusion containment, fold charge), taken from the battery at departure
        int energyNeeded = seconds * (LIFE_SUPPORT_BASE + LIFE_SUPPORT_PER_PERSON * people0)
            + com.starhaven.propulsion.Propulsion.batteryEnergy(v.stats(), v.planet(), to);
        int oxygenNeeded = seconds * people0;
        boolean fuelOk = v.fuel >= route.fuel();
        int reactorReserve = v.reactorOn ? Math.max(0, v.fuel - route.fuel()) * ENERGY_PER_FUEL : 0;
        boolean energyOk = v.energy + reactorReserve >= energyNeeded;
        boolean oxygenOk = v.oxygen + Math.min(v.water * com.starhaven.config.StarhavenConfig.WATER_TO_OXYGEN.get(), v.energy / ELECTROLYSIS_ENERGY) >= oxygenNeeded;
        Component problem = route.problem();
        if (problem == null && v.state != VesselRecord.State.LANDED) problem = Component.translatable("cockpit.starhaven.in_flight");
        if (problem == null) problem = bayOperation(server, v);
        if (problem == null && !energyOk) problem = Component.translatable("odyssey.starhaven.short_energy", energyNeeded);
        if (problem == null && !oxygenOk) problem = Component.translatable("odyssey.starhaven.short_oxygen", oxygenNeeded);
        boolean confirm = !away.isEmpty() || !shuttles.isEmpty();
        return new Check(route, aboard, away, shuttles, docked, fuelOk, energyOk, oxygenOk, energyNeeded, oxygenNeeded, confirm, problem);
    }

    /** A shuttle is lifting off, descending or flying in the hangar: no journey until it has settled. */
    @Nullable
    public static Component bayOperation(MinecraftServer server, VesselRecord v) {
        ServerLevel interiors = server.getLevel(Planets.INTERIORS_KEY);
        if (interiors == null) return null;
        BlockPos o = v.cellOrigin();
        AABB cell = new AABB(o.getX(), o.getY() - 8, o.getZ() - 8, o.getX() + 128, o.getY() + 160, o.getZ() + OdysseyLayout.L + 8);
        for (SkylarkEntity s : interiors.getEntitiesOfClass(SkylarkEntity.class, cell)) {
            if (s.state() != SkylarkEntity.State.LANDED) return Component.translatable("odyssey.starhaven.bay_busy", s.getDisplayName());
        }
        return null;
    }

    /**
     * Starts a journey from the bridge (owner, captain or pilot). Absent crew and shuttles still away need an explicit
     * confirmation; nobody is ever moved (people stay where they are). Fuel is charged once, here.
     */
    @Nullable
    public static Component launch(MinecraftServer server, VesselRecord v, Planet to, ServerPlayer pilot, boolean confirmed) {
        if (!role(v, pilot.getUUID()).canFly()) return Component.translatable("odyssey.starhaven.pilots_only").withStyle(ChatFormatting.GOLD);
        if (of(pilot) != v) return Component.translatable("odyssey.starhaven.from_bridge").withStyle(ChatFormatting.GOLD);
        Check c = check(server, v, to, pilot);
        if (c.problem() != null) return c.problem().copy().withStyle(ChatFormatting.RED);
        if (c.needsConfirm() && !confirmed) return Component.translatable("odyssey.starhaven.confirm_needed").withStyle(ChatFormatting.GOLD);
        v.fuel -= c.route().fuel();
        int charge = com.starhaven.propulsion.Propulsion.batteryEnergy(v.stats(), v.planet(), to);   // Stage 6D: drive charge
        v.energy = Math.max(0, v.energy - charge);
        com.starhaven.propulsion.PropulsionEvents.departed(aboard(server, v), v.stats(), v.planet(), to, charge);
        v.condition = Math.max(0, v.condition - v.stats().wear(v.planet()));
        v.destination = Destination.surface(to);
        v.state = VesselRecord.State.LAUNCHING;
        v.stateTicks = 0;
        v.journey++;
        v.participants.clear();
        List<ServerPlayer> crew = aboard(server, v);
        for (ServerPlayer p : crew) {
            v.participants.add(p.getUUID());
            v.names.put(p.getUUID(), p.getGameProfile().getName());
            p.playNotifySound(ModSounds.LAUNCH_IGNITION, SoundSource.NEUTRAL, 1f, 0.7f);
            p.displayClientMessage(Component.translatable("odyssey.starhaven.departing", v.name, to.displayName(), Travel.duration(c.route().ticks()))
                .withStyle(ChatFormatting.AQUA), false);
            Hints.show(p, "odyssey_journey");
        }
        // people of the ship who are elsewhere are told (never moved)
        for (UUID u : people(v)) {
            if (v.participants.contains(u)) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null) p.displayClientMessage(Component.translatable("odyssey.starhaven.left_without_you", v.name, to.displayName())
                .withStyle(ChatFormatting.GOLD), false);
        }
        ServerLevel level = server.getLevel(v.dimension);
        if (level != null) level.playSound(null, v.ground.x, v.ground.y, v.ground.z, ModSounds.LAUNCH_IGNITION, SoundSource.NEUTRAL, 6f, 0.6f);
        SpaceData.get(server).touch();
        Starhaven.LOG.info("[odyssey] '{}' journey {} departing {} -> {} ({} fuel charged, {} left, {} aboard, confirmed={})", v.name, v.journey,
            v.planet().id(), to.id(), c.route().fuel(), v.fuel, crew.size(), confirmed);
        return null;
    }

    /** Owner and everyone with a role. */
    public static List<UUID> people(VesselRecord v) {
        List<UUID> out = new ArrayList<>();
        if (v.owner != null) out.add(v.owner);
        for (UUID u : v.roles.keySet()) if (!out.contains(u)) out.add(u);
        return out;
    }

    /** Ticks left in the current crossing (for the transit display), or 0. */
    public static int remaining(VesselRecord v) {
        return v.state == VesselRecord.State.TRANSIT ? Math.max(0, v.transitTicks - v.stateTicks) + ARRIVE_TICKS : 0;
    }

    /** Called from {@link Vessels#tick} for Odysseys every server tick. */
    public static void tick(MinecraftServer server, SpaceData data, VesselRecord v) {
        boolean second = server.getTickCount() % 20 == 0;
        List<ServerPlayer> crew = second || v.state != VesselRecord.State.LANDED ? aboard(server, v) : List.of();
        // a journey only advances while someone aboard is online (no offline travel); the burns always finish
        if (v.state != VesselRecord.State.LANDED && (v.state != VesselRecord.State.TRANSIT || !crew.isEmpty())) v.stateTicks++;
        switch (v.state) {
            case LANDED -> { }
            case LAUNCHING -> {
                if (v.stateTicks % 40 == 1) for (ServerPlayer p : crew) p.playNotifySound(ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 0.7f, 0.6f);
                if (v.stateTicks >= DEPART_TICKS) depart(server, data, v, crew);
            }
            case TRANSIT -> {
                if (v.stateTicks >= v.transitTicks) arrive(server, data, v, crew);
            }
            case ARRIVING -> {
                if (v.stateTicks % 40 == 1) for (ServerPlayer p : crew) p.playNotifySound(ModSounds.ENGINE_ROAR, SoundSource.NEUTRAL, 0.5f, 0.7f);
                if (v.stateTicks >= ARRIVE_TICKS) settle(server, data, v, crew);
            }
        }
        if (second && !crew.isEmpty()) {
            lifeSupport(v, crew.size(), crew);
            syncReactor(server, v);
            for (ServerPlayer p : crew) ModNetwork.sendVesselStatus(p, v, data);
        }
        if (server.getTickCount() % 200 == 0) data.touch();
    }

    /** End of the departure burn: the ship leaves this orbit (no shell anywhere while it crosses). */
    private static void depart(MinecraftServer server, SpaceData data, VesselRecord v, List<ServerPlayer> crew) {
        Planet from = v.planet();
        Planet to = v.destination == null ? from : v.destination.planetOrEarth();
        removeShell(server, v);
        v.dimension = to.dimension();
        v.transitTicks = Travel.ticks(from, to, v.stats());
        v.transitFrom = from.id();
        v.state = VesselRecord.State.TRANSIT;
        v.stateTicks = 0;
        for (ServerPlayer p : crew) ModNetwork.sendTransit(p, to, remaining(v));
        data.touch();
        Starhaven.LOG.info("[odyssey] '{}' in transit {} -> {} ({} s)", v.name, from.id(), to.id(), v.transitTicks / 20);
    }

    /** End of the crossing: find a free parking point in the destination orbit (never on a structure) and glide in. */
    private static void arrive(MinecraftServer server, SpaceData data, VesselRecord v, List<ServerPlayer> crew) {
        ServerLevel level = server.getLevel(v.dimension);
        if (level == null) level = server.getLevel(Planets.EARTH_ORBIT_KEY);
        if (level == null) return;
        v.dimension = level.dimension();
        Vec3 preferred = com.starhaven.deepspace.DeepSpaceContent.arrivalPoint(level, arrivalPoint(v));   // Stage 6H: near the sites
        // Stage 6I: a transportation hub in this orbit that the ship may use: moor beside its station instead
        var mooring = com.starhaven.infra.Hubs.mooringFor(server, v, level);
        if (mooring != null) {
            preferred = mooring.at();
            v.yaw = mooring.yaw();
            for (ServerPlayer p : crew) {
                p.displayClientMessage(Component.translatable("infra.starhaven.arrive_hub", mooring.hub().name).withStyle(ChatFormatting.AQUA), false);
                Hints.show(p, "hub_mooring");
            }
            Starhaven.LOG.info("[odyssey] '{}' moors at hub '{}' in {}", v.name, mooring.hub().name, level.dimension().location());
        }
        Vec3 at = findParking(level, preferred, v.yaw, v);
        if (at == null) at = preferred.add(0, 0, 2400);   // a crowded orbit: well beyond every slot (never on a structure: checked again below)
        if (!at.equals(preferred)) for (ServerPlayer p : crew) {
            p.displayClientMessage(Component.translatable("odyssey.starhaven.alternate_point").withStyle(ChatFormatting.GOLD), false);
        }
        v.ground = at;
        v.state = VesselRecord.State.ARRIVING;
        v.stateTicks = 0;
        Travel.holdArrival(level, at);
        spawnShell(level, v);
        data.touch();
    }

    private static void settle(MinecraftServer server, SpaceData data, VesselRecord v, List<ServerPlayer> crew) {
        v.state = VesselRecord.State.LANDED;
        v.stateTicks = 0;
        v.destination = null;
        for (ServerPlayer p : crew) {
            p.playNotifySound(ModSounds.DOCKING_CLAMP, SoundSource.NEUTRAL, 1f, 0.7f);
            p.displayClientMessage(Component.translatable("odyssey.starhaven.arrived", v.name, v.planet().displayName()).withStyle(ChatFormatting.GREEN), false);
            Milestones.award(p, "odyssey_first_voyage");
            Hints.show(p, "odyssey_bays");
            com.starhaven.discovery.Discoveries.unlock(p, "visited_" + v.planet().id());
        }
        long together = crew.stream().filter(p -> v.participants.contains(p.getUUID())).count();
        if (together >= 2) for (ServerPlayer p : crew) Milestones.award(p, "odyssey_expedition");
        data.touch();
        Starhaven.LOG.info("[odyssey] '{}' arrived in {} at {} (journey {}, {} aboard)", v.name, v.dimension.location(), BlockPos.containing(v.ground), v.journey, crew.size());
    }

    // ------------------------------------------------------------------ life support and reactor

    /**
     * Once a second while anyone is aboard: the reactor (if on) turns fuel into energy, the electrolyser water and
     * energy into air, the fans and lights use energy, and each person breathes one O₂. Returns nothing; every change
     * is a conversion with a stated rate (see the constants), so the totals can be checked.
     */
    public static void lifeSupport(VesselRecord v, int people, List<ServerPlayer> crew) {
        reactor(v);
        int before = v.energy;
        v.energy = Math.max(0, v.energy - (LIFE_SUPPORT_BASE + LIFE_SUPPORT_PER_PERSON * people));
        if (before > 0 && v.energy == 0) for (ServerPlayer p : crew) {
            p.displayClientMessage(Component.translatable("message.starhaven.vessel_no_power").withStyle(ChatFormatting.RED), false);
            p.playNotifySound(ModSounds.OXYGEN_CRITICAL, SoundSource.PLAYERS, 1f, 1f);
        }
        electrolyse(v);
        int air = v.oxygen;
        if (v.energy > 0) v.oxygen = Math.max(0, v.oxygen - people);
        if (air > 0 && v.oxygen == 0) for (ServerPlayer p : crew) {
            p.displayClientMessage(Component.translatable("message.starhaven.vessel_no_air").withStyle(ChatFormatting.RED), false);
            p.playNotifySound(ModSounds.OXYGEN_CRITICAL, SoundSource.PLAYERS, 1f, 1f);
        }
    }

    /**
     * Stage 7J: the reactor block's {@code lit} follows the vessel record (switched on with fuel left), so it glows and
     * animates only while it runs. Only touches a loaded interior chunk and only writes when the state differs (a
     * block update goes to clients when the reactor starts or stops, nothing otherwise).
     */
    public static void syncReactor(MinecraftServer server, VesselRecord v) {
        ServerLevel interiors = server.getLevel(Planets.INTERIORS_KEY);
        if (interiors == null || !v.interiorBuilt) return;
        BlockPos pos = world(v, OdysseyLayout.REACTOR);
        if (!interiors.isLoaded(pos)) return;
        BlockState s = interiors.getBlockState(pos);
        boolean running = v.reactorOn && v.fuel > 0;
        if (s.is(OdysseyBlocks.REACTOR) && s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) != running) {
            interiors.setBlock(pos, s.setValue(BlockStateProperties.LIT, running), Block.UPDATE_CLIENTS);
        }
    }

    /** Fuel burned into energy this second (0 when off, out of fuel, or the battery has no room for a full unit). */
    public static int reactor(VesselRecord v) {
        if (!v.reactorOn) return 0;
        int burn = Math.min(REACTOR_FUEL_PER_SECOND, Math.min(v.fuel, (v.stats().energyCapacity() - v.energy) / ENERGY_PER_FUEL));
        if (burn <= 0) return 0;
        v.fuel -= burn;
        v.energy += burn * ENERGY_PER_FUEL;
        return burn;
    }

    /** The electrolyser stops while the battery is below a tenth of its capacity: that power is kept for the fans. */
    public static int electrolysisReserve(VesselRecord v) {
        return Math.max(ELECTROLYSIS_ENERGY * 4, v.stats().energyCapacity() / 10);
    }

    /** The onboard electrolyser: water + energy into air (keeps a tenth of the battery for the fans). */
    public static int electrolyse(VesselRecord v) {
        int perWater = com.starhaven.config.StarhavenConfig.WATER_TO_OXYGEN.get(), made = 0;
        for (int i = 0; i < ELECTROLYSIS_RATE; i++) {
            if (v.oxygen >= v.oxygenCapacity() || v.energy < electrolysisReserve(v)) break;
            if (v.waterLeft <= 0) {
                if (v.water <= 0) break;
                v.water--;
                v.waterLeft = perWater;
            }
            v.waterLeft--;
            v.energy -= ELECTROLYSIS_ENERGY;
            v.oxygen++;
            made++;
        }
        return made;
    }

    /** Seconds the air lasts at this occupancy (people aboard, at least one). */
    public static long airSeconds(VesselRecord v, int people) {
        return v.oxygen / Math.max(1, people);
    }

    /** Seconds the battery lasts at this occupancy (without the reactor). */
    public static long powerSeconds(VesselRecord v, int people) {
        return v.energy / (LIFE_SUPPORT_BASE + LIFE_SUPPORT_PER_PERSON * (long) Math.max(1, people));
    }

    /** Fuel Canisters from the player's inventory (100 fuel each) into the ship's tanks, as far as they fit. */
    public static Component loadFuel(ServerPlayer player, VesselRecord v) {
        int loaded = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            var s = inv.items.get(i);
            while (s.is(com.starhaven.registry.ModItems.FUEL_CANISTER) && v.fuel + 100 <= v.stats().fuelCapacity()) {
                s.shrink(1);
                v.fuel += 100;
                loaded += 100;
            }
        }
        // Fuel Storage Tanks near the console the player stands at (a fuel store aboard, filled by a refinery or shuttles)
        for (var tank : Docks.tanks(player.level(), player.blockPosition())) {
            int room = v.stats().fuelCapacity() - v.fuel;
            if (room <= 0) break;
            int got = tank.take(room);
            v.fuel += got;
            loaded += got;
        }
        if (loaded == 0) return Component.translatable("odyssey.starhaven.no_fuel_to_load").withStyle(ChatFormatting.GOLD);
        SpaceData.get(player.server).touch();
        return Component.translatable("odyssey.starhaven.fuel_loaded", loaded, String.format("%,d", v.fuel), String.format("%,d", v.stats().fuelCapacity()))
            .withStyle(ChatFormatting.GREEN);
    }

    public static Component statusLine(VesselRecord v) {
        return Component.translatable("odyssey.starhaven.status", v.name, v.planet().displayName(),
            String.format("%,d", v.fuel), String.format("%,d", v.stats().fuelCapacity()),
            String.format("%,d", v.energy), String.format("%,d", v.stats().energyCapacity()),
            String.format("%,d", v.oxygen), String.format("%,d", v.oxygenCapacity())).withStyle(ChatFormatting.AQUA);
    }

    // ------------------------------------------------------------------ bays

    /** This ship's hangar bays (registered docks), in bay order. */
    public static List<Dock> bays(MinecraftServer server, VesselRecord v) {
        List<Dock> out = new ArrayList<>();
        for (Dock d : SpaceData.get(server).docks()) if (d.vessel == v.id) out.add(d);
        out.sort(java.util.Comparator.comparingInt(d -> d.bay));
        return out;
    }

    @Nullable
    public static OdysseyLayout.Bay bayLayout(int number) {
        for (OdysseyLayout.Bay b : OdysseyLayout.BAYS) if (b.number() == number) return b;
        return null;
    }

    /** "Odyssey Aurora · Bay 2" */
    public static Component bayName(VesselRecord v, Dock d) {
        return Component.translatable("odyssey.starhaven.bay_name", v.name, d.bay);
    }

    /**
     * Where a vessel-linked dock is for travel: its vessel's place while the vessel is parked there (null while it
     * travels, or if the vessel is gone). Ordinary docks: their own dimension's place.
     */
    @Nullable
    public static Planet placeOf(MinecraftServer server, Dock d) {
        if (d.vessel < 0) return Planets.of(d.dimension).orElse(null);
        VesselRecord v = SpaceData.get(server).vessel(d.vessel);
        return v != null && v.state == VesselRecord.State.LANDED ? v.planet() : null;
    }

    /** A shuttle lifted off from one of this ship's bays (a journey): track it as away until it docks again. */
    public static void shuttleLeft(SkylarkEntity ship, VesselRecord v, long gameTime) {
        v.away.put(ship.getUUID(), new VesselRecord.Away(ship.getDisplayName().getString(), "transit", gameTime));
        if (ship.level() instanceof ServerLevel s) SpaceData.get(s.getServer()).touch();
    }

    /** A shuttle came to rest somewhere: update its carrier's record (docked home, or seen at a new place). */
    public static void shuttleSettled(SkylarkEntity ship, ServerLevel level, int dockId) {
        SpaceData data = SpaceData.get(level.getServer());
        Dock d = dockId >= 0 ? data.dock(dockId) : null;
        for (VesselRecord v : all(level.getServer())) {
            if (d != null && d.vessel == v.id) {
                boolean wasAway = v.away.remove(ship.getUUID()) != null;
                for (net.minecraft.world.entity.Entity e : ship.getPassengers()) {
                    if (e instanceof ServerPlayer p) {
                        Milestones.award(p, "odyssey_shuttle_docked");
                        Hints.show(p, "odyssey_bays");
                        if (wasAway) p.displayClientMessage(Component.translatable("odyssey.starhaven.shuttle_home", ship.getDisplayName(), v.name)
                            .withStyle(ChatFormatting.GREEN), false);
                    }
                }
                data.touch();
            } else if (v.away.containsKey(ship.getUUID())) {
                VesselRecord.Away a = v.away.get(ship.getUUID());
                String where = Planets.isInterior(level) ? "transit" : level.dimension().location().getPath();
                v.away.put(ship.getUUID(), new VesselRecord.Away(a.name(), where, a.since()));
                data.touch();
            }
        }
    }

    /** Why a shuttle in this ship's hangar may not lift off now (the ship is under way), or null. */
    @Nullable
    public static Component hangarProblem(SkylarkEntity ship) {
        return hangarProblem(at(ship.level(), ship.blockPosition()));
    }

    /** Why nothing may lift off from this ship's hangar now (it is under way), or null (also for no ship). */
    @Nullable
    public static Component hangarProblem(@Nullable VesselRecord v) {
        if (v == null || v.state == VesselRecord.State.LANDED) return null;
        return Component.translatable("odyssey.starhaven.bay_sealed", v.name);
    }

    /** The hangar volume a shuttle stays inside while ground maneuvering (the open field above the bays included). */
    public static AABB flightBox(BlockPos cellOrigin) {
        return new AABB(cellOrigin.getX() + 1.5, cellOrigin.getY() + 1, cellOrigin.getZ() + 1.5,
            cellOrigin.getX() + OdysseyLayout.W - 1.5, cellOrigin.getY() + OdysseyLayout.H + 24, cellOrigin.getZ() + OdysseyLayout.L - 1.5);
    }

    // ------------------------------------------------------------------ berths, lockers, medical

    @Nullable
    public static OdysseyLayout.Berth berthAt(VesselRecord v, BlockPos pos) {
        BlockPos l = local(v, pos);
        for (OdysseyLayout.Berth b : OdysseyLayout.BERTHS) {
            for (OdysseyLayout.Anchor a : new OdysseyLayout.Anchor[]{b.bunk(), b.locker(), b.plaque()}) {
                if (a.x() == l.getX() && a.y() == l.getY() && a.z() == l.getZ()) return b;
            }
        }
        return null;
    }

    @Nullable
    public static Integer berthOf(VesselRecord v, UUID player) {
        for (Map.Entry<Integer, UUID> e : v.berths.entrySet()) if (e.getValue().equals(player)) return e.getKey();
        return null;
    }

    /** Claims a free berth (and its locker) for this player: one berth per person per ship, people with a role only. */
    @Nullable
    public static Component claim(ServerPlayer player, VesselRecord v, OdysseyLayout.Berth b) {
        UUID who = v.berths.get(b.number());
        if (player.getUUID().equals(who)) return null;
        if (who != null) return Component.translatable("odyssey.starhaven.berth_taken", b.number(), v.names.getOrDefault(who, "?")).withStyle(ChatFormatting.GOLD);
        if (v.role(player.getUUID()) == null) return Component.translatable("odyssey.starhaven.berth_guests").withStyle(ChatFormatting.GOLD);
        Integer mine = berthOf(v, player.getUUID());
        if (mine != null) return Component.translatable("odyssey.starhaven.berth_one", mine).withStyle(ChatFormatting.GOLD);
        v.berths.put(b.number(), player.getUUID());
        v.lockers.put(b.number(), player.getUUID());
        v.names.put(player.getUUID(), player.getGameProfile().getName());
        SpaceData.get(player.server).touch();
        Hints.show(player, "odyssey_berth");
        player.displayClientMessage(Component.translatable("odyssey.starhaven.berth_claimed", b.number()).withStyle(ChatFormatting.GREEN), false);
        return null;
    }

    public static void releaseBerth(VesselRecord v, UUID player) {
        Integer b = berthOf(v, player);
        if (b == null) return;
        v.berths.remove(b);
        v.lockers.remove(b);
    }

    /** The berth plaque: claim it, or show whose it is; sneak-click your own to give it up. */
    public static void plaque(ServerPlayer player, BlockPos pos, BlockState state) {
        VesselRecord v = at(player.level(), pos);
        OdysseyLayout.Berth b = v == null ? null : berthAt(v, pos);
        if (b == null) return;
        UUID who = v.berths.get(b.number());
        if (player.getUUID().equals(who) && player.isSecondaryUseActive()) {
            releaseBerth(v, player.getUUID());
            SpaceData.get(player.server).touch();
            player.displayClientMessage(Component.translatable("odyssey.starhaven.berth_released", b.number()).withStyle(ChatFormatting.AQUA), false);
            return;
        }
        if (player.getUUID().equals(who)) {
            player.displayClientMessage(Component.translatable("odyssey.starhaven.berth_yours", b.number()).withStyle(ChatFormatting.AQUA), false);
            return;
        }
        Component why = claim(player, v, b);
        if (why != null) player.displayClientMessage(why, false);
    }

    /** Medical station: heals up to 10 health with the ship's power. */
    public static void medical(ServerPlayer player, BlockPos pos, BlockState state) {
        VesselRecord v = at(player.level(), pos);
        if (v == null) return;
        float missing = player.getMaxHealth() - player.getHealth();
        if (missing <= 0.01f) {
            player.displayClientMessage(Component.translatable("odyssey.starhaven.medical_fine").withStyle(ChatFormatting.GREEN), true);
            return;
        }
        int hp = (int) Math.min(10, Math.min(Math.ceil(missing), v.energy / MEDICAL_ENERGY_PER_HP));
        if (hp <= 0) {
            player.displayClientMessage(Component.translatable("odyssey.starhaven.medical_no_power", MEDICAL_ENERGY_PER_HP).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        v.energy -= hp * MEDICAL_ENERGY_PER_HP;
        player.heal(hp);
        player.level().playSound(null, pos, ModSounds.OXYGEN_REFILL, SoundSource.BLOCKS, 0.6f, 1.6f);
        SpaceData.get(player.server).touch();
        player.displayClientMessage(Component.translatable("odyssey.starhaven.medical_healed", hp, hp * MEDICAL_ENERGY_PER_HP).withStyle(ChatFormatting.GREEN), true);
    }

    // ------------------------------------------------------------------ protection

    /** May this player build or break ordinary blocks at {@code pos}? (Inside an Odyssey: crew and up.) */
    public static boolean mayModify(ServerPlayer player, Level level, BlockPos pos) {
        VesselRecord v = at(level, pos);
        if (v == null || player.isCreative()) return true;
        return role(v, player.getUUID()).canModify();
    }

    /** Is this a block the ship protects from everyone in survival (systems and the bay ports at their anchors)? */
    public static boolean protectedBlock(Level level, BlockPos pos, BlockState state) {
        VesselRecord v = at(level, pos);
        if (v == null) return false;
        if (OdysseyBlocks.isSystem(state)) return true;
        BlockPos l = local(v, pos);
        for (OdysseyLayout.Bay b : OdysseyLayout.BAYS) {
            if (b.port().x() == l.getX() && b.port().y() == l.getY() && b.port().z() == l.getZ()) return true;
        }
        return false;
    }

    /** A dead player respawning aboard: only at their own claimed berth, and only while life support is online. */
    public static boolean safeRespawn(ServerPlayer player) {
        VesselRecord v = at(player.level(), player.blockPosition());
        if (v == null) return true;
        if (!v.lifeSupportOnline()) return false;
        Integer b = berthOf(v, player.getUUID());
        if (b == null) return false;
        for (OdysseyLayout.Berth berth : OdysseyLayout.BERTHS) {
            if (berth.number() != b) continue;
            BlockPos bunk = world(v, berth.bunk());
            return bunk.distManhattan(player.blockPosition()) <= 4;
        }
        return false;
    }
}
