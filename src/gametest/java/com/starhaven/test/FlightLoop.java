package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.survival.Oxygen;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.LocalTrips;
import com.starhaven.ship.Maneuvering;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Panels;
import com.starhaven.space.SpaceData;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Stage 7K on a real dedicated server ({@code -Dstarhaven.selftest=flight}, then {@code flightb} after a restart; fresh
 * world in build/selftestflight, port 25761). Two players in a Kestrel (pilot and passenger) with cargo: establish a
 * pad at its Docking Port, ground maneuver, an aborted countdown, a landing-pad trip, then an orbital repositioning that
 * the server is stopped in the middle of. After the restart both rejoin, the crossing resumes, the ship lands on safe
 * ground in the other region, and a pad trip takes it back to the pad. Fuel, cargo, cabin air and passengers are
 * checked at every step.
 */
final class FlightLoop {

    static final UUID PILOT_ID = UUID.fromString("5a7a7e00-0000-4000-8000-00000000f7e1"), CREW_ID = UUID.fromString("5a7a7e00-0000-4000-8000-00000000f7e2");
    static final String PILOT_NAME = "flight-pilot", CREW_NAME = "flight-crew";
    private static final Path STATE = Path.of("flight-expect.properties");

    private final WorldSelfTest t;
    private final Set<Long> forced = new HashSet<>();
    private ServerPlayer a, b;
    private BlockPos home, port;
    private int fuelBefore, airBefore, padId;

    FlightLoop(WorldSelfTest t) {
        this.t = t;
    }

    private ServerPlayer join(UUID id, String name) {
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

    private ServerLevel earth() {
        return t.server.overworld();
    }

    /** A 11×11 stone platform at the surface around (x, z); returns the block on it at the centre. */
    private BlockPos platform(int x, int z) {
        ServerLevel l = earth();
        WorldSelfTest.force(l, new BlockPos(x, 64, z), 2, forced);
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            l.setBlockAndUpdate(new BlockPos(x + dx, y - 1, z + dz), Blocks.STONE.defaultBlockState());
            for (int dy = 0; dy < 12; dy++) l.setBlockAndUpdate(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState());
        }
        return new BlockPos(x, y, z);
    }

    /** The ship whoever of the two is aboard sits in (it is a new entity after every dimension change). */
    private SkylarkEntity ship() {
        for (ServerPlayer p : new ServerPlayer[]{a, b}) if (p != null && p.getVehicle() instanceof SkylarkEntity s) return s;
        return null;
    }

    private static CompoundTag shipRef(SkylarkEntity s) {
        CompoundTag r = new CompoundTag();
        r.putInt("ship", s.getId());
        return r;
    }

    private int diamonds(SkylarkEntity s) {
        int n = 0;
        for (int i = 0; i < s.cargo().getContainerSize(); i++) if (s.cargo().getItem(i).is(net.minecraft.world.item.Items.DIAMOND)) n += s.cargo().getItem(i).getCount();
        return n;
    }

    private void bothAboard(String when) {
        SkylarkEntity s = ship();
        WorldSelfTest.check(s != null && a.getVehicle() == s && b.getVehicle() == s, when + ": pilot and passenger aboard");
    }

    // ------------------------------------------------------------------ phase "flight"

