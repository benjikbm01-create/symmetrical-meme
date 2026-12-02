package com.starhaven.test;

import com.starhaven.registry.ModEntities;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.ShipClass;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;

/**
 * Stage 6 journey sky: the facts the client needs to draw a journey (the place left, the crossing's length and how far
 * along it is) come from the server and survive a save and reload mid-journey. The drawing itself is checked with real
 * client screenshots ({@code runJourneyshots}).
 */
public final class JourneySkyGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /** A shuttle saved mid-crossing comes back crossing, and tells its riders where it left and how long it takes. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void shuttleJourneySurvivesReload(GameTestHelper h) {
        SkylarkEntity s = ModEntities.SKYLARK.create(h.getLevel());
        CompoundTag tag = s.saveWithoutId(new CompoundTag());
        tag.putInt("State", SkylarkEntity.State.TRANSIT.ordinal());
        tag.putString("TransitFrom", Planets.EARTH.id());
        tag.putInt("TransitTicks", 1200);
        tag.putInt("StateTicks", 300);
        tag.putString("Destination", Destination.surface(Planets.MOON).encode());
        s.load(tag);
        check(s.state() == SkylarkEntity.State.TRANSIT, "crossing after the load: " + s.state());
        check(s.journeyFrom().equals("earth"), "place left synced: '" + s.journeyFrom() + "'");
        check(s.journeyTicks() == 1200, "crossing length synced: " + s.journeyTicks());
        check(s.stateTicks() == 300, "progress synced: " + s.stateTicks());
        SkylarkEntity again = ModEntities.SKYLARK.create(h.getLevel());
        again.load(s.saveWithoutId(new CompoundTag()));
        check(again.journeyFrom().equals("earth") && again.journeyTicks() == 1200 && again.stateTicks() == 300,
            "same journey after a second save: " + again.journeyFrom() + " " + again.journeyTicks() + " " + again.stateTicks());
        SkylarkEntity parked = ModEntities.SKYLARK.create(h.getLevel());
        check(parked.journeyFrom().isEmpty() && parked.journeyTicks() == 0, "no journey on a parked shuttle");
        h.succeed();
    }

    /** A vessel keeps the place it left through a save; a record from before Stage 6 reads as "unknown". */
    @GameTest(template = EMPTY_STRUCTURE)
    public void vesselJourneyOriginPersists(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        VesselRecord v = new VesselRecord(7, "Long Reach", ShipClass.WAYFARER, 7);
        v.dimension = Planets.HALCYON_ORBIT_KEY;
        v.state = VesselRecord.State.TRANSIT;
        v.transitTicks = 24000;
        v.stateTicks = 12000;
        v.transitFrom = Planets.SATURN_ORBIT.id();
        VesselRecord back = VesselRecord.load(v.save(registries), registries);
        check(back.transitFrom.equals("saturn_orbit"), "place left kept: '" + back.transitFrom + "'");
        check(back.stateTicks == 12000 && back.transitTicks == 24000, "progress kept: " + back.stateTicks + "/" + back.transitTicks);
        check(back.planet() == Planets.HALCYON_ORBIT, "destination kept: " + back.planet().id());
        CompoundTag old = v.save(registries);
        old.remove("TransitFrom");
        check(VesselRecord.load(old, registries).transitFrom.isEmpty(), "an older record has no known origin");
        h.succeed();
    }
}
