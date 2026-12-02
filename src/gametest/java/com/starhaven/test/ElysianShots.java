package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.elysian.ElysianBlocks;
import com.starhaven.elysian.ElysianCreatures;
import com.starhaven.elysian.ElysianSites;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.Species;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * Real-client screenshots of the Elysian system (dev only, {@code -Dstarhaven.clientshot=true} with an
 * {@code elysian-shots} marker in the run directory; ClientShots stands aside then). Each scene teleports the
 * spectator camera to a place the server finds in the generated world (a landmass rim, a valley under the
 * landmasses, a vale, a cave with glowcaps, a reef, a Pathfinder site...), sets the time, waits for the chunks to
 * stream in and grabs the screen. Wildlife scenes place a few animals in front of the camera (marked "posed" in the
 * file name: the natural spawning itself is measured by runElysianCheck). Screenshots: build/elysianshots/screenshots/.
 */
public final class ElysianShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    /** Where a scene's camera goes: position and view, found on the server. */
    private record View(double x, double y, double z, float yaw, float pitch) {}

    /** Scene prefixes to shoot (the marker file's words, e.g. "pelagia orbit"); empty = all. Lets a run be split. */
    private static final java.util.List<String> ONLY = readOnly();

    private static java.util.List<String> readOnly() {
        try {
            return java.util.Arrays.stream(java.nio.file.Files.readString(java.nio.file.Path.of("elysian-shots")).trim().split("[\\s,]+"))
                .filter(w -> !w.isEmpty()).toList();
        } catch (java.io.IOException e) {
            return java.util.List.of();
        }
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, total, stuck;
    private static volatile int[] target;
    private static volatile ResourceKey<Level> targetDim;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("starhaven.clientshot") || !java.nio.file.Files.exists(java.nio.file.Path.of("elysian-shots"))) return;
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
            Starhaven.LOG.error("[elysianshot] giving up after 25 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1500) {
                Starhaven.LOG.error("[elysianshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[elysianshot] step failed", t);
        }
    }

    private static void onServer(java.util.function.Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[elysianshot] {} -> {}", name, msg.getString()));
    }

    private static boolean arrived() {
        var pl = Minecraft.getInstance().player;
        int[] t = target;
        var dim = targetDim;
        return pl != null && t != null && Math.abs(pl.getX() - t[0]) < 8 && Math.abs(pl.getZ() - t[1]) < 8
            && (dim == null || pl.level().dimension().equals(dim));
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

    // ------------------------------------------------------------------ finders (server thread)

    private static int top(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    /** The ground (not the canopy) under a column. */
    private static int ground(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static View origin(ServerLevel l, float yaw, float pitch, int up) {
        int y = top(l, 0, 0);
        if (y <= l.getMinBuildHeight() + 1) y = 110;
        return new View(0.5, y + up, 0.5, yaw, pitch);
    }

    /** Zephyria: walk out from the origin until the landmass ends; stand back from the rim looking out and down. */
    private static View rim(ServerLevel l) {
        int y0 = top(l, 0, 0);
        for (int x = 0; x < 120; x++) {
            if (top(l, x, 0) < y0 - 25) {
                return new View(x - 6.5, y0 + 4, 0.5, -90, 28);
            }
        }
        return origin(l, -90, 20, 3);
    }

    /** Zephyria: a valley floor under a landmass edge, looking up at the undersides and the falls. */
    private static View valley(ServerLevel l) {
        int y0 = top(l, 0, 0);
        for (int x = 0; x < 160; x++) {
            if (top(l, x, 0) < 96) {
                int g = top(l, x + 14, 0);
                return new View(x + 14.5, Math.min(g, 95) + 8, 0.5, 90, -28);
            }
        }
        return new View(0.5, 70, 0.5, 0, -20);
    }

    /** Aurora: the lowest spot in a ring around the origin (a misty vale), looking along it. */
    private static View vale(ServerLevel l) {
        int bx = 0, bz = 0, best = 999;
        for (int r = 40; r <= 200; r += 40) {
            for (int a = 0; a < 360; a += 20) {
                int x = (int) (r * Math.cos(Math.toRadians(a))), z = (int) (r * Math.sin(Math.toRadians(a)));
                int y = top(l, x, z);
                if (y < best) { best = y; bx = x; bz = z; }
            }
        }
        return new View(bx + 0.5, best + 6, bz + 0.5, 45, 12);
    }

    /** The nearest block matching within r of the origin, scanning below the surface (caves) or at the floor. */
    private static BlockPos find(ServerLevel l, int r, Function<BlockState, Boolean> what, boolean underground) {
        for (int d = 8; d <= r; d += 8) {
            for (int x = -d; x <= d; x += 2) for (int z = -d; z <= d; z += 2) {
                if (Math.max(Math.abs(x), Math.abs(z)) < d - 7) continue;
                int t = top(l, x, z);
                int lo = underground ? 50 : t - 16, hi = underground ? t - 8 : t;
                for (int y = lo; y < hi; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (what.apply(l.getBlockState(p))) return p;
                }
            }
        }
        return null;
    }

    /**
     * A flat open spot (a 7x7 patch within one block of level, under open sky, on the given ground) in rings around
     * the origin; the camera stands 7 blocks south of it, looking north... i.e. looking along +z at it.
     */
    private static View stage(ServerLevel l, java.util.function.Predicate<BlockState> ground, int reach) {
        for (int r = 8; r <= reach; r += 8) {
            for (int a = 0; a < 360; a += 15) {
                int cx = (int) (r * Math.cos(Math.toRadians(a))), cz = (int) (r * Math.sin(Math.toRadians(a)));
                int lo = 999, hi = -999;
                boolean ok = true;
                for (int dx = -3; dx <= 3 && ok; dx++) for (int dz = -2; dz <= 7 && ok; dz++) {
                    int g = ground(l, cx + dx, cz + dz);
                    if (top(l, cx + dx, cz + dz) != g || !ground.test(l.getBlockState(new BlockPos(cx + dx, g - 1, cz + dz)))) ok = false;
                    lo = Math.min(lo, g);
                    hi = Math.max(hi, g);
                }
                if (ok && hi - lo <= 1) return new View(cx + 0.5, hi + 2.2, cz + 0.5, 0, 12);
            }
        }
        return null;
    }

    /** Pelagia: the first sandy shore south of the origin; the camera stands inland looking out to sea. */
    private static View beach(ServerLevel l) {
        for (int z = 4; z < 120; z++) {
            int g = ground(l, 0, z);
            if (g >= 64 && g <= 68 && l.getBlockState(new BlockPos(0, g - 1, z)).is(ElysianBlocks.PELAGIA_SAND)
                && l.getBlockState(new BlockPos(0, 63, z + 4)).is(Blocks.WATER)) {
                return new View(0.5, g + 3, z + 7.5, 180, 15);       // out over the shallows, looking back at the beach
            }
        }
        return null;
    }

    /** Sunreef coral at least four blocks under the surface. */
    private static BlockPos reef(ServerLevel l) {
        return find(l, 160, s -> s.is(ElysianBlocks.SUNREEF_CORAL), false) == null ? null : findDeep(l);
    }

    private static BlockPos findDeep(ServerLevel l) {
        for (int d = 8; d <= 160; d += 8) {
            for (int x = -d; x <= d; x += 2) for (int z = -d; z <= d; z += 2) {
                if (Math.max(Math.abs(x), Math.abs(z)) < d - 7) continue;
                l.getChunk(x >> 4, z >> 4);
                int f = l.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                BlockPos p = new BlockPos(x, f, z);
                if (f < 59 && l.getBlockState(p).is(ElysianBlocks.SUNREEF_CORAL) || l.getBlockState(p.below()).is(ElysianBlocks.SUNREEF_CORAL)
                    && f < 59) {
                    if (l.getBlockState(p.above(3)).is(Blocks.WATER)) return p;
                }
            }
        }
        return null;
    }

    /** A glowcap with rock above it (a cave, not the forest floor). */
    private static BlockPos cave(ServerLevel l) {
        for (int d = 8; d <= 160; d += 8) {
            for (int x = -d; x <= d; x += 2) for (int z = -d; z <= d; z += 2) {
                if (Math.max(Math.abs(x), Math.abs(z)) < d - 7) continue;
                int t = top(l, x, z);
                for (int y = 45; y < t - 6; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!l.getBlockState(p).is(ElysianBlocks.GLOWCAP)) continue;
                    for (int k = 2; k < 24; k++) {
                        BlockState a = l.getBlockState(p.above(k));
                        if (a.is(ElysianBlocks.AURORA_STONE) || a.is(ElysianBlocks.AURORA_SOIL)) return p;
                    }
                }
            }
        }
        return null;
    }

    private static View near(BlockPos p, double back, double up, float yaw, float pitch) {
        if (p == null) return null;
        double rad = Math.toRadians(yaw);
        return new View(p.getX() + 0.5 + Math.sin(rad) * back, p.getY() + up, p.getZ() + 0.5 - Math.cos(rad) * back, yaw, pitch);
    }

    private static View site(ServerLevel l, ElysianSites.World w) {
        var s = ElysianSites.siteOf(l.getSeed(), w, 0, 0);
        int y = top(l, s.x(), s.z());
        if (w == ElysianSites.World.ORBIT) y = 96 + Math.floorMod(s.x() * 7 + s.z() * 3, 40);     // as ElysianSites builds it
        return new View(s.x() + 0.5 - 10, y + 6, s.z() + 0.5 - 10, -45, 22);
    }

    private static void spawn(ServerLevel l, Species sp, double x, double y, double z, float yaw) {
        Mob m = (Mob) Creatures.type(sp).create(l, null, BlockPos.containing(x, y, z), MobSpawnType.COMMAND, false, false);
        if (m == null) return;
        m.moveTo(x, y, z, yaw, 0);
        m.setPersistenceRequired();
        m.setNoAi(true);                 // posed for the picture
        l.addFreshEntity(m);
    }

    // ------------------------------------------------------------------ the plan

    private void scene(String name, ResourceKey<Level> dim, long time, Function<ServerLevel, View> where,
                       java.util.function.BiConsumer<ServerLevel, View> setup) {
        if (!ONLY.isEmpty() && ONLY.stream().noneMatch(name::startsWith)) return;
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().getSingleplayerServer() != null;
        float[] look = new float[2];
        View[] at = new View[1];
        then(5, inWorld, () -> {
            target = null;
            targetDim = dim;
            onServer(p -> {
                p.server.overworld().setDayTime(time);
                ServerLevel l = p.server.getLevel(dim);
                View v = where.apply(l);
                if (v == null) {
                    Starhaven.LOG.warn("[elysianshot] {}: nothing found, from the origin instead", name);
                    v = origin(l, 0, 10, 3);
                }
                at[0] = v;
                look[0] = v.yaw();
                look[1] = v.pitch();
                p.teleportTo(l, v.x(), v.y(), v.z(), v.yaw(), v.pitch());
                target = new int[]{(int) v.x(), (int) v.z()};
                Starhaven.LOG.info("[elysianshot] {} at {}, {}, {}", name, (int) v.x(), (int) v.y(), (int) v.z());
            });
        });
        then(120, () -> arrived() && chunksAround(), () -> {
            var pl = Minecraft.getInstance().player;
            pl.setYRot(look[0]);
            pl.setXRot(look[1]);
            if (setup != null) onServer(p -> setup.accept(p.server.getLevel(dim), at[0]));
        });
        then(setup != null ? 50 : 30, inWorld, () -> shot("elysian_" + name));
    }

    private void plan() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        then(80, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
            p.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server);
            p.server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.server);
        }));
        then(20, inWorld, () -> Minecraft.getInstance().options.hideGui = true);
        var Z = Planets.ZEPHYRIA_KEY;
        var A = Planets.AURORA_KEY;
        var P = Planets.PELAGIA_KEY;
        var O = Planets.ELYSIAN_ORBIT_KEY;
        // ---- Zephyria
        scene("zephyria_1_meadow_day", Z, 5000, l -> origin(l, 30, 8, 3), null);
        scene("zephyria_2_rim_and_falls", Z, 5000, ElysianShots::rim, null);
        scene("zephyria_3_valley_below", Z, 5000, ElysianShots::valley, null);
        scene("zephyria_4_sunset", Z, 12400, l -> origin(l, -90, -4, 3), null);
        scene("zephyria_5_night_sky", Z, 18000, l -> origin(l, 110, -35, 3), null);
        scene("zephyria_6_wildlife_posed", Z, 5000, l -> stage(l, s -> s.is(ElysianBlocks.ZEPHYR_TURF), 100), (l, v) -> {
            double gy = v.y() - 2.2;
            spawn(l, ElysianCreatures.PLUMEHORN, v.x() - 1.5, gy, v.z() + 6, 160);
            spawn(l, ElysianCreatures.PLUMEHORN, v.x() + 1.5, gy, v.z() + 8, 200);
            spawn(l, ElysianCreatures.WINDRAY, v.x() + 2, gy + 6, v.z() + 13, 150);
            for (int k = 0; k < 4; k++) spawn(l, ElysianCreatures.PUFFKIN, v.x() - 3 + k * 0.9, gy + 2.5 + (k % 2) * 0.5, v.z() + 4.5, 180);
        });
        scene("zephyria_7_pathfinder_site", Z, 5000, l -> site(l, ElysianSites.World.ZEPHYRIA), null);
        scene("zephyria_8_updraft_turbine", Z, 5000, l -> {
            // a small rim platform with a turbine cantilevered over the drop (a base opportunity), seen from the side
            View v = rim(l);
            int x = (int) Math.floor(v.x()) + 6, y = (int) v.y() - 4, z = (int) Math.floor(v.z());
            for (int dx = 0; dx <= 2; dx++) for (int dz = -1; dz <= 1; dz++) {
                l.setBlock(new BlockPos(x + dx, y, z + dz), com.starhaven.registry.ModBlocks.DECK_PLATING.defaultBlockState(), 3);
            }
            l.setBlock(new BlockPos(x + 3, y, z), ElysianBlocks.UPDRAFT_TURBINE.defaultBlockState()
                .setValue(com.starhaven.block.MachineBlock.FACING, Direction.NORTH), 3);
            Starhaven.LOG.info("[elysianshot] updraft turbine at {} {} {}, drop {}", x + 3, y, z,
                com.starhaven.industry.EnvironmentGenerator.dropBelow(l, new BlockPos(x + 3, y, z)));
            return new View(x + 3.5, y + 2.5, z - 6.5, 0, 15);
        }, null);
        // ---- Aurora
        scene("aurora_1_forest_day", A, 5000, l -> origin(l, 20, 6, 3), null);
        scene("aurora_2_vale", A, 5000, ElysianShots::vale, null);
        scene("aurora_3_night_aurora", A, 18000, l -> origin(l, 0, -22, 3), null);
        scene("aurora_4_night_forest", A, 18000, l -> origin(l, 200, 8, 2), null);
        scene("aurora_5_glowcap_cave", A, 18000, l -> near(cave(l), 3, 1.4, 30, 15), null);
        scene("aurora_6_wildlife_posed", A, 6000, l -> stage(l, s -> s.is(ElysianBlocks.AURORA_TURF), 160), (l, v) -> {
            double gy = v.y() - 2.2;
            for (int k = 0; k < 3; k++) spawn(l, ElysianCreatures.SHIMMERHORN, v.x() - 3.5 + k * 3, gy, v.z() + 9 + k, 150 + k * 30);
            spawn(l, ElysianCreatures.GLIMMERKIT, v.x() + 1, gy, v.z() + 3.5, 180);
            spawn(l, ElysianCreatures.THORNMAW, v.x() + 4.5, gy, v.z() + 6, 220);
        });
        scene("aurora_7_nightwisps_posed", A, 18000, l -> stage(l, s -> s.is(ElysianBlocks.AURORA_TURF), 160), (l, v) -> {
            double gy = v.y() - 2.2;
            for (int k = 0; k < 4; k++) spawn(l, ElysianCreatures.NIGHTWISP, v.x() - 3 + k * 2, gy + 2 + (k % 2), v.z() + 5 + k, 180);
            spawn(l, ElysianCreatures.GLIMMERKIT, v.x() + 0.5, gy, v.z() + 3.5, 170);
        });
        scene("aurora_8_pathfinder_greenhouse", A, 6000, l -> site(l, ElysianSites.World.AURORA), null);
        // ---- Pelagia
        scene("pelagia_1_island_day", P, 5000, l -> origin(l, 180, 10, 4), null);
        scene("pelagia_2_lagoon_from_above", P, 5000, l -> {
            BlockPos r = find(l, 120, s -> s.is(ElysianBlocks.SUNREEF_CORAL), false);
            return r == null ? null : new View(r.getX() + 0.5, 82, r.getZ() + 8.5, 180, 50);
        }, null);
        scene("pelagia_3_reef_underwater", P, 5000, l -> near(reef(l), 5, 2.0, 20, 8), (l, v) -> {
                double[][] school = {{-1.2, 0.4, 3.0}, {-0.3, 0.9, 3.6}, {0.5, 0.2, 2.8}, {1.1, 1.1, 4.1}, {0.2, 1.6, 4.6}, {-0.9, 1.3, 4.9}};
                for (double[] f : school) spawn(l, ElysianCreatures.SUNSKIPPER, v.x() + f[0], v.y() + f[1], v.z() + f[2], 60 + (float) f[0] * 10);
                spawn(l, ElysianCreatures.PEARLBACK, v.x() + 2, v.y() - 0.5, v.z() + 4, 200);
            });
        scene("pelagia_4_sunset", P, 12400, l -> origin(l, -90, -2, 4), null);
        scene("pelagia_5_night_moon", P, 18000, l -> origin(l, 90, -30, 4), null);
        scene("pelagia_6_shore_posed", P, 5000, ElysianShots::beach, (l, v) -> {
            double gy = v.y() - 2.2;
            for (int k = 0; k < 3; k++) {
                int x = (int) Math.floor(v.x()) - 2 + k * 2, z = (int) Math.floor(v.z()) - 6 - k;
                spawn(l, ElysianCreatures.SHORE_STRIDER, x + 0.5, ground(l, x, z), z + 0.5, 160 + k * 20);
            }
        });
        scene("pelagia_7_pathfinder_platform", P, 5000, l -> site(l, ElysianSites.World.PELAGIA), null);
        scene("pelagia_8_wave_generator", P, 5000, l -> {
            // open water south of the island: float a wave generator on it, look at it from the beach side
            for (int z = 10; z < 120; z++) {
                BlockPos s = new BlockPos(0, 63, z);
                if (l.getBlockState(s).is(Blocks.WATER) && l.getBlockState(s.offset(0, 0, 8)).is(Blocks.WATER)
                    && l.getBlockState(s.offset(8, 0, 0)).is(Blocks.WATER)) {
                    l.setBlock(s.above(), ElysianBlocks.WAVE_GENERATOR.defaultBlockState()
                        .setValue(com.starhaven.block.MachineBlock.FACING, Direction.NORTH), 3);
                    Starhaven.LOG.info("[elysianshot] wave generator at {}", s.above());
                    return new View(-5.5, 66.5, z + 0.5, -90, 12);
                }
            }
            return null;
        }, null);
        // ---- orbit
        scene("orbit_1_aurora_below", O, 5000, l -> new View(0.5, 120, 0.5, 180, 20), null);
        scene("orbit_2_nebulae", O, 5000, l -> new View(0.5, 120, 0.5, 230, -25), null);
        scene("orbit_3_pathfinder_relay", O, 5000, l -> site(l, ElysianSites.World.ORBIT), null);
        then(10, inWorld, () -> Minecraft.getInstance().stop());
    }
}
