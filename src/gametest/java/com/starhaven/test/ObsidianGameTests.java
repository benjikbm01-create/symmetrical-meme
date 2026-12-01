package com.starhaven.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.starhaven.Starhaven;
import com.starhaven.creature.CreatureSpawning;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.Species;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.industry.EnvironmentGenerator;
import com.starhaven.obsidian.DeepDrill;
import com.starhaven.obsidian.FissureTap;
import com.starhaven.obsidian.InfernumHeat;
import com.starhaven.obsidian.LightningHarvester;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.obsidian.ObsidianItems;
import com.starhaven.obsidian.ObsidianPlanets;
import com.starhaven.obsidian.ObsidianSites;
import com.starhaven.obsidian.ObsidianSpecies;
import com.starhaven.obsidian.ObsidianTerrain;
import com.starhaven.obsidian.StormCapacitor;
import com.starhaven.obsidian.TempestStorms;
import com.starhaven.registry.ModItems;
import com.starhaven.science.Research;
import com.starhaven.space.Travel;
import com.starhaven.survival.Suits;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.loot.LootTable;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Stage 6F: the Obsidian system. Places and travel data, the datapack (dimensions, biomes, surfaces, caverns), the
 * three machines' location rules (the Lightning Harvester only gains energy from strikes and conserves it; the Fissure
 * Tap only works on fissures; the Deep Drill only over a lode and only with power), Tempest's storm schedule and
 * shelter rules, Infernum's radiant heat and the shield, the six species' spawn rules, the salvage sites and the
 * research/blueprints. The GameTest server has only the overworld: worlds are built from blocks or sampled from their
 * noise settings; {@code runObsidianCheck} generates them for real.
 */
public final class ObsidianGameTests implements FabricGameTest {

    private static final String[] WORLDS = {"ferrus", "tempest", "infernum"};

    private static void check(boolean c, String message) {
        if (!c) throw new GameTestAssertException(message);
    }