    void plan() {
        t.run("!harness: two players in spacesuits, a Kestrel with 2,400 fuel and 7 diamonds in the hold, a pad 90 blocks north", () -> {
            a = join(PILOT_ID, PILOT_NAME);
            b = join(CREW_ID, CREW_NAME);
            t.pilot = a;
            suitUp(a);
            suitUp(b);
            home = platform(40, 40);
            BlockPos padGround = platform(40, -50);
            port = padGround.offset(-3, 0, 0);
            earth().setBlockAndUpdate(port, ModBlocks.DOCKING_PORT.defaultBlockState().setValue(com.starhaven.block.MachineBlock.FACING, Direction.EAST));
            SkylarkEntity k = ModEntities.KESTREL.create(earth());
            k.moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0, 0);
            earth().addFreshEntity(k);
            k.setFuel(k.stats().fuelCapacity());
            k.putOxygen(k.oxygenCapacity());
            k.cargo().setItem(0, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
            t.moveTo(a, earth(), home.getX() + 0.5, home.getY(), home.getZ() + 3.5, 0);
            t.moveTo(b, earth(), home.getX() + 0.5, home.getY(), home.getZ() + 3.5, 0);
            t.note("home platform " + home.toShortString() + ", pad port " + port.toShortString() + " (" + (int) Math.sqrt(home.distSqr(port)) + " blocks)");
        });

        t.run("!walk to the pad and establish it as 'North Pad' at its Docking Port", () -> {
            t.moveTo(a, earth(), port.getX() + 0.5, port.getY(), port.getZ() - 2.5, 0);
            var be = (com.starhaven.machine.DockingPortBlockEntity) earth().getBlockEntity(port);
            Dock d = be.ensureRegistered(null);
            padId = d.id;
            CompoundTag ref = new CompoundTag();
            ref.put("pos", NbtUtils.writeBlockPos(port));
            CompoundTag data = Panels.build(a, Panels.DOCK, ref);
            WorldSelfTest.check(data.getBoolean("surface") && !data.getBoolean("established") && !data.contains("establishProblem"), "the pad page: ready to establish");
            Panels.act(a, Panels.DOCK, ref, "establish", "North Pad");
            WorldSelfTest.check(d.establishedFor(a.getUUID()) && d.name.equals("North Pad"), "established and named: " + d.name);
            WorldSelfTest.check(!d.establishedFor(b.getUUID()), "only for the player who was there");
            t.moveTo(a, earth(), home.getX() + 0.5, home.getY(), home.getZ() + 3.5, 0);
        });

        t.await("both board the Kestrel (pilot first)", () -> true, 0, () -> {
            SkylarkEntity k = earth().getEntitiesOfClass(SkylarkEntity.class, new net.minecraft.world.phys.AABB(home).inflate(4)).getFirst();
            WorldSelfTest.check(a.startRiding(k, true) && b.startRiding(k, true), "seated");
            bothAboard("boarding");
            WorldSelfTest.check(k.pilot() == a, "a is the pilot");
        });

        t.run("ground maneuver: G, hold a key, G again (hover low, near the spot, a little fuel)", () -> {
            SkylarkEntity k = ship();
            fuelBefore = k.fuel();
            k.command(b, "maneuver");
            WorldSelfTest.check(k.state() == SkylarkEntity.State.LANDED, "the passenger's key does nothing");
            k.command(a, "maneuver");
            WorldSelfTest.check(k.state() == SkylarkEntity.State.MANEUVER, "maneuvering: " + k.state());
        });
        int[] held = {0};
        t.await("hold W for 4 s (the client resends held keys every few ticks)", () -> {
            if (held[0] % 3 == 0) ship().maneuverInput(a, 1, 0, 0);
            return ++held[0] >= 80;
        }, 100, () -> {});
        t.run("set down again", () -> {
            SkylarkEntity k = ship();
            double up = k.getY() - home.getY();
            WorldSelfTest.check(up > 0.3 && up <= Maneuvering.MAX_HOVER + 1e-6, "a low hover: " + up);
            WorldSelfTest.check(k.position().distanceTo(Vec3.atBottomCenterOf(home)) < Maneuvering.RADIUS, "near the landing spot");
            t.note("hovered " + String.format("%.2f", up) + " m up, moved " + String.format("%.1f", k.position().distanceTo(Vec3.atBottomCenterOf(home))) + " blocks, burned "
                + (fuelBefore - k.fuel()) + " fuel");
            k.command(a, "maneuver");
        });
        t.await("settled", () -> ship() != null && ship().state() == SkylarkEntity.State.LANDED, 400, () -> bothAboard("after the set-down"));

        t.run("countdown aborted with G gives every unit back", () -> {
            SkylarkEntity k = ship();
            fuelBefore = k.fuel();
            CompoundTag nav = Panels.build(a, Panels.NAV, shipRef(k));
            var pads = nav.getCompound("local").getList("pads", Tag.TAG_COMPOUND);
            CompoundTag pad = pads.isEmpty() ? null : (CompoundTag) pads.getFirst();
            WorldSelfTest.check(pad != null && !pad.contains("problem"), "Surface lists North Pad: " + nav.getCompound("local"));
            Panels.act(a, Panels.NAV, shipRef(k), "launch", pad.getString("dest"));
            WorldSelfTest.check(k.state() == SkylarkEntity.State.COUNTDOWN && k.fuel() == fuelBefore - pad.getInt("fuel"), "counting down, fuel held");
            k.command(a, "maneuver");
            WorldSelfTest.check(k.state() == SkylarkEntity.State.LANDED && k.fuel() == fuelBefore, "aborted: " + k.fuel());
        });

        t.run("pad trip to North Pad (Navigation, Surface, Launch)", () -> {
            SkylarkEntity k = ship();
            fuelBefore = k.fuel();
            airBefore = k.oxygen();
            CompoundTag nav = Panels.build(a, Panels.NAV, shipRef(k));
            CompoundTag pad = (CompoundTag) nav.getCompound("local").getList("pads", Tag.TAG_COMPOUND).getFirst();
            t.note("pad trip: " + pad.getInt("blocks") + " blocks, " + pad.getInt("fuel") + " fuel, " + pad.getInt("ticks") / 20 + " s in all");
            Panels.act(a, Panels.NAV, shipRef(k), "launch", pad.getString("dest"));
            WorldSelfTest.check(k.departing(), "counting down");
        });
        t.await("lift-off after the countdown and hold-down", () -> ship() != null && ship().state() == SkylarkEntity.State.LAUNCHING
            && ship().stateTicks() > SkylarkEntity.HOLD_TICKS, 300, () -> bothAboard("lift-off"));
        t.await("crossing", () -> ship() != null && ship().state() == SkylarkEntity.State.TRANSIT, 400, () -> bothAboard("crossing"));
        t.await("landed on North Pad", () -> ship() != null && ship().state() == SkylarkEntity.State.LANDED && ship().level().dimension() == Level.OVERWORLD,
            2400, () -> {
                SkylarkEntity k = ship();
                bothAboard("arrival");
                WorldSelfTest.check(k.dockedAt() == padId, "docked on the pad: " + k.dockedAt());
                int spent = fuelBefore - k.fuel();
                WorldSelfTest.check(spent > 0 && spent < 60, "a pad trip's fuel: " + spent);
                WorldSelfTest.check(diamonds(k) == 7, "cargo kept: " + diamonds(k));
                WorldSelfTest.check(k.oxygen() <= airBefore, "no air made");
                t.note("pad trip done: " + spent + " fuel, docked on North Pad at " + k.blockPosition().toShortString());
            });

        CompoundTag[] wet = {null}, dry = {null};
        t.run("!survey the eight regions 1,000 blocks out (the test looks; the map never says)", () -> {
            SkylarkEntity k = ship();
            CompoundTag nav = Panels.build(a, Panels.NAV, shipRef(k));
            StringBuilder sb = new StringBuilder();
            for (Tag x : nav.getCompound("local").getList("regions", Tag.TAG_COMPOUND)) {
                CompoundTag r = (CompoundTag) x;
                if (r.getInt("dist") != 1000 || r.contains("problem")) continue;
                BlockPos target = new BlockPos(k.getBlockX() + r.getInt("dx"), 0, k.getBlockZ() + r.getInt("dz"));
                boolean ok = LocalTrips.findSite(earth(), target, k.shipClass(), k) != null;
                sb.append(r.getInt("dir")).append(ok ? ":land " : ":none ");
                if (ok && dry[0] == null) dry[0] = r;
                if (!ok && wet[0] == null) wet[0] = r;
            }
            t.note("regions at 1,000 blocks (direction: site) " + sb);
            WorldSelfTest.check(dry[0] != null, "at least one region with ground to land on");
        });
        {
            int[] fuelAt = {0};
            t.run("a region with no safe ground: the countdown runs, then stops at zero on the pad (fuel back)", () -> {
                if (wet[0] == null) { t.note("every region had ground: skipped"); return; }
                SkylarkEntity k = ship();
                fuelAt[0] = k.fuel();
                Panels.act(a, Panels.NAV, shipRef(k), "launch", wet[0].getString("dest"));
                WorldSelfTest.check(k.state() == SkylarkEntity.State.COUNTDOWN, "counting down");
            });
            t.await("called off at zero", () -> wet[0] == null || ship() != null && ship().state() == SkylarkEntity.State.LANDED, 300, () -> {
                if (wet[0] == null) return;
                SkylarkEntity k = ship();
                WorldSelfTest.check(k.fuel() == fuelAt[0] && k.dockedAt() == padId && k.level().dimension() == Level.OVERWORLD, "still on the pad, fuel " + k.fuel());
                bothAboard("after the call-off");
            });
        }

        t.run("orbital repositioning 1,000 blocks (Surface map) - the server stops mid-crossing", () -> {
            SkylarkEntity k = ship();
            fuelBefore = k.fuel();
            CompoundTag region = dry[0];
            t.note("repositioning (direction " + region.getInt("dir") + "): " + region.getInt("fuel") + " fuel, " + region.getInt("ticks") / 20 + " s in all");
            Panels.act(a, Panels.NAV, shipRef(k), "launch", region.getString("dest"));
            WorldSelfTest.check(k.state() == SkylarkEntity.State.COUNTDOWN, "counting down");
            write("fuel", fuelBefore - region.getInt("fuel"));
            write("cost", region.getInt("fuel"));
            write("x", k.getBlockX() + region.getInt("dx"));
            write("z", k.getBlockZ() + region.getInt("dz"));
            write("pad", padId);
        });
        t.await("crossing (then the server stops)", () -> ship() != null && ship().state() == SkylarkEntity.State.TRANSIT && ship().stateTicks() > 20, 600, () -> {
            bothAboard("mid-crossing");
            t.note("stopping the server mid-crossing at lane tick " + ship().stateTicks() + " of " + ship().journeyTicks());
            t.loopComplete = true;
        });
    }

