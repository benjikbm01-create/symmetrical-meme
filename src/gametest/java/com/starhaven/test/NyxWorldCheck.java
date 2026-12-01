package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.creature.FlyingCreature;
import com.starhaven.creature.LandCreature;
import com.starhaven.creature.Species;
import com.starhaven.creature.Wildlife;
import com.starhaven.nyx.GravityWells;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.nyx.NyxSites;
import com.starhaven.nyx.NyxSpecies;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Real-world check of the Nyx system on a dedicated server ({@code ./gradlew runNyxCheck}, fresh world in
 * build/nyxcheck, port 25740). Part 1: the server loads the four Nyx dimensions from the datapack and generates a
 * 9x9-chunk area around each origin plus the chunks of the Deep Survey station nearest the origin, and counts what came
 * out (biomes, surface and buried blocks, plants, every block of the world's ores, the station's cache). Part 2: a test
 * player (creative: the animals ignore it, nothing harms it) waits at each world's origin while natural spawning runs —
 * nothing is spawned by the harness — and the wildlife within 128 blocks is counted per species; then on Umbra it steps
 * into a real gravity well and the weak-gravity effects are checked. Writes build/nyxcheck/nyx-report.txt and stops;
 * exit code 0 only if every check passed.
 */
public final class NyxWorldCheck implements ModInitializer {

    private record Leg(String name, ResourceKey<Level> world, int ticks) {}