    private static JsonObject lang() {
        try (var in = ObsidianGameTests.class.getResourceAsStream("/assets/starhaven/lang/en_us.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new GameTestAssertException("en_us.json: " + e);
        }
    }

    private static LevelStem stem(GameTestHelper h, String world) {
        var server = h.getLevel().getServer();
        var res = server.getResourceManager().getResource(Starhaven.id("dimension/" + world + ".json")).orElseThrow(
            () -> new GameTestAssertException("no dimension file for " + world));
        try (Reader r = res.openAsReader()) {
            var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
            return LevelStem.CODEC.parse(ops, JsonParser.parseReader(r)).getOrThrow(e -> new GameTestAssertException(world + ": " + e));
        } catch (java.io.IOException e) {
            throw new GameTestAssertException(world + ": " + e);
        }
    }

    private static DensityFunction density(GameTestHelper h, String world) {
        var access = h.getLevel().registryAccess();
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, Starhaven.id(world)));
        return RandomState.create(settings.value(), access.lookupOrThrow(Registries.NOISE), 20261201L).router().finalDensity();
    }

    private static int surface(DensityFunction fd, int x, int z) {
        for (int y = 260; y > -60; y--) if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) return y;
        return -64;
    }

    static ServerPlayer survivalPlayer(GameTestHelper h, String name) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), ClientInformation.createDefault()) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        try {   // no spawn protection for the test player (it would swallow the damage under test)
            var f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            f.setAccessible(true);
            f.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("spawnInvulnerableTime: " + e);
        }
        return p;
    }

    private static void floor(GameTestHelper h, int y, int size, net.minecraft.world.level.block.Block b) {
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) h.setBlock(new BlockPos(x, y, z), b);
    }

    // ================================================================== places and data

    @GameTest(template = EMPTY_STRUCTURE)
    public void obsidianPlacesAndTravel(GameTestHelper h) {
        StringBuilder report = new StringBuilder();
        for (Planet p : ObsidianPlanets.ALL) {
            check(Planets.ALL.contains(p), p.id() + " is in Planets.ALL");
            check(p.system().equals("obsidian") && Planets.star(p) == Planets.OBSIDIAN_STAR, p.id() + " belongs to the Obsidian star");
            check(Planets.byId(p.id()).orElseThrow() == p && Planets.of(p.dimension()).orElseThrow() == p, p.id() + " looks up");
            check(Planets.orbitOf(p) == ObsidianPlanets.OBSIDIAN_ORBIT, p.id() + " stages through Obsidian orbit");
            check(Planets.interstellar(Planets.EARTH_ORBIT, p) && Planets.interstellar(Planets.HALCYON_ORBIT, p), p.id() + " is across the gap");
            check(Travel.routeResearch(Planets.EARTH_ORBIT, p).equals("research_route_obsidian"), p.id() + " needs research_route_obsidian");
        }
        check(Planets.surfaceOf(ObsidianPlanets.OBSIDIAN_ORBIT) == ObsidianPlanets.FERRUS, "the orbit looks down on Ferrus");
        for (String w : WORLDS) {
            Planet p = Planets.byId(w).orElseThrow();
            check(!p.breathable(), w + " is unbreathable");
            int up = Planets.fuelCost(p, ObsidianPlanets.OBSIDIAN_ORBIT), down = Planets.fuelCost(ObsidianPlanets.OBSIDIAN_ORBIT, p);
            check(up > down && down > 0, w + ": climbing costs more than descending (" + up + " / " + down + ")");
            check(Planets.distanceKm(ObsidianPlanets.FERRUS, p) > 0 || p == ObsidianPlanets.FERRUS, w + " has an in-system distance");
            report.append(w).append(" climb ").append(up).append(" descent ").append(down).append("; ");
        }
        check(Planets.fuelCost(ObsidianPlanets.FERRUS, ObsidianPlanets.OBSIDIAN_ORBIT) > Planets.fuelCost(ObsidianPlanets.TEMPEST, ObsidianPlanets.OBSIDIAN_ORBIT),
            "Ferrus' gravity makes the costliest climb in the system");
        check(ObsidianPlanets.FERRUS.gravity() > 1.3 && ObsidianPlanets.FERRUS.has(Planet.Hazard.COLD), "Ferrus: heavy and cold");
        check(ObsidianPlanets.TEMPEST.has(Planet.Hazard.DARK) && EnvironmentGenerator.windDensity(ObsidianPlanets.TEMPEST_KEY) > 1.5,
            "Tempest: dark for solar, strong wind");
        check(ObsidianPlanets.INFERNUM.has(Planet.Hazard.HEAT), "Infernum is hot");
        check(Planets.interstellarTicks(Planets.EARTH_ORBIT, ObsidianPlanets.FERRUS) > Planets.INTERSTELLAR_TICKS, "Obsidian is farther than Halcyon");
        Starhaven.LOG.info("[gametest] Obsidian travel: {}", report);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void obsidianWorldsLoadWithSaneTerrain(GameTestHelper h) {
        StringBuilder report = new StringBuilder();
        for (String world : new String[]{"obsidian_orbit", "ferrus", "tempest", "infernum"}) {
            LevelStem stem = stem(h, world);
            var biomes = stem.generator().getBiomeSource().possibleBiomes();
            check(!biomes.isEmpty() && biomes.stream().allMatch(b -> b.unwrapKey().orElseThrow().location().getNamespace().equals(Starhaven.MOD_ID)),
                world + " uses its own biomes");
            check(world.equals("obsidian_orbit") ? biomes.size() == 1 : biomes.size() == 3, world + ": " + biomes.size() + " biomes");
        }
        check(stem(h, "infernum").type().value().ultraWarm(), "Infernum is ultrawarm");
        for (String world : WORLDS) {
            DensityFunction fd = density(h, world);
            java.util.List<Integer> ys = new java.util.ArrayList<>();
            for (int gx = -6; gx < 6; gx++) for (int gz = -6; gz < 6; gz++) ys.add(surface(fd, gx * 113 + 7, gz * 101 + 3));
            java.util.Collections.sort(ys);
            int n = ys.size(), lo = ys.get(n / 20), hi = ys.get(n - 1 - n / 20), origin = surface(fd, 0, 0);
            int around = Math.abs(surface(fd, 12, 9) - origin);
            check(hi - lo >= 20 && hi < 250 && lo > 20, world + ": varied surface " + lo + ".." + hi);
            check(Math.abs(origin - (world.equals("ferrus") ? 70 : world.equals("tempest") ? 72 : 64)) <= 3 && around <= 3,
                world + ": flat landing ground at the origin (" + origin + ", +" + around + ")");
            // caverns: air below the surface on Ferrus and Infernum
            int air = 0, samples = 0;
            for (int i = 0; i < 400; i++) {
                int x = (i % 20) * 37 - 370, z = (i / 20) * 41 - 410, y = -40 + (i * 7) % 70;
                samples++;
                if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) <= 0) air++;
            }
            if (!world.equals("tempest")) check(air > samples / 50 && air < samples / 2, world + ": deep caverns, not swiss cheese (" + air + "/" + samples + ")");
            report.append(String.format("%s %d..%d origin %d caverns %d/%d; ", world, lo, hi, origin, air, samples));
        }
        // Tempest: valleys cut far below the plains
        int valley = 0;
        DensityFunction td = density(h, "tempest");
        for (int i = 0; i < 900; i++) if (surface(td, (i % 30) * 17 - 255, (i / 30) * 17 - 255 + 900) < ObsidianTerrain.TEMPEST_VALLEY_FLOOR + 8) valley++;
        check(valley > 5 && valley < 300, "Tempest has sheltered valleys: " + valley + "/900 columns");
        report.append("tempest valley columns ").append(valley).append("/900");
        Starhaven.LOG.info("[gametest] Obsidian terrain: {}", report);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void obsidianContentRegisteredAndNamed(GameTestHelper h) {
        JsonObject lang = lang();
        for (var item : List.of(ObsidianItems.FERRITE_INGOT, ObsidianItems.STORM_CELL, ObsidianItems.INFERNITE_INGOT, ObsidianItems.DEEP_DRILL,
            ObsidianItems.LIGHTNING_HARVESTER, ObsidianItems.STORM_CAPACITOR, ObsidianItems.FISSURE_TAP, ObsidianItems.SUIT_RADIANT_SHIELD)) {
            check(lang.has(item.getDescriptionId()), "name of " + item.getDescriptionId());
        }
        for (String r : List.of("research_ferrus_metallurgy", "research_storm_electrics", "research_thermal_engineering")) {
            Research res = java.util.Arrays.stream(Research.values()).filter(x -> x.id().equals(r)).findFirst().orElseThrow();
            check(lang.has("research.starhaven." + r + ".unlocks"), r + " explains what it unlocks");
            check(FabricatorRecipes.all().stream().anyMatch(x -> r.equals(x.requiresDiscovery())), r + " unlocks blueprints");
            check(res.sample() != null && res.samples == 1, r + " sample");
        }
        check(FabricatorRecipes.byId("suit_radiant_shield").map(x -> "research_halcyon_survey".equals(x.requiresDiscovery())).orElse(false),
            "the Radiant Heat Shield is made before the trip (Halcyon Survey)");
        for (Discovery d : com.starhaven.obsidian.ObsidianScience.DISCOVERIES) {
            check(Discoveries.byId(d.id()).isPresent() && lang.has("discovery.starhaven." + d.id()) && lang.has("discovery.starhaven." + d.id() + ".text"),
                d.id() + " is a scan target with text");
        }
        check(Discoveries.of(ObsidianBlocks.FERRUS_LODE.defaultBlockState()).map(Discovery::id).orElse("").equals("ferrus_lode"), "the scanner knows lodes");
        for (int i = 1; i <= 8; i++) check(lang.has("handbook.starhaven." + List.of("obsidian_system", "place_obsidian_orbit", "place_ferrus",
            "place_tempest", "place_infernum", "obsidian_equipment", "obsidian_materials", "obsidian_system").get(i - 1) + ".text"), "PDA chapter " + i);
        var server = h.getLevel().getServer();
        for (String adv : List.of("obsidian_arrival", "obsidian_ferrus", "obsidian_ferrite", "obsidian_deep_drill", "obsidian_tempest",
            "obsidian_storm", "obsidian_lightning", "obsidian_infernum", "obsidian_radiant_shield", "obsidian_fissure_tap")) {
            check(server.getAdvancements().get(Starhaven.id(adv)) != null, "advancement " + adv);
        }
        h.succeed();
    }

    // ================================================================== machines

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void lightningHarvesterOnlyGainsFromStrikes(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos harvester = new BlockPos(2, 2, 2), rod = harvester.above(), cap = harvester.east();
        h.setBlock(harvester, ObsidianBlocks.LIGHTNING_HARVESTER);
        h.setBlock(rod, Blocks.LIGHTNING_ROD);
        h.setBlock(cap, ObsidianBlocks.STORM_CAPACITOR);
        h.runAfterDelay(60, () -> {
            LightningHarvester lh = (LightningHarvester) l.getBlockEntity(h.absolutePos(harvester));
            StormCapacitor sc = (StormCapacitor) l.getBlockEntity(h.absolutePos(cap));
            check(lh.stored() == 0 && sc.stored() == 0, "no strikes, no energy: " + lh.stored() + " / " + sc.stored());
            TempestStorms.strike(l, h.absolutePos(new BlockPos(6, 1, 6)));      // open ground: nothing
            check(lh.stored() == 0, "a strike elsewhere charges nothing");
            TempestStorms.strike(l, h.absolutePos(rod));
            check(lh.stored() == LightningHarvester.PER_STRIKE && lh.strikes() == 1, "a strike on the rod stores " + lh.stored());
            h.runAfterDelay(80, () -> {
                long total = lh.stored() + sc.stored();
                check(sc.stored() > 0, "the harvester passed its charge into the Storm Capacitor: " + sc.stored());
                check(total == LightningHarvester.PER_STRIKE, "energy conserved (no consumers): " + total);
                Starhaven.LOG.info("[gametest] harvester after strike: harvester {} capacitor {}", lh.stored(), sc.stored());
                h.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void fissureTapOnlyWorksOnAFissure(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos bare = new BlockPos(1, 2, 1), one = new BlockPos(4, 2, 1), two = new BlockPos(7, 2, 1);
        h.setBlock(bare.below(), ObsidianBlocks.INFERNUM_BASALT);
        h.setBlock(one.below(), ObsidianBlocks.MAGMA_FISSURE);
        h.setBlock(two.below(), ObsidianBlocks.MAGMA_FISSURE);
        h.setBlock(two.below().east(), ObsidianBlocks.MAGMA_FISSURE);
        h.setBlock(two.below(2), ObsidianBlocks.MAGMA_FISSURE);
        for (BlockPos p : List.of(bare, one, two)) h.setBlock(p, ObsidianBlocks.FISSURE_TAP);
        h.runAfterDelay(45, () -> {
            long a = ((FissureTap) l.getBlockEntity(h.absolutePos(bare))).output();
            long b = ((FissureTap) l.getBlockEntity(h.absolutePos(one))).output();
            long c = ((FissureTap) l.getBlockEntity(h.absolutePos(two))).output();
            check(a == 0, "no fissure, no power: " + a);
            check(b == FissureTap.PER_FISSURE, "one fissure: " + b);
            check(c == (long) FissureTap.PER_FISSURE * FissureTap.MAX_FISSURES, "three fissure blocks, capped at two: " + c);
            check(c > 105, "beats the best Geothermal Generator (105 E/t)");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void deepDrillNeedsALodeAndPower(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos drill = new BlockPos(2, 6, 2), cap = drill.west(), chest = drill.east(), bare = new BlockPos(7, 6, 7), unpowered = new BlockPos(7, 6, 2);
        for (int dx = -1; dx <= 1; dx++) h.setBlock(drill.offset(dx, -3, 0), ObsidianBlocks.FERRUS_LODE);
        h.setBlock(unpowered.below(3), ObsidianBlocks.FERRUS_LODE);
        h.setBlock(drill, ObsidianBlocks.DEEP_DRILL);
        h.setBlock(cap, ObsidianBlocks.STORM_CAPACITOR);
        h.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        h.setBlock(bare, ObsidianBlocks.DEEP_DRILL);
        h.setBlock(bare.west(), ObsidianBlocks.STORM_CAPACITOR);
        h.setBlock(unpowered, ObsidianBlocks.DEEP_DRILL);
        h.runAfterDelay(2, () -> {
            ((StormCapacitor) l.getBlockEntity(h.absolutePos(cap))).setStored(StormCapacitor.CAPACITY);
            ((StormCapacitor) l.getBlockEntity(h.absolutePos(bare.west()))).setStored(StormCapacitor.CAPACITY);
        });
        h.runAfterDelay(260, () -> {
            DeepDrill d = (DeepDrill) l.getBlockEntity(h.absolutePos(drill));
            ChestBlockEntity c = (ChestBlockEntity) l.getBlockEntity(h.absolutePos(chest));
            int iron = 0, other = 0;
            for (int i = 0; i < c.getContainerSize(); i++) {
                ItemStack s = c.getItem(i);
                if (s.is(Items.RAW_IRON)) iron += s.getCount();
                else if (!s.isEmpty()) other += s.getCount();
            }
            check(d.lodes() == 3, "three lodes in reach: " + d.lodes());
            check(iron >= 3, "raw iron delivered into the chest: " + iron);
            check(other >= 1, "a by-product (copper every 3rd cycle): " + other);
            long left = ((StormCapacitor) l.getBlockEntity(h.absolutePos(cap))).stored();
            check(left < StormCapacitor.CAPACITY - 200L * DeepDrill.POWER, "it drew 120 E/t: " + (StormCapacitor.CAPACITY - left));
            DeepDrill b = (DeepDrill) l.getBlockEntity(h.absolutePos(bare));
            check(b.lodes() == 0 && b.isEmpty() && ((StormCapacitor) l.getBlockEntity(h.absolutePos(bare.west()))).stored() == StormCapacitor.CAPACITY,
                "no lode: nothing drilled, no power drawn");
            DeepDrill u = (DeepDrill) l.getBlockEntity(h.absolutePos(unpowered));
            check(u.lodes() == 1 && u.isEmpty(), "a lode but no power: nothing");
            Starhaven.LOG.info("[gametest] deep drill: {} raw iron + {} by-products in 260 ticks", iron, other);
            h.succeed();
        });
    }

    // ================================================================== hazards

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void tempestStormScheduleAndShelter(GameTestHelper h) {
        long start = TempestStorms.CYCLE - TempestStorms.OFFSET;    // phase 0
        check(TempestStorms.intensity(start + 1000) == 1f, "full storm 50 s in");
        check(TempestStorms.intensity(start + 5) > 0 && TempestStorms.intensity(start + 5) < 0.1f, "ramps up");
        check(TempestStorms.intensity(start + TempestStorms.LENGTH + 10) == 0, "clear after 4 minutes");
        check(TempestStorms.warning(start - 100) && !TempestStorms.warning(start + 100), "a 45-second warning before");
        check(TempestStorms.secondsToStorm(start - 600) == 30 && TempestStorms.secondsLeft(start + 1200) == 180, "PDA countdowns");
        int stormy = 0;
        for (long t = 0; t < TempestStorms.CYCLE; t += 20) if (TempestStorms.storm(t)) stormy++;
        check(Math.abs(stormy - TempestStorms.LENGTH / 20) <= 1, "4 of every 12 minutes: " + stormy + " s");
        // shelter: a roof blocks the sky; a lightning rod taller than you protects
        ServerLevel l = h.getLevel();
        ServerPlayer p = survivalPlayer(h, "tempest-test");
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        p.teleportTo(l, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        h.setBlock(new BlockPos(6, 1, 3), Blocks.STONE);
        for (int y = 2; y <= 4; y++) h.setBlock(new BlockPos(6, y, 3), ObsidianBlocks.SPIRE_ROCK);
        h.setBlock(new BlockPos(6, 5, 3), Blocks.LIGHTNING_ROD);
        check(TempestStorms.protectedByRod(l, p), "a rod (on a spire column) taller than you within 12 blocks protects");
        check(TempestStorms.conductorTop(l, h.absolutePos(new BlockPos(5, 1, 3)), 10).equals(h.absolutePos(new BlockPos(6, 5, 3))),
            "strikes seek the top of the conductor column");
        h.setBlock(new BlockPos(3, 5, 3), Blocks.STONE);
        check(!TempestStorms.exposed(l, p), "under a roof you are not exposed");
        TempestStorms.forget(p);
        l.getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void infernumRadiantHeatAndTheShield(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        h.setBlock(new BlockPos(1, 1, 1), ObsidianBlocks.MAGMA_FISSURE);
        check(InfernumHeat.radiantAt(l, h.absolutePos(new BlockPos(3, 2, 2))), "radiant heat 2 blocks from a fissure");
        check(!InfernumHeat.radiantAt(l, h.absolutePos(new BlockPos(9, 2, 9))), "none 8 blocks away");
        ServerPlayer p = survivalPlayer(h, "infernum-test");
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 2));
        p.teleportTo(l, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        float before = p.getHealth();
        boolean hurt = com.starhaven.test.ObsidianGameTests.tickHeat(l, p);
        check(hurt && p.getHealth() < before, "an unshielded suit is burned: " + before + " -> " + p.getHealth());
        p.setHealth(20);
        p.invulnerableTime = 0;
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        check(Suits.install(p, InfernumHeat.MODULE).equals("message.starhaven.module_installed"), "the module installs");
        check(!tickHeat(l, p) && p.getHealth() == 20, "the Radiant Heat Shield reflects it");
        l.getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** InfernumHeat.tick is package-private to the mod; the test drives it through reflection. */
    static boolean tickHeat(ServerLevel l, ServerPlayer p) {
        try {
            var m = InfernumHeat.class.getDeclaredMethod("tick", ServerLevel.class, ServerPlayer.class);
            m.setAccessible(true);
            return (boolean) m.invoke(null, l, p);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("InfernumHeat.tick: " + e);
        }
    }

    // ================================================================== wildlife

    @GameTest(template = EMPTY_STRUCTURE)
    public void obsidianSpeciesSpawnRules(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        JsonObject lang = lang();
        for (Species sp : ObsidianSpecies.ALL) {
            check(Creatures.type(sp) != null && lang.has("entity.starhaven." + sp.id())
                && lang.get("discovery.starhaven." + sp.discoveryId() + ".text").getAsString().split("\n").length == 4, sp.id() + " registered with text");
            check(Discoveries.byId(sp.discoveryId()).map(d -> d.where().equals(sp.planet())).orElse(false), sp.id() + " files under " + sp.planet());
            check(!CreatureSpawning.canSpawn(sp, l, MobSpawnType.NATURAL, h.absolutePos(new BlockPos(2, 2, 2)), l.random), sp.id() + " never spawns on Earth");
        }
        // Ferrus: grazers on rock near lichen; ferrowings near magnetite
        floor(h, 1, 9, ObsidianBlocks.FERRUS_ROCK);
        BlockPos stand = h.absolutePos(new BlockPos(4, 2, 4));
        check(!CreatureSpawning.habitatAllows(ObsidianSpecies.ORE_GRAZER, l, stand), "no lichen, no grazer");
        h.setBlock(new BlockPos(6, 2, 6), ObsidianBlocks.METAL_LICHEN);
        check(CreatureSpawning.habitatAllows(ObsidianSpecies.ORE_GRAZER, l, stand), "a grazer on rock near lichen");
        check(!CreatureSpawning.habitatAllows(ObsidianSpecies.ORE_GRAZER, l, stand.above(4)), "not in mid-air");
        BlockPos air = h.absolutePos(new BlockPos(3, 6, 3));
        check(!CreatureSpawning.habitatAllows(ObsidianSpecies.FERROWING, l, air), "no magnetite, no ferrowing");
        for (int y = 2; y < 6; y++) h.setBlock(new BlockPos(1, y, 1), ObsidianBlocks.MAGNETITE);
        check(CreatureSpawning.habitatAllows(ObsidianSpecies.FERROWING, l, air), "a ferrowing near a formation, 4 over the ground");
        // Infernum: beetle and ray near a fissure
        floor(h, 1, 9, ObsidianBlocks.INFERNUM_BASALT);
        check(!CreatureSpawning.habitatAllows(ObsidianSpecies.SLAG_BEETLE, l, stand), "no fissure, no beetle");
        check(!CreatureSpawning.habitatAllows(ObsidianSpecies.EMBER_RAY, l, h.absolutePos(new BlockPos(4, 7, 4))), "no fissure, no ray");
        h.setBlock(new BlockPos(7, 1, 7), ObsidianBlocks.MAGMA_FISSURE);
        check(CreatureSpawning.habitatAllows(ObsidianSpecies.SLAG_BEETLE, l, stand), "a beetle near a fissure");
        check(CreatureSpawning.habitatAllows(ObsidianSpecies.EMBER_RAY, l, h.absolutePos(new BlockPos(4, 7, 4))), "a ray 5 over the ground near a fissure");
        check(!CreatureSpawning.habitatAllows(ObsidianSpecies.EMBER_RAY, l, h.absolutePos(new BlockPos(4, 1 + 40, 4))), "not 40 up");
        // Tempest: skimmers over the turf, snails beside storm grass
        floor(h, 1, 9, ObsidianBlocks.TEMPEST_TURF);
        check(CreatureSpawning.habitatAllows(ObsidianSpecies.STORM_SKIMMER, l, h.absolutePos(new BlockPos(4, 7, 4))), "a skimmer 5 over the plains");
        check(!CreatureSpawning.habitatAllows(ObsidianSpecies.STORM_SKIMMER, l, h.absolutePos(new BlockPos(4, 30, 4))), "not 28 up");
        check(!CreatureSpawning.habitatAllows(ObsidianSpecies.COIL_SNAIL, l, stand), "no storm grass, no snail");
        h.setBlock(new BlockPos(6, 2, 4), ObsidianBlocks.STORM_GRASS);
        check(CreatureSpawning.habitatAllows(ObsidianSpecies.COIL_SNAIL, l, stand), "a snail beside storm grass");
        h.succeed();
    }

    // ================================================================== sites

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void salvageSitesHoldSuppliesAndRecorders(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (ObsidianSites.World w : ObsidianSites.World.values()) {
            var s = ObsidianSites.siteOf(4242L, w, 0, 0);
            double d = Math.hypot(s.x(), s.z());
            check(d > 60 && d < 300, w + " site near the landing area but not on it: " + (int) d);
            check(server.reloadableRegistries().getLootTable(ObsidianSites.loot(w)) != LootTable.EMPTY, w + " cache table");
            check(server.reloadableRegistries().getLootTable(ObsidianSites.recorderLoot(w)) != LootTable.EMPTY, w + " recorder table");
        }
        floor(h, 1, 10, ObsidianBlocks.TEMPEST_STONE);
        var built = ObsidianSites.build(h.getLevel(), ObsidianSites.World.TEMPEST, h.absolutePos(new BlockPos(5, 2, 5)), Direction.NORTH, h.getLevel().random);
        var rec = (RandomizableContainer) h.getLevel().getBlockEntity(built.recorder());
        var cache = (RandomizableContainer) h.getLevel().getBlockEntity(built.cache());
        check(rec != null && cache != null && !built.cache().equals(built.recorder()), "two containers");
        rec.unpackLootTable(null);
        boolean log = false;
        for (int i = 0; i < rec.getContainerSize(); i++) log |= rec.getItem(i).is(ObsidianItems.STORM_STATION_LOG);
        check(log, "the station's recorder holds the Storm Station Log");
        check(cache.getLootTable() != null && cache.getLootTable().location().getPath().equals("chests/obsidian_site_tempest"), "supplies table");
        check(h.getLevel().getBlockState(built.cache()).is(Blocks.BARREL), "barrels");
        h.succeed();
    }
}
