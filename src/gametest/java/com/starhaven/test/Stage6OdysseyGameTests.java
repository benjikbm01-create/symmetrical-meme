package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.discovery.Discoveries;
import com.starhaven.odyssey.BayService;
import com.starhaven.odyssey.FlagshipYard;
import com.starhaven.odyssey.FlagshipYardBlockEntity;
import com.starhaven.odyssey.OdysseyBlocks;
import com.starhaven.odyssey.OdysseyItems;
import com.starhaven.odyssey.OdysseyLayout;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.odyssey.OxygenTapBlockEntity;
import com.starhaven.odyssey.PowerTapBlockEntity;
import com.starhaven.odyssey.Role;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Stage 6 (workstream O-sys): the Odyssey's systems. Record round trip (and an old Wayfarer record unchanged), roles,
 * conservation of the taps, reactor, life support and bay service, construction delivery atomicity, bay occupancy,
 * no launch from a bay while the ship travels, a bay's place is its ship's place, and two Odysseys stay independent.
 * Ships are created for real (record, shell in Earth orbit, interior built and fitted in their own cells).
 */
public final class Stage6OdysseyGameTests implements FabricGameTest {

    private static int next;

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static ServerPlayer person(MinecraftServer server, ServerLevel level, String name) {
        return new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), name), ClientInformation.createDefault());
    }

    /**
     * An Odyssey record parked in Earth orbit. The GameTest server has no Starhaven dimensions (they exist on real
     * servers: the phase 8 self-test builds real ships there), so its hangar bays are registered here as docks in the
     * test level, linked to the ship exactly as the fit-out links them in the interior cell.
     */
    private static VesselRecord ship(GameTestHelper h, String name, UUID owner, int bays) {
        MinecraftServer server = h.getLevel().getServer();
        SpaceData data = SpaceData.get(server);
        VesselRecord v = data.createVessel(name, ShipClass.ODYSSEY);
        v.owner = owner;
        v.dimension = Planets.EARTH_ORBIT_KEY;
        v.ground = new Vec3(-20_000 - (next++) * 400.5, Odysseys.PARK_Y, -20_000.5);
        v.state = VesselRecord.State.LANDED;
        for (int i = 0; i < bays; i++) {
            BlockPos port = h.absolutePos(new BlockPos(1, 12, 2 + i * 10));
            h.getLevel().setBlockAndUpdate(port, com.starhaven.registry.ModBlocks.DOCKING_PORT.defaultBlockState()
                .setValue(com.starhaven.block.MachineBlock.FACING, Direction.EAST));
            Dock d = data.addDock("Bay " + (i + 1), h.getLevel().dimension(), port, Direction.EAST, -1);
            d.vessel = v.id;
            d.bay = i + 1;
        }
        return v;
    }

    // ------------------------------------------------------------------ record

    @GameTest(template = EMPTY_STRUCTURE)
    public void odysseyRecordRoundTrip(GameTestHelper h) {
        var reg = h.getLevel().registryAccess();
        VesselRecord v = new VesselRecord(77, "Aurora", ShipClass.ODYSSEY, 9);
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        v.owner = a;
        v.roles.put(b, Role.CAPTAIN);
        v.roles.put(c, Role.GUEST);
        v.names.put(b, "Bea");
        v.berths.put(3, b);
        v.lockers.put(3, b);
        v.publicBoarding = true;
        v.journey = 5;
        v.participants.add(a);
        v.participants.add(b);
        v.bayService.add(2);
        v.away.put(c, new VesselRecord.Away("Kestrel", "moon", 1234L));
        v.reactorOn = true;
        v.fuel = 12_345;
        v.energy = 345_678;
        v.oxygen = 50_000;
        v.water = 900;
        v.upgrades.setItem(7, new ItemStack(ModItems.UPGRADE_INTERSTELLAR_DRIVE));
        CompoundTag t = v.save(reg);
        VesselRecord r = VesselRecord.load(t, reg);
        check(r.shipClass == ShipClass.ODYSSEY && r.cell == 9 && r.name.equals("Aurora"), "identity");
        check(r.roles.equals(v.roles) && r.names.equals(v.names), "roles and names: " + r.roles);
        check(r.berths.equals(v.berths) && r.lockers.equals(v.lockers), "claims");
        check(r.publicBoarding && r.journey == 5 && r.participants.equals(v.participants), "journey and boarding");
        check(r.bayService.equals(v.bayService) && r.away.equals(v.away) && r.reactorOn, "bays, away shuttles, reactor");
        check(r.fuel == 12_345 && r.energy == 345_678 && r.oxygen == 50_000 && r.water == 900, "reserves: water " + r.water);
        check(r.upgrades.getContainerSize() == 8 && Upgrades.has(r, ModItems.UPGRADE_INTERSTELLAR_DRIVE), "8 upgrade slots, drive kept");
        check(r.save(reg).equals(t), "saves identically after a reload");

        // A Stage 5 Wayfarer record (no Stage 6 keys) loads with safe defaults and saves exactly as before.
        VesselRecord w = new VesselRecord(3, "Long Reach", ShipClass.WAYFARER, 1);
        w.owner = a;
        w.water = 64;
        w.oxygen = 7_000;
        CompoundTag old = w.save(reg);
        check(!old.contains("Roles") && !old.contains("Berths") && !old.contains("Away"), "a Wayfarer writes no Stage 6 keys");
        VesselRecord w2 = VesselRecord.load(old, reg);
        check(w2.roles.isEmpty() && w2.berths.isEmpty() && !w2.publicBoarding && w2.journey == 0 && w2.away.isEmpty() && !w2.reactorOn,
            "defaults for absent keys");
        check(w2.water == 64 && w2.waterCapacity() == 64 && w2.oxygen == 7_000, "Wayfarer water tank unchanged (64)");
        check(w2.save(reg).equals(old), "the old record round-trips unchanged");
        // the dock link: absent before Stage 6 = an ordinary dock
        Dock d = new Dock(1, "Pad", Planets.EARTH_ORBIT_KEY, BlockPos.ZERO, Direction.NORTH, -1);
        CompoundTag dt = d.save();
        check(!dt.contains("Vessel") && Dock.load(dt).vessel == -1, "ordinary dock unchanged");
        h.succeed();
    }

    /** Tiny helper (kept local: the record's upgrade slots are a plain container). */
    private static final class Upgrades {
        static boolean has(VesselRecord v, net.minecraft.world.item.Item item) {
            for (int i = 0; i < v.upgrades.getContainerSize(); i++) if (v.upgrades.getItem(i).is(item)) return true;
            return false;
        }
    }

    // ------------------------------------------------------------------ roles

    @GameTest(template = EMPTY_STRUCTURE)
    public void odysseyRoles(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerPlayer owner = person(server, h.getLevel(), "Owner"), captain = person(server, h.getLevel(), "Cap"),
            pilot = person(server, h.getLevel(), "Pilot"), crew = person(server, h.getLevel(), "Crew"), guest = person(server, h.getLevel(), "Guest"),
            stranger = person(server, h.getLevel(), "Stranger");
        VesselRecord v = new VesselRecord(900, "Roles", ShipClass.ODYSSEY, 900);
        v.owner = owner.getUUID();
        Odysseys.setRole(server, v, owner, captain.getUUID(), Role.CAPTAIN, "Cap");
        Odysseys.setRole(server, v, captain, pilot.getUUID(), Role.PILOT, "Pilot");
        Odysseys.setRole(server, v, captain, crew.getUUID(), Role.CREW, "Crew");
        Odysseys.setRole(server, v, captain, guest.getUUID(), Role.GUEST, "Guest");
        check(Odysseys.role(v, owner.getUUID()) == Role.OWNER && Odysseys.role(v, captain.getUUID()) == Role.CAPTAIN, "owner, captain");
        check(Odysseys.role(v, pilot.getUUID()) == Role.PILOT && Odysseys.role(v, crew.getUUID()) == Role.CREW, "pilot, crew");
        // who may fly, build, manage
        check(Role.OWNER.canFly() && Role.CAPTAIN.canFly() && Role.PILOT.canFly() && !Role.CREW.canFly() && !Role.GUEST.canFly(), "fly");
        check(Role.CREW.canModify() && !Role.GUEST.canModify() && Role.CAPTAIN.canManage() && !Role.PILOT.canManage(), "modify/manage");
        // boarding: invited people only, until boarding is public
        check(Odysseys.mayBoard(v, guest.getUUID()) && !Odysseys.mayBoard(v, stranger.getUUID()), "strangers need an invitation");
        v.publicBoarding = true;
        check(Odysseys.mayBoard(v, stranger.getUUID()) && Odysseys.role(v, stranger.getUUID()) == Role.GUEST, "public: visitors are guests");
        // limits: a captain cannot name captains or touch the owner; a crew member cannot manage at all
        Odysseys.setRole(server, v, captain, crew.getUUID(), Role.CAPTAIN, "Crew");
        check(Odysseys.role(v, crew.getUUID()) == Role.CREW, "captain cannot promote to captain");
        Odysseys.setRole(server, v, captain, owner.getUUID(), Role.GUEST, "Owner");
        check(Odysseys.role(v, owner.getUUID()) == Role.OWNER, "the owner is fixed");
        Odysseys.setRole(server, v, crew, guest.getUUID(), Role.PILOT, "Guest");
        check(Odysseys.role(v, guest.getUUID()) == Role.GUEST, "crew cannot manage");
        // removing someone releases their berth
        v.berths.put(2, pilot.getUUID());
        v.lockers.put(2, pilot.getUUID());
        Odysseys.setRole(server, v, owner, pilot.getUUID(), null, "Pilot");
        check(v.role(pilot.getUUID()) == null && v.berths.isEmpty() && v.lockers.isEmpty(), "removed, berth released");
        h.succeed();
    }

    // ------------------------------------------------------------------ conservation

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void odysseyConservation(GameTestHelper h) {
        VesselRecord v = new VesselRecord(901, "Conserve", ShipClass.ODYSSEY, 901);
        v.energy = 100_000;
        // --- power tap: what leaves the battery is what the grid receives, limited by the tap's rate allowance
        int e0 = v.energy;
        long out = PowerTapBlockEntity.outOf(v, 1_000, PowerTapBlockEntity.RATE);
        check(out == PowerTapBlockEntity.RATE && v.energy == e0 - out, "out: 400 E/t at most, from the record: " + out);
        check(PowerTapBlockEntity.outOf(v, 10, 0) == 0, "no allowance left: nothing");
        long in1 = PowerTapBlockEntity.into(v, 250, PowerTapBlockEntity.RATE);
        check(in1 == 250 && v.energy == e0 - out + 250, "in: surplus goes into the record");
        v.energy = v.stats().energyCapacity() - 5;
        check(PowerTapBlockEntity.into(v, 100, PowerTapBlockEntity.RATE) == 5 && v.energy == v.stats().energyCapacity(), "never beyond capacity");
        // --- oxygen tap: the same both ways (200 O2 a second)
        v.oxygen = 1_000;
        int put = OxygenTapBlockEntity.into(v, 500, OxygenTapBlockEntity.RATE);
        int took = OxygenTapBlockEntity.outOf(v, 50, OxygenTapBlockEntity.RATE);
        check(put == 200 && took == 50 && v.oxygen == 1_000 + 200 - 50, "air in/out moved exactly: " + v.oxygen);
        v.oxygen = 20;
        check(OxygenTapBlockEntity.outOf(v, 100, 200) == 20 && v.oxygen == 0, "never below empty");
        // --- reactor: energy gained = fuel burned x 200, at most 2 fuel a second, only with room for a whole unit
        v.fuel = 1_000;
        v.energy = 0;
        v.reactorOn = true;
        int burned = Odysseys.reactor(v);
        check(burned == 2 && v.fuel == 998 && v.energy == 400, "reactor: " + burned + " fuel -> " + v.energy + " E");
        v.energy = v.stats().energyCapacity() - 150;
        check(Odysseys.reactor(v) == 0 && v.fuel == 998, "no burn without room for a whole unit (no waste)");
        v.reactorOn = false;
        v.energy = 0;
        check(Odysseys.reactor(v) == 0 && v.energy == 0, "off: nothing");
        // --- life support with 3 people: base 60 + 20 each, one O2 each; electrolysis water -> air at 40 E per O2
        v.energy = 100_000;
        v.oxygen = 10_000;
        v.water = 2;
        v.waterLeft = 0;
        int perWater = com.starhaven.config.StarhavenConfig.WATER_TO_OXYGEN.get();
        long airBefore = v.oxygen + (long) v.water * perWater + v.waterLeft;
        int energyBefore = v.energy;
        Odysseys.lifeSupport(v, 3, List.of());
        long airAfter = v.oxygen + (long) v.water * perWater + v.waterLeft;
        check(airBefore - airAfter == 3, "air (water counted as the O2 it holds) drops only by what 3 people breathe: " + (airBefore - airAfter));
        check(energyBefore - v.energy == 60 + 3 * 20 + Odysseys.ELECTROLYSIS_RATE * Odysseys.ELECTROLYSIS_ENERGY,
            "energy: fans + electrolysis: " + (energyBefore - v.energy));
        // no power: life support is offline and the electrolyser stops (no free air either)
        v.energy = 0;
        int o = v.oxygen, w = v.water;
        Odysseys.lifeSupport(v, 3, List.of());
        check(v.oxygen == o && v.water == w && !v.lifeSupportOnline(), "no power: life support offline, nothing made");
        // --- bay service: what leaves the record arrives in the shuttle (fuel and air), 10 fuel and 60 O2 a second
        SkylarkEntity k = ModEntities.KESTREL.create(h.getLevel());
        v.fuel = 5_000;
        v.oxygen = 5_000;
        k.setFuel(100);
        long fuelSum = v.fuel + k.fuel(), airSum = v.oxygen + k.oxygen();
        int[] moved = BayService.service(v, k);
        check(moved[0] == Odysseys.BAY_FUEL_PER_SECOND && moved[1] == Odysseys.BAY_OXYGEN_PER_SECOND, "a second of service: " + moved[0] + "/" + moved[1]);
        check(v.fuel + k.fuel() == fuelSum && v.oxygen + k.oxygen() == airSum, "fuel and air conserved");
        k.setFuel(k.stats().fuelCapacity() - 3);
        fuelSum = v.fuel + k.fuel();
        check(BayService.service(v, k)[0] == 3 && v.fuel + k.fuel() == fuelSum, "never more than the craft holds");
        v.fuel = 0;
        v.oxygen = 0;
        int kf = k.fuel(), ko = k.oxygen();
        int[] none = BayService.service(v, k);
        check(none[0] == 0 && none[1] == 0 && k.fuel() == kf && k.oxygen() == ko, "empty reserves: nothing for free");
        h.succeed();
    }

    // ------------------------------------------------------------------ construction

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void flagshipYardDeliveryAtomic(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel orbit = h.getLevel();   // (no orbit dimension in GameTests: the yard refuses orders here, then is driven directly)
        BlockPos pos = h.absolutePos(new BlockPos(2, 1, 2));
        orbit.setBlockAndUpdate(pos, OdysseyBlocks.FLAGSHIP_YARD.defaultBlockState());
        FlagshipYardBlockEntity yard = (FlagshipYardBlockEntity) orbit.getBlockEntity(pos);
        ServerPlayer a = person(server, orbit, "Builder"), b = person(server, orbit, "Helper");
        yard.order(a, "Test");
        check(!yard.ordered(), "no order outside an orbit / without the research");
        Discoveries.unlock(a, FlagshipYard.RESEARCH);
        yard.begin(a.getUUID(), "Builder", "Pathfinder");
        check(yard.ordered() && yard.shipName().equals("Pathfinder") && a.getUUID().equals(yard.orderer()), "ordered by the builder");
        // the keel needs 12 trusses; A has 5, B has 20: A gives 5, B gives the remaining 7 and keeps 13
        a.getInventory().add(new ItemStack(OdysseyItems.STRUCTURAL_TRUSS, 5));
        b.getInventory().add(new ItemStack(OdysseyItems.STRUCTURAL_TRUSS, 20));
        yard.deliver(a);
        check(a.getInventory().countItem(OdysseyItems.STRUCTURAL_TRUSS) == 0 && yard.delivered(0, 0) == 5, "A's 5 counted, A has none left");
        yard.deliver(b);
        int left = b.getInventory().countItem(OdysseyItems.STRUCTURAL_TRUSS);
        check(left == 13 && yard.stage() == 1, "B gave exactly 7 (" + (20 - left) + "), keel done, now the hull");
        check(yard.delivered(0, 0) + a.getInventory().countItem(OdysseyItems.STRUCTURAL_TRUSS) + left == 25, "every truss accounted for");
        check(yard.contributors().contains("Builder") && yard.contributors().contains("Helper"), "co-operative: both credited");
        // nothing to give: nothing changes
        check(yard.deliver(a).getString().length() > 0 && yard.delivered(1, 0) == 0, "empty-handed delivery does nothing");
        // the hull takes 16 plating and 4 trusses: B's 3 plating and 4 of its 13 trusses (partial delivery)
        b.getInventory().add(new ItemStack(OdysseyItems.FLAGSHIP_HULL_PLATING, 3));
        yard.deliver(b);
        check(yard.delivered(1, 0) == 3 && yard.delivered(1, 1) == 4 && yard.stage() == 1, "partial hull delivery");
        check(b.getInventory().countItem(OdysseyItems.FLAGSHIP_HULL_PLATING) == 0 && b.getInventory().countItem(OdysseyItems.STRUCTURAL_TRUSS) == 9, "B keeps 9 trusses");
        // breaking the yard before commissioning gives back everything it holds (12 + 4 trusses, 3 plating)
        orbit.destroyBlock(pos, false);
        int dropped = 0;
        for (var item : orbit.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(3))) {
            if (item.getItem().is(OdysseyItems.STRUCTURAL_TRUSS)) dropped += item.getItem().getCount();
            if (item.getItem().is(OdysseyItems.FLAGSHIP_HULL_PLATING)) dropped += item.getItem().getCount() * 100;
            item.discard();
        }
        check(dropped == 16 + 300, "a broken yard returns its deliveries: " + dropped);
        h.succeed();
    }

    // ------------------------------------------------------------------ bays

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void odysseyBaysPlaceAndOccupancy(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel level = h.getLevel();
        VesselRecord v = ship(h, "Harbour", UUID.randomUUID(), 2);
        List<Dock> bays = Odysseys.bays(server, v);
        check(bays.size() == 2 && bays.get(0).vessel == v.id && bays.get(0).bay == 1, "bays registered with the ship link");
        // a bay's place for travel is the ship's place (Earth orbit), not the dimension the port block sits in
        check(Odysseys.placeOf(server, bays.get(0)) == Planets.EARTH_ORBIT, "bay place = ship place");
        Travel.Ship kestrel = new Travel.Ship(new ShipStats(ShipClass.KESTREL, java.util.Set.of()), Planets.MOON, 2_000, 100, false, -1, true, null);
        Travel.Option opt = Travel.options(server, kestrel).stream().filter(o -> o.destination().dock() == bays.get(0).id).findFirst().orElse(null);
        check(opt != null && opt.planet().equals("earth_orbit") && opt.problem() == null, "listed from the Moon as a dock in Earth orbit: " + opt);
        check(opt.name().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc && tc.getKey().equals("odyssey.starhaven.bay_name")
            && java.util.Arrays.asList(tc.getArgs()).contains("Harbour"), "named after the ship and bay: " + opt.name());
        check(opt.fuel() == Travel.fuelCost(kestrel.stats(), Planets.MOON, Planets.EARTH_ORBIT), "costs the trip to the ship's orbit");
        // a shuttle docked in this ship's own bay does not list its sister bays
        Travel.Ship inside = new Travel.Ship(kestrel.stats(), Planets.EARTH_ORBIT, 2_000, 100, false, bays.get(0).id, true, null);
        check(Travel.options(server, inside).stream().noneMatch(o -> o.destination().dock() == bays.get(1).id), "no bay-to-bay journeys");
        // two ships, one bay: an occupied bay is busy and the arrival goes to the ship's next free bay
        SkylarkEntity first = ModEntities.KESTREL.create(level);
        Vec3 park = Docks.park(bays.get(0).pos, bays.get(0).facing, ShipClass.KESTREL);
        first.moveTo(park.x, park.y, park.z, Docks.parkYaw(bays.get(0).facing), 0);
        level.addFreshEntity(first);
        check(!Docks.padClear(level, bays.get(0), ShipClass.KESTREL, null), "bay 1 occupied");
        Travel.Arrival arr = Travel.arrive(server, Destination.dock(bays.get(0), Planets.EARTH_ORBIT), ShipClass.KESTREL, null, BlockPos.ZERO, 0, null, "x");
        check(arr.dock() == bays.get(1).id && arr.note() != null, "second ship diverted to bay 2: dock " + arr.dock());
        // the ship departs: its bays vanish from navigation, nothing may launch from its hangar
        v.state = VesselRecord.State.TRANSIT;
        check(Odysseys.placeOf(server, bays.get(0)) == null, "no place while travelling");
        check(Travel.options(server, kestrel).stream().noneMatch(o -> o.destination().dock() == bays.get(0).id), "not listed while travelling");
        check(Odysseys.hangarProblem(v) != null, "launch refused while the Odyssey is in transit");
        // an arrival aimed at a bay of a carrier that has left never lands in its hangar
        Travel.Arrival away = Travel.arrive(server, Destination.dock(bays.get(1), Planets.EARTH_ORBIT), ShipClass.KESTREL, null, BlockPos.ZERO, 0, null, "x");
        check(away.dock() != bays.get(0).id && away.dock() != bays.get(1).id, "diverted away from a departed carrier: dock " + away.dock());
        v.state = VesselRecord.State.LANDED;
        check(Odysseys.hangarProblem(v) == null, "parked again: the bays may launch");
        // a Condor (7 wide) fits a 9-wide bay
        check(Odysseys.bayLayout(1) != null && ShipClass.CONDOR.width <= Odysseys.bayLayout(1).maxWidth(), "bay width");
        first.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ independence

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void independentOdysseys(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        VesselRecord one = ship(h, "One", a, 1), two = ship(h, "Two", b, 0);
        Dock twoBay = SpaceData.get(server).addDock("Bay 1", h.getLevel().dimension(), h.absolutePos(new BlockPos(6, 12, 2)), Direction.EAST, -1);
        twoBay.vessel = two.id;
        twoBay.bay = 1;
        two.dimension = Planets.LUNAR_ORBIT_KEY;
        check(one.cell != two.cell && one.id != two.id, "separate cells and records");
        check(SpaceData.get(server).vesselByCell(one.cell) == one && SpaceData.get(server).vesselByCell(two.cell) == two, "one authoritative record each");
        // bays follow their own ship
        Dock oneBay = Odysseys.bays(server, one).get(0);
        check(Odysseys.bays(server, two).size() == 1 && Odysseys.bays(server, two).get(0) == twoBay, "own bays");
        check(Odysseys.placeOf(server, oneBay) == Planets.EARTH_ORBIT && Odysseys.placeOf(server, twoBay) == Planets.LUNAR_ORBIT, "each bay where its ship is");
        one.state = VesselRecord.State.TRANSIT;
        check(Odysseys.placeOf(server, oneBay) == null && Odysseys.placeOf(server, twoBay) == Planets.LUNAR_ORBIT, "one travelling does not move the other");
        check(Odysseys.hangarProblem(one) != null && Odysseys.hangarProblem(two) == null, "hangar state is per ship");
        one.state = VesselRecord.State.LANDED;
        // reserves and roles are separate
        one.energy = 1_000;
        two.energy = 2_000;
        PowerTapBlockEntity.outOf(one, 500, PowerTapBlockEntity.RATE);
        check(one.energy == 600 && two.energy == 2_000, "only ship one's battery moved");
        one.roles.put(b, Role.CREW);
        check(Odysseys.role(two, a) == Role.GUEST && !Odysseys.mayBoard(two, a) && Odysseys.role(one, b) == Role.CREW, "separate roles");
        check(Odysseys.mayUseBays(server, one.id, b) && !Odysseys.mayUseBays(server, two.id, a), "bay access per ship");
        h.succeed();
    }
}
