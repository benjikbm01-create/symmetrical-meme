package com.starhaven.test;

import com.starhaven.capstone.InterstellarNavArray;
import com.starhaven.discovery.Discoveries;
import com.starhaven.galaxy.DeepSpaceObservatory;
import com.starhaven.galaxy.Galaxy;
import com.starhaven.galaxy.GalaxyContent;
import com.starhaven.galaxy.GalaxyNet;
import com.starhaven.galaxy.SurveyTarget;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Stage 6D (Galaxy): the Deep-Space Observatory and the galaxy map's facts. GameTests run in the Overworld, which is
 * never a valid observatory site; the tests that need a working observatory register their position in
 * {@link DeepSpaceObservatory#TEST_SITES} (standing in for an orbit, with or without open sky) and say so.
 */
public final class GalaxyGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static DeepSpaceObservatory observatory(GameTestHelper h, BlockPos at) {
        h.setBlock(at, GalaxyContent.DEEP_SPACE_OBSERVATORY);
        return (DeepSpaceObservatory) h.getBlockEntity(at);
    }

    /** Two charted battery banks beside the observatory (200,000 E: plenty for a test). */
    private static void power(GameTestHelper h, BlockPos at) {
        for (int i = 1; i <= 2; i++) {
            h.setBlock(at.east(i), ModBlocks.BATTERY_BANK);
            ((BatteryBlockEntity) h.getBlockEntity(at.east(i))).setStored(100_000);
        }
    }

    private static void forget(ServerPlayer p) {
        var data = p.getAttachedOrCreate(com.starhaven.registry.ModAttachments.PLAYER);
        var list = new java.util.ArrayList<>(data.discoveries());
        list.removeIf(id -> id.startsWith("research_route_") || id.equals(InterstellarNavArray.ROUTE));
        p.setAttached(com.starhaven.registry.ModAttachments.PLAYER, new com.starhaven.survival.PlayerData(data.suitOxygen(), list,
            data.hints(), data.welcomed(), data.radiation(), data.dataVersion()));
    }

    /** Site, sky, target, sample and power: each missing piece is named in the status, in that order. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void observatoryNeedsSiteSkySampleAndPower(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        BlockPos abs = h.absolutePos(at);
        DeepSpaceObservatory o = observatory(h, at);
        var player = h.makeMockServerPlayerInLevel();
        forget(player);
        Discoveries.unlock(player, InterstellarNavArray.ROUTE);
        h.runAfterDelay(5, () -> {
            check(o.status().equals("wrong_place"), "the Overworld is no site (breathable air): " + o.status());
            check(!DeepSpaceObservatory.airless(h.getLevel()), "the Overworld is not airless");
            DeepSpaceObservatory.TEST_SITES.put(abs, false);
        });
        h.runAfterDelay(10, () -> {
            check(o.status().equals("no_sky"), "a site without open sky: " + o.status());
            DeepSpaceObservatory.TEST_SITES.put(abs, true);
        });
        h.runAfterDelay(15, () -> {
            check(o.status().equals("idle"), "no target yet: " + o.status());
            check(o.select(player, SurveyTargets.indexOf(SurveyTargets.ELYSIAN)), "Elysian is resolvable with the Halcyon route");
        });
        h.runAfterDelay(20, () -> {
            check(o.status().equals("needs_sample"), "target but no sample: " + o.status());
            o.setItem(0, new ItemStack(HalcyonItems.AETHER_CRYSTAL, 2));
        });
        h.runAfterDelay(25, () -> {
            check(o.status().equals("no_power"), "sample but no power: " + o.status());
            check(o.getItem(0).getCount() == 2 && !o.isCalibrated(SurveyTargets.ELYSIAN), "nothing spent without power");
            check(o.progressOf(SurveyTargets.ELYSIAN) == 0, "no progress without power");
            power(h, at);
        });
        h.runAfterDelay(45, () -> {
            check(o.status().equals("working"), "powered: " + o.status());
            check(o.isCalibrated(SurveyTargets.ELYSIAN) && o.getItem(0).isEmpty(), "the sample was spent when the survey began");
            check(o.progressOf(SurveyTargets.ELYSIAN) > 10, "progress while powered: " + o.progressOf(SurveyTargets.ELYSIAN));
            DeepSpaceObservatory.TEST_SITES.remove(abs);
            h.succeed();
        });
    }

    /** Progress only moves while powered: take the batteries away and it holds still, put them back and it resumes. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void surveyPausesWithoutPower(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        BlockPos abs = h.absolutePos(at);
        DeepSpaceObservatory.TEST_SITES.put(abs, true);
        DeepSpaceObservatory o = observatory(h, at);
        var player = h.makeMockServerPlayerInLevel();
        forget(player);
        Discoveries.unlock(player, InterstellarNavArray.ROUTE);
        o.select(player, SurveyTargets.indexOf(SurveyTargets.OBSIDIAN));
        o.setItem(1, new ItemStack(HalcyonItems.AETHER_CRYSTAL, 3));
        power(h, at);
        int[] mark = new int[1];
        h.runAfterDelay(30, () -> {
            check(o.status().equals("working"), "working: " + o.status());
            h.setBlock(at.east(1), Blocks.AIR);
            h.setBlock(at.east(2), Blocks.AIR);
        });
        h.runAfterDelay(35, () -> mark[0] = o.progressOf(SurveyTargets.OBSIDIAN));
        h.runAfterDelay(75, () -> {
            check(o.status().equals("no_power"), "unpowered: " + o.status());
            check(o.progressOf(SurveyTargets.OBSIDIAN) == mark[0], "no progress while unpowered: " + mark[0] + " -> " + o.progressOf(SurveyTargets.OBSIDIAN));
            check(o.getItem(1).getCount() == 1, "the sample was spent once (3 - 2): " + o.getItem(1).getCount());
            power(h, at);
        });
        h.runAfterDelay(100, () -> {
            check(o.progressOf(SurveyTargets.OBSIDIAN) > mark[0], "resumes with power");
            check(o.getItem(1).getCount() == 1, "resuming spends nothing more");
            DeepSpaceObservatory.TEST_SITES.remove(abs);
            h.succeed();
        });
    }

    /** A finished survey teaches the route to those near and to their crew far away, but not to a stranger far away. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void chartTeachesNearbyPlayersAndTheirCrew(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        BlockPos abs = h.absolutePos(at);
        DeepSpaceObservatory.TEST_SITES.put(abs, true);
        DeepSpaceObservatory o = observatory(h, at);
        var near = h.makeMockServerPlayerInLevel();
        var crewmate = h.makeMockServerPlayerInLevel();
        var stranger = h.makeMockServerPlayerInLevel();
        var crews = com.starhaven.crew.Crews.get(h.getLevel().getServer());
        for (var p : new ServerPlayer[]{near, crewmate, stranger}) {
            crews.leave(p);
            forget(p);
        }
        near.setPos(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 3.5);
        crewmate.setPos(abs.getX() + 200.5, abs.getY() + 1, abs.getZ());
        stranger.setPos(abs.getX() - 200.5, abs.getY() + 1, abs.getZ());
        crews.create(near, "Survey Crew");
        var crew = crews.crewOf(near.getUUID());
        crews.invite(near, crewmate);
        crews.accept(crewmate, crew.id);
        Discoveries.unlock(near, InterstellarNavArray.ROUTE);
        check(o.select(near, SurveyTargets.indexOf(SurveyTargets.ELYSIAN)), "near can pick Elysian");
        o.setItem(0, new ItemStack(HalcyonItems.AETHER_CRYSTAL, 2));
        power(h, at);
        h.runAfterDelay(20, () -> {
            check(o.status().equals("working"), "working: " + o.status());
            o.setProgressForTest(SurveyTargets.ELYSIAN, SurveyTargets.ELYSIAN.scaledTicks() - 2);
        });
        h.runAfterDelay(30, () -> {
            check(o.isCharted(SurveyTargets.ELYSIAN) && o.status().equals("charted"), "charted: " + o.status());
            check(Discoveries.knows(near, "research_route_elysian"), "the player near learned the route");
            check(Discoveries.knows(crewmate, "research_route_elysian"), "the crewmate far away learned it too");
            check(!Discoveries.knows(stranger, "research_route_elysian"), "a stranger far away did not");
            check(com.starhaven.crew.Crews.isResearch("research_route_elysian"), "routes are crew-shared research");
            check(Galaxy.charted(near, Planets.ELYSIAN_STAR), "the galaxy map shows Elysian charted for them");
            // a visitor learns it later from the charted observatory
            stranger.setPos(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 2.5);
        });
        h.runAfterDelay(60, () -> {
            check(Discoveries.knows(stranger, "research_route_elysian"), "a visitor learns the charted route");
            crews.leave(near);
            crews.leave(crewmate);
            DeepSpaceObservatory.TEST_SITES.remove(abs);
            h.succeed();
        });
    }

    /** The chain: Halcyon's route resolves Elysian and Obsidian; either of those resolves Nyx. No luck involved. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void discoveryChainIsGated(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        forget(p);
        check(!SurveyTargets.ELYSIAN.resolvable(p) && !SurveyTargets.OBSIDIAN.resolvable(p) && !SurveyTargets.NYX.resolvable(p),
            "nothing resolvable without the Halcyon route");
        check(!Galaxy.resolvable(p, Planets.ELYSIAN_STAR) && Galaxy.resolvable(p, Planets.HALCYON_STAR), "Halcyon is named, Elysian not");
        BlockPos at = new BlockPos(2, 1, 2);
        DeepSpaceObservatory o = observatory(h, at);
        check(!o.select(p, SurveyTargets.indexOf(SurveyTargets.ELYSIAN)), "the server refuses an unresolvable target");
        check(o.selected() == null, "nothing selected");
        Discoveries.unlock(p, InterstellarNavArray.ROUTE);
        check(SurveyTargets.ELYSIAN.resolvable(p) && SurveyTargets.OBSIDIAN.resolvable(p), "Halcyon route: Elysian and Obsidian");
        check(!SurveyTargets.NYX.resolvable(p), "Nyx still needs a second star");
        check(!o.select(p, SurveyTargets.indexOf(SurveyTargets.NYX)), "Nyx refused");
        Discoveries.unlock(p, "research_route_obsidian");
        check(SurveyTargets.NYX.resolvable(p), "Obsidian charted: Nyx resolvable");
        forget(p);
        Discoveries.unlock(p, InterstellarNavArray.ROUTE);
        Discoveries.unlock(p, "research_route_elysian");
        check(SurveyTargets.NYX.resolvable(p) && o.select(p, SurveyTargets.indexOf(SurveyTargets.NYX)), "Elysian charted: Nyx resolvable");
        // samples: Halcyon's crystal for the near stars, the Sun's materials for Nyx (nothing from the new worlds)
        check(SurveyTargets.ELYSIAN.calibration().getFirst().get() == HalcyonItems.AETHER_CRYSTAL, "Elysian: Aether Crystal");
        check(SurveyTargets.NYX.calibration().stream().allMatch(part -> part.get() == ModItems.SUPERCONDUCTOR || part.get() == ModItems.PHOTONIC_CRYSTAL),
            "Nyx: Superconductor + Photonic Crystal");
        check(com.starhaven.space.Travel.routeResearch(Planets.NYX_STAR).equals(SurveyTargets.NYX.result()), "the survey teaches the id Travel checks");
        check(com.starhaven.space.Travel.routeResearch(Planets.ELYSIAN_STAR).equals(SurveyTargets.ELYSIAN.result()), "Elysian too");
        h.succeed();
    }

    /** The sample is spent once per target: a second stack stays; switching away and back keeps calibration and progress. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void sampleIsConsumedOnce(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        BlockPos abs = h.absolutePos(at);
        DeepSpaceObservatory.TEST_SITES.put(abs, true);
        DeepSpaceObservatory o = observatory(h, at);
        var p = h.makeMockServerPlayerInLevel();
        forget(p);
        Discoveries.unlock(p, InterstellarNavArray.ROUTE);
        Discoveries.unlock(p, "research_route_obsidian");
        o.select(p, SurveyTargets.indexOf(SurveyTargets.NYX));
        o.setItem(0, new ItemStack(ModItems.SUPERCONDUCTOR, 2));
        o.setItem(1, new ItemStack(ModItems.PHOTONIC_CRYSTAL, 2));
        power(h, at);
        int[] mark = new int[1];
        h.runAfterDelay(20, () -> {
            check(o.isCalibrated(SurveyTargets.NYX) && o.isEmpty(), "both parts spent: " + o.getItem(0) + " " + o.getItem(1));
            o.setItem(0, new ItemStack(ModItems.SUPERCONDUCTOR, 2));
            o.setItem(1, new ItemStack(ModItems.PHOTONIC_CRYSTAL, 2));
        });
        h.runAfterDelay(40, () -> {
            check(o.getItem(0).getCount() == 2 && o.getItem(1).getCount() == 2, "a second sample is not taken");
            mark[0] = o.progressOf(SurveyTargets.NYX);
            check(o.select(p, SurveyTargets.indexOf(SurveyTargets.ELYSIAN)), "switch to Elysian");
        });
        h.runAfterDelay(50, () -> {
            check(o.status().equals("needs_sample"), "Elysian needs its own sample (Nyx's parts do not count): " + o.status());
            check(o.select(p, SurveyTargets.indexOf(SurveyTargets.NYX)), "back to Nyx");
        });
        h.runAfterDelay(70, () -> {
            check(o.status().equals("working") && o.progressOf(SurveyTargets.NYX) > mark[0], "Nyx resumes where it was, no new sample");
            check(o.getItem(0).getCount() == 2 && o.getItem(1).getCount() == 2, "still nothing more spent");
            DeepSpaceObservatory.TEST_SITES.remove(abs);
            h.succeed();
        });
    }

    /** The map's crossing figures agree with the journeys themselves, and the server's facts keep private pads private. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void galaxyFiguresAndPadsAreHonest(GameTestHelper h) {
        var viridia = com.starhaven.world.Planets.VIRIDIA;
        check(Planets.interstellarTicks(Planets.SOL, Planets.HALCYON_STAR) == Planets.interstellarTicks(Planets.EARTH_ORBIT, viridia),
            "star figures match place figures (time)");
        check(Planets.interstellarFuel(Planets.SOL, Planets.HALCYON_STAR) == Planets.interstellarFuel(Planets.EARTH_ORBIT, viridia),
            "star figures match place figures (fuel)");
        check(Planets.interstellarTicks(Planets.SOL, Planets.HALCYON_STAR) == 20 * 60 * 20, "Halcyon: 20 minutes");
        check(Galaxy.crossingFuel(Planets.SOL, Planets.HALCYON_STAR) == 2400, "Halcyon: 2,400 base fuel");
        check(Galaxy.crossingFuel(Planets.HALCYON_STAR, Planets.ELYSIAN_STAR) < Galaxy.crossingFuel(Planets.SOL, Planets.ELYSIAN_STAR),
            "Elysian is closer from Halcyon");
        var owner = h.makeMockServerPlayerInLevel();
        var other = h.makeMockServerPlayerInLevel();
        var crews = com.starhaven.crew.Crews.get(h.getLevel().getServer());
        crews.leave(owner);
        crews.leave(other);
        var data = com.starhaven.space.SpaceData.get(h.getLevel().getServer());
        var priv = data.addDock("Galaxy Test Private", h.getLevel().dimension(), h.absolutePos(new BlockPos(1, 1, 1)), Direction.NORTH, -1);
        priv.owner = owner.getUUID();
        priv.ownerName = "owner";
        priv.access = com.starhaven.space.Dock.Access.PRIVATE;
        var open = data.addDock("Galaxy Test Public", h.getLevel().dimension(), h.absolutePos(new BlockPos(3, 1, 1)), Direction.NORTH, -1);
        try {
            check(pads(GalaxyNet.info(owner)).contains("Galaxy Test Private"), "the owner sees their private pad");
            check(!pads(GalaxyNet.info(other)).contains("Galaxy Test Private"), "others never see it");
            check(pads(GalaxyNet.info(other)).contains("Galaxy Test Public"), "public pads show for everyone");
            check(GalaxyNet.info(owner).getString("here").equals("earth"), "here: Earth (the Overworld)");
        } finally {
            data.removeDock(priv);
            data.removeDock(open);
        }
        h.succeed();
    }

    private static java.util.List<String> pads(CompoundTag info) {
        return info.getList("docks", Tag.TAG_COMPOUND).stream().map(t -> ((CompoundTag) t).getString("name")).toList();
    }
}
