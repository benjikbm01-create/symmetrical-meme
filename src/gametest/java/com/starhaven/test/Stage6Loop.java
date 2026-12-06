package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.discovery.Discoveries;
import com.starhaven.fabricator.Fabrication;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.odyssey.FlagshipYard;
import com.starhaven.odyssey.FlagshipYardBlockEntity;
import com.starhaven.odyssey.OdysseyBlocks;
import com.starhaven.odyssey.OdysseyEntity;
import com.starhaven.odyssey.OdysseyItems;
import com.starhaven.odyssey.OdysseyLayout;
import com.starhaven.odyssey.OdysseyPanels;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.odyssey.OxygenTapBlockEntity;
import com.starhaven.odyssey.PowerTapBlockEntity;
import com.starhaven.odyssey.Role;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.Panels;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.world.Planets;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

import static com.starhaven.test.WorldSelfTest.check;
import static com.starhaven.test.WorldSelfTest.force;
import static com.starhaven.test.WorldSelfTest.give;

/**
 * Stage 6 (workstream O-sys): the Odyssey expedition loop on a real dedicated server, two players.
 * <p>
 * Phase 8 (fresh world): a Flagship Yard in Earth orbit (placed from its item); the flagship components fabricated at
 * a Fabricator (one of each recipe) and delivered by both players; the build period (counting only while someone is
 * near); the Odyssey commissioned (record, hull outside, interior cell fitted); the owner boards, the crewmate is turned
 * away until invited; water and fuel loaded; the ship's taps feeding a generator and a refill station; a journey Earth
 * orbit → lunar orbit with both aboard (walking about, one disconnecting and reconnecting aboard, the journey pausing
 * while nobody aboard is online); a Kestrel in bay 1 refuelled by bay service, launched to the Moon's surface with the
 * owner, cargo collected, back into the Odyssey's bay, cargo intact, refuelled from the ship and fuel returned; berths
 * and lockers; then a journey home stopped mid-way by the end of the phase.
 * Phase 8b (after a restart): records, interior, claims, the shuttle in its bay, the players back aboard, and the
 * journey resuming and arriving without charging fuel again.
 * <p>
 * Harness shortcuts (all reported in the report): materials are handed over (raw materials for one of each recipe,
 * then the remaining components); research is unlocked directly; a Skylark is parked on the yard deck as the
 * spacewalkers' tether anchor (as in play: you arrive by shuttle); the Kestrel is created in bay 1 (in play it is
 * flown in or built); water and Fuel Canisters are given; the generator test places an oxygen generator beside the
 * first oxygen tap, on the lower deck's grid (its power taps feed it through the deck); the build period, travel times and capstones run at the test
 * config's percentages (config/starhaven.properties in build/selftest8).
 */
final class Stage6Loop {

    static final UUID CREW_ID = UUID.fromString("5a7a7e00-0000-4000-8000-0000000c0de2");
    static final String CREW_NAME = "starhaven-crew";
    static final UUID PILOT_ID = UUID.fromString("5a7a7e00-0000-4000-8000-00000000c0de");
    static final String PILOT_NAME = "starhaven-pilot";
    static final BlockPos YARD = new BlockPos(3000, 100, 3000);
    static final Path EXPECT = Path.of("selftest8-expect.properties");

    private final WorldSelfTest t;
    private final Set<Long> forced = new HashSet<>();
    private ServerPlayer a, b;
    private VesselRecord ship;
    private BlockPos yardPos, fabPos;
    private SkylarkEntity kestrel;
    private UUID kestrelId;
    private Dock bay1;
    private int fuelBefore, routeFuel, frozenTicks, stateAtDisconnect, cargoCount;
    private final Properties expect = new Properties();

    Stage6Loop(WorldSelfTest t) {
        this.t = t;
        installTimer();
    }

    private ServerLevel orbit() {
        return t.level(Planets.EARTH_ORBIT_KEY);
    }

    private ServerLevel interiors() {
        return t.level(Planets.INTERIORS_KEY);
    }

