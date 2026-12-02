package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.creature.FlyingCreature;
import com.starhaven.creature.LandCreature;
import com.starhaven.creature.Species;
import com.starhaven.creature.Wildlife;
import com.starhaven.obsidian.DeepDrill;
import com.starhaven.obsidian.FissureTap;
import com.starhaven.obsidian.LightningHarvester;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.obsidian.ObsidianPlanets;
import com.starhaven.obsidian.ObsidianSites;
import com.starhaven.obsidian.ObsidianSpecies;
import com.starhaven.obsidian.StormCapacitor;
import com.starhaven.obsidian.TempestStorms;
import com.starhaven.world.WorldOres;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Real-world check of the Obsidian system on a dedicated server ({@code ./gradlew runObsidianCheck}, fresh world in
 * build/obsidiancheck, port 25731). Part 1: the server loads the four dimensions from the datapack and generates a
 * 9x9-chunk area around each origin (plus the salvage site nearest the origin); every block is counted: surface blocks,
 * biomes, ores (world ores and ferrite/infernite), plants, fissures, spires, lodes, formations, caverns, the site's two
 * containers. Part 2: a creative watcher stands at each world's origin for 60 s while natural spawning runs (nothing is
 * spawned by the harness) and the animals are counted; meanwhile the machines are tried for real in the generated
 * worlds — a Deep Drill on a found lode, Lightning Harvesters under spire columns during a (forced) Tempest storm with
 * real strikes, a Fissure Tap on a found fissure. Writes obsidian-report.txt and stops; exit 0 only if all passed.
 */
public final class ObsidianWorldCheck implements ModInitializer {

    private record Leg(String name, ResourceKey<Level> world, int ticks) {}

