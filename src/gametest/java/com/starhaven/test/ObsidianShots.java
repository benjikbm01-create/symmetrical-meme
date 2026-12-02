package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.Species;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.obsidian.ObsidianPlanets;
import com.starhaven.obsidian.ObsidianSites;
import com.starhaven.obsidian.ObsidianSpecies;
import com.starhaven.obsidian.TempestStorms;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Stage 6F: real client screenshots of the Obsidian system ({@code obsidian-shots} marker in the client run dir; started
 * by {@link ClientShots}). Run {@code ./gradlew runObsidianShots} under Xvfb with a copy of the world left by
 * {@code runObsidianCheck} as {@code build/obsidianshots/saves/obsidian} (it already has a Deep Drill, Lightning
 * Harvesters and a Fissure Tap built in the generated terrain). The camera is a flying creative player with the HUD
 * hidden (except the storm-interference shot): each world's terrain by day, its sky, Tempest in a storm with real
 * lightning, the salvage sites, the machines, and each species staged in front of the camera (AI off so it stays in
 * frame; it still animates). Screenshots land in build/obsidianshots/screenshots/.
 */
final class ObsidianShots {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static int wait, stuck, total;
    private static volatile int[] target;
    private static volatile ResourceKey<Level> targetDim;
    private static final List<Mob> STAGED = new ArrayList<>();

    private ObsidianShots() {}

    static void start() {
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(ObsidianShots::tick);
    }

    private static void then(int delay, BooleanSupplier ready, Runnable action) {
        STEPS.add(new Step(ready, action, delay));
    }