    // ------------------------------------------------------------------ phase "flightb" (after the restart)

    void planAfterRestart() {
        t.run("!the pilot rejoins (the passenger stays away for now)", () -> {
            a = join(PILOT_ID, PILOT_NAME);
            t.pilot = a;
            t.note("a in " + a.level().dimension().location() + " riding " + a.getVehicle());
        });
        t.await("back aboard: the crossing resumes", () -> a.getVehicle() instanceof SkylarkEntity, 200, () -> {
            SkylarkEntity k = (SkylarkEntity) a.getVehicle();
            WorldSelfTest.check(k.state() == SkylarkEntity.State.TRANSIT || k.state() == SkylarkEntity.State.ARRIVING, "under way: " + k.state());
        });
        t.await("landed in the other region", () -> a.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED
            && s.level().dimension() == Level.OVERWORLD, 3000, () -> {
                SkylarkEntity k = (SkylarkEntity) a.getVehicle();
                int x = read("x"), z = read("z");
                double off = Math.hypot(k.getX() - x, k.getZ() - z);
                WorldSelfTest.check(off <= LocalTrips.SITE_SEARCH + 4, "near the point chosen: " + off);
                WorldSelfTest.check(earth().getFluidState(k.blockPosition().below()).isEmpty(), "on dry ground");
                WorldSelfTest.check(com.starhaven.space.Docks.skyClear(earth(), k.position(), k.getYRot(), k.shipClass()), "under open sky");
                WorldSelfTest.check(k.fuel() == read("fuel"), "fuel: exactly the trip's cost, nothing twice: " + k.fuel() + " vs " + read("fuel"));
                WorldSelfTest.check(diamonds(k) == 7, "cargo kept");
                t.note("repositioned to " + k.blockPosition().toShortString() + " (" + String.format("%.0f", off) + " blocks from the point), cost " + read("cost"));
            });
        t.run("!the passenger logs in after the ship has left the lane", () -> {
            b = join(CREW_ID, CREW_NAME);
            t.note("b in " + b.level().dimension().location() + " at " + b.blockPosition().toShortString());
        });
        t.await("nobody is left in the lane: the passenger is put down beside the ship", () -> b.level().dimension() == Level.OVERWORLD, 200, () -> {
            SkylarkEntity k = (SkylarkEntity) a.getVehicle();
            double d = b.position().distanceTo(k.position());
            WorldSelfTest.check(d < 12, "beside the ship: " + String.format("%.1f", d));
            WorldSelfTest.check(b.getHealth() == b.getMaxHealth(), "unhurt: " + b.getHealth());
            t.note("passenger put down " + String.format("%.1f", d) + " blocks from the ship");
            WorldSelfTest.check(b.startRiding(k, true), "and boards again");
            bothAboard("reunited");
        });
        t.run("pad trip home to North Pad from the far region", () -> {
            SkylarkEntity k = ship();
            fuelBefore = k.fuel();
            CompoundTag nav = Panels.build(a, Panels.NAV, shipRef(k));
            var pads = nav.getCompound("local").getList("pads", Tag.TAG_COMPOUND);
            WorldSelfTest.check(!pads.isEmpty(), "North Pad is still listed after the restart");
            CompoundTag pad = (CompoundTag) pads.getFirst();
            WorldSelfTest.check(!pad.contains("problem"), "open: " + pad.getString("problem"));
            t.note("pad trip back: " + pad.getInt("blocks") + " blocks, " + pad.getInt("fuel") + " fuel");
            Panels.act(a, Panels.NAV, shipRef(k), "launch", pad.getString("dest"));
        });
        t.await("docked on North Pad again", () -> ship() != null && ship().state() == SkylarkEntity.State.LANDED && ship().level().dimension() == Level.OVERWORLD
            && ship().dockedAt() >= 0, 3000, () -> {
                SkylarkEntity k = ship();
                bothAboard("home");
                WorldSelfTest.check(k.dockedAt() == read("pad"), "the pad: " + k.dockedAt());
                WorldSelfTest.check(diamonds(k) == 7, "cargo kept");
                t.note("back on North Pad; fuel " + fuelBefore + " -> " + k.fuel());
            });
        t.run("passenger can step out once landed", () -> {
            b.stopRiding();
            WorldSelfTest.check(b.getVehicle() == null, "stepped out");
            WorldSelfTest.check(b.startRiding(ship(), true), "and back in for the trip to the Moon");
        });
        derelicts();
    }