    ServerPlayer join(UUID id, String name) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(id, name), false);
        ServerPlayer player = new ServerPlayer(t.server, t.server.overworld(), cookie.gameProfile(), ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        t.server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    private static void suitUp(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        Oxygen.fill(p, 100_000);
    }

    private static CompoundTag ref(VesselRecord v, String page) {
        CompoundTag r = new CompoundTag();
        r.putInt("vessel", v.id);
        r.putString("page", page);
        return r;
    }

    private static CompoundTag posRef(BlockPos pos, String page) {
        CompoundTag r = new CompoundTag();
        r.put("pos", NbtUtils.writeBlockPos(pos));
        if (page != null) r.putString("page", page);
        return r;
    }

    // server tick time while the interior is built (START to END of each server tick, nanoseconds)
    private static final java.util.List<Long> TICKS = new java.util.ArrayList<>();
    private static boolean measuring, timerInstalled;
    private static long tickStart;
    private int buildStart, buildTicks;

    private static void installTimer() {
        if (timerInstalled) return;
        timerInstalled = true;
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.START_SERVER_TICK.register(s -> tickStart = System.nanoTime());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (measuring) TICKS.add(System.nanoTime() - tickStart);
        });
    }

    private static String tickStats() {
        if (TICKS.isEmpty()) return "no ticks";
        java.util.List<Long> sorted = new java.util.ArrayList<>(TICKS);
        java.util.Collections.sort(sorted);
        double mean = sorted.stream().mapToLong(Long::longValue).average().orElse(0) / 1e6;
        double p95 = sorted.get((int) Math.min(sorted.size() - 1, Math.round(sorted.size() * 0.95))) / 1e6;
        double max = sorted.get(sorted.size() - 1) / 1e6;
        return String.format(java.util.Locale.ROOT, "%d ticks, mean %.2f ms, p95 %.2f ms, max %.2f ms", sorted.size(), mean, p95, max);
    }

    /** The anchors the fit-out fills (everything else at an anchor is placed by the interior build). */
    private static java.util.List<OdysseyLayout.Anchor> fitoutAnchors() {
        java.util.List<OdysseyLayout.Anchor> out = new java.util.ArrayList<>(java.util.List.of(OdysseyLayout.HELM, OdysseyLayout.NAV_TABLE,
            OdysseyLayout.COMMS, OdysseyLayout.ENGINEERING, OdysseyLayout.LIFE_SUPPORT, OdysseyLayout.REACTOR, OdysseyLayout.LAB, OdysseyLayout.MEDICAL));
        out.addAll(OdysseyLayout.POWER_TAPS);
        out.addAll(OdysseyLayout.OXYGEN_TAPS);
        for (OdysseyLayout.Bay b : OdysseyLayout.BAYS) out.add(b.port());
        for (OdysseyLayout.Berth b : OdysseyLayout.BERTHS) out.add(b.plaque());
        return out;
    }

    /** Energy the lower deck's power taps moved out of the ship in the last tick. */
    private long lowerTapsOut() {
        long sum = 0;
        for (OdysseyLayout.Anchor an : OdysseyLayout.POWER_TAPS) {
            if (an.y() > OdysseyLayout.DECK_FLOOR_Y[1]) continue;
            if (interiors().getBlockEntity(anchor(an)) instanceof PowerTapBlockEntity tap) sum += tap.lastOut();
        }
        return sum;
    }

    private BlockPos anchor(OdysseyLayout.Anchor an) {
        return Odysseys.world(ship, an);
    }

    private boolean aboard(ServerPlayer p) {
        return p.level().dimension().equals(Planets.INTERIORS_KEY) && VesselRecord.cellOf(p.blockPosition()) == ship.cell;
    }

    private void use(ServerPlayer p, BlockPos pos) {
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private boolean advancement(ServerPlayer p, String id) {
        var adv = t.server.getAdvancements().get(com.starhaven.Starhaven.id(id));
        return adv != null && p.getAdvancements().getOrStartProgress(adv).isDone();
    }

    // ================================================================== phase 8

    void planPhase8() {
        t.run("!harness: two players in spacesuits with the late research (config: build " + com.starhaven.config.StarhavenConfig.ODYSSEY_BUILD_SECONDS.get()
            + " s, travel " + com.starhaven.config.StarhavenConfig.TRAVEL_TIME_PERCENT.get() + " %)", () -> {
            a = join(PILOT_ID, PILOT_NAME);
            b = join(CREW_ID, CREW_NAME);
            t.pilot = a;
            for (ServerPlayer p : new ServerPlayer[]{a, b}) {
                suitUp(p);
                for (String r : new String[]{FlagshipYard.RESEARCH, "research_deep_space", "research_orbital_construction", "research_rover_systems"}) {
                    Discoveries.unlock(p, r);
                }
            }
            ServerLevel o = orbit();
            force(o, YARD, 2, forced);
            for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) o.setBlockAndUpdate(YARD.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            // the players' shuttle parked on the deck: it anchors the spacewalk tether (as when you fly here)
            var anchor = ModEntities.SKYLARK.create(o);
            anchor.moveTo(YARD.getX() - 4.5, YARD.getY(), YARD.getZ() - 4.5, 0, 0);
            o.addFreshEntity(anchor);
            t.moveTo(a, o, YARD.getX() + 2.5, YARD.getY(), YARD.getZ() + 0.5, 90);
            t.moveTo(b, o, YARD.getX() + 2.5, YARD.getY(), YARD.getZ() + 2.5, 90);
            t.note("harness: research unlocked directly; suits filled; deck at " + YARD + "; a Skylark parked as tether anchor");
        });

        t.run("!fabricate the yard and one of each flagship component at a Fabricator", () -> {
            ServerLevel o = orbit();
            fabPos = YARD.offset(-2, 0, 3);
            give(a, ModItems.FABRICATOR, 1);
            WorldSelfTest.placeOn(a, ModItems.FABRICATOR, fabPos.below(), ModBlocks.FABRICATOR);
            String[] recipes = {"flagship_yard", "structural_truss", "flagship_hull_plating", "reactor_core", "life_support_module",
                "flagship_drive_assembly", "hangar_systems"};
            StringBuilder made = new StringBuilder();
            for (String id : recipes) {
                FabricatorRecipe r = FabricatorRecipes.byId(id).orElseThrow();
                for (FabricatorRecipe.Part part : r.parts()) give(a, part.item(), part.count());
                int before = WorldSelfTest.count(a, r.result());
                Fabrication.craft(a, fabPos, id);
                int got = WorldSelfTest.count(a, r.result()) - before;
                check(got == r.count(), id + " fabricated: " + got);
                for (FabricatorRecipe.Part part : r.parts()) check(WorldSelfTest.count(a, part.item()) == 0 || part.item() == r.result(), id + " consumed its " + part.item());
                made.append(id).append(" x").append(got).append(", ");
            }
            t.note("fabricated: " + made + "(harness handed over the raw materials of each recipe once)");
        });

        t.run("!place the Flagship Yard in Earth orbit (from its item)", () -> {
            a.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(YARD.offset(-6, 0, 0)));
            a.setYRot(90);   // facing west: the console faces east, towards open space
            yardPos = YARD;
            WorldSelfTest.placeOn(a, OdysseyItems.FLAGSHIP_YARD, yardPos.below(), OdysseyBlocks.FLAGSHIP_YARD);
            check(advancement(a, "odyssey_yard"), "advancement: yard placed");
            FlagshipYardBlockEntity y = (FlagshipYardBlockEntity) orbit().getBlockEntity(yardPos);
            check(y.problem(a) == null, "orbit, research and clear space: " + y.problem(a));
            t.note("yard faces " + orbit().getBlockState(yardPos).getValue(com.starhaven.block.MachineBlock.FACING) + "; the ship will lie at " + y.preferredPoint());
        });

        t.run("!order the Odyssey 'Aurora' at the yard (its screen)", () -> {
            CompoundTag data = Panels.build(a, OdysseyPanels.KIND, posRef(yardPos, OdysseyPanels.YARD));
            check(data != null && data.getList("buttons", Tag.TAG_COMPOUND).size() == 1, "the yard screen offers the order");
            Panels.act(a, OdysseyPanels.KIND, posRef(yardPos, OdysseyPanels.YARD), "order", "Aurora");
            FlagshipYardBlockEntity y = (FlagshipYardBlockEntity) orbit().getBlockEntity(yardPos);
            check(y.ordered() && y.shipName().equals("Aurora") && a.getUUID().equals(y.orderer()), "ordered by the pilot");
        });

        t.run("!co-operative deliveries: the pilot gives keel, hull and reactor, the crewmate the rest (atomic)", () -> {
            FlagshipYardBlockEntity y = (FlagshipYardBlockEntity) orbit().getBlockEntity(yardPos);
            // what is still needed after the fabricated ones (the harness hands over the rest)
            give(a, OdysseyItems.STRUCTURAL_TRUSS, 16 - WorldSelfTest.count(a, OdysseyItems.STRUCTURAL_TRUSS));
            give(a, OdysseyItems.FLAGSHIP_HULL_PLATING, 16 - WorldSelfTest.count(a, OdysseyItems.FLAGSHIP_HULL_PLATING));
            give(a, OdysseyItems.REACTOR_CORE, 2 - WorldSelfTest.count(a, OdysseyItems.REACTOR_CORE));
            int lsm = WorldSelfTest.count(a, OdysseyItems.LIFE_SUPPORT_MODULE), drv = WorldSelfTest.count(a, OdysseyItems.FLAGSHIP_DRIVE_ASSEMBLY),
                hgs = WorldSelfTest.count(a, OdysseyItems.HANGAR_SYSTEMS);
            WorldSelfTest.take(a, OdysseyItems.LIFE_SUPPORT_MODULE, lsm);   // the fabricated ones go to the crewmate (trade)
            WorldSelfTest.take(a, OdysseyItems.FLAGSHIP_DRIVE_ASSEMBLY, drv);
            WorldSelfTest.take(a, OdysseyItems.HANGAR_SYSTEMS, hgs);
            give(b, OdysseyItems.LIFE_SUPPORT_MODULE, 5);   // one more than needed: the yard must not take it
            give(b, OdysseyItems.FLAGSHIP_DRIVE_ASSEMBLY, 2);
            give(b, OdysseyItems.HANGAR_SYSTEMS, 2);
            CompoundTag yr = posRef(yardPos, OdysseyPanels.YARD);
            for (int i = 0; i < 3; i++) Panels.act(a, OdysseyPanels.KIND, yr, "deliver", "");
            check(y.stage() == 3, "keel, hull and reactor done by the pilot: stage " + y.stage());
            check(WorldSelfTest.count(a, OdysseyItems.STRUCTURAL_TRUSS) == 0 && WorldSelfTest.count(a, OdysseyItems.FLAGSHIP_HULL_PLATING) == 0
                && WorldSelfTest.count(a, OdysseyItems.REACTOR_CORE) == 0, "the pilot's components left the inventory");
            Panels.act(a, OdysseyPanels.KIND, yr, "deliver", "");
            check(y.stage() == 3, "nothing to give: nothing changes");
            for (int i = 0; i < 3; i++) Panels.act(b, OdysseyPanels.KIND, yr, "deliver", "");
            check(y.building(), "every stage delivered: building");
            check(WorldSelfTest.count(b, OdysseyItems.LIFE_SUPPORT_MODULE) == 1 && WorldSelfTest.count(b, OdysseyItems.FLAGSHIP_DRIVE_ASSEMBLY) == 0
                && WorldSelfTest.count(b, OdysseyItems.HANGAR_SYSTEMS) == 0, "the crewmate gave exactly 4 modules, 2 drives, 2 hangar systems (keeps 1 module)");
            check(y.contributors().contains(PILOT_NAME) && y.contributors().contains(CREW_NAME), "both credited: " + y.contributors());
        });

        t.await("  ... building while both are near", () -> ((FlagshipYardBlockEntity) orbit().getBlockEntity(yardPos)).progress() >= 60, 400, () -> {});
        t.run("nobody near: the build waits", () -> {
            frozenTicks = ((FlagshipYardBlockEntity) orbit().getBlockEntity(yardPos)).progress();
            ServerLevel earth = t.server.overworld();
            t.moveTo(a, earth, 0.5, earth.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0.5, 0);
            t.moveTo(b, earth, 2.5, earth.getHeight(Heightmap.Types.MOTION_BLOCKING, 2, 0), 0.5, 0);
        });
        t.await("  ... 100 ticks away from the yard", () -> t.waited >= 100, 140, () -> {
            int now = ((FlagshipYardBlockEntity) orbit().getBlockEntity(yardPos)).progress();
            check(now == frozenTicks, "progress paused while nobody was within 64 blocks: " + frozenTicks + " -> " + now);
            t.moveTo(a, orbit(), YARD.getX() + 2.5, YARD.getY(), YARD.getZ() + 0.5, 90);
            t.moveTo(b, orbit(), YARD.getX() + 2.5, YARD.getY(), YARD.getZ() + 2.5, 90);
            t.note("progress held at " + now + " of " + FlagshipYard.buildTicks() + " ticks while away");
        });
        t.await("  ... the Odyssey is commissioned", () -> Odysseys.all(t.server).stream().anyMatch(v -> v.name.equals("Aurora")),
            FlagshipYard.buildTicks() + 600, () -> {
                ship = Odysseys.all(t.server).stream().filter(v -> v.name.equals("Aurora")).findFirst().orElseThrow();
                check(PILOT_ID.equals(ship.owner) && ship.shipClass == ShipClass.ODYSSEY, "owned by the one who ordered it");
                check(ship.dimension.equals(Planets.EARTH_ORBIT_KEY) && ship.state == VesselRecord.State.LANDED, "parked in Earth orbit");
                check(orbit().getEntity(ship.shell) instanceof OdysseyEntity, "the hull is outside");
                check(Odysseys.clear(orbit(), ship.ground, ship.yaw, ship), "parked clear of every structure");
                check(advancement(a, "odyssey_commissioned") && advancement(b, "odyssey_commissioned"), "commissioned: owner and contributor");
                check(ship.energy == (int) (ship.stats().energyCapacity() * Odysseys.COMMISSION_CHARGE) && ship.fuel == 0 && ship.oxygen == 0, "battery a quarter, tanks empty");
                check(ship.interiorBuilt || com.starhaven.odyssey.OdysseyInterior.building(ship), "the interior build is queued");
                buildStart = t.server.getTickCount();
                TICKS.clear();
                measuring = true;
                t.note("'Aurora' vessel " + ship.id + ", cell " + ship.cell + ", parked at " + BlockPos.containing(ship.ground) + " yaw " + ship.yaw
                    + "; battery " + ship.energy + " E");
            });
        t.run("boarding waits for the interior build", () -> {
            if (ship.interiorBuilt) return;
            Odysseys.board(a, ship);
            check(!aboard(a), "not aboard while the interior is still being built ("
                + Math.round(com.starhaven.odyssey.OdysseyInterior.progress(ship) * 100) + "%)");
        });
        t.await("  ... the interior is built slice by slice and fitted", () -> ship.interiorBuilt, OdysseyLayout.L * 4 + 200, () -> {
            measuring = false;
            buildTicks = t.server.getTickCount() - buildStart;
            String during = tickStats();
            check(interiors().getBlockState(anchor(OdysseyLayout.HELM)).is(ModBlocks.HELM_CONSOLE), "interior fitted: helm");
            check(interiors().getBlockState(anchor(OdysseyLayout.REACTOR)).is(OdysseyBlocks.REACTOR)
                && interiors().getBlockState(anchor(OdysseyLayout.POWER_TAPS.get(0))).is(OdysseyBlocks.POWER_TAP), "reactor and taps");
            check(Odysseys.bays(t.server, ship).size() == OdysseyLayout.BAYS.size(), "bays registered: " + Odysseys.bays(t.server, ship).size());
            int fitted = 0, expected = 0;
            for (OdysseyLayout.Anchor an : fitoutAnchors()) {
                expected++;
                if (!interiors().getBlockState(anchor(an)).isAir()) fitted++;
            }
            check(fitted == expected, "every fit-out anchor filled: " + fitted + "/" + expected);
            check(interiors().getBlockState(anchor(OdysseyLayout.AIRLOCKS.get(0))).is(ModBlocks.VESSEL_HATCH)
                && interiors().getBlockState(anchor(OdysseyLayout.BERTHS.get(0).bunk())).is(ModBlocks.BUNK)
                && interiors().getBlockState(anchor(OdysseyLayout.BERTHS.get(0).locker())).is(ModBlocks.LOCKER), "the build's own hatches, bunks and lockers");
            TICKS.clear();
            measuring = true;
            t.note("interior built in " + buildTicks + " ticks (" + OdysseyLayout.L + " slices); server tick time while building: " + during);
        });
        t.await("  ... 100 ticks after the build (tick time for comparison)", () -> t.waited >= 100, 140, () -> {
            measuring = false;
            t.note("server tick time after the build: " + tickStats());
        });

        t.run("!boarding: the owner goes aboard, the crewmate is turned away until invited", () -> {
            Odysseys.board(a, ship);
            check(aboard(a), "the owner is aboard");
            Odysseys.board(b, ship);
            check(!aboard(b), "the crewmate (no role, boarding not public) stays outside");
            Panels.act(a, OdysseyPanels.KIND, ref(ship, OdysseyPanels.ROLES), "role", CREW_ID + "|CREW|" + CREW_NAME);
            check(Odysseys.role(ship, CREW_ID) == Role.CREW, "invited as crew from the comms screen");
            Odysseys.board(b, ship);
            check(aboard(b), "the crewmate is aboard");
        });

        t.run("!water, fuel and the reactor (engineering and life-support screens)", () -> {
            give(a, Items.WATER_BUCKET, 16);
            Panels.act(a, OdysseyPanels.KIND, ref(ship, OdysseyPanels.LIFE), "water", "");
            check(ship.water == 64 && WorldSelfTest.count(a, Items.BUCKET) == 16, "64 water loaded from 16 buckets: " + ship.water);
            give(a, ModItems.FUEL_CANISTER, 48);
            Panels.act(a, OdysseyPanels.KIND, ref(ship, OdysseyPanels.REACTOR), "fuel", "");
            check(ship.fuel == 4_800 && WorldSelfTest.count(a, ModItems.FUEL_CANISTER) == 0, "4,800 fuel loaded from 48 canisters: " + ship.fuel);
            Panels.act(b, OdysseyPanels.KIND, ref(ship, OdysseyPanels.ROLES), "public", "");
            check(!ship.publicBoarding, "crew cannot open boarding to everyone");
            Panels.act(a, OdysseyPanels.KIND, ref(ship, OdysseyPanels.REACTOR), "reactor", "");
            check(ship.reactorOn, "reactor on");
            fuelBefore = ship.fuel;
            frozenTicks = ship.energy;
        });
        t.await("  ... the electrolyser fills the air, the reactor charges the battery (5 s)", () -> t.waited >= 100, 140, () -> {
            int burned = fuelBefore - ship.fuel;
            check(burned > 0 && burned <= 2 * 6, "reactor burned " + burned + " fuel in ~5 s (at most 2 a second)");
            check(ship.oxygen > 0 && ship.lifeSupportOnline(), "air made from water: " + ship.oxygen + " O2");
            check(Breathing.air(a) == Breathing.Air.VESSEL && Breathing.air(b) == Breathing.Air.VESSEL, "both breathe the ship's air");
            Panels.act(a, OdysseyPanels.KIND, ref(ship, OdysseyPanels.REACTOR), "reactor", "");
            check(!ship.reactorOn, "reactor off again (exact fuel accounting for the journey)");
            t.note("reactor: " + burned + " fuel; battery " + frozenTicks + " -> " + ship.energy + " E (life support and electrolysis drew from it too); air "
                + ship.oxygen + " O2, water " + ship.water);
        });

        t.run("!the ship's taps: a generator on the interior grid draws the ship's power and fills its air; a refill station draws its air", () -> {
            ServerLevel in = interiors();
            BlockPos o2tap = anchor(OdysseyLayout.OXYGEN_TAPS.get(0));
            Direction f = OdysseyLayout.OXYGEN_TAPS.get(0).facing();
            BlockPos gen = o2tap.relative(f), station = o2tap.relative(f.getClockWise());
            check(in.getBlockState(gen).isAir() && in.getBlockState(station).isAir(), "room beside the oxygen tap");
            // the generator stands on the protected deck, which carries this deck's power grid: the deck's power taps feed it
            in.setBlockAndUpdate(gen, ModBlocks.OXYGEN_GENERATOR.defaultBlockState());
            in.setBlockAndUpdate(station, ModBlocks.OXYGEN_REFILL_STATION.defaultBlockState());
            ((com.starhaven.machine.OxygenGeneratorBlockEntity) in.getBlockEntity(gen)).setItem(0, new ItemStack(Items.WATER_BUCKET));
            // the refill station tops up the crewmate's suit from the ship's air: exactly what the suit gains leaves the ship
            int drain = Oxygen.consume(b, 200);
            int suitBefore = Oxygen.total(b), shipBefore = ship.oxygen;
            t.moveTo(b, in, station.getX() + 0.5, station.getY(), station.getZ() + 1.5, 180);
            ((com.starhaven.oxygen.OxygenRefillStationBlockEntity) in.getBlockEntity(station)).refill(in, b);
            int gained = Oxygen.total(b) - suitBefore, lost = shipBefore - ship.oxygen;
            check(gained > 0 && gained == lost, "refill from the ship's air: suit +" + gained + ", ship -" + lost);
            t.note("refill station on the oxygen tap: suit +" + gained + " O2 = ship -" + lost + " O2 (" + drain + " were missing)");
            frozenTicks = ship.oxygen;
        });
        t.await("  ... the generator runs on the ship's power through the deck's taps and its oxygen reaches the ship through the oxygen tap", () -> {
            var tapO = (OxygenTapBlockEntity) interiors().getBlockEntity(anchor(OdysseyLayout.OXYGEN_TAPS.get(0)));
            var gen = (com.starhaven.machine.OxygenGeneratorBlockEntity) interiors().getBlockEntity(anchor(OdysseyLayout.OXYGEN_TAPS.get(0))
                .relative(OdysseyLayout.OXYGEN_TAPS.get(0).facing()));
            return lowerTapsOut() > 0 && tapO.lastIn() > 0 && gen.status() == com.starhaven.machine.OxygenGeneratorBlockEntity.Status.RUNNING;
        }, 400, () -> {
            var tapO = (OxygenTapBlockEntity) interiors().getBlockEntity(anchor(OdysseyLayout.OXYGEN_TAPS.get(0)));
            t.note("lower-deck power taps out " + lowerTapsOut() + " E/t to the deck grid (the generator among its machines); oxygen tap in "
                + tapO.lastIn() + " O2/s from it; " + tapO.statusLine().getString());
        });

        t.run("!a Kestrel in bay 1; bay service refuels it from the ship (fuel conserved exactly)", () -> {
            ServerLevel in = interiors();
            bay1 = Odysseys.bays(t.server, ship).get(0);
            var k = ModEntities.KESTREL.create(in);
            Vec3 park = Docks.park(bay1.pos, bay1.facing, ShipClass.KESTREL);
            k.moveTo(park.x, park.y, park.z, Docks.parkYaw(bay1.facing), 0);
            k.setCustomName(net.minecraft.network.chat.Component.literal("Scout"));
            in.addFreshEntity(k);
            kestrel = k;
            kestrelId = k.getUUID();
            check(Docks.shuttleAt(in, bay1) == k, "the Kestrel sits on bay 1's pad");
            t.moveTo(b, in, bay1.pos.getX() - 1.5, bay1.pos.getY(), bay1.pos.getZ() + 3.5, 90);
            Panels.act(b, Panels.DOCK, posRef(bay1.pos, null), "service", "");
            check(ship.bayService.contains(1), "the crewmate switched bay 1's service on");
            fuelBefore = ship.fuel + k.fuel();
            t.note("harness: Kestrel 'Scout' created in bay 1 with empty tanks (in play: flown in or built); ship fuel " + ship.fuel);
        });
        t.await("  ... 300 fuel in the Kestrel from the ship (10 a second)", () -> kestrel.fuel() >= 300, 900, () -> {
            check(ship.fuel + kestrel.fuel() == fuelBefore, "fuel conserved: ship " + ship.fuel + " + Kestrel " + kestrel.fuel() + " = " + fuelBefore);
            check(kestrel.oxygen() > 0, "the cabin took air too: " + kestrel.oxygen());
            Panels.act(b, Panels.DOCK, posRef(bay1.pos, null), "service", "");
            check(!ship.bayService.contains(1), "service off");
            t.note("bay service: Kestrel fuel " + kestrel.fuel() + ", cabin air " + kestrel.oxygen() + "; ship fuel " + ship.fuel);
        });

        // ---------------------------------------------------------------- the journey to the Moon's orbit
        t.run("!bridge: the crewmate may not fly; the owner plots lunar orbit, reads the departure check and departs", () -> {
            t.moveTo(a, interiors(), anchor(OdysseyLayout.HELM).getX() + 0.5, anchor(OdysseyLayout.HELM).getY(), anchor(OdysseyLayout.HELM).getZ() + 2.5, 180);
            check(Odysseys.launch(t.server, ship, Planets.LUNAR_ORBIT, b, true) != null && ship.state == VesselRecord.State.LANDED, "crew cannot start a journey");
            Panels.act(a, OdysseyPanels.KIND, ref(ship, OdysseyPanels.BRIDGE), "plot", "lunar_orbit");
            var check = Odysseys.check(t.server, ship, Planets.LUNAR_ORBIT, a);
            check(check.problem() == null && check.aboard().size() == 2 && !check.needsConfirm() && check.docked().size() == 1,
                "check: 2 aboard, nobody away, Scout in the hangar: " + check);
            routeFuel = check.route().fuel();
            fuelBefore = ship.fuel;
            Panels.act(a, OdysseyPanels.KIND, ref(ship, OdysseyPanels.BRIDGE), "depart", "lunar_orbit");
            check(ship.state == VesselRecord.State.LAUNCHING && ship.fuel == fuelBefore - routeFuel, "departing; fuel charged once: " + routeFuel);
            check(ship.participants.contains(PILOT_ID) && ship.participants.contains(CREW_ID) && ship.journey == 1, "journey 1 with both");
            t.note("Earth orbit -> lunar orbit: " + routeFuel + " fuel (Odyssey: 3x a shuttle's base), " + check.route().ticks() / 20 + " s at test speed");
        });
        t.await("  ... in transit (no hull anywhere)", () -> ship.state == VesselRecord.State.TRANSIT, 300, () -> {
            check(ship.shell == null && ship.dimension.equals(Planets.LUNAR_ORBIT_KEY), "crossing to lunar orbit");
            // both walk around during the journey
            BlockPos hall = Odysseys.world(ship, OdysseyLayout.BOARDING);
            t.moveTo(a, interiors(), hall.getX() + 0.5, hall.getY(), hall.getZ() + 0.5, 0);
            t.moveTo(b, interiors(), anchor(OdysseyLayout.LIFE_SUPPORT).getX() + 0.5, anchor(OdysseyLayout.LIFE_SUPPORT).getY(),
                anchor(OdysseyLayout.LIFE_SUPPORT).getZ() - 2.5, 0);
            check(aboard(a) && aboard(b) && Breathing.air(a) == Breathing.Air.VESSEL, "both walk the decks, breathing the ship's air");
        });
        t.run("the crewmate disconnects mid-journey; the journey goes on with the owner aboard", () -> {
            expect.setProperty("crew.pos", String.valueOf(b.blockPosition().asLong()));
            t.server.getPlayerList().remove(b);
            stateAtDisconnect = ship.stateTicks;
        });
        t.await("  ... 20 ticks", () -> t.waited >= 20, 40, () -> {
            check(ship.stateTicks > stateAtDisconnect, "advancing with the owner online aboard: " + stateAtDisconnect + " -> " + ship.stateTicks);
            t.server.getPlayerList().remove(a);
            stateAtDisconnect = ship.stateTicks;
        });
        t.await("  ... nobody aboard online for 40 ticks: the journey pauses", () -> t.waited >= 40, 60, () -> {
            check(ship.stateTicks == stateAtDisconnect, "paused: " + stateAtDisconnect + " -> " + ship.stateTicks);
            long crewPos = Long.parseLong(expect.getProperty("crew.pos"));
            a = join(PILOT_ID, PILOT_NAME);
            b = join(CREW_ID, CREW_NAME);
            t.pilot = a;
            check(aboard(a) && aboard(b), "both reconnect aboard the same cell: " + a.level().dimension().location() + " " + a.blockPosition());
            check(b.blockPosition().distManhattan(BlockPos.of(crewPos)) <= 2, "the crewmate is where they left: " + b.blockPosition());
        });
        t.await("  ... the journey resumes and arrives in lunar orbit", () -> ship.state == VesselRecord.State.LANDED, 3_000, () -> {
            ServerLevel lunar = t.level(Planets.LUNAR_ORBIT_KEY);
            check(ship.dimension.equals(Planets.LUNAR_ORBIT_KEY) && ship.fuel == fuelBefore - routeFuel, "arrived, no second fuel charge: " + ship.fuel);
            check(lunar.getEntity(ship.shell) instanceof OdysseyEntity, "the hull is in lunar orbit");
            check(lunar.noCollision(Odysseys.hullBox(ship.ground, ship.yaw)), "parked on a free point");
            check(advancement(a, "odyssey_first_voyage") && advancement(b, "odyssey_first_voyage") && advancement(a, "odyssey_expedition"),
                "first voyage and the co-operative expedition (both departed together)");
            kestrel = Docks.shuttleAt(interiors(), bay1);   // (the cell was unloaded while nobody was aboard: a fresh instance)
            check(kestrel != null && kestrel.getUUID().equals(kestrelId), "Scout travelled in bay 1");
            t.note("arrived at " + BlockPos.containing(ship.ground) + "; fuel " + ship.fuel + "; air " + ship.oxygen + "; battery " + ship.energy);
        });

        // ---------------------------------------------------------------- Stage 7K: bay to bay, automated (no local flight)
        Dock[] hop = {null};
        int[] hopFuel = {0};
        t.run("!7K: the owner hops Scout from bay 1 to another bay (Navigation, Surface: a pad trip, automated docking)", () -> {
            ServerLevel in = interiors();
            kestrel = Docks.shuttleAt(in, bay1);
            t.moveTo(a, in, kestrel.getX() + 3.5, kestrel.getY(), kestrel.getZ(), 90);
            kestrel.interact(a, InteractionHand.MAIN_HAND);
            check(a.getVehicle() == kestrel, "seated");
            CompoundTag nref = new CompoundTag();
            nref.putInt("ship", kestrel.getId());
            CompoundTag nav = Panels.build(a, Panels.NAV, nref);
            check(nav.contains("local") && nav.getCompound("local").getBoolean("hangar"), "Navigation has a Surface tab in the hangar");
            CompoundTag pick = null;
            StringBuilder seen = new StringBuilder();
            for (Tag x : nav.getCompound("local").getList("pads", Tag.TAG_COMPOUND)) {
                CompoundTag o = (CompoundTag) x;
                seen.append(o.getString("name")).append(o.contains("problem") ? " (" + o.getString("problem") + ") " : " ");
                if (pick == null && !o.contains("problem")) pick = o;
            }
            check(pick != null, "another free bay is a pad trip: " + seen);
            hop[0] = SpaceData.get(t.server).dock(Destination.decode(pick.getString("dest")).dock());
            hopFuel[0] = kestrel.fuel();
            t.note("bays from bay 1: " + seen.toString().trim() + "; hopping to " + pick.getString("name") + " (" + pick.getInt("fuel") + " fuel)");
            Panels.act(a, Panels.NAV, nref, "launch", pick.getString("dest"));
            check(kestrel.departing(), "counting down in the hangar");
        });
        t.await("  ... Scout docks on the other bay by itself", () -> a.getVehicle() instanceof SkylarkEntity s && s.level().dimension().equals(Planets.INTERIORS_KEY)
            && s.state() == SkylarkEntity.State.LANDED && s.dockedAt() == hop[0].id, 2_400, () -> {
            kestrel = (SkylarkEntity) a.getVehicle();
            check(kestrel.getUUID().equals(kestrelId) && Docks.shuttleAt(interiors(), hop[0]) == kestrel, "Scout on " + hop[0].name);
            check(aboard(a) || a.getVehicle() == kestrel, "still in the Odyssey");
            t.note("bay hop: " + (hopFuel[0] - kestrel.fuel()) + " fuel");
        });
        t.run("!7K: and back to bay 1 the same way", () -> {
            CompoundTag nref = new CompoundTag();
            nref.putInt("ship", kestrel.getId());
            Panels.act(a, Panels.NAV, nref, "launch", Destination.dock(bay1, Planets.LUNAR_ORBIT).encode());
            check(kestrel.departing(), "counting down");
        });
        t.await("  ... Scout back in bay 1", () -> a.getVehicle() instanceof SkylarkEntity s && s.level().dimension().equals(Planets.INTERIORS_KEY)
            && s.state() == SkylarkEntity.State.LANDED && s.dockedAt() == bay1.id, 2_400, () -> {
            a.stopRiding();
            check(Docks.shuttleAt(interiors(), bay1) != null, "Scout in bay 1 again");
        });

        // ---------------------------------------------------------------- the shuttle expedition
        t.run("!the owner takes Scout from bay 1 to the Moon's surface", () -> {
            ServerLevel in = interiors();
            kestrel = Docks.shuttleAt(in, bay1);
            t.moveTo(a, in, kestrel.getX() + 3.5, kestrel.getY(), kestrel.getZ(), 90);
            kestrel.interact(a, InteractionHand.MAIN_HAND);
            check(a.getVehicle() == kestrel, "seated");
            CompoundTag nref = new CompoundTag();
            nref.putInt("ship", kestrel.getId());
            CompoundTag nav = Panels.build(a, Panels.NAV, nref);
            check(nav.getString("here").equals("lunar_orbit"), "the hangar is in lunar orbit: " + nav.getString("here"));
            CompoundTag moon = null;
            for (Tag x : nav.getList("options", Tag.TAG_COMPOUND)) {
                CompoundTag o = (CompoundTag) x;
                if (o.getString("planet").equals("moon") && o.getString("kind").equals("SURFACE")) moon = o;
            }
            check(moon != null && !moon.contains("problem"), "the Moon is reachable from the bay: " + (moon == null ? "-" : moon.getString("problem")));
            fuelBefore = kestrel.fuel();
            Panels.act(a, Panels.NAV, nref, "launch", Destination.surface(Planets.MOON).encode());
            check(kestrel.departing(), "counting down in the bay");
            check(!ship.away.containsKey(kestrelId), "still in its bay during the countdown (7K: it leaves at ignition)");
            t.note("Scout launches with " + fuelBefore + " fuel; route " + moon.getInt("fuel"));
        });
        t.await("  ... ignition: Scout lifts off through the open hangar field; the carrier tracks it as away", () ->
            a.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LAUNCHING, 400, () ->
            check(ship.away.containsKey(kestrelId), "the carrier tracks Scout as away"));
        t.await("  ... Scout lands on the Moon", () -> a.getVehicle() instanceof SkylarkEntity s && s.level().dimension().equals(Planets.MOON_KEY)
            && s.state() == SkylarkEntity.State.LANDED, 3_000, () -> {
            kestrel = (SkylarkEntity) a.getVehicle();
            check(kestrel.getUUID().equals(kestrelId), "the same shuttle (one copy)");
            check(ship.away.get(kestrelId) != null && ship.away.get(kestrelId).where().equals("moon"), "the bridge knows where it is: " + ship.away.get(kestrelId));
            var c = Odysseys.check(t.server, ship, Planets.EARTH_ORBIT, b);
            check(c.needsConfirm() && c.shuttlesAway().size() == 1 && !c.crewAway().isEmpty(), "departure check now asks for confirmation (owner and Scout away)");
            check(Odysseys.launch(t.server, ship, Planets.EARTH_ORBIT, a, false) != null, "and without it nothing departs");
            t.note("landed at " + kestrel.blockPosition() + "; check lists " + c.crewAway() + " and " + c.shuttlesAway());
        });
        t.run("!explore and collect: regolith into Scout's hold", () -> {
            ServerLevel moon = t.moon();
            a.stopRiding();
            BlockPos at = kestrel.blockPosition().offset(6, 0, 0);
            int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) - 1;
            BlockPos ground = new BlockPos(at.getX(), y, at.getZ());
            t.moveTo(a, moon, ground.getX() + 0.5, y + 1, ground.getZ() + 1.5, 180);
            give(a, Items.IRON_PICKAXE, 1);
            WorldSelfTest.hold(a, Items.IRON_PICKAXE);
            String what = moon.getBlockState(ground).getBlock().getDescriptionId();
            var drops = WorldSelfTest.mine(a, ground);
            check(!drops.isEmpty(), "mined " + what);
            for (ItemStack s : drops) {
                WorldSelfTest.take(a, s.getItem(), s.getCount());
                check(kestrel.cargo().addItem(s.copy()).isEmpty(), "stowed in the hold");
                cargoCount += s.getCount();
            }
            kestrel.cargo().addItem(new ItemStack(ModItems.LUNAR_REGOLITH, 16));
            cargoCount += 16;
            expect.setProperty("cargo.item", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(drops.get(0).getItem()).toString());
            t.note("collected " + drops + " (+16 regolith handed over as the rest of a day's digging)");
        });
        t.run("!back to the Odyssey: 'Odyssey Aurora · Bay 1' in Scout's navigation", () -> {
            t.moveTo(a, t.moon(), kestrel.getX() + 3.5, kestrel.getY(), kestrel.getZ(), 90);
            kestrel.interact(a, InteractionHand.MAIN_HAND);
            check(a.getVehicle() == kestrel, "seated again");
            CompoundTag nref = new CompoundTag();
            nref.putInt("ship", kestrel.getId());
            CompoundTag nav = Panels.build(a, Panels.NAV, nref);
            String dest = null;
            for (Tag x : nav.getList("options", Tag.TAG_COMPOUND)) {
                CompoundTag o = (CompoundTag) x;
                if (Destination.decode(o.getString("dest")).dock() == bay1.id) {
                    check(o.getString("planet").equals("lunar_orbit") && !o.contains("problem"), "bay 1 listed in lunar orbit, free: " + o.getString("problem"));
                    dest = o.getString("dest");
                }
            }
            check(dest != null, "the Odyssey's bay is a destination");
            Panels.act(a, Panels.NAV, nref, "launch", dest);
            check(kestrel.departing(), "lifting off from the Moon");
        });
        t.await("  ... Scout descends into bay 1 (assisted docking)", () -> a.getVehicle() instanceof SkylarkEntity s
            && s.level().dimension().equals(Planets.INTERIORS_KEY) && s.state() == SkylarkEntity.State.LANDED && s.dockedAt() == bay1.id, 3_000, () -> {
            kestrel = (SkylarkEntity) a.getVehicle();
            check(kestrel.getUUID().equals(kestrelId) && Docks.shuttleAt(interiors(), bay1) == kestrel, "Scout in bay 1");
            check(!ship.away.containsKey(kestrelId), "home: no longer away");
            check(advancement(a, "odyssey_shuttle_docked"), "advancement: docked at the Odyssey");
            int n = 0;
            for (int i = 0; i < kestrel.cargo().getContainerSize(); i++) n += kestrel.cargo().getItem(i).getCount();
            check(n == cargoCount, "cargo intact: " + n + " of " + cargoCount);
            a.stopRiding();
            check(aboard(a), "the owner steps out in the hangar, aboard");
            t.note("docked; Scout fuel " + kestrel.fuel() + " (" + (fuelBefore - kestrel.fuel()) + " used down and back)");
        });
        t.run("!unload, refuel from the ship and return fuel (conservation)", () -> {
            int moved = 0;
            for (int i = 0; i < kestrel.cargo().getContainerSize(); i++) {
                ItemStack s = kestrel.cargo().removeItemNoUpdate(i);
                moved += s.getCount();
                a.getInventory().placeItemBackInInventory(s);
            }
            check(moved == cargoCount, "unloaded " + moved);
            t.moveTo(b, interiors(), bay1.pos.getX() - 1.5, bay1.pos.getY(), bay1.pos.getZ() + 3.5, 90);
            Panels.act(b, Panels.DOCK, posRef(bay1.pos, null), "service", "");
            fuelBefore = ship.fuel + kestrel.fuel();
            frozenTicks = kestrel.fuel();
        });
        t.await("  ... refuelled from the ship's reserves", () -> kestrel.fuel() >= frozenTicks + 100, 600, () -> {
            check(ship.fuel + kestrel.fuel() == fuelBefore, "fuel conserved while servicing: " + ship.fuel + " + " + kestrel.fuel() + " = " + fuelBefore);
            Panels.act(b, Panels.DOCK, posRef(bay1.pos, null), "service", "");
            int before = ship.fuel + kestrel.fuel();
            Panels.act(a, Panels.DOCK, posRef(bay1.pos, null), "unload", "");
            check(kestrel.fuel() == 0 && ship.fuel == before, "Scout's fuel returned to the ship's tanks: ship " + ship.fuel);
            t.note("refuel +" + (kestrel.fuel() == 0 ? "(returned)" : "") + "; ship fuel now " + ship.fuel);
        });

        // ---------------------------------------------------------------- berths, lockers, and the journey home (stopped mid-way)
        t.run("!berths: claimed at plaque and bunk, one each; a locker is its claimant's", () -> {
            ServerLevel in = interiors();
            OdysseyLayout.Berth one = OdysseyLayout.BERTHS.get(0), two = OdysseyLayout.BERTHS.get(1);
            BlockPos atPlaque = anchor(one.plaque()).relative(one.plaque().facing());   // on the deck in front of the plaque
            t.moveTo(a, in, atPlaque.getX() + 0.5, ship.cellOrigin().getY() + OdysseyLayout.DECK_FLOOR_Y[1] + 1, atPlaque.getZ() + 0.5, 0);
            a.getInventory().selected = 8;
            a.getInventory().items.set(8, ItemStack.EMPTY);
            use(a, anchor(one.plaque()));
            check(PILOT_ID.equals(ship.berths.get(one.number())) && PILOT_ID.equals(ship.lockers.get(one.number())), "berth " + one.number() + " claimed at its plaque");
            b.getInventory().selected = 8;
            b.getInventory().items.set(8, ItemStack.EMPTY);
            t.moveTo(b, in, anchor(two.bunk()).getX() + 0.5, anchor(two.bunk()).getY() + 1, anchor(two.bunk()).getZ() + 0.5, 0);
            use(b, anchor(two.bunk()));
            check(CREW_ID.equals(ship.berths.get(two.number())), "berth " + two.number() + " claimed on its bunk");
            check(b.getRespawnDimension().equals(Planets.INTERIORS_KEY), "resting set the crewmate's respawn aboard");
            use(b, anchor(one.bunk()));
            check(PILOT_ID.equals(ship.berths.get(one.number())), "someone else's berth stays theirs");
            BlockPos front = anchor(one.locker()).relative(one.locker().facing());   // in front of the locker
            t.moveTo(b, in, front.getX() + 0.5, front.getY(), front.getZ() + 0.5, 0);
            use(b, anchor(one.locker()));
            check(b.containerMenu == b.inventoryMenu, "the owner's locker does not open for the crewmate");
            t.moveTo(a, in, front.getX() + 0.5, front.getY(), front.getZ() + 0.5, 0);
            use(a, anchor(one.locker()));
            check(a.containerMenu != a.inventoryMenu, "it opens for its claimant");
            a.closeContainer();
            // guests cannot build; crew can; system blocks are nobody's to break
            BlockPos spot = Odysseys.world(ship, OdysseyLayout.BOARDING).offset(2, 0, 2);
            give(b, Items.WHITE_WOOL, 1);
            WorldSelfTest.useOn(b, Items.WHITE_WOOL, spot.below(), Direction.UP);
            check(in.getBlockState(spot).is(Blocks.WHITE_WOOL), "crew may build aboard");
            check(!b.gameMode.destroyBlock(anchor(OdysseyLayout.REACTOR)) && in.getBlockState(anchor(OdysseyLayout.REACTOR)).is(OdysseyBlocks.REACTOR), "the reactor cannot be broken");
            expect.setProperty("wool", String.valueOf(spot.asLong()));
        });

        t.run("!the journey home: depart for Earth orbit (Scout docked), stop the server mid-way", () -> {
            t.moveTo(a, interiors(), anchor(OdysseyLayout.HELM).getX() + 0.5, anchor(OdysseyLayout.HELM).getY(), anchor(OdysseyLayout.HELM).getZ() + 2.5, 180);
            var c = Odysseys.check(t.server, ship, Planets.EARTH_ORBIT, a);
            check(c.problem() == null && !c.needsConfirm(), "everyone aboard, Scout home: " + c.problem());
            fuelBefore = ship.fuel;
            routeFuel = c.route().fuel();
            check(Odysseys.launch(t.server, ship, Planets.EARTH_ORBIT, a, false) == null, "departing");
            check(ship.fuel == fuelBefore - routeFuel, "charged once");
        });
        t.await("  ... in transit for a while", () -> ship.state == VesselRecord.State.TRANSIT && ship.stateTicks >= 40, 600, () -> {
            stateAtDisconnect = ship.stateTicks;
            t.server.getPlayerList().remove(a);
            t.server.getPlayerList().remove(b);
            expect.setProperty("vessel", String.valueOf(ship.id));
            expect.setProperty("cell", String.valueOf(ship.cell));
            expect.setProperty("fuel", String.valueOf(ship.fuel));
            expect.setProperty("stateTicks", String.valueOf(ship.stateTicks));
            expect.setProperty("transitTicks", String.valueOf(ship.transitTicks));
            expect.setProperty("journey", String.valueOf(ship.journey));
            expect.setProperty("kestrel", kestrelId.toString());
            expect.setProperty("bay1", String.valueOf(bay1.id));
            expect.setProperty("gen", String.valueOf(anchor(OdysseyLayout.OXYGEN_TAPS.get(0)).relative(OdysseyLayout.OXYGEN_TAPS.get(0).facing()).asLong()));
            expect.setProperty("oldShell.x", String.valueOf(ship.ground.x));
            expect.setProperty("oldShell.z", String.valueOf(ship.ground.z));
            try (Writer w = Files.newBufferedWriter(EXPECT)) {
                expect.store(w, "Stage 6 phase 8 -> 8b");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            for (long c : forced) orbit().setChunkForced(net.minecraft.world.level.ChunkPos.getX(c), net.minecraft.world.level.ChunkPos.getZ(c), false);
            t.note("stopped mid-journey at " + stateAtDisconnect + " of " + ship.transitTicks + " ticks; both players logged out aboard; fuel " + ship.fuel);
        });
    }

    // ================================================================== phase 8b

    void planPhase8b() {
        t.run("!after the restart: the record and the journey state persisted", () -> {
            try (Reader r = Files.newBufferedReader(EXPECT)) {
                expect.load(r);
            } catch (IOException e) {
                throw new AssertionError("no " + EXPECT + " (run phase 8 first)");
            }
            ship = SpaceData.get(t.server).vessel(Integer.parseInt(expect.getProperty("vessel")));
            check(ship != null && ship.name.equals("Aurora") && ship.shipClass == ShipClass.ODYSSEY && ship.cell == Integer.parseInt(expect.getProperty("cell")), "the same ship");
            check(ship.state == VesselRecord.State.TRANSIT && ship.stateTicks == Integer.parseInt(expect.getProperty("stateTicks")),
                "still in transit at tick " + ship.stateTicks);
            check(ship.fuel == Integer.parseInt(expect.getProperty("fuel")) && ship.journey == Integer.parseInt(expect.getProperty("journey")), "fuel and journey unchanged");
            check(PILOT_ID.equals(ship.owner) && ship.role(CREW_ID) == Role.CREW, "roles kept");
            check(PILOT_ID.equals(ship.berths.get(1)) && CREW_ID.equals(ship.berths.get(2)) && PILOT_ID.equals(ship.lockers.get(1)), "berths and lockers kept");
            check(ship.participants.contains(PILOT_ID) && ship.participants.contains(CREW_ID) && ship.away.isEmpty(), "participants kept, nothing away");
            check(Odysseys.bays(t.server, ship).size() == OdysseyLayout.BAYS.size(), "bays registered");
        });
        t.run("!both players reconnect aboard; interior, claims and Scout are where they were", () -> {
            a = join(PILOT_ID, PILOT_NAME);
            b = join(CREW_ID, CREW_NAME);
            t.pilot = a;
            check(aboard(a) && aboard(b), "both wake aboard: " + a.level().dimension().location() + " " + a.blockPosition());
            ServerLevel in = interiors();
            check(in.getBlockState(anchor(OdysseyLayout.HELM)).is(ModBlocks.HELM_CONSOLE) && in.getBlockState(anchor(OdysseyLayout.REACTOR)).is(OdysseyBlocks.REACTOR), "systems in place");
            check(in.getBlockState(BlockPos.of(Long.parseLong(expect.getProperty("wool")))).is(Blocks.WHITE_WOOL), "the crew's own block is still there");
            check(in.getBlockState(BlockPos.of(Long.parseLong(expect.getProperty("gen")))).is(ModBlocks.OXYGEN_GENERATOR), "the generator aboard is still there");
            bay1 = SpaceData.get(t.server).dock(Integer.parseInt(expect.getProperty("bay1")));
            kestrelId = UUID.fromString(expect.getProperty("kestrel"));
            stateAtDisconnect = ship.stateTicks;
        });
        // entities load a moment after their chunk: wait for the hangar's
        t.await("  ... Scout is in bay 1", () -> Docks.shuttleAt(interiors(), bay1) != null, 200, () -> {
            SkylarkEntity s = Docks.shuttleAt(interiors(), bay1);
            check(s.getUUID().equals(kestrelId), "the same Scout: " + s.getUUID());
            t.note("Scout in bay 1 with " + s.fuel() + " fuel; journey at tick " + ship.stateTicks + " of " + ship.transitTicks
                + " (saved at " + expect.getProperty("stateTicks") + ")");
        });
        t.await("  ... the journey resumes with them aboard and arrives in Earth orbit", () -> ship.state == VesselRecord.State.LANDED, 3_000, () -> {
            check(ship.dimension.equals(Planets.EARTH_ORBIT_KEY), "home orbit");
            check(ship.fuel == Integer.parseInt(expect.getProperty("fuel")), "no fuel charged again: " + ship.fuel);
            check(orbit().getEntity(ship.shell) instanceof OdysseyEntity, "the hull is in Earth orbit");
            ServerLevel lunar = t.level(Planets.LUNAR_ORBIT_KEY);
            BlockPos old = BlockPos.containing(Double.parseDouble(expect.getProperty("oldShell.x")), Odysseys.PARK_Y, Double.parseDouble(expect.getProperty("oldShell.z")));
            lunar.getChunk(old);
            check(lunar.getEntitiesOfClass(OdysseyEntity.class, new net.minecraft.world.phys.AABB(old).inflate(80)).isEmpty(), "no stale hull left in lunar orbit");
            SkylarkEntity s = Docks.shuttleAt(interiors(), bay1);
            check(s != null && s.getUUID().equals(kestrelId), "Scout came home in bay 1");
            check(aboard(a) && aboard(b), "both still aboard");
            check(ship.lifeSupportOnline(), "life support still online (the electrolyser keeps a tenth of the battery for the fans): " + ship.energy + " E");
            t.note("arrived home at " + BlockPos.containing(ship.ground) + " with " + ship.fuel + " fuel, " + ship.oxygen + " O2, " + ship.energy + " E");
        });
    }
}
