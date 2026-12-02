package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.creature.FlyingCreature;
import com.starhaven.creature.LandCreature;
import com.starhaven.creature.Species;
import com.starhaven.creature.Wildlife;
import com.starhaven.elysian.ElysianBlocks;
import com.starhaven.elysian.ElysianCreatures;
import com.starhaven.elysian.ElysianSites;
import com.starhaven.world.Planets;
import com.starhaven.world.WorldOres;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Real-world check of the Elysian system on a dedicated server ({@code ./gradlew runElysianCheck}, fresh world in
 * build/elysiancheck, port 25720). Part 1: the server loads the four dimensions from the datapack, generates an
 * 11x11-chunk area around the origin of each (terrain, surface rules, carvers, ores, growth features) plus the chunk
 * of the Pathfinder site nearest the origin, and counts every block in it: biomes, terrain, plants, ores, the site's
 * cache. Part 2: a creative test player waits at each world's origin (Aurora also at night) and the animals that
 * natural spawning brought are counted; nothing is spawned by the harness. Writes elysian-report.txt and stops; exit 0
 * only if every check passed.
 */
public final class ElysianWorldCheck implements ModInitializer {

    private record Leg(String name, ResourceKey<Level> world, int ticks, long dayTime) {}

    private static final List<Leg> LEGS = List.of(
        new Leg("zephyria", Planets.ZEPHYRIA_KEY, 1200, 6000),
        new Leg("aurora (day)", Planets.AURORA_KEY, 1200, 6000),
        new Leg("aurora (night)", Planets.AURORA_KEY, 1200, 18000),
        new Leg("pelagia", Planets.PELAGIA_KEY, 1200, 6000));

    private static final int R = 5;

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;
    private ServerPlayer pilot;
    private int leg = -1, waited;
    private long t0;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.elysiancheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            t0 = System.currentTimeMillis();
            try {
                for (var w : List.of(Planets.ELYSIAN_ORBIT_KEY, Planets.ZEPHYRIA_KEY, Planets.AURORA_KEY, Planets.PELAGIA_KEY)) world(s, w);
            } catch (Throwable t) {
                Starhaven.LOG.error("[elysian-check] crashed", t);
                check(false, "no exception: " + t);
            }
            report.add(String.format("terrain part: %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
            ServerLevel first = s.getLevel(Planets.ZEPHYRIA_KEY);
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "elysian-watcher"), false);
            pilot = new ServerPlayer(s, first, cookie.gameProfile(), ClientInformation.createDefault());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            s.getPlayerList().placeNewPlayer(connection, pilot, cookie);
            pilot.setGameMode(GameType.CREATIVE);
            next();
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

    private static String id(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
    }

    private static String top(Map<String, Integer> m, int n) {
        return m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(n)
            .map(e -> e.getKey() + "=" + e.getValue()).reduce((a, b) -> a + ", " + b).orElse("-");
    }

    // ------------------------------------------------------------------ part 1: terrain

    private static final Set<String> PLANTS = Set.of("zephyr_grass", "skyblossom", "gossamer_puff", "cascade_fern", "cliffbell",
        "gossamer_crop", "prism_grass", "aurora_lily", "lumen_fern", "mistreed", "glowcap", "vitalis_crop", "sweetglow_crop",
        "sunfrond", "tidebloom", "brightkelp", "seagrape_crop", "seagrass");
    private static final Set<String> TREES = Set.of("cloudwood", "plume_leaves", "glowwood", "glowwood_leaves", "duskbloom_leaves",
        "spiralpalm", "spiralpalm_fronds");

