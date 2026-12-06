package com.starhaven.test;

import com.starhaven.block.InteractiveBlocks.DataTerminal;
import com.starhaven.block.InteractiveBlocks.SiteKind;
import com.starhaven.destination.AsteroidDrillBlockEntity;
import com.starhaven.destination.DestinationSites;
import com.starhaven.destination.MethaneHarvesterBlockEntity;
import com.starhaven.discovery.Discoveries;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.science.Research;
import com.starhaven.science.Sites;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Panels;
import com.starhaven.space.Upgrade;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.Suits;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static com.starhaven.test.WorldSelfTest.check;
import static com.starhaven.test.WorldSelfTest.count;
import static com.starhaven.test.WorldSelfTest.force;
import static com.starhaven.test.WorldSelfTest.give;

/**
 * Stage 4 on a real server: one Kestrel flies the grand tour — Earth → Mercury → Venus → the asteroid belt → Jupiter
 * orbit (new station) → Europa → Saturn orbit (new station) → Titan → Enceladus — through the navigation computer's
 * real launch path. At every stop: the ground and biome are the place's own, the hazards act (heat, pressure; no
 * radiation since it was removed), and that place's abandoned site exists with its data terminal. The machines run where they
 * belong (asteroid drill, methane harvester), Europa has an ocean under the ice, and Enceladus its geysers.
 *
 * <p>Harness shortcuts, reported in the log: the pilot starts with research, a suit, full tanks and the Kestrel; the
 * Kestrel's upgrades are swapped and its tanks filled between legs (a player does this at a Shipyard Console and a
 * fuel depot); batteries next to the machines are pre-charged.
 */
final class Stage4Loop {

    private final WorldSelfTest t;
    private SkylarkEntity ship;
    private final Set<Long> forced = new HashSet<>();
    private BlockPos ground;
    private int healthBefore, oxygenBefore;

    Stage4Loop(WorldSelfTest t) {
        this.t = t;
    }

    private static final BlockPos PAD = new BlockPos(1000, 200, 1040);