    // ------------------------------------------------------------------ the 7C derelicts, reached without local flight

    private BlockPos barrel;

    private ServerLevel lunarOrbit() {
        return t.server.getLevel(Planets.LUNAR_ORBIT_KEY);
    }

    /**
     * Both journey to the lunar orbit (founding a station there: an orbit is reached at a dock), reposition 300 blocks
     * south in the orbit (wrecks never drift near the station slots), and a real Stage 7C wreck (the orbit's own
     * configured feature) drifts 70 blocks away. Coming within sight records it; Navigation's Surface tab then lists
     * it, and a short hop parks the Kestrel beside it (the trip's fuel, both aboard, cargo kept).
     */
    private void derelicts() {
        t.run("journey from North Pad to the lunar orbit, founding a station there (Navigation, Sol)", () -> {
            SkylarkEntity k = ship();
            k.setFuel(k.stats().fuelCapacity());   // harness: tanks topped up and a station kit for the Moon's orbit
            k.cargo().setItem(1, new ItemStack(ModItems.STATION_KIT));
            Destination to = Destination.station(Planets.LUNAR_ORBIT);
            var why = k.launchProblem(to);
            WorldSelfTest.check(why == null, "the lunar orbit is reachable: " + (why == null ? "" : why.getString()));
            Panels.act(a, Panels.NAV, shipRef(k), "launch", to.encode());
            WorldSelfTest.check(k.departing(), "counting down: " + k.state());
        });
        t.await("arrived in the lunar orbit", () -> ship() != null && ship().state() == SkylarkEntity.State.LANDED
            && ship().level().dimension() == Planets.LUNAR_ORBIT_KEY, 6000, () -> {
                bothAboard("in the lunar orbit");
                SkylarkEntity k = ship();
                CompoundTag nav = Panels.build(a, Panels.NAV, shipRef(k));
                WorldSelfTest.check(nav.contains("local") && nav.getCompound("local").getList("wrecks", Tag.TAG_COMPOUND).isEmpty(),
                    "no derelict listed before one is sighted");
                t.note("docked at the new station at " + k.blockPosition().toShortString() + ", fuel " + k.fuel());
            });
        t.run("reposition 300 blocks south in the orbit (Surface map: station-keeping elsewhere)", () -> {
            SkylarkEntity k = ship();
            fuelBefore = k.fuel();
            CompoundTag nav = Panels.build(a, Panels.NAV, shipRef(k));
            CompoundTag pick = null;
            for (Tag x : nav.getCompound("local").getList("regions", Tag.TAG_COMPOUND)) {
                CompoundTag r = (CompoundTag) x;
                if (r.getInt("dir") == 4 && r.getInt("dist") == 300) pick = r;
            }
            WorldSelfTest.check(pick != null && !pick.contains("problem"), "300 blocks south is open: " + (pick == null ? "-" : pick.getString("problem")));
            t.note("orbit repositioning: " + pick.getInt("fuel") + " fuel, " + pick.getInt("ticks") / 20 + " s in all");
            Panels.act(a, Panels.NAV, shipRef(k), "launch", pick.getString("dest"));
            WorldSelfTest.check(k.state() == SkylarkEntity.State.COUNTDOWN, "counting down");
        });
        t.await("keeping station 300 blocks south", () -> ship() != null && ship().state() == SkylarkEntity.State.LANDED
            && ship().level().dimension() == Planets.LUNAR_ORBIT_KEY && ship().dockedAt() < 0, 3000, () -> {
                SkylarkEntity k = ship();
                bothAboard("repositioned in orbit");
                t.note("keeping station at " + k.blockPosition().toShortString() + ", fuel " + fuelBefore + " -> " + k.fuel());
            });
        t.run("!harness: a real lunar-orbit wreck (its configured feature) 70 blocks away", () -> {
            SkylarkEntity k = ship();
            ServerLevel orbit = lunarOrbit();
            BlockPos origin = k.blockPosition().offset(70, 0, 8);
            var feature = orbit.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
                .get(com.starhaven.Starhaven.id("wreck_lunar_orbit"));
            WorldSelfTest.check(feature != null && feature.place(orbit, orbit.getChunkSource().getGenerator(),
                net.minecraft.util.RandomSource.create(11), origin), "wreck placed");
            for (var be : orbit.getChunkAt(origin).getBlockEntities().values()) {
                if (be instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity && com.starhaven.ship.Derelicts.isWreck(orbit, be.getBlockPos())) barrel = be.getBlockPos();
            }
            WorldSelfTest.check(barrel != null, "its salvage barrel");
            t.note("wreck at " + barrel.toShortString() + ", " + (int) Math.sqrt(barrel.distSqr(k.blockPosition())) + " blocks from the ship");
        });
        t.await("sighted: both aboard know it (every 2 s, within 96 blocks)", () -> {
            var w = SpaceData.get(t.server).wreckAt(Planets.LUNAR_ORBIT_KEY, barrel);
            return w != null && w.seenBy(a.getUUID()) && w.seenBy(b.getUUID());
        }, 200, () -> {});
        int[] cost = {0};
        t.run("hop to the derelict (Navigation, Surface: the wreck list)", () -> {
            SkylarkEntity k = ship();
            fuelBefore = k.fuel();
            CompoundTag nav = Panels.build(a, Panels.NAV, shipRef(k));
            var wrecks = nav.getCompound("local").getList("wrecks", Tag.TAG_COMPOUND);
            int id = SpaceData.get(t.server).wreckAt(Planets.LUNAR_ORBIT_KEY, barrel).id;
            CompoundTag w = null;
            StringBuilder listed = new StringBuilder();
            for (Tag x : wrecks) {
                CompoundTag o = (CompoundTag) x;
                listed.append(o.getString("name")).append(" ").append(o.getInt("blocks")).append(" b; ");
                if (Destination.decode(o.getString("dest")).wreck() == id) w = o;
            }
            t.note("derelicts listed (natural ones sighted on arrival too): " + listed);
            WorldSelfTest.check(w != null, "the wreck 70 blocks away is listed");
            WorldSelfTest.check(w.getString("kind").equals("WRECK") && !w.contains("problem"), "open: " + w.getString("problem"));
            cost[0] = w.getInt("fuel");
            t.note("derelict hop: " + w.getInt("blocks") + " blocks, " + cost[0] + " fuel, " + w.getInt("ticks") / 20 + " s in all");
            Panels.act(a, Panels.NAV, shipRef(k), "launch", w.getString("dest"));
            WorldSelfTest.check(k.state() == SkylarkEntity.State.COUNTDOWN, "counting down");
        });
        t.await("crossing to the derelict", () -> ship() != null && ship().state() == SkylarkEntity.State.TRANSIT, 400, () -> bothAboard("hop"));
        t.await("keeping station beside the derelict", () -> ship() != null && ship().state() == SkylarkEntity.State.LANDED
            && ship().level().dimension() == Planets.LUNAR_ORBIT_KEY, 2400, () -> {
                SkylarkEntity k = ship();
                bothAboard("beside the derelict");
                double off = Math.hypot(k.getX() - (barrel.getX() + 0.5), k.getZ() - (barrel.getZ() + 0.5));
                WorldSelfTest.check(off >= 10 && off <= 28 && Math.abs(k.getY() - barrel.getY()) <= 3, "beside it: " + String.format("%.1f", off)
                    + " blocks, height " + String.format("%.1f", k.getY() - barrel.getY()));
                WorldSelfTest.check(lunarOrbit().noCollision(k, k.getBoundingBox().deflate(0.05)), "not inside the wreck");
                WorldSelfTest.check(fuelBefore - k.fuel() == cost[0], "the hop's fuel, nothing more: " + (fuelBefore - k.fuel()));
                WorldSelfTest.check(diamonds(k) == 7, "cargo kept");
                t.note("parked " + String.format("%.1f", off) + " blocks from the wreck; spacewalk distance within the ship tether ("
                    + com.starhaven.survival.SurvivalTicker.SHIP_TETHER_RANGE + ")");
            });
    }

    private static void write(String key, int value) {
        try {
            java.util.Properties p = new java.util.Properties();
            if (Files.exists(STATE)) try (var in = Files.newInputStream(STATE)) { p.load(in); }
            p.setProperty(key, String.valueOf(value));
            try (var out = Files.newOutputStream(STATE)) { p.store(out, "Stage 7K flight self-test"); }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int read(String key) {
        try (var in = Files.newInputStream(STATE)) {
            java.util.Properties p = new java.util.Properties();
            p.load(in);
            return Integer.parseInt(p.getProperty(key));
        } catch (Exception e) {
            throw new IllegalStateException("no " + key + " from phase 'flight': " + e);
        }
    }
}