    private static void tick(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
            mc.player.respawn();
            mc.setScreen(null);
        }
        if (++total > 20 * 60 * 25) {
            Starhaven.LOG.error("[obsidian-shot] giving up after 25 minutes");
            mc.stop();
        }
        if (STEPS.isEmpty()) return;
        Step step = STEPS.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1500) {
                Starhaven.LOG.error("[obsidian-shot] step never became ready; skipped");
                STEPS.poll();
                stuck = 0;
            }
            return;
        }
        stuck = 0;
        if (wait++ < step.delay()) return;
        wait = 0;
        STEPS.poll();
        try {
            step.action().run();
        } catch (Throwable t) {
            Starhaven.LOG.error("[obsidian-shot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[obsidian-shot] {} -> {}", name, msg.getString()));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean arrived() {
        var pl = Minecraft.getInstance().player;
        int[] t = target;
        return pl != null && t != null && Math.abs(pl.getX() - t[0]) < 8 && Math.abs(pl.getZ() - t[1]) < 8
            && (targetDim == null || pl.level().dimension().equals(targetDim));
    }

    private static boolean chunksAround() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return true;
    }

    /** Teleports the camera (server side) to x, z at {@code up} blocks over the ground (or y = up in orbit). */
    private static void go(ResourceKey<Level> dim, int x, int z, int up, float yaw, float pitch, long time) {
        then(5, ObsidianShots::inWorld, () -> {
            target = new int[]{x, z};
            targetDim = dim;
            onServer(p -> {
                p.server.overworld().setDayTime(time);
                ServerLevel l = p.server.getLevel(dim);
                for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) l.getChunk((x >> 4) + cx, (z >> 4) + cz);
                int y = dim.equals(ObsidianPlanets.OBSIDIAN_ORBIT_KEY) ? up : l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + up;
                p.teleportTo(l, x + 0.5, y, z + 0.5, yaw, pitch);
                Starhaven.LOG.info("[obsidian-shot] camera at {} {},{},{}", dim.location().getPath(), x, y, z);
            });
        });
        then(120, () -> arrived() && chunksAround(), () -> face(yaw, pitch));
    }

    private static void face(float yaw, float pitch) {
        var pl = Minecraft.getInstance().player;
        pl.setYRot(yaw);
        pl.setXRot(pitch);
        pl.yRotO = yaw;
        pl.xRotO = pitch;
    }

    /** Resumable runs (the shared machine may kill the client): a scene whose screenshot exists is skipped. */
    private static boolean done(String name) {
        return java.nio.file.Files.exists(java.nio.file.Path.of("screenshots", name + ".png"));
    }

    private static void scene(String name, ResourceKey<Level> dim, int x, int z, int up, float yaw, float pitch, long time) {
        if (done(name)) return;
        go(dim, x, z, up, yaw, pitch, time);
        then(30, ObsidianShots::inWorld, () -> shot(name));
    }

    /** Finds the nearest block matching {@code what} within r blocks of (x, z) near the surface and frames it. */
    private static void framed(String name, ResourceKey<Level> dim, Predicate<BlockState> what, int r, int back, int up, long time) {
        framed(name, dim, what, r, back, up, time, new int[2]);
    }

    /** As above, searching around {@code center} (x, z; read when the step runs). */
    private static void framed(String name, ResourceKey<Level> dim, Predicate<BlockState> what, int r, int back, int up, long time, int[] center) {
        if (done(name)) return;
        int[] where = new int[3];
        then(5, ObsidianShots::inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(dim);
            BlockPos best = null;
            int ox = center[0] >> 4, oz = center[1] >> 4;
            for (int cx = ox - r / 16; cx <= ox + r / 16 && best == null; cx++) for (int cz = oz - r / 16; cz <= oz + r / 16 && best == null; cz++) {
                var chunk = l.getChunk(cx, cz);
                for (int x = 0; x < 16 && best == null; x++) for (int z = 0; z < 16 && best == null; z++) {
                    int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    for (int y = top + 20; y > top - 6; y--) {
                        if (what.test(chunk.getBlockState(new BlockPos(x, y, z)))) {
                            best = new BlockPos(cx * 16 + x, y, cz * 16 + z);
                            break;
                        }
                    }
                }
            }
            if (best == null) best = BlockPos.ZERO;
            where[0] = best.getX();
            where[1] = best.getY();
            where[2] = best.getZ();
            Starhaven.LOG.info("[obsidian-shot] {} target at {}", name, best);
        }));
        then(10, ObsidianShots::inWorld, () -> {
            int x = where[0] + back, z = where[2] + back;
            target = new int[]{x, z};
            targetDim = dim;
            onServer(p -> {
                p.server.overworld().setDayTime(time);
                ServerLevel l = p.server.getLevel(dim);
                double dx = where[0] - x, dz = where[2] - z, dy = where[1] - (where[1] + up);
                float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
                int y = Math.max(where[1] + up, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 2);   // never inside the terrain
                p.teleportTo(l, x + 0.5, y, z + 0.5, yaw, pitch);
            });
        });
        then(120, () -> arrived() && chunksAround(), () -> {
            var pl = Minecraft.getInstance().player;
            double dx = where[0] + 0.5 - pl.getX(), dz = where[2] + 0.5 - pl.getZ(), dy = where[1] + 0.5 - pl.getEyeY();
            face((float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        });
        then(30, ObsidianShots::inWorld, () -> shot(name));
    }

    /** Stages a species on its ground near the world's origin, 4 blocks in front of the camera, and photographs it. */
    private static void creature(Species sp, ResourceKey<Level> dim, Block ground, Block feed, int hover) {
        if (done("o_creature_" + sp.id())) return;
        int x = 6, z = 6;
        go(dim, x, z, 2, 180, 15, 6000);
        then(10, ObsidianShots::inWorld, () -> onServer(p -> {
            ServerLevel l = (ServerLevel) p.level();
            STAGED.forEach(Mob::discard);
            STAGED.clear();
            BlockPos cam = p.blockPosition();
            int gy = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z - 4);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                BlockPos g = new BlockPos(x + dx, gy - 1, z - 4 + dz);
                l.setBlockAndUpdate(g, ground.defaultBlockState());
                for (int k = 0; k < 4; k++) l.setBlockAndUpdate(g.above(1 + k), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            if (feed != null) l.setBlockAndUpdate(new BlockPos(x + 2, gy, z - 5), feed.defaultBlockState());
            Mob m = (Mob) Creatures.type(sp).create(l);
            m.moveTo(x + 0.5, gy + hover * 0.6, z - 2.0, -35, 0);     // three-quarter view, facing the camera
            m.setYBodyRot(-35);
            m.setYHeadRot(-35);
            m.setNoAi(true);
            m.setPersistenceRequired();
            l.addFreshEntity(m);
            STAGED.add(m);
            p.teleportTo(l, x + 0.5, gy + 0.9 + hover * 0.6, z + 1.0, 180, 22);
            Starhaven.LOG.info("[obsidian-shot] staged {} at {}", sp.id(), m.blockPosition());
        }));
        then(60, ObsidianShots::inWorld, () -> face(180, 24));
        then(20, ObsidianShots::inWorld, () -> shot("o_creature_" + sp.id()));
    }

    /** A bright lightning flash in Tempest's sky right now (client clock, the renderer's own schedule). */
    private static boolean flashNow() {
        Minecraft mc = Minecraft.getInstance();
        if (!inWorld() || !mc.level.dimension().equals(ObsidianPlanets.TEMPEST_KEY)) return false;
        var prof = com.starhaven.client.sky.celestial.SkyProfiles.get("tempest");
        if (prof == null || prof.lightning() == null) return false;
        double t = mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(true);
        float storm = TempestStorms.intensity(mc.level.getGameTime());
        // the screenshot grabs the frame already drawn: shoot inside a flash, not at its first tick
        return com.starhaven.client.sky.celestial.Lightning.flash(prof.lightning(), t - 1.5, storm) > 0.5f
            && com.starhaven.client.sky.celestial.Lightning.flash(prof.lightning(), t, storm) > 0.5f;
    }

    private static void gui(boolean on) {
        Minecraft.getInstance().options.hideGui = !on;
    }

    private static void plan() {
        var F = ObsidianPlanets.FERRUS_KEY;
        var T = ObsidianPlanets.TEMPEST_KEY;
        var I = ObsidianPlanets.INFERNUM_KEY;
        var O = ObsidianPlanets.OBSIDIAN_ORBIT_KEY;
        then(60, ObsidianShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 20 * 60 * 30, 0, false, false));
        }));
        then(20, ObsidianShots::inWorld, () -> gui(false));
        // ---- orbit
        scene("o_orbit_ferrus_below", O, 0, 0, 120, 180, 24, 6000);
        scene("o_orbit_tempest_infernum", O, 0, 0, 120, 180, -4, 6000);
        // ---- Ferrus
        scene("o_ferrus_plains", F, 0, 0, 3, 30, 5, 5000);
        scene("o_ferrus_wide", F, 0, 0, 30, 220, 12, 4000);
        scene("o_ferrus_sky", F, 0, 0, 3, 150, -30, 13500);
        framed("o_ferrus_formation", F, s -> s.is(ObsidianBlocks.MAGNETITE), 70, 7, 4, 5000);
        framed("o_ferrus_lode", F, s -> s.is(ObsidianBlocks.FERRUS_LODE), 70, 5, 4, 5000);
        framed("o_ferrus_deep_drill", F, s -> s.is(ObsidianBlocks.DEEP_DRILL), 80, 4, 2, 5000);
        // ---- Tempest (clear, then a storm with real lightning)
        then(5, ObsidianShots::inWorld, () -> TempestStorms.forced = 0f);
        scene("o_tempest_plains", T, 0, 0, 3, 45, 4, 5000);
        scene("o_tempest_wide", T, 0, 0, 30, 200, 15, 5000);
        framed("o_tempest_spire", T, s -> s.is(ObsidianBlocks.SPIRE_ROCK), 80, 14, 6, 5000);
        framed("o_tempest_valley", T, s -> s.is(ObsidianBlocks.ION_REED), 80, 6, 10, 5000);
        if (!done("o_tempest_storm_hud")) {      // the storm set runs as one piece
            then(5, ObsidianShots::inWorld, () -> TempestStorms.forced = 1f);
            scene("o_tempest_storm", T, 0, 0, 3, 45, 0, 5000);
            // the sky's lightning: wait for a bright flash (same deterministic schedule the renderer draws)
            for (int k = 0; k < 3; k++) {
                int kk = k;
                then(0, ObsidianShots::flashNow, () -> shot("o_tempest_storm_flash" + kk));
                then(20, ObsidianShots::inWorld, () -> {});
            }
            // a real strike on a conductive spire in view (harness-triggered, so it is in frame)
            then(5, ObsidianShots::inWorld, () -> onServer(p -> {
                ServerLevel l = (ServerLevel) p.level();
                var top = TempestStorms.conductorTop(l, p.blockPosition().offset(-16, 0, 16), 24);   // in front (yaw 45)
                if (top != null) TempestStorms.strike(l, top);
                Starhaven.LOG.info("[obsidian-shot] triggered strike at {}", top);
            }));
            then(2, ObsidianShots::inWorld, () -> shot("o_tempest_strike"));
            then(3, ObsidianShots::inWorld, () -> shot("o_tempest_strike_b"));
            then(10, ObsidianShots::inWorld, () -> gui(true));
            then(20, ObsidianShots::inWorld, () -> shot("o_tempest_storm_hud"));
            then(5, ObsidianShots::inWorld, () -> gui(false));
        }
        framed("o_tempest_harvesters", T, s -> s.is(net.minecraft.world.level.block.Blocks.LIGHTNING_ROD), 60, 14, -5, 5000);
        if (!done("o_tempest_harvesters_b")) then(40, ObsidianShots::inWorld, () -> shot("o_tempest_harvesters_b"));
        then(5, ObsidianShots::inWorld, () -> TempestStorms.forced = null);
        // ---- Infernum
        scene("o_infernum_day", I, 0, 0, 3, 60, 4, 5000);
        scene("o_infernum_wide", I, 0, 0, 40, 200, 18, 5000);
        framed("o_infernum_fissure", I, s -> s.is(ObsidianBlocks.MAGMA_FISSURE), 70, 6, 5, 5000);
        framed("o_infernum_fissure_tap", I, s -> s.is(ObsidianBlocks.FISSURE_TAP), 80, 4, 2, 5000);
        scene("o_infernum_night", I, 0, 0, 4, 20, 2, 17000);
        // ---- salvage sites
        for (var w : new ObsidianSites.World[]{ObsidianSites.World.FERRUS, ObsidianSites.World.TEMPEST, ObsidianSites.World.INFERNUM}) {
            ResourceKey<Level> dim = w == ObsidianSites.World.FERRUS ? F : w == ObsidianSites.World.TEMPEST ? T : I;
            int[] site = new int[2];
            then(5, ObsidianShots::inWorld, () -> onServer(p -> {
                var s = ObsidianSites.siteOf(p.server.getLevel(dim).getSeed(), w, 0, 0);
                site[0] = s.x();
                site[1] = s.z();
            }));
            then(5, ObsidianShots::inWorld, () -> {});
            framed("o_site_" + w.name().toLowerCase(java.util.Locale.ROOT), dim, st -> st.is(net.minecraft.world.level.block.Blocks.BARREL),
                16, 9, 7, 5000, site);
        }
        // ---- wildlife
        creature(ObsidianSpecies.ORE_GRAZER, F, ObsidianBlocks.FERRUS_ROCK, ObsidianBlocks.METAL_LICHEN, 0);
        creature(ObsidianSpecies.FERROWING, F, ObsidianBlocks.FERRUS_ROCK, ObsidianBlocks.MAGNETITE, 2);
        creature(ObsidianSpecies.STORM_SKIMMER, T, ObsidianBlocks.TEMPEST_TURF, ObsidianBlocks.STORM_GRASS, 2);
        creature(ObsidianSpecies.COIL_SNAIL, T, ObsidianBlocks.TEMPEST_TURF, ObsidianBlocks.STORM_GRASS, 0);
        creature(ObsidianSpecies.SLAG_BEETLE, I, ObsidianBlocks.INFERNUM_BASALT, ObsidianBlocks.MAGMA_FISSURE, 0);
        creature(ObsidianSpecies.EMBER_RAY, I, ObsidianBlocks.INFERNUM_BASALT, ObsidianBlocks.MAGMA_FISSURE, 2);
        then(5, ObsidianShots::inWorld, () -> onServer(p -> {
            STAGED.forEach(Mob::discard);
            STAGED.clear();
        }));
        then(20, ObsidianShots::inWorld, () -> Minecraft.getInstance().stop());
    }
}
