package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.creature.FlyingCreature;
import com.starhaven.creature.HalcyonSpecies;
import com.starhaven.creature.LandCreature;
import com.starhaven.creature.Species;
import com.starhaven.creature.Wildlife;
import com.starhaven.world.Planets;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Real natural spawning of the Halcyon wildlife on a dedicated server ({@code ./gradlew runCreatureCheck}, fresh world
 * in build/creaturecheck, port 25633). A test player (creative, so the animals ignore it and nothing harms it) is put at
 * each world's origin in turn and waits; nothing is spawned by the harness. Then it counts the animals within 128
 * blocks per species and checks the world rules: every animal of its own world; Vulkar animals never in lava; Aetheris
 * fliers in their island band (not "lost" over the void, never below y 40); walkers on their own ground (at least 80 %:
 * a path may cross a patch of other rock). Viridia is
 * watched by day and again at night (glowmoths). Writes creature-report.txt and stops; exit 0 only if every check passed.
 */
public final class HalcyonCreatureCheck implements ModInitializer {

    private record Leg(String name, ResourceKey<Level> world, int ticks, long dayTime) {}

    /** Stage 7F: every world with wildlife (and Viridia, Aurora and Noctis also at night), one minute each. */
    private static final List<Leg> LEGS = List.of(
        new Leg("viridia (day)", Planets.VIRIDIA_KEY, 1200, 1000),
        new Leg("viridia (night)", Planets.VIRIDIA_KEY, 1200, 18000),
        new Leg("neridia", Planets.NERIDIA_KEY, 1200, 6000),
        new Leg("aetheris", Planets.AETHERIS_KEY, 1200, 6000),
        new Leg("vulkar", Planets.VULKAR_KEY, 1200, 6000),
        new Leg("europa", Planets.EUROPA_KEY, 1200, 6000),
        new Leg("zephyria", Planets.ZEPHYRIA_KEY, 1200, 6000),
        new Leg("aurora (day)", Planets.AURORA_KEY, 1200, 6000),
        new Leg("aurora (night)", Planets.AURORA_KEY, 1200, 18000),
        new Leg("pelagia", Planets.PELAGIA_KEY, 1200, 6000),
        new Leg("ferrus", com.starhaven.obsidian.ObsidianPlanets.FERRUS_KEY, 1200, 6000),
        new Leg("tempest", com.starhaven.obsidian.ObsidianPlanets.TEMPEST_KEY, 1200, 6000),
        new Leg("infernum", com.starhaven.obsidian.ObsidianPlanets.INFERNUM_KEY, 1200, 6000),
        new Leg("noctis (night)", Planets.NOCTIS_KEY, 1200, 18000),
        new Leg("glacius", Planets.GLACIUS_KEY, 1200, 6000),
        new Leg("umbra", Planets.UMBRA_KEY, 1200, 6000));
    /** Stage 7F: animals counted per temperament over all legs (within 128 blocks of the watcher). */
    private final int[] byTemperament = new int[Species.Temperament.values().length];
    private final java.util.Map<String, Integer> bySpecies = new java.util.TreeMap<>();

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;
    private ServerPlayer pilot;
    private int leg = -1, waited;
    private long t0;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.creaturecheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            t0 = System.currentTimeMillis();
            ServerLevel first = s.getLevel(Planets.VIRIDIA_KEY);
            CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "creature-watcher"), false);
            pilot = new ServerPlayer(s, first, cookie.gameProfile(), ClientInformation.createDefault());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            s.getPlayerList().placeNewPlayer(connection, pilot, cookie);
            pilot.setGameMode(GameType.CREATIVE);
            farmingBeds(s);
            next();
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (pilot == null || leg < 0 || leg >= LEGS.size()) return;
            pilot.serverLevel().getChunkSource().move(pilot);
            if (pilot.isChangingDimension()) pilot.hasChangedDimension();
            pilot.getAbilities().flying = true;
            pilot.setDeltaMovement(0, 0, 0);
            if (++farmingIn == 60) farming(s);           // once the beds' light has settled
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

    private void next() {
        leg++;
        waited = 0;
        if (leg >= LEGS.size()) {
            finish();
            return;
        }
        Leg l = LEGS.get(leg);
        ServerLevel level = server.getLevel(l.world());
        server.overworld().setDayTime(l.dayTime());     // other worlds share the overworld clock (their own setter does nothing)
        level.getChunk(0, 0);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        if (top <= level.getMinBuildHeight()) top = 100;
        pilot.teleportTo(level, 0.5, top + 2, 0.5, 0, 0);
        level.getChunkSource().move(pilot);
        report.add(l.name() + ": watching from (0, " + (top + 2) + ", 0) for " + l.ticks() / 20 + " s, day " + level.isDay());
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
        for (Species sp : com.starhaven.creature.CreatureSpecies.ALL_WORLDS) {
            if (!sp.dimension().equals(l.world())) continue;
            List<Mob> list = near.stream().filter(m -> ((Wildlife) m).species() == sp).toList();
            total += list.size();
            byTemperament[sp.temperament().ordinal()] += list.size();
            bySpecies.merge(sp.id(), list.size(), Math::max);
            sb.append(sp.id()).append('=').append(list.size());
            if (!list.isEmpty()) sb.append(String.format(" (y %d..%d)", list.stream().mapToInt(Mob::getBlockY).min().orElse(0),
                list.stream().mapToInt(Mob::getBlockY).max().orElse(0)));
            sb.append("; ");
        }
        report.add(String.format("%s: %s total %d within 128 blocks, %d loaded; server %.1f ms/tick", l.name(), sb, total, loaded,
            server.getAverageTickTimeNanos() / 1e6));
        check(total >= 1, l.name() + ": wildlife appeared by natural spawning");
        int walkers = 0, onGround = 0;
        StringBuilder offGround = new StringBuilder();
        for (Mob m : near) {
            Species sp = ((Wildlife) m).species();
            String who = sp.id() + " at " + m.blockPosition().toShortString();
            check(sp.dimension().equals(l.world()), who + " belongs to " + l.world().location().getPath());
            if (l.world().equals(Planets.VULKAR_KEY)) {
                check(!level.getFluidState(m.blockPosition()).is(FluidTags.LAVA), who + " is not in lava");
            }
            if (m instanceof FlyingCreature f && l.world().equals(Planets.AETHERIS_KEY)) {
                check(!f.lost() && m.getY() > 40, who + " is in its island band");
            }
            if (m instanceof LandCreature && sp.ground() != null && m.onGround()) {
                walkers++;
                var on = level.getBlockState(m.getOnPos());          // the block that really carries it (edges count)
                if (!sp.ground().test(on)) offGround.append(who).append(" on ").append(on.getBlock().getName().getString()).append("; ");
                else onGround++;
            }
        }
        // walkers spawn and pick destinations on their own ground, but a path may cross a patch of other rock
        if (walkers > 0) {
            report.add(l.name() + ": " + onGround + "/" + walkers + " walkers on their own ground" + (offGround.isEmpty() ? "" : " (" + offGround + ")"));
            check(onGround * 10 >= walkers * 8, l.name() + ": at least 80 % of the walkers stand on their own ground");
        }
        if (l.name().equals("viridia (night)")) {
            long moths = near.stream().filter(m -> ((Wildlife) m).species() == HalcyonSpecies.GLOWMOTH).count();
            report.add("viridia (night): " + moths + " glowmoths");
        }
    }

    /**
     * Stage 7F: the airless rule, for real. On the Moon (vacuum, no habitat) a sunpod crop on watered, lit farmland gets
     * 600 random ticks and must not grow; an alien sapling and an alien plant report "no air". In the Overworld the same
     * crop ripens and both are fine.
     */
    private int farmingIn;
    private static final BlockPos BED = new BlockPos(8, 200, 8);

    private void farmingBeds(MinecraftServer s) {
        for (ResourceKey<Level> key : List.of(Planets.MOON_KEY, Level.OVERWORLD)) {
            ServerLevel level = s.getLevel(key);
            BlockPos o = BED;
            level.getChunk(o);
            level.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.FORCED, new net.minecraft.world.level.ChunkPos(o), 1,
                new net.minecraft.world.level.ChunkPos(o));
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-3, -2, -3), o.offset(3, 3, 3))) level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-3, -2, -3), o.offset(3, -2, 3))) level.setBlock(p, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-2, -1, -2), o.offset(2, -1, 2))) level.setBlock(p, net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState(), 2);
            level.setBlock(o.offset(0, -1, 2), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2);
            level.setBlock(o.offset(1, 1, 1), net.minecraft.world.level.block.Blocks.GLOWSTONE.defaultBlockState(), 2);
            level.setBlock(o.offset(-2, -1, -2), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
    }

    private void farming(MinecraftServer s) {
        for (ResourceKey<Level> key : List.of(Planets.MOON_KEY, Level.OVERWORLD)) {
            ServerLevel level = s.getLevel(key);
            BlockPos o = BED;
            var crop = (net.minecraft.world.level.block.CropBlock) com.starhaven.halcyon.HalcyonBlocks.SUNPOD_CROP;
            level.setBlock(o, crop.defaultBlockState(), 2);
            var r = net.minecraft.util.RandomSource.create(1);
            for (int i = 0; i < 600; i++) level.getBlockState(o).randomTick(level, o, r);
            int age = crop.getAge(level.getBlockState(o));
            BlockPos sp = o.offset(-2, 0, -2);
            level.setBlock(sp, com.starhaven.wildlife.WildBlocks.PARASOL_SPROUT.defaultBlockState(), 2);
            String sapling = ((com.starhaven.wildlife.AlienSapling) com.starhaven.wildlife.WildBlocks.PARASOL_SPROUT).problem(level, sp);
            String plant = com.starhaven.wildlife.AlienFlora.problem(level, sp, com.starhaven.wildlife.AlienFlora.Liking.ANY);
            boolean airless = key.equals(Planets.MOON_KEY);
            report.add(String.format("farming on %s: sunpod age %d after 600 random ticks (light %d); sapling: %s; plant: %s",
                key.location().getPath(), age, level.getMaxLocalRawBrightness(o), sapling, plant));
            if (airless) {
                check(age == 0, "moon: a crop in vacuum does not grow (age " + age + ")");
                check("no_air".equals(sapling) && "no_air".equals(plant), "moon: saplings and alien plants need air");
            } else {
                check(age == crop.getMaxAge(), "overworld: the alien crop ripens on ordinary farmland (age " + age + ")");
                check(sapling == null && plant == null, "overworld: saplings and alien plants grow");
            }
        }
    }

    private void finish() {
        Species.Temperament[] ts = Species.Temperament.values();
        StringBuilder t = new StringBuilder("temperaments seen (animals within 128 blocks, all legs):");
        for (Species.Temperament x : ts) t.append(' ').append(x.name().toLowerCase()).append('=').append(byTemperament[x.ordinal()]);
        report.add(t.toString());
        report.add("most of each species seen at once: " + bySpecies);
        check(byTemperament[Species.Temperament.HOSTILE.ordinal()] >= 1, "hostile hunters spawned naturally");
        check(byTemperament[Species.Temperament.NEUTRAL.ordinal()] >= 1, "neutral animals spawned naturally");
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("creature-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[creature-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[creature-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "creature-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        pilot = null;
        server.halt(false);
    }
}
