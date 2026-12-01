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

    private static final List<Leg> LEGS = List.of(
        new Leg("viridia (day)", Planets.VIRIDIA_KEY, 1200, 1000),
        new Leg("viridia (night)", Planets.VIRIDIA_KEY, 1200, 18000),
        new Leg("neridia", Planets.NERIDIA_KEY, 1200, 6000),
        new Leg("aetheris", Planets.AETHERIS_KEY, 1200, 6000),
        new Leg("vulkar", Planets.VULKAR_KEY, 1200, 6000));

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
        for (Species sp : HalcyonSpecies.ALL) {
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
        if (l.name().contains("night")) {
            long moths = near.stream().filter(m -> ((Wildlife) m).species() == HalcyonSpecies.GLOWMOTH).count();
            report.add("viridia (night): " + moths + " glowmoths");
        }
    }

    private void finish() {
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