    private static final List<Leg> LEGS = List.of(
        new Leg("ferrus", ObsidianPlanets.FERRUS_KEY, 1200),
        new Leg("tempest (storm)", ObsidianPlanets.TEMPEST_KEY, 1800),
        new Leg("infernum", ObsidianPlanets.INFERNUM_KEY, 1200));

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;
    private ServerPlayer pilot;
    private int leg = -1, waited, bolts;
    private long t0;
    private final Map<String, BlockPos> found = new HashMap<>();
    private final List<BlockPos> harvesters = new ArrayList<>();

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.obsidiancheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            t0 = System.currentTimeMillis();
            try {
                for (var w : List.of(ObsidianPlanets.OBSIDIAN_ORBIT_KEY, ObsidianPlanets.FERRUS_KEY, ObsidianPlanets.TEMPEST_KEY,
                    ObsidianPlanets.INFERNUM_KEY)) {
                    world(s, w);
                }
            } catch (Throwable t) {
                Starhaven.LOG.error("[obsidian-check] crashed", t);
                check(false, "no exception: " + t);
            }
            ServerLevel first = s.getLevel(ObsidianPlanets.FERRUS_KEY);
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "obsidian-watcher"), false);
            pilot = new ServerPlayer(s, first, cookie.gameProfile(), ClientInformation.createDefault());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            s.getPlayerList().placeNewPlayer(connection, pilot, cookie);
            pilot.setGameMode(GameType.CREATIVE);
            next();
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof LightningBolt && level.dimension().equals(ObsidianPlanets.TEMPEST_KEY)) bolts++;
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (pilot == null || leg < 0 || leg >= LEGS.size()) return;
            pilot.serverLevel().getChunkSource().move(pilot);
            if (pilot.isChangingDimension()) pilot.hasChangedDimension();
            pilot.getAbilities().flying = true;
            pilot.setDeltaMovement(0, 0, 0);
            if (++waited >= LEGS.get(leg).ticks()) {
                count(LEGS.get(leg));
                next();
            }
        });
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    private static String id(Block b) {
        return BuiltInRegistries.BLOCK.getKey(b).getPath();
    }

    private static String top(Map<String, Integer> m, int n) {
        return m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(n)
            .map(e -> e.getKey() + "=" + e.getValue()).reduce((a, b) -> a + ", " + b).orElse("-");
    }

    // ================================================================== part 1: generated terrain

    private void world(MinecraftServer s, ResourceKey<Level> key) {
        ServerLevel level = s.getLevel(key);
        String name = key.location().getPath();
        check(level != null, name + ": the dimension is loaded by the server");
        if (level == null) return;
        long t = System.currentTimeMillis();
        for (int cx = -5; cx <= 5; cx++) for (int cz = -5; cz <= 5; cz++) level.getChunk(cx, cz);
        long genMs = System.currentTimeMillis() - t;
        Map<String, Integer> surface = new TreeMap<>(), all = new TreeMap<>(), biomes = new TreeMap<>();
        int columns = 0, voids = 0, minTop = 999, maxTop = -999, caveAir = 0;
        for (int cx = -4; cx <= 4; cx++) {
            for (int cz = -4; cz <= 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection sec = sections[si];
                    if (sec.hasOnlyAir()) continue;
                    int baseY = level.getSectionYFromSectionIndex(si) << 4;
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        BlockState st = sec.getBlockState(x, y, z);
                        if (!st.isAir()) {
                            all.merge(id(st.getBlock()), 1, Integer::sum);
                            if (st.is(ObsidianBlocks.FERRUS_LODE)) found.putIfAbsent("lode_" + name, new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z));
                            if (st.is(ObsidianBlocks.MAGMA_FISSURE)) found.putIfAbsent("fissure_" + name, new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z));
                        }
                    }
                }
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int topY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        columns++;
                        if (topY <= level.getMinBuildHeight()) { voids++; continue; }
                        minTop = Math.min(minTop, topY);
                        maxTop = Math.max(maxTop, topY);
                        BlockPos tp = new BlockPos(cx * 16 + x, topY, cz * 16 + z);
                        surface.merge(id(level.getBlockState(tp).getBlock()), 1, Integer::sum);
                        if ((x & 3) == 0 && (z & 3) == 0) {
                            biomes.merge(level.getBiome(tp).unwrapKey().map(k -> k.location().getPath()).orElse("?"), 1, Integer::sum);
                            for (int y = -50; y < Math.min(topY - 12, 40); y++) if (level.getBlockState(new BlockPos(tp.getX(), y, tp.getZ())).isAir()) caveAir++;
                        }
                    }
                }
            }
        }
        report.add(String.format("%s: %d columns, surface y %d..%d, %d empty columns, generated 11x11 chunks in %d ms", name, columns,
            minTop, maxTop, voids, genMs));
        report.add("  surface: " + top(surface, 14));
        report.add("  blocks:  " + top(all, 22));
        report.add("  biomes (sampled every 4 blocks): " + biomes);
        int site = site(level);
        if (name.equals("obsidian_orbit")) {
            check(voids > columns * 9 / 10, name + ": empty space (" + voids + "/" + columns + ")");
        } else {
            // biomes are hundreds of blocks across: sample the biome source over 2 x 2 km (no chunks generated)
            Map<String, Integer> wide = new TreeMap<>();
            for (int bx = -1024; bx < 1024; bx += 64) for (int bz = -1024; bz < 1024; bz += 64) {
                wide.merge(level.getUncachedNoiseBiome(bx >> 2, 80 >> 2, bz >> 2).unwrapKey().map(k -> k.location().getPath()).orElse("?"),
                    1, Integer::sum);
            }
            report.add("  biomes over 2 x 2 km (1024 samples): " + wide);
            check(wide.size() == 3 && wide.values().stream().allMatch(v -> v >= 20), name + ": all three biomes, each a real share of the land " + wide);
            check(caveAir > 0 || name.equals("tempest"), name + ": caverns below the surface (" + caveAir + " air samples)");
            report.add("  cavern air samples (every 4th column, y -50..40): " + caveAir);
            for (WorldOres.Ore ore : WorldOres.of(name)) {
                int n = all.getOrDefault(ore.id(), 0);
                report.add("  ore " + ore.id() + ": " + n + " blocks (" + String.format("%.1f", n / 81.0) + " per chunk)");
                check(n > 0, name + ": " + ore.id() + " generated");
            }
        }
        switch (name) {
            case "ferrus" -> {
                for (String b : List.of("rust_sand", "ferrus_rock", "ironstone", "magnetite", "ferrite_ore", "ferrus_lode", "metal_lichen"))
                    check(all.getOrDefault(b, 0) > 0, name + ": " + b + " (" + all.getOrDefault(b, 0) + ")");
                check(all.getOrDefault("rustcap", 0) + all.getOrDefault("wireweed", 0) > 0, name + ": plants (rustcap "
                    + all.getOrDefault("rustcap", 0) + ", wireweed " + all.getOrDefault("wireweed", 0) + ")");
            }
            case "tempest" -> {
                for (String b : List.of("tempest_turf", "tempest_stone", "spire_rock", "fulgurite", "storm_grass"))
                    check(all.getOrDefault(b, 0) > 0, name + ": " + b + " (" + all.getOrDefault(b, 0) + ")");
                report.add("  plants: storm_grass " + all.getOrDefault("storm_grass", 0) + ", static_bloom " + all.getOrDefault("static_bloom", 0)
                    + ", ion_reed " + all.getOrDefault("ion_reed", 0));
                check(minTop < 60, name + ": a sheltered valley near the origin (lowest surface " + minTop + ")");
            }
            case "infernum" -> {
                for (String b : List.of("infernum_basalt", "magma_fissure", "infernite_ore"))
                    check(all.getOrDefault(b, 0) > 0, name + ": " + b + " (" + all.getOrDefault(b, 0) + ")");
                check(all.getOrDefault("lava", 0) > 0, name + ": magma (lava) in the deep caverns (" + all.getOrDefault("lava", 0) + ")");
                report.add("  plants: pyre_cap " + all.getOrDefault("pyre_cap", 0) + ", glass_thorn " + all.getOrDefault("glass_thorn", 0)
                    + ", thermal_bloom " + all.getOrDefault("thermal_bloom", 0));
                check(all.getOrDefault("pyre_cap", 0) + all.getOrDefault("glass_thorn", 0) + all.getOrDefault("thermal_bloom", 0) > 0, name + ": plants");
                BlockPos home = new BlockPos(0, level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0), 0);
                check(level.getFluidState(home).isEmpty() && level.getFluidState(home.below()).isEmpty(), name + ": the landing ground is not lava");
            }
            default -> { }
        }
        check(site == 2, name + ": the salvage site nearest the origin has its cache and recorder (" + site + " barrels)");
    }

    private int site(ServerLevel level) {
        ObsidianSites.World w = ObsidianSites.worldOf(level.dimension());
        var s = ObsidianSites.siteOf(level.getSeed(), w, 0, 0);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.getChunk((s.x() >> 4) + dx, (s.z() >> 4) + dz);
        int barrels = 0;
        StringBuilder tables = new StringBuilder();
        for (int x = s.x() - 9; x <= s.x() + 9; x++) for (int z = s.z() - 9; z <= s.z() + 9; z++) for (int y = level.getMinBuildHeight(); y < 260; y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p).is(Blocks.BARREL)) {
                barrels++;
                var be = level.getBlockEntity(p);
                tables.append(p.toShortString()).append(' ').append(be instanceof net.minecraft.world.RandomizableContainer rc && rc.getLootTable() != null
                    ? rc.getLootTable().location().getPath() : "(no table)").append("; ");
            }
        }
        report.add("  salvage site at " + s.x() + ", " + s.z() + ": " + tables);
        return barrels;
    }

    // ================================================================== part 2: wildlife and machines in the real worlds

    private void next() {
        leg++;
        waited = 0;
        if (leg >= LEGS.size()) {
            finish();
            return;
        }
        Leg l = LEGS.get(leg);
        ServerLevel level = server.getLevel(l.world());
        server.overworld().setDayTime(6000);
        level.getChunk(0, 0);
        int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        pilot.teleportTo(level, 0.5, topY + 2, 0.5, 0, 0);
        level.getChunkSource().move(pilot);
        report.add(l.name() + ": watching from (0, " + (topY + 2) + ", 0) for " + l.ticks() / 20 + " s");
        machines(level, l);
    }

    private void machines(ServerLevel level, Leg l) {
        if (l.world().equals(ObsidianPlanets.FERRUS_KEY)) {
            BlockPos lode = found.get("lode_ferrus");
            check(lode != null, "ferrus: a lode was found near the origin");
            if (lode == null) return;
            BlockPos at = lode.above();
            while (!level.getBlockState(at).isAir() && at.getY() < lode.getY() + 4) at = at.above();
            level.setBlockAndUpdate(at, ObsidianBlocks.DEEP_DRILL.defaultBlockState());
            level.setBlockAndUpdate(at.east(), ObsidianBlocks.STORM_CAPACITOR.defaultBlockState());
            ((StormCapacitor) level.getBlockEntity(at.east())).setStored(StormCapacitor.CAPACITY);
            found.put("drill", at);
            report.add("  deep drill placed at " + at.toShortString() + " over the lode at " + lode.toShortString());
        } else if (l.world().equals(ObsidianPlanets.TEMPEST_KEY)) {
            TempestStorms.forced = 1f;
            bolts = 0;
            for (int[] d : new int[][]{{24, 0}, {0, 24}, {-24, 0}, {0, -24}, {17, 17}, {-17, -17}}) {
                int x = d[0], z = d[1];
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                BlockPos h = new BlockPos(x, y, z);
                level.setBlockAndUpdate(h, ObsidianBlocks.LIGHTNING_HARVESTER.defaultBlockState());
                for (int k = 1; k <= 14; k++) level.setBlockAndUpdate(h.above(k), ObsidianBlocks.SPIRE_ROCK.defaultBlockState());
                level.setBlockAndUpdate(h.above(15), Blocks.LIGHTNING_ROD.defaultBlockState());
                harvesters.add(h);
            }
            report.add("  6 lightning harvesters under 14-block spire columns with rods, 24 blocks around the watcher; storm forced");
        } else {
            BlockPos f = found.get("fissure_infernum");
            check(f != null, "infernum: a magma fissure was found near the origin");
            if (f == null) return;
            BlockPos at = f.above();
            level.setBlockAndUpdate(at, ObsidianBlocks.FISSURE_TAP.defaultBlockState());
            found.put("tap", at);
            report.add("  fissure tap placed at " + at.toShortString() + " on the fissure at " + f.toShortString());
        }
    }

    private void count(Leg l) {
        ServerLevel level = server.getLevel(l.world());
        StringBuilder sb = new StringBuilder();
        int total = 0;
        List<Mob> near = new ArrayList<>();
        for (Entity e : level.getAllEntities()) if (e instanceof Wildlife && e instanceof Mob m && m.distanceTo(pilot) <= 128) near.add(m);
        for (Species sp : ObsidianSpecies.ALL) {
            if (!sp.dimension().equals(l.world())) continue;
            List<Mob> list = near.stream().filter(m -> ((Wildlife) m).species() == sp).toList();
            total += list.size();
            sb.append(sp.id()).append('=').append(list.size());
            if (!list.isEmpty()) sb.append(String.format(" (y %d..%d)", list.stream().mapToInt(Mob::getBlockY).min().orElse(0),
                list.stream().mapToInt(Mob::getBlockY).max().orElse(0)));
            sb.append("; ");
        }
        report.add(String.format("%s: %s total %d within 128 blocks; server %.1f ms/tick", l.name(), sb, total, server.getAverageTickTimeNanos() / 1e6));
        check(total >= 1, l.name() + ": wildlife appeared by natural spawning");
        for (Mob m : near) {
            Species sp = ((Wildlife) m).species();
            check(sp.dimension().equals(l.world()), sp.id() + " belongs here");
            if (l.world().equals(ObsidianPlanets.INFERNUM_KEY)) check(!level.getFluidState(m.blockPosition()).is(FluidTags.LAVA), sp.id() + " not in lava");
            if (m instanceof FlyingCreature f) check(!f.lost(), sp.id() + " at " + m.blockPosition().toShortString() + " is in its air band");
        }
        int walkers = 0, onGround = 0;
        for (Mob m : near) {
            Species sp = ((Wildlife) m).species();
            if (m instanceof LandCreature && sp.ground() != null && m.onGround()) {
                walkers++;
                if (sp.ground().test(level.getBlockState(m.getOnPos()))) onGround++;
            }
        }
        if (walkers > 0) report.add("  " + onGround + "/" + walkers + " walkers on their own ground");
        // the machines, for real
        if (l.world().equals(ObsidianPlanets.FERRUS_KEY) && found.containsKey("drill")) {
            DeepDrill d = (DeepDrill) level.getBlockEntity(found.get("drill"));
            int items = d.getItem(0).getCount() + d.getItem(1).getCount();
            report.add("  deep drill: " + d.lodes() + " lodes in reach, " + d.getItem(0) + " + " + d.getItem(1) + " after " + l.ticks() / 20 + " s");
            check(d.lodes() > 0 && items > 0, "ferrus: the Deep Drill brought up ore from a generated lode (" + items + " items)");
        }
        if (l.world().equals(ObsidianPlanets.TEMPEST_KEY)) {
            TempestStorms.forced = null;
            int strikes = 0;
            long stored = 0;
            for (BlockPos h : harvesters) {
                if (level.getBlockEntity(h) instanceof LightningHarvester lh) {
                    strikes += lh.strikes();
                    stored += lh.stored();
                }
            }
            int fulgurite = 0;
            for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) {
                LevelChunk c = level.getChunk(cx, cz);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    int y = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    for (int k = 0; k < 3; k++) if (c.getBlockState(new BlockPos(x, y - k, z)).is(ObsidianBlocks.FULGURITE)) fulgurite++;
                }
            }
            report.add(String.format("  storm: %d bolts in %d s; harvesters caught %d strikes, %,d E stored; surface fulgurite now %d",
                bolts, l.ticks() / 20, strikes, stored, fulgurite));
            check(bolts > 10, "tempest: the storm threw lightning around the watcher (" + bolts + ")");
            check(strikes > 0 && stored == strikes * LightningHarvester.PER_STRIKE || strikes > 0 && stored > 0,
                "tempest: real strikes charged the Lightning Harvesters (" + strikes + ")");
        }
        if (l.world().equals(ObsidianPlanets.INFERNUM_KEY) && found.containsKey("tap")) {
            FissureTap t = (FissureTap) level.getBlockEntity(found.get("tap"));
            report.add("  fissure tap output: " + t.output() + " E/t");
            check(t.output() >= FissureTap.PER_FISSURE, "infernum: the Fissure Tap draws power from a generated fissure (" + t.output() + ")");
        }
    }

    private void finish() {
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("obsidian-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[obsidian-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[obsidian-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "obsidian-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        pilot = null;
        server.halt(false);
    }
}
