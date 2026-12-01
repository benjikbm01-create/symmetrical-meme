package com.starhaven.test;

import com.starhaven.capstone.DeepSpaceRelay;
import com.starhaven.capstone.InterstellarNavArray;
import com.starhaven.discovery.Discoveries;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.DockingPortBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Panels;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Upgrade;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.survival.Breathing;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.HashSet;
import java.util.Set;

import static com.starhaven.test.WorldSelfTest.check;
import static com.starhaven.test.WorldSelfTest.force;

/**
 * Stage 5 grand-tour leg (phase 7, after the Stage 4 tour): the road to Halcyon on a real server, end to end.
 * <ol>
 *   <li>A Deep-Space Relay in Saturn orbit aligns (the relay is then online server-wide).</li>
 *   <li>An Interstellar Navigation Array charts the route; the pilot learns it by standing near.</li>
 *   <li>A Wayfarer with the Interstellar Drive jumps from Saturn orbit to Viridia through the transit lane.</li>
 *   <li>On Viridia the air is breathable; the pilot walks out.</li>
 *   <li>The Wayfarer flies home to Earth.</li>
 * </ol>
 * Harness shortcuts, all reported: the machines are placed with pre-charged battery banks (a power plant in play),
 * the Wayfarer is created at a fresh pad (the Shipyard Console in play), its upgrades are fitted and its tanks filled
 * directly, and the capstones run at {@code capstone.time_percent} of their length (test config).
 */
final class Stage5Loop {

    private final WorldSelfTest t;
    private final Set<Long> forced = new HashSet<>();
    private static final BlockPos YARD = new BlockPos(2000, 100, 2000);
    private VesselRecord wayfarer;

    Stage5Loop(WorldSelfTest t) {
        this.t = t;
    }

    private ServerLevel saturn() {
        return t.level(Planets.SATURN_ORBIT_KEY);
    }

    /** Phase 7h: just this leg on a fresh world (a pilot in a spacesuit with full tanks joins first). */
    void planHalcyonOnly() {
        t.run("!harness: a pilot in a spacesuit", () -> {
            ServerLevel earth = t.level(Level.OVERWORLD);
            t.pilot = t.joinPilot(earth);
            t.pilot.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            t.pilot.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            t.pilot.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            t.pilot.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        });
        planHalcyon();
    }