    private void world(MinecraftServer s, ResourceKey<Level> key) {
        ServerLevel level = s.getLevel(key);
        String name = key.location().getPath();
        check(level != null, name + ": the dimension is loaded by the server");
        if (level == null) return;
        long t = System.currentTimeMillis();
        Map<String, Integer> all = new TreeMap<>(), surface = new TreeMap<>(), biomes = new TreeMap<>();
        int columns = 0, empty = 0, minTop = 999, maxTop = -999, flowingHigh = 0, caveAir = 0;
        for (int cx = -R; cx <= R; cx++) {
            for (int cz = -R; cz <= R; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (int si = 0; si < sections.length; si++) {
                    LevelChunkSection sec = sections[si];
                    if (sec.hasOnlyAir()) continue;
                    int baseY = chunk.getSectionYFromSectionIndex(si) << 4;
                    for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                        BlockState b = sec.getBlockState(x, y, z);
                        if (b.isAir()) continue;
                        all.merge(id(b), 1, Integer::sum);
                        if (b.is(Blocks.WATER) && !b.getFluidState().isSource() && baseY + y > 90) flowingHigh++;
                    }
                }
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int topY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        columns++;
                        if (topY <= level.getMinBuildHeight()) { empty++; continue; }
                        minTop = Math.min(minTop, topY);
                        maxTop = Math.max(maxTop, topY);
                        BlockPos p = new BlockPos(cx * 16 + x, topY, cz * 16 + z);
                        surface.merge(id(level.getBlockState(p)), 1, Integer::sum);
                        if ((x & 3) == 0 && (z & 3) == 0) {
                            level.getBiome(p).unwrapKey().ifPresent(k -> biomes.merge(k.location().getPath(), 1, Integer::sum));
                            if (key == Planets.ZEPHYRIA_KEY) {        // the lower level's biome too
                                level.getBiome(new BlockPos(p.getX(), 60, p.getZ())).unwrapKey()
                                    .ifPresent(k -> biomes.merge(k.location().getPath() + "@y60", 1, Integer::sum));
                            }
                            if (key == Planets.AURORA_KEY) {
                                for (int y = 50; y < topY - 6; y++) if (level.getBlockState(new BlockPos(p.getX(), y, p.getZ())).isAir()) caveAir++;
                            }
                        }
                    }
                }
            }
        }
        report.add(String.format("%s: %d columns, surface y %d..%d, %d empty columns, %d ms", name, columns, minTop, maxTop, empty,
            System.currentTimeMillis() - t));
        report.add("  biomes (every 4th column): " + top(biomes, 12));
        report.add("  surface: " + top(surface, 14));
        report.add("  blocks:  " + top(all, 18));
        Map<String, Integer> plants = new TreeMap<>(), trees = new TreeMap<>(), ores = new TreeMap<>();
        for (var e : all.entrySet()) {
            if (PLANTS.contains(e.getKey())) plants.put(e.getKey(), e.getValue());
            if (TREES.contains(e.getKey())) trees.put(e.getKey(), e.getValue());
        }
        String world = name;
        for (WorldOres.Ore ore : WorldOres.of(world)) ores.put(ore.id(), all.getOrDefault(ore.id(), 0));
        int chunks = (2 * R + 1) * (2 * R + 1);
        if (!plants.isEmpty()) report.add("  plants: " + plants);
        if (!trees.isEmpty()) report.add("  trees: " + trees);
        if (!ores.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            ores.forEach((k, v) -> sb.append(String.format("%s=%d (%.1f/chunk) ", k, v, v / (double) chunks)));
            report.add("  ores in " + chunks + " chunks: " + sb);
            ores.forEach((k, v) -> check(v > 0, name + ": " + k + " generates"));
        }
        switch (name) {
            case "elysian_orbit" -> check(empty > columns * 9 / 10, name + ": empty space (" + empty + "/" + columns + ")");
            case "zephyria" -> {
                check(biomes.keySet().stream().filter(b -> !b.endsWith("@y60")).count() + biomes.keySet().stream().filter(b -> b.endsWith("@y60")).count() >= 3
                    && biomes.containsKey("zephyria_highmeadows"), name + ": its biomes (high meadows over vales or cloudveil)");
                check(all.getOrDefault("aerolith", 0) > 100, name + ": aerolith undersides (" + all.getOrDefault("aerolith", 0) + ")");
                check(all.getOrDefault("zephyr_turf", 0) > 1000, name + ": meadow turf");
                check(empty == 0, name + ": ground under every column (" + empty + " empty)");
                check(maxTop > 120, name + ": a floating landmass over the origin (max surface y " + maxTop + ")");
                check(level.getBlockState(new BlockPos(0, 90, 0)).isAir(), name + ": open air between the levels under the origin landmass");
                check(plants.size() >= 4, name + ": at least 4 plant kinds: " + plants.keySet());
                check(all.containsKey("cloudwood"), name + ": plume trees");
                report.add("  waterfalls: " + flowingHigh + " flowing water blocks above y 90 (they flow once the chunks tick); clouds "
                    + all.getOrDefault("zephyr_cloud", 0) + "; windglass " + all.getOrDefault("windglass", 0));
            }
            case "aurora" -> {
                check(biomes.size() >= 2, name + ": at least two biomes near the origin: " + biomes.keySet());
                check(all.getOrDefault("glowwood", 0) > 50 && all.containsKey("glowwood_leaves"), name + ": glowwood trees");
                check(plants.size() >= 4, name + ": at least 4 plant kinds: " + plants.keySet());
                check(all.getOrDefault("water", 0) > 0, name + ": rivers or lakes");
                report.add("  cave air sampled (every 4th column, y 50..surface-6): " + caveAir + "; glowcaps " + all.getOrDefault("glowcap", 0));
            }
            case "pelagia" -> {
                check(all.getOrDefault("water", 0) > 10000, name + ": an ocean (" + all.getOrDefault("water", 0) + ")");
                check(all.containsKey("pelagia_sand") && all.containsKey("coralstone"), name + ": sand and coralstone");
                check(level.getHeight(Heightmap.Types.OCEAN_FLOOR, 0, 0) > ElysianTerrain_SEA(), name + ": an island at the origin");
                check(plants.size() >= 3, name + ": at least 3 plant kinds: " + plants.keySet());
                check(all.containsKey("spiralpalm"), name + ": spiral palms");
            }
            default -> { }
        }
        String site = site(level);
        report.add("  pathfinder site: " + site);
        check(site.startsWith("barrel"), name + ": the Pathfinder site nearest the origin has its cache");
    }

    private static int ElysianTerrain_SEA() {
        return com.starhaven.elysian.ElysianTerrain.PELAGIA_SEA;
    }

    private String site(ServerLevel level) {
        ElysianSites.World w = ElysianSites.worldOf(level.dimension());
        var site = ElysianSites.siteOf(level.getSeed(), w, 0, 0);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.getChunk((site.x() >> 4) + dx, (site.z() >> 4) + dz);
        for (int x = site.x() - 4; x <= site.x() + 4; x++) {
            for (int z = site.z() - 4; z <= site.z() + 4; z++) {
                for (int y = level.getMinBuildHeight(); y < 220; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (level.getBlockState(p).is(Blocks.BARREL)) {
                        var be = level.getBlockEntity(p);
                        String table = be instanceof net.minecraft.world.RandomizableContainer rc && rc.getLootTable() != null
                            ? rc.getLootTable().location().toString() : "(opened or no table)";
                        return "barrel at " + p.toShortString() + " (site " + site.x() + ", " + site.z() + ", "
                            + (int) Math.hypot(site.x(), site.z()) + " blocks out), loot " + table;
                    }
                }
            }
        }
        return "none found at site " + site.x() + ", " + site.z();
    }

    // ------------------------------------------------------------------ part 2: wildlife

    private void next() {
        leg++;
        waited = 0;
        if (leg >= LEGS.size()) {
            finish();
            return;
        }
        Leg l = LEGS.get(leg);
        ServerLevel level = server.getLevel(l.world());
        server.overworld().setDayTime(l.dayTime());
        level.getChunk(0, 0);
        int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        if (topY <= level.getMinBuildHeight()) topY = 100;
        pilot.teleportTo(level, 0.5, topY + 2, 0.5, 0, 0);
        level.getChunkSource().move(pilot);
        report.add(l.name() + ": watching from (0, " + (topY + 2) + ", 0) for " + l.ticks() / 20 + " s, time of day " + l.dayTime());
    }

    private void count(Leg l) {
        ServerLevel level = server.getLevel(l.world());
        StringBuilder sb = new StringBuilder();
        int total = 0;
        List<Mob> near = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof Wildlife && e instanceof Mob m && m.distanceTo(pilot) <= 128) near.add(m);
        }
        for (Species sp : ElysianCreatures.ALL) {
            if (!sp.dimension().equals(l.world())) continue;
            List<Mob> list = near.stream().filter(m -> ((Wildlife) m).species() == sp).toList();
            total += list.size();
            sb.append(sp.id()).append('=').append(list.size());
            if (!list.isEmpty()) sb.append(String.format(" (y %d..%d)", list.stream().mapToInt(Mob::getBlockY).min().orElse(0),
                list.stream().mapToInt(Mob::getBlockY).max().orElse(0)));
            sb.append("; ");
        }
        report.add(String.format("%s: %s total %d within 128 blocks; server %.1f ms/tick", l.name(), sb, total,
            server.getAverageTickTimeNanos() / 1e6));
        check(total >= 1, l.name() + ": wildlife appeared by natural spawning");
        int walkers = 0, onGround = 0, lost = 0;
        for (Mob m : near) {
            Species sp = ((Wildlife) m).species();
            check(sp.dimension().equals(l.world()), sp.id() + " at " + m.blockPosition().toShortString() + " belongs here");
            if (m instanceof FlyingCreature f && f.lost()) lost++;
            if (m instanceof LandCreature && sp.ground() != null && m.onGround()) {
                walkers++;
                if (sp.ground().test(level.getBlockState(m.getOnPos()))) onGround++;
            }
        }
        if (walkers > 0) {
            report.add(l.name() + ": " + onGround + "/" + walkers + " walkers on their own ground; " + lost + " fliers lost");
            check(onGround * 10 >= walkers * 8, l.name() + ": at least 80 % of the walkers stand on their own ground");
        }
        if (l.name().contains("night")) {
            long wisps = near.stream().filter(m -> ((Wildlife) m).species() == ElysianCreatures.NIGHTWISP).count();
            report.add("aurora (night): " + wisps + " nightwisps");
        }
    }

    private void finish() {
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("elysian-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[elysian-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[elysian-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "elysian-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        pilot = null;
        server.halt(false);
    }
}
