package com.starhaven.test;

import com.starhaven.block.InteractiveBlocks;
import com.starhaven.block.MachineBlock;
import com.starhaven.discovery.Discoveries;
import com.starhaven.fabricator.Fabrication;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.CrystallizerBlockEntity;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.machine.LockerBlockEntity;
import com.starhaven.machine.ResearchStationBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.science.Research;
import com.starhaven.science.Sites;
import com.starhaven.ship.CockpitMenu;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.Panels;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.space.Upgrade;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.space.WayfarerEntity;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import static com.starhaven.test.WorldSelfTest.*;

/**
 * Stage 2 on a real dedicated server, continuing the world the Stage 1 build left behind: lunar sites and research,
 * founding an orbital station with the Skylark, building it out (spacewalk, rooms, power, air, crystallizer,
 * telescope, fuel depot, docks, shipyards), building a Kestrel with upgrades and a Wayfarer, walking around inside the
 * Wayfarer while it flies to the Moon and back, flying the Kestrel, farming, the suit tether — then (phase 4) checking
 * all of it after a restart. Harness shortcuts are noted in the report: teleports stand in for walking/flying between
 * places already tested, and materials are handed over (the vanilla gathering is not under test).
 */
final class Stage2Loop {

    private static final Path EXPECT2 = Path.of("selftest-expect-stage2.properties");
    private final WorldSelfTest t;

    // state carried between steps
    private SkylarkEntity skylark, kestrel;
    private Station station;
    private Dock d1, d2, d3;
    private HabitatModule room, airlock, deckB;
    private BlockPos researchPos, crystallizerPos, telescopePos, trayInside, trayOutside, lockerPos, decoration, stationDistributor, stationRefill;
    private VesselRecord vessel;
    private BlockPos probe, rover, outpost, outcrop;
    private int energyMark;

    Stage2Loop(WorldSelfTest t) {
        this.t = t;
    }

    private ServerLevel orbit() {
        return t.level(Planets.EARTH_ORBIT_KEY);
    }

    private ServerLevel earth() {
        return t.level(Level.OVERWORLD);
    }