    void planHalcyon() {
        t.run("!Saturn orbit: a Deep-Space Relay and an Interstellar Navigation Array on a powered deck", () -> {
            ServerLevel o = saturn();
            force(o, YARD, 2, forced);
            for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) o.setBlockAndUpdate(YARD.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            for (int x = -12; x <= 12; x++) for (int y = 0; y < 10; y++) for (int z = -12; z <= 12; z++) o.setBlockAndUpdate(YARD.offset(x, y, z), Blocks.AIR.defaultBlockState());
            BlockPos relay = YARD.offset(-8, 0, -8), array = YARD.offset(-8, 0, -5);
            o.setBlockAndUpdate(relay, ModBlocks.DEEP_SPACE_RELAY.defaultBlockState());
            o.setBlockAndUpdate(array, ModBlocks.INTERSTELLAR_NAV_ARRAY.defaultBlockState());
            for (int i = 0; i < 4; i++) {   // one grid: the banks touch each other, the relay (z -8) and the array (z -5)
                BlockPos b = YARD.offset(-7, 0, -8 + i);
                o.setBlockAndUpdate(b, ModBlocks.BATTERY_BANK.defaultBlockState());
                ((BatteryBlockEntity) o.getBlockEntity(b)).setStored(BatteryBlockEntity.BANK_CAPACITY);
            }
            // the pilot's shuttle parked on the deck: in play you fly here, and the ship anchors the spacewalk tether
            // (more than 160 blocks from a station and 96 from a ship, a spacewalker is reeled back)
            var anchor = com.starhaven.registry.ModEntities.SKYLARK.create(o);
            anchor.moveTo(YARD.getX() + 6.5, YARD.getY(), YARD.getZ() - 6.5, 0, 0);
            o.addFreshEntity(anchor);
            t.note("relay " + relay + ", array " + array + "; harness: 4 charged battery banks (480,000 E); capstones at "
                + com.starhaven.config.StarhavenConfig.CAPSTONE_TIME_PERCENT.get() + " % length: relay " + DeepSpaceRelay.ticks()
                + " ticks, route " + InterstellarNavArray.ticks() + " ticks");
            check(!SpaceData.get(t.server).relayAligned(), "the relay is not online before it is aligned");
        });
        t.await("  ... the relay aligns (server-wide)", () -> SpaceData.get(t.server).relayAligned(), DeepSpaceRelay.ticks() + 600, () ->
            t.note("relay status: " + ((DeepSpaceRelay) saturn().getBlockEntity(YARD.offset(-8, 0, -8))).statusLine().getString()));
        t.await("  ... the array charts the route to Halcyon", () -> saturn().getBlockEntity(YARD.offset(-8, 0, -5)) instanceof InterstellarNavArray a
            && a.statusKey().equals("charted"), InterstellarNavArray.ticks() + 600, () -> {});

        t.run("the pilot visits the array and learns the route", () -> {
            if (t.pilot.getVehicle() != null) t.pilot.stopRiding();
            check(!Discoveries.knows(t.pilot, InterstellarNavArray.ROUTE), "route unknown before the visit");
            t.moveTo(t.pilot, saturn(), YARD.getX() - 5.5, YARD.getY(), YARD.getZ() - 3.5, 90);
            BlockPos array = YARD.offset(-8, 0, -5);
            t.note("pilot now in " + t.pilot.level().dimension().location() + " at " + t.pilot.blockPosition() + ", "
                + String.format("%.1f", Math.sqrt(t.pilot.distanceToSqr(array.getCenter()))) + " blocks from the array; in its player list: "
                + saturn().players().contains(t.pilot) + "; array " + ((InterstellarNavArray) saturn().getBlockEntity(array)).statusKey()
                + "; near it: " + com.starhaven.capstone.Capstones.near(saturn(), array, InterstellarNavArray.VISIT_RANGE).size());
        });
        t.await("  ... the route is learned", () -> Discoveries.knows(t.pilot, InterstellarNavArray.ROUTE), 300, () -> {});

        t.run("!a Wayfarer with an Interstellar Drive at a new pad", () -> {
            ServerLevel o = saturn();
            BlockPos port = YARD.offset(0, 0, 10);
            o.setBlockAndUpdate(port, ModBlocks.DOCKING_PORT.defaultBlockState());
            Dock dock = ((DockingPortBlockEntity) o.getBlockEntity(port)).ensureRegistered("Halcyon Gate");
            wayfarer = Vessels.create(t.server, o, dock, "Long Reach", t.pilot);
            wayfarer.upgrades.setItem(0, new ItemStack(Upgrade.INTERSTELLAR_DRIVE.item()));
            wayfarer.upgrades.setItem(1, new ItemStack(Upgrade.FUEL_POD.item()));
            wayfarer.fuel = wayfarer.stats().fuelCapacity();
            wayfarer.energy = wayfarer.stats().energyCapacity();
            wayfarer.oxygen = wayfarer.stats().oxygenCapacity();
            SpaceData.get(t.server).touch();
            Vessels.board(t.pilot, wayfarer);
            t.note("harness: Wayfarer created at " + port + " (Shipyard in play), Interstellar Drive + Fuel Pod fitted, tanks, battery and air full");
        });

        jump(Planets.VIRIDIA, true);
        t.run("Viridia: the first breathable world beyond Earth", () -> {
            Vessels.exit(t.pilot);
            check(t.pilot.level().dimension().equals(Planets.VIRIDIA_KEY), "outside on Viridia: " + t.pilot.level().dimension().location());
            check(Planets.breathable(t.pilot.level()), "Viridia's air is breathable");
            check(Breathing.air(t.pilot) == Breathing.Air.ATMOSPHERE, "breathing the planet's own air: " + Breathing.air(t.pilot));
            t.note("walked out at " + t.pilot.blockPosition() + " on " + t.pilot.level().getBiome(t.pilot.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("?"));
        });
        t.run("board the Wayfarer again", () -> Vessels.board(t.pilot, wayfarer));
        jump(Planets.EARTH, false);
        t.run("home: back on Earth after the round trip", () -> {
            check(wayfarer.dimension.equals(Level.OVERWORLD), "the Wayfarer is on Earth");
            t.note("fuel left " + wayfarer.fuel + " of " + wayfarer.stats().fuelCapacity());
            for (long c : forced) saturn().setChunkForced(net.minecraft.world.level.ChunkPos.getX(c), net.minecraft.world.level.ChunkPos.getZ(c), false);
        });
    }

    /** One interstellar crossing in the Wayfarer, launched from its helm (the Navigation panel). */
    private void jump(Planet to, boolean outbound) {
        t.run("!jump: " + to.id(), () -> {
            check(Vessels.of(t.pilot) == wayfarer, "aboard the Wayfarer");
            CompoundTag ref = new CompoundTag();
            ref.putInt("vessel", wayfarer.id);
            CompoundTag nav = Panels.build(t.pilot, Panels.NAV, ref);
            CompoundTag opt = null;
            for (Tag x : nav.getList("options", Tag.TAG_COMPOUND)) {
                CompoundTag o = (CompoundTag) x;
                if (o.getString("planet").equals(to.id()) && o.getString("kind").equals("SURFACE")) opt = o;
            }
            check(opt != null, to.id() + " is listed");
            check(!opt.contains("problem"), to.id() + " reachable: " + opt.getString("problem"));
            t.note(wayfarer.planet().id() + " → " + to.id() + ": " + opt.getInt("fuel") + " fuel of " + wayfarer.fuel + ", "
                + String.format("%,d", opt.getLong("km")) + " km, " + opt.getInt("ticks") / 20 + " s transit (test config: travel.time_percent)");
            if (outbound) check(opt.getLong("km") > 1_000_000_000_000L, "interstellar distance");
            Panels.act(t.pilot, Panels.NAV, ref, "launch", Destination.surface(to).encode());
            check(wayfarer.state == VesselRecord.State.LAUNCHING, "launching: " + wayfarer.state);
        });
        t.await("  ... between the stars (journey advances while the crew is aboard)", () -> wayfarer.state == VesselRecord.State.TRANSIT, 600,
            () -> t.note("in transit, " + wayfarer.transitTicks / 20 + " s"));
        t.await("  ... landed on " + to.id(), () -> wayfarer.state == VesselRecord.State.LANDED && wayfarer.dimension.equals(to.dimension()),
            30_000, () -> t.note("landed at " + net.minecraft.core.BlockPos.containing(wayfarer.ground)));
    }
}