    private static final List<Leg> LEGS = List.of(new Leg("noctis", Planets.NOCTIS_KEY, 1200), new Leg("glacius", Planets.GLACIUS_KEY, 1200),
        new Leg("umbra", Planets.UMBRA_KEY, 1200), new Leg("umbra gravity well", Planets.UMBRA_KEY, 90));

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;
    private ServerPlayer pilot;
    private int leg = -1, waited;
    private long t0;
    private BlockPos well;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.nyxcheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            t0 = System.currentTimeMillis();
            try {
                for (var w : List.of(Planets.NYX_ORBIT_KEY, Planets.NOCTIS_KEY, Planets.GLACIUS_KEY, Planets.UMBRA_KEY)) world(s, w);
            } catch (Throwable t) {
                Starhaven.LOG.error("[nyx-check] crashed", t);
                check(false, "no exception: " + t);
            }
            report.add(String.format("world generation part: %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
            ServerLevel first = s.getLevel(Planets.NOCTIS_KEY);
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "nyx-watcher"), false);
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
            if (!LEGS.get(leg).name().contains("well")) {
                pilot.getAbilities().flying = true;
                pilot.setDeltaMovement(0, 0, 0);
            }
            if (LEGS.get(leg).name().contains("well") && waited == 40) stepIntoWell();
            if (++waited >= LEGS.get(leg).ticks()) {
                if (LEGS.get(leg).name().contains("well")) wellResult();
                else count(LEGS.get(leg));
                next();
            }
        });
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    // ------------------------------------------------------------------ part 1: the worlds

    private void world(MinecraftServer server, ResourceKey<Level> key) {
        ServerLevel level = server.getLevel(key);
        String name = key.location().getPath();
        check(level != null, name + ": the dimension is loaded by the server");
        if (level == null) return;
        long t = System.currentTimeMillis();
        Map<String, Integer> surface = new TreeMap<>(), all = new TreeMap<>(), biomes = new TreeMap<>();
        Map<Block, Integer> ores = new java.util.HashMap<>();
        Set<Block> oreBlocks = new HashSet<>();
        for (WorldOres.Ore o : WorldOres.of(name)) oreBlocks.add(o.block());
        int columns = 0, voidColumns = 0, minTop = 999, maxTop = -999, caveAir = 0, buried = 0;
        for (int cx = -4; cx <= 4; cx++) {
            for (int cz = -4; cz <= 4; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        int bx = cx * 16 + x, bz = cz * 16 + z;
                        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        columns++;
                        if (top <= level.getMinBuildHeight()) { voidColumns++; continue; }
                        minTop = Math.min(minTop, top);
                        maxTop = Math.max(maxTop, top);
                        surface.merge(id(level.getBlockState(new BlockPos(bx, top, bz)).getBlock()), 1, Integer::sum);
                        if ((x & 3) == 0 && (z & 3) == 0) {
                            biomes.merge(level.getBiome(new BlockPos(bx, top, bz)).unwrapKey().map(k -> k.location().getPath()).orElse("?"), 1, Integer::sum);
                        }
                        boolean sample = (x & 3) == 0 && (z & 3) == 0;
                        for (int y = level.getMinBuildHeight(); y <= top; y++) {
                            BlockState b = chunk.getBlockState(new BlockPos(bx, y, bz));
                            if (!oreBlocks.isEmpty() && oreBlocks.contains(b.getBlock())) ores.merge(b.getBlock(), 1, Integer::sum);
                            if (!sample) continue;
                            if (!b.isAir()) all.merge(id(b.getBlock()), 1, Integer::sum);
                            if (y < top - 10) {
                                buried++;
                                if (b.isAir()) caveAir++;
                            }
                        }
                    }
                }
            }
        }
        report.add(String.format("%s: %d columns, surface y %d..%d, %d empty columns, %d ms", name, columns, minTop, maxTop,
            voidColumns, System.currentTimeMillis() - t));
        report.add("  biomes (sampled every 4th column): " + biomes);
        report.add("  surface: " + top(surface, 14));
        report.add("  blocks (every 4th column): " + top(all, 18));
        if (!oreBlocks.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (WorldOres.Ore o : WorldOres.of(name)) {
                int n = ores.getOrDefault(o.block(), 0);
                sb.append(o.id()).append('=').append(n).append(String.format(" (%.1f per chunk); ", n / 81.0));
                check(n > 0, name + ": " + o.id() + " generates (" + n + " blocks in 81 chunks)");
            }
            report.add("  ores (every block, 81 chunks): " + sb);
            report.add(String.format("  cave air below 10 blocks under the surface: %d / %d sampled (%.1f %%)", caveAir, buried,
                buried == 0 ? 0 : caveAir * 100.0 / buried));
        }
        String site = site(level);
        report.add("  station: " + site);
        check(site.startsWith("barrel"), name + ": the Deep Survey station nearest the origin has its cache");
        int plants = 0;
        switch (name) {
            case "nyx_orbit" -> check(voidColumns > columns * 9 / 10, name + ": empty space (" + voidColumns + "/" + columns + ")");
            case "noctis" -> {
                check(biomes.size() >= 2, name + ": at least two biomes near the origin: " + biomes.keySet());
                check(all.containsKey("noctis_moss") && all.containsKey("noctis_stone"), name + ": moss and stone");
                check(all.containsKey("gloomwood_log") && all.containsKey("gloomwood_canopy"), name + ": gloomwood trees");
                for (String p : List.of("lumenfern", "veilgrass", "shadebloom", "glimmershroom", "lumicap")) {
                    int n = count(level, BuiltInRegistries.BLOCK.get(Starhaven.id(p)), 4);
                    report.add("  " + p + " within 4 chunks: " + n);
                    plants += n;
                }
                int lights = count(level, NyxBlocks.LUMENFERN, 4) + count(level, NyxBlocks.LUMICAP, 4) + count(level, NyxBlocks.LANTERN_POD, 4)
                    + count(level, NyxBlocks.GLIMMERSHROOM, 4) + count(level, NyxBlocks.STARWORT, 4);
                report.add("  natural light sources (life) within 4 chunks: " + lights);
                check(lights > 200, name + ": plenty of living light near the landing area (" + lights + ")");
                check(caveAir > 0, name + ": caverns");
            }
            case "glacius" -> {
                check(all.containsKey("rime_snow") && all.containsKey("glacial_ice") && all.containsKey("deep_ice") && all.containsKey("glacius_rock"),
                    name + ": snow, glacial ice, deep ice and rock");
                check(caveAir > 0, name + ": ice caves");
                int crystals = count(level, NyxBlocks.RIME_CRYSTAL, 6, 120);
                int frost = count(level, NyxBlocks.FROSTBLOOM, 4) + count(level, NyxBlocks.RIME_LICHEN, 4);
                plants += frost;
                report.add("  rime crystals within 6 chunks: " + crystals + "; frostbloom + rime lichen within 4 chunks: " + frost);
                check(crystals > 0, name + ": rime crystals in the deep caves");
                int lava = lavaPools(level);
                report.add("  geothermal rock within 16 chunks: " + lava);
            }
            case "umbra" -> {
                check(all.containsKey("umbra_regolith") && all.containsKey("umbra_stone"), name + ": regolith and stone");
                int cores = count(level, NyxBlocks.GRAVITY_WELL_CORE, 8, 160), crystals = count(level, NyxBlocks.GRAVITON_CRYSTAL, 4, 160);
                plants = count(level, NyxBlocks.VOIDBLOOM, 4) + count(level, NyxBlocks.UMBRAL_THISTLE, 4);
                report.add("  gravity well cores within 8 chunks: " + cores + "; graviton crystals within 4 chunks: " + crystals);
                check(crystals > 0, name + ": graviton crystals");
            }
            default -> { }
        }
        if (!name.equals("nyx_orbit")) {
            report.add("  plants counted: " + plants);
            check(plants > 0, name + ": plants grow");
        }
    }

    private int lavaPools(ServerLevel level) {
        // geothermal vales are rare: look along a wider ring of chunks for their warm rock (surface only)
        int n = 0;
        for (int cx = -16; cx <= 16; cx += 2) for (int cz = -16; cz <= 16; cz += 2) {
            LevelChunk c = level.getChunk(cx, cz);
            for (int x = 0; x < 16; x += 2) for (int z = 0; z < 16; z += 2) {
                int top = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if (c.getBlockState(new BlockPos(x, top, z)).is(NyxBlocks.GEOTHERMAL_ROCK)
                    || c.getBlockState(new BlockPos(x, top - 1, z)).is(NyxBlocks.GEOTHERMAL_ROCK)) n++;
            }
        }
        return n;
    }

    private String site(ServerLevel level) {
        NyxSites.World w = NyxSites.worldOf(level.dimension());
        var site = NyxSites.siteOf(level.getSeed(), w, 0, 0);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.getChunk((site.x() >> 4) + dx, (site.z() >> 4) + dz);
        for (int x = site.x() - 16; x <= site.x() + 16; x++) {
            for (int z = site.z() - 16; z <= site.z() + 16; z++) {
                for (int y = level.getMinBuildHeight(); y < 220; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (level.getBlockState(p).is(Blocks.BARREL)) {
                        var be = level.getBlockEntity(p);
                        String table = be instanceof net.minecraft.world.RandomizableContainer rc && rc.getLootTable() != null
                            ? rc.getLootTable().location().toString() : "(opened or no table)";
                        return "barrel at " + p.toShortString() + " (site " + site.x() + ", " + site.z() + "), loot " + table;
                    }
                }
            }
        }
        return "none found at site " + site.x() + ", " + site.z();
    }

    private static int count(ServerLevel level, Block block, int r) {
        return count(level, block, r, 14);
    }

    /** Blocks of a kind within r chunks of the origin, from the surface down {@code depth} blocks. */
    private static int count(ServerLevel level, Block block, int r, int depth) {
        int n = 0;
        for (int cx = -r; cx <= r; cx++) for (int cz = -r; cz <= r; cz++) {
            LevelChunk c = level.getChunk(cx, cz);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int top = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = Math.max(level.getMinBuildHeight(), top - depth); y <= top; y++) {
                    if (c.getBlockState(new BlockPos(x, y, z)).is(block)) n++;
                }
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ part 2: wildlife and the gravity well

    private void next() {
        leg++;
        waited = 0;
        if (leg >= LEGS.size()) {
            finish();
            return;
        }
        Leg l = LEGS.get(leg);
        ServerLevel level = server.getLevel(l.world());
        if (l.name().contains("well")) {
            // go to the gravimetric array (a well at the ring's centre); the core registers once its chunk ticks
            var site = NyxSites.siteOf(level.getSeed(), NyxSites.World.UMBRA, 0, 0);
            level.getChunk(site.x() >> 4, site.z() >> 4);
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, site.x() + 12, site.z());
            pilot.teleportTo(level, site.x() + 12.5, top + 2, site.z() + 0.5, 0, 0);
            return;
        }
        server.overworld().setDayTime(18000);
        level.getChunk(0, 0);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        if (top <= level.getMinBuildHeight()) top = 100;
        pilot.teleportTo(level, 0.5, top + 2, 0.5, 0, 0);
        level.getChunkSource().move(pilot);
        report.add(l.name() + ": watching from (0, " + (top + 2) + ", 0) for " + l.ticks() / 20 + " s, night (Noctis: eternal dusk), isDay " + level.isDay());
    }

    private void stepIntoWell() {
        ServerLevel level = pilot.serverLevel();
        well = GravityWells.nearest(level, pilot.position(), 200);
        if (well == null) {
            report.add("umbra gravity well: no core registered near the array");
            return;
        }
        pilot.setGameMode(GameType.SURVIVAL);
        pilot.getAbilities().invulnerable = true;
        pilot.getAbilities().flying = false;
        pilot.onUpdateAbilities();
        pilot.teleportTo(level, well.getX() + 0.5, well.getY() + 2, well.getZ() + 0.5, 0, 0);
        report.add("umbra gravity well: the watcher steps into the well at " + well.toShortString());
    }

    private void wellResult() {
        boolean in = well != null && GravityWells.wellAt(pilot.level(), pilot.position()) != null;
        report.add(String.format("umbra gravity well: watcher at %s, in the zone %s, effects slow_falling=%s jump=%s", pilot.blockPosition().toShortString(),
            in, pilot.hasEffect(MobEffects.SLOW_FALLING), pilot.hasEffect(MobEffects.JUMP)));
        check(in && pilot.hasEffect(MobEffects.SLOW_FALLING) && pilot.hasEffect(MobEffects.JUMP), "Umbra: a real gravity well gives weak gravity");
    }

    private void count(Leg l) {
        ServerLevel level = server.getLevel(l.world());
        StringBuilder sb = new StringBuilder();
        int total = 0, loaded = 0;
        List<Mob> near = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof Wildlife && e instanceof Mob m) {
                loaded++;
                if (m.distanceTo(pilot) <= 128) near.add(m);
            }
        }
        for (Species sp : NyxSpecies.ALL) {
            if (!sp.dimension().equals(l.world())) continue;
            List<Mob> list = near.stream().filter(m -> ((Wildlife) m).species() == sp).toList();
            total += list.size();
            sb.append(sp.id()).append('=').append(list.size());
            if (!list.isEmpty()) sb.append(String.format(" (y %d..%d)", list.stream().mapToInt(Mob::getBlockY).min().orElse(0),
                list.stream().mapToInt(Mob::getBlockY).max().orElse(0)));
            sb.append("; ");
        }
        report.add(String.format("%s: %s total %d within 128 blocks, %d loaded; server %.1f ms/tick", l.name(), sb, total, loaded,
            server.getAverageTickTimeNanos() / 1e6));
        check(total >= 1, l.name() + ": wildlife appeared by natural spawning");
        int walkers = 0, onGround = 0;
        for (Mob m : near) {
            Species sp = ((Wildlife) m).species();
            check(sp.dimension().equals(l.world()), sp.id() + " belongs to " + l.world().location().getPath());
            check(!level.getFluidState(m.blockPosition()).is(FluidTags.LAVA), sp.id() + " is not in lava");
            if (m instanceof FlyingCreature f) check(!f.lost(), sp.id() + " at " + m.blockPosition().toShortString() + " is in its band");
            if (m instanceof LandCreature && sp.ground() != null && m.onGround()) {
                walkers++;
                if (sp.ground().test(level.getBlockState(m.getOnPos()))) onGround++;
            }
            if (sp.densityCap() == 1) {
                long same = near.stream().filter(o -> ((Wildlife) o).species() == sp && o.distanceTo(m) < sp.densityRadius()).count();
                check(same <= 2, sp.id() + ": its density cap holds (" + same + " within " + (int) sp.densityRadius() + ")");
            }
        }
        if (walkers > 0) {
            report.add(l.name() + ": " + onGround + "/" + walkers + " walkers on their own ground");
            check(onGround * 10 >= walkers * 8, l.name() + ": at least 80 % of the walkers stand on their own ground");
        }
    }

    private void finish() {
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("nyx-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[nyx-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[nyx-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "nyx-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        pilot = null;
        server.halt(false);
    }

    private static String id(Block b) {
        return BuiltInRegistries.BLOCK.getKey(b).getPath();
    }

    private static String top(Map<String, Integer> m, int n) {
        return m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(n)
            .map(e -> e.getKey() + "=" + e.getValue()).reduce((a, b) -> a + ", " + b).orElse("-");
    }
}