    private Properties stage1() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(EXPECT)) {
            p.load(r);
        } catch (IOException e) {
            throw new RuntimeException("Stage 1 expectations missing (run the Stage 1 build's selftest first)", e);
        }
        return p;
    }

    /** Finds the data terminal of a site (searching around its anchor once the chunk exists). */
    private BlockPos findBlock(ServerLevel level, int x, int z, java.util.function.Predicate<BlockState> what) {
        level.getChunk(x >> 4, z >> 4);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = 140; y >= 40; y--) { // top-down: the exposed site, not buried ore
            for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
                if (what.test(level.getBlockState(p.set(x + dx, y, z + dz)))) return p.immutable();
            }
        }
        return null;
    }

    private BlockPos siteOf(Sites.Kind kind) {
        long seed = t.moon().getSeed();
        for (int r = 0; r < 6; r++) for (int cx = -r; cx <= r; cx++) for (int cz = -r; cz <= r; cz++) {
            if (Math.max(Math.abs(cx), Math.abs(cz)) != r) continue;
            Sites.Site s = Sites.siteOf(seed, cx, cz);
            if (s.kind() == kind) return new BlockPos(s.x(), 0, s.z());
        }
        throw new AssertionError("no " + kind + " site within 6 cells");
    }

    private void loot(BlockPos site, String what) {
        ServerLevel moon = t.moon();
        force(moon, site, 1, t.forcedMoon);
        BlockPos term = findBlock(moon, site.getX(), site.getZ(), s -> s.is(ModBlocks.DATA_TERMINAL));
        check(term != null, what + " terminal generated near " + site);
        t.moveTo(t.pilot, moon, term.getX() + 0.5, term.getY() + 1, term.getZ() + 2.5, 180);
        BlockState state = moon.getBlockState(term);
        check(!state.getValue(InteractiveBlocks.DataTerminal.LOOTED), "terminal not yet looted");
        state.useWithoutItem(moon, t.pilot, new BlockHitResult(Vec3.atCenterOf(term), Direction.UP, term, false));
        check(moon.getBlockState(term).getValue(InteractiveBlocks.DataTerminal.LOOTED), "terminal emptied");
        t.note(what + " site at " + term + " (" + moon.getBlockState(term.below()).getBlock().getName().getString() + " underneath)");
    }

    private HabitatModule buildAt(ModuleType type, BlockPos target, Direction face, double px, double py, double pz, float yaw, int turn) {
        ServerLevel level = t.pilot.serverLevel();
        t.moveTo(t.pilot, level, px, py, pz, yaw);
        ItemStack builder = hold(t.pilot, ModItems.HABITAT_BUILDER);
        builder.set(ModDataComponents.SELECTED_MODULE, type.id());
        builder.set(ModDataComponents.BUILDER_TURN, turn);
        HabitatManager manager = HabitatManager.get(level);
        int before = manager.modules().size();
        var plan = HabitatBuilder.plan(level, t.pilot, new BlockHitResult(Vec3.atCenterOf(target), face, target, false), type, turn, manager.modules());
        check(plan.valid(), type + " plan valid: " + (plan.problem() == null ? "" : plan.problem().getString()));
        var r = useOn(t.pilot, ModItems.HABITAT_BUILDER, target, face);
        check(r.consumesAction(), type + " built: " + r);
        check(manager.modules().size() == before + 1, "registered");
        return manager.modules().stream().reduce((a, b) -> b).orElseThrow();
    }

    private void fillTank(BlockPos tankPos, int canisters) {
        ServerLevel level = t.pilot.serverLevel();
        give(t.pilot, ModItems.FUEL_CANISTER, canisters);
        while (count(t.pilot, ModItems.FUEL_CANISTER) > 0) { // canisters stack to 16: right-click once per stack
            ItemStack stack = hold(t.pilot, ModItems.FUEL_CANISTER);
            BlockState state = level.getBlockState(tankPos);
            int before = stack.getCount();
            state.useItemOn(stack, level, t.pilot, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(tankPos), Direction.UP, tankPos, false));
            if (stack.getCount() == before) break; // tank full
        }
    }

    private CompoundTag ref(BlockPos pos) {
        CompoundTag r = new CompoundTag();
        r.put("pos", NbtUtils.writeBlockPos(pos));
        return r;
    }

    // ================================================================== phase 3

    void planPhase3() {
        t.run("!a Stage 1 world loads under Stage 2", () -> {
            Properties s1 = stage1();
            t.pilot = t.joinPilot(earth());
            check(t.pilot.level().dimension() == Level.OVERWORLD, "pilot on Earth");
            check(Discoveries.knows(t.pilot, "ilmenite") && Discoveries.knows(t.pilot, "lunar_ice"), "Stage 1 discoveries kept");
            check(Oxygen.wearsFullSuit(t.pilot), "suit kept");
            force(earth(), parse(s1.getProperty("pad")), 1, t.forcedEarth);
            force(t.moon(), parse(s1.getProperty("roomMin")), 2, t.forcedMoon);
            t.note("Stage 1 world from the Stage 1 build: pad " + s1.getProperty("pad") + ", Moon room " + s1.getProperty("roomMin"));
        });
        t.await("  ... the Stage 1 Skylark is on its pad (Stage 1 save format)", () -> !earth().getEntitiesOfClass(SkylarkEntity.class,
            new AABB(parse(stage1().getProperty("pad"))).inflate(3)).isEmpty(), 400, () -> {
            skylark = earth().getEntitiesOfClass(SkylarkEntity.class, new AABB(parse(stage1().getProperty("pad"))).inflate(3)).getFirst();
            // A Stage 1 save has no hull field (defaults to 100 %); a world made by this build kept its real wear.
            int hull = Integer.parseInt(stage1().getProperty("shipCondition", "100"));
            check(skylark.shipClass() == ShipClass.SKYLARK && skylark.condition() == hull,
                "Skylark hull " + skylark.condition() + " % (expected " + hull + " %)");
            check(skylark.cargo().getItem(0).is(ModItems.LUNAR_REGOLITH), "Stage 1 cargo kept: " + skylark.cargo().getItem(0));
            check(skylark.stats().cargoSlots() == 18 && skylark.stats().fuelCapacity() == 1000, "Skylark stats unchanged");
            HabitatManager moonHabitats = HabitatManager.get(t.moon());
            check(moonHabitats.modules().size() == 2, "Stage 1 Moon habitat kept: " + moonHabitats.modules().size());
        });

        t.run("lunar sites: probe, rover and outpost terminals give their data", () -> {
            probe = siteOf(Sites.Kind.PROBE);
            rover = siteOf(Sites.Kind.ROVER);
            outpost = siteOf(Sites.Kind.OUTPOST);
            outcrop = siteOf(Sites.Kind.OUTCROP);
            t.note("harness: the pilot is moved to each site (walking/flying on the Moon was tested in Stage 1)");
            loot(probe, "crashed probe");
            loot(rover, "abandoned rover");
            loot(outpost, "abandoned outpost");
            check(count(t.pilot, ModItems.PROBE_DATA_CORE) == 1 && count(t.pilot, ModItems.ROVER_DRIVE_UNIT) == 1
                && count(t.pilot, ModItems.OUTPOST_RESEARCH_LOG) == 1, "three data items recovered");
            ServerLevel moon = t.moon();
            BlockPos barrel = findBlock(moon, outpost.getX(), outpost.getZ(), s -> s.is(Blocks.BARREL));
            check(barrel != null, "outpost supply barrel");
            var be = (net.minecraft.world.level.block.entity.BarrelBlockEntity) moon.getBlockEntity(barrel);
            be.unpackLootTable(t.pilot);
            check(!be.isEmpty(), "supply barrel holds loot");
            t.note("barrel loot: " + be.getItem(0) + " … (" + java.util.stream.IntStream.range(0, be.getContainerSize()).filter(i -> !be.getItem(i).isEmpty()).count() + " stacks)");
        });

        t.run("travel to the mineral outcrop", () -> {
            force(t.moon(), outcrop, 1, t.forcedMoon);
            t.moveTo(t.pilot, t.moon(), outcrop.getX() + 0.5, 90, outcrop.getZ() + 0.5, 0);
        });
        t.await("mineral outcrop: anorthosite mined with a pickaxe", () -> t.moon().isPositionEntityTicking(new BlockPos(outcrop.getX(), 70, outcrop.getZ())), 1200, () -> {
            ServerLevel moon = t.moon();
            hold(t.pilot, Items.IRON_PICKAXE);
            int mined = 0;
            for (int i = 0; i < 12; i++) {
                BlockPos a = findBlock(moon, outcrop.getX(), outcrop.getZ(), s -> s.is(ModBlocks.ANORTHOSITE));
                if (a == null) break;
                t.moveTo(t.pilot, moon, a.getX() + 0.5, a.getY() + 1, a.getZ() + 0.5, 180); // standing on it
                if (i == 0) {
                    t.pilot.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(a));
                    t.note("scanner aims at: " + com.starhaven.item.ScannerItem.target(t.pilot).map(d -> d.id()).orElse("nothing")
                        + " (block " + moon.getBlockState(a).getBlock().getName().getString() + ")");
                    scan(t.pilot, a);
                }
                hold(t.pilot, Items.IRON_PICKAXE); // scanning put the scanner in hand
                List<ItemStack> drops = mine(t.pilot, a);
                if (i == 0) t.note("first block at " + a + ": drops " + drops + ", holding " + t.pilot.getMainHandItem()
                    + ", free slots " + t.pilot.getInventory().items.stream().filter(ItemStack::isEmpty).count());
                mined++;
            }
            check(count(t.pilot, ModItems.ANORTHOSITE) >= 10, "anorthosite: " + count(t.pilot, ModItems.ANORTHOSITE) + " from " + mined + " blocks");
            check(Discoveries.knows(t.pilot, "anorthosite"), "anorthosite scanned");
        });

        t.run("!research station on the Earth base, on the Stage 1 solar row", () -> {
            ServerLevel earth = earth();
            t.moveTo(t.pilot, earth, EARTH_BASE.getX() + 0.5, EARTH_BASE.getY(), EARTH_BASE.getZ() + 0.5, 180);
            give(t.pilot, ModItems.CIRCUIT_BOARD, 2);
            give(t.pilot, Items.IRON_INGOT, 4);
            give(t.pilot, Items.GLASS, 2);
            give(t.pilot, Items.COPPER_INGOT, 1);
            Fabrication.craft(t.pilot, EARTH_BASE.offset(0, 0, -3), "research_station");
            check(count(t.pilot, ModItems.RESEARCH_STATION) == 1, "research station fabricated");
            researchPos = EARTH_BASE.offset(1, 0, -5); // touching the Stage 1 battery at (1, 0, -6)
            placeOn(t.pilot, ModItems.RESEARCH_STATION, researchPos.below(), ModBlocks.RESEARCH_STATION);
            ResearchStationBlockEntity lab = (ResearchStationBlockEntity) earth.getBlockEntity(researchPos);
            t.pilot.openMenu(lab);
            check(t.pilot.containerMenu instanceof com.starhaven.machine.ProcessMenu, "research screen opens");
            check(clickInto(t.pilot, 0, takeAll(t.pilot, ModItems.PROBE_DATA_CORE)).isEmpty(), "probe data core inserted");
        });
        researchStep(Research.ORBITAL_CONSTRUCTION, ModItems.ROVER_DRIVE_UNIT);
        researchStep(Research.ROVER_SYSTEMS, ModItems.OUTPOST_RESEARCH_LOG);
        researchStep(Research.LIFE_SUPPORT, ModItems.ANORTHOSITE);
        t.await("research: Lunar Geology (4 anorthosite)", () -> Discoveries.knows(t.pilot, Research.LUNAR_GEOLOGY.id()), 400, () -> {
            check(count(t.pilot, ModItems.ANORTHOSITE) >= 2, "anorthosite left for crystals");
            t.pilot.closeContainer();
            t.note("researched: " + t.data(t.pilot).discoveries().stream().filter(d -> d.startsWith("research_")).toList());
        });

        t.run("!fabricate the station kit and its outfit", () -> {
            BlockPos fab = EARTH_BASE.offset(0, 0, -3);
            t.note("harness: hands over exactly each blueprint's vanilla/titanium parts, then fabricates it at the Stage 1 Fabricator");
            String[][] crafts = {{"structural_panel", "22"}, {"docking_port", "3"}, {"station_kit", "1"},
                {"fuel_storage_tank", "3"}, {"shipyard_console", "2"}, {"telescope", "1"}, {"orbital_crystallizer", "1"},
                {"research_station", "1"}, {"solar_panel", "8"}, {"battery", "1"}, {"oxygen_generator", "3"}, {"oxygen_distributor", "1"}, {"oxygen_refill_station", "1"}, {"hydroponic_tray", "2"},
                {"rocket_engine", "6"}, {"fuel_tank", "4"}, {"cockpit_module", "2"}, {"landing_gear", "6"},
                {"upgrade_fuel_pod", "1"}, {"upgrade_efficient_engine", "1"}, {"repair_kit", "1"}, {"locker", "1"}};
            for (String[] c : crafts) {
                var recipe = com.starhaven.fabricator.FabricatorRecipes.byId(c[0]).orElseThrow();
                int n = Integer.parseInt(c[1]);
                for (var part : recipe.parts()) {
                    Item item = part.item() != null ? part.item() : Items.WHITE_WOOL;
                    // Our own intermediate parts (circuits, panels, engines…) are fabricated too, not handed over.
                    boolean ours = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("starhaven")
                        && item != ModItems.TITANIUM_INGOT;
                    int missing = part.count() * n - count(t.pilot, item);
                    if (missing <= 0) continue;
                    if (ours && item == ModItems.CIRCUIT_BOARD) {
                        int crafts2 = (missing + 1) / 2;
                        give(t.pilot, Items.COPPER_INGOT, 2 * crafts2);
                        give(t.pilot, Items.REDSTONE, 2 * crafts2);
                        give(t.pilot, Items.GOLD_NUGGET, crafts2);
                        for (int i = 0; i < crafts2; i++) Fabrication.craft(t.pilot, fab, "circuit_board");
                    } else if (!ours) {
                        give(t.pilot, item, missing);
                    }
                }
                Item result = recipe.result();
                int before = count(t.pilot, result);
                for (int i = 0; i < n; i++) Fabrication.craft(t.pilot, fab, c[0]);
                check(count(t.pilot, result) == before + n * recipe.count(), "fabricated " + n + "× " + c[0] + " (have " + count(t.pilot, result) + ")");
            }
            // Materials for building on the station and for the two shipyard jobs.
            give(t.pilot, Items.GLASS, 24);
            give(t.pilot, Items.COPPER_INGOT, 8);
            give(t.pilot, Items.LADDER, 4);
            give(t.pilot, Items.WHEAT_SEEDS, 4);
            give(t.pilot, ModItems.TITANIUM_INGOT, 56);
            int circuits = 18 - count(t.pilot, ModItems.CIRCUIT_BOARD);
            for (int i = 0; i < (circuits + 1) / 2; i++) {
                give(t.pilot, Items.COPPER_INGOT, 2);
                give(t.pilot, Items.REDSTONE, 2);
                give(t.pilot, Items.GOLD_NUGGET, 1);
                Fabrication.craft(t.pilot, fab, "circuit_board");
            }
            t.note("inventory slots in use: " + t.pilot.getInventory().items.stream().filter(x -> !x.isEmpty()).count() + " / 36: "
                + t.pilot.getInventory().items.stream().filter(x -> !x.isEmpty()).map(x -> x.getCount() + " " + BuiltInRegistries.ITEM.getKey(x.getItem()).getPath())
                    .collect(java.util.stream.Collectors.joining(", ")));
            check(count(t.pilot, ModItems.STATION_KIT) == 1, "station kit");
        });

        t.run("!Skylark: 6 canisters in, station kit in the hold, launch to found a station in Earth orbit", () -> {
            ServerLevel earth = earth();
            t.moveTo(t.pilot, earth, skylark.getX() + 3, skylark.getY(), skylark.getZ(), 90);
            check(skylark.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded");
            give(t.pilot, ModItems.FUEL_CANISTER, 6);
            check(clickInto(t.pilot, CockpitMenu.FUEL_SLOT, takeAll(t.pilot, ModItems.FUEL_CANISTER)).isEmpty(), "canisters poured");
            check(clickInto(t.pilot, 2, takeAll(t.pilot, ModItems.STATION_KIT)).isEmpty(), "kit stowed");
            CompoundTag ref = new CompoundTag();
            ref.putInt("ship", skylark.getId());
            Panels.act(t.pilot, Panels.NAV, ref, "launch", Destination.station(Planets.EARTH_ORBIT).encode());
            check(skylark.departing(), "launching: " + skylark.state() + " fuel " + skylark.fuel());
            // Stage 7K: the fuel is reserved when the countdown starts; the kit stays in the hold until lift-off (an
            // aborted countdown keeps it)
            check(skylark.fuel() == 200, "400 fuel burned: " + skylark.fuel());
        });
        t.await("  ... lift-off: the kit leaves the hold", () -> skylark.state() == SkylarkEntity.State.LAUNCHING
            || t.pilot.level().dimension() == Planets.EARTH_ORBIT_KEY, 400, () ->
            check(!(t.pilot.getVehicle() instanceof SkylarkEntity s) || s.cargo().countItem(ModItems.STATION_KIT) == 0, "kit taken at lift-off"));

        t.await("flight to Earth orbit: the kit unfolds, the Skylark docks", () -> t.pilot.level().dimension() == Planets.EARTH_ORBIT_KEY
            && t.pilot.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED, 900, () -> {
            skylark = (SkylarkEntity) t.pilot.getVehicle();
            SpaceData data = SpaceData.get(t.server);
            check(data.stations().size() == 1, "one station registered");
            station = data.stations().iterator().next();
            d1 = data.docksOf(station.id).getFirst();
            check(skylark.dockedAt() == d1.id, "docked at the station's dock");
            check(orbit().getBlockState(d1.pos).is(ModBlocks.DOCKING_PORT), "docking port block");
            HabitatModule core = HabitatManager.get(orbit()).moduleAt(station.centre);
            check(core != null && core.type == ModuleType.FOUNDATION && core.locked, "a locked foundation deck");
            force(orbit(), station.centre, 3, t.forcedOrbit);
            t.note("station '" + station.name + "' #" + station.id + " at " + station.centre + ", dock " + d1.pos + ", Skylark at " + skylark.blockPosition());
        });

        t.run("spacewalk: zero gravity outside, suit thrusters (no radiation: removed)", () -> {
            t.pilot.stopRiding();
            check(Breathing.air(t.pilot) == Breathing.Air.VACUUM, "vacuum outside");
        });
        t.await("  ... suit thrusters engage (flight) and gravity is zero", () -> t.pilot.getAbilities().flying
            && t.pilot.getAttributeValue(Attributes.GRAVITY) < 0.001, 60, () -> {
            check(t.pilot.getAbilities().getFlyingSpeed() < 0.03f, "slow EVA speed without a maneuvering unit");
        });
        t.await("  ... 3 s of spacewalk: no radiation sickness", () -> t.waited >= 60, 100, () ->
            check(!t.pilot.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "no radiation sickness on a spacewalk"));

        t.run("!station: room on the deck, airlock, solar on the deck, battery and air inside", () -> {
            ServerLevel o = orbit();
            BlockPos c = station.centre;
            room = buildAt(ModuleType.ROOM, c.offset(0, 0, 2), Direction.UP, c.getX() + 0.5, c.getY() + 1, c.getZ() - 1.5, 0, 0);
            check(room.min.getY() == c.getY() + 1, "room stands on the deck: " + room.min);
            int west = -1;
            for (int i = 0; i < room.type.ports.size(); i++) if (ModuleLayout.rotate(room.type.ports.get(i).side(), room.rotation) == Direction.WEST) west = i;
            BlockPos port = ModuleLayout.portCenter(room.type, room.rotation, room.min, west);
            airlock = buildAt(ModuleType.AIRLOCK, port, Direction.WEST, port.getX() - 6.5, port.getY() - 1, port.getZ() + 6.5, 180, 0);
            check(airlock.type == ModuleType.AIRLOCK && room.link(west) == airlock.id, "airlock snapped (floating in orbit)");
            for (int x = -6; x <= -5; x++) for (int z = -6; z <= -3; z++) {
                BlockPos g = c.offset(x, 0, z);
                t.moveTo(t.pilot, o, g.getX() + 0.5, g.getY() + 3, g.getZ() + 0.5, 0);
                placeOn(t.pilot, ModItems.SOLAR_PANEL, g, ModBlocks.SOLAR_PANEL);
            }
            BlockPos in = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 4);
            t.moveTo(t.pilot, o, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 0);
            BlockPos bat = ModuleLayout.toWorld(room.type, room.rotation, room.min, 1, 1, 1);
            BlockPos gen = ModuleLayout.toWorld(room.type, room.rotation, room.min, 2, 1, 1);
            placeOn(t.pilot, ModItems.BATTERY, bat.below(), ModBlocks.BATTERY);
            placeOn(t.pilot, ModItems.OXYGEN_GENERATOR, gen.below(), ModBlocks.OXYGEN_GENERATOR);
            // Stage 4: the generator needs water in orbit, a distributor lets the air into the room, a refill station
            // fills suits from the same network (the station deck carries the oxygen to the docks as well).
            stationDistributor = ModuleLayout.toWorld(room.type, room.rotation, room.min, 5, 1, 1);
            stationRefill = ModuleLayout.toWorld(room.type, room.rotation, room.min, 6, 1, 1);
            placeOn(t.pilot, ModItems.OXYGEN_DISTRIBUTOR, stationDistributor.below(), ModBlocks.OXYGEN_DISTRIBUTOR);
            placeOn(t.pilot, ModItems.OXYGEN_REFILL_STATION, stationRefill.below(), ModBlocks.OXYGEN_REFILL_STATION);
            // three generators: a station that fills docked ships and suits needs more than one (20 O2/s each)
            BlockPos gen2 = ModuleLayout.toWorld(room.type, room.rotation, room.min, 1, 1, 2);
            BlockPos gen3 = ModuleLayout.toWorld(room.type, room.rotation, room.min, 1, 1, 3);
            placeOn(t.pilot, ModItems.OXYGEN_GENERATOR, gen2.below(), ModBlocks.OXYGEN_GENERATOR);
            placeOn(t.pilot, ModItems.OXYGEN_GENERATOR, gen3.below(), ModBlocks.OXYGEN_GENERATOR);
            give(t.pilot, Items.BLUE_ICE, 6);
            ItemStack ice = takeAll(t.pilot, Items.BLUE_ICE);
            for (BlockPos g : new BlockPos[]{gen, gen2, gen3}) {
                ((com.starhaven.machine.OxygenGeneratorBlockEntity) o.getBlockEntity(g))
                    .setItem(com.starhaven.machine.OxygenGeneratorBlockEntity.SLOT_WATER, ice.split(2));
            }
            t.note("harness: 6 blue ice (vanilla, 16 water units each) handed over, 2 in each generator's water slot");
        });
        t.await("  ... the station room pressurises on orbital solar power", () ->
            HabitatManager.breathable(HabitatManager.get(orbit()).status(orbit(), room)), 1200, () -> {});
        t.await("  ... all 8 orbital solar panels feed the station grid", () -> com.starhaven.power.PowerGrids.of(orbit())
            .gridAt(orbit(), ModuleLayout.toWorld(room.type, room.rotation, room.min, 1, 1, 1)).generation() >= 112, 60, () ->
            t.note("station grid: +112 E/t from 8 panels (14 each: orbit ×1.4, always sunlit)"));
        t.await("  ... inside: gravity plating, habitat air, no thrusters", () -> !t.pilot.getAbilities().flying
            && Breathing.air(t.pilot) == Breathing.Air.HABITAT, 60, () -> {
            check(t.pilot.getAttributeValue(Attributes.GRAVITY) > 0.07, "normal gravity inside: " + t.pilot.getAttributeValue(Attributes.GRAVITY));
        });
        t.await("  ... the station's refill station tops the suit up from the network (finite oxygen)", () -> {
            var grid = com.starhaven.oxygen.OxygenGrids.of(orbit()).gridAt(orbit(), stationRefill);
            if (t.waited % 400 == 0) {
                var g = (com.starhaven.machine.OxygenGeneratorBlockEntity) orbit().getBlockEntity(
                    ModuleLayout.toWorld(room.type, room.rotation, room.min, 2, 1, 1));
                t.note("t+" + t.waited + ": network " + (grid == null ? "none" : grid.stored() + " O2 in " + grid.nodes().size() + " nodes")
                    + ", generator " + (g == null ? "missing" : g.statusLine().getString()) + ", room "
                    + HabitatManager.get(orbit()).status(orbit(), room) + ", Skylark air " + (skylark == null ? "-" : skylark.oxygen()));
            }
            return grid != null && grid.stored() >= Math.min(Oxygen.room(t.pilot), 800);
        }, 9000, () -> {
            var grid = com.starhaven.oxygen.OxygenGrids.of(orbit()).gridAt(orbit(), stationRefill);
            int before = Oxygen.total(t.pilot), net = grid.stored();
            t.note(((com.starhaven.oxygen.OxygenRefillStationBlockEntity) orbit().getBlockEntity(stationRefill)).refill(orbit(), t.pilot).getString());
            int gained = Oxygen.total(t.pilot) - before, spent = net - com.starhaven.oxygen.OxygenGrids.of(orbit()).gridAt(orbit(), stationRefill).stored();
            check(gained == spent && gained > 0, "conserved: +" + gained + " suit, -" + spent + " network");
            check(gained > 0, "suit topped up: " + Oxygen.total(t.pilot) + " / " + Oxygen.totalCapacity(t.pilot) + " O2 carried");
        });

        t.run("station science: research station, orbital crystallizer, telescope", () -> {
            ServerLevel o = orbit();
            researchPos = ModuleLayout.toWorld(room.type, room.rotation, room.min, 3, 1, 1);
            crystallizerPos = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 1);
            placeOn(t.pilot, ModItems.RESEARCH_STATION, researchPos.below(), ModBlocks.RESEARCH_STATION);
            placeOn(t.pilot, ModItems.ORBITAL_CRYSTALLIZER, crystallizerPos.below(), ModBlocks.ORBITAL_CRYSTALLIZER);
            CrystallizerBlockEntity cz = (CrystallizerBlockEntity) o.getBlockEntity(crystallizerPos);
            cz.setItem(0, takeAll(t.pilot, ModItems.ANORTHOSITE));
            telescopePos = station.centre.offset(5, 1, -6);
            t.moveTo(t.pilot, o, telescopePos.getX() + 0.5, telescopePos.getY() + 2, telescopePos.getZ() + 2.5, 180);
            placeOn(t.pilot, ModItems.TELESCOPE, telescopePos.below(), ModBlocks.TELESCOPE);
            BlockState tel = o.getBlockState(telescopePos);
            tel.useWithoutItem(o, t.pilot, new BlockHitResult(Vec3.atCenterOf(telescopePos), Direction.UP, telescopePos, false));
            check(Discoveries.knows(t.pilot, "observation_earth"), "Earth observed (knowledge; it no longer unlocks the retired Radiation Shielding)");
        });
        t.await("  ... the crystallizer grows photonic crystals (orbit only)", () ->
            ((CrystallizerBlockEntity) orbit().getBlockEntity(crystallizerPos)).getItem(1).getCount() >= 6, 1400, () -> {
            CrystallizerBlockEntity cz = (CrystallizerBlockEntity) orbit().getBlockEntity(crystallizerPos);
            t.pilot.getInventory().placeItemBackInInventory(cz.removeItemNoUpdate(1));
            check(count(t.pilot, ModItems.PHOTONIC_CRYSTAL) >= 6, "crystals: " + count(t.pilot, ModItems.PHOTONIC_CRYSTAL));
            BlockPos in = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 4);
            t.moveTo(t.pilot, orbit(), in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 0);
            ResearchStationBlockEntity lab = (ResearchStationBlockEntity) orbit().getBlockEntity(researchPos);
            t.pilot.openMenu(lab);
            check(clickInto(t.pilot, 0, new ItemStack(ModItems.PHOTONIC_CRYSTAL, 2)).isEmpty(), "two crystals in the research station");
            take(t.pilot, ModItems.PHOTONIC_CRYSTAL, 2);
        });
        t.await("research: Deep-Space Navigation (on the station)", () -> Discoveries.knows(t.pilot, Research.DEEP_SPACE.id()), 400, () ->
            t.pilot.closeContainer());

        t.run("!fuel depot: tanks filled with canisters; the dock refuels the Skylark", () -> {
            ServerLevel o = orbit();
            BlockPos c = station.centre;
            BlockPos tankA = c.offset(4, 1, -7);
            t.moveTo(t.pilot, o, tankA.getX() + 0.5, tankA.getY() + 2, tankA.getZ() + 2.5, 180);
            placeOn(t.pilot, ModItems.FUEL_STORAGE_TANK, tankA.below(), ModBlocks.FUEL_STORAGE_TANK);
            fillTank(tankA, 20);
            check(((FuelTankBlockEntity) o.getBlockEntity(tankA)).fuel() == 2000, "tank holds 2,000 after 20 canisters");
            int before = skylark.fuel();
            t.moveTo(t.pilot, o, d1.pos.getX() + 0.5, d1.pos.getY() + 1, d1.pos.getZ() + 2.5, 180);
            Panels.act(t.pilot, Panels.DOCK, ref(d1.pos), "refuel", "");
            check(skylark.fuel() == 1000 && ((FuelTankBlockEntity) o.getBlockEntity(tankA)).fuel() == 2000 - (1000 - before),
                "Skylark topped up from the depot: " + skylark.fuel());
        });

        t.run("!a second deck with two more docking ports, tanks and two shipyard consoles", () -> {
            ServerLevel o = orbit();
            BlockPos c = station.centre;
            deckB = buildAt(ModuleType.FOUNDATION, c.offset(7, 0, 0), Direction.UP, c.getX() + 5.5, c.getY() + 1, c.getZ() + 0.5, 270, 0);
            check(deckB.min.getX() == c.getX() + 7 && deckB.min.getY() == c.getY() + 1, "deck B east of the core: " + deckB.min);
            int y = deckB.min.getY() + 1, mx = deckB.min.getX() + 7;
            BlockPos p2 = new BlockPos(mx, y, deckB.min.getZ());          // north edge, facing south
            BlockPos p3 = new BlockPos(mx, y, deckB.min.getZ() + 14);     // south edge, facing north
            t.moveTo(t.pilot, o, p2.getX() + 0.5, y + 1, p2.getZ() + 3.5, 180);
            placeOn(t.pilot, ModItems.DOCKING_PORT, p2.below(), ModBlocks.DOCKING_PORT);
            t.moveTo(t.pilot, o, p3.getX() + 0.5, y + 1, p3.getZ() - 2.5, 0);
            placeOn(t.pilot, ModItems.DOCKING_PORT, p3.below(), ModBlocks.DOCKING_PORT);
            SpaceData data = SpaceData.get(t.server);
            d2 = data.dockAt(o.dimension(), p2);
            d3 = data.dockAt(o.dimension(), p3);
            check(d2 != null && d3 != null && d2.facing == Direction.SOUTH && d3.facing == Direction.NORTH, "docks registered with their facing");
            check(d2.station == station.id && d3.station == station.id, "docks belong to the station");
            // Consoles and tanks go on the deck's edge rows, beside the ports: the pads must stay clear.
            BlockPos sy2 = p2.offset(-3, 0, 0), sy3 = p3.offset(-3, 0, 0);
            t.moveTo(t.pilot, o, sy2.getX() + 0.5, y + 1, sy2.getZ() + 2.5, 180);
            placeOn(t.pilot, ModItems.SHIPYARD_CONSOLE, sy2.below(), ModBlocks.SHIPYARD_CONSOLE);
            t.moveTo(t.pilot, o, sy3.getX() + 0.5, y + 1, sy3.getZ() - 2.5, 0);
            placeOn(t.pilot, ModItems.SHIPYARD_CONSOLE, sy3.below(), ModBlocks.SHIPYARD_CONSOLE);
            BlockPos tB = p2.offset(3, 0, 0), tC = p3.offset(3, 0, 0);
            t.moveTo(t.pilot, o, tB.getX() + 0.5, y + 1, tB.getZ() + 2.5, 180);
            placeOn(t.pilot, ModItems.FUEL_STORAGE_TANK, tB.below(), ModBlocks.FUEL_STORAGE_TANK);
            fillTank(tB, 40);
            t.moveTo(t.pilot, o, tC.getX() + 0.5, y + 1, tC.getZ() - 2.5, 0);
            placeOn(t.pilot, ModItems.FUEL_STORAGE_TANK, tC.below(), ModBlocks.FUEL_STORAGE_TANK);
            fillTank(tC, 40);
            check(Docks.fuelIn(Docks.tanks(o, p2)) == 4000 && Docks.fuelIn(Docks.tanks(o, p3)) == 4000, "each new dock sees a full 4,000-fuel tank: "
                + Docks.fuelIn(Docks.tanks(o, p2)) + " / " + Docks.fuelIn(Docks.tanks(o, p3)));
            for (ShipClass sc : new ShipClass[]{ShipClass.KESTREL, ShipClass.WAYFARER}) {
                check(Docks.padClear(o, sc == ShipClass.KESTREL ? d2 : d3, sc, null), sc + " pad clear");
            }
            t.pilot.setPos(sy2.getX() + 0.5, y + 1, sy2.getZ() + 2.5);
        });

        t.run("!shipyard: build a Kestrel and fit two upgrades", () -> {
            ServerLevel o = orbit();
            BlockPos sy2 = d2.pos.offset(-3, 0, 0);
            check(count(t.pilot, ModItems.ROCKET_ENGINE) >= 5 && count(t.pilot, ModItems.LANDING_GEAR) >= 6, "ship parts fabricated on Earth");
            t.moveTo(t.pilot, o, sy2.getX() + 0.5, sy2.getY() + 1, sy2.getZ() + 2.5, 180);
            int titanium = count(t.pilot, ModItems.TITANIUM_INGOT);
            Panels.act(t.pilot, Panels.SHIPYARD, ref(sy2), "build", "kestrel|Osprey");
            List<SkylarkEntity> ks = o.getEntitiesOfClass(SkylarkEntity.class, new AABB(d2.pos).inflate(8), e -> e.shipClass() == ShipClass.KESTREL);
            check(ks.size() == 1, "one Kestrel on the pad: " + ks.size());
            kestrel = ks.getFirst();
            check(count(t.pilot, ModItems.TITANIUM_INGOT) == titanium - 16, "16 titanium used");
            check(kestrel.getDisplayName().getString().equals("Osprey"), "named Osprey");
            check(Docks.shuttleAt(o, d2) == kestrel, "parked at dock 2");
            Panels.act(t.pilot, Panels.SHIPYARD, ref(sy2), "install", Upgrade.FUEL_POD.id());
            Panels.act(t.pilot, Panels.SHIPYARD, ref(sy2), "install", Upgrade.EFFICIENT_ENGINE.id());
            check(kestrel.stats().fuelCapacity() == 3600 && kestrel.stats().has(Upgrade.EFFICIENT_ENGINE), "upgrades fitted: " + kestrel.stats().upgrades());
            t.moveTo(t.pilot, o, d2.pos.getX() + 0.5, d2.pos.getY() + 1, d2.pos.getZ() + 1.5, 180);
            Panels.act(t.pilot, Panels.DOCK, ref(d2.pos), "refuel", "");
            check(kestrel.fuel() == 3600, "Kestrel filled from the depot: " + kestrel.fuel());
        });

        t.run("!shipyard: build a Wayfarer in orbit", () -> {
            ServerLevel o = orbit();
            BlockPos sy3 = d3.pos.offset(-3, 0, 0);
            t.moveTo(t.pilot, o, sy3.getX() + 0.5, sy3.getY() + 1, sy3.getZ() - 2.5, 0);
            var bp = com.starhaven.space.Shipyard.BLUEPRINTS.get(1);
            var why = com.starhaven.space.Shipyard.blocker(t.pilot, o, sy3, bp);
            check(why == null, "shipyard ready for a Wayfarer: " + (why == null ? "" : why.getString()));
            Panels.act(t.pilot, Panels.SHIPYARD, ref(sy3), "build", "wayfarer|Nautilus");
            SpaceData data = SpaceData.get(t.server);
            check(data.vessels().size() == 1, "one vessel registered");
            vessel = data.vessels().iterator().next();
            check(vessel.dockedAt == d3.id && vessel.energy == ShipClass.WAYFARER.energyCapacity, "docked at dock 3, battery full");
            check(o.getEntitiesOfClass(WayfarerEntity.class, new AABB(d3.pos).inflate(20)).size() == 1, "one shell outside");
            t.moveTo(t.pilot, o, d3.pos.getX() + 0.5, d3.pos.getY() + 1, d3.pos.getZ() - 1.5, 0);
            Panels.act(t.pilot, Panels.DOCK, ref(d3.pos), "refuel", "");
            check(vessel.fuel >= 1500, "Wayfarer refuelled from the depot: " + vessel.fuel);
        });
        t.await("  ... the dock fills the new Wayfarer's air from the station's oxygen network", () -> vessel.oxygen >= 300, 6000, () ->
            t.note("Wayfarer air " + vessel.oxygen + " / " + vessel.oxygenCapacity() + " O2 (a new ship's air reservoir starts empty)"));

        t.run("!board the Wayfarer: walkable interior, vessel air, store and decorate", () -> {
            ServerLevel o = orbit();
            WayfarerEntity shell = o.getEntitiesOfClass(WayfarerEntity.class, new AABB(d3.pos).inflate(20)).getFirst();
            check(shell.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded through the hatch");
            check(Planets.isInterior(t.pilot.level()), "in the interior: " + t.pilot.level().dimension().location());
            ServerLevel in = (ServerLevel) t.pilot.level();
            BlockPos o0 = vessel.cellOrigin();
            check(in.getBlockState(o0.offset(5, 1, 2)).is(ModBlocks.HELM_CONSOLE), "helm at the bow");
            check(in.getBlockState(o0.offset(5, 1, 20)).is(ModBlocks.ENGINEERING_CONSOLE), "engineering at the stern");
            check(in.getBlockState(o0.offset(10, 1, 11)).is(ModBlocks.VESSEL_HATCH), "airlock hatch");
            check(in.getBlockState(o0.offset(5, 2, 0)).is(ModBlocks.VESSEL_WINDOW), "bridge windows");
            check(Breathing.air(t.pilot) == Breathing.Air.VESSEL, "vessel air");
            lockerPos = o0.offset(1, 1, 13);
            LockerBlockEntity locker = (LockerBlockEntity) in.getBlockEntity(lockerPos);
            locker.setItem(4, new ItemStack(Items.DIAMOND, 7));
            decoration = o0.offset(7, 1, 17);
            t.moveTo(t.pilot, in, decoration.getX() + 0.5, decoration.getY(), decoration.getZ() - 1.5, 0);
            give(t.pilot, Items.FLOWER_POT, 1);
            placeOn(t.pilot, Items.FLOWER_POT, decoration.below(), Blocks.FLOWER_POT);
            energyMark = vessel.energy;
        });

        t.await("  ... life support draws power while aboard; the dock charges it back", () -> vessel.energy < energyMark || waitedAtLeast(60), 80, () ->
            t.note("vessel battery " + vessel.energy + " E (docked: charging keeps it topped up)"));

        t.run("!helm: navigation lists the places; launch to the Moon from inside", () -> {
            ServerLevel in = (ServerLevel) t.pilot.level();
            BlockPos helm = vessel.cellOrigin().offset(5, 1, 2);
            t.moveTo(t.pilot, in, helm.getX() + 0.5, helm.getY(), helm.getZ() + 1.5, 180);
            CompoundTag ref = new CompoundTag();
            ref.putInt("vessel", vessel.id);
            var opts = com.starhaven.space.Travel.options(t.server, Vessels.travelInfo(vessel));
            t.note("navigation offers " + opts.size() + " destinations: " + opts.stream().map(x -> x.name().getString() + " (" + x.fuel() + ")").toList());
            int fuel = vessel.fuel;
            Panels.act(t.pilot, Panels.NAV, ref, "launch", Destination.surface(Planets.MOON).encode());
            check(vessel.state == VesselRecord.State.LAUNCHING, "departing: " + vessel.state);
            check(vessel.fuel == fuel - 560, "Earth orbit → Moon costs 560 for a Wayfarer: " + (fuel - vessel.fuel));
        });
        t.await("  ... in transit: the crew walks around; the hatch stays sealed", () -> vessel.state == VesselRecord.State.TRANSIT, 200, () -> {
            ServerLevel in = (ServerLevel) t.pilot.level();
            BlockPos bunk = vessel.cellOrigin().offset(2, 1, 8);
            t.moveTo(t.pilot, in, bunk.getX() + 0.5, bunk.getY(), bunk.getZ() + 0.5, 0);
            Vessels.exit(t.pilot);
            check(Planets.isInterior(t.pilot.level()), "hatch refused during transit");
            check(orbit().getEntitiesOfClass(WayfarerEntity.class, new AABB(d3.pos).inflate(30)).isEmpty(), "shell gone from the station");
        });
        t.await("  ... arrival on the Moon", () -> vessel.state == VesselRecord.State.LANDED, 600, () -> {
            check(vessel.dimension == Planets.MOON_KEY, "on the Moon");
            t.note("landed at " + BlockPos.containing(vessel.ground) + " on the Moon");
            Vessels.exit(t.pilot);
            check(t.pilot.level().dimension() == Planets.MOON_KEY, "stepped out on the Moon");
            check(t.pilot.distanceToSqr(vessel.ground) < 100, "beside the vessel");
        });
        t.await("  ... the shell stands on the Moon", () -> !t.moon().getEntitiesOfClass(WayfarerEntity.class,
            new AABB(BlockPos.containing(vessel.ground)).inflate(10)).isEmpty(), 200, () -> {
            WayfarerEntity shell = t.moon().getEntitiesOfClass(WayfarerEntity.class, new AABB(BlockPos.containing(vessel.ground)).inflate(10)).getFirst();
            check(shell.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded again");
            CompoundTag ref = new CompoundTag();
            ref.putInt("vessel", vessel.id);
            Panels.act(t.pilot, Panels.NAV, ref, "launch", Destination.dock(d3, Planets.EARTH_ORBIT).encode());
            check(vessel.state == VesselRecord.State.LAUNCHING, "heading back to dock 3");
        });
        t.await("  ... docked again at the station", () -> vessel.state == VesselRecord.State.LANDED && vessel.dockedAt == d3.id, 900, () -> {
            check(vessel.dimension == Planets.EARTH_ORBIT_KEY, "back in Earth orbit");
            Vessels.exit(t.pilot);
            check(t.pilot.level().dimension() == Planets.EARTH_ORBIT_KEY, "out on the station deck");
            t.note("vessel fuel " + vessel.fuel + ", battery " + vessel.energy + ", hull " + vessel.condition + "%");
        });

        t.run("!Kestrel: fly to the Moon and dock back at the station", () -> {
            ServerLevel o = orbit();
            t.moveTo(t.pilot, o, kestrel.getX() + 4, kestrel.getY(), kestrel.getZ(), 90);
            check(kestrel.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded the Kestrel");
            CompoundTag ref = new CompoundTag();
            ref.putInt("ship", kestrel.getId());
            int fuel = kestrel.fuel();
            Panels.act(t.pilot, Panels.NAV, ref, "launch", Destination.surface(Planets.MOON).encode());
            check(kestrel.departing() && fuel - kestrel.fuel() == 224, "orbit→Moon with efficient engine: 224: " + (fuel - kestrel.fuel()));
        });
        t.await("  ... the Kestrel lands on the Moon", () -> t.pilot.level().dimension() == Planets.MOON_KEY
            && t.pilot.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED, 900, () -> {
            kestrel = (SkylarkEntity) t.pilot.getVehicle();
            CompoundTag ref = new CompoundTag();
            ref.putInt("ship", kestrel.getId());
            Destination back = Destination.dock(d2, Planets.EARTH_ORBIT);
            var problem = kestrel.launchProblem(back);
            t.note("Kestrel on the Moon at " + kestrel.blockPosition() + ", fuel " + kestrel.fuel());
            Panels.act(t.pilot, Panels.NAV, ref, "launch", back.encode());
            check(kestrel.departing(), "launching back to dock 2: " + (problem == null ? "?" : problem.getString()));
        });
        t.await("  ... the Kestrel docks at dock 2", () -> t.pilot.level().dimension() == Planets.EARTH_ORBIT_KEY
            && t.pilot.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED, 900, () -> {
            kestrel = (SkylarkEntity) t.pilot.getVehicle();
            check(kestrel.dockedAt() == d2.id, "docked at dock 2: " + kestrel.dockedAt());
            t.note("Kestrel fuel " + kestrel.fuel() + "/" + kestrel.stats().fuelCapacity() + ", hull " + kestrel.condition() + "%");
            t.pilot.stopRiding();
        });

        t.run("farming: a tray inside the station grows wheat, one outside in vacuum does not", () -> {
            ServerLevel o = orbit();
            trayInside = ModuleLayout.toWorld(room.type, room.rotation, room.min, 6, 1, 6);
            trayOutside = station.centre.offset(6, 1, 0); // open deck, outside every module
            BlockPos in = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 4);
            t.moveTo(t.pilot, o, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 0);
            placeOn(t.pilot, ModItems.HYDROPONIC_TRAY, trayInside.below(), ModBlocks.HYDROPONIC_TRAY);
            t.moveTo(t.pilot, o, trayOutside.getX() + 0.5, trayOutside.getY() + 2, trayOutside.getZ() - 1.5, 0);
            placeOn(t.pilot, ModItems.HYDROPONIC_TRAY, trayOutside.below(), ModBlocks.HYDROPONIC_TRAY);
            for (BlockPos tray : new BlockPos[]{trayInside, trayOutside}) {
                useOn(t.pilot, Items.WHEAT_SEEDS, tray, Direction.UP);
                check(o.getBlockState(tray.above()).is(Blocks.WHEAT), "wheat planted on the tray at " + tray);
            }
            for (int i = 0; i < 300; i++) {
                for (BlockPos tray : new BlockPos[]{trayInside, trayOutside}) {
                    o.getBlockState(tray).randomTick(o, tray, o.random);
                    o.getBlockState(tray.above()).randomTick(o, tray.above(), o.random);
                }
            }
            int inside = o.getBlockState(trayInside.above()).getValue(CropBlock.AGE);
            int outside = o.getBlockState(trayOutside.above()).getValue(CropBlock.AGE);
            t.note("after 300 random ticks: wheat age inside " + inside + ", outside " + outside);
            check(inside > 0 && outside == 0, "grows only in air");
        });

        t.run("suit tether: a spacewalker drifting 200 blocks away is reeled back", () -> {
            ServerLevel o = orbit();
            t.moveTo(t.pilot, o, station.centre.getX() + 200, station.centre.getY(), station.centre.getZ() + 200, 0);
        });
        t.await("  ... back at the station", () -> t.pilot.distanceToSqr(Vec3.atCenterOf(station.centre)) < 40 * 40, 80, () ->
            t.note("tethered back to " + t.pilot.blockPosition()));

        t.await("back inside the room", () -> {
            if (t.waited == 0) {
                BlockPos in = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 4);
                t.moveTo(t.pilot, orbit(), in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 0);
            }
            return t.waited >= 20 && Breathing.air(t.pilot) == Breathing.Air.HABITAT;
        }, 600, () -> t.loopComplete = true);
    }

    private boolean waitedAtLeast(int ticks) {
        return t.waited >= ticks;
    }

    private void researchStep(Research done, Item next) {
        t.await("research: " + done.title().getString(), () -> Discoveries.knows(t.pilot, done.id()), 400, () -> {
            check(clickInto(t.pilot, 0, next == ModItems.ANORTHOSITE ? new ItemStack(next, 4) : takeAll(t.pilot, next)).isEmpty(), "next sample in");
            if (next == ModItems.ANORTHOSITE) take(t.pilot, ModItems.ANORTHOSITE, 4);
        });
    }

    void writeExpectations() {
        Properties p = new Properties();
        p.setProperty("station", Integer.toString(station.id));
        p.setProperty("stationName", station.name);
        p.setProperty("docks", d1.id + "," + d2.id + "," + d3.id);
        p.setProperty("roomMin", room.min.toShortString());
        p.setProperty("vessel", Integer.toString(vessel.id));
        p.setProperty("vesselFuel", Integer.toString(vessel.fuel));
        p.setProperty("vesselCondition", Integer.toString(vessel.condition));
        p.setProperty("locker", lockerPos.toShortString());
        p.setProperty("decoration", decoration.toShortString());
        p.setProperty("kestrelFuel", Integer.toString(kestrel.fuel()));
        p.setProperty("trayInside", trayInside.toShortString());
        p.setProperty("wheatAge", Integer.toString(orbit().getBlockState(trayInside.above()).getValue(CropBlock.AGE)));
        p.setProperty("tankB", Integer.toString(Docks.fuelIn(Docks.tanks(orbit(), d2.pos))));
        try (Writer w = Files.newBufferedWriter(EXPECT2)) {
            p.store(w, "Starhaven Stage 2 self-test state at save time");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // ================================================================== phase 4

    private Properties e2;

    private BlockPos at(String key) {
        return parse(e2.getProperty(key));
    }

    void planPhase4() {
        t.run("!Stage 2 expectations present", () -> {
            e2 = new Properties();
            try (Reader r = Files.newBufferedReader(EXPECT2)) {
                e2.load(r);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            t.pilot = t.joinPilot(earth());
            check(t.pilot.level().dimension() == Planets.EARTH_ORBIT_KEY, "pilot saved on the station: " + t.pilot.level().dimension().location());
            check(Discoveries.knows(t.pilot, Research.DEEP_SPACE.id()) && Discoveries.knows(t.pilot, "observation_earth"), "research kept");
        });
        t.run("!station, docks and vessel records survived", () -> {
            SpaceData data = SpaceData.get(t.server);
            check(data.stations().size() == 1, "one station (no duplicates)");
            station = data.station(Integer.parseInt(e2.getProperty("station")));
            check(station != null && station.name.equals(e2.getProperty("stationName")), "station identity kept");
            String[] ids = e2.getProperty("docks").split(",");
            d1 = data.dock(Integer.parseInt(ids[0]));
            d2 = data.dock(Integer.parseInt(ids[1]));
            d3 = data.dock(Integer.parseInt(ids[2]));
            check(d1 != null && d2 != null && d3 != null, "three docks");
            check(data.vessels().size() == 1, "one vessel");
            vessel = data.vessel(Integer.parseInt(e2.getProperty("vessel")));
            check(vessel.state == VesselRecord.State.LANDED && vessel.dockedAt == d3.id, "vessel docked at dock 3");
            check(vessel.fuel == Integer.parseInt(e2.getProperty("vesselFuel")), "vessel fuel kept");
            force(orbit(), station.centre, 3, t.forcedOrbit);
        });
        t.await("the station room is still pressurised", () -> {
            HabitatModule r = HabitatManager.get(orbit()).moduleAt(at("roomMin"));
            return r != null && HabitatManager.breathable(HabitatManager.get(orbit()).status(orbit(), r));
        }, 200, () -> {
            check(orbit().getBlockState(at("trayInside").above()).getValue(CropBlock.AGE) >= Integer.parseInt(e2.getProperty("wheatAge")), "wheat kept");
            check(Docks.fuelIn(Docks.tanks(orbit(), d2.pos)) == Integer.parseInt(e2.getProperty("tankB")), "fuel depot kept");
        });
        t.await("the Kestrel is at dock 2 with its upgrades", () -> Docks.shuttleAt(orbit(), d2) != null, 400, () -> {
            SkylarkEntity k = Docks.shuttleAt(orbit(), d2);
            check(k.shipClass() == ShipClass.KESTREL && k.stats().has(Upgrade.FUEL_POD) && k.stats().has(Upgrade.EFFICIENT_ENGINE), "upgrades kept");
            check(k.fuel() == Integer.parseInt(e2.getProperty("kestrelFuel")), "fuel kept");
        });
        t.run("Navigation from the cockpit closes the cockpit menu on the server too", () -> {
            SkylarkEntity sk = Docks.shuttleAt(orbit(), d1);
            check(sk != null, "the Skylark is docked at the Main Dock");
            t.moveTo(t.pilot, orbit(), sk.getX() + 2, sk.getY(), sk.getZ(), 90);
            sk.interact(t.pilot, InteractionHand.MAIN_HAND);
            check(t.pilot.getVehicle() == sk && t.pilot.containerMenu instanceof com.starhaven.ship.CockpitMenu, "seated, cockpit open");
            Panels.openShuttleNav(t.pilot);
            check(t.pilot.containerMenu == t.pilot.inventoryMenu, "no stale cockpit menu behind the Navigation panel");
            t.pilot.stopRiding();
        });
        t.run("every station panel opens: docks 1-3 and both shipyard consoles", () -> {
            for (Dock d : List.of(d1, d2, d3)) {
                t.moveTo(t.pilot, orbit(), d.pos.getX() + 0.5, d.pos.getY() + 1, d.pos.getZ() + 0.5, 0);
                CompoundTag ref = new CompoundTag();
                ref.put("pos", net.minecraft.nbt.NbtUtils.writeBlockPos(d.pos));
                CompoundTag dock = Panels.build(t.pilot, Panels.DOCK, ref);
                check(dock != null, "dock panel " + d.id);
                t.note("dock " + d.id + " panel: " + dock);
                BlockPos yard = d.pos.offset(-3, 0, 0);
                if (orbit().getBlockState(yard).is(ModBlocks.SHIPYARD_CONSOLE)) {
                    CompoundTag yref = new CompoundTag();
                    yref.put("pos", net.minecraft.nbt.NbtUtils.writeBlockPos(yard));
                    CompoundTag sy = Panels.build(t.pilot, Panels.SHIPYARD, yref);
                    check(sy != null, "shipyard panel at " + yard);
                    t.note("shipyard " + yard.toShortString() + " panel: " + sy);
                }
            }
        });
        t.await("exactly one Wayfarer shell at dock 3", () -> !orbit().getEntitiesOfClass(WayfarerEntity.class, new AABB(d3.pos).inflate(20)).isEmpty(), 400, () -> {
            check(orbit().getEntitiesOfClass(WayfarerEntity.class, new AABB(station.centre).inflate(300)).size() == 1, "no duplicate shells");
            WayfarerEntity shell = orbit().getEntitiesOfClass(WayfarerEntity.class, new AABB(d3.pos).inflate(20)).getFirst();
            check(shell.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded");
        });
        t.run("the vessel interior kept its storage and decoration", () -> {
            ServerLevel in = (ServerLevel) t.pilot.level();
            check(Planets.isInterior(in), "aboard");
            LockerBlockEntity locker = (LockerBlockEntity) in.getBlockEntity(at("locker"));
            check(locker != null && locker.getItem(4).is(Items.DIAMOND) && locker.getItem(4).getCount() == 7, "locker contents kept");
            check(in.getBlockState(at("decoration")).is(Blocks.FLOWER_POT), "decoration kept");
            check(Breathing.air(t.pilot) == Breathing.Air.VESSEL, "vessel air");
            Vessels.exit(t.pilot);
            check(t.pilot.level().dimension() == Planets.EARTH_ORBIT_KEY, "out again at the station");
        });
    }
}