    void planPhase7() {
        t.run("!harness: pilot, research, suit and an upgraded Kestrel on an Earth pad", () -> {
            ServerLevel earth = t.level(Level.OVERWORLD);
            force(earth, PAD, 2, forced);
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) earth.setBlockAndUpdate(PAD.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            for (int x = -6; x <= 6; x++) for (int y = 0; y < 8; y++) for (int z = -6; z <= 6; z++) earth.setBlockAndUpdate(PAD.offset(x, y, z), Blocks.AIR.defaultBlockState());
            t.pilot = t.joinPilot(earth);
            t.pilot.getInventory().clearContent();
            t.pilot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            t.pilot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            t.pilot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            t.pilot.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (Research r : new Research[]{Research.DEEP_SPACE, Research.ORBITAL_CONSTRUCTION, Research.ROVER_SYSTEMS}) {
                Discoveries.unlock(t.pilot, r.id());
            }
            for (int i = 0; i < 3; i++) {
                ItemStack tank = new ItemStack(ModItems.HIGH_CAPACITY_OXYGEN_TANK);
                Oxygen.setStored(tank, Oxygen.capacity(tank));
                t.pilot.getInventory().add(tank);
            }
            ship = ModEntities.KESTREL.create(earth);
            ship.moveTo(PAD.getX() + 0.5, PAD.getY(), PAD.getZ() + 0.5, 0, 0);
            earth.addFreshEntity(ship);
            ship.cargo().setItem(0, new ItemStack(ModItems.STATION_KIT));
            ship.cargo().setItem(1, new ItemStack(ModItems.STATION_KIT));
            ship.putOxygen(ship.oxygenCapacity());
            t.moveTo(t.pilot, earth, PAD.getX() + 4.5, PAD.getY(), PAD.getZ() + 0.5, 90);
            t.note("harness: research (Deep-Space Navigation, Orbital Construction, Rover Systems), suit, 3 full tanks, a Kestrel with 2 station kits and full cabin air");
        });

        t.await("board the Kestrel on Earth", () -> t.waited >= 20, 40, () -> {
            t.pilot.getInventory().selected = 8;   // empty hand (a held oxygen tank would pour into the ship instead)
            check(ship.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded");
            t.pilot.closeContainer();
            check(t.pilot.getVehicle() == ship, "seated: vehicle " + t.pilot.getVehicle() + ", ship alive " + ship.isAlive() + " state " + ship.state());
        });
        leg(Planets.MERCURY, false, Upgrade.THERMAL_SHIELDING, Upgrade.DEEP_SPACE_DRIVE, Upgrade.FUEL_POD);
        stop(Planets.MERCURY, Set.of(ModBlocks.MERCURY_REGOLITH, ModBlocks.MERCURY_ROCK, ModBlocks.MERCURY_HOLLOWS, ModBlocks.POLAR_ICE, ModBlocks.IMPACT_GLASS));
        t.run("Mercury: four and a half times Earth's sunlight, a scorching day", () -> {
            check(Planets.sunlight(t.pilot.level()) == 450, "solar panels: 450 %");
            t.pilot.stopRiding();
            oxygenBefore = Oxygen.total(t.pilot);
        });
        t.await("Mercury: the suit's coolers double its oxygen use", () -> t.waited >= 100, 120, () -> {
            int used = oxygenBefore - Oxygen.total(t.pilot);
            t.note("oxygen used in 5 s on Mercury without Thermal Lining: " + used);
            check(used >= 8 && used <= 12, "2 O2 a second: " + used);
        });
        site(SiteKind.HELIOS, ModItems.THERMAL_SURVEY_DATA);
        board();

        leg(Planets.VENUS, false, Upgrade.THERMAL_SHIELDING, Upgrade.PRESSURE_HULL, Upgrade.HEAT_SHIELD);
        stop(Planets.VENUS, Set.of(ModBlocks.VENUS_REGOLITH, ModBlocks.VENUS_BASALT, ModBlocks.SULFUR_CRUST, ModBlocks.VENUS_TESSERA));
        t.run("Venus: step out without the Pressure Layer", () -> {
            t.pilot.stopRiding();
            t.pilot.setHealth(t.pilot.getMaxHealth());
            healthBefore = (int) t.pilot.getHealth();
        });
        t.await("Venus: the pressure hurts an unprotected suit", () -> t.waited >= 60, 80, () -> {
            check(t.pilot.getHealth() < healthBefore, "crushing pressure: health " + healthBefore + " -> " + t.pilot.getHealth());
            check(Suits.install(t.pilot, Suits.PRESSURE_LAYER).equals("message.starhaven.module_installed"), "Pressure Layer fitted");
            t.pilot.setHealth(t.pilot.getMaxHealth());
        });
        t.await("Venus: with the Pressure Layer the suit holds", () -> t.waited >= 60, 80, () ->
            check(t.pilot.getHealth() == t.pilot.getMaxHealth(), "no damage with the layer: " + t.pilot.getHealth()));
        site(SiteKind.VENERA, ModItems.PROBE_TELEMETRY);
        board();

        leg(Planets.ASTEROID_BELT, false, Upgrade.DEEP_SPACE_DRIVE, Upgrade.FUEL_POD, Upgrade.EFFICIENT_ENGINE);
        stop(Planets.ASTEROID_BELT, Set.of(ModBlocks.ASTEROID_ROCK, ModBlocks.METALLIC_ASTEROID, ModBlocks.IRIDIUM_ORE, ModBlocks.ASTEROID_ICE));
        t.run("belt: almost no gravity; an asteroid drill on a metal asteroid", () -> {
            check(t.pilot.getAttributeValue(Attributes.GRAVITY) < 0.01, "near-zero gravity: " + t.pilot.getAttributeValue(Attributes.GRAVITY));
            ServerLevel belt = (ServerLevel) t.pilot.level();
            BlockPos metal = find(belt, ground, 40, s -> s.is(ModBlocks.METALLIC_ASTEROID) || s.is(ModBlocks.IRIDIUM_ORE), true);
            if (metal == null) {
                metal = ground.below();
                belt.setBlockAndUpdate(metal, ModBlocks.METALLIC_ASTEROID.defaultBlockState());
                t.note("harness: no exposed metal within 40 blocks of the landing; one block of nickel-iron placed under the drill");
            }
            drill = metal.above();
            for (int i = 1; i <= 3; i++) belt.setBlockAndUpdate(metal.above(i), Blocks.AIR.defaultBlockState());
            belt.setBlockAndUpdate(drill, ModBlocks.ASTEROID_DRILL.defaultBlockState());
            belt.setBlockAndUpdate(drill.above(), ModBlocks.BATTERY.defaultBlockState());
            ((BatteryBlockEntity) belt.getBlockEntity(drill.above())).setStored(40_000);
            t.note("harness: drill at " + drill + " with a charged battery on top");
        });
        t.await("belt: the drill brings up raw iridium or iron", () -> {
            var d = (AsteroidDrillBlockEntity) t.pilot.level().getBlockEntity(drill);
            return d != null && !d.getItem(0).isEmpty();
        }, 900, () -> {
            var d = (AsteroidDrillBlockEntity) t.pilot.level().getBlockEntity(drill);
            t.note("drill: " + d.statusLine().getString() + " -> " + d.getItem(0));
        });
        site(SiteKind.PROSPECTOR, ModItems.MINING_SURVEY_LOG);
        board();

        leg(Planets.JUPITER_ORBIT, true, Upgrade.DEEP_SPACE_DRIVE, Upgrade.FUEL_POD);
        t.run("Jupiter orbit: a new station, reached without radiation shielding (radiation was removed)", () -> {
            check(t.pilot.level().dimension().equals(Planets.JUPITER_ORBIT_KEY), "in Jupiter orbit");
            t.pilot.stopRiding();
            BlockPos out = t.pilot.blockPosition().offset(0, 0, 12);
            t.moveTo(t.pilot, (ServerLevel) t.pilot.level(), out.getX() + 0.5, out.getY() + 3, out.getZ() + 0.5, 0);
            oxygenBefore = (int) t.pilot.getHealth();
        });
        t.await("Jupiter orbit: a spacewalk does no harm beyond the vacuum the suit handles", () -> t.waited >= 100, 120, () -> {
            t.note("health after 5 s of spacewalk at Jupiter: " + t.pilot.getHealth() + " (before " + oxygenBefore + ")");
            check(t.pilot.getHealth() >= oxygenBefore && !t.pilot.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS)
                && !t.pilot.hasEffect(net.minecraft.world.effect.MobEffects.HUNGER), "no radiation sickness in the belts");
        });
        site(SiteKind.MAGNETOSPHERE, ModItems.MAGNETOSPHERE_DATA);
        boardFromDock();

        leg(Planets.EUROPA, false, Upgrade.DEEP_SPACE_DRIVE, Upgrade.FUEL_POD);
        stop(Planets.EUROPA, Set.of(ModBlocks.EUROPA_ICE, ModBlocks.EUROPA_CHAOS_ICE, ModBlocks.EUROPA_FROST));
        t.run("Europa: an ocean under the ice shell, vents on the sea floor", () -> {
            ServerLevel e = (ServerLevel) t.pilot.level();
            int water = 0, silt = 0;
            for (int dx = -16; dx <= 16; dx += 8) for (int dz = -16; dz <= 16; dz += 8) {
                int x = ground.getX() + dx, z = ground.getZ() + dz;
                for (int y = -20; y < 46; y++) {
                    BlockState s = e.getBlockState(new BlockPos(x, y, z));
                    if (s.is(Blocks.WATER)) water++;
                    if (s.is(ModBlocks.EUROPA_SILT) || s.is(ModBlocks.VENT_ROCK)) silt++;
                }
            }
            t.note("Europa columns under the landing: " + water + " water blocks, " + silt + " sea-floor blocks");
            check(water > 25 * 20, "a deep ocean under the ice: " + water);
            check(silt > 0, "a sea floor of silt and vent rock");
        });
        site(SiteKind.ABYSSAL, ModItems.OCEAN_SAMPLES);
        t.run("Europa: a Selkie Submersible in the ocean under the ice", () -> {
            ServerLevel e = (ServerLevel) t.pilot.level();
            BlockPos water = find(e, new BlockPos(t.pilot.getBlockX(), 24, t.pilot.getBlockZ()), 12, st -> st.is(Blocks.WATER), false);
            check(water != null, "open water near the sea floor");
            sub = ModEntities.SUBMERSIBLE.create(e);
            sub.moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 0, 0);
            e.addFreshEntity(sub);
            sub.setEnergy(sub.capacity());
            sub.putOxygen(sub.oxygenCapacity());
            t.moveTo(t.pilot, e, water.getX() + 0.5, water.getY(), water.getZ() + 2.5, 180);
            t.pilot.getInventory().selected = 8;
            check(sub.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction() && t.pilot.getVehicle() == sub, "boarded the sub underwater");
            t.pilot.setAirSupply(0);
            oxygenBefore = sub.oxygen();
            t.note("harness: sub spawned at " + water + " charged and with full cabin air (" + sub.oxygenCapacity() + " O2, a 40-minute reservoir)");
        });
        t.await("Europa: the sub's cabin keeps the pilot breathing under water", () -> t.waited >= 60, 80, () -> {
            check(Breathing.air(t.pilot) == Breathing.Air.VEHICLE, "cab air: " + Breathing.air(t.pilot));
            check(t.pilot.getAirSupply() >= t.pilot.getMaxAirSupply() - 20, "never drowning in the cab: air " + t.pilot.getAirSupply()
                + " (eye in water " + t.pilot.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) + ", sub ticks " + sub.tickCount + ")");
            int used = oxygenBefore - sub.oxygen();
            t.note("sub cabin air used in 3 s: " + used + " O2 (1 a second; the suit was topped up from it)");
            check(used >= 2, "the pilot breathes the sub's air");
            check(sub.depthLimited(), "the plain hull is depth-rated on Europa");
            t.pilot.stopRiding();
        });
        // Stage 5C: wildlife comes by natural spawning only (vanilla spawner + the species' placement rules)
        t.run("Europa: back in the sub to watch for wildlife", () ->
            check(sub.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction() && t.pilot.getVehicle() == sub, "re-boarded the sub"));
        t.await("Europa: wildlife appears around the sub by natural spawning (30 s)", () -> t.waited >= 600, 700, () -> {
            ServerLevel e = (ServerLevel) t.pilot.level();
            StringBuilder counts = new StringBuilder();
            int near = 0, whales = 0, loaded = 0;
            for (var entity : e.getAllEntities()) if (entity instanceof com.starhaven.creature.AquaticCreature) loaded++;
            for (var sp : com.starhaven.creature.CreatureSpecies.ALL) {
                var list = e.getEntitiesOfClass(com.starhaven.creature.AquaticCreature.class, t.pilot.getBoundingBox().inflate(128, 96, 128),
                    c -> c.species() == sp);
                near += list.size();
                if (sp == com.starhaven.creature.CreatureSpecies.VEILWHALE) whales = list.size();
                double nearest = list.stream().mapToDouble(c -> c.distanceTo(t.pilot)).min().orElse(-1);
                counts.append(sp.id()).append('=').append(list.size());
                if (nearest >= 0) counts.append(String.format(" (nearest %.0f, y %d..%d)", nearest,
                    list.stream().mapToInt(c -> c.getBlockY()).min().orElse(0), list.stream().mapToInt(c -> c.getBlockY()).max().orElse(0)));
                counts.append("; ");
            }
            t.note("wildlife within 128 blocks of the sub after 30 s: " + counts + "total " + near + ", " + loaded + " in the loaded level; "
                + String.format("server %.1f ms/tick (average of the last 100 ticks)", e.getServer().getAverageTickTimeNanos() / 1e6)
                + "; rare-giant region here: " + com.starhaven.creature.CreatureSpawning.rareRegion(e.getSeed(), t.pilot.blockPosition()));
            check(near >= 1, "wildlife spawned naturally under the ice");
            check(whales <= 1, "at most one Veilwhale: " + whales);
            // per player area: category caps 20 + 5 + 5 + 5, each overshot by at most one spawn group (7, 1, 3, 2)
            check(loaded <= 48, "the mob caps keep the loaded area's wildlife small: " + loaded);
            for (var entity : e.getAllEntities()) {
                if (entity instanceof com.starhaven.creature.AquaticCreature c) {
                    check(c.getBlockY() < com.starhaven.destination.WorldShapes.EUROPA_SEA, "wildlife only under the ice: " + c + " at " + c.blockPosition());
                }
            }
            t.pilot.stopRiding();
        });
        board();

        leg(Planets.SATURN_ORBIT, true, Upgrade.DEEP_SPACE_DRIVE, Upgrade.FUEL_POD, Upgrade.EFFICIENT_ENGINE);
        t.run("Saturn orbit: a second new station", () -> {
            check(t.pilot.level().dimension().equals(Planets.SATURN_ORBIT_KEY), "in Saturn orbit");
            t.pilot.stopRiding();
        });
        site(SiteKind.RING_BUOY, ModItems.RING_PARTICLE_DATA);
        boardFromDock();

        leg(Planets.TITAN, false, Upgrade.HEAT_SHIELD, Upgrade.FUEL_POD, Upgrade.EFFICIENT_ENGINE);
        stop(Planets.TITAN, Set.of(ModBlocks.THOLIN_SAND, ModBlocks.TITAN_PEBBLES, ModBlocks.TITAN_BEDROCK_ICE));
        t.run("Titan: a methane harvester on a lake shore", () -> {
            ServerLevel ti = (ServerLevel) t.pilot.level();
            BlockPos lake = find(ti, ground, 64, s -> s.is(ModBlocks.LIQUID_METHANE), false);
            check(lake != null, "a methane lake within 64 blocks of the landing");
            BlockPos shore = lake.above(2);
            for (int i = 0; i < 3; i++) ti.setBlockAndUpdate(shore.above(i), Blocks.AIR.defaultBlockState());
            ti.setBlockAndUpdate(shore.below(), ModBlocks.TITAN_BEDROCK_ICE.defaultBlockState());
            harvester = shore;
            ti.setBlockAndUpdate(harvester, ModBlocks.METHANE_HARVESTER.defaultBlockState());
            ti.setBlockAndUpdate(harvester.above(), ModBlocks.BATTERY.defaultBlockState());
            ((BatteryBlockEntity) ti.getBlockEntity(harvester.above())).setStored(40_000);
            t.note("lake at " + lake + "; harness: harvester on a pad just above it with a charged battery");
        });
        t.await("Titan: the harvester fills a fuel canister", () -> {
            var m = (MethaneHarvesterBlockEntity) t.pilot.level().getBlockEntity(harvester);
            return m != null && m.getItem(0).is(ModItems.FUEL_CANISTER);
        }, 600, () -> t.note("harvester: " + ((MethaneHarvesterBlockEntity) t.pilot.level().getBlockEntity(harvester)).statusLine().getString()));
        site(SiteKind.METHANE_RIG, ModItems.HYDROCARBON_SAMPLES);
        board();

        leg(Planets.ENCELADUS, false, Upgrade.FUEL_POD, Upgrade.EFFICIENT_ENGINE, Upgrade.DEEP_SPACE_DRIVE);
        stop(Planets.ENCELADUS, Set.of(ModBlocks.ENCELADUS_SNOW, ModBlocks.ENCELADUS_ICE, ModBlocks.TIGER_STRIPE_ICE));
        site(SiteKind.PLUME, ModItems.PLUME_CRYSTAL);
        t.run("Enceladus: a geyser vent at the plume observatory", () -> {
            BlockPos vent = find((ServerLevel) t.pilot.level(), t.pilot.blockPosition(), 24, s -> s.is(ModBlocks.GEYSER_VENT), false);
            check(vent != null, "a geyser vent beside the observatory");
            t.note("geyser vent at " + vent);
        });
        t.run("grand tour complete: every Stage 4 research sample collected", () -> {
            for (Item i : new Item[]{ModItems.THERMAL_SURVEY_DATA, ModItems.PROBE_TELEMETRY, ModItems.MINING_SURVEY_LOG, ModItems.MAGNETOSPHERE_DATA,
                ModItems.OCEAN_SAMPLES, ModItems.RING_PARTICLE_DATA, ModItems.HYDROCARBON_SAMPLES, ModItems.PLUME_CRYSTAL}) {
                check(count(t.pilot, i) >= 1, "have " + i);
            }
            t.loopComplete = true;
        });
    }

    private BlockPos drill, harvester;
    private com.starhaven.vehicle.SubmersibleEntity sub;

    /** Fits the leg's upgrades (harness: a Shipyard Console does this in play), fills the tanks, launches. */
    private void leg(Planet to, boolean station, Upgrade... upgrades) {
        t.run("!launch: " + to.id() + (station ? " (new station)" : ""), () -> {
            check(t.pilot.getVehicle() == ship, "seated in the Kestrel");
            for (int i = 0; i < ship.upgrades().getContainerSize(); i++) ship.upgrades().setItem(i, ItemStack.EMPTY);
            for (int i = 0; i < upgrades.length; i++) ship.upgrades().setItem(i, new ItemStack(upgrades[i].item()));
            ship.setFuel(ship.stats().fuelCapacity());
            CompoundTag ref = new CompoundTag();
            ref.putInt("ship", ship.getId());
            CompoundTag nav = Panels.build(t.pilot, Panels.NAV, ref);
            CompoundTag opt = null;
            for (Tag x : nav.getList("options", Tag.TAG_COMPOUND)) {
                CompoundTag o = (CompoundTag) x;
                if (o.getString("planet").equals(to.id()) && o.getString("kind").equals(station ? "NEW_STATION" : "SURFACE")) opt = o;
            }
            check(opt != null, to.id() + " is listed");
            check(!opt.contains("problem"), to.id() + " reachable: " + opt.getString("problem"));
            t.note(Planets.of(t.pilot.level().dimension()).map(Planet::id).orElse("?") + " → " + to.id() + ": " + opt.getInt("fuel") + " fuel of "
                + ship.stats().fuelCapacity() + ", " + String.format("%,d", opt.getLong("km")) + " km, " + opt.getInt("ticks") / 20 + " s transit; upgrades "
                + java.util.Arrays.toString(upgrades) + " (harness: fitted and refuelled)");
            Destination dest = station ? Destination.station(to) : Destination.surface(to);
            Panels.act(t.pilot, Panels.NAV, ref, "launch", dest.encode());
            check(ship.departing(), "launching: " + ship.state());
        });
        t.await("  ... crossing deep space in the transit lane (the ship and pilot together)", () ->
            com.starhaven.world.Planets.isInterior(t.pilot.level()) && t.pilot.getVehicle() instanceof SkylarkEntity s
                && s.state() == SkylarkEntity.State.TRANSIT, 600, () -> {
            SkylarkEntity s = (SkylarkEntity) t.pilot.getVehicle();
            t.note("in the lane at " + s.blockPosition() + ", journey " + s.transitTicks() / 20 + " s (test config: travel.time_percent)");
        });
        t.await("  ... arrival: " + to.id(), () -> t.pilot.level().dimension().equals(to.dimension())
            && t.pilot.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED, 2400, () -> {
            ship = (SkylarkEntity) t.pilot.getVehicle();
            ground = ship.blockPosition();
            check(Math.abs(ground.getX()) < 200_000 && Math.abs(ground.getZ()) < 200_000,
                "landed near the departure coordinates, not near the transit lane: " + ground);
            var cp = new net.minecraft.world.level.ChunkPos(ground);
            ((ServerLevel) t.pilot.level()).getChunkSource().addRegionTicket(SITE_TICKET, cp, 6, cp);
            t.note("arrived at " + ground + (ship.dockedAt() >= 0 ? " (docked)" : ""));
        });
        t.await("  ... the area around the landing is generated (ticket, like a player's view distance)", () -> {
            ServerLevel level = (ServerLevel) t.pilot.level();
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                if (level.getChunkSource().getChunkNow((ground.getX() >> 4) + dx, (ground.getZ() >> 4) + dz) == null) return false;
            }
            return true;
        }, 2400, () -> {});
    }

    /** At a surface: the ground is the place's own, the biome is the place's, the air is unbreathable. */
    private void stop(Planet p, Set<Block> grounds) {
        t.run(p.id() + ": landed on its own ground, in its own biome", () -> {
            ServerLevel level = (ServerLevel) t.pilot.level();
            BlockState under = level.getBlockState(ground.below());
            String biome = level.getBiome(ground).unwrapKey().map(k -> k.location().toString()).orElse("?");
            t.note(p.id() + ": landed on " + BuiltInRegistries.BLOCK.getKey(under.getBlock()) + ", biome " + biome + ", gravity "
                + String.format("%.3f", t.pilot.getAttributeValue(Attributes.GRAVITY)));
            int own = 0;
            for (int dx = -8; dx <= 8; dx += 4) for (int dz = -8; dz <= 8; dz += 4) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ground.offset(dx, 0, dz)).below();
                if (grounds.contains(level.getBlockState(top).getBlock())) own++;
            }
            check(own >= 12, p.id() + " ground around the landing is its own (" + own + "/25 columns)");
            check(biome.startsWith("starhaven:"), "Starhaven biome: " + biome);
            check(!Planets.breathable(level), "no breathable air");
        });
    }

    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> SITE_TICKET =
        net.minecraft.server.level.TicketType.create("starhaven_selftest_site", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
    private final java.util.List<BlockPos> candidates = new java.util.ArrayList<>();

    /**
     * The place's abandoned site nearest the landing: present, with a full terminal that yields the sample. The site
     * chunks are generated asynchronously (a ticket), like a player walking there — no synchronous loads on the
     * server thread.
     */
    private void site(SiteKind kind, Item sample) {
        t.run(kind.getSerializedName() + " site: located", () -> {
            ServerLevel level = (ServerLevel) t.pilot.level();
            candidates.clear();
            int cell = DestinationSites.cell(kind);
            int cx = Math.floorDiv(ground.getX(), cell), cz = Math.floorDiv(ground.getZ(), cell);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                var s = DestinationSites.siteOf(level.getSeed(), kind, cx + dx, cz + dz);
                candidates.add(new BlockPos(s.x(), 100, s.z()));
            }
            // nearest first (the belt can lack an asteroid under a site: the others are tried too)
            candidates.sort(java.util.Comparator.comparingDouble(b -> Math.hypot(b.getX() - ground.getX(), b.getZ() - ground.getZ())));
            while (candidates.size() > 3) candidates.removeLast();
            for (BlockPos c : candidates) {
                var cp = new net.minecraft.world.level.ChunkPos(c);
                level.getChunkSource().addRegionTicket(SITE_TICKET, cp, 2, cp);
            }
        });
        t.await(kind.getSerializedName() + " site: chunks generated", () -> {
            ServerLevel level = (ServerLevel) t.pilot.level();
            for (BlockPos c : candidates) {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    // getChunkNow is non-null only once a chunk is FULL (features placed); hasChunk only says a ticket asks for it
                    if (level.getChunkSource().getChunkNow((c.getX() >> 4) + dx, (c.getZ() >> 4) + dz) == null) return false;
                }
            }
            return true;
        }, 2400, () -> {});
        t.run(kind.getSerializedName() + " site: data terminal recovered", () -> {
            ServerLevel level = (ServerLevel) t.pilot.level();
            BlockPos found = null;
            for (BlockPos c : candidates) {
                // around where the site was built: a band of heights covers the surface, the sea floor and orbits
                found = findBand(level, c, 16, -40, 150, st -> st.is(ModBlocks.DATA_TERMINAL));
                if (found != null) break;
            }
            check(found != null, kind + " terminal near " + candidates);
            t.moveTo(t.pilot, level, found.getX() + 0.5, found.getY(), found.getZ() + 1.5, 180);
            BlockState st = level.getBlockState(found);
            check(st.getValue(DataTerminal.KIND) == kind && !st.getValue(DataTerminal.LOOTED), "a fresh " + kind + " terminal");
            int before = count(t.pilot, sample);
            Sites.loot(t.pilot, found, st);
            check(count(t.pilot, sample) == before + 1, "recovered " + sample);
            t.note(kind + " site at " + found + " (" + (int) Math.sqrt(found.distSqr(ground)) + " blocks from the landing)");
        });
    }

    private void board() {
        t.run("board the Kestrel again", () -> {
            ServerLevel level = (ServerLevel) ship.level();
            t.moveTo(t.pilot, level, ship.getX() + 4, ship.getY(), ship.getZ(), 90);
            t.pilot.getInventory().selected = 8;   // empty hand (a held oxygen tank would pour into the ship instead)
            check(ship.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded");
            t.pilot.closeContainer();
            check(t.pilot.getVehicle() == ship, "seated");
        });
    }

    private void boardFromDock() {
        board();
    }

    /** Nearest match in a column band (x, z within r of the centre, y between lo and hi), loaded chunks only. */
    private static BlockPos findBand(ServerLevel level, BlockPos centre, int r, int lo, int hi, Predicate<BlockState> test) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(centre.getX() - r, lo, centre.getZ() - r, centre.getX() + r, hi, centre.getZ() + r)) {
            var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            if (chunk == null || !test.test(chunk.getBlockState(p))) continue;
            double d = Math.hypot(p.getX() - centre.getX(), p.getZ() - centre.getZ());
            if (d < bestD) {
                bestD = d;
                best = p.immutable();
            }
        }
        return best;
    }

    /**
     * Nearest block matching {@code test} within a cube (when {@code exposed}: with air above). Reads only chunks that are
     * already fully loaded ({@code getChunkNow}), so it never blocks the server thread on generation.
     */
    private static BlockPos find(ServerLevel level, BlockPos centre, int r, Predicate<BlockState> test, boolean exposed) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r))) {
            if (p.getY() < level.getMinBuildHeight() + 1 || p.getY() >= level.getMaxBuildHeight() - 1) continue;
            var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
            if (chunk == null) continue;
            BlockState s = chunk.getBlockState(p);
            if (!test.test(s)) continue;
            if (exposed && !chunk.getBlockState(p.above()).isAir()) continue;
            double d = p.distSqr(centre);
            if (d < bestD) {
                bestD = d;
                best = p.immutable();
            }
        }
        return best;
    }
}
