package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.Species;
import com.starhaven.creature.Wildlife;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.nyx.NyxSites;
import com.starhaven.nyx.NyxSpecies;
import com.starhaven.registry.ModBlocks;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 6G real-client screenshots of the Nyx system ({@code nyx-shots} marker in the client run directory; dev only,
 * {@code -Dstarhaven.clientshot=true}; run {@code ./gradlew runNyxClientshots} under Xvfb on a copy of the world left by
 * runNyxCheck in build/nyxclient/saves/nyx). The camera is a spectator: each scene teleports it to a place found in the
 * real generated world (the landing area, a lumen valley lake, a lumicap stand, a glowing cave, the stations, a gravity
 * well), waits for the chunks, and saves {@code screenshots/nyx_<scene>.png}. Wildlife scenes place a few animals in
 * front of the camera with their AI off (harness-placed, for the photo; natural spawning is checked by runNyxCheck).
 */
public final class NyxShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;
    private static volatile ResourceKey<Level> targetDim;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("nyx-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private void tick(Minecraft mc) {
        if (mc.screen != null && mc.level == null) {
            String skip = net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton").getString();
            for (var child : mc.screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(skip)) {
                    b.onPress();
                    return;
                }
            }
        }
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++total > 20 * 60 * 25) {
            Starhaven.LOG.error("[nyxshot] giving up after 25 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1500) {
                Starhaven.LOG.error("[nyxshot] step never became ready; skipped");
                steps.poll();
                stuck = 0;
            }
            return;
        }
        stuck = 0;
        if (wait++ < step.delay()) return;
        wait = 0;
        steps.poll();
        try {
            step.action().run();
        } catch (Throwable t) {
            Starhaven.LOG.error("[nyxshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "nyx_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[nyxshot] {} -> {}", name, msg.getString()));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean arrived() {
        var pl = Minecraft.getInstance().player;
        Vec3 t = target;
        return pl != null && t != null && Math.abs(pl.getX() - t.x) < 4 && Math.abs(pl.getZ() - t.z) < 4
            && (targetDim == null || pl.level().dimension().equals(targetDim));
    }

    private static boolean chunksAround() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return true;
    }

    /** A camera placement computed on the server in the real world: position and look. */
    private record Cam(Vec3 pos, float yaw, float pitch) {}

    private interface Locator {
        Cam find(ServerLevel l);
    }

    /** One scene: where, when (overworld clock), how to find the camera spot, an optional setup, then the shot. */
    private void scene(String name, ResourceKey<Level> dim, long time, Locator where, java.util.function.BiConsumer<ServerLevel, Cam> setup) {
        // resumable: a scene whose screenshot exists already is skipped (the shared sandbox may kill a long run)
        if (Files.exists(Path.of("screenshots", "nyx_" + name + ".png"))) return;
        Cam[] cam = new Cam[1];
        then(5, NyxShots::inWorld, () -> {
            target = null;                     // until the server has placed the camera (no stale "arrived")
            targetDim = dim;
        });
        then(5, NyxShots::inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(dim);
            p.server.overworld().setDayTime(time);
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) l.getChunk(cx, cz);
            Cam c;
            try {
                c = where.find(l);
            } catch (Throwable t) {
                Starhaven.LOG.error("[nyxshot] {}: no spot found", name, t);
                c = null;
            }
            if (c == null) {
                int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0) + 3;
                c = new Cam(new Vec3(0.5, Math.max(y, 90), 0.5), 0, 10);
            }
            cam[0] = c;
            target = c.pos();
            targetDim = dim;
            p.teleportTo(l, c.pos().x, c.pos().y, c.pos().z, c.yaw(), c.pitch());
            if (setup != null) setup.accept(l, c);
            Starhaven.LOG.info("[nyxshot] {} at {} yaw {} pitch {}", name, c.pos(), c.yaw(), c.pitch());
        }));
        then(220, () -> arrived() && chunksAround(), () -> {
            var pl = Minecraft.getInstance().player;
            pl.setYRot(cam[0].yaw());
            pl.setXRot(cam[0].pitch());
        });
        then(30, NyxShots::inWorld, () -> shot(name));
    }

    // ------------------------------------------------------------------ locators

    private static Cam surface(ServerLevel l, int x, int z, int up, float yaw, float pitch) {
        l.getChunk(x >> 4, z >> 4);
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new Cam(new Vec3(x + 0.5, y + up, z + 0.5), yaw, pitch);
    }

    /** The nearest surface block of a kind within r blocks of (x0, z0) (columns on a 2-block grid, top 24 blocks). */
    private static BlockPos nearest(ServerLevel l, Block block, int x0, int z0, int r, int depth) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (int x = x0 - r; x <= x0 + r; x += 2) for (int z = z0 - r; z <= z0 + r; z += 2) {
            l.getChunk(x >> 4, z >> 4);
            int top = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            for (int y = top; y > top - depth && y > l.getMinBuildHeight(); y--) {
                if (l.getBlockState(new BlockPos(x, y, z)).is(block)) {
                    double d = (x - x0) * (x - x0) + (z - z0) * (z - z0);
                    if (d < bd) {
                        bd = d;
                        best = new BlockPos(x, y, z);
                    }
                    break;
                }
            }
        }
        return best;
    }

    /** A camera {@code dist} blocks south-east of a point, raised {@code up}, looking at it. */
    private static Cam lookAt(BlockPos at, double dist, double up) {
        Vec3 eye = new Vec3(at.getX() + 0.5 + dist * 0.7, at.getY() + up, at.getZ() + 0.5 + dist * 0.7);
        Vec3 d = Vec3.atCenterOf(at).subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new Cam(eye, yaw, pitch);
    }

    /** A cave spot: a glimmershroom (or crystal) with no sky above it; the camera stands in the cave beside it. */
    private static Cam cave(ServerLevel l, Block glow, int r) {
        for (int ring = 0; ring <= r; ring += 4) {
            for (int x = -ring; x <= ring; x += 2) for (int z = -ring; z <= ring; z += 2) {
                if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
                l.getChunk(x >> 4, z >> 4);
                int top = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top - 9; y > l.getMinBuildHeight() + 5; y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!l.getBlockState(p).is(glow) || l.canSeeSky(p)) continue;
                    // a free spot 3-5 blocks away at about the same height
                    for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
                        BlockPos q = p.offset(dx, 1, dz);
                        if (Math.abs(dx) + Math.abs(dz) < 4) continue;
                        if (l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir() && !l.canSeeSky(q)) {
                            Cam c = lookAt(p, 0, 0);
                            Vec3 eye = Vec3.atBottomCenterOf(q).add(0, 0.2, 0);
                            Vec3 d = Vec3.atCenterOf(p).subtract(eye.add(0, 1.6, 0));
                            return new Cam(eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
                                (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
                        }
                    }
                }
            }
        }
        return null;
    }

    /** Over a lumen-valley lake: 15 blocks above a starwort bed, looking down along the valley floor. */
    private static Cam valley(ServerLevel l, float pitchUp) {
        BlockPos w = nearest(l, NyxBlocks.STARWORT, 0, 0, 160, 12);
        if (w == null) return null;
        int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, w.getX(), w.getZ());
        // look the way the open water runs (the longest stretch of water among four directions)
        float bestYaw = 0;
        int bestRun = -1;
        for (int k = 0; k < 4; k++) {
            int dx = k == 1 ? 1 : k == 3 ? -1 : 0, dz = k == 0 ? 1 : k == 2 ? -1 : 0, run = 0;
            while (run < 40 && l.getHeight(Heightmap.Types.MOTION_BLOCKING, w.getX() + dx * run, w.getZ() + dz * run) <= top + 1) run++;
            if (run > bestRun) {
                bestRun = run;
                bestYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            }
        }
        return new Cam(new Vec3(w.getX() + 0.5, top + 15, w.getZ() + 0.5), bestYaw, 38 - pitchUp);
    }

    private static void animals(ServerLevel l, Cam c, Species sp, int n, double dist, double up, int display) {
        Vec3 look = Vec3.directionFromRotation(0, c.yaw());
        for (int i = 0; i < n; i++) {
            Vec3 side = new Vec3(-look.z, 0, look.x).scale((i - (n - 1) / 2.0) * (sp.width() + 1.2));
            Vec3 at = c.pos().add(look.scale(dist)).add(side);
            int ground = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
            double y = sp.medium() == Species.Medium.LAND ? ground : Math.max(ground + 1, c.pos().y + up);
            Mob m = (Mob) Creatures.type(sp).create(l);
            if (m == null) continue;
            m.moveTo(at.x, y, at.z, c.yaw() + 180 + i * 20, 0);
            m.setNoAi(true);
            m.setPersistenceRequired();
            l.addFreshEntity(m);
            if (display > 0 && m instanceof Wildlife w) w.setDisplay(display);
        }
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(80, NyxShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, NyxShots::inWorld, () -> Minecraft.getInstance().options.hideGui = true);
        var N = Planets.NOCTIS_KEY;
        var G = Planets.GLACIUS_KEY;
        var U = Planets.UMBRA_KEY;
        // ---- Nyx orbit
        scene("orbit_noctis_below", Planets.NYX_ORBIT_KEY, 6000, l -> new Cam(new Vec3(0.5, 140, 0.5), 215, 25), null);
        scene("orbit_veil", Planets.NYX_ORBIT_KEY, 6000, l -> new Cam(new Vec3(0.5, 140, 0.5), 230, -30), null);
        // ---- Noctis (eternal dusk)
        scene("noctis_landing", N, 6000, l -> surface(l, 0, 0, 3, 200, 8), null);
        scene("noctis_landing_b", N, 6000, l -> surface(l, 6, 6, 3, 40, 5), null);
        scene("noctis_sky", N, 6000, l -> surface(l, 0, 0, 3, 100, -45), null);
        scene("noctis_lumen_valley", N, 6000, l -> valley(l, 0f), null);
        scene("noctis_fungal_reach", N, 6000, l -> {
            BlockPos c = nearest(l, NyxBlocks.LUMICAP, 40, -40, 160, 6);
            return c == null ? null : lookAt(c.below(4), 12, 3);
        }, null);
        scene("noctis_spire", N, 6000, l -> {
            // the tallest column near the origin (a needle spire)
            BlockPos best = null;
            for (int x = -150; x <= 150; x += 3) for (int z = -150; z <= 150; z += 3) {
                if (Math.abs(x) < 60 && Math.abs(z) < 60) continue;
                l.getChunk(x >> 4, z >> 4);
                int y = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if (l.getBlockState(new BlockPos(x, y - 1, z)).is(NyxBlocks.NOCTIS_STONE) && (best == null || y > best.getY())) best = new BlockPos(x, y, z);
            }
            return best == null ? null : lookAt(best.below(12), 22, 6);
        }, null);
        scene("noctis_cave", N, 6000, l -> cave(l, NyxBlocks.GLIMMERSHROOM, 96), null);
        scene("noctis_station", N, 6000, l -> {
            var s = NyxSites.siteOf(l.getSeed(), NyxSites.World.NOCTIS, 0, 0);
            l.getChunk(s.x() >> 4, s.z() >> 4);
            return lookAt(new BlockPos(s.x(), l.getHeight(Heightmap.Types.WORLD_SURFACE, s.x(), s.z()) - 4, s.z()), 13, 7);
        }, null);
        scene("noctis_wildlife", N, 6000, l -> surface(l, 3, -3, 2, 0, 5), (l, c) -> {
            animals(l, c, NyxSpecies.DUSKHORN, 2, 7, 0, 0);
            animals(l, c, NyxSpecies.LUMENFLY, 5, 4, 1.2, 0);
        });
        scene("noctis_gloomstalker_warning", N, 6000, l -> surface(l, -5, 4, 2, 90, 15), (l, c) ->
            animals(l, c, NyxSpecies.GLOOMSTALKER, 1, 4, 0, 90));
        scene("noctis_nocturne", N, 6000, l -> valley(l, 20f), (l, c) -> animals(l, c, NyxSpecies.NOCTURNE, 1, 10, -6, 0));
        scene("noctis_infrastructure", N, 6000, l -> surface(l, 10, 10, 2, 135, 10), (l, c) -> {
            // a small outpost: lamps, a wind turbine on a mast, a battery
            BlockPos base = BlockPos.containing(c.pos().add(Vec3.directionFromRotation(0, c.yaw()).scale(7)));
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base.getX(), base.getZ());
            BlockPos g = new BlockPos(base.getX(), y, base.getZ());
            for (int i = 0; i < 4; i++) l.setBlockAndUpdate(g.above(i).east(2), ModBlocks.WEATHERED_HULL.defaultBlockState());
            l.setBlockAndUpdate(g.above(4).east(2), ModBlocks.WIND_TURBINE.defaultBlockState());
            l.setBlockAndUpdate(g.west(2), NyxBlocks.LUMICAP_LANTERN.defaultBlockState());
            l.setBlockAndUpdate(g.north(2), NyxBlocks.LUMICAP_LANTERN.defaultBlockState());
            l.setBlockAndUpdate(g, ModBlocks.BATTERY.defaultBlockState());
        });
        // ---- Glacius
        scene("glacius_day", G, 5000, l -> surface(l, 0, 0, 3, 160, 6), null);
        scene("glacius_peaks", G, 5000, l -> {
            BlockPos best = null;
            for (int x = -200; x <= 200; x += 8) for (int z = -200; z <= 200; z += 8) {
                l.getChunk(x >> 4, z >> 4);
                int y = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if (best == null || y > best.getY()) best = new BlockPos(x, y, z);
            }
            return best == null ? null : lookAt(best.below(30), 70, 20);
        }, null);
        scene("glacius_night", G, 18000, l -> surface(l, 0, 0, 3, 20, -30), null);
        scene("glacius_ice_cave", G, 5000, l -> cave(l, NyxBlocks.RIME_CRYSTAL, 120), null);
        scene("glacius_station", G, 5000, l -> {
            var s = NyxSites.siteOf(l.getSeed(), NyxSites.World.GLACIUS, 0, 0);
            l.getChunk(s.x() >> 4, s.z() >> 4);
            return lookAt(new BlockPos(s.x(), l.getHeight(Heightmap.Types.WORLD_SURFACE, s.x(), s.z()) - 3, s.z()), 14, 8);
        }, null);
        scene("glacius_geothermal", G, 5000, l -> {
            BlockPos g = nearest(l, NyxBlocks.GEOTHERMAL_ROCK, 0, 0, 400, 4);
            return g == null ? null : lookAt(g, 10, 6);
        }, null);
        scene("glacius_wildlife", G, 5000, l -> surface(l, -4, 4, 2, 270, 5), (l, c) -> {
            animals(l, c, NyxSpecies.RIMEBACK, 2, 7, 0, 0);
            animals(l, c, NyxSpecies.ICEWISP, 3, 4, 1.5, 0);
        });
        // ---- Umbra
        scene("umbra_landing", U, 6000, l -> surface(l, 0, 0, 3, 60, 4), null);
        scene("umbra_rift", U, 6000, l -> {
            for (int r = 0; r < 300; r += 8) for (int a = 0; a < 360; a += 15) {
                int x = (int) (Math.cos(Math.toRadians(a)) * r), z = (int) (Math.sin(Math.toRadians(a)) * r);
                l.getChunk(x >> 4, z >> 4);
                if (l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) < 34) return lookAt(new BlockPos(x, 30, z), 40, 60);
            }
            return null;
        }, null);
        scene("umbra_gravity_well", U, 6000, l -> {
            var s = NyxSites.siteOf(l.getSeed(), NyxSites.World.UMBRA, 0, 0);
            BlockPos core = nearest(l, NyxBlocks.GRAVITY_WELL_CORE, s.x(), s.z(), 12, 30);
            if (core == null) core = new BlockPos(s.x(), l.getHeight(Heightmap.Types.WORLD_SURFACE, s.x(), s.z()), s.z());
            return lookAt(core.above(8), 16, 3);
        }, (l, c) -> animals(l, c, NyxSpecies.VOIDSKATE, 2, 9, 4, 0));
        scene("umbra_station_hut", U, 6000, l -> {
            var s = NyxSites.siteOf(l.getSeed(), NyxSites.World.UMBRA, 0, 0);
            return lookAt(new BlockPos(s.x(), l.getHeight(Heightmap.Types.WORLD_SURFACE, s.x(), s.z()), s.z()), 26, 14);
        }, null);
        scene("umbra_sky", U, 6000, l -> surface(l, 0, 0, 3, 210, -40), null);
        then(10, NyxShots::inWorld, () -> Minecraft.getInstance().stop());
    }
}
