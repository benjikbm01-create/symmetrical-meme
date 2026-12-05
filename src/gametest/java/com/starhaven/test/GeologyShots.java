package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.planetary.PlanetaryBlocks;
import com.starhaven.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 7C real-client screenshots of the new geology, the orbital wrecks, Viridia's trees and an Orbital Collector at
 * work ({@code geology-shots} marker in the client run directory; dev only, {@code -Dstarhaven.clientshot=true}; run
 * {@code ./gradlew runGeologyShots} under Xvfb on a copy of build/geologycheck/world in build/geologyshots/saves/geology,
 * with build/geologycheck/geology-positions.txt copied beside the marker). Every scene goes to a place the feature really
 * generated (the positions the world check recorded), waits for the chunks to load and saves
 * {@code screenshots/geo_<scene>.png}. Underground scenes give the spectator camera Night Vision (chambers are pitch
 * dark; said so in TESTING.md). The collector scene builds a small powered platform (harness-placed, for the photo).
 */
public final class GeologyShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private record Cam(Vec3 pos, float yaw, float pitch) {}

    private interface Locator {
        Cam find(ServerLevel l, BlockPos at);
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    private final Map<String, List<String[]>> positions = new LinkedHashMap<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;
    private static volatile ResourceKey<Level> targetDim;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("geology-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        try {
            for (String line : Files.readAllLines(Path.of("geology-positions.txt"))) {
                String[] f = line.trim().split(" ");
                if (f.length == 5) positions.computeIfAbsent(f[1], k -> new ArrayList<>()).add(f);
            }
        } catch (Exception e) {
            Starhaven.LOG.error("[geoshot] no geology-positions.txt beside the marker", e);
        }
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
        if (++total > 20 * 60 * 30) {
            Starhaven.LOG.error("[geoshot] giving up after 30 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1500) {
                Starhaven.LOG.error("[geoshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[geoshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "geo_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[geoshot] {} -> {}", name, msg.getString()));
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

    /** The chunks round the camera are loaded and rendered (terrain actually there, not a void). */
    private static boolean chunksAround() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return mc.levelRenderer.countRenderedSections() > 20 || mc.levelRenderer.hasRenderedAllSections();
    }

    private static ResourceKey<Level> dim(String id) {
        return ResourceKey.create(Registries.DIMENSION, Starhaven.id(id));
    }

    /** One scene: a recorded feature position (index {@code which}), a camera locator, an optional setup, the shot. */
    private void scene(String name, String feature, int which, long time, boolean dark, Locator where,
                       java.util.function.BiConsumer<ServerLevel, Cam> setup) {
        if (Files.exists(Path.of("screenshots", "geo_" + name + ".png"))) return;   // resumable
        List<String[]> list = positions.get(feature);
        if (list == null || list.isEmpty()) {
            Starhaven.LOG.error("[geoshot] {}: no recorded position for {}", name, feature);
            return;
        }
        String[] f = list.get(Math.min(which, list.size() - 1));
        scene(name, f[0], new BlockPos(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4])), time, dark, where, setup, feature + " #" + which);
    }

    private void scene(String name, String dimension, BlockPos at, long time, boolean dark, Locator where,
                       java.util.function.BiConsumer<ServerLevel, Cam> setup, String feature) {
        if (Files.exists(Path.of("screenshots", "geo_" + name + ".png"))) return;
        ResourceKey<Level> d = dim(dimension);
        Cam[] cam = new Cam[1];
        then(5, GeologyShots::inWorld, () -> {
            target = null;
            targetDim = d;
        });
        then(5, GeologyShots::inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(d);
            p.server.overworld().setDayTime(time);
            for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) l.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz);
            Cam c;
            try {
                c = where.find(l, at);
            } catch (Throwable t) {
                Starhaven.LOG.error("[geoshot] {}: no spot found", name, t);
                c = null;
            }
            if (c == null) c = lookAt(new BlockPos(at.getX(), l.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()), at.getZ()), 14, 8);
            cam[0] = c;
            target = c.pos();
            targetDim = d;
            p.removeAllEffects();
            if (dark) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 120, 0, false, false));
            p.teleportTo(l, c.pos().x, c.pos().y, c.pos().z, c.yaw(), c.pitch());
            if (setup != null) setup.accept(l, c);
            Starhaven.LOG.info("[geoshot] {} ({} at {}) camera {} yaw {} pitch {}", name, feature, at, c.pos(), c.yaw(), c.pitch());
        }));
        then(200, () -> arrived() && chunksAround(), () -> {
            var pl = Minecraft.getInstance().player;
            pl.setYRot(cam[0].yaw());
            pl.setXRot(cam[0].pitch());
        });
        then(40, GeologyShots::inWorld, () -> shot(name));
    }

    // ------------------------------------------------------------------ locators

    /** A camera {@code dist} blocks from a point (on the bearing {@code bearing} degrees), raised {@code up}, looking at it. */
    private static Cam lookAt(BlockPos at, double dist, double up, double bearing) {
        double a = Math.toRadians(bearing);
        Vec3 eye = new Vec3(at.getX() + 0.5 + dist * Math.cos(a), at.getY() + up, at.getZ() + 0.5 + dist * Math.sin(a));
        Vec3 d = Vec3.atCenterOf(at).subtract(eye.add(0, 1.62, 0));
        return new Cam(eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }

    private static Cam lookAt(BlockPos at, double dist, double up) {
        return lookAt(at, dist, up, 45);
    }

    private static BlockPos chunkCentre(ServerLevel l, BlockPos at) {
        int x = (at.getX() & ~15) + 8, z = (at.getZ() & ~15) + 8;
        return new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
    }

    /** A surface landform at the chunk centre (arch, deposit, fissure), seen from {@code dist} away and {@code up} high. */
    private static Locator surface(double dist, double up, double bearing) {
        return (l, at) -> clearView(l, chunkCentre(l, at), dist, up, bearing);
    }

    /** A spire cluster (round the feature's own origin). */
    private static Locator spires(double dist, double up) {
        return (l, at) -> clearView(l, new BlockPos(at.getX(), l.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) + 2,
            at.getZ()), dist, up, 30);
    }

    /**
     * An arch seen side-on: the blocks of its span (solid with open air two below, well above the ground) give its axis;
     * the camera stands square to that axis, {@code dist} away, at the height of the opening.
     */
    private static Locator arch(double dist) {
        return (l, at) -> {
            int cx = (at.getX() & ~15) + 8, cz = (at.getZ() & ~15) + 8;
            double sx = 0, sz = 0, sy = 0, sxx = 0, szz = 0, sxz = 0;
            int n = 0;
            for (int x = cx - 14; x <= cx + 14; x++)
                for (int z = cz - 14; z <= cz + 14; z++) {
                    int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
                    if (top < 0) continue;
                    BlockPos p = new BlockPos(x, top, z);
                    if (!l.getBlockState(p.below(2)).isAir() || !l.getBlockState(p.below(3)).isAir()) continue;
                    n++; sx += x; sz += z; sy += top; sxx += x * x; szz += z * z; sxz += x * z;
                }
            if (n < 4) return clearView(l, chunkCentre(l, at), dist, 4, 20);
            double mx = sx / n, mz = sz / n, my = sy / n;
            double cxx = sxx / n - mx * mx, czz = szz / n - mz * mz, cxz = sxz / n - mx * mz;
            double axis = 0.5 * Math.atan2(2 * cxz, cxx - czz);          // the span's direction
            double side = Math.toDegrees(axis) + 90;                      // look across it
            BlockPos target = BlockPos.containing(mx, my - 3, mz);
            return clearView(l, target, dist, 1, side);
        };
    }

    /**
     * A camera on the first of eight bearings (from {@code bearing}, every 45°) whose eye is in the open, above the
     * ground, with nothing solid between it and the target (so a cliff or the landform itself does not fill the frame).
     */
    private static Cam clearView(ServerLevel l, BlockPos target, double dist, double up, double bearing) {
        Cam first = null;
        for (int k = 0; k < 8; k++) {
            Cam cam = lookAt(target, dist, up, bearing + k * 45);
            int ground = l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(cam.pos().x), (int) Math.floor(cam.pos().z));
            if (cam.pos().y < ground + 1.5) {   // raise the eye above the ground there and look down at the target again
                Vec3 eye = new Vec3(cam.pos().x, ground + 2, cam.pos().z);
                Vec3 d = Vec3.atCenterOf(target).subtract(eye.add(0, 1.62, 0));
                cam = new Cam(eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
            }
            if (first == null) first = cam;
            Vec3 eye = cam.pos().add(0, 1.62, 0), to = Vec3.atCenterOf(target);
            double len = eye.distanceTo(to);
            boolean clear = true;
            for (double t = 0; t < len - 3 && clear; t += 0.7) {
                BlockPos p = BlockPos.containing(eye.add(to.subtract(eye).scale(t / len)));
                if (!l.getBlockState(p).getCollisionShape(l, p).isEmpty()) clear = false;
            }
            if (clear) return cam;
        }
        return first;
    }

    /**
     * Inside a chamber: the cave air in the chunk-centre column; then the camera stands near one end of the open space,
     * looking along its longest run.
     */
    private static Locator chamber() {
        return (l, at) -> {
            int x = (at.getX() & ~15) + 8, z = (at.getZ() & ~15) + 8;
            BlockPos inside = null;
            for (int r = 0; r <= 4 && inside == null; r++)
                for (int ox = -r; ox <= r && inside == null; ox++)
                    for (int oz = -r; oz <= r && inside == null; oz++) {
                        int top = l.getHeight(Heightmap.Types.WORLD_SURFACE, x + ox, z + oz);
                        for (int y = top - 4; y > l.getMinBuildHeight() + 2; y--) {
                            BlockPos p = new BlockPos(x + ox, y, z + oz);
                            if (l.getBlockState(p).is(Blocks.CAVE_AIR) && l.getBlockState(p.above()).is(Blocks.CAVE_AIR)
                                && l.getBlockState(p.below()).is(Blocks.CAVE_AIR)) { inside = p; break; }
                        }
                    }
            if (inside == null) return null;
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            int best = 0, bestRun = -1;
            for (int k = 0; k < 4; k++) {
                int run = 0;
                while (run < 24 && open(l, inside.offset(dirs[k][0] * (run + 1), 0, dirs[k][1] * (run + 1)))) run++;
                if (run > bestRun) { bestRun = run; best = k; }
            }
            // back up to the far wall of the opposite side, then look along the run
            int back = 0;
            while (back < 12 && open(l, inside.offset(-dirs[best][0] * (back + 1), 0, -dirs[best][1] * (back + 1)))) back++;
            BlockPos eye = inside.offset(-dirs[best][0] * Math.max(0, back - 1), -1, -dirs[best][1] * Math.max(0, back - 1));
            float yaw = (float) Math.toDegrees(Math.atan2(-dirs[best][0], dirs[best][1]));
            return new Cam(Vec3.atBottomCenterOf(eye), yaw, 12);
        };
    }

    private static boolean open(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        return s.isAir() || !s.getFluidState().isEmpty() || s.is(ModBlocks.LIQUID_METHANE);
    }

    /** A wreck in an orbit: the barrel is at the recorded chunk's centre at some height; find it and look at it. */
    private static Locator wreck() {
        return (l, at) -> {
            int x = (at.getX() & ~15) + 8, z = (at.getZ() & ~15) + 8;
            for (int y = 30; y < 170; y++) {
                if (l.getBlockState(new BlockPos(x, y, z)).is(Blocks.BARREL)) return lookAt(new BlockPos(x, y, z), 9, 2, 30);
            }
            return null;
        };
    }

    /** Down a lava-tube skylight: a narrow column at least 8 deeper than the ground 4 blocks round it; look down into it. */
    private static Locator pit() {
        return (l, at) -> {
            int x0 = (at.getX() & ~15) + 8, z0 = (at.getZ() & ~15) + 8;
            for (int r = 0; r <= 12; r++)
                for (int ox = -r; ox <= r; ox++)
                    for (int oz = -r; oz <= r; oz++) {
                        if (Math.max(Math.abs(ox), Math.abs(oz)) != r) continue;
                        int x = x0 + ox, z = z0 + oz;
                        int top = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                        int rim = Integer.MAX_VALUE;
                        for (int[] d : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) rim = Math.min(rim, l.getHeight(Heightmap.Types.WORLD_SURFACE, x + d[0], z + d[1]));
                        if (top < rim - 8) return new Cam(new Vec3(x + 3.5, rim + 4, z + 3.5), 135, 62);
                    }
            return null;
        };
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(200, GeologyShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, GeologyShots::inWorld, () -> Minecraft.getInstance().options.hideGui = true);
        // ---- the Moon
        scene("moon_lava_tube", "geo_moon_lava_tube", 0, 6000, true, chamber(), null);
        scene("moon_lava_tube_skylight", "geo_moon_lava_tube", 1, 6000, false, pit(), null);
        scene("moon_ilmenite_outcrop", "geo_moon_ilmenite_outcrop", 0, 6000, false, surface(10, 5, 40), null);
        // ---- Mars
        scene("mars_hoodoos", "geo_mars_hoodoos", 0, 6000, false, spires(16, 4), null);
        scene("mars_arch", "geo_mars_arch", 0, 6000, false, arch(22), null);
        scene("mars_hematite_bed", "geo_mars_hematite_bed", 0, 6000, false, surface(9, 5, 40), null);
        scene("mars_glacier_cave", "geo_mars_glacier_cave", 0, 6000, true, chamber(), null);
        // ---- Mercury
        scene("mercury_melt_sheet", "geo_mercury_melt_sheet", 0, 6000, false, surface(11, 6, 40), null);
        scene("mercury_hollows_cavern", "geo_mercury_hollows_cavern", 0, 6000, true, chamber(), null);
        // ---- Venus
        scene("venus_fumarole", "geo_venus_fumarole", 0, 6000, false, surface(9, 9, 40), null);
        scene("venus_lava_tube", "geo_venus_lava_tube", 0, 6000, true, chamber(), null);
        // ---- Titan
        scene("titan_methane_cave", "geo_titan_methane_cave", 0, 6000, true, chamber(), null);
        scene("titan_ice_spires", "geo_titan_ice_spires", 0, 6000, false, spires(18, 5), null);
        scene("titan_arch", "geo_titan_arch", 0, 6000, false, arch(22), null);
        // second and third examples of the landforms that depend most on the ground around them (the best one is published)
        for (int k = 1; k <= 2; k++) {
            scene("titan_ice_spires_" + k, "geo_titan_ice_spires", k, 6000, false, spires(18, 5), null);
            scene("titan_arch_" + k, "geo_titan_arch", k, 6000, false, arch(22), null);
            scene("mars_arch_" + k, "geo_mars_arch", k, 6000, false, arch(22), null);
            scene("enceladus_ice_arch_" + k, "geo_enceladus_ice_arch", k, 6000, false, arch(20), null);
            scene("europa_penitentes_" + k, "geo_europa_penitentes", k, 6000, false, spires(14, 3), null);
        }
        // ---- Enceladus
        scene("enceladus_penitentes", "geo_enceladus_penitentes", 0, 6000, false, spires(14, 3), null);
        scene("enceladus_ice_arch", "geo_enceladus_ice_arch", 0, 6000, false, arch(20), null);
        scene("enceladus_sea_pocket", "geo_enceladus_sea_pocket", 0, 6000, true, chamber(), null);
        scene("enceladus_plume_frost", "plume_frost", 0, 6000, false, (l, at) -> {
            for (int x = at.getX() & ~15; x < (at.getX() & ~15) + 16; x++)
                for (int z = at.getZ() & ~15; z < (at.getZ() & ~15) + 16; z++) {
                    int y = l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                    if (l.getBlockState(new BlockPos(x, y, z)).is(ModBlocks.GEYSER_VENT)) {
                        // the vent lies on a fissure floor: look down on it from above the rim
                        Vec3 eye = new Vec3(x + 3.5, y + 10, z + 3.5);
                        Vec3 d = Vec3.atCenterOf(new BlockPos(x, y, z)).subtract(eye.add(0, 1.62, 0));
                        return new Cam(eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
                    }
                }
            return null;
        }, null);
        // ---- Europa
        scene("europa_penitentes", "geo_europa_penitentes", 0, 6000, false, spires(14, 3), null);
        scene("europa_chaos_rafts", "geo_europa_chaos_rafts", 0, 6000, false, spires(14, 4), null);
        // ---- Nyx and Halcyon worlds
        scene("glacius_crystal_cavern", "geo_glacius_crystal_cavern", 0, 6000, true, chamber(), null);
        scene("umbra_graviton_vault", "geo_umbra_graviton_vault", 0, 6000, true, chamber(), null);
        scene("vulkar_basalt_columns", "geo_vulkar_basalt_columns", 0, 6000, false, spires(14, 4), null);
        scene("vulkar_rift", "geo_vulkar_rift", 0, 6000, false, surface(14, 8, 40), null);
        // ---- the staging orbits: a derelict satellite in each
        for (String o : List.of("lunar_orbit", "mars_orbit", "halcyon_orbit", "elysian_orbit", "obsidian_orbit", "nyx_orbit")) {
            scene(o + "_wreck", "wreck_" + o, 0, 6000, false, wreck(), null);
        }
        // ---- an Orbital Collector at work in lunar orbit (harness-built platform: four solar panels round the collector)
        scene("lunar_orbit_collector", "lunar_orbit", new BlockPos(648, 100, 900), 6000, false,
            (l, at) -> lookAt(at, 6, 2, 60), (l, c) -> {
                BlockPos centre = new BlockPos(648, 100, 900);
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) l.setBlockAndUpdate(centre.offset(dx, -1, dz), ModBlocks.HABITAT_FLOOR.defaultBlockState());
                l.setBlockAndUpdate(centre, PlanetaryBlocks.ORBITAL_COLLECTOR.defaultBlockState());
                for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) l.setBlockAndUpdate(centre.relative(dir), ModBlocks.SOLAR_PANEL.defaultBlockState());
            }, "harness platform");
        // ---- Viridia's parasol groves (the Stage 7C tree shapes), in the area the world check generated
        scene("viridia_groves", "viridia", new BlockPos(40 * 16 + 8, 0, 40 * 16 + 8), 6000, false,
            (l, at) -> new Cam(new Vec3(at.getX() + 0.5, l.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) + 4, at.getZ() + 0.5), 30, 8),
            null, "viridia trees");
        scene("viridia_groves_high", "viridia", new BlockPos(38 * 16 + 8, 0, 42 * 16 + 8), 6000, false,
            (l, at) -> new Cam(new Vec3(at.getX() + 0.5, l.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) + 18, at.getZ() + 0.5), 200, 22),
            null, "viridia trees");
        then(10, GeologyShots::inWorld, () -> Minecraft.getInstance().stop());
    }
}
